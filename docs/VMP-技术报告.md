# VMP 代码保护技术报告（FileObserversKm）

> 日期：2026-12-06
> 范围：评估在本项目引入 VMP（Virtual Machine Protection，虚拟机保护）的可行性、方案与落地路线。
> 边界：**仅用于保护本项目自身代码与知识产权**（防逆向/篡改），不用于隐藏恶意行为、绕过安全检测、破解他人软件。

---

## 1. 结论摘要（TL;DR）

- **VMP 不是"加个库"，而是把少量核心方法的字节码转成私有指令，由运行时自定义解释器执行。** 逆向者看到的只是 `VM.run(...)`，原始逻辑被隐藏。
- 本项目是 **KMP 项目**（Android + Desktop/JVM + 其它），两套产物的保护路径完全不同：
  - **Android**：DEX VMP（开源方案 `nmmp-vm` / `DexVMP` 系列可用）或商业加固。
  - **Desktop/JVM**：class 文件级混淆/虚拟化（`Grunt`、`skidfuscator`、`jar-obfuscator` 等），但**没有成熟的开源 JVM VMP**，成本更高。
- **不要重复造轮子**：项目已有 `crypto/crypto-core`（纯 Kotlin KMP、零依赖、ChaCha20-Poly1305 / Argon2id / PBKDF2 / HMAC / SHA 等，且过权威测试向量）。VMP 的指令流加密、密钥派生、完整性校验**统一使用 ChaCha20-Poly1305，直接复用它**。
- **推荐分三阶段落地**：①先用 crypto-core 做字符串/常量加密 + 完整性校验（低风险、立即见效）→ ②Android 端对少数核心方法做 DEX VMP 试点 → ③评估 Desktop 端 JVM 混淆。
- **风险**：VMP 会带来体积、启动耗时、崩溃栈不可读、兼容性（Android 版本/ART/JIT）等问题；只保护 3~8 个真正高价值方法，切忌全 App 虚拟化。

---

## 2. 什么是 VMP

### 2.1 原理

```
源码 → 编译器 → 标准字节码(DEX / JVM class)
                       │
                       ├─ 传统保护：混淆重命名、字符串加密、R8/ProGuard 裁剪
                       │
                       └─ VMP：
                          1) 选取目标方法，把其字节码翻译成自定义指令集(Opcode)
                          2) 删除/替换原方法体，改为调用 VM 解释器
                          3) 运行时由解释器逐条执行私有指令
```

逆向者反编译后只能看到解释器和密文指令，看不到原始业务算法。

### 2.2 VMP vs 其它保护手段

| 手段 | 防护强度 | 成本 | 对性能影响 | 备注 |
|---|---|---|---|---|
| R8 / ProGuard | 低~中 | 低 | 无/正 | 项目已用（Android release + Desktop release 裁剪） |
| 字符串加密 | 中 | 低 | 极低 | 可用 crypto-core 自己做 |
| DEX VMP | 高 | 中~高 | 中（仅保护方法） | 开源方案存在但维护弱 |
| JVM class VMP | 高 | 高 | 中 | 开源多停留在混淆，真"虚拟化"少 |
| 商业加固（梆梆/360/腾讯/爱加密等） | 高 | 费用 + 黑盒 | 中 | 最省心，但不可控、可能误报、需评估隐私合规 |

---

## 3. 项目现状与保护目标

### 3.1 现状

- **凭据已加密**：FTP/WebDAV 的用户名/密码已在 `FtpMountPersistence` 持久化边界用 **ChaCha20-Poly1305**（crypto-core）加密（Android 密钥由 AndroidKeyStore 包裹，Desktop 用 0600 密钥文件）。此项已完成，不属于 VMP 范畴。
- **已有混淆**：Android release 走 R8；Desktop release 走 ProGuard，只 shrink 不改名（`compose-desktop.pro`，因 `optimize=false` 且需保留崩溃栈可还原）。
- **现成密码学轮子**：`crypto/crypto-core`（见 §4），尚未 include 进主项目。

### 3.2 值得保护的核心方法（候选清单）

VMP 只保护少量高价值方法，建议候选：

| 优先级 | 方法 | 位置 | 价值 |
|---|---|---|---|
| P0 | 内置签名私钥/证书解码 + `createDefaultSignerConfig()` | `shared/src/jvmShared/.../core/util/ApkSigner.kt:21,23,184` | 硬编码签名私钥是最高价值资产 |
| P0 | 签名/验签主流程 `signApk` / `verifyContainerAware` | 同文件 `:118,103` | 专有 APK 签名/验签逻辑 |
| P1 | APK 签名证书指纹校验 `checkApkSignatureMatch` | `shared/src/androidMain/.../Platform.android.kt:316` | 完整性/授权校验 |
| P1 | LAN PIN 派生 `hashPin` | `shared/src/commonMain/.../core/lan/security/PinAuthenticator.kt:19` | 认证逻辑（当前用 `java.security.MessageDigest`） |
| P1 | WebDAV Basic 凭据比对 `isAuthorized` | `shared/src/commonMain/.../core/webdav/WebDavShareServer.kt:169` | 授权判定 |
| P2 | 自签证书生成 `generateSelfSignedCertificate` | `.../core/lan/transport/TlsCertificateManager.kt:59` | 专有流程，但强依赖 BouncyCastle |

> 注意：多数核心方法在 `commonMain` 却直接用了 `java.security.*`（如 `PinAuthenticator`），或 `jvmShared` 依赖 `com.android.apksig`。**VMP 工具处理含大量平台 API/JNI 调用的方法会很吃力**，选点时应优先挑"纯计算/纯字符串"逻辑；对强平台依赖的方法，优先用"字符串/常量加密 + 校验"而非完整虚拟化。

---

## 4. 复用 crypto-core（不重复造轮子）

### 4.1 现成能力

`crypto/crypto-core` 是纯 Kotlin 多平台库（JVM / Android / iOS / wasmJs），零第三方依赖，源码在 `crypto/crypto-core/src/commonMain/kotlin/zhiqiu/crypto/`：

| 文件 | 关键 API | 用途 |
|---|---|---|
| `Crypto.kt` | `sha256/sha512`、`hmacSha256/512`、`pbkdf2HmacSha256`、`toHex/fromHex`、`constantTimeEquals` | 摘要、MAC、KDF、编码 |
| `ChaCha.kt` | `chacha20Poly1305Seal/Open(key, nonce, data)` | **本项目统一选用的 AEAD**：无填充、快、纯 Kotlin、双端一致（指令流/凭据/常量加密均用它） |
| `AesGcm.kt` | `aes256GcmEncrypt/Decrypt/OrNull(key, iv, data, tag)` | 备用 AEAD（仅在必须兼容 AES 生态时使用） |
| `Argon2id.kt` | `argon2id(password, salt, t, m, p)` | 内存硬口令派生，抗 GPU/ASIC |
| `BlockCipher.kt` | `aes256Cbc*` | 分块加密（不推荐单独用，无认证） |
| `Blake2b.kt` | `blake2b*` | 摘要 |

正确性由权威测试向量保证（FIPS 180/197、RFC 2104/4231/6070/7693/9106、Wycheproof）。

### 4.2 重要安全注意（来自库 README）

1. `randomBytes()` 基于 `Random.Default`，**不是密码学安全随机源**。VMP 里生成 salt/nonce/IV 必须用平台 CSPRNG（JVM/Android `SecureRandom`）。
2. 同一密钥下 nonce/IV **绝不能复用**。
3. 优先 AEAD（AES-GCM / ChaCha20-Poly1305），不用裸 CTR/CBC。
4. 密钥管理由调用方负责。

### 4.3 接入方式（待实施）

当前 `crypto` 未 include 进主项目。两种方式：
- **源码模块**：根 `settings.gradle.kts` 加 `include(":crypto-core")` 并 `projectDir = file("crypto/crypto-core")`，各模块 `implementation(projects.cryptoCore)`。优点：改动即时可见、随项目一起构建；缺点：测试向量较多会略增构建时间。
- **Maven 依赖**：发布 `io.github.zhiqiu:crypto-core:0.1.0` 到本地/Maven Central 后按坐标引用。

**建议先用源码模块做试点**（报告阶段不改代码）。

---

## 5. 技术方案

### 5.1 阶段一：字符串/常量加密 + 完整性校验（低风险，推荐先做）

用 crypto-core 把高价值字符串（内置私钥 Base64、授权盐、端点路径、错误码等）加密存储，运行时解密。设计要点：

```
构建期：
  plain --[Argon2id(构建口令, salt) 派生 32 字节密钥]--> ChaCha20-Poly1305 --> 密文常量写入代码

运行期：
  BuildConfig.VM_KEY（或被混淆拆分的片段） --> ChaCha20-Poly1305 解密 --> 明文
```

- **密钥来源**：Android 用 `AndroidKeyStore` 持有主密钥；Desktop 用已实现的 0600 密钥文件。
- **完整性校验**：对关键方法/资源用 `hmacSha256` 生成签名，运行时 `constantTimeEquals` 校验，失败可降级或退出。
- **优点**：不涉及字节码改写，兼容性与调试都可控。
- **缺点**：只能藏数据，不能藏算法逻辑。

### 5.2 阶段二：Android DEX VMP 试点

调研到的开源实现：
- `nmmp-vm` 及其衍生（`DexVMP`，GitHub `xiaosan-re/DexVMP` / `mssky9527/dexvmp`）——把 DEX 指令翻译成自定义 opcode，用 JNI 解释器执行；可配合 AES 加密指令流、动态加载。
- 教程参考：Cyrus Studio《手写 Android Dex VMP 壳》系列（自定义虚拟机 + 指令解释执行、指令流 AES 加密 + 动态加载）。

落地要点：

1. **只虚拟化 §3.2 的 1~2 个 P0 方法**，先做 PoC；用 NDK/JNI 实现解释器，指令流密文放 assets 或 DEX 字节数组。
2. **指令流加密**用 crypto-core 的 `chacha20Poly1305Seal/Open` + `SecureRandom` 生成 12 字节 nonce，密钥由 AndroidKeyStore 主密钥保护。
3. **反向防护**（看雪社区文章建议）：对 JNIEnv 函数指针表做偏移计算隐藏调用，检测 JNI 函数是否被 hook（防 jnitrace/frida），核心逻辑与解密算法做嵌套 VM。
4. **兼容性验证**：覆盖 minSdk 到 targetSdk 的主流 ART；确认 R8 不会把被保护方法优化掉（在 `proguard-rules.pro` 加 `-keep`）。
5. **崩溃栈**：虚拟化方法内崩溃不会给出有意义 Kotlin 栈，需自建 VM 内的行号映射或日志。

### 5.3 阶段三：Desktop/JVM 保护（可选）

调研到的工具（`Grunt`、`skidfuscator-java-obfuscator`、`jar-obfuscator`、`Bozar`、`ByteObf`）：
- 多数是**混淆器**（重命名/控制流平坦化/字符串加密），不是严格意义的 JVM VMP。
- 本项目 Desktop release 已用 ProGuard 且关闭 optimize（因 JCEF thrift 桩类层级不全 + 需保留崩溃栈）；再加激进混淆风险高。
- 建议：若确需保护，先评估 `jar-obfuscator` 的字符串加密 + 花指令，且只在 release 打包链路末尾对最终 jar 处理，保留 mapping 以便还原崩溃栈。

### 5.4 推荐路线图

| 阶段 | 内容 | 依赖 | 风险 | 收益 |
|---|---|---|---|---|
| 0 | 把 crypto-core include 进项目并验证测试通过 | 无 | 无 | 轮子就绪 |
| 1 | 字符串/常量加密 + HMAC 完整性校验（P0 私钥/证书） | crypto-core | 低 | 静态分析看不到明文密钥 |
| 2 | Android DEX VMP PoC（1 个方法），跑通构建与兼容性 | NDK、DexVMP 类工具 | 中 | 验证可行性 |
| 3 | 扩大 VMP 范围到 2~3 个 P0/P1 方法，加反 trace | 阶段 2 | 中~高 | 核心算法隐藏 |
| 4 | Desktop 端混淆评估 | 阶段 1 | 中 | 视需要 |

---

## 6. 风险与边界

| 风险 | 说明 | 缓解 |
|---|---|---|
| 兼容性 | VMP 解释器依赖 ART/JNI 细节，Android 版本碎片化 | 多版本真机/模拟器回归 |
| 性能 | 解释执行比原生慢 10~100 倍 | 只保护极少数冷路径方法 |
| 体积 | 解释器 + 密文 + JNI so 增加包体 | 只保护必要方法 |
| 调试 | 崩溃栈失真、断点无法命中 | 保留未加固 debug 构建；VM 内加日志 |
| 维护 | 开源 VMP 工具维护弱、文档少 | PoC 阶段锁定版本并 vendor 代码 |
| 误报 | 加固壳常被安全软件判为恶意 | 用正规签名、说明用途；必要时走白名单 |
| 合规 | 不得用于隐藏恶意行为、破解他人软件 | 仅限本项目自身代码保护 |

---

## 7. 下一步（报告后）

1. 若认可路线，先把 `crypto/crypto-core` 作为源码模块接入并验证构建。
2. 选 `ApkSigner.kt` 的 `DEFAULT_PK8_BASE64` 作为阶段一试点（最高价值、纯字符串）。
3. 阶段一完成后再决定是否投入阶段二 DEX VMP（需评估 NDK 环境与时间）。
4. Desktop 端暂不动，保持现有 ProGuard shrink 策略。

---

## 附：参考资料

- DexVMP（基于 nmmp-vm）：https://github.com/xiaosan-re/DexVMP
- Cyrus Studio：手写 Android Dex VMP 壳（自定义虚拟机 / 指令流 AES 加密 + 动态加载）系列博客
- 看雪论坛：VMP 的手动分析和 AI 还原（含反 jnitrace / 指令 trace 防护建议）
- JVM 混淆工具：Grunt（Kotlin 编写）、skidfuscator、jar-obfuscator、Bozar、ByteObf
- 本项目 `crypto/crypto-core/README.md`（算法清单、安全注意事项、权威测试向量）

# Smali 控制流混淆研究

## 1. 问题背景

本项目 `ControlFlowObfuscator.kt` 对 DEX 文件做控制流混淆后，使用 JADX 反编译出现：

```
JADX ERROR: NullPointerException in pass: InitCodeVariables
java.lang.NullPointerException: Attempt to invoke virtual method
'java.util.List jadx.core.dex.instructions.args.SSAVar.getPhiList()' on a null object reference
```

被混淆的 `FileUtils.<init>()V` 反编译伪代码：

```
r1 = this;              # v1 原本是 this（UninitThis 类型）
r1 = 1                  # const/4 v1, 0x1  ← 覆盖了 this！类型变成 int
if (r1 == 0) goto L4    # if-eqz v1, :dead  永远为假
goto Lb                 # goto :target
L4:                     # :dead 死代码路径
r1 = 57005(0xdead)      # const v1, 0xdead
int r1 = r1 * 3         # mul-int/lit8 v1, v1, 0x3
r1 = 0                  # const/4 v1, 0x0
goto Lb                 # goto :target
Lb:                     # :target
r1.<init>()             # invoke-direct {v1}, ...<init>()  ← 失败！v1 是 int 不是 reference
return
```

这对应 `emitOpaquePredicate` 生成的代码模式。**根本原因：scratchReg 复用了 this 寄存器**。

## 2. Smali 寄存器与类型系统基础

### 2.1 寄存器编号规则

Dalvik 寄存器虚拟机中，方法总寄存器数为 N（`.registers N`），编号 `v0..v(N-1)`：

- **局部变量寄存器**：`v0..v(k-1)`，k 为局部变量数
- **参数寄存器**：`v(k)..v(N-1)`，位于高编号
  - 实例方法：`p0`（即 `v(N-1)`）是 `this`，`p1..pM` 是参数
  - 静态方法：`p0..p(M-1)` 是参数
- **宽类型**（`J`/`D`）占 2 个寄存器槽位

`.locals k` 等价于 `.registers (k + paramRegCount)`。

### 2.2 Dalvik 验证器的类型状态（关键）

参考 [google/smali Method Analysis Engine](https://deepwiki.com/google/smali/4.1-method-analysis-engine)，验证器为每个寄存器在每条指令处维护类型状态：

| 类型状态 | 说明 |
|---|---|
| `Uninit` | 寄存器未初始化 |
| `UninitThis` | **构造函数中 super 调用前的 this** |
| `UninitRef` | `new-instance` 后、构造函数调用前的对象引用 |
| `Reference` | 已初始化的对象引用 |
| `Boolean` / `Integer` | 基本类型 |
| `Conflicted` | **控制流合并时类型冲突** |
| `Unknown` | 无法确定 |

**核心约束**：
1. 寄存器类型在所有可达路径上必须能合并（否则 `Conflicted`）
2. `UninitThis` 在 `invoke-direct {this}, ...<init>()` 后才变成 `Reference`
3. **在 `UninitThis` 状态下用 `const` 覆盖 this 寄存器，会导致验证失败**

### 2.3 常用指令

| 指令 | 说明 |
|---|---|
| `const/4 vA, #imm` | 4 位立即数（-8..7） |
| `const/16 vA, #imm` | 16 位立即数 |
| `const vA, #imm` | 32 位立即数 |
| `if-eqz vA, :label` | vA == 0 跳转 |
| `if-nez vA, :label` | vA != 0 跳转 |
| `goto :label` / `goto/16` / `goto/32` | 无条件跳转 |
| `invoke-direct {vA}, Lcls;-><init>()V` | 调用构造函数（this 必须是 UninitThis/Reference） |
| `return-void` | 返回 |

## 3. BlackObfuscator 实现分析

[BlackObfuscator](https://github.com/CodingGay/BlackObfuscator)（CodingGay/nnjun，基于 dex2jar 修改）是 Android DEX 控制流混淆的开源参考实现。

### 3.1 控制流平坦化（Control Flow Flattening）

将基本块之间的直接跳转替换为「主分发器 + 状态变量」调度：

```
入口: const state, 0
      goto :dispatcher
:dispatcher
      switch(state) {        # 或减法链 if-eqz
        case 0: goto :blk_0
        case 1: goto :blk_1
        ...
      }
:blk_0
      <原基本块0>
      const state, <next>    # 设置下一个状态
      goto :dispatcher
:blk_1
      <原基本块1>
      ...
```

### 3.2 BlackObfuscator 的关键设计

1. **基于 IR 而非文本**：在 dex2jar 的 IR 层操作，能精确跟踪寄存器类型
2. **状态寄存器分配**：在所有参数寄存器之后分配，避免与 `this`/参数冲突
3. **类型分离（Type Separation）**：参考 [Balachandran et al. 2016](https://www.researchgate.net/publication/303404522_Control_flow_obfuscation_for_Android_applications)，解决 Dalvik 验证器的 register-type conflict 问题
4. **跳过特殊方法**：构造函数、`<clinit>`、native/abstract 方法通常不混淆或特殊处理

### 3.3 寄存器类型冲突问题（Register-Type Conflict）

这是 Dalvik 控制流混淆的核心难点：

- 如果一个寄存器在某条路径上是 `Reference`，在另一条路径上是 `Integer`，合并点会变成 `Conflicted`
- 验证器拒绝 `Conflicted` 类型的寄存器被使用
- **死代码路径也会被静态分析**，所以死代码中的 `const` 赋值会影响类型推断

## 4. 当前实现的 Bug 分析

### 4.1 Bug 1：scratchReg 与 this 寄存器冲突（致命）

`emitOpaquePredicate` 生成的代码：
```smali
const/4 v{scratchReg}, 0x1     # 把 scratchReg 设为 int
if-eqz v{scratchReg}, :dead
goto :target
:dead
const v{scratchReg}, 0xdead     # 死代码：scratchReg 仍是 int
mul-int/lit8 v{scratchReg}, v{scratchReg}, 0x3
const/4 v{scratchReg}, 0x0
goto :target
```

当 `scratchReg` 与 `this` 寄存器重合时（构造函数中），`const/4` 会把 `UninitThis` 覆盖成 `Integer`，导致后续 `invoke-direct {this}, <init>()` 类型不匹配。

### 4.2 Bug 2：构造函数中在 super 调用前插入代码

构造函数 `<init>` 中，`this` 在 super/`<init>` 调用前是 `UninitThis`。此时任何对 this 寄存器的写入都会破坏类型状态。`obfuscateMedium` 在方法入口插入不透明谓词，可能落在 super 调用之前。

### 4.3 Bug 3：寄存器计算边界

`transformMethodBlock` 中：
```kotlin
val totalRegCount = if (registersLine.trim().startsWith(".locals")) {
    originalRegCount + paramRegCount
} else {
    originalRegCount
}
val scratchReg = registerCount   // = totalRegCount
```

对于 `.registers 1` 的 `<init>()V`：`totalRegCount=1`，`scratchReg=1`，`v0=this`，`v1=scratch`。理论上不冲突。

但 JADX 伪代码显示 `r1 = this`，说明在特定场景下（如方法被内联、寄存器重映射、或 `.locals` 转换边界）scratchReg 与 this 重合。**最安全的做法是显式跳过构造函数**。

### 4.4 Bug 4：死代码路径修改寄存器类型

即使 scratchReg 不与参数冲突，死代码路径中 `const v{scratchReg}, 0xdead` 会让验证器认为 scratchReg 在合并点是 `Integer`。如果真实路径中 scratchReg 被用作其他类型，会触发 `Conflicted`。

## 5. 修复方案

### 5.1 跳过构造函数（最关键）

`<init>` 方法不进行控制流混淆。构造函数的 this 是 `UninitThis`，任何插入的代码都可能破坏类型状态。BlackObfuscator 等工具也默认跳过构造函数。

### 5.2 跳过 `<clinit>` 和无方法体方法

已有 `isSkippableMethod` 处理 `<clinit>`，但 `<init>` 未被跳过。

### 5.3 改进不透明谓词

死代码路径不应修改 scratchReg 的类型，避免类型冲突。可以使用 `move-exception` 或纯跳转模式。

### 5.4 寄存器分配安全检查

确保 scratchReg 严格大于所有参数寄存器编号。

## 6. 参考资料

- [BlackObfuscator (GitHub)](https://github.com/CodingGay/BlackObfuscator)
- [Dex文件混淆(一)：BlackObfuscator](https://blog.csdn.net/Qiled/article/details/132228063)
- [记录一次BlackObfuscator去混淆流程](https://bbs.kanxue.com/thread-283753.htm)
- [google/smali Method Analysis Engine](https://deepwiki.com/google/smali/4.1-method-analysis-engine)
- [Control flow obfuscation for Android applications (Balachandran et al. 2016)](https://www.researchgate.net/publication/303404522_Control_flow_obfuscation_for_Android_applications)
- [Smali 语法基础](https://blog.csdn.net/w987333120/article/details/155345562)
- [dProtect Control-Flow Obfuscation](https://obfuscator.re/dprotect/passes/control-flow/)

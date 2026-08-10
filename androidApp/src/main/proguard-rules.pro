# ============================================================================
# FileObservers R8 / ProGuard 混淆规则
# 适用范围：androidApp release 构建（R8）
# 备注：shared 模块作为 AAR 依赖进 app，但下列库为纯 JVM jar，
#       不带 consumer rules 且重度使用反射，必须在 app 层保留。
#       自带 consumer rules 的库（kotlinx-serialization / ktor / room /
#       coil / cameraX / compose / androidx / coroutines）无需在此配置。
# ============================================================================

# ---------- 通用属性 ----------
-keepattributes Signature
-keepattributes InnerClasses, EnclosingMethod
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleFieldAnnotations

# ---------- 各库规则 ----------

# jadx：插件加载 / ServiceLoader / 内部反射极重，整体保留
-keep class jadx.** { *; }

# dex2jar（com.googlecode.d2j）
-keep class com.googlecode.d2j.** { *; }

# smali / baksmali / dexlib2（org.jf）
-keep class org.jf.** { *; }

# BouncyCastle：JCE/JCA SecurityProvider 通过反射按字符串注册算法，
# provider 实现类必须保留类名（官方 + OpenKeychain 社区一致方案）
-keep class org.bouncycastle.jcajce.provider.** { *; }
-keep class org.bouncycastle.jce.provider.** { *; }
-dontwarn javax.naming.**
# bcpkix 中直接引用的 cert/asn1/operator 类由 R8 正常追踪，无需额外配置

# Apache Mina SSHD：Nio2 工厂 / SessionHelper 经反射创建（mina-sshd PR #882）
-keep,allowoptimization,allowobfuscation class org.apache.sshd.common.io.nio2.Nio2ServiceFactoryFactory { *; }
-keep,allowoptimization,allowobfuscation class org.apache.sshd.common.session.helpers.SessionHelper { *; }
-keep,allowoptimization class org.apache.sshd.common.util.security.bouncycastle.BouncyCastleSecurityProviderRegistrar { *; }
-keep,allowoptimization class org.apache.sshd.common.util.security.eddsa.EdDSASecurityProviderRegistrar { *; }
-keep,allowoptimization class org.apache.sshd.common.util.security.SunJCESecurityProviderRegistrar { *; }
-keep,allowoptimization class org.apache.sshd.common.util.security.jce.JCESecurityProviderRegistrar { *; }
-dontwarn org.apache.sshd.**

# Apache Mina FtpServer：FtpCommand 命令类经反射按类名实例化
-keep class org.apache.ftpserver.** { *; }

# Apache Commons Net（FTP 客户端）
-keep class org.apache.commons.net.** { *; }

# Apache Commons Compress：压缩器内部反射实例化
-keep class org.apache.commons.compress.** { *; }

# zstd-jni：JNI 绑定类 + native 方法
-keep class com.github.luben.zstd.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * { native <methods>; }

# tukaani-xz（.xz 压缩）
-keep class org.tukaani.xz.** { *; }

# zip4j
-keep class net.lingala.zip4j.** { *; }

# ZXing（二维码识别）
-keep class com.google.zxing.** { *; }

# apksig（APK 签名 / 校验）
-keep class com.android.apksig.** { *; }

# apk-parser（net.dongliu）：内部反射解析；且代码经 getDeclaredField 访问
# BinaryXmlParser.locale 字段，必须保留该字段
-keep class net.dongliu.** { *; }
-keepclassmembers class net.dongliu.apk.parser.parser.BinaryXmlParser {
    private java.util.Locale locale;
}

# jcodec（音视频解码）
-keep class org.jcodec.** { *; }

# Voyager（导航 / ScreenModel）
-keep class cafe.adriel.voyager.** { *; }

# ---------- 可选依赖（Android 上不存在 / 运行时未用到，仅抑制警告） ----------
# jadx 引用的 AWT/Swing 图像相关类（Android 上不参与运行）
-dontwarn java.awt.Graphics2D
-dontwarn java.awt.Image
-dontwarn java.awt.image.BufferedImage
-dontwarn java.awt.image.ImageObserver
-dontwarn java.awt.image.RenderedImage
-dontwarn javax.imageio.ImageIO
-dontwarn javax.swing.Icon
-dontwarn javax.swing.ImageIcon
-dontwarn javax.swing.JComponent
-dontwarn javax.swing.JFrame
-dontwarn javax.swing.tree.TreeNode
-dontwarn java.lang.management.ManagementFactory
-dontwarn java.lang.management.RuntimeMXBean

# ftpserver 的可选 Spring XML 配置支持（运行时未使用）
-dontwarn org.springframework.**
# jadx 引用的 brotli（未打包）
-dontwarn org.brotli.dec.BrotliInputStream
# netty 的可选 blockhound 支持
-dontwarn reactor.blockhound.integration.BlockHoundIntegration

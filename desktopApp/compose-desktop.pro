-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions

# 数据库/反向代理相关可选依赖（MySQL、PostgreSQL、R2DBC、Reactor、Netty、Jetty ALPN 等）
# 引入大量可选运行时的 unresolved references，逐个 -dontwarn 难以穷尽且随升级增长；
# 统一忽略警告，避免 ProGuard 以 "Please correct the above warnings first" 失败。
-ignorewarnings

# Room：KSP 生成的 AppDatabase_Impl / *DAO_Impl 只被反射拿到，不显式保留会被当死代码删掉
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}

# kotlinx-serialization 的 serializer() 在 JVM 上反射取 $serializer / Companion 字段；枚举按 name 编解码
-keepclassmembers @kotlinx.serialization.Serializable class * {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **.$$serializer { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# liquidglass 的下拉定位器等私有类在 release 裁剪时必须保留，避免包内残留旧包名引用时
# 运行期抛 NoClassDefFoundError。
# -keep class zhiqiu.app.fileharbor.ui.component.liquidglass.** { *; }

# backdrop 的可选模糊效果引用了当前 Compose Skia 版本里不存在的重载；该效果有实色兜底，
# 缺少这些重载不影响主流程，仅抑制 ProGuard 的初始化警告。
-dontwarn com.kashif_e.backdrop.**

# ktor-openapi 的可选 JWT 鉴权注解在桌面端不使用。
-dontwarn io.ktor.server.routing.openapi.**

# JCEF：原生侧用 FindClass 按名回调 Java，改名即崩
-keep class org.cef.** { *; }

# Windows 标题栏着色：Dwmapi 由 JNA 在运行时动态生成代理，接口方法无静态调用点，
# release 裁剪会删掉导致 Native.load 失败；连同 JNA 反射入口一起保留。
-keep interface zhiqiu.app.fileharbor.ui.theme.Dwmapi { *; }
-keep class com.sun.jna.** { *; }
-dontwarn com.sun.jna.**

# apk-parser：AndroidResourceDecoder 反射读写 BinaryXmlParser.locale 字段
-keepclassmembers class net.dongliu.apk.parser.parser.BinaryXmlParser {
    <fields>;
}

# sqlite-jdbc（androidx.sqlite 的 BundledSQLiteDriver）经 DriverManager + JNI 加载
-keep class org.sqlite.** { *; }
-keepclassmembers class * implements java.sql.Driver {
    <init>();
}

# native 方法只由原生侧按「类名 + 方法名 + 签名」绑定，字节码里没有任何调用点，
# 裁剪器会把它们当死代码整批删掉：实测 androidx.sqlite 的
# BundledSQLiteStatementKt.nativeBindBlob 被删后，libsqliteJni.dylib 的 RegisterNatives
# 直接抛 NoSuchMethodError，Room 建库即崩。
# 注意必须用 -keepclasseswithmembers（拦删除）；-keepclasseswithmembernames 只管改名，管不住删除。
-keepclasseswithmembers class * {
    native <methods>;
}

# ServiceLoader：ProGuard 不会同步改写 META-INF/services 里的实现类名，
# 这些类只有反射可达，不显式保留会被整类裁掉——编译和 debug 包都不报错，只有走到那条路径才炸。
# 实测被裁过的：coil 的 ktor 取图、ktor 的 JSON 内容协商、jadx 的 dex 输入插件、commons-logging 桥。
-keep class * implements java.security.Provider {
    <init>();
}
-keep class * implements java.nio.file.spi.FileSystemProvider {
    <init>();
}
-keep class * implements io.ktor.server.config.ConfigLoader {
    <init>();
}
-keep class * implements io.ktor.serialization.kotlinx.KotlinxSerializationExtensionProvider {
    <init>();
}
-keep class * implements coil3.util.FetcherServiceLoaderTarget {
    <init>();
}
-keep class * implements jadx.api.plugins.JadxPlugin {
    <init>();
}
-keep class * extends org.apache.commons.logging.LogFactory {
    <init>();
}
# Apache sshd 按类名反射装配签名算法与 JCE provider 注册表，实现类没有静态引用点。
# 实测 SunJCESecurityProviderRegistrar 被裁后 SshClient.setUpDefaultClient() 直接 CNFE。
-keep class * implements org.apache.sshd.common.util.security.SecurityProviderRegistrar {
    <init>();
}
-keep class * extends org.apache.sshd.common.util.security.AbstractSecurityProviderRegistrar {
    <init>();
}

# 以下都是 classpath 上不存在的可选集成，属于正常噪声：
# thrift / com.jetbrains.cef.remote 是 JCEF 远程模式（KCEF 本地模式用不到），
# 其余是按需分支：SWT 绑定、Android SSL、Spring 配置、BC 可选算法、各类可选压缩/日志后端。
-dontwarn org.apache.thrift.**
-dontwarn com.jetbrains.cef.remote.**
-dontwarn com.jogamp.**
-dontwarn jogamp.**
-dontwarn org.eclipse.swt.**
-dontwarn org.springframework.**
-dontwarn org.jboss.marshalling.**
-dontwarn com.google.protobuf.**
-dontwarn com.jcraft.jzlib.**
-dontwarn net.i2p.crypto.eddsa.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn android.**
-dontwarn org.apache.tomcat.jni.**
-dontwarn org.brotli.dec.**
-dontwarn javafx.**
-dontwarn com.sun.javafx.**
-dontwarn org.osgi.annotation.**
-dontwarn reactor.blockhound.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.bouncycastle.crypto.SecretWithEncapsulation
-dontwarn org.bouncycastle.crypto.generators.**
-dontwarn org.bouncycastle.crypto.kems.**
-dontwarn org.bouncycastle.crypto.params.**
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.bouncycastle.pqc.crypto.**
# Guava 用 VarHandle 多态签名（java.lang.invoke 里没有对应声明方法）
-dontwarn java.lang.invoke.VarHandle
-dontwarn java.lang.invoke.MethodHandle
# ktor 匿名类的 EnclosingMethod 指向被内联掉的私有方法，只影响反射元数据
-dontwarn io.ktor.network.sockets.**
# classpath 上没有 spring，ftpserver 的 spring 配置解析器是死代码
-dontwarn org.apache.ftpserver.config.spring.**

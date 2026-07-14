# 贡献指南（nativeeditor 编辑器模块）

## 开发环境

- JDK 17+
- Android Studio / IntelliJ IDEA（安装 Kotlin Multiplatform 插件）
- Gradle Kotlin DSL（无需手动安装 Gradle，使用项目内置 `./gradlew`）

## 构建命令

```bash
# 编译共享模块（含本编辑器）
./gradlew :shared:compileKotlin

# 桌面端运行预览
./gradlew :desktopApp:run

# Android 端构建
./gradlew :androidApp:assembleDebug
```

## 代码风格约定

- 本模块**未引入** ktlint / detekt / spotless 等静态检查工具，请自觉遵循
  [Kotlin 官方代码规范](https://kotlinlang.org/docs/coding-conventions.html)。
- **公开 API（`public`）需配套 KDoc**，说明类型职责、公开函数用途与关键参数含义。
- 仅模块内部使用的声明应标记为 `internal`（或文件内 `private`），避免对外暴露实现细节。
  默认可见性为 `public`，请勿无谓扩大 API 面。注意：`internal` 在 KMP 下**不能跨 source set**
  可见（如 `commonMain` 的 `internal` 无法被 `androidMain`/`jvmMain` 引用）。
- 用户可见文案使用资源字符串（`resources`），避免硬编码（i18n）。
- 调试用途的 `println` / `printStackTrace` 不应提交。

## 提交流程

- 分支命名建议：`feat/`、`fix/`、`refactor/` 等。
- 提交前确保 `:shared:compileKotlin`（及必要时的 `:desktopApp` / `:androidApp`）编译通过。
- Pull Request 描述请说明改动范围与验证方式。

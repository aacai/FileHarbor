# 主应用 -> 鸿蒙端一键同步入口。
# 每次改动主应用后运行本脚本，自动同步兼容层（资源/图标）与 UI 镜像源码。
# 用法：pwsh -NoProfile -ExecutionPolicy Bypass -File ohos/sync-from-main.ps1 [-FullUI]
#
# 默认只同步兼容层（资源 926 条 + 图标）：保证鸿蒙端可见的主应用文案/图标与主应用一致，
# 且不影响当前稳定的文件管理器页面构建。
# -FullUI 额外生成全量 UI 镜像源码（build/migrated-src/kotlin）并临时启用编译，
# 用于逐模块推进迁移时检验还差哪些业务依赖（当前约 6967 处，全部为第三方 JVM 库级联）。
# 系统性问题（资源/图标/java.io.File/Compose API 差异/ViewModel/Platform）已全部清零。

param([switch]$FullUI)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$ohosDir = $PSScriptRoot
& "$ohosDir\gen-compat.ps1"

if ($FullUI) {
    & "$ohosDir\migrate-ui.ps1"
    $bg = "$ohosDir\kuikly-shared\build.gradle.kts"
    $content = Get-Content $bg -Raw -Encoding UTF8
    $lines = @(
        '            kotlin.srcDirs("${projectDir}/../compat-migration")',
        '            kotlin.srcDirs("${projectDir}/build/migrated-src/kotlin")'
    )
    $commented = @(
        '            // kotlin.srcDirs("${projectDir}/../compat-migration")',
        '            // kotlin.srcDirs("${projectDir}/build/migrated-src/kotlin")'
    )
    for ($i = 0; $i -lt 2; $i++) {
        if ($content.Contains($commented[$i])) {
            $content = $content.Replace($commented[$i], $lines[$i])
        }
    }
    Set-Content $bg -Value $content -Encoding UTF8
    Write-Host '已启用全量 UI 镜像源码编译（检验业务依赖，完成后请改回注释以恢复稳定构建）'
}

Write-Host '同步完成。随后运行：pwsh -File ohos/build-hap.ps1 -BuildMode debug -Full'

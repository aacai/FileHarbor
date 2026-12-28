# 可重复的「主应用 Compose UI -> Kuikly Compose DSL」机械迁移脚本。
# 每次主应用 UI 改动后运行本脚本重新生成镜像源码，再运行 build-hap.ps1 -Full 即可同步。
# build.gradle.kts 已固定将 build/migrated-src/kotlin 纳入编译。

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$kuikly = "$PSScriptRoot\kuikly-shared"
$outRoot = "$kuikly\build\migrated-src\kotlin"

$sources = @(
    "$root\shared\src\commonMain\kotlin",
    "$root\okui\oink\src\commonMain\kotlin",
    "$root\okui\applewidgets-ui\src\commonMain\kotlin",
    "$root\codeeditor\src\commonMain\kotlin",
    "$root\switcher\src\commonMain\kotlin"
)

$uiPackages = @(
    'zhiqiu/app/fileharbor/AppVersion.kt',
    'zhiqiu/app/fileharbor/core',
    'zhiqiu/app/fileharbor/data',
    'zhiqiu/app/fileharbor/domain',
    'zhiqiu/app/fileharbor/util',
    'zhiqiu/app/fileharbor/ui',
    'zhiqiu/applewidgets/kmp/oink',
    'zhiqiu/applewidgets/kmp/theme',
    'zhiqiu/applewidgets/kmp/basic',
    'zhiqiu/applewidgets/kmp/layout',
    'zhiqiu/applewidgets/kmp/responsive',
    'zhiqiu/applewidgets/kmp/nav',
    'zhiqiu/applewidgets/kmp/primitives',
    'zhiqiu/applewidgets/kmp/data',
    'zhiqiu/applewidgets/kmp/overlay',
    'zhiqiu/applewidgets/kmp/form',
    'zhiqiu/app/fileharbor/codeeditor',
    'zhiqiu/codeeditor',
    'zhiqiu/switcher',
    'com/mikepenz'
)

function Rewrite-Imports([string]$text) {
    # androidx.compose.runtime.* 保持官方 runtime，其余映射到 Kuikly Compose
    # 资源(org.jetbrains.compose.resources)、图标(androidx.compose.material.icons)、
    # java.io.File 由 compat 兼容层提供，无需重写
    $text = $text -replace 'import androidx\.compose\.(?!runtime\.|material\.icons\.|ui\.graphics\.vector\.)', 'import com.tencent.kuikly.compose.'
    return $text
}

if (Test-Path $outRoot) {
    Get-ChildItem $outRoot -Recurse -File | Remove-Item -Force
}
New-Item -ItemType Directory -Force -Path $outRoot | Out-Null

$count = 0
foreach ($from in $sources) {
    if (-not (Test-Path $from)) { continue }
    Get-ChildItem $from -Recurse -Filter '*.kt' | ForEach-Object {
        $rel = $_.FullName.Substring($from.Length).TrimStart('\').Replace('\', '/')
        $matched = $uiPackages | Where-Object { $rel.StartsWith($_ + '/') -or $rel -eq $_ }
        if (-not $matched) { return }
        $target = Join-Path $outRoot $rel
        $dir = Split-Path -Parent $target
        New-Item -ItemType Directory -Force -Path $dir | Out-Null
        $text = Rewrite-Imports (Get-Content $_.FullName -Raw -Encoding UTF8)
        Set-Content $target -Value $text -Encoding UTF8
        $count++
    }
}
Write-Host "已生成 $count 个迁移文件到 $outRoot"

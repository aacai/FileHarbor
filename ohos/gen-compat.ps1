# 从主应用自动生成鸿蒙侧兼容层（资源 + 图标）：
# - Res.string（926 条）+ stringResource/getString
# - androidx.compose.material.icons.Icons（自动扫描主应用实际引用）
# 每次主应用 strings.xml 或图标引用改动后运行本脚本即可自动同步。
# java.io.File 兼容层为固定手写文件 compat/java/io/File.kt，不在本脚本覆盖。

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$compat = "$PSScriptRoot\compat-migration"
$appKotlin = "$root\shared\src\commonMain\kotlin"

function Read-Strings([string]$xmlPath) {
    $map = @{}
    if (-not (Test-Path $xmlPath)) { return $map }
    [xml]$doc = Get-Content $xmlPath -Raw -Encoding UTF8
    foreach ($node in $doc.resources.string) {
        $name = $node.GetAttribute('name')
        if ($name) { $map[$name] = $node.InnerText }
    }
    return $map
}

function Escape-Kotlin([string]$s) {
    return $s.Replace('\', '\\').Replace('"', '\"').Replace('$', '\$').Replace("`n", '\n').Replace("`r", '\r').Replace("`t", '\t')
}

# ---- 1. 资源 ----
$default = Read-Strings "$root\shared\src\commonMain\composeResources\values\strings.xml"
$zh = Read-Strings "$root\shared\src\commonMain\composeResources\values-zh\strings.xml"

$resDir = "$compat\fileharbor\shared\generated\resources"
New-Item -ItemType Directory -Force -Path $resDir | Out-Null
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine('package fileharbor.shared.generated.resources')
[void]$sb.AppendLine()
[void]$sb.AppendLine('import org.jetbrains.compose.resources.StringResource')
[void]$sb.AppendLine()
[void]$sb.AppendLine('object Res {')
[void]$sb.AppendLine('    object string {')
foreach ($key in ($default.Keys | Sort-Object)) {
    $en = Escape-Kotlin $default[$key]
    $zhVal = if ($zh.ContainsKey($key)) { Escape-Kotlin $zh[$key] } else { $en }
    [void]$sb.AppendLine("        val $key = StringResource(`"$en`", `"$zhVal`")")
}
[void]$sb.AppendLine('    }')
[void]$sb.AppendLine('}')
# Compose resources 同时生成顶层别名 import fileharbor.shared.generated.resources.<key>
foreach ($key in ($default.Keys | Sort-Object)) {
    [void]$sb.AppendLine("val $key = Res.string.$key")
}
Set-Content "$resDir\Res.kt" -Value $sb.ToString() -Encoding UTF8

$resPkgDir = "$compat\org\jetbrains\compose\resources"
New-Item -ItemType Directory -Force -Path $resPkgDir | Out-Null
@'
package org.jetbrains.compose.resources

import androidx.compose.runtime.Composable

class StringResource(val en: String, val zh: String) {
    companion object {
        var locale: String = "zh"
    }
    fun resolve(): String = if (locale == "zh") zh else en
}

fun getString(resource: StringResource, vararg formatArgs: Any?): String {
    val raw = resource.resolve()
    if (formatArgs.isEmpty()) return raw
    var result = Regex("%(\\d+)\\$[sd]").replace(raw) { m ->
        val idx = m.groupValues[1].toIntOrNull()?.minus(1) ?: -1
        if (idx in formatArgs.indices) formatArgs[idx].toString() else m.value
    }
    var i = 0
    result = Regex("%[sd]").replace(result) { m ->
        if (i < formatArgs.size) formatArgs[i++].toString() else m.value
    }
    return result
}

@Composable
fun stringResource(resource: StringResource, vararg formatArgs: Any?): String =
    getString(resource, *formatArgs)
'@ | Set-Content "$resPkgDir\Resources.kt" -Encoding UTF8

# ---- 2. 图标（自动扫描 Icons.<group>.<name> 与 import 包路径）----
$groups = @{}
$pkgIcons = @{}   # "filled" -> set(name), "outlined" -> ..., "automirrored.filled" -> ...
$allKt = Get-ChildItem $appKotlin -Recurse -Filter '*.kt'
foreach ($f in $allKt) {
    $txt = Get-Content $f.FullName -Raw -Encoding UTF8
    foreach ($m in [regex]::Matches($txt, 'Icons\.([A-Za-z]+)\.([A-Za-z0-9_]+)')) {
        $g = $m.Groups[1].Value; $n = $m.Groups[2].Value
        if (-not $groups.ContainsKey($g)) { $groups[$g] = [System.Collections.Generic.SortedSet[string]]::new() }
        [void]$groups[$g].Add($n)
    }
    foreach ($m in [regex]::Matches($txt, 'import androidx\.compose\.material\.icons\.([a-z.]+)\.([A-Za-z0-9_]+)')) {
        $p = $m.Groups[1].Value; $n = $m.Groups[2].Value
        if (-not $pkgIcons.ContainsKey($p)) { $pkgIcons[$p] = [System.Collections.Generic.SortedSet[string]]::new() }
        [void]$pkgIcons[$p].Add($n)
    }
}
# 把包路径里的图标也并入 Icons 对象的对应组（filled/Filled、outlined/Outlined、AutoMirrored.Filled 等）
foreach ($p in $pkgIcons.Keys) {
    $groupName = switch -Regex ($p) {
        '^automirrored\.filled$' { 'AutoMirroredFilled' }
        '^automirrored\.outlined$' { 'AutoMirroredOutlined' }
        '^filled$' { 'filled' }
        '^outlined$' { 'outlined' }
        default { $p }
    }
    if (-not $groups.ContainsKey($groupName)) { $groups[$groupName] = [System.Collections.Generic.SortedSet[string]]::new() }
    foreach ($n in $pkgIcons[$p]) { [void]$groups[$groupName].Add($n) }
}

$vdir = "$compat\androidx\compose\ui\graphics\vector"
$idir = "$compat\androidx\compose\material\icons"
New-Item -ItemType Directory -Force -Path $vdir,$idir | Out-Null
@'
package androidx.compose.ui.graphics.vector

class ImageVector(val name: String = "")
'@ | Set-Content "$vdir\ImageVector.kt" -Encoding UTF8

$ib = New-Object System.Text.StringBuilder
[void]$ib.AppendLine('package androidx.compose.material.icons')
[void]$ib.AppendLine()
[void]$ib.AppendLine('import androidx.compose.ui.graphics.vector.ImageVector')
[void]$ib.AppendLine()
[void]$ib.AppendLine('object Icons {')
foreach ($g in ($groups.Keys | Sort-Object)) {
    if ($g -in @('AutoMirroredFilled', 'AutoMirroredOutlined', 'AutoMirrored')) { continue }
    [void]$ib.AppendLine("    object $g {")
    foreach ($n in $groups[$g]) {
        [void]$ib.AppendLine("        val $n = ImageVector(`"$g.$n`")")
    }
    [void]$ib.AppendLine('    }')
}
# AutoMirrored.Filled / AutoMirrored.Outlined 嵌套对象（供 Icons.AutoMirrored.Filled.X 访问）
[void]$ib.AppendLine('    object AutoMirrored {')
foreach ($sub in @('Filled','Outlined')) {
    $srcKey = if ($sub -eq 'Filled') { 'AutoMirroredFilled' } else { 'AutoMirroredOutlined' }
    [void]$ib.AppendLine("        object $sub {")
    if ($groups.ContainsKey($srcKey)) {
        foreach ($n in $groups[$srcKey]) { [void]$ib.AppendLine("            val $n = ImageVector(`"AutoMirrored.$sub.$n`")") }
    }
    [void]$ib.AppendLine('        }')
}
[void]$ib.AppendLine('    }')
[void]$ib.AppendLine('}')
Set-Content "$idir\Icons.kt" -Value $ib.ToString() -Encoding UTF8

# 生成小写包路径顶层图标：import androidx.compose.material.icons.filled.Close 等
foreach ($p in $pkgIcons.Keys) {
    $pkgDir = Join-Path $idir ($p.Replace('.', '\'))
    New-Item -ItemType Directory -Force -Path $pkgDir | Out-Null
    $pb = New-Object System.Text.StringBuilder
    [void]$pb.AppendLine("package androidx.compose.material.icons.$p")
    [void]$pb.AppendLine()
    [void]$pb.AppendLine('import androidx.compose.ui.graphics.vector.ImageVector')
    [void]$pb.AppendLine()
    foreach ($n in $pkgIcons[$p]) {
        [void]$pb.AppendLine("val $n = ImageVector(`"$p.$n`")")
    }
    Set-Content "$pkgDir\Icons.kt" -Value $pb.ToString() -Encoding UTF8
}

Write-Host "已生成 $($default.Count) 条字符串资源、$($groups.Count) 组 Icons 对象、$($pkgIcons.Count) 个图标包路径到 $compat"

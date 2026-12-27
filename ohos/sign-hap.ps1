Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

# 用 OpenHarmony SDK 自带的公共调试签名材料（OpenHarmony.p12）给 HAP 签名，
# 等价于安卓出厂 debug.keystore：VSCode task 一键出带签名 HAP，无需登录 DevEco/华为账号。
# 注意：这是 OpenHarmony 公共测试签名，仅适用于 OpenHarmony 系统/开发板或仅要求签名完整性的场景；
# HarmonyOS 商用真机需要 AGC 签发的调试证书与绑定设备 UDID 的 profile（DevEco 自动签名）。

$devEcoHome = 'D:\soft-tool\DevEco Studio'
$lib = "$devEcoHome\sdk\default\openharmony\toolchains\lib"
$java = "$devEcoHome\jbr\bin\java.exe"
$keytool = "$devEcoHome\jbr\bin\keytool.exe"
$jar = "$lib\hap-sign-tool.jar"
$p12 = "$lib\OpenHarmony.p12"
$p12Pwd = '123456'

$ohosDir = $PSScriptRoot
$outDir = "$ohosDir\ohosApp\entry\build\default\outputs\default"
$unsigned = "$outDir\entry-default-unsigned.hap"
$signed = "$outDir\entry-default-signed.hap"
$matDir = "$ohosDir\signing"
New-Item -ItemType Directory -Force -Path $matDir | Out-Null

if (-not (Test-Path $unsigned)) {
    throw "未找到未签名 HAP：$unsigned，请先运行 hvigorw assembleHap"
}

$env:JAVA_TOOL_OPTIONS = '-Duser.language=en -Duser.country=US'
try {
    $tpl = Get-Content "$lib\UnsgnedDebugProfileTemplate.json" -Raw -Encoding UTF8 | ConvertFrom-Json
    $appJson = Get-Content "$ohosDir\ohosApp\AppScope\app.json5" -Raw -Encoding UTF8
    if ($appJson -match '"bundleName"\s*:\s*"([^"]+)"') {
        $bundleName = $Matches[1]
    } else {
        throw '无法从 AppScope/app.json5 解析 bundleName'
    }

    # 应用证书链 = 模板开发证书（由 Application CA 签发）+ 中间 CA + 根 CA
    $ca = (& $keytool -exportcert -rfc -alias 'openharmony application ca' -keystore $p12 -storetype pkcs12 -storepass $p12Pwd 2>$null) -join "`n"
    $root = (& $keytool -exportcert -rfc -alias 'openharmony application root ca' -keystore $p12 -storetype pkcs12 -storepass $p12Pwd 2>$null) -join "`n"
    $appChain = @($tpl.'bundle-info'.'development-certificate'.Trim(), $ca.Trim(), $root.Trim()) -join "`n"
    Set-Content "$matDir\app-chain.cer" -Value $appChain -Encoding UTF8

    # 生成对应本工程 bundleName 的调试 profile 并签名
    $tpl.'bundle-info'.'bundle-name' = $bundleName
    $tpl.validity.'not-before' = 1700000000
    $tpl.validity.'not-after' = 2000000000
    $tpl | ConvertTo-Json -Depth 10 | Set-Content "$matDir\profile.json" -Encoding UTF8

    & $java -jar $jar sign-profile `
        -mode localSign -keyAlias 'openharmony application profile debug' -keyPwd $p12Pwd `
        -profileCertFile "$lib\OpenHarmonyProfileDebug.pem" -inFile "$matDir\profile.json" `
        -signAlg SHA256withECDSA -keystoreFile $p12 -keystorePwd $p12Pwd `
        -outFile "$matDir\profile.p7b" 2>&1 | Select-Object -Last 3
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    & $java -jar $jar sign-app `
        -mode localSign -keyAlias 'openharmony application release' -keyPwd $p12Pwd `
        -appCertFile "$matDir\app-chain.cer" -profileFile "$matDir\profile.p7b" `
        -inFile $unsigned -signAlg SHA256withECDSA -keystoreFile $p12 -keystorePwd $p12Pwd `
        -outFile $signed 2>&1 | Select-Object -Last 3
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    & $java -jar $jar verify-app -inFile $signed `
        -outCertChain "$matDir\_outcert.cer" -outProfile "$matDir\_outprofile.p7b" 2>&1 | Select-Object -Last 3
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Write-Host "已签名：$signed"
} finally {
    Remove-Item Env:JAVA_TOOL_OPTIONS -ErrorAction SilentlyContinue
}

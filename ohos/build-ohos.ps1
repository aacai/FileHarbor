Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

if (-not $env:OHOS_SDK_HOME) {
    throw '请先设置 OHOS_SDK_HOME 指向 DevEco 的 openharmony SDK 目录'
}

.\gradlew.bat :kuikly-shared:linkDebugSharedOhosArm64
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$out = 'kuikly-shared/build/bin/ohosArm64/sharedDebugShared'
New-Item -ItemType Directory -Force -Path 'ohosApp/entry/libs/arm64-v8a', 'ohosApp/entry/src/main/cpp/thirdparty/biz_entry' | Out-Null
Copy-Item "$out/libshared.so" 'ohosApp/entry/libs/arm64-v8a/' -Force
Copy-Item "$out/libshared_api.h" 'ohosApp/entry/src/main/cpp/thirdparty/biz_entry/' -Force
Write-Host '已同步 libshared.so 与 libshared_api.h 到 ohosApp/entry'

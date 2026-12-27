Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$devEcoHome = 'D:\soft-tool\DevEco Studio'
if (-not $env:OHOS_SDK_HOME) {
    $env:OHOS_SDK_HOME = "$devEcoHome\sdk\default\openharmony"
}
# Kuikly 的 Kotlin 2.0.21-KBA 编译器无法解析 DevEco JBR 25 的版本号，须用 JDK 17
$jdk17 = 'C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
if (Test-Path $jdk17) {
    $env:JAVA_HOME = $jdk17
    $env:PATH = "$jdk17\bin;$env:PATH"
}

.\gradlew.bat :kuikly-shared:linkDebugSharedOhosArm64
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$out = 'kuikly-shared/build/bin/ohosArm64/sharedDebugShared'
New-Item -ItemType Directory -Force -Path 'ohosApp/entry/libs/arm64-v8a', 'ohosApp/entry/src/main/cpp/thirdparty/biz_entry' | Out-Null
Copy-Item "$out/libshared.so" 'ohosApp/entry/libs/arm64-v8a/' -Force
Copy-Item "$out/libshared_api.h" 'ohosApp/entry/src/main/cpp/thirdparty/biz_entry/' -Force
Write-Host '已同步 libshared.so 与 libshared_api.h 到 ohosApp/entry'

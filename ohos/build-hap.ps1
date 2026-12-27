param(
    [ValidateSet('debug', 'release')]
    [string]$BuildMode = 'debug',
    [switch]$Full
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$devEcoHome = 'D:\soft-tool\DevEco Studio'
$env:DEVECO_SDK_HOME = "$devEcoHome\sdk"
$env:OHOS_SDK_HOME = "$devEcoHome\sdk\default\openharmony"
if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = "$devEcoHome\jbr"
}
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

$ohosDir = $PSScriptRoot
$hvigorw = 'D:\soft-tool\DevEco Studio\tools\hvigor\bin\hvigorw.bat'

if ($Full) {
    & "$ohosDir\build-ohos.ps1"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

Set-Location "$ohosDir\ohosApp"
& $hvigorw assembleHap --mode module -p product=default -p "buildMode=$BuildMode" --no-daemon
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

& "$ohosDir\sign-hap.ps1"
exit $LASTEXITCODE

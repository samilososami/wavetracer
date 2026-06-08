$ErrorActionPreference = "Stop"

$Project = Split-Path -Parent $MyInvocation.MyCommand.Path
$Sdk = "C:\Users\samil\AppData\Local\Android\Sdk"
$BuildTools = Join-Path $Sdk "build-tools\35.0.0"
$AndroidJar = Join-Path $Sdk "platforms\android-35\android.jar"
$Build = Join-Path $Project "build"
$Generated = Join-Path $Build "gen"
$Classes = Join-Path $Build "classes"
$Dex = Join-Path $Build "dex"
$CompiledResources = Join-Path $Build "compiled-res.zip"
$UnsignedApk = Join-Path $Build "WaveTracer-unsigned.apk"
$AlignedApk = Join-Path $Build "WaveTracer-aligned.apk"
$SignedApk = Join-Path $Build "WaveTracer.apk"
$DebugKeystore = Join-Path $env:USERPROFILE ".android\debug.keystore"

function Assert-LastExitCode($Step) {
    if ($LASTEXITCODE -ne 0) {
        throw "$Step failed with exit code $LASTEXITCODE"
    }
}

Remove-Item -LiteralPath $Build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $Generated, $Classes, $Dex | Out-Null

& (Join-Path $BuildTools "aapt2.exe") compile --dir (Join-Path $Project "res") -o $CompiledResources
Assert-LastExitCode "aapt2 compile"
& (Join-Path $BuildTools "aapt2.exe") link `
    -o $UnsignedApk `
    -I $AndroidJar `
    --manifest (Join-Path $Project "AndroidManifest.xml") `
    --java $Generated `
    --min-sdk-version 23 `
    --target-sdk-version 35 `
    --version-code 22 `
    --version-name 1.21 `
    -A (Join-Path $Project "assets") `
    $CompiledResources
Assert-LastExitCode "aapt2 link"

$JavaSources = @()
$JavaSources += Get-ChildItem -Path $Generated -Recurse -Filter "*.java" | ForEach-Object FullName
$JavaSources += Get-ChildItem -Path (Join-Path $Project "src\main\java") -Recurse -Filter "*.java" | ForEach-Object FullName

javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $AndroidJar -d $Classes $JavaSources
Assert-LastExitCode "javac"

$ClassFiles = Get-ChildItem -Path $Classes -Recurse -Filter "*.class" | ForEach-Object FullName
& (Join-Path $BuildTools "d8.bat") --lib $AndroidJar --output $Dex $ClassFiles
Assert-LastExitCode "d8"

Push-Location $Dex
try {
    jar uf $UnsignedApk "classes.dex"
    Assert-LastExitCode "jar"
} finally {
    Pop-Location
}

& (Join-Path $BuildTools "zipalign.exe") -f 4 $UnsignedApk $AlignedApk
Assert-LastExitCode "zipalign"

if (-not (Test-Path $DebugKeystore)) {
    New-Item -ItemType Directory -Force (Split-Path -Parent $DebugKeystore) | Out-Null
    keytool -genkeypair `
        -keystore $DebugKeystore `
        -storepass android `
        -keypass android `
        -alias androiddebugkey `
        -keyalg RSA `
        -keysize 2048 `
        -validity 10000 `
        -dname "CN=Android Debug,O=Android,C=US"
    Assert-LastExitCode "keytool"
}

& (Join-Path $BuildTools "apksigner.bat") sign `
    --ks $DebugKeystore `
    --ks-pass pass:android `
    --key-pass pass:android `
    --out $SignedApk `
    $AlignedApk
Assert-LastExitCode "apksigner sign"

$AdbArgs = @()
if ($env:ADB_SERIAL) {
    $AdbArgs = @("-s", $env:ADB_SERIAL)
}

& (Join-Path $BuildTools "apksigner.bat") verify --verbose $SignedApk
Assert-LastExitCode "apksigner verify"
adb @AdbArgs install -r $SignedApk
Assert-LastExitCode "adb install"

Write-Host "APK: $SignedApk"

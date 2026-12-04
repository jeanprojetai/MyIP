param([switch]$Release)
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\openjdk\jdk-21.0.8' }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
Push-Location $project
try {
    & .\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
    if ($LASTEXITCODE -ne 0) { throw 'Échec de la compilation ou du lint' }
    New-Item -ItemType Directory -Force -Path 'artifacts' | Out-Null
    Copy-Item -LiteralPath 'app\build\outputs\apk\debug\app-debug.apk' -Destination 'artifacts\MyIP-1.0.0.apk'
    if ($Release) {
        & .\gradlew.bat :app:assembleRelease
        if ($LASTEXITCODE -ne 0) { throw 'Échec de la compilation release' }
    }
    Write-Output 'APK de développement installable : artifacts\MyIP-1.0.0.apk'
} finally { Pop-Location }

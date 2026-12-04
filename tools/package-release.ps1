$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$version = [regex]::Match((Get-Content (Join-Path $project 'app\build.gradle') -Raw), "versionName '([^']+)'").Groups[1].Value
if (-not $version) { throw 'Version Android introuvable' }
$apk = Join-Path $project "artifacts\MyIP-$version.apk"
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\openjdk\jdk-21.0.8' }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$signing = Join-Path $project 'artifacts\signing'
$keystore = Join-Path $signing 'myip-release.jks'
$passwordFile = Join-Path $signing 'password.txt'
New-Item -ItemType Directory -Force -Path $signing | Out-Null
if (-not (Test-Path -LiteralPath $keystore)) {
    if (Test-Path -LiteralPath $passwordFile) { throw 'Mot de passe présent sans clé : vérifier artifacts/signing avant de continuer' }
    $bytes = [byte[]]::new(32)
    [System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
    [Convert]::ToBase64String($bytes) | Set-Content -LiteralPath $passwordFile -NoNewline
    $env:MYIP_SIGNING_PASSWORD = Get-Content -LiteralPath $passwordFile -Raw
    & (Join-Path $env:JAVA_HOME 'bin\keytool.exe') -genkeypair -keystore $keystore -storepass:env MYIP_SIGNING_PASSWORD -keypass:env MYIP_SIGNING_PASSWORD -alias myip -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=MyIP, O=jeanprojetai'
    if ($LASTEXITCODE -ne 0) { throw 'Génération de la clé impossible' }
}
$env:MYIP_SIGNING_PASSWORD = Get-Content -LiteralPath $passwordFile -Raw
Push-Location $project
try {
    & .\gradlew.bat :app:assembleRelease
    if ($LASTEXITCODE -ne 0) { throw 'Échec de la compilation release' }
    $buildTools = Join-Path $env:ANDROID_HOME 'build-tools\35.0.0'
    & (Join-Path $buildTools 'zipalign.exe') -f -p 4 'app\build\outputs\apk\release\app-release-unsigned.apk' 'artifacts\myip-aligned.apk'
    if ($LASTEXITCODE -ne 0) { throw 'Alignement impossible' }
    & (Join-Path $buildTools 'apksigner.bat') sign --ks $keystore --ks-key-alias myip --ks-pass env:MYIP_SIGNING_PASSWORD --key-pass env:MYIP_SIGNING_PASSWORD --out $apk 'artifacts\myip-aligned.apk'
    if ($LASTEXITCODE -ne 0) { throw 'Signature impossible' }
    & (Join-Path $buildTools 'apksigner.bat') verify --verbose $apk
    if ($LASTEXITCODE -ne 0) { throw 'Vérification de signature impossible' }
    Get-FileHash -Algorithm SHA256 -LiteralPath $apk | Select-Object Algorithm,Hash
} finally {
    Remove-Item Env:MYIP_SIGNING_PASSWORD -ErrorAction SilentlyContinue
    Pop-Location
}

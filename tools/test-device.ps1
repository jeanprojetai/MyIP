param([Parameter(Mandatory=$true)][string]$Serial)
$ErrorActionPreference = 'Stop'
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
$project = Split-Path -Parent $PSScriptRoot
Push-Location $project
try {
    & $adb -s $Serial install -r 'app\build\outputs\apk\debug\app-debug.apk'
    if ($LASTEXITCODE -ne 0) { throw 'Installation app impossible' }
    & $adb -s $Serial install -r 'app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk'
    if ($LASTEXITCODE -ne 0) { throw 'Installation des tests impossible' }
    $result = & $adb -s $Serial shell am instrument -w 'fr.jeanprojetai.myip.debug.test/fr.jeanprojetai.myip.SmokeInstrumentation'
    $result | Write-Output
    if (($result -join "`n") -notmatch 'PASS:') { throw 'Échec des tests sur appareil' }
    & $adb -s $Serial shell am start -W -n 'fr.jeanprojetai.myip.debug/fr.jeanprojetai.myip.MainActivity'
} finally { Pop-Location }

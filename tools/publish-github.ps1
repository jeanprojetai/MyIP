param([switch]$CreateRelease, [string]$NotesFile)
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$version = [regex]::Match((Get-Content (Join-Path $project 'app\build.gradle') -Raw), "versionName '([^']+)'").Groups[1].Value
if (-not $version) { throw 'Version Android introuvable' }
$releaseTag = "v$version"
$assetName = "MyIP-$version.apk"
$env:GCM_INTERACTIVE = 'Never'
Push-Location $project
try {
    $raw = "protocol=https`nhost=github.com`n`n" | git credential fill
    if ($LASTEXITCODE -ne 0) { throw 'Authentification GitHub locale indisponible' }
    $credential = @{}
    foreach ($entry in $raw) { if ($entry -match '^([^=]+)=(.*)$') { $credential[$matches[1]] = $matches[2] } }
    if (-not $credential['password']) { throw 'Aucun identifiant GitHub disponible' }
    $headers = @{ Authorization = ('Bearer ' + $credential['password']); Accept = 'application/vnd.github+json'; 'X-GitHub-Api-Version' = '2022-11-28' }
    $profile = Invoke-RestMethod -Uri 'https://api.github.com/user' -Headers $headers
    if ($profile.login -ne 'jeanprojetai') { throw 'Le compte GitHub doit être jeanprojetai' }
    $repoUrl = 'https://api.github.com/repos/jeanprojetai/MyIP'
    try { $repo = Invoke-RestMethod -Uri $repoUrl -Headers $headers }
    catch {
        if ([int]$_.Exception.Response.StatusCode -ne 404) { throw }
        $body = @{ name = 'MyIP'; description = 'Android natif : IP publique, localisation approximative, historique privé et cinq thèmes. Sans publicité ni compte.'; private = $false; auto_init = $false } | ConvertTo-Json
        $repo = Invoke-RestMethod -Method Post -Uri 'https://api.github.com/user/repos' -Headers $headers -ContentType 'application/json; charset=utf-8' -Body $body
    }
    $remote = git remote get-url origin 2>$null
    if (-not $remote) { git remote add origin $repo.clone_url }
    elseif ($remote -ne $repo.clone_url) { throw 'Le remote origin ne correspond pas au dépôt attendu' }
    git push -u origin main
    if ($LASTEXITCODE -ne 0) { throw 'Publication Git impossible' }
    Write-Output $repo.html_url
    if ($CreateRelease) {
        $apk = Join-Path $project "artifacts\$assetName"
        if (-not (Test-Path -LiteralPath $apk)) { throw 'Générer la release signée avant de publier' }
        $tag = git tag -l $releaseTag
        if (-not $tag) { git tag $releaseTag }
        git push origin $releaseTag
        if ($LASTEXITCODE -ne 0) { throw 'Publication du tag impossible' }
        try { $release = Invoke-RestMethod -Uri "$repoUrl/releases/tags/$releaseTag" -Headers $headers }
        catch {
            if ([int]$_.Exception.Response.StatusCode -ne 404) { throw }
            $notes = if ($NotesFile) { Get-Content -LiteralPath $NotesFile -Raw } else { "MyIP $version · Android 8.0+. APK optimisé et signé. Détails et confidentialité dans le README." }
            $body = @{ tag_name = $releaseTag; name = "MyIP $version"; body = $notes; draft = $false; prerelease = $false } | ConvertTo-Json
            $release = Invoke-RestMethod -Method Post -Uri "$repoUrl/releases" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body $body
        }
        if (-not ($release.assets | Where-Object name -eq $assetName)) {
            $uploadUrl = ($release.upload_url -replace '\{.*$', '') + '?name=' + $assetName
            $asset = Invoke-RestMethod -Method Post -Uri $uploadUrl -Headers $headers -ContentType 'application/vnd.android.package-archive' -InFile $apk
            Write-Output $asset.browser_download_url
        }
        Write-Output $release.html_url
    }
} finally { $credential = $null; $raw = $null; $headers = $null; Pop-Location }

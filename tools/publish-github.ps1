param([switch]$CreateRelease)
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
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
        $apk = Join-Path $project 'artifacts\MyIP-1.0.0.apk'
        if (-not (Test-Path -LiteralPath $apk)) { throw 'Générer la release signée avant de publier' }
        git tag -l v1.0.0 | Out-Null
        $tag = git rev-parse --verify refs/tags/v1.0.0 2>$null
        if (-not $tag) { git tag v1.0.0 }
        git push origin v1.0.0
        if ($LASTEXITCODE -ne 0) { throw 'Publication du tag impossible' }
        try { $release = Invoke-RestMethod -Uri "$repoUrl/releases/tags/v1.0.0" -Headers $headers }
        catch {
            if ([int]$_.Exception.Response.StatusCode -ne 404) { throw }
            $body = @{ tag_name = 'v1.0.0'; name = 'MyIP 1.0.0'; body = "Première version Android native en français : IP publique IPv4/IPv6, localisation approximative, opérateur, copie/partage, carte, historique local supprimable et 5 thèmes.`n`nAPK release optimisé et signé, Android 8.0+. Sans publicité, sans compte, sans GPS. 20 vérifications automatisées réussies sur Samsung Galaxy S23 Ultra ; recherche réelle et interface vérifiées sur la release.`n`nInstaller le fichier APK ci-dessous. Sources, instructions et confidentialité dans le README."; draft = $false; prerelease = $false } | ConvertTo-Json
            $release = Invoke-RestMethod -Method Post -Uri "$repoUrl/releases" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body $body
        }
        if (-not ($release.assets | Where-Object name -eq 'MyIP-1.0.0.apk')) {
            $uploadUrl = ($release.upload_url -replace '\{.*$', '') + '?name=MyIP-1.0.0.apk'
            $asset = Invoke-RestMethod -Method Post -Uri $uploadUrl -Headers $headers -ContentType 'application/vnd.android.package-archive' -InFile $apk
            Write-Output $asset.browser_download_url
        }
        Write-Output $release.html_url
    }
} finally { $credential = $null; $raw = $null; $headers = $null; Pop-Location }

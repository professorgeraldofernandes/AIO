param(
  [string]$VersionFile = (Join-Path $PSScriptRoot '..\VERSION')
)

$version = (Get-Content $VersionFile -Raw).Trim()
if ($version -notmatch '^(\d+)\.(\d+)\.(\d+)$') {
  throw "VERSION invalido: $version"
}
$major = [int]$Matches[1]
$minor = [int]$Matches[2]
$patch = [int]$Matches[3]
$versionCode = ($major * 10000) + ($minor * 100) + $patch

$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

$androidFiles = @(
  (Join-Path $root 'android\app-analog\build.gradle.kts'),
  (Join-Path $root 'android\app-plot\build.gradle.kts')
)
foreach ($file in $androidFiles) {
  $content = [System.IO.File]::ReadAllText($file)
  $content = [System.Text.RegularExpressions.Regex]::Replace($content, 'versionCode\s*=\s*\d+', ('versionCode = {0}' -f $versionCode))
  $content = [System.Text.RegularExpressions.Regex]::Replace($content, 'versionName\s*=\s*"[^"]+"', ('versionName = "{0}"' -f $version))
  [System.IO.File]::WriteAllText($file, $content, $utf8NoBom)
}

$packageJsonPath = Join-Path $root 'desktop\aio-scada-desktop\package.json'
$packageJson = Get-Content $packageJsonPath -Raw | ConvertFrom-Json
$packageJson.version = $version
$json = $packageJson | ConvertTo-Json -Depth 20
[System.IO.File]::WriteAllText($packageJsonPath, $json, $utf8NoBom)

Write-Host "Version synced to $version (versionCode $versionCode)."
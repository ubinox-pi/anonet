param(
    [string]$Version = "2.0.0",
    [string]$JarPath = ""
)

$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($JarPath)) {
    $jarFile = Get-ChildItem "target\\anonet-client-*.jar" |
        Where-Object { $_.Name -notlike "original-*" } |
        Select-Object -First 1
    if ($null -eq $jarFile) {
        throw "Could not locate a packaged ANONET JAR under target\\. Run the Maven package build first."
    }
}
else {
    if (-not (Test-Path $JarPath)) {
        throw "JAR not found at $JarPath. Run the Maven package build first."
    }
    $jarFile = Get-Item $JarPath
}

$outputDir = "dist\\windows"
$assetPath = Join-Path $outputDir "anonet-windows-x64.zip"

New-Item -ItemType Directory -Force -Path $outputDir | Out-Null

$stage = Join-Path $outputDir ([Guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $stage | Out-Null
try {
    Copy-Item -LiteralPath $jarFile.FullName -Destination $stage
    jpackage `
  --type app-image `
  --name ANONET `
  --dest $outputDir `
  --input $stage `
  --main-jar $jarFile.Name `
  --main-class com.anonet.anonetclient.Launcher `
  --app-version $Version `
  --vendor ANONET `
  --description "Encrypted local and internet file transfers" `
  --icon src\\main\\resources\\anonet.ico

    if ($LASTEXITCODE -ne 0) { throw "Packaging failed" }
} finally {
    Remove-Item -LiteralPath $stage -Recurse -Force
}

if (Test-Path $assetPath) {
    Remove-Item -LiteralPath $assetPath -Force
}

Compress-Archive -Path (Join-Path $outputDir "ANONET") -DestinationPath $assetPath -Force

Write-Host "Created package: $assetPath"

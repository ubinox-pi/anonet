param(
    [string]$Version = "1.0.0",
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

jpackage `
  --type app-image `
  --name ANONET `
  --dest $outputDir `
  --input target `
  --main-jar $jarFile.Name `
  --main-class com.anonet.anonetclient.Launcher `
  --app-version $Version `
  --vendor ANONET `
  --description "Anonymous peer-to-peer encrypted file transfer" `
  --icon src\\main\\resources\\anonet.ico

if (Test-Path $assetPath) {
    Remove-Item -LiteralPath $assetPath -Force
}

Compress-Archive -Path (Join-Path $outputDir "ANONET") -DestinationPath $assetPath -Force

Write-Host "Created package: $assetPath"

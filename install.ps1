$ErrorActionPreference = "Stop"

$Repo = "sunandar3221/jasthon"
$Version = if ($env:JASTHON_VERSION) { $env:JASTHON_VERSION } else { "latest" }
$InstallDir = "$env:LOCALAPPDATA\Jasthon"
$ArchiveName = "jasthon-windows-x64.zip"

Write-Host "=== Jasthon Installer (Windows) ===" -ForegroundColor Cyan

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: Java tidak ditemukan!" -ForegroundColor Red
    Write-Host "Install Java 21 terlebih dahulu: winget install EclipseAdoptium.Temurin.21.JDK"
    exit 1
}

$Url = if ($Version -eq "latest") {
    "https://github.com/$Repo/releases/latest/download/$ArchiveName"
} else {
    "https://github.com/$Repo/releases/download/$Version/$ArchiveName"
}

$TmpZip = Join-Path $env:TEMP $ArchiveName
Write-Host "Mengunduh $Url ..."
Invoke-WebRequest -Uri $Url -OutFile $TmpZip -UseBasicParsing

New-Item -ItemType Directory -Force -Path $InstallDir | Out-Null
Expand-Archive -Path $TmpZip -DestinationPath $InstallDir -Force
Remove-Item $TmpZip -Force

# Update jasthon.bat to point directly at installed jasthon.jar
$BatContent = "@echo off`r`njava -jar `"$InstallDir\jasthon.jar`" %*`r`n"
Set-Content -Path "$InstallDir\jasthon.bat" -Value $BatContent -Encoding ASCII

# Add to user PATH if missing
$UserPath = [Environment]::GetEnvironmentVariable("Path", "User")
if ($UserPath -notlike "*$InstallDir*") {
    [Environment]::SetEnvironmentVariable("Path", "$UserPath;$InstallDir", "User")
    $env:Path = "$env:Path;$InstallDir"
    Write-Host "Menambahkan $InstallDir ke User PATH." -ForegroundColor Green
}

Write-Host ""
Write-Host "Berhasil memasang Jasthon ke: $InstallDir" -ForegroundColor Green
& "$InstallDir\jasthon.bat" --version
Write-Host "Buka terminal baru lalu ketik: jasthon"

$ErrorActionPreference = "Stop"

# Ensure TLS 1.2+ on Windows PowerShell 5.1
try {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
} catch {}

$Repo = "sunandar3221/jasthon"
$Version = if ($env:JASTHON_VERSION) { $env:JASTHON_VERSION } else { "latest" }
$InstallDir = "$env:LOCALAPPDATA\Jasthon"
$ArchiveName = "jasthon-windows-x64.zip"
$Headers = @{ "User-Agent" = "JasthonInstaller/1.2" }

Write-Host "=== Jasthon Installer (Windows) ===" -ForegroundColor Cyan

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: Java tidak ditemukan!" -ForegroundColor Red
    Write-Host "Install Java 21 terlebih dahulu: winget install EclipseAdoptium.Temurin.21.JDK"
    exit 1
}

$BaseUrl = if ($Version -eq "latest") {
    "https://github.com/$Repo/releases/latest/download"
} else {
    "https://github.com/$Repo/releases/download/$Version"
}
$ArchiveUrl = "$BaseUrl/$ArchiveName"
$JarUrl = "$BaseUrl/jasthon.jar"

$TmpZip = Join-Path $env:TEMP $ArchiveName
New-Item -ItemType Directory -Force -Path $InstallDir | Out-Null

$Downloaded = $false
try {
    Write-Host "Mengunduh $ArchiveUrl ..."
    Invoke-WebRequest -Uri $ArchiveUrl -OutFile $TmpZip -Headers $Headers -UseBasicParsing
    Expand-Archive -Path $TmpZip -DestinationPath $InstallDir -Force
    Remove-Item $TmpZip -Force -ErrorAction SilentlyContinue
    if (Test-Path (Join-Path $InstallDir "jasthon.jar")) {
        $Downloaded = $true
    }
} catch {
    Write-Host "Gagal mengunduh ZIP release: $($_.Exception.Message)" -ForegroundColor Yellow
}

if (-not $Downloaded) {
    try {
        Write-Host "Mencoba unduh langsung jasthon.jar dari $JarUrl ..."
        $DestJar = Join-Path $InstallDir "jasthon.jar"
        Invoke-WebRequest -Uri $JarUrl -OutFile $DestJar -Headers $Headers -UseBasicParsing
        if ((Get-Item $DestJar).Length -gt 0) {
            $Downloaded = $true
        }
    } catch {
        Write-Host "Gagal mengunduh jasthon.jar: $($_.Exception.Message)" -ForegroundColor Yellow
    }
}

if (-not $Downloaded) {
    if (-not (Get-Command javac -ErrorAction SilentlyContinue) -or -not (Get-Command jar -ErrorAction SilentlyContinue)) {
        Write-Host "ERROR: Gagal mengunduh release dan 'javac'/'jar' tidak ditemukan untuk build dari source." -ForegroundColor Red
        Write-Host "Cek halaman release di: https://github.com/$Repo/releases"
        exit 1
    }
    Write-Host "Membangun Jasthon langsung dari source code ($Repo) ..." -ForegroundColor Cyan
    $SrcZip = Join-Path $env:TEMP "jasthon-src.zip"
    $SrcDir = Join-Path $env:TEMP "jasthon-src"
    $SrcRefUrl = if ($Version -eq "latest") { "https://github.com/$Repo/archive/refs/heads/main.zip" } else { "https://github.com/$Repo/archive/refs/tags/$Version.zip" }
    Invoke-WebRequest -Uri $SrcRefUrl -OutFile $SrcZip -Headers $Headers -UseBasicParsing
    if (Test-Path $SrcDir) { Remove-Item $SrcDir -Recurse -Force }
    Expand-Archive -Path $SrcZip -DestinationPath $SrcDir -Force
    $RootDir = (Get-ChildItem -Directory $SrcDir | Select-Object -First 1).FullName
    $ClassesDir = Join-Path $RootDir "build\classes"
    New-Item -ItemType Directory -Force -Path $ClassesDir | Out-Null
    $Sources = Get-ChildItem -Recurse -Filter *.java (Join-Path $RootDir "src\main\java") | ForEach-Object { $_.FullName }
    & javac --release 21 -encoding UTF-8 -d $ClassesDir $Sources
    & jar cfe (Join-Path $InstallDir "jasthon.jar") dev.jasthon.Main -C $ClassesDir .
    Remove-Item $SrcZip -Force -ErrorAction SilentlyContinue
    Remove-Item $SrcDir -Recurse -Force -ErrorAction SilentlyContinue
}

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

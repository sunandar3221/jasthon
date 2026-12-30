@echo off
set ROOT=%~dp0
if not exist "%ROOT%build\jasthon.jar" (
    echo build\jasthon.jar belum ditemukan. Jalankan build terlebih dahulu.
    exit /b 1
)
java -jar "%ROOT%build\jasthon.jar" %*

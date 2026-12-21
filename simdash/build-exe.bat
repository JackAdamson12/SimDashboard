@echo off
cd /d "%~dp0"

echo === Building jar ===
call mvnw.cmd clean package -DskipTests
if errorlevel 1 goto error

echo === Packaging exe ===
rmdir /s /q build-tmp 2>nul
rmdir /s /q release 2>nul
mkdir build-tmp
copy target\simdash-0.0.1-SNAPSHOT.jar build-tmp\ >nul

jpackage --type app-image --input build-tmp --main-jar simdash-0.0.1-SNAPSHOT.jar --name SimDash --win-console --java-options "--enable-native-access=ALL-UNNAMED" --dest release
if errorlevel 1 goto error

rmdir /s /q build-tmp
echo.
echo Done: release\SimDash\SimDash.exe
pause
exit /b 0

:error
echo.
echo BUILD FAILED, read the messages above
pause
exit /b 1

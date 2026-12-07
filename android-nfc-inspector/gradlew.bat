@echo off
setlocal
set "GRADLE_VERSION=8.9"
set "DIST_DIR=%USERPROFILE%\.gradle\manual-wrapper\gradle-%GRADLE_VERSION%"
set "GRADLE_BAT=%DIST_DIR%\bin\gradle.bat"
if not exist "%GRADLE_BAT%" (
  echo [Nebula Inspector] Downloading Gradle %GRADLE_VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $v='%GRADLE_VERSION%'; $base=Join-Path $env:USERPROFILE '.gradle\manual-wrapper'; New-Item -ItemType Directory -Force -Path $base | Out-Null; $zip=Join-Path $base ('gradle-'+$v+'-bin.zip'); Invoke-WebRequest -Uri ('https://services.gradle.org/distributions/gradle-'+$v+'-bin.zip') -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath $base -Force; Remove-Item $zip -Force"
  if errorlevel 1 (echo ERROR downloading Gradle.& exit /b 1)
)
call "%GRADLE_BAT%" %*
exit /b %ERRORLEVEL%

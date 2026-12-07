@echo off
setlocal
cd /d "%~dp0"
title Hanshow Nebula NFC Inspector - Setup
echo Install Android Studio first: https://developer.android.com/studio
echo In Android Studio, Tools ^> SDK Manager:
echo   - Android SDK Platform 35
echo   - Android SDK Build-Tools 35.0.0
echo.
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if not exist "%ANDROID_HOME%\platforms\android-35\android.jar" (
  echo Android SDK Platform 35 not found at %ANDROID_HOME%.
  pause
  exit /b 1
)
call gradlew.bat --version
if errorlevel 1 (echo Gradle bootstrap failed.& pause& exit /b 1)
echo Setup checks passed. Run BUILD-WINDOWS.bat.
pause

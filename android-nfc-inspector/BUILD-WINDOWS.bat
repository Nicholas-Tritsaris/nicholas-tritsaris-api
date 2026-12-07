@echo off
setlocal
cd /d "%~dp0"
title Hanshow Nebula NFC Inspector - Build
echo ==========================================
echo   HANSHow NEBULA NFC INSPECTOR - BUILD
echo ==========================================
where java >nul 2>nul
if errorlevel 1 (
  if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" (
    set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
  ) else (
    echo ERROR: Install Android Studio or JDK 17 first.
    pause
    exit /b 1
  )
)
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if not exist "%ANDROID_HOME%\platforms\android-35\android.jar" (
  echo Missing Android SDK Platform 35.
  echo Install it with Android Studio ^> Tools ^> SDK Manager.
  pause
  exit /b 1
)
call gradlew.bat --no-daemon :app:assembleDebug
if errorlevel 1 (echo BUILD FAILED.& pause& exit /b 1)
echo.
echo BUILD SUCCESSFUL
echo APK: %CD%\app\build\outputs\apk\debug\app-debug.apk
pause

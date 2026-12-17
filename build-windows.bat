@echo off
setlocal
cd /d "%~dp0"

echo ================================================
echo   GHAAM - Build Android APK
echo ================================================

where java >nul 2>nul
if errorlevel 1 (
  echo Java was not found. Install Android Studio or JDK 17+ first.
  pause
  exit /b 1
)

if not exist "local.properties" (
  if defined ANDROID_SDK_ROOT (
    echo sdk.dir=%ANDROID_SDK_ROOT:\=/%>local.properties
  ) else if defined ANDROID_HOME (
    echo sdk.dir=%ANDROID_HOME:\=/%>local.properties
  ) else if exist "%LOCALAPPDATA%\Android\Sdk" (
    echo sdk.dir=%LOCALAPPDATA:\=/%/Android/Sdk>local.properties
  ) else (
    echo Android SDK path was not detected.
    echo Install Android SDK Platform 36 in Android Studio, then set ANDROID_SDK_ROOT.
    echo Or create local.properties containing: sdk.dir=C:/Users/YOUR_USER/AppData/Local/Android/Sdk
    pause
    exit /b 1
  )
)

if not exist "gradle\wrapper\gradle-wrapper.jar" (
  call gradle-bootstrap.bat wrapper --gradle-version 8.13 --distribution-type bin
  if errorlevel 1 (
    echo Could not prepare the Gradle wrapper.
    pause
    exit /b 1
  )
)

call gradle-bootstrap.bat --no-daemon clean assembleDebug
if errorlevel 1 (
  echo.
  echo Build failed. Read the error above. Check Android SDK and internet access.
  pause
  exit /b 1
)

echo.
echo BUILD SUCCESSFUL
echo APK: app\build\outputs\apk\debug\app-debug.apk
echo Copy that APK to your phone and install it for testing.
pause

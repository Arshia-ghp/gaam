@echo off
setlocal
set "ROOT=%~dp0"
set "GRADLE_VERSION=8.13"
set "GRADLE_HOME_LOCAL=%ROOT%.gradle-local\gradle-%GRADLE_VERSION%"

if not exist "%GRADLE_HOME_LOCAL%\bin\gradle.bat" (
  echo Gradle %GRADLE_VERSION% is not installed for this project. Downloading it now...
  if not exist "%ROOT%.gradle-local" mkdir "%ROOT%.gradle-local"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $ProgressPreference='SilentlyContinue'; $zip=Join-Path $env:TEMP 'ghaam-gradle-8.13-bin.zip'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-8.13-bin.zip' -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath '%ROOT%.gradle-local' -Force; Remove-Item $zip -Force"
  if errorlevel 1 (
    echo Could not download Gradle. Check your internet connection and try again.
    exit /b 1
  )
)

call "%GRADLE_HOME_LOCAL%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%

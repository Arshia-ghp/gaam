$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$keyFile = Join-Path $root 'ghaam-release.jks'
$propertiesFile = Join-Path $root 'keystore.properties'

if (Test-Path $keyFile) {
    Write-Host 'A signing key already exists. This script will not overwrite it.' -ForegroundColor Yellow
    exit 1
}

$keytoolCommand = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $keytoolCommand) {
    Write-Host 'keytool was not found. Install Android Studio / JDK 17+ and try again.' -ForegroundColor Red
    exit 1
}

Write-Host ''
Write-Host 'A permanent signing key for Ghaam will now be created.' -ForegroundColor Cyan
Write-Host 'Keep the file ghaam-release.jks and its password in two safe backup locations.' -ForegroundColor Yellow
Write-Host 'When keytool asks for a key password, press ENTER to use the same password.' -ForegroundColor Yellow
Write-Host ''

& $keytoolCommand.Source -genkeypair -v -keystore $keyFile -alias ghaam-release -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Ghaam, O=Ghaam, C=IR'
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Key generation failed.' -ForegroundColor Red
    exit $LASTEXITCODE
}

$secure = Read-Host 'Enter the keystore password again to configure local builds' -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }

@"
storeFile=ghaam-release.jks
storePassword=$plain
keyAlias=ghaam-release
keyPassword=$plain
"@ | Set-Content -Path $propertiesFile -Encoding ASCII

$encoded = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keyFile))
Set-Clipboard -Value $encoded

Write-Host ''
Write-Host 'Signing key created.' -ForegroundColor Green
Write-Host 'The Base64 key file is now copied to your clipboard.' -ForegroundColor Green
Write-Host 'Local signing is configured in keystore.properties (this file is ignored by Git).' -ForegroundColor Green
Write-Host ''
Write-Host 'Add these four GitHub Actions repository secrets:' -ForegroundColor Cyan
Write-Host 'GHAAM_KEYSTORE_BASE64  (paste the clipboard contents)'
Write-Host 'GHAAM_KEYSTORE_PASSWORD (the password you chose)'
Write-Host 'GHAAM_KEY_ALIAS        (ghaam-release)'
Write-Host 'GHAAM_KEY_PASSWORD     (the same password)'
Write-Host ''
Write-Host 'Do not upload ghaam-release.jks or keystore.properties to a public repository.' -ForegroundColor Yellow

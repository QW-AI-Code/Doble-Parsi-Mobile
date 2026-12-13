# Doble Parsi - create the custom release keystore (once), Windows PowerShell.
# Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
#
#   powershell -ExecutionPolicy Bypass -File scripts\create-keystore.ps1 [-Store file.jks] [-Alias name]
#
# Writes the keystore, keystore.properties (local builds) and keystore.base64.txt
# (the KEYSTORE_BASE64 GitHub secret). Keep the keystore safe and never commit it:
# every future update must be signed with it.
param(
  [string]$Store = "dobleparsi-release.jks",
  [string]$Alias = "dobleparsi"
)
$ErrorActionPreference = "Stop"

$keytool = (Get-Command keytool -ErrorAction SilentlyContinue).Source
if (-not $keytool) {
  foreach ($candidate in @("$env:JAVA_HOME\bin\keytool.exe",
                           "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe")) {
    if (Test-Path $candidate) { $keytool = $candidate; break }
  }
}
if (-not $keytool) { throw "keytool was not found. Install JDK 17 or Android Studio." }
if (Test-Path $Store) { throw "$Store already exists. Refusing to overwrite a release key." }

$secure = Read-Host "Keystore password (at least 8 characters)" -AsSecureString
$again = Read-Host "Repeat the password" -AsSecureString
$pass = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
$pass2 = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($again))
if ($pass -ne $pass2 -or $pass.Length -lt 8) { throw "The passwords differ or are shorter than 8 characters." }
$org = Read-Host "Your name or organisation for the certificate [QW-AI-Code]"
if (-not $org) { $org = "QW-AI-Code" }

& $keytool -genkeypair -v -keystore $Store -storetype PKCS12 -alias $Alias `
  -keyalg RSA -keysize 4096 -validity 36500 -storepass $pass -keypass $pass `
  -dname "CN=Doble Parsi Release, OU=$org, O=$org, C=IR"
if ($LASTEXITCODE -ne 0) { throw "keytool failed." }

@"
storeFile=$Store
storePassword=$pass
keyAlias=$Alias
keyPassword=$pass
"@ | Set-Content -Encoding ASCII keystore.properties

[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path $Store))) | Set-Content -NoNewline -Encoding ASCII keystore.base64.txt

$sha = (& $keytool -list -v -keystore $Store -storepass $pass -alias $Alias | Select-String "SHA256:" | Select-Object -First 1).ToString().Split(":", 2)[1].Trim()

Write-Host ""
Write-Host "Done. Release keystore: $Store (alias: $Alias)"
Write-Host "Certificate SHA-256: $sha"
Write-Host "1) Back up $Store and its password in two safe places. Losing it means no more updates."
Write-Host "2) Local signed release: gradle assembleRelease (reads keystore.properties)"
Write-Host "3) GitHub secrets: KEYSTORE_BASE64 (content of keystore.base64.txt), KEYSTORE_PASSWORD, KEY_ALIAS=$Alias, KEY_PASSWORD"
Write-Host "   Variable EXPECTED_CERT_SHA256 = $sha"
Write-Host "4) Delete keystore.base64.txt once the secret is saved."

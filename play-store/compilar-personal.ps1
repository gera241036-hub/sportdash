# Sport Dash PRO (version personal, sin limites) - compila el APK firmado para instalar por USB.
# La contrasena la escribes tu aqui; no se guarda en ningun archivo.
$ErrorActionPreference = 'Stop'
$ks = "$HOME\sportdash-upload.jks"
if (-not (Test-Path $ks)) { throw "No encuentro $ks (ejecuta antes crear-llave-y-compilar.ps1)" }
$env:JAVA_HOME = 'D:\Dev\Herramientas\jdk-21\jdk-21.0.13.1+2'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$pw = Read-Host 'Contrasena de la llave' -AsSecureString
$env:STRADAOS_KEYSTORE = $ks
$env:STRADAOS_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($pw))
$env:STRADAOS_KEY_ALIAS = 'sportdash'
$env:STRADAOS_KEY_PASSWORD = $env:STRADAOS_KEYSTORE_PASSWORD
Set-Location (Split-Path $PSScriptRoot)
.\gradlew.bat assembleRelease '-Pandroid.useAndroidX=true'
if ($LASTEXITCODE -ne 0) { throw 'La compilacion fallo' }
Get-ChildItem app\build\outputs\apk\release\*.apk | ForEach-Object { Write-Host "Listo: $($_.FullName)" }

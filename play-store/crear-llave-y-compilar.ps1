# Sport Dash (FIMMA) - crea la llave de subida UNA vez y compila el AAB firmado para Google Play.
# Las contrasenas las escribes tu aqui; no se guardan en ning?n archivo del proyecto.
$ErrorActionPreference = 'Stop'
$ks = "$HOME\sportdash-upload.jks"
$env:JAVA_HOME = 'D:\Dev\Herramientas\jdk-21\jdk-21.0.13.1+2'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$keytool = "$env:JAVA_HOME\bin\keytool.exe"
if (-not (Test-Path $ks)) {
    & $keytool -genkeypair -v -keystore $ks -alias sportdash -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=FIMMA, O=FIMMA, C=MX"
}
$pw = Read-Host 'Contrasena de la llave (la misma de store y key)' -AsSecureString
$env:STRADAOS_KEYSTORE = $ks
$env:STRADAOS_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($pw))
$env:STRADAOS_KEY_ALIAS = 'sportdash'
$env:STRADAOS_KEY_PASSWORD = $env:STRADAOS_KEYSTORE_PASSWORD
Set-Location (Split-Path $PSScriptRoot)
.\gradlew.bat bundleRelease '-Pplay' '-Pandroid.useAndroidX=true'
if ($LASTEXITCODE -ne 0) { throw 'La compilacion fallo' }
Write-Host "Listo: app\build\outputs\bundle\release\app-release.aab  (respalda $ks y su contrasena: sin ellos no podras actualizar)"

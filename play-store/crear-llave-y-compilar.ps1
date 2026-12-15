# Sport Dash (FIMMA) - crea la llave de subida UNA vez y compila el AAB firmado para Google Play.
# Las contraseñas las escribes tú aquí; no se guardan en ningún archivo del proyecto.
$ErrorActionPreference = 'Stop'
$ks = "$HOME\sportdash-upload.jks"
$env:JAVA_HOME = 'D:\Dev\Herramientas\jdk-21\jdk-21.0.13.1+2'
$keytool = "$env:JAVA_HOME\bin\keytool.exe"
if (-not (Test-Path $ks)) {
    & $keytool -genkeypair -v -keystore $ks -alias sportdash -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=FIMMA, O=FIMMA, C=MX"
}
$pw = Read-Host 'Contraseña de la llave (la misma de store y key)' -AsSecureString
$env:STRADAOS_KEYSTORE = $ks
$env:STRADAOS_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($pw))
$env:STRADAOS_KEY_ALIAS = 'sportdash'
$env:STRADAOS_KEY_PASSWORD = $env:STRADAOS_KEYSTORE_PASSWORD
Set-Location (Split-Path $PSScriptRoot)
.\gradlew.bat bundleRelease -Pplay -Pandroid.useAndroidX=true
Write-Host "Listo: app\build\outputs\bundle\release\app-release.aab  (respalda $ks y su contraseña: sin ellos no podrás actualizar)"

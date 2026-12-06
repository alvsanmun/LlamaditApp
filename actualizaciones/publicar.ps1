# LlamaditApp - publicar una versión en el servidor de actualizaciones
# Copyright (C) 2026 alvsanmun - GNU AGPL v3 o posterior
#
# Compila la versión final de LlamaditApp y de la app del cuidador con la dirección del
# servidor dentro, calcula la huella SHA-256 y el tamaño de cada APK y escribe version.json.
# Todo queda en actualizaciones\salida\. Con -Destino lo sube además al servidor por scp.
#
# Ejemplos:
#   .\actualizaciones\publicar.ps1 -Url https://actualizaciones.ejemplo.es/ -Notas "Botón de la radio más grande"
#   .\actualizaciones\publicar.ps1 -Url https://actualizaciones.ejemplo.es/ -Destino usuario@vps:/var/www/actualizaciones/
#   .\actualizaciones\publicar.ps1 -Url https://github.com/alvsanmun/LlamaditApp/releases/latest/download/
#       (GitHub Releases: subir a la release, por este orden, LlamaditApp-X.apk, el APK del
#       cuidador, LlamaditApp.apk y version.json)
#   .\actualizaciones\publicar.ps1 -Url http://10.0.2.2:8080/ -Pruebas   (pruebas en el emulador)
#
# Antes de publicar, sube versionCode y versionName en app/build.gradle.kts (y en
# caregiver-app/build.gradle.kts si cambia la app del cuidador). Los móviles solo se
# actualizan si el versionCode del servidor es MAYOR que el que tienen.

param(
    [Parameter(Mandatory = $true)] [string] $Url,
    [string] $Notas = '',
    [string] $NotasCuidador = '',
    [string] $Destino = '',
    [switch] $Pruebas,
    # Solo para pruebas: otro número de versión sin tocar los build.gradle.kts.
    [int] $VersionCode = 0,
    [string] $VersionName = '',
    [int] $VersionCodeCuidador = 0,
    [string] $VersionNameCuidador = ''
)

$ErrorActionPreference = 'Stop'
$Raiz = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$Salida = Join-Path $Raiz 'actualizaciones\salida'

if (-not $Url.EndsWith('/')) { $Url += '/' }
if (-not $Pruebas -and -not $Url.StartsWith('https://')) {
    throw 'La versión final solo acepta un servidor https:// (http solo con -Pruebas, para el emulador).'
}
if (-not $Pruebas -and -not (Test-Path (Join-Path $Raiz 'keystore.properties'))) {
    throw 'Falta keystore.properties: sin la clave de firma, Android no aceptará la actualización.'
}

# Gradle 8.11 no funciona con el Java 25 de Android Studio: JDK 21 si está.
$jdk = Get-ChildItem (Join-Path $env:USERPROFILE '.jdks') -Directory -Filter 'jbr-21*' -ErrorAction SilentlyContinue | Select-Object -Last 1
if ($jdk) { $env:JAVA_HOME = $jdk.FullName }

$tipo = if ($Pruebas) { 'Debug' } else { 'Release' }
$carpetaTipo = $tipo.ToLower()
$gradleArgs = @(":app:assemble$tipo", ":caregiver-app:assemble$tipo", "-Pllamaditapp.updateUrl=$Url")
if ($VersionCode) { $gradleArgs += "-Pllamaditapp.versionCode=$VersionCode" }
if ($VersionName) { $gradleArgs += "-Pllamaditapp.versionName=$VersionName" }
if ($VersionCodeCuidador) { $gradleArgs += "-Pllamaditapp.caregiverVersionCode=$VersionCodeCuidador" }
if ($VersionNameCuidador) { $gradleArgs += "-Pllamaditapp.caregiverVersionName=$VersionNameCuidador" }

Write-Host "Compilando ($tipo) con el servidor $Url ..." -ForegroundColor Cyan
Push-Location $Raiz
try {
    & .\gradlew.bat @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw 'Gradle ha fallado.' }
} finally { Pop-Location }

# aapt2 (de las build-tools del SDK) lee la versión de cada APK.
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$aapt = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory | Sort-Object { [version]($_.Name -replace '[^0-9.]', '') } |
    Select-Object -Last 1 | ForEach-Object { Join-Path $_.FullName 'aapt2.exe' }
if (-not (Test-Path $aapt)) { throw "No encuentro aapt2.exe en $sdk\build-tools." }

function Leer-Apk($apk, $nombre, $notas) {
    $badging = (& $aapt dump badging $apk 2>$null | Select-Object -First 1)
    if ($badging -notmatch "versionCode='(\d+)' versionName='([^']*)'") { throw "No puedo leer la versión de $apk" }
    $code = [long]$Matches[1]
    $name = $Matches[2]
    $archivo = "$nombre-$name.apk"
    Copy-Item $apk (Join-Path $Salida $archivo) -Force
    $info = Get-Item (Join-Path $Salida $archivo)
    [ordered]@{
        versionCode = $code
        versionName = $name
        url         = $archivo
        sha256      = (Get-FileHash $info.FullName -Algorithm SHA256).Hash.ToLower()
        size        = $info.Length
        notes       = $notas
    }
}

New-Item -ItemType Directory -Force $Salida | Out-Null
Get-ChildItem $Salida -Filter '*.apk' | Remove-Item
$launcher = Leer-Apk (Join-Path $Raiz "app\build\outputs\apk\$carpetaTipo\app-$carpetaTipo.apk") 'LlamaditApp' $Notas
$cuidador = Leer-Apk (Join-Path $Raiz "caregiver-app\build\outputs\apk\$carpetaTipo\caregiver-app-$carpetaTipo.apk") 'LlamaditApp-Cuidador' $NotasCuidador

# Copia con nombre fijo: es la que descarga el código QR de instalación de fábrica.
Copy-Item (Join-Path $Salida "LlamaditApp-$($launcher.versionName).apk") (Join-Path $Salida 'LlamaditApp.apk') -Force

$manifiesto = [ordered]@{ launcher = $launcher; caregiver = $cuidador }
$json = $manifiesto | ConvertTo-Json -Depth 4
[IO.File]::WriteAllText((Join-Path $Salida 'version.json'), $json, (New-Object Text.UTF8Encoding $false))

Write-Host ''
Write-Host "Listo en $Salida" -ForegroundColor Green
Write-Host "  LlamaditApp $($launcher.versionName) (versionCode $($launcher.versionCode))"
Write-Host "  App del cuidador $($cuidador.versionName) (versionCode $($cuidador.versionCode))"

if ($Destino) {
    # Primero los APK y al final version.json: así ningún móvil ve una versión cuyo APK aún no está.
    Write-Host "Subiendo a $Destino ..." -ForegroundColor Cyan
    $apks = Get-ChildItem $Salida -Filter '*.apk' | ForEach-Object { $_.FullName }
    & scp @apks $Destino
    if ($LASTEXITCODE -ne 0) { throw 'scp ha fallado al subir los APK.' }
    & scp (Join-Path $Salida 'version.json') $Destino
    if ($LASTEXITCODE -ne 0) { throw 'scp ha fallado al subir version.json.' }
    Write-Host 'Subido. Los móviles lo verán en su próxima comprobación (una vez al día) o al pulsar "Buscar actualizaciones".' -ForegroundColor Green
}

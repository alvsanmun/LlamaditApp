# Servidor de actualizaciones

LlamaditApp y la app del cuidador pueden actualizarse por internet, sin conectar el móvil al
ordenador. Las dos consultan un servidor web estático con este contenido:

```
https://actualizaciones.ejemplo.es/
├── version.json
├── LlamaditApp-1.10.apk
└── LlamaditApp-Cuidador-1.0.4.apk
```

## Cómo funciona

- **Móvil de la persona (LlamaditApp)**: mira el servidor una vez al día, pero **nunca se
  actualiza solo**. Si hay una versión nueva, lo avisa en el panel del cuidador del propio
  móvil (apartado *Actualizaciones*) y en la app o la web del cuidador. El cuidador pulsa
  *Actualizar el móvil* y se descarga e instala sin preguntar nada más (es Device Owner); la
  app se cierra un momento y vuelve a abrirse sola, con el modo quiosco y toda la
  configuración. Si hay una llamada en curso, espera a que cuelgue.
- **App del cuidador**: al abrirse (como mucho cada 12 horas) pregunta si se instala la
  versión nueva; también desde *Actualizaciones* → *Buscar actualizaciones de esta app*.
  Android pide siempre la confirmación y, la primera vez, permiso para instalar apps.
- Android solo acepta la versión nueva si está **firmada con la misma clave** que la
  instalada. Además, cada app comprueba la huella SHA-256 que publica `version.json`.
- La dirección del servidor va dentro de cada APK al compilar (`llamaditapp.updateUrl`).
  Una versión compilada sin ella no tiene actualizaciones por internet. Los móviles que
  tengan una versión anterior a la primera con actualizaciones deben actualizarse **una
  última vez** con el instalador del ordenador.

(Los números de versión de los ejemplos son solo ejemplos.)

## version.json

```json
{
  "launcher": {
    "versionCode": 15,
    "versionName": "1.10",
    "url": "LlamaditApp-1.10.apk",
    "sha256": "64 cifras hexadecimales",
    "size": 12345678,
    "notes": { "es": "Actualizaciones por internet", "en": "Internet updates" }
  },
  "caregiver": {
    "versionCode": 5,
    "versionName": "1.0.4",
    "url": "LlamaditApp-Cuidador-1.0.4.apk",
    "sha256": "…",
    "size": 1234567,
    "notes": "Texto en un solo idioma también vale"
  }
}
```

- `url` puede ser relativa a `version.json` o absoluta (por ejemplo, la descarga de GitHub
  Releases). En la versión final tiene que ser `https://`.
- `notes` es un texto o un objeto por idioma: se usa el del móvil y, si no está, el español
  o el inglés.
- Solo se ofrece la actualización si `versionCode` es mayor que el instalado.

## Publicar una versión

1. Sube `versionCode` y `versionName` en `app/build.gradle.kts` (y en
   `caregiver-app/build.gradle.kts` si cambia la app del cuidador).
2. Desde la carpeta del proyecto, en PowerShell:

   ```powershell
   .\actualizaciones\publicar.ps1 -Url https://actualizaciones.ejemplo.es/ -Notas "Qué hay de nuevo" -Destino usuario@vps:/var/www/actualizaciones/
   ```

   Compila las dos apps firmadas (hace falta `keystore.properties`), escribe
   `actualizaciones/salida/version.json` y lo sube todo por `scp`: primero los APK y al
   final `version.json`. Sin `-Destino` solo lo deja en `actualizaciones/salida/`.
3. Publica los mismos APK en GitHub Releases, como siempre (el instalador del ordenador los
   descarga de ahí).

Si el APK de la release ya está compilado con la misma dirección, también vale subir ese y
escribir `version.json` a mano.

## Con GitHub Releases (sin VPS)

Es lo que usa la versión publicada (`llamaditapp.updateUrl` en `gradle.properties`):

```
https://github.com/alvsanmun/LlamaditApp/releases/latest/download/
```

`latest/download/<archivo>` redirige al archivo de la última release (https y con descargas
parciales, así que la reanudación funciona). Para cada versión:

1. `.\actualizaciones\publicar.ps1 -Url https://github.com/alvsanmun/LlamaditApp/releases/latest/download/ -Notas "…"`
2. Sube a la release, por este orden: `LlamaditApp-X.apk` (el primero, para los instaladores
   antiguos), `LlamaditApp-Cuidador-X.apk`, `LlamaditApp.apk` (nombre fijo para el código QR
   de instalación) y `version.json`, más el instalador y la web del cuidador.
3. Márcala como *Latest*: hasta entonces los móviles siguen viendo la anterior.

## Preparar el VPS

Basta un servidor web estático con https. Con nginx y Let's Encrypt:

1. Crea un registro DNS `A` (y `AAAA` si hay IPv6) de `actualizaciones.ejemplo.es` hacia el VPS.
2. Copia [`nginx-actualizaciones.conf`](nginx-actualizaciones.conf) a
   `/etc/nginx/sites-available/`, cambia el dominio, actívalo y recarga nginx.
3. Pide el certificado: `sudo certbot --nginx -d actualizaciones.ejemplo.es`.
4. Crea la carpeta `/var/www/actualizaciones` con permiso de escritura para el usuario de `scp`.

`version.json` se sirve sin caché, para que los móviles vean una versión nueva en cuanto se
sube; los APK nunca cambian de nombre y pueden guardarse en caché.

## Probar en el emulador

El emulador ve el ordenador en `10.0.2.2`. Las versiones de depuración aceptan `http`:

```powershell
.\actualizaciones\publicar.ps1 -Url http://10.0.2.2:8080/ -Pruebas
```

Instala esa versión, vuelve a ejecutar el script con un número mayor
(`-VersionCode 99 -VersionName 9.9-prueba -VersionCodeCuidador 99 -VersionNameCuidador 9.9-prueba`)
y sirve la carpeta con el servidor de pruebas: `python actualizaciones\servidor_pruebas.py`.
No uses `python -m http.server`: cierra la conexión al terminar y, con la red del emulador en
Windows, los últimos bytes del APK no siempre llegan (el móvil diría "Descarga cortada").
El de pruebas se comporta como nginx (conexión persistente y descargas por partes).

Las descargas se reanudan solas si la conexión se corta (hasta 6 intentos, con la cabecera
`Range` si el servidor la admite, como nginx). Antes de instalar, el móvil vuelve a leer
`version.json`, así que si se vuelve a publicar un APK con el mismo número, usa el nuevo.

# Desarrollo

## Requisitos

- **Android Studio** (o solo el Android SDK) con la plataforma de API 35.
- **JDK 21**. Gradle 8.11.1 no funciona con Java 25, que es el que trae Android Studio 2026. Se puede usar el JDK 21 que Studio descarga en `~/.jdks/`.

## Compilar

```bash
# Windows (PowerShell)
$env:JAVA_HOME="$env:USERPROFILE\.jdks\jbr-21.0.11"
.\gradlew.bat assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat installDebug       # instala en el móvil conectado
```

```bash
# macOS / Linux
export JAVA_HOME=~/.jdks/jbr-21.0.11
./gradlew assembleDebug
```

## Versión firmada (release)

1. Crea la clave de firma una sola vez (guárdala, junto con su contraseña, en un lugar seguro: sin ella no se puede actualizar la app instalada):

   ```bash
   keytool -genkeypair -v -keystore launcherfacil.jks -keyalg RSA -keysize 4096 -validity 10000 -alias launcherfacil
   ```

2. Crea `keystore.properties` en la raíz del proyecto (está en `.gitignore`, nunca se sube):

   ```properties
   storeFile=/ruta/a/launcherfacil.jks
   storePassword=...
   keyAlias=launcherfacil
   keyPassword=...
   ```

3. Compila:

   ```bash
   ./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
   ```

Sin `keystore.properties`, el APK de release sale sin firmar y no se puede instalar.

Con `keystore.properties`, **la versión debug también se firma con esa clave**: así se puede instalar encima de la versión final para seguir probando en el mismo móvil (sin él, se usa la clave de depuración de Android).

> Un APK de debug y uno de release tienen firmas distintas: no se puede instalar uno encima del otro.

## Estructura

| Carpeta (`app/src/main/java/com/launcherfacil/app/`) | Contenido |
|---|---|
| `MainActivity.kt` | Navegación entre pantallas y permisos. |
| `ui/` | Pantallas en Jetpack Compose: principal, contactos, WhatsApp, teclado, mensajes, llamadas perdidas, PIN, panel del cuidador y pantalla de llamada. |
| `call/` | App de Teléfono: `CallService` (`InCallService`), `CallActivity`, tono y vibración propios. |
| `whatsapp/` | Llamadas entrantes de WhatsApp leídas de sus notificaciones (`NotificationListenerService`). |
| `contacts/` | Favoritos de la agenda, fotos y filas de videollamada de WhatsApp. |
| `kiosk/` | Device Owner y modo quiosco (Lock Task, restricciones, apps ocultas, actualizaciones). |
| `sos/` | SOS: ubicación puntual, SMS y servicio en primer plano. |
| `locate/` | Petición de ubicación por SMS con palabra clave. |
| `inbox/` | SMS recibidos y llamadas perdidas. |
| `volume/` | Botones de volumen y panel grande. |
| `config/` | Ajustes del cuidador (PIN con hash y sal, contactos, palabras clave). |
| `backup/` | Copia de seguridad: archivo .zip y copia diaria en Firestore (`events/backup` y `events/backup_<huella>`, sin campo `at` para que no salgan en la actividad). Restaurar a distancia: el cuidador reenvía la copia con las órdenes `restoreFile` y `restoreBackup`. |
| `remote/` | Gestión a distancia con Firebase (Firestore + acceso anónimo): conexión al proyecto de la familia leída de un QR, copia del estado, órdenes de los cuidadores, hacer sonar. |

Otras carpetas del repositorio:

| Carpeta | Contenido |
|---|---|
| `cuidador/` | Web del cuidador (HTML + JavaScript sin compilar, librerías en `vendor/`). Los textos van en castellano con ``tr`…` `` y sus traducciones en `i18n/<idioma>.js` (ver `i18n.js`). `Abrir la web del cuidador.bat` + `servidor.ps1` la sirven en `http://localhost:8766` en Windows. |
| `caregiver-app/` | App del cuidador para Android (`com.launcherfacil.cuidador`): un WebView con la web de `cuidador/`, que se copia a los assets al compilar. `Alerts.kt` hace las notificaciones: una alarma periódica que consulta Firestore por REST con la sesión anónima que le pasa la web. |
| `firebase/firestore.rules` | Reglas de seguridad que cada familia pega en su proyecto de Firebase. |

La app no lleva ningún proyecto de Firebase dentro: lo recibe del QR de la web del cuidador (ver [GESTION-A-DISTANCIA.md](GESTION-A-DISTANCIA.md)). Si cambias `firebase/firestore.rules`, copia el cambio también en esa guía, que lleva las reglas dentro. App del cuidador: `gradlew :caregiver-app:assembleRelease`.

## Herramientas de depuración (solo en la versión debug)

```bash
# Salida de emergencia: quita el modo quiosco y el Device Owner (por si se olvida el PIN)
adb shell am broadcast -a com.launcherfacil.app.DEBUG_EXIT_KIOSK -p com.launcherfacil.app

# Fotos de prueba para los favoritos: usa <nombre>.jpg (en minúsculas y sin tildes) de
# /sdcard/Android/data/com.launcherfacil.app/files/fotos/ si existe; si no, dibuja una cara
adb shell am broadcast -a com.launcherfacil.app.DEBUG_TEST_PHOTOS -p com.launcherfacil.app

# SOS con intervalos de 15 s en lugar de 10 min
adb shell am start -S -n com.launcherfacil.app/.MainActivity --ei debug_interval_seconds 15

# Buscar la posición como al pedirla por SMS, sin enviar nada (registro: DebugLocate)
adb shell am broadcast -a com.launcherfacil.app.DEBUG_LOCATE -p com.launcherfacil.app

# Adelantar la señal de cada hora y compararla con una alarma no exacta (registro: Heartbeat)
adb shell am broadcast -a com.launcherfacil.app.DEBUG_HEARTBEAT -p com.launcherfacil.app --ei minutes 4
```

**Alarmas en Xiaomi (HyperOS):** con la pantalla apagada aplaza varios días todas las que no son exactas (`power_pending` en `adb shell dumpsys alarm`). Lo que tenga que funcionar en reposo debe usar `setExactAndAllowWhileIdle`.

Para probar las videollamadas entrantes de WhatsApp en el **emulador**, donde no hay WhatsApp real, hace falta una app que publique una notificación de llamada con `Notification.CallStyle` y el paquete `com.whatsapp`. Nunca la instales en un móvil con el WhatsApp de verdad: chocaría con él.

## Instalación con código QR

Android permite instalar una app como Device Owner **sin ordenador**: en la primera pantalla de bienvenida de un móvil recién restablecido se toca 6 veces en la pantalla, se escanea un QR y Android descarga el APK, lo instala y lo hace Device Owner. Funciona desde Android 7 en móviles con los servicios de Google.

- La app lo admite con `kiosk/Provisioning.kt`: las dos pantallas que exige Android 12 o posterior (`GET_PROVISIONING_MODE` y `ADMIN_POLICY_COMPLIANCE`) y `SetupWatcher`, que espera a que acabe el asistente de bienvenida antes de aplicar el quiosco (si no, apagaría el Wi-Fi en mitad de la configuración).
- El QR se genera con `instalador/qr/generar_qr.py` (`pip install "qrcode[pil]"`). Lleva la huella del certificado de firma, así que vale para cualquier versión firmada con la clave de LlamaditApp. Por defecto apunta a `releases/latest/download/LlamaditApp.apk`: hay que subir en cada versión una copia del APK con ese nombre fijo.
- El código se lee antes de elegir idioma, así que sin más el móvil se queda en el de fábrica (inglés en el Redmi). `--idioma es_ES --zona Europe/Madrid` lo deja en español y con la hora de la península; así está hecho el de la [guía](INSTALAR-CON-QR.md). Para otro idioma: `python instalador/qr/generar_qr.py --idioma ca_ES --zona Europe/Madrid --salida qr-ca.png`.
- Lo que el instalador de Windows hace por adb y el QR no puede hacer: acceso a notificaciones, mostrar sobre otras apps y modificar ajustes del sistema (pantalla siempre en vertical). Los dos primeros tienen botón en el panel del cuidador.

### Cuándo se aplica el quiosco

Android hace a LlamaditApp Device Owner **en mitad del asistente de bienvenida**; el quiosco (que apaga el Wi-Fi y bloquea la pantalla) se aplica al acabar. Lo dispara lo primero que llegue: el aviso de Android de que la instalación ha terminado (`onProfileProvisioningComplete` / `PROVISIONING_SUCCESSFUL`), un observador del ajuste `user_setup_complete`, el arranque del móvil (`BootReceiver`, si se reinicia antes) o, como último recurso, una tarea programada (Android la frena mucho en una app que no se ha abierto nunca).

**Probado en el emulador (2026-12-06), simulando el asistente** con `adb shell settings put secure user_setup_complete 0` y `settings put global device_provisioned 0` antes de `dpm set-device-owner`: durante el "asistente" no se bloquea nada; al poner los dos ajustes a 1, el quiosco se aplica y LlamaditApp se abre sola (también tras reiniciar en mitad). **Probado de verdad en un Xiaomi Redmi A7 Pro** (HyperOS 3, Android 16) con la 1.10 y la 1.12; falta probarlo en un Samsung. La imagen del emulador con Google Play (API 37) no trae el asistente de bienvenida de Google, y el paso de leer el QR solo puede lanzarlo ese asistente (ni adb tiene el permiso `DISPATCH_PROVISIONING_MESSAGE`).

### Probarlo en el emulador

No uses el AVD de trabajo: el QR solo funciona tras un restablecimiento de fábrica. Comprueba antes que la imagen trae el asistente (`adb shell pm list packages | grep setupwizard`): la de API 37 con Google Play no lo trae. Crea uno aparte en Android Studio (imagen **Google Play**, que trae el asistente de Google) con la cámara trasera en **VirtualScene**.

```powershell
# 1. Compilar y servir el APK desde el PC (el emulador ve el PC como 10.0.2.2)
$env:JAVA_HOME="$env:USERPROFILE\.jdks\jbr-21.0.11"; .\gradlew.bat :app:assembleDebug
mkdir qrserve; copy app\build\outputs\apk\debug\app-debug.apk qrserve\LlamaditApp.apk
python -m http.server 8766 --bind 127.0.0.1 --directory qrserve

# 2. QR que descarga de ese servidor (en otra terminal)
python instalador\qr\generar_qr.py --url http://10.0.2.2:8766/LlamaditApp.apk --wifi-ssid AndroidWifi --salida qr.png

# 3. Arrancar el AVD de pruebas borrado y con el QR como cartel en la pared de la escena virtual
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd <AVD_de_pruebas> -wipe-data -no-snapshot -virtualscene-poster wall=$PWD\qr.png
```

4. En la pantalla de bienvenida, toca 6 veces en un hueco. Cuando se abra la cámara, muévete por la escena (teclas W A S D y el ratón con Alt pulsado) hasta ver el QR en la pared.
5. Comprueba: se descarga e instala LlamaditApp, el asistente termina y LlamaditApp se abre sola en modo quiosco (`adb shell dpm list-owners` debe mostrar `com.launcherfacil.app`). Si falla, `adb logcat -s Provisioning ManagedProvisioning Kiosk`.

Las versiones debug se firman con la clave final si existe `keystore.properties`, así que la huella por defecto del script vale también para el APK de pruebas.

# Solución de problemas

### No puedo activar la depuración USB / "Bloqueado por Bloqueador automático"
En Samsung, desactiva antes el **Bloqueador automático**: *Ajustes → Seguridad y privacidad → Bloqueador automático*.

### `adb devices` no muestra el móvil, o sale `unauthorized`
- Prueba otro cable: muchos cables solo cargan y no transmiten datos.
- Desbloquea el móvil y acepta el aviso **"¿Permitir depuración USB?"**.
- En Windows, si sigue sin aparecer, instala el controlador USB del fabricante (Samsung: "Samsung USB Driver").

### `dpm set-device-owner` dice "there are already some accounts on the device"
Queda alguna cuenta en el móvil. Míralas con `adb shell dumpsys account` y quítalas en *Ajustes → Cuentas y copia de seguridad → Administrar cuentas*. En Samsung suele ser la cuenta **"Meet"** de Google Meet: `adb shell pm uninstall --user 0 com.google.android.apps.tachyon`. Si WhatsApp ya estaba instalado, también cuenta su cuenta: quítala, desactiva WhatsApp con `adb shell pm disable-user --user 0 com.whatsapp`, nombra el Device Owner y vuelve a activarlo con `adb shell pm enable --user 0 com.whatsapp` (no se pierden los chats).

### `dpm set-device-owner` dice "already several users" o "already provisioned"
El móvil tiene otro usuario o un perfil de trabajo (o Carpeta segura). Elimínalos o restablece el móvil de fábrica.

### He olvidado el PIN del cuidador
En la versión final no hay forma de recuperarlo: hay que **restablecer el móvil de fábrica** (con los botones físicos, en el modo de recuperación) y volver a instalar. En la versión de desarrollo existe una salida de emergencia por `adb` (ver [DESARROLLO.md](DESARROLLO.md)).

### Una llamada entrante no muestra la pantalla de LlamaditApp
LlamaditApp debe ser la **app de Teléfono predeterminada**. Compruébalo con `adb shell cmd role get-role-holders android.app.role.DIALER`: debe salir `com.launcherfacil.app`. En Android 14 o superior lo hace solo al activar el quiosco; en versiones anteriores, elígelo a mano en *Ajustes → Aplicaciones → Aplicaciones predeterminadas → App de teléfono*.

### Las videollamadas entrantes de WhatsApp no salen con la pantalla grande
Falta el **acceso a notificaciones**. En el panel del cuidador, sección "Llamadas de WhatsApp", toca *Activar acceso a notificaciones*, o ejecuta el comando del paso 5 de la [guía de instalación](INSTALACION.md).

### Un contacto no aparece en el botón de videollamada
- Debe ser **favorito ★** en Contactos.
- Debe estar marcado en **"Tienen WhatsApp (videollamada)"** en el panel del cuidador.
- Su número debe estar completo; los números españoles de 9 cifras se completan solos con el prefijo +34. Para otros países, guárdalo con el prefijo internacional (`+33…`).

### Al tocar un contacto de videollamada WhatsApp se queda en un chat o da error
Comprueba que esa persona usa WhatsApp con ese mismo número, y que WhatsApp tiene la sesión iniciada en el móvil.

### El SOS no envía la ubicación, o responde "No se ha podido obtener la ubicación"
- La **ubicación** del móvil debe estar activada (*Ajustes → Ubicación*).
- Dentro de un edificio el GPS puede tardar o fallar; entonces se usa la ubicación aproximada por red.
- Si pone **"última posición conocida, de hace…"**, el móvil no ha podido saber dónde está ahora: puede que ya no esté ahí. Vuelve a pedirla en unos minutos.
- Comprueba que la SIM tiene saldo o tarifa con SMS.

### Un familiar envía `UBICACION` y no recibe respuesta
- Su número debe estar en los contactos **favoritos ★** y marcado en **"Pueden pedir la ubicación por SMS"**.
- El SMS debe contener solo la palabra clave (da igual mayúsculas o tildes).
- Si el familiar escribe desde iMessage o RCS ("chat"), el mensaje no llega como SMS. Debe enviarse como **SMS normal**.

### La pantalla gira en las videollamadas
Falta el permiso para fijar la rotación: `adb shell appops set com.launcherfacil.app WRITE_SETTINGS allow`, y reinicia el móvil.

### Necesito instalar o configurar algo en el móvil
Panel del cuidador → **"Pausar"** en la tarjeta azul de arriba (o apartado **PIN y modo quiosco** → **"Pausar el modo quiosco"**). El móvil pasa a su pantalla de inicio normal. Al terminar, toca el aviso **Modo quiosco en pausa** (o abre LlamaditApp) y pulsa **"Activar el modo quiosco"**. No uses "Quitar el Device Owner": para deshacerlo hace falta un ordenador y quitar todas las cuentas del móvil.

### En un Xiaomi, `adb install` falla con `INSTALL_FAILED_USER_RESTRICTED` ("Install canceled by user")
Sale aunque nadie haya cancelado nada. Comprueba, por este orden:
1. **Opciones de desarrollador → Instalar vía USB** está activado (suele pedir una SIM puesta y una cuenta de Xiaomi). Puede apagarse solo; entonces la ventana de Xiaomi se abre y se cierra al instante.
2. El **modo quiosco está en pausa**: activo, bloquea esa ventana.
3. La pantalla está **encendida**. En la ventana **Instalar vía USB**, pulsa **Instalar** antes de que acabe la cuenta atrás de 10 segundos.

Las actualizaciones por internet no necesitan nada de esto.

### `adb install` falla con `INSTALL_FAILED_UPDATE_INCOMPATIBLE`
La versión instalada está firmada con otra clave. Como LlamaditApp es Device Owner, no se puede desinstalar directamente: quita antes el Device Owner desde el panel del cuidador, desinstala y vuelve a instalar desde el paso 4 de la guía.

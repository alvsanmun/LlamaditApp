# Instalar LlamaditApp con un código QR (sin ordenador)

La forma más corta de instalar LlamaditApp: se restablece el móvil, se escanea un código y Android hace el resto. **No hace falta ordenador, cable ni depuración USB.**

**Tiempo:** unos 10 minutos, más lo que tardes en configurarlo.

> 🔄 **¿El móvil ya tiene LlamaditApp?** No sigas esta guía: mira **[Actualizar a la última versión](ACTUALIZAR.md)**. Se conserva todo.

> 📱 **Probado en un Xiaomi Redmi A7 Pro** (HyperOS 3, Android 16), que es el de las capturas. En otras marcas, como Samsung, todavía no lo hemos probado: las pantallas pueden cambiar un poco. Si en la tuya no funciona, usa la [guía con ordenador](GUIA-INSTALACION.md).

## 1. Lo que necesitas

- ✅ El **móvil Android** con su **tarjeta SIM** y la batería cargada.
- ✅ Una red **Wi-Fi** y su contraseña.
- ✅ **Otra pantalla** para enseñar el código: un ordenador, una tableta u otro móvil. También vale impreso.

## 2. Restablecer el móvil

⚠️ **Se borra todo**: fotos, contactos, mensajes, WhatsApp y las demás apps. Guarda antes lo que quieras conservar. Si es un móvil recién comprado y aún no lo has encendido, pasa al apartado 3.

1. **Quita las cuentas** de Google, Samsung o Xiaomi en **Ajustes → Cuentas**. Si no, el móvil pedirá la contraseña antigua al arrancar.
2. Restablécelo:
   - **Xiaomi, Redmi y POCO:** *Ajustes → Sobre el teléfono → Restablecer datos de fábrica*.
   - **Samsung y otros:** sigue el [apartado 2 de la guía con ordenador](GUIA-INSTALACION.md#2-borrar-el-móvil-restablecer-de-fábrica).

## 3. Escanear el código

1. En la **primera pantalla de bienvenida** no pulses la flecha: **toca 6 veces seguidas** en un hueco de la pantalla.
2. Se abre el **lector de códigos**. Apunta a este:

<p align="center"><img src="img/qr/qr-instalar-es.png" width="380" alt="Código QR para instalar LlamaditApp en español"></p>

<table><tr>
<td><img src="img/qr/q01-bienvenida.jpg" width="200" alt="Pantalla de bienvenida del móvil recién restablecido"></td>
<td><img src="img/qr/q02-lector.jpg" width="200" alt="Lector de códigos QR"></td>
<td><img src="img/qr/q03-wifi.jpg" width="200" alt="Elegir la red Wi-Fi"></td>
</tr></table>

3. Elige tu red **Wi-Fi** (*Connect to Wi-Fi*) y escribe la contraseña. Se usa para descargar LlamaditApp.

> 🇬🇧 **Las primeras pantallas salen en inglés**, porque el móvil aún no sabe tu idioma. Es normal: el código lo cambia a **español** y pone la hora de la península un poco después.

> 🔒 Usa solo el código de esta página. El móvil instala lo que diga el código y le da el control, así que no escanees uno que te llegue por otro lado. Este descarga la última versión publicada en este repositorio, y Android la rechaza si no lleva la firma de LlamaditApp.

## 4. Aceptar y esperar

1. **Getting your phone ready…** (*Preparando el móvil*): espera unos minutos, sin tocar nada.
2. **This phone isn't private** (*Este móvil no es privado*): pulsa **Accept & continue**.
3. **Servicios de Google**, ya en español: pulsa **Más** hasta el final y luego **Aceptar**. Deja encendido **Usar ubicación**.
4. Si te ofrece añadir una **cuenta**, pulsa **Omitir**. Se puede añadir después desde el panel.

<table><tr>
<td><img src="img/qr/q04-preparando.jpg" width="200" alt="Preparando el móvil"></td>
<td><img src="img/qr/q05-administrado.jpg" width="200" alt="Aviso de que el móvil está administrado"></td>
<td><img src="img/qr/q06-servicios-google.jpg" width="200" alt="Servicios de Google"></td>
<td><img src="img/qr/q07-aceptar.jpg" width="200" alt="Botón Aceptar al final"></td>
</tr></table>

> **¿Qué significa que «no es privado» y que lo gestiona «tu organización»?** Es el aviso que Android enseña siempre que una app controla el móvil entero. Aquí esa app es **LlamaditApp**: lo necesita para el modo quiosco. No hay ninguna empresa detrás, y nadie ve el móvil a distancia si no activas tú la [gestión a distancia](GESTION-A-DISTANCIA.md).

## 5. Abrir LlamaditApp

Si el móvil pregunta qué **aplicación de inicio** usar (*Select a Home app*), elige **LlamaditApp** y pulsa **Siempre** (*Always*). Se abre la pantalla principal, ya con el modo quiosco activo.

<table><tr>
<td><img src="img/qr/q08-pantalla-inicio.jpg" width="200" alt="Elegir LlamaditApp como aplicación de inicio"></td>
</tr></table>

A partir de aquí, sigue la guía con ordenador desde el **[paso 7, crear el PIN del cuidador](GUIA-INSTALACION.md#7-crear-el-pin-del-cuidador)**. Los pasos 5 y 6 (depuración USB e instalador) ya no te hacen falta. No olvides [quitar el PIN de la SIM](GUIA-INSTALACION.md#4-quitar-el-pin-de-la-tarjeta-sim).

## 6. Dos permisos que el código no puede dar

Se activan una sola vez, en el panel del cuidador (**mantén pulsado el reloj 5 segundos**) → **WhatsApp**:

- **Activar acceso a notificaciones**: para que las videollamadas de WhatsApp salgan con la foto grande. Sin él, el resto funciona.
- **Permitir el botón para volver**: solo si vas a usar **WhatsApp completo** y el panel dice que falta.

## 7. Si algo sale mal

| Qué pasa | Qué hacer |
|---|---|
| Al tocar 6 veces no se abre nada | Toca más rápido y siempre en el mismo hueco. Tiene que ser la **primera** pantalla: si has avanzado, vuelve atrás hasta ella. |
| No lee el código | Sube el brillo de la otra pantalla, amplía el código y evita los reflejos. |
| No puede descargar o preparar el móvil | Comprueba que el Wi-Fi tiene internet. Después restablece el móvil y vuelve a escanear. |
| Pide la contraseña de una cuenta antigua | Es la protección antirrobo: escribe la cuenta que tenía el móvil. La próxima vez, quítala antes de restablecer. |
| Quiero otro idioma o zona horaria (Canarias, por ejemplo) | Se cambia después en *Ajustes*, o puedes [crear tu propio código](DESARROLLO.md#instalación-con-código-qr). |

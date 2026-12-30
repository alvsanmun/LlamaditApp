# Guía de instalación paso a paso

Esta guía explica, con capturas de cada pantalla, cómo dejar un móvil Android listo con LlamaditApp, **empezando desde cero**. Está pensada para alguien que no sabe nada de informática: solo hay que seguir los pasos en orden.

**Tiempo:** alrededor de una hora la primera vez.

> 🔄 **¿El móvil ya tiene LlamaditApp y solo quieres la versión nueva?** No sigas esta guía: mira **[Actualizar a la última versión](ACTUALIZAR.md)**. No hace falta restablecer nada y se conserva todo.

> 📷 **¿No tienes ordenador?** Prueba a **[instalar con un código QR](INSTALAR-CON-QR.md)**: es más corto, y luego se sigue por el paso 7 de esta guía. Probado de momento en un Xiaomi.

> 📱 Las capturas son de un **Samsung Galaxy A16** y de un móvil Android "puro" (como los Google Pixel). Si tu móvil es de otra marca, los menús se parecen mucho: cuando no encuentres algo, usa la **lupa de Ajustes** y escribe el nombre de lo que buscas.

---

## Índice

1. [Lo que necesitas](#1-lo-que-necesitas)
2. [Borrar el móvil (restablecer de fábrica)](#2-borrar-el-móvil-restablecer-de-fábrica)
3. [Encender el móvil por primera vez](#3-encender-el-móvil-por-primera-vez)
4. [Quitar el PIN de la tarjeta SIM](#4-quitar-el-pin-de-la-tarjeta-sim)
5. [Activar la "Depuración USB"](#5-activar-la-depuración-usb)
6. [Instalar LlamaditApp desde el ordenador](#6-instalar-llamaditapp-desde-el-ordenador)
7. [Crear el PIN del cuidador](#7-crear-el-pin-del-cuidador)
8. [Añadir los contactos con su foto](#8-añadir-los-contactos-con-su-foto)
9. [Configurar el panel del cuidador](#9-configurar-el-panel-del-cuidador)
   - [9.1. Adaptar la pantalla principal](#91-adaptar-la-pantalla-principal)
   - [9.2. Volver a casa (opcional)](#92-volver-a-casa-opcional)
   - [9.3. Wi-Fi (opcional)](#93-wi-fi-opcional)
   - [9.4. WhatsApp completo (opcional)](#94-whatsapp-completo-opcional)
   - [9.5. Ejercicios (opcional)](#95-ejercicios-opcional)
   - [9.6. Radio (opcional)](#96-radio-opcional)
10. [WhatsApp (opcional)](#10-whatsapp-opcional)
11. [Ajuste de batería recomendado](#11-ajuste-de-batería-recomendado)
12. [Comprobar que todo funciona y entregar el móvil](#12-comprobar-que-todo-funciona-y-entregar-el-móvil)
13. [Si algo sale mal](#13-si-algo-sale-mal)

---

## 1. Lo que necesitas

- ✅ El **móvil Android** (Android 8.0 o más nuevo) con su **tarjeta SIM** puesta.
- ✅ El **PIN de la tarjeta SIM** (viene en la tarjeta de plástico donde venía la SIM).
- ✅ Un **ordenador con Windows** y conexión a internet.
- ✅ Un **cable USB** que sirva para pasar datos (el del cargador del móvil suele valer).
- ✅ Las **fotos de las personas** a las que va a llamar. Se pueden hacer con el propio móvil.
- ✅ Opcional: una **cuenta de Google** y WhatsApp, si va a hacer videollamadas.

> ⚠️ **Importante:** en el paso 2 se borra todo lo que hay en el móvil (fotos, contactos, aplicaciones). Si es un móvil usado, guarda antes lo que quieras conservar.

---

## 2. Borrar el móvil (restablecer de fábrica)

LlamaditApp solo puede tomar el control del móvil si está **recién borrado**, como nuevo. Si el móvil es nuevo y nunca lo has encendido, **salta al paso 3**.

### En un Samsung

1. Abre **Ajustes** (el icono de la rueda dentada) y baja hasta **Administración general**.
2. Entra en **Restablecer**.
3. Baja hasta el final y pulsa **Restablecer todos los datos**. Después pulsa el botón **Restablecer** y confirma.

<table><tr>
<td><img src="img/guia/s02-ajustes-abajo.jpg" width="230" alt="Ajustes de Samsung con Administración general"></td>
<td><img src="img/guia/s03-administracion-general.jpg" width="230" alt="Administración general con Restablecer"></td>
<td><img src="img/guia/s04-restablecer.jpg" width="230" alt="Restablecer todos los datos"></td>
</tr><tr>
<td align="center">① Administración general</td><td align="center">② Restablecer</td><td align="center">③ Restablecer todos los datos</td>
</tr></table>

### En otros móviles

Abre **Ajustes**, pulsa la **lupa** de arriba, escribe **fabrica** y elige **Volver al estado de fábrica (borrar todo)**. Después pulsa **Borrar todos los datos**.

<table><tr>
<td><img src="img/guia/e03-buscar-fabrica.jpg" width="230" alt="Buscar fábrica en Ajustes"></td>
<td><img src="img/guia/e04-borrar-todo.jpg" width="230" alt="Opciones de restablecimiento"></td>
<td><img src="img/guia/e05-confirmar-borrado.jpg" width="230" alt="Confirmar el borrado"></td>
</tr><tr>
<td align="center">① Busca "fabrica"</td><td align="center">② Volver al estado de fábrica</td><td align="center">③ Borrar todos los datos</td>
</tr></table>

El móvil se apagará y tardará unos minutos en volver a encenderse.

---

## 3. Encender el móvil por primera vez

Al encenderse aparece el **asistente de bienvenida**, que hace varias preguntas. Contesta así:

| Pregunta | Qué hacer |
|---|---|
| Idioma | Elige **Español** (o el idioma de la persona). |
| Conectarse a una red Wi-Fi | Puedes conectarte o **Saltar**. LlamaditApp apagará el Wi-Fi después. |
| Copiar aplicaciones y datos | **No copiar**. |
| **Cuenta de Google** | **Saltar / Omitir**. ⚠️ No añadas ninguna cuenta ahora: si la añades, LlamaditApp no podrá activarse. Se puede añadir al final (paso 10). |
| Cuenta de Samsung | **Omitir**. |
| **Proteger el teléfono** (PIN, patrón, huella, cara) | **Omitir / Ahora no**. ⚠️ No pongas ningún bloqueo: LlamaditApp quita la pantalla de bloqueo para que la persona no tenga que desbloquear nada. |
| Servicios de Google, ubicación | Puedes **Aceptar**. Deja la **ubicación activada**: la necesita el botón SOS. |
| Cualquier otra pregunta | **Omitir**, **Ahora no** o **Siguiente**. |

Al terminar verás la pantalla de inicio normal del móvil.

---

## 4. Quitar el PIN de la tarjeta SIM

Así, si el móvil se apaga y se vuelve a encender, funcionará solo, sin que nadie tenga que escribir el PIN.

**Samsung:** **Ajustes → Seguridad y privacidad → Más ajustes de seguridad → Seguridad de tarjeta SIM** y **apaga** el interruptor **Bloquear tarjeta SIM**. Te pedirá el PIN actual de la SIM.

<table><tr>
<td><img src="img/guia/s07-seguridad-privacidad.jpg" width="230" alt="Seguridad y privacidad"></td>
<td><img src="img/guia/s13-mas-seguridad.jpg" width="230" alt="Más ajustes de seguridad"></td>
<td><img src="img/guia/s14-seguridad-sim.jpg" width="230" alt="Bloquear tarjeta SIM apagado"></td>
</tr><tr>
<td align="center">① Seguridad y privacidad<br>(baja hasta "Más ajustes de seguridad")</td><td align="center">② Seguridad de tarjeta SIM</td><td align="center">③ Así debe quedar: <b>apagado</b></td>
</tr></table>

**Otros móviles:** en **Ajustes**, pulsa la **lupa** y escribe **SIM**. Busca **Bloqueo de SIM** o **Bloquear tarjeta SIM** y apágalo.

---

## 5. Activar la "Depuración USB"

Es un permiso que deja al ordenador instalar LlamaditApp. Se hace en tres partes.

### 5.1. Solo en Samsung: desactivar el "Bloqueador automático"

Si está activado, no deja activar la Depuración USB. **Ajustes → Seguridad y privacidad → Bloqueador automático → Desactivado.**

> Si no lo encuentras, pulsa la lupa de Ajustes y escribe **Bloqueador automático**. Si no aparece, es que tu móvil no lo tiene: sigue con el paso 5.2.

### 5.2. Activar las "Opciones de desarrollador"

1. En **Ajustes**, entra en **Acerca del teléfono** (en Samsung está al final de la lista).
2. Entra en **Información de software**.
3. Busca **Número de compilación** y **tócalo 7 veces seguidas**. El móvil irá avisando ("Te quedan 3 pasos…") hasta que diga **"Ahora eres desarrollador"**. Si pide el PIN de la pantalla, escríbelo (no debería, porque no pusimos ninguno).

<table><tr>
<td><img src="img/guia/s09-acerca-telefono.jpg" width="230" alt="Acerca del teléfono"></td>
<td><img src="img/guia/s10-informacion-software.jpg" width="230" alt="Información de software con Número de compilación"></td>
<td><img src="img/guia/e09-pasos-desarrollador.jpg" width="230" alt="Te quedan 3 pasos"></td>
<td><img src="img/guia/e10-ya-desarrollador.jpg" width="230" alt="Ahora eres desarrollador"></td>
</tr><tr>
<td align="center">① Acerca del teléfono →<br>Información de software</td><td align="center">② Toca 7 veces<br><b>Número de compilación</b></td><td align="center">③ Va avisando…</td><td align="center">④ …hasta "Ahora eres<br>desarrollador"</td>
</tr></table>

### 5.3. Activar la "Depuración por USB"

Vuelve atrás a **Ajustes**. Al final de la lista ha aparecido **Opciones de desarrollador**. Entra, baja hasta el apartado **Depuración** y **enciende** **Depuración por USB**. Acepta el aviso que aparece.

> **Solo en Xiaomi, Redmi y POCO:** las **Opciones de desarrollador** están en **Ajustes → Ajustes adicionales**. Activa también **Instalar vía USB** (suele pedir una SIM puesta y una cuenta de Xiaomi; quita después la cuenta, como en el paso de las cuentas). Durante la instalación, el móvil enseña la ventana **Instalar vía USB**: pulsa **Instalar** antes de 10 segundos.

<table><tr>
<td><img src="img/guia/s02-ajustes-abajo.jpg" width="230" alt="Opciones de desarrollador al final de Ajustes"></td>
<td><img src="img/guia/s11-opciones-desarrollador.jpg" width="230" alt="Opciones de desarrollador"></td>
<td><img src="img/guia/s12-depuracion-usb.jpg" width="230" alt="Depuración por USB activada"></td>
</tr><tr>
<td align="center">① Opciones de desarrollador<br>(al final de Ajustes)</td><td align="center">② Baja hasta "Depuración"</td><td align="center">③ Enciende<br><b>Depuración por USB</b></td>
</tr></table>

---

## 6. Instalar LlamaditApp desde el ordenador

### 6.1. Descargar el instalador

En el ordenador, abre esta página: **<https://github.com/alvsanmun/LlamaditApp/releases/latest>**

Baja hasta **Assets** y pulsa **Instalador-LlamaditApp-Windows.zip**. Se descargará en tu carpeta **Descargas**.

<img src="img/guia/p01-descargar-instalador.jpg" width="760" alt="Página de descarga con el instalador">

### 6.2. Descomprimir el instalador

1. Abre la carpeta **Descargas** (en el Explorador de archivos de Windows).
2. Haz **clic derecho** sobre **Instalador-LlamaditApp-Windows.zip** y elige **Extraer todo…**
3. Pulsa **Extraer**.

<table><tr>
<td><img src="img/guia/p02-zip-descargado.jpg" width="420" alt="El archivo zip en Descargas"></td>
<td><img src="img/guia/p03-extraer-todo.jpg" width="340" alt="Ventana Extraer carpetas comprimidas"></td>
</tr><tr>
<td align="center">① Clic derecho → <b>Extraer todo…</b></td><td align="center">② Pulsa <b>Extraer</b></td>
</tr></table>

Se abrirá una carpeta con tres archivos:

<img src="img/guia/p04-carpeta-instalador.jpg" width="620" alt="Carpeta con Instalar LlamaditApp.bat">

### 6.3. Conectar el móvil

1. Conecta el móvil al ordenador con el **cable USB**.
2. Si el móvil pregunta qué hacer con el USB, elige **Transferir archivos**.

### 6.4. Ejecutar el instalador

1. Haz **doble clic** en **Instalar LlamaditApp.bat**.
2. Si Windows muestra **"Windows protegió su PC"**, pulsa **Más información** y después **Ejecutar de todas formas**. (Windows avisa con cualquier programa que no conoce; el instalador es seguro y su código es público.)
3. Se abre una ventana negra. Lee lo que pone y pulsa la tecla **Intro** del teclado.

<img src="img/guia/p05-instalador-inicio.jpg" width="760" alt="Ventana del instalador al empezar">

4. **Mira el móvil:** aparecerá el aviso **"¿Permitir depuración USB?"**. Marca **Permitir siempre desde este ordenador** y pulsa **Permitir**.
5. Espera. El instalador descarga lo necesario e instala LlamaditApp. Tarda uno o dos minutos. Al final verás **"¡Listo!"**:

<img src="img/guia/p06-instalador-fin.jpg" width="760" alt="Ventana del instalador al terminar con todos los pasos en verde">

En el móvil, LlamaditApp se abre sola y ya no se puede salir de ella:

<p align="center"><img src="img/guia/e13-recien-instalada.jpg" width="260" alt="LlamaditApp recién instalada"></p>

Ya puedes **desconectar el cable**. Pulsa Intro para cerrar la ventana del instalador.

> ❌ ¿El instalador ha mostrado un error en rojo? Lee lo que dice: suele explicar qué hacer. Lo más habitual es que el móvil tenga alguna **cuenta** añadida: quítala o vuelve a borrar el móvil (paso 2). Consulta también el [apartado 13](#13-si-algo-sale-mal).

---

## 7. Crear el PIN del cuidador

El **panel del cuidador** es donde se configura todo. Está escondido para que la persona no entre sin querer.

1. **Mantén el dedo pulsado sobre la hora** (el reloj grande) durante **5 segundos**, hasta que el móvil vibre.
2. Escribe un **PIN de 4 cifras** que solo sepas tú.
3. Escríbelo **otra vez** para confirmarlo.

<table><tr>
<td><img src="img/guia/e14-crear-pin.jpg" width="230" alt="Crear un PIN de 4 cifras"></td>
<td><img src="img/guia/e16-repetir-pin.jpg" width="230" alt="Repetir el PIN"></td>
<td><img src="img/guia/e17-panel-cuidador.jpg" width="230" alt="Panel del cuidador"></td>
</tr><tr>
<td align="center">① Crea el PIN</td><td align="center">② Repítelo</td><td align="center">③ Ya estás en el panel</td>
</tr></table>

> ⚠️ **Apunta el PIN en un lugar seguro.** Sin él no se puede volver a entrar al panel, y la única solución sería borrar el móvil y empezar de nuevo.

---

## 8. Añadir los contactos con su foto

La persona verá **solo las fotos** de los contactos marcados con una **estrella** (favoritos). Hay dos formas de añadirlos, y se pueden combinar:

- **A. En el propio móvil**, desde el panel del cuidador (abajo, paso a paso).
- **B. Desde cualquier ordenador o móvil**, con una **cuenta de Google** ([ver más abajo](#opción-b-desde-una-cuenta-de-google)). Es la más cómoda si el cuidador no vive con la persona: los cambios llegan solos al móvil.

### Opción A: en el propio móvil, desde el panel

1. En el panel del cuidador, toca el apartado **Personas** y pulsa **Añadir persona** (el botón de borde discontinuo). Se abre el formulario **Nueva persona**, sin salir de LlamaditApp.
2. **La foto:** pulsa **Hacer una foto** (para hacerla en ese momento) o **Elegir de la galería**. Se recorta sola en cuadrado.
3. Escribe el **nombre** y el **teléfono** (con el prefijo si es de otro país, por ejemplo +351).
4. Si la persona usa WhatsApp, activa **Tiene WhatsApp (videollamada)**.
5. Si el móvil tiene una cuenta de Google, elige si se guarda en ella (recomendado: así no se pierde si se rompe el móvil) o **Solo en este móvil**.
6. Pulsa **Guardar**. La persona ya sale en **Personas** y en la pantalla de llamar, con la **estrella ★** (favorito) puesta.

<p align="center">
  <img src="img/capturas/48-panel-persona-nueva.jpg" width="230" alt="Formulario Nueva persona: foto, nombre, teléfono y WhatsApp">
</p>

> 💡 Usa una foto **de cerca de la cara**, con buena luz y que se reconozca bien. Es lo único que verá la persona.

- Si el teléfono **ya está en la agenda**, el formulario lo dice y ofrece **Añadir a … a la lista** en lugar de crear otra persona.
- **Elegir de la agenda** busca entre los contactos que ya tiene el móvil y añade el elegido.
- Para cambiar la foto, el nombre o el teléfono más tarde: toca a la persona en **Personas** → **Cambiar foto, nombre o teléfono**.

Repite para cada persona (lo ideal son entre 4 y 6).

### Opción B: desde una cuenta de Google

<table><tr>
<td><img src="img/capturas/26-panel-cuenta-google.jpg" width="230" alt="Sección Contactos desde una cuenta de Google"></td>
</tr><tr>
<td align="center">Panel → <b>Personas</b> → abajo,<br><b>Contactos desde una cuenta de Google</b></td>
</tr></table>

1. **Crea una cuenta de Google solo para este móvil** (por ejemplo, una dirección del tipo *nombre.llamadita@gmail.com*) desde tu ordenador en [accounts.google.com](https://accounts.google.com). Si usas tu cuenta personal, también aparecerán en el móvil tus propios contactos favoritos.
2. En el panel del cuidador, toca **Personas** y, abajo del todo, en **Contactos desde una cuenta de Google**, pulsa **Añadir una cuenta de Google** e inicia sesión con esa cuenta. Como el móvil lo gestiona LlamaditApp, Google lo llama "cuenta de trabajo": es normal, escribe el correo igualmente.
3. Vuelve a LlamaditApp con la flecha de atrás: el panel sigue abierto y el modo quiosco en pausa hasta que salgas de él, así que el inicio de sesión no se corta. La cuenta aparece en el panel con el número de **favoritos (★)** que trae. Deja activado **Sincronizar los contactos automáticamente**.
4. Desde **cualquier ordenador o móvil**, entra en [contacts.google.com](https://contacts.google.com) con esa cuenta y **crea el contacto**: nombre, teléfono y **foto** (de cerca de la cara).
5. **Márcalo con la estrella ☆** (favorito). Sin la estrella no aparecerá en LlamaditApp.
6. En unos minutos llega al móvil (necesita datos móviles o Wi-Fi). Para no esperar, pulsa **Sincronizar ahora** en el panel.

> 💡 Si el panel avisa de que **la sincronización automática del móvil está desactivada**, pulsa **Activar la sincronización automática**: sin ella, los cambios no llegan solos.

> Quién tiene WhatsApp (paso 10) se marca siempre en el panel del móvil: no viene de Google.

---

## 9. Configurar el panel del cuidador

El panel empieza con una **portada**: arriba, una tarjeta azul oscuro dice si el **modo quiosco** está activo (con un botón para pausarlo) y cuántas cosas hay **por revisar**. Debajo están los **apartados**; cada uno resume cómo está y, si falta algo, lo dice en color ámbar (por ejemplo, "Falta la foto del portal"). Toca un apartado para abrirlo y la flecha de arriba para volver.

Empieza por **Personas**:

- **Orden:** arrastra los **seis puntos** de la izquierda de cada persona para subirla o bajarla. Pon arriba a quien más va a llamar; es el orden de **Llamar** y de **Videollamada**.
- **Qué puede hacer cada una:** toca a una persona y elige con los interruptores si es el **contacto de emergencia (SOS)** (a quién llama y avisa el botón rojo), si **tiene WhatsApp** (para la videollamada, ver paso 10) y si **puede pedir la ubicación por SMS** enviando la palabra **UBICACION**.
- Las etiquetas de colores lo resumen de un vistazo: **SOS**, **Vídeo**, **Ubicación** y, en naranja, **Sin foto**.

<table><tr>
<td><img src="img/capturas/15-panel-1.jpg" width="230" alt="Portada del panel con el estado del modo quiosco y los apartados"></td>
<td><img src="img/guia/e31-panel-con-contacto.jpg" width="230" alt="Personas: favoritos con foto y etiquetas"></td>
<td><img src="img/capturas/44-panel-persona.jpg" width="230" alt="Ficha de una persona con sus interruptores"></td>
<td><img src="img/guia/e32-llamar-con-contacto.jpg" width="230" alt="Pantalla Llamar con la foto"></td>
</tr><tr>
<td align="center">① La portada</td><td align="center">② Personas</td><td align="center">③ La ficha de una persona</td><td align="center">④ Lo que verá la persona<br>en <b>Llamar</b></td>
</tr></table>

En **Emergencia (SOS)** también se elige el contacto del SOS, y en **Ubicación por SMS**, quién puede pedirla y con qué palabras.

### 9.1. Adaptar la pantalla principal

En el apartado **Pantalla principal** se ve una **vista previa** de lo que verá la persona. Para cada botón:

- **↑ ↓** para cambiarlo de sitio (también el reloj y la batería).
- **Pequeño**, **Mediano** o **Grande**: los pequeños y medianos ocupan media fila; los grandes, la fila entera.
- El **interruptor** lo muestra u oculta. Oculta lo que la persona no vaya a usar: cuantos menos botones, más fácil.

El **reloj** siempre se ve (es la entrada a este panel), pero se puede mover. **Volver al diseño original** lo deja todo como venía.

Más abajo, en **Botón para volver**, elige cómo saldrá la persona de cada pantalla: la **casa grande de arriba** (como viene) o una **flecha abajo a la izquierda**, parecida al botón Atrás de los móviles. Si ya estaba acostumbrada a esa flecha, la segunda opción le resultará más familiar. El cambio se ve al momento.

<table><tr>
<td><img src="img/capturas/28-panel-boton-volver.jpg" width="230" alt="Elegir el botón para volver"></td>
<td><img src="img/capturas/29-flecha-abajo.jpg" width="230" alt="La flecha abajo a la izquierda"></td>
</tr><tr>
<td align="center">① Elige casa o flecha</td><td align="center">② Así queda con la flecha</td>
</tr></table>

En el apartado **Emergencia (SOS)**, abajo, en **Dibujo del botón SOS**, elige lo que mejor reconozca la persona: las letras **SOS**, una **ambulancia**, una **cruz**, una **sirena**, un **corazón** o una **señal de peligro**.

<table><tr>
<td><img src="img/capturas/20-panel-pantalla.jpg" width="230" alt="Vista previa de la pantalla principal"></td>
<td><img src="img/capturas/21-panel-botones.jpg" width="230" alt="Flechas, tamaño e interruptor de cada botón"></td>
<td><img src="img/capturas/22-panel-dibujo-sos.jpg" width="230" alt="Dibujos del botón SOS"></td>
<td><img src="img/capturas/17-inicio-personalizado.jpg" width="230" alt="Pantalla principal personalizada"></td>
</tr><tr>
<td align="center">① Vista previa</td><td align="center">② Mover, tamaño, ocultar</td><td align="center">③ Dibujo del SOS</td><td align="center">④ Resultado</td>
</tr></table>

### 9.2. Volver a casa (opcional)

Un botón para cuando la persona se desoriente en la calle: enseña la **dirección de casa en grande** (para la policía o un vecino) y una **flecha** que abre la **ruta a pie de Google Maps con voz**. Al llegar, muestra la **foto del portal**. Todo se configura en el apartado **Volver a casa**.

<table><tr>
<td><img src="img/capturas/23-panel-volver-casa.jpg" width="230" alt="Marcar la casa"></td>
<td><img src="img/capturas/24-panel-portal-avisos.jpg" width="230" alt="Foto del portal y avisos"></td>
<td><img src="img/capturas/18-volver-a-casa.jpg" width="230" alt="Lo que ve la persona"></td>
<td><img src="img/capturas/19-llegada-portal.jpg" width="230" alt="Al llegar a casa"></td>
</tr><tr>
<td align="center">① Marcar la casa</td><td align="center">② Foto y avisos</td><td align="center">③ Dirección y flecha</td><td align="center">④ Al llegar</td>
</tr></table>

1. **Marca la casa.** Estando en ella, pulsa **Usar mi ubicación actual (estoy en la casa)**: la dirección se rellena sola. Si no estás allí, escribe la dirección y pulsa **Buscar esta dirección en el mapa**.
2. **Revisa la dirección** y añade el piso y la puerta (por ejemplo, *Calle Mayor 12, 3º B, Sevilla*). Es lo que se enseñará en grande.
3. **Foto del portal:** pulsa **Hacer una foto del portal** y hazla desde la acera, de día, como lo vería la persona al llegar (también se puede elegir de la galería).
4. **Avisos por SMS** al contacto del SOS:
   - **Avisar por SMS al pulsar el botón** (activado por defecto): avisa de que quiere volver a casa, con su ubicación.
   - **Enviar la ubicación cada 10 minutos durante la ruta** (desactivado por defecto): mientras va de camino, y un último SMS al llegar.

   Al activarlos, el panel avisa de que **los SMS podrían cobrarse** según la tarifa de la línea. Compruébalo con el operador.
5. Pulsa **Probar la ruta** y acepta las pantallas de bienvenida de **Google Maps** (solo la primera vez), para que la persona no se las encuentre.
6. **Descarga el mapa de la ciudad** para que la ruta funcione sin datos: activa un momento el Wi-Fi (paso 9.3), pulsa **Probar la ruta**, cierra la navegación con la **X**, toca la **foto de perfil** (arriba a la derecha) → **Mapas sin conexión** → **Selecciona tu propio mapa**, encuadra la ciudad y pulsa **Descargar**.
7. Sube a **Pantalla principal** y activa el interruptor de **Volver a casa**.

<table><tr>
<td><img src="img/capturas/25-aviso-sms.jpg" width="230" alt="Aviso del coste de los SMS"></td>
</tr><tr>
<td align="center">Aviso al activar un SMS</td>
</tr></table>

### 9.3. Wi-Fi (opcional)

Por defecto el móvil va **solo con la SIM**: el Wi-Fi está apagado y nadie lo puede encender. Si en casa hay Wi-Fi, en el apartado **Conexión**, activa **Usar el Wi-Fi** y pulsa **Elegir una red Wi-Fi** para conectarte. Al apagarlo se vuelve a bloquear; la red queda guardada para la próxima vez.

<table><tr>
<td><img src="img/capturas/27-panel-wifi.jpg" width="230" alt="Wi-Fi encendido"></td>
</tr><tr>
<td align="center">Wi-Fi encendido</td>
</tr></table>

### 9.4. WhatsApp completo (opcional)

Además de las videollamadas, la persona puede usar **WhatsApp entero** (chats, notas de voz, fotos y vídeos) con un botón aparte. Necesita WhatsApp instalado (paso 10).

1. En el apartado **Pantalla principal**, activa el interruptor de **WhatsApp (chats)** y colócalo donde quieras.
2. En el apartado **WhatsApp**, abajo, en **WhatsApp completo**, comprueba que pone **"El botón para volver encima de WhatsApp está permitido"**. Si no, pulsa **Permitir el botón para volver**, toca **LlamaditApp**, activa el interruptor y vuelve atrás.
3. Pruébalo: el botón verde claro abre WhatsApp, y la **pestaña con la casa** del borde derecho vuelve a LlamaditApp.

<table><tr>
<td><img src="img/capturas/32-panel-whatsapp-completo.jpg" width="230" alt="Sección WhatsApp completo"></td>
<td><img src="img/capturas/30-whatsapp-boton.jpg" width="230" alt="Botón de WhatsApp con mensajes nuevos"></td>
<td><img src="img/capturas/31-whatsapp-casa.jpg" width="230" alt="Pestaña de la casa encima de los chats"></td>
</tr><tr>
<td align="center">① Permiso de la pestaña</td><td align="center">② Botón con el número<br>de mensajes nuevos</td><td align="center">③ La casa para volver</td>
</tr></table>

> Dentro del modo quiosco, WhatsApp no puede abrir otras apps: los enlaces a páginas web o "compartir con…" no funcionan. Los chats, los audios, la cámara y las llamadas, sí.

### 9.5. Ejercicios (opcional)

Ocho ejercicios para mantener la memoria, la atención y el cálculo: cálculos sencillos, parejas de cartas, pintar por números, sopa de letras, ¿quién es? (con las fotos de la familia), repetir una secuencia, contar dinero y puzle con fotos. Están explicados uno a uno en las [funciones](FUNCIONES.md#12-ejercicios).

1. En el apartado **Pantalla principal**, activa el interruptor de **Ejercicios** y colócalo donde quieras.
2. En el apartado **Ejercicios**, apaga los que no le vayan a servir a la persona (por ejemplo, la sopa de letras si no lee).
3. Elige el **nivel de inicio** de cada uno: **1** es muy fácil. Después sube solo tras 5 partidas seguidas bien hechas y baja tras 3 con fallos; aquí verás cuántas partidas lleva.
4. Para **¿Quién es?** hacen falta al menos **2 favoritos con foto**. Es el único ejercicio con sonido (la voz del móvil dice el nombre), así que comprueba que se oye.

La persona juega **tandas de 5 partidas**: los puntos de arriba marcan por cuál va y, al terminar, sale un **premio** con pegatinas y dos botones, para jugar otra vez o volver a los juegos.

<table><tr>
<td><img src="img/capturas/43-panel-ejercicios.jpg" width="230" alt="Sección Ejercicios del panel"></td>
<td><img src="img/capturas/34-ejercicios-menu.jpg" width="230" alt="Menú de ejercicios"></td>
<td><img src="img/capturas/35-ejercicio-calculo.jpg" width="230" alt="Cálculo con manzanas y tres respuestas"></td>
<td><img src="img/capturas/47-ejercicio-premio.jpg" width="230" alt="Premio al terminar la tanda"></td>
</tr><tr>
<td align="center">① Activar y elegir el nivel</td><td align="center">② El menú que verá la persona</td><td align="center">③ Un ejercicio</td><td align="center">④ El premio</td>
</tr></table>

Pulsa la **casa** de arriba (o la flecha de abajo) para volver a la pantalla principal.

### 9.6. Radio (opcional)

La persona puede escuchar la radio tocando el logotipo de una emisora. Usa **datos móviles** (unos 30 a 60 MB por hora), así que conviene una tarifa con datos suficientes.

1. En el apartado **Radio** del panel, pulsa **Las más escuchadas del país** o busca una emisora por su nombre, y pulsa el **+** de las que quieras (mejor pocas: 4 a 6).
2. Ordénalas con las flechas ↑ ↓ y elige cuándo se **apaga sola** (por defecto, a la hora).
3. En el apartado **Pantalla principal**, activa el interruptor de **Radio**.
4. Pruébala: toca un logotipo y comprueba que suena y que los botones de volumen la suben y la bajan. El botón rojo la para.

<table><tr>
<td><img src="img/capturas/45-panel-radio.jpg" width="230" alt="Apartado Radio: emisoras elegidas y apagado automático"></td>
<td><img src="img/capturas/46-radio.jpg" width="230" alt="Pantalla de la radio con los logotipos de las emisoras"></td>
</tr><tr>
<td align="center">① Elegir las emisoras</td><td align="center">② Lo que verá la persona</td>
</tr></table>

Todo está explicado en las [funciones](FUNCIONES.md#13-radio).

---

> 📱 **Gestión a distancia (opcional):** si el cuidador no vive con la persona, puede gestionar el móvil desde su propio móvil Android o desde el ordenador. Se prepara aparte, con la guía [Gestión a distancia](GESTION-A-DISTANCIA.md).

### 9.7. Cámara y fotos (opcional)

La persona puede hacer fotos con la cámara de atrás o la de delante, y verlas, con botones muy sencillos. No gasta datos.

1. En **Pantalla principal**, activa **Cámara**, **Fotos** o los dos.
2. Con la gestión a distancia, también puedes activarlos desde la app o la web del cuidador, en **Pantalla principal**.
3. Enseña a la persona el círculo blanco, que hace la foto, y la papelera de **Fotos**, que pide confirmar antes de borrar.

Las fotos están también en la Galería del móvil, en el álbum **LlamaditApp**.

### 9.8. Batería baja (opcional)

En el apartado **Batería baja**, activa **Recordarle que cargue el móvil** y elige a qué porcentaje avisa (el 20 % va bien). Pulsa **Probar el aviso** para ver cómo es y enséñale a la persona que, al verlo, tiene que **enchufar el cargador** (el aviso se quita solo) o tocar el botón verde.

### 9.9. Pastillas (opcional)

1. En el apartado **Pastillas**, activa **Avisos de las pastillas** y pulsa **Añadir una pastilla**.
2. Elige la **hora** con − y +, **cuántas** (½ es media pastilla) y haz una **foto de la caja**, de frente y con luz: es lo que verá la persona.
3. Repite con cada pastilla. Las de la misma hora salen una detrás de otra.
4. Desde el día siguiente, en ese mismo apartado verás el **Historial**: si se ha tomado cada toma y a qué hora la confirmó, si ha dicho que no se la toma (botón rojo del aviso) o si no ha contestado, con la foto de cada caja para saber qué pastilla era (también desde la app o la web del cuidador).
4. Pulsa **Probar el aviso** con la persona delante: tiene que tocar el **botón verde** cada vez que se toma una. El gris del reloj lo deja para dentro de 15 minutos.

Con la gestión a distancia también puedes añadirlas, cambiarlas y hacer la foto desde la app o la web del cuidador, y verás en la actividad si las ha confirmado.

### 9.10. Periódicos (opcional)

En el apartado **Periódicos**, activa **Mostrar el botón Periódicos** y elige qué periódicos ve: están por secciones (actualidad, deportes, economía, tecnología, ciencia, salud, motor, cocina y cine); de entrada solo están los de actualidad. Si eliges de varias secciones, la persona verá primero un botón con un dibujo por cada sección. Gasta datos móviles. Los avisos de cookies y los anuncios que tapan la noticia se quitan solos.

## 10. WhatsApp (opcional)

Solo si la persona va a hacer **videollamadas de WhatsApp**.

1. Si no añadiste ya una **cuenta de Google** (paso 8, opción B), añádela: Play Store la necesita.
2. En el panel, apartado **WhatsApp**, pulsa **Instalar WhatsApp**. Se abre Play Store directamente en WhatsApp: pulsa **Instalar**, luego **Abrir**, y regístralo con el número de la SIM (llegará un SMS con un código).
3. En Play Store, toca tu foto de perfil → **Ajustes → Preferencias de red → Actualizar aplicaciones automáticamente → Usando cualquier red**.
4. **Que WhatsApp no se duerma** (imprescindible): si no, las videollamadas pueden no sonar. Desde el panel, apartado **PIN y modo quiosco** → **Abrir Ajustes de Android** → **Samsung:** **Batería → Límites de uso en segundo plano → Aplicaciones sin autoinactivación → +**, marca **WhatsApp** y pulsa **Añadir** (capturas en el [apartado 11](#11-ajuste-de-batería-recomendado)). **Otros móviles:** **Aplicaciones → WhatsApp → Batería → Sin restricciones**.
5. Vuelve a LlamaditApp con la flecha de atrás (o el botón de inicio del móvil): sigue abierto el panel. En **Personas**, toca a cada persona que use WhatsApp y activa **Tiene WhatsApp (videollamada)** (también se puede marcar en el apartado **WhatsApp**).
6. Sal del panel con la **casa** de la portada (o pulsa **Terminar** en la tarjeta azul de arriba). Al salir, LlamaditApp le da a WhatsApp los permisos de cámara, micrófono y contactos.

> 💡 Mientras configuras cosas fuera de LlamaditApp (Play Store, la cuenta de Google, los Ajustes…), **el modo quiosco queda en pausa** y la tarjeta azul de la portada dice **"En pausa mientras configuras"**, con un botón **Terminar**. Así el móvil no salta a la pantalla principal a mitad del proceso, aunque se apague la pantalla esperando una descarga. El quiosco vuelve al salir del panel, al pulsar **Terminar** o, si se te olvida, a los 30 minutos sin volver al panel.

---

## 11. Ajuste de batería recomendado

Samsung "duerme" las aplicaciones que se usan poco para ahorrar batería. Si duerme WhatsApp, las videollamadas pueden llegar tarde. LlamaditApp no hace falta añadirla: Android ya la protege.

**Samsung:** con el quiosco en pausa, **Ajustes → Batería → Límites de uso en segundo plano → Aplicaciones sin autoinactivación**, pulsa **+**, marca **WhatsApp** y pulsa **Añadir**.

<table><tr>
<td><img src="img/guia/s15-bateria-abajo.jpg" width="230" alt="Batería con Límites de uso en segundo plano"></td>
<td><img src="img/guia/s16-limites-segundo-plano.jpg" width="230" alt="Límites de uso en segundo plano"></td>
<td><img src="img/guia/s18-anadir-app.jpg" width="230" alt="Seleccionar aplicaciones"></td>
<td><img src="img/guia/s20-sin-autoinactivacion-lista.jpg" width="230" alt="WhatsApp en la lista"></td>
</tr><tr>
<td align="center">① Límites de uso<br>en segundo plano</td><td align="center">② Aplicaciones sin<br>autoinactivación</td><td align="center">③ Pulsa <b>+</b>, marca WhatsApp<br>→ <b>Añadir</b></td><td align="center">④ Así debe quedar</td>
</tr></table>

Hay más ajustes que conviene revisar ("No molestar" desactivado, ubicación encendida, etc.). Están todos en la **[configuración recomendada](CONFIGURACION.md)**.

Al terminar, **activa el modo quiosco** otra vez desde el panel.

---

## 12. Comprobar que todo funciona y entregar el móvil

Prueba cada cosa antes de entregarlo:

- [ ] **Llamar:** toca una foto y comprueba que llama. Cuelga con el botón rojo.
- [ ] **Recibir una llamada:** llama al móvil desde otro teléfono. Debe salir la foto en grande, vibrar, cogerse con el botón verde y colgarse con el rojo.
- [ ] **SOS** (avisa antes a la persona de confianza): mantén pulsado el botón rojo 2 segundos. Debe llamar y enviarle un SMS con la ubicación.
- [ ] **Ubicación:** desde el móvil de un familiar, envía un SMS con la palabra **UBICACION**. Debe llegar la respuesta con un enlace de Google Maps.
- [ ] **Volumen:** pulsa los botones de volumen; debe aparecer un panel grande.
- [ ] **Volver a casa** (si se usa): lejos de casa, pulsa el botón marrón (debe salir la dirección y, si está activado, llegar el SMS) y luego la flecha; al llegar debe salir la foto del portal.
- [ ] **WhatsApp completo** (si se usa): abre WhatsApp con el botón verde claro, envía una nota de voz y vuelve con la pestaña de la casa.
- [ ] **Ejercicios** (si se usan): abre cada ejercicio activado y termina una partida. En **¿Quién es?** debe oírse el nombre.
- [ ] **Contactos de Google** (si se usan): crea un contacto con estrella en contacts.google.com y comprueba que aparece en **Llamar**.
- [ ] **WhatsApp** (si se usa): haz una videollamada desde la foto y recibe otra. Comprueba que WhatsApp está en **Aplicaciones sin autoinactivación**.
- [ ] **Reinicio:** apaga y enciende el móvil. Debe arrancar directamente en LlamaditApp.
- [ ] **Bloqueo:** intenta salir con los botones de inicio y de aplicaciones recientes. No debe dejar.

Antes de entregarlo:

- En la portada del panel, comprueba que la tarjeta de arriba dice **Modo quiosco activo** y, a ser posible, **Todo listo** (sin cosas por revisar).
- Configura los **móviles de los familiares** para que las llamadas y SMS del SOS suenen aunque estén en silencio: en **iPhone**, en el contacto → **Tono** → **Saltar silencio**; en **Android**, marca el contacto como favorito y permítelo en **No molestar**.

🎉 **¡Listo!** El móvil ya está preparado.

---

## 13. Si algo sale mal

| Problema | Solución |
|---|---|
| No encuentro "Número de compilación" | En Ajustes, pulsa la lupa y escribe **compilación**. |
| No me deja activar la Depuración USB | En Samsung, desactiva antes el **Bloqueador automático** (paso 5.1). |
| El instalador dice "No encuentro el móvil" | Prueba **otro cable** (muchos solo cargan). Comprueba que la **Depuración por USB** está encendida. Desbloquea el móvil y mira si pide **Permitir**. |
| En un Xiaomi, la instalación se cancela sola | Activa **Instalar vía USB** en las Opciones de desarrollador, deja la pantalla encendida y pulsa **Instalar** en el móvil antes de 10 segundos (paso 5.3). |
| El instalador dice que el móvil tiene **cuentas** | Quita las cuentas en **Ajustes → Cuentas y copia de seguridad → Administrar cuentas**, o vuelve a borrar el móvil (paso 2). |
| "Windows protegió su PC" | Pulsa **Más información → Ejecutar de todas formas**. |
| Un contacto no aparece en LlamaditApp | Comprueba que tiene la **estrella ★** en Contactos. |
| He olvidado el PIN del cuidador | Hay que borrar el móvil (paso 2) y empezar de nuevo. |

Más soluciones en **[PROBLEMAS.md](PROBLEMAS.md)**. ¿Prefieres hacerlo con comandos, sin el instalador? Consulta la **[guía técnica](INSTALACION.md)**.

---

<sub>Capturas de un Samsung Galaxy A16 (One UI 8.5) y del emulador de Android, con contactos inventados. Datos del teléfono tapados. Foto del contacto de ejemplo: Daniel Lara en Unsplash.</sub>

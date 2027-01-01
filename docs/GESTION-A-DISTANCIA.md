# Gestión a distancia: guía paso a paso

Con la gestión a distancia, la persona que cuida puede hacer desde su propio móvil Android (con la **app del cuidador**) o desde el ordenador (con la **web del cuidador**) casi todo lo que hace en el panel del cuidador, sin tener delante el móvil de la persona:

- **¿Dónde está?**: la posición en un mapa al momento, con la batería.
- **Hacer sonar** el móvil 30 segundos, aunque esté en silencio, para encontrarlo en casa.
- **Batería baja**, **pastillas** (con la foto de cada caja) y **periódicos**; en la actividad verás si ha confirmado las pastillas, y en el apartado Pastillas, el historial de los últimos 30 días.
- **Activar el modo quiosco**, si se quedó en pausa al devolver el móvil: el botón aparece solo mientras está en pausa.
- **Personas**: añadir, cambiar la foto, el nombre o el teléfono, ordenar y quitar; quién es el contacto del SOS, quién tiene WhatsApp y quién puede pedir la ubicación por SMS.
- **Pantalla principal** (con una vista previa de cómo la verá la persona), dibujo del SOS, **Volver a casa**, **ejercicios**, **radio** y **Wi-Fi**.
- La **actividad** del móvil: si ha pulsado el SOS o Volver a casa, si ha llegado a casa o si tiene la batería baja.

<p align="center">
  <img src="img/distancia/d09-app-movil.jpg" width="230" alt="App del cuidador: estado del móvil, ¿Dónde está?, Hacer sonar, actividad y apartados">
  <img src="img/distancia/d10-app-donde.jpg" width="230" alt="App del cuidador: la ubicación del móvil en un mapa">
</p>

**LlamaditApp no tiene servidores y sus autores no guardan datos de nadie.** Para que los dos móviles se comuniquen, cada familia usa **su propio proyecto de Firebase**, un servicio de Google gratuito para este uso. Los datos (nombres y teléfonos de las personas, sus fotos pequeñas, la configuración, la batería y las ubicaciones que se piden) se quedan en vuestro proyecto, con vuestra cuenta de Google, y solo los ven los cuidadores que vinculéis.

La gestión a distancia es **opcional**: sin ella, LlamaditApp funciona igual, y la ubicación por SMS también.

---

## Índice

1. [Lo que necesitas](#1-lo-que-necesitas)
2. [Crear el proyecto de Firebase de la familia](#2-crear-el-proyecto-de-firebase-de-la-familia) (una sola vez, en un ordenador)
3. [Elegir cómo vas a gestionar el móvil](#3-elegir-cómo-vas-a-gestionar-el-móvil)
   - [3.1. App del cuidador en tu móvil Android](#31-app-del-cuidador-en-tu-móvil-android)
   - [3.2. Web del cuidador en el ordenador](#32-web-del-cuidador-en-el-ordenador)
4. [Vincular el móvil de la persona](#4-vincular-el-móvil-de-la-persona)
5. [Más cuidadores](#5-más-cuidadores)
6. [Varios móviles y varias familias](#6-varios-móviles-y-varias-familias)
7. [Actualizaciones](#7-actualizaciones)
8. [Preguntas](#8-preguntas)

---

## 1. Lo que necesitas

- Una **cuenta de Google** (la de la persona de la familia que vaya a encargarse; un Gmail sirve).
- Un **ordenador** con navegador para crear el proyecto (unos 15 minutos, solo la primera vez).
- El **móvil de la persona** con LlamaditApp 1.8 o posterior, con **datos móviles** (gasta muy poco) y el **PIN del cuidador**.
- Para gestionarlo: un **móvil Android** (para la app del cuidador) o un **ordenador** (para la web del cuidador).
- No hace falta tarjeta de crédito: el plan gratuito de Firebase (Spark) sobra para una familia.

---

## 2. Crear el proyecto de Firebase de la familia

Se hace **una sola vez**, mejor desde un ordenador. Las pantallas de Firebase cambian de vez en cuando: si algún botón no está exactamente igual, busca uno con un nombre parecido.

### 2.1. Crear el proyecto

1. Entra en **<https://console.firebase.google.com>** con la cuenta de Google y pulsa **Crear un proyecto de Firebase nuevo**.
2. Escribe un **nombre**, por ejemplo `LlamaditApp Familia`, y pulsa **Continuar**. Si te pide aceptar las condiciones de Firebase, léelas y acéptalas.
3. **Gemini en Firebase:** desactívalo (no hace falta) y pulsa **Continuar**.
4. **Google Analytics:** desactívalo también y pulsa **Crear proyecto**. Espera unos segundos y pulsa **Continuar**.

<table><tr>
<td><img src="img/distancia/f01-consola-inicio.jpg" width="400" alt="Consola de Firebase: Crear un proyecto de Firebase nuevo"></td>
<td><img src="img/distancia/f02-nombre-proyecto.jpg" width="400" alt="Nombre del proyecto"></td>
</tr><tr>
<td align="center">① <b>Crear un proyecto de Firebase nuevo</b></td><td align="center">② Nombre → <b>Continuar</b></td>
</tr><tr>
<td><img src="img/distancia/f03-gemini.jpg" width="400" alt="Gemini en Firebase desactivado"></td>
<td><img src="img/distancia/f04-analytics.jpg" width="400" alt="Google Analytics desactivado"></td>
</tr><tr>
<td align="center">③ Gemini desactivado → <b>Continuar</b></td><td align="center">④ Analytics desactivado → <b>Crear proyecto</b></td>
</tr></table>

### 2.2. Activar el acceso anónimo

Los móviles entran en el proyecto sin correo ni contraseña, con un "usuario anónimo".

1. En el menú de la izquierda, abre **Seguridad** (o **Compilación**) → **Authentication** y pulsa **Comenzar**.
2. En la lista de proveedores, elige **Anónimo**.
3. Activa **Habilitar**. **Importante:** deja **sin marcar** "Habilitar la limpieza automática". Si se marca, a los 30 días se borrarían las vinculaciones y habría que repetirlas.
4. Pulsa **Guardar**. En la lista debe salir **Anónimo · Habilitada**.

<table><tr>
<td><img src="img/distancia/f05-proveedores.jpg" width="400" alt="Elegir el proveedor Anónimo"></td>
<td><img src="img/distancia/f06-anonimo.jpg" width="400" alt="Habilitar el acceso anónimo sin la limpieza automática"></td>
</tr><tr>
<td align="center">① Proveedor <b>Anónimo</b></td><td align="center">② <b>Habilitar</b>, limpieza automática <b>sin marcar</b>, <b>Guardar</b></td>
</tr><tr>
<td colspan="2" align="center"><img src="img/distancia/f07-anonimo-habilitado.jpg" width="400" alt="Anónimo habilitado"><br>③ Queda <b>Habilitada</b></td>
</tr></table>

### 2.3. Crear la base de datos

1. En el menú de la izquierda, abre **Bases de datos y almacenamiento** (o **Compilación**) → **Firestore Database** y pulsa **Crear base de datos**.
2. Edición **Standard** (si te pregunta).
3. **Ubicación:** elige **europe-southwest1 (Madrid)** o la más cercana. No se puede cambiar después.
4. Elige **Comenzar en modo de producción** y pulsa **Crear**.

### 2.4. Pegar las reglas de seguridad

Las reglas deciden quién puede leer y escribir: cada móvil solo lo ven los cuidadores que ha aceptado.

1. Abre las reglas de LlamaditApp en otra pestaña: **<https://raw.githubusercontent.com/alvsanmun/LlamaditApp/main/firebase/firestore.rules>**. Selecciónalo todo (**Ctrl + A**) y cópialo (**Ctrl + C**).
2. En Firebase, en **Firestore Database**, abre la pestaña **Reglas**.
3. Borra todo lo que hay en el editor (**Ctrl + A** y **Suprimir**), pega las reglas (**Ctrl + V**) y pulsa **Publicar**.

<p align="center"><img src="img/distancia/f08-reglas.jpg" width="600" alt="Pestaña Reglas de Firestore con las reglas de LlamaditApp pegadas"></p>

### 2.5. Registrar la app web y copiar sus datos

Estos datos son los que se pegan en la app o la web del cuidador. No son secretos: solo dicen cuál es vuestro proyecto; la seguridad la dan las reglas del paso anterior.

1. Vuelve a la **Descripción general del proyecto** (arriba a la izquierda) y pulsa **Agregar app** (o, si es la primera, el icono **`</>`** del centro de la página).
2. Elige **Web**, el icono **`</>`**.
3. Escribe un **alias**, por ejemplo `Cuidador`. **No** marques Firebase Hosting. Pulsa **Registrar app**.
4. Aparece un bloque que empieza por `const firebaseConfig = {` con `apiKey`, `projectId`, `appId`… Pulsa el botón de **copiar** que tiene al lado y guárdalo (pégalo en un correo o una nota para ti). Lo necesitarás en el paso 3.

Si más adelante vuelves a necesitarlo: rueda dentada (arriba a la izquierda) → **Configuración del proyecto** → **Tus apps** → la app web → **Config**.

<table><tr>
<td><img src="img/distancia/f09-agregar-app.jpg" width="400" alt="Agregar app: icono Web"></td>
<td><img src="img/distancia/f10-registrar-web.jpg" width="330" alt="Registrar la app web con un alias"></td>
<td><img src="img/distancia/f11-datos-proyecto.jpg" width="330" alt="Bloque firebaseConfig con el botón de copiar"></td>
</tr><tr>
<td align="center">① <b>Agregar app</b> → <b>&lt;/&gt;</b></td><td align="center">② Alias → <b>Registrar app</b></td><td align="center">③ Copia el bloque <code>firebaseConfig</code></td>
</tr></table>

✅ **El proyecto está listo.** No hay que volver a la consola de Firebase salvo para consultar esos datos.

---

## 3. Elegir cómo vas a gestionar el móvil

Hay dos formas, iguales por dentro. Se pueden usar las dos a la vez (por ejemplo, la app en el móvil y la web en el ordenador de casa).

| | App del cuidador | Web del cuidador |
|---|---|---|
| **Dónde** | Tu móvil **Android** | Un **ordenador** con Windows, Mac o Linux |
| **Se descarga** | `LlamaditApp-Cuidador-….apk` (los números son la versión) | `Web-Cuidador-LlamaditApp.zip` |
| **Fotos de las personas** | Con la cámara del móvil o de la galería | De los archivos del ordenador |
| **Cómo se abre** | Como cualquier app | Doble clic en *Abrir la web del cuidador.bat* (Windows) |

Las dos se descargan de la **[página de versiones de LlamaditApp](https://github.com/alvsanmun/LlamaditApp/releases/latest)**, en el apartado **Assets** del final:

<p align="center"><img src="img/distancia/r01-descargas.jpg" width="650" alt="Archivos de la versión: la app del cuidador y la web del cuidador"></p>

> 📱 **¿Tienes iPhone?** De momento, la app del cuidador es solo para Android. Desde un iPhone se podrá usar la web cuando esté publicada; mientras tanto, usa la web en un ordenador.

### 3.1. App del cuidador en tu móvil Android

Esta app se instala en **tu** móvil (el del cuidador), **no** en el de la persona. Como no está en Play Store, Android pide un par de permisos la primera vez.

**Solo en Samsung:** si tu móvil tiene el **Bloqueador automático** activado, no deja instalar apps descargadas. Desactívalo un momento en **Ajustes → Seguridad y privacidad → Bloqueador automático**, instala la app y vuelve a activarlo.

1. En tu móvil, abre **Chrome** y entra en **<https://github.com/alvsanmun/LlamaditApp/releases/latest>**.
2. Baja hasta **Assets** y toca **LlamaditApp-Cuidador-….apk** (los números son la versión). Si Chrome avisa de que el archivo puede ser dañino, toca **Descargar de todas formas**.
3. Cuando termine, toca **Abrir** en el aviso de la descarga (o abre la app **Archivos** → **Descargas** y toca el archivo).
4. La primera vez, Android dice que por seguridad no puede instalar apps de esta fuente: toca **Ajustes**, activa **Permitir de esta fuente** y vuelve atrás. Puede salir también un aviso de que las apps desconocidas pueden ser dañinas: toca **Continuar**.
5. Toca **Instalar**. Si sale un aviso de **Play Protect** porque la app es nueva y aún no la conoce, toca **Más detalles → Instalar de todas formas** (o **Instalar sin analizar**).
6. Toca **Abrir**.

<table><tr>
<td><img src="img/distancia/d01-descargas.jpg" width="200" alt="El archivo en Descargas"></td>
<td><img src="img/distancia/d02-permiso.jpg" width="200" alt="Aviso de apps desconocidas: Continuar"></td>
<td><img src="img/distancia/d03-instalar.jpg" width="200" alt="¿Instalar esta aplicación?"></td>
<td><img src="img/distancia/d04-instalada.jpg" width="200" alt="Aplicación instalada: Abrir"></td>
</tr><tr>
<td align="center">① El archivo descargado</td><td align="center">② <b>Continuar</b></td><td align="center">③ <b>Instalar</b></td><td align="center">④ <b>Abrir</b></td>
</tr></table>

7. La primera vez, la app pide los **datos del proyecto**. Pega el bloque `firebaseConfig` que copiaste en el paso 2.5 (por ejemplo, te lo mandas por correo o WhatsApp desde el ordenador y lo copias en el móvil) y toca **Guardar**. Si otro cuidador ya tiene el proyecto, pega en su lugar la **invitación** que te mande (paso 5).
8. Sale la pantalla principal de la app, todavía sin ningún móvil. Sigue en el [paso 4](#4-vincular-el-móvil-de-la-persona).

<table><tr>
<td><img src="img/distancia/d05-app-primera-vez.jpg" width="200" alt="Primera vez: pegar los datos del proyecto"></td>
<td><img src="img/distancia/d06-app-datos.jpg" width="200" alt="Datos pegados"></td>
<td><img src="img/distancia/d07-app-inicio.jpg" width="200" alt="Pantalla principal sin móviles"></td>
</tr><tr>
<td align="center">① Datos del proyecto</td><td align="center">② Pegados → <b>Guardar</b></td><td align="center">③ Lista para vincular</td>
</tr></table>

Los datos se guardan solo en tu móvil: la próxima vez la app se abre directamente.

### 3.2. Web del cuidador en el ordenador

1. En la **[página de versiones](https://github.com/alvsanmun/LlamaditApp/releases/latest)**, descarga **Web-Cuidador-LlamaditApp.zip**.
2. En la carpeta **Descargas**, haz clic derecho sobre el zip → **Extraer todo** → **Extraer**. Sale la carpeta **LlamaditApp-Web-Cuidador** (puedes moverla a Documentos o al Escritorio).
3. Dentro, haz doble clic en **Abrir la web del cuidador.bat**. Si Windows avisa con "Windows protegió su PC", pulsa **Más información → Ejecutar de todas formas**.
4. Se abre una **ventana negra** y, enseguida, el navegador con la web. **No cierres la ventana negra** mientras uses la web; al terminar, ciérrala.
5. La primera vez, pega los **datos del proyecto** (el bloque del paso 2.5, o la invitación de otro cuidador) y pulsa **Guardar**. Se guardan en ese navegador: la próxima vez ya no los pide.

<table><tr>
<td><img src="img/distancia/w01-web-datos.jpg" width="300" alt="Web del cuidador: pegar los datos del proyecto"></td>
<td><img src="img/distancia/w02-web-movil.jpg" width="300" alt="Web del cuidador: el móvil de la persona"></td>
</tr><tr>
<td align="center">① Primera vez: datos del proyecto</td><td align="center">② Después de vincular, el móvil de la persona</td>
</tr></table>

**En Mac o Linux:** abre una terminal en la carpeta y escribe `python3 -m http.server 8766`; después abre <http://localhost:8766> en el navegador.

> 💡 Usa siempre la misma dirección (`http://localhost:8766`) y el mismo navegador: los datos del proyecto se guardan para esa dirección exacta.

---

## 4. Vincular el móvil de la persona

Se hace una vez por cada cuidador. Lo más fácil es tener los dos móviles delante.

### 4.1. En la app o la web del cuidador

1. En **Mis móviles**, pulsa **Añadir un móvil** (si cuidas a varias familias, elige antes de cuál es).
2. Escribe **tu nombre** (así aparecerás en el móvil de la persona) y pulsa **Crear el código QR**. El código vale **15 minutos** y solo sirve una vez.

<p align="center"><img src="img/distancia/d08-app-qr.jpg" width="230" alt="Código QR para vincular el móvil"></p>

### 4.2. En el móvil de la persona

1. Mantén pulsado el **reloj 5 segundos**, escribe el **PIN** y entra en el apartado **Gestión a distancia**.
2. Pulsa **Leer el código QR** y apunta con la cámara al código que enseña la app o la web del cuidador. No hay que hacer ninguna foto: en cuanto lo ve, vibra y se vincula solo. (Antes de la versión 1.13, el botón se llama **Hacer una foto al código QR** y hay que hacer la foto y aceptarla.)
   - **Si no estás junto a la persona:** haz una **captura de pantalla** del código, mándala al móvil de la persona (por WhatsApp, por ejemplo) y allí usa **Elegir una foto del código QR**.
3. En unos segundos sale **Conectado** y tu nombre en **Cuidadores vinculados**. La app o la web del cuidador abre sola la ficha del móvil.

<table><tr>
<td><img src="img/distancia/v01-panel-sin-conectar.jpg" width="200" alt="Gestión a distancia sin conectar: leer el código QR"></td>
<td><img src="img/distancia/v05-leer-qr.jpg" width="200" alt="La cámara de LlamaditApp leyendo el código QR"></td>
<td><img src="img/distancia/v02-galeria.jpg" width="200" alt="Elegir la foto del código"></td>
<td><img src="img/distancia/v03-vinculado.jpg" width="200" alt="Conectado y cuidador vinculado"></td>
<td><img src="img/distancia/v04-segundo-plano.jpg" width="200" alt="Permitir que funcione en segundo plano"></td>
</tr><tr>
<td align="center">① <b>Leer el código QR</b></td><td align="center">② Apunta al código</td><td align="center">③ (o elige la captura)</td><td align="center">④ <b>Conectado</b> y vinculado</td><td align="center">⑤ <b>Permitir</b></td>
</tr></table>

4. Si en el panel aparece el aviso **"Android puede cortar la conexión cuando el móvil está en reposo"**, pulsa **Permitir que funcione en segundo plano** y después **Permitir**. Así las peticiones llegan aunque la pantalla esté apagada.
5. En **Nombre de la persona**, escribe cómo quieres que aparezca en la app o la web (por ejemplo, "Abuela Rosa").
6. Sal del panel con la casa o la flecha.

### 4.3. Comprobar que funciona

En la app o la web del cuidador, pulsa **¿Dónde está?**. En medio minuto, más o menos, sale el mapa con la posición del móvil y su batería. Prueba también con la pantalla del móvil de la persona apagada.

- **Está aquí ahora** (verde): es la posición de este momento.
- **Última posición conocida, de hace…** (naranja): el móvil no ha podido dar una nueva, o todavía la está buscando. Puede que la persona ya no esté ahí.

La app recuerda la última posición de cada móvil, solo en tu teléfono o en tu navegador, y la borra al quitar ese móvil de la lista.

Si el móvil no responde, la orden se queda guardada y se hace en cuanto tenga conexión.

---

## 5. Más cuidadores

Cada cuidador tiene su propia app o web, conectada al mismo proyecto.

1. Quien ya tiene la gestión a distancia: en la app o la web, **Vinculación → Invitar a otro cuidador → Compartir la invitación** (por WhatsApp, por correo…).
2. El nuevo cuidador instala la app (paso 3.1) o abre la web (paso 3.2) y, cuando le pida los datos del proyecto, **pega la invitación**. No tiene que crear nada en Firebase.
3. Después vincula el móvil de la persona igual que en el paso 4, con su propio código QR.

<p align="center"><img src="img/distancia/d11-app-invitar.jpg" width="230" alt="Invitar a otro cuidador"></p>

Todos los cuidadores vinculados aparecen en el panel del móvil, en **Gestión a distancia → Cuidadores vinculados**, y se pueden quitar desde ahí. Cada uno también puede desvincularse desde su app o web (**Vinculación → Quitar este móvil de mi lista**, o **Editar la lista → Quitar** en la portada).

---

## 6. Varios móviles y varias familias

Un mismo cuidador puede gestionar **todos los móviles que quiera** desde la misma app o web (desde la app del cuidador 1.1).

- **Mis móviles** (la portada) enseña un **resumen de todos**: si están conectados, la batería y lo que hay que mirar, con los más urgentes arriba: un **SOS** de las últimas 24 horas o la **batería baja** en rojo; **sin conexión** desde hace más de 3 horas, **modo quiosco en pausa**, **pastillas sin tomar** o una **versión nueva** en ámbar. Arriba, cuántos móviles hay, cuántos tienen avisos y cuántos están por actualizar.
- Tocar un móvil abre su ficha. Arriba de la ficha hay una fila con los nombres de todos para **cambiar de móvil** con un toque.
- **Añadir un móvil**: si es de la **misma familia** (por ejemplo, el abuelo y la abuela), se vincula al mismo proyecto como en el paso 4. Si es de **otra familia**, que tiene su propio proyecto de Firebase, primero **Añadir otra familia** y pega sus datos o su invitación; después **Añadir un móvil** y elige esa familia.
<p align="center"><img src="img/capturas/62-cuidador-moviles.jpg" width="230" alt="Mis móviles: resumen de todos los móviles"></p>

- **Editar la lista** → **Cambiar el nombre**: pon a cada móvil el nombre con el que quieras verlo (por ejemplo «Abuela Rosa · Sevilla» y «Abuela Rosa · pueblo»). Es un alias **solo tuyo**: no cambia nada en el móvil ni en la lista de los demás cuidadores. Vacío = vuelve al nombre del móvil. También se cambia en la ficha del móvil, en **Vinculación → Nombre en mi lista**.
- **Editar la lista** → **Quitar**: deja de gestionar ese móvil (sigue funcionando igual y los demás cuidadores no cambian). Para volver, hay que vincularlo otra vez.
- En **Familias**, cada proyecto tiene **Invitar a otro cuidador** y **Quitar** (deja de verse en esta app; no borra nada en Firebase).

### Notificaciones

En la app del cuidador para Android (la web del ordenador no las tiene), entra en **Notificaciones** desde la portada:

1. Elige **cada cuánto** se revisan los móviles. De serie, cada 2 horas. Cuanto más a menudo, antes te enteras y algo más de batería gasta tu móvil.
2. Marca **de qué quieres que te avise**: SOS, pastillas sin tomar, pocas pastillas, batería baja, Volver a casa y móvil sin dar señales (6 horas).
3. Si abres poco la app, pulsa **Permitir en segundo plano** y acepta: si no, Android puede retrasar las revisiones.

Al tocar una notificación se abre ese móvil. **No cuentes con ellas para una emergencia**: el SOS llama por teléfono y manda un SMS en el momento.

### Copia de seguridad y cambio de móvil

El móvil de la persona guarda solo, una vez al día, una copia de su configuración en el proyecto de vuestra familia: personas con sus fotos, SOS, pantalla principal, pastillas, radio, ejercicios y casa. El PIN no se incluye.

<img src="img/capturas/64-cuidador-copia.jpg" width="260" alt="Copia de seguridad en la app del cuidador">

Si el móvil se rompe, se pierde o hay que restablecerlo:

1. Instala LlamaditApp en el móvil nuevo y [vincúlalo](#4-vincular-el-móvil-de-la-persona). Si los contactos están en una cuenta de Google, añádela antes y espera a que aparezcan, para que no salgan repetidos.
2. En la app o la web del cuidador, abre el móvil **nuevo** y entra en **Copia de seguridad**.
3. Toca la copia del móvil de antes y confirma. Tarda unos segundos.
4. Comprueba que está todo y, solo entonces, quita el móvil antiguo de tu lista.

Los ajustes del móvil nuevo se cambian por los de la copia; las personas que ya tenga no se borran. WhatsApp y sus chats no van en la copia: tienen la suya. Los dos móviles necesitan LlamaditApp 1.11 o posterior.

---

## 7. Actualizaciones

- **Móviles de las personas:** cuando hay una versión nueva de LlamaditApp, la portada lo avisa y aparece **Actualizar los N** para instalarla en todos a la vez (o **Actualizar el móvil** dentro de cada uno). Nunca se actualizan solos: lo decides tú. **Buscar actualizaciones** les pide que miren ahora mismo. Desde la 1.3 de la app del cuidador, en la tarjeta de cada móvil se ve cómo va en todo momento: **Avisando al móvil → Descargando (con el porcentaje) → Instalando → Actualizado ✓**, o el motivo si algo falla.
- **La app del cuidador** mira sola si hay una versión nueva al abrirla y cada pocas horas, y te avisa con una **notificación** y en la portada (**Actualizar esta app**). Lo nuevo de la web del cuidador llega con ella. La primera vez Android pide permiso para instalar y una confirmación; desde la segunda (en Android 12 o más nuevo) ya no.
  - Al instalarla puede salir un aviso de **Google Play Protect** de que la app puede ser dañina: Google puede avisar con apps que no vienen de Play Store y que aún no conoce. Sigue adelante **solo si la actualización la has empezado tú desde la propia app del cuidador**; en ese caso, la app ya ha comprobado que el archivo es el publicado. Si el aviso sale en cualquier otro momento, no instales nada.
- La primera versión con actualizaciones es la **1.0.4**: si tienes una anterior, instala una vez la nueva a mano (paso 3.1).

---

## 8. Preguntas

**¿Cuánto cuesta?** Nada. El plan gratuito de Firebase permite 50 000 lecturas y 20 000 escrituras al día; un móvil con varios cuidadores usa una pequeña parte. Sin tarjeta de crédito no puede cobrar nada: si algún día se superara, dejaría de responder hasta el día siguiente.

**¿Quién es responsable de los datos?** Vuestra familia: el proyecto es vuestro. Si borráis el proyecto en la consola de Firebase (**Configuración del proyecto → Borrar proyecto**), se borra todo.

**¿Gasta muchos datos el móvil de la persona?** Muy pocos: unos pocos kilobytes por cada cambio y por cada petición.

**¿Y si cambio de proyecto?** En el panel del móvil, **Gestión a distancia → Desconectar del proyecto**, y vincúlalo de nuevo con el código QR de una app o web conectada al proyecto nuevo.

**La app o la web dice "No se puede conectar con el proyecto".** Revisa que el acceso anónimo está activado (paso 2.2) y que los datos pegados son los de la app **web** del proyecto (paso 2.5).

**El móvil dice "No se ha podido conectar".** Comprueba que tiene datos móviles y que la base de datos y las reglas están creadas (pasos 2.3 y 2.4).

**El móvil dice que el código ya no vale.** Han pasado más de 15 minutos o ya se usó: crea otro en la app o la web del cuidador.

**No lee el código.** Acerca o aleja un poco el móvil, con el código entero dentro del recuadro y sin reflejos. También puedes subir el brillo de la pantalla que enseña el código.

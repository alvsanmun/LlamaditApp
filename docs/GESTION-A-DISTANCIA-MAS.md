# Gestión a distancia: para sacarle más partido

Aquí está todo lo que no hace falta para empezar. Si aún no la tienes en marcha, ve primero a la **[guía de 3 pasos](GESTION-A-DISTANCIA.md)**.

- [Todo lo que puedes hacer](#todo-lo-que-puedes-hacer)
- [Más cuidadores](#más-cuidadores)
- [Notificaciones](#notificaciones)
- [Varios móviles y varias familias](#varios-móviles-y-varias-familias)
- [Usarla desde el ordenador](#usarla-desde-el-ordenador)
- [Copia de seguridad y cambio de móvil](#copia-de-seguridad-y-cambio-de-móvil)
- [Actualizaciones](#actualizaciones)
- [Preguntas](#preguntas)

---

## Todo lo que puedes hacer

- **¿Dónde está?**: la posición en un mapa al momento, con la batería.
- **Hacer sonar** el móvil 30 segundos, aunque esté en silencio, para encontrarlo en casa.
- **Batería baja**, **pastillas** (con la foto de cada caja) y **periódicos**; en la actividad verás si ha confirmado las pastillas, y en el apartado Pastillas, el historial de los últimos 30 días.
- **Activar el modo quiosco**, si se quedó en pausa al devolver el móvil: el botón aparece solo mientras está en pausa.
- **Personas**: añadir, cambiar la foto, el nombre o el teléfono, ordenar y quitar; quién es el contacto del SOS, quién tiene WhatsApp y quién puede pedir la ubicación por SMS.
- **Pantalla principal** (con una vista previa de cómo la verá la persona), dibujo del SOS, **Volver a casa**, **ejercicios**, **radio** y **Wi-Fi**.
- La **actividad** del móvil: si ha pulsado el SOS o Volver a casa, si ha llegado a casa o si tiene la batería baja.

<p align="center">
  <img src="img/distancia/d09-app-movil.jpg" width="230" alt="Ficha del móvil en la app del cuidador">
  <img src="img/distancia/d10-app-donde.jpg" width="230" alt="La ubicación del móvil en un mapa">
</p>

### Qué significa el color de ¿Dónde está?

- **Está aquí ahora** (verde): es la posición de este momento.
- **Última posición conocida, de hace…** (naranja): el móvil no ha podido dar una nueva, o todavía la está buscando. Puede que la persona ya no esté ahí.

La app recuerda la última posición de cada móvil, solo en tu teléfono o en tu navegador, y la borra al quitar ese móvil de la lista. Si el móvil no responde, la orden se queda guardada y se hace en cuanto tenga conexión.

### Ponerle nombre al móvil

En el móvil de la persona, en **Gestión a distancia → Nombre de la persona**, escribe cómo quieres que aparezca (por ejemplo, «Abuela Rosa»). Lo ven todos los cuidadores.

---

## Más cuidadores

Cada cuidador tiene su propia app o web, conectada al mismo proyecto.

1. Quien ya la usa: **Vinculación → Invitar a otro cuidador → Compartir la invitación** (por WhatsApp, por correo…).
2. El nuevo cuidador [instala la app](GESTION-A-DISTANCIA.md#2-instalar-la-app-del-cuidador) o [abre la web](#usarla-desde-el-ordenador) y **pega la invitación** cuando le pida los datos del proyecto. No tiene que crear nada en Firebase.
3. Después [vincula el móvil de la persona](GESTION-A-DISTANCIA.md#3-vincular-el-móvil-de-la-persona) con su propio código QR.

<p align="center"><img src="img/distancia/d11-app-invitar.jpg" width="230" alt="Invitar a otro cuidador"></p>

**Para quitar a un cuidador:** en el móvil de la persona, **Gestión a distancia → Cuidadores vinculados**. Cada uno también puede quitarse desde su app o web, en **Vinculación → Quitar este móvil de mi lista**.

---

## Notificaciones

En la app del cuidador para Android (la web del ordenador no las tiene), entra en **Notificaciones** desde la portada:

1. Elige **cada cuánto** se revisan los móviles. De serie, cada 2 horas. Cuanto más a menudo, antes te enteras y algo más de batería gasta tu móvil.
2. Marca **de qué quieres que te avise**: SOS, pastillas sin tomar, pocas pastillas, batería baja, Volver a casa y móvil sin dar señales (6 horas).
3. Si abres poco la app, pulsa **Permitir en segundo plano** y acepta: si no, Android puede retrasar las revisiones.

Al tocar una notificación se abre ese móvil. **No cuentes con ellas para una emergencia**: el SOS llama por teléfono y manda un SMS en el momento.

---

## Varios móviles y varias familias

<p align="center"><img src="img/capturas/62-cuidador-moviles.jpg" width="230" alt="Mis móviles: resumen de todos los móviles"></p>

Un mismo cuidador puede gestionar **todos los móviles que quiera** desde la misma app o web (desde la app del cuidador 1.1).

- **Mis móviles** (la portada) enseña un **resumen de todos**: si están conectados, la batería y lo que hay que mirar, con los más urgentes arriba: un **SOS** de las últimas 24 horas o la **batería baja** en rojo; **sin conexión** desde hace más de 3 horas, **modo quiosco en pausa**, **pastillas sin tomar** o una **versión nueva** en ámbar. Arriba, cuántos móviles hay, cuántos tienen avisos y cuántos están por actualizar.
- Tocar un móvil abre su ficha. Arriba de la ficha hay una fila con los nombres de todos para **cambiar de móvil** con un toque.
- **Añadir un móvil**: si es de la **misma familia** (por ejemplo, el abuelo y la abuela), se vincula al mismo proyecto como en el [paso 3](GESTION-A-DISTANCIA.md#3-vincular-el-móvil-de-la-persona). Si es de **otra familia**, que tiene su propio proyecto de Firebase, primero **Añadir otra familia** y pega sus datos o su invitación; después **Añadir un móvil** y elige esa familia.
- **Editar la lista** → **Cambiar el nombre**: pon a cada móvil el nombre con el que quieras verlo (por ejemplo «Abuela Rosa · Sevilla» y «Abuela Rosa · pueblo»). Es un alias **solo tuyo**: no cambia nada en el móvil ni en la lista de los demás cuidadores. Vacío = vuelve al nombre del móvil. También se cambia en la ficha del móvil, en **Vinculación → Nombre en mi lista**.
- **Editar la lista** → **Quitar**: deja de gestionar ese móvil (sigue funcionando igual y los demás cuidadores no cambian). Para volver, hay que vincularlo otra vez.
- En **Familias**, cada proyecto tiene **Invitar a otro cuidador** y **Quitar** (deja de verse en esta app; no borra nada en Firebase).

---

## Usarla desde el ordenador

La **web del cuidador** hace lo mismo que la app, salvo las notificaciones. Sirve si prefieres el ordenador o si tienes **iPhone**, porque la app es solo para Android. Puedes usar las dos a la vez.

1. En la **[página de versiones](https://github.com/alvsanmun/LlamaditApp/releases/latest)**, descarga **Web-Cuidador-LlamaditApp.zip**.
2. En la carpeta **Descargas**, haz clic derecho sobre el zip → **Extraer todo** → **Extraer**. Sale la carpeta **LlamaditApp-Web-Cuidador** (puedes moverla a Documentos o al Escritorio).
3. Dentro, haz doble clic en **Abrir la web del cuidador.bat**. Si Windows avisa con "Windows protegió su PC", pulsa **Más información → Ejecutar de todas formas**.
4. Se abre una **ventana negra** y, enseguida, el navegador con la web. **No cierres la ventana negra** mientras uses la web; al terminar, ciérrala.
5. La primera vez, pega los **datos del proyecto** (el bloque del [paso 1E](GESTION-A-DISTANCIA.md#e-copia-los-datos-del-proyecto), o la invitación de otro cuidador) y pulsa **Guardar**. Se guardan en ese navegador: la próxima vez ya no los pide.

<table><tr>
<td><img src="img/distancia/w01-web-datos.jpg" width="300" alt="Web del cuidador: pegar los datos del proyecto"></td>
<td><img src="img/distancia/w02-web-movil.jpg" width="300" alt="Web del cuidador: el móvil de la persona"></td>
</tr><tr>
<td align="center">① Primera vez: datos del proyecto</td><td align="center">② Después de vincular, el móvil de la persona</td>
</tr></table>

**En Mac o Linux:** abre una terminal en la carpeta y escribe `python3 -m http.server 8766`; después abre <http://localhost:8766> en el navegador.

> 💡 Usa siempre la misma dirección (`http://localhost:8766`) y el mismo navegador: los datos del proyecto se guardan para esa dirección exacta.

Después, vincula el móvil de la persona como en el [paso 3](GESTION-A-DISTANCIA.md#3-vincular-el-móvil-de-la-persona), con el código QR que enseña la web.

---

## Copia de seguridad y cambio de móvil

El móvil de la persona guarda solo, una vez al día, una copia de su configuración en el proyecto de vuestra familia: personas con sus fotos, SOS, pantalla principal, pastillas, radio, ejercicios y casa. El PIN no se incluye.

<img src="img/capturas/64-cuidador-copia.jpg" width="260" alt="Copia de seguridad en la app del cuidador">

Si el móvil se rompe, se pierde o hay que restablecerlo:

1. Instala LlamaditApp en el móvil nuevo y [vincúlalo](GESTION-A-DISTANCIA.md#3-vincular-el-móvil-de-la-persona). Si los contactos están en una cuenta de Google, añádela antes y espera a que aparezcan, para que no salgan repetidos.
2. En la app o la web del cuidador, abre el móvil **nuevo** y entra en **Copia de seguridad**.
3. Toca la copia del móvil de antes y confirma. Tarda unos segundos.
4. Comprueba que está todo y, solo entonces, quita el móvil antiguo de tu lista.

Los ajustes del móvil nuevo se cambian por los de la copia; las personas que ya tenga no se borran. WhatsApp y sus chats no van en la copia: tienen la suya. Los dos móviles necesitan LlamaditApp 1.11 o posterior.

---

## Actualizaciones

- **Móviles de las personas:** cuando hay una versión nueva de LlamaditApp, la portada lo avisa y aparece **Actualizar los N** para instalarla en todos a la vez (o **Actualizar el móvil** dentro de cada uno). Nunca se actualizan solos: lo decides tú. **Buscar actualizaciones** les pide que miren ahora mismo. Desde la 1.3 de la app del cuidador, en la tarjeta de cada móvil se ve cómo va en todo momento: **Avisando al móvil → Descargando (con el porcentaje) → Instalando → Actualizado ✓**, o el motivo si algo falla.
- **La app del cuidador** mira sola si hay una versión nueva al abrirla y cada pocas horas, y te avisa con una **notificación** y en la portada (**Actualizar esta app**). Lo nuevo de la web del cuidador llega con ella. La primera vez Android pide permiso para instalar y una confirmación; desde la segunda (en Android 12 o más nuevo) ya no.
  - Al instalarla puede salir un aviso de **Google Play Protect** de que la app puede ser dañina: Google puede avisar con apps que no vienen de Play Store y que aún no conoce. Sigue adelante **solo si la actualización la has empezado tú desde la propia app del cuidador**; en ese caso, la app ya ha comprobado que el archivo es el publicado. Si el aviso sale en cualquier otro momento, no instales nada.
- La primera versión con actualizaciones es la **1.0.4**: si tienes una anterior, instala una vez la nueva a mano ([paso 2](GESTION-A-DISTANCIA.md#2-instalar-la-app-del-cuidador)).

---

## Preguntas

**¿Cuánto cuesta?** Nada. El plan gratuito de Firebase permite 50 000 lecturas y 20 000 escrituras al día; un móvil con varios cuidadores usa una pequeña parte. Sin tarjeta de crédito no puede cobrar nada: si algún día se superara, dejaría de responder hasta el día siguiente.

**¿Qué se guarda en nuestro proyecto?** Los nombres, teléfonos y fotos pequeñas de las personas, la configuración, las pastillas y si las ha confirmado, la batería, la actividad, las ubicaciones que se piden y la copia de seguridad. Solo lo ven los cuidadores que vinculéis; los autores de LlamaditApp no tienen acceso.

**¿Son secretos los datos del proyecto?** No: solo dicen cuál es vuestro proyecto. La seguridad la dan las reglas que pegaste al crearlo.

**¿Quién es responsable de los datos?** Vuestra familia: el proyecto es vuestro. Si borráis el proyecto en la consola de Firebase (**Configuración del proyecto → Borrar proyecto**), se borra todo.

**¿Gasta muchos datos el móvil de la persona?** Muy pocos: unos pocos kilobytes por cada cambio y por cada petición.

**¿Y si cambio de proyecto?** En el panel del móvil, **Gestión a distancia → Desconectar del proyecto**, y vincúlalo de nuevo con el código QR de una app o web conectada al proyecto nuevo.

**¿Cómo recupero los datos del proyecto?** En Firebase: rueda dentada → **Configuración del proyecto** → **Tus apps** → la app web → **Config**. O, más fácil, usa **Invitar a otro cuidador** en una app que ya funcione.

**Algo no conecta o el código no vale.** Mira [Si algo no funciona](GESTION-A-DISTANCIA.md#si-algo-no-funciona) en la primera guía.

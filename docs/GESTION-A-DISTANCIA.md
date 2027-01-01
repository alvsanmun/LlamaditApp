# Gestión a distancia: ponla en marcha

Con ella ves desde **tu móvil** dónde está la persona, haces sonar su móvil y cambias sus contactos, sus pastillas y casi todo lo demás. Es opcional y gratuita.

Se prepara **una sola vez**, en 3 pasos:

| Paso | Dónde | Qué haces |
|---|---|---|
| [1. Crear el proyecto de la familia](#1-crear-el-proyecto-de-la-familia) | Ordenador | El sitio privado donde se guardan vuestros datos (unos 15 minutos) |
| [2. Instalar la app del cuidador](#2-instalar-la-app-del-cuidador) | Tu móvil Android | Descargarla y pegar los datos del proyecto |
| [3. Vincular el móvil de la persona](#3-vincular-el-móvil-de-la-persona) | Los dos móviles | Leer un código QR con la cámara |

> 👥 **¿Otro cuidador de la familia ya la usa?** No crees nada: pídele una **invitación** y empieza en el [paso 2](#2-instalar-la-app-del-cuidador).

**Necesitas:** una cuenta de Google, un ordenador para el paso 1 y el móvil de la persona con LlamaditApp 1.8 o posterior, datos móviles y su PIN del cuidador. No hace falta tarjeta de crédito.

**¿Por qué hay que crear un proyecto?** Porque LlamaditApp no tiene servidores ni guarda datos de nadie. Los vuestros se quedan en Firebase, un servicio de Google, en vuestra propia cuenta.

---

## 1. Crear el proyecto de la familia

Hazlo en el ordenador y en este orden. A partir de la parte B, cada enlace te pide primero elegir un proyecto: **pulsa el nombre del que acabas de crear** (no crees otro) y se abrirá la pantalla exacta. Firebase cambia sus pantallas de vez en cuando: si un botón no está igual, busca uno parecido.

### A. Crea el proyecto

1. Abre **[Firebase](https://console.firebase.google.com)** con tu cuenta de Google y pulsa **Crear un proyecto de Firebase nuevo**.
2. Ponle un nombre, por ejemplo `LlamaditApp Familia`. Si te pide aceptar las condiciones de Firebase, léelas antes de aceptar.
3. Apaga los tres interruptores que te irá ofreciendo, porque no hacen falta: **Programa para desarrolladores de Google**, **Gemini** y **Google Analytics**.

<table><tr>
<td align="center"><img src="img/distancia/f01-consola-inicio.jpg" width="380" alt="Crear un proyecto"><br>① Crear un proyecto</td>
<td align="center"><img src="img/distancia/f04-analytics.jpg" width="380" alt="Analytics desactivado"><br>② Gemini y Analytics, desactivados</td>
</tr></table>

### B. Deja entrar a los móviles

1. Abre **[Authentication](https://console.firebase.google.com/project/_/authentication/providers)** y pulsa **Comenzar**.
2. Elige **Anónimo**, activa **Habilitar** y pulsa **Guardar**.

> ⚠️ Deja **sin marcar** «Habilitar la limpieza automática»: borraría las vinculaciones a los 30 días.

<table><tr>
<td align="center"><img src="img/distancia/f05-proveedores.jpg" width="380" alt="Proveedor Anónimo"><br>① Anónimo</td>
<td align="center"><img src="img/distancia/f06-anonimo.jpg" width="380" alt="Habilitar sin limpieza automática"><br>② Habilitar, sin limpieza automática</td>
</tr></table>

### C. Crea la base de datos

1. Abre **[Firestore](https://console.firebase.google.com/project/_/firestore)** y pulsa **Crear base de datos**.
2. Deja la **edición Standard** y pulsa **Siguiente**.
3. En **Ubicación** viene puesto Estados Unidos (`nam5`): cámbialo por **europe-southwest1 (Madrid)** o la más cercana y pulsa **Siguiente**. Después no se puede cambiar.
4. Deja marcado el **modo de producción** y pulsa **Siguiente**.
5. Verás un aviso sobre el plan de pago Blaze: es solo para las copias de seguridad de Google y **no lo necesitas**. No toques **Actualizar proyecto**; pulsa **Crear**.

### D. Pega las reglas de seguridad

Hacen que cada móvil solo lo vean los cuidadores que ha aceptado.

1. Abre el desplegable y pulsa el botón de **copiar**, arriba a la derecha del texto:

<details>
<summary><b>📋 Reglas de LlamaditApp (ábrelo y cópialas)</b></summary>

```
rules_version = '2';

// Reglas de la gestión a distancia de LlamaditApp (ver app/.../remote/Remote.kt).
// Cada familia las pega en su propio proyecto de Firebase (docs/GESTION-A-DISTANCIA.md).
// Cada móvil de una persona y cada cuidador entran con un usuario anónimo de Firebase.
// - Un móvil (devices/{uid}) solo lo escribe él mismo.
// - Lo leen él y los cuidadores que ha aceptado (campo "caregivers").
// - Los cuidadores solo pueden dejar órdenes pendientes; el móvil las ejecuta.
service cloud.firestore {
  match /databases/{database}/documents {

    function signedIn() {
      return request.auth != null;
    }

    function isCaregiverOf(deviceId) {
      return signedIn() &&
        request.auth.uid in get(/databases/$(database)/documents/devices/$(deviceId)).data.get('caregivers', []);
    }

    // Invitación de un cuidador: la crea su web y va dentro del QR que fotografía el móvil
    // de la persona (15 minutos, un uso). Se lee sabiendo el código, nunca se puede listar.
    match /invites/{token} {
      allow get: if signedIn();
      allow create: if signedIn() && token.size() >= 20 &&
        request.resource.data.caregiver == request.auth.uid &&
        request.resource.data.expires is timestamp &&
        request.resource.data.get('name', '') is string && request.resource.data.get('name', '').size() <= 40;
      allow delete: if signedIn();
    }

    match /devices/{deviceId} {
      // (Así, sin get(), para que la web pueda listar sus móviles con array-contains.)
      allow read: if signedIn() &&
        (request.auth.uid == deviceId || request.auth.uid in resource.data.caregivers);
      allow create, update, delete: if signedIn() && request.auth.uid == deviceId;
      // Un cuidador puede desvincularse él mismo (y nada más).
      allow update: if signedIn() &&
        request.auth.uid in resource.data.get('caregivers', []) &&
        !(request.auth.uid in request.resource.data.get('caregivers', [])) &&
        request.resource.data.diff(resource.data).affectedKeys().hasOnly(['caregivers', 'caregiverNames']);

      match /commands/{commandId} {
        allow read: if signedIn() && (request.auth.uid == deviceId || isCaregiverOf(deviceId));
        allow create: if isCaregiverOf(deviceId) &&
          request.resource.data.by == request.auth.uid &&
          request.resource.data.status == 'pending' &&
          request.resource.data.type is string;
        allow update, delete: if signedIn() && request.auth.uid == deviceId;
      }

      match /photos/{photoId} {
        allow read: if signedIn() && (request.auth.uid == deviceId || isCaregiverOf(deviceId));
        allow write: if signedIn() && request.auth.uid == deviceId;
      }

      match /events/{eventId} {
        allow read: if signedIn() && (request.auth.uid == deviceId || isCaregiverOf(deviceId));
        allow write: if signedIn() && request.auth.uid == deviceId;
      }
    }
  }
}
```

</details>

2. Abre **[las reglas de tu proyecto](https://console.firebase.google.com/project/_/firestore/databases/-default-/security/rules)**, borra todo lo que haya, pega las tuyas y pulsa **Publicar**.

<p align="center"><img src="img/distancia/f08-reglas.jpg" width="520" alt="Reglas pegadas en Firestore"></p>

### E. Copia los datos del proyecto

1. Abre **[la configuración del proyecto](https://console.firebase.google.com/project/_/settings/general)**, baja hasta **Tus apps** y pulsa el icono **`</>`** (Web). Si no lo ves, pulsa antes **Agregar app**.
2. Ponle un alias, por ejemplo `Cuidador`, y pulsa **Registrar app**. No marques nada más.
3. Copia el **cuadro grande**, el de abajo, que contiene `const firebaseConfig` (el botón de arriba copia otra cosa), y **mándatelo a tu móvil**, por ejemplo por correo.

<table><tr>
<td align="center"><img src="img/distancia/f09-agregar-app.jpg" width="260" alt="Icono Web"><br>① Icono Web</td>
<td align="center"><img src="img/distancia/f10-registrar-web.jpg" width="260" alt="Registrar app"><br>② Alias → Registrar app</td>
<td align="center"><img src="img/distancia/f11-datos-proyecto.jpg" width="260" alt="Copiar firebaseConfig"><br>③ Copiar el bloque</td>
</tr></table>

✅ **Lo difícil ya está hecho.** No tendrás que volver a Firebase.

---

<a name="31-app-del-cuidador-en-tu-móvil-android"></a>

## 2. Instalar la app del cuidador

En **tu** móvil Android, no en el de la persona. (¿Prefieres el ordenador o tienes iPhone? Usa la [web del cuidador](GESTION-A-DISTANCIA-MAS.md#usarla-desde-el-ordenador).)

1. Abre **[la página de descargas](https://github.com/alvsanmun/LlamaditApp/releases/latest)**, baja hasta **Assets** y toca **LlamaditApp-Cuidador-….apk**.
2. Abre el archivo descargado. Si Android te lo pide, activa **Permitir de esta fuente**, vuelve atrás y toca **Instalar**.
3. Abre la app, **permite las notificaciones**, **pega los datos del proyecto** (o la invitación de otro cuidador) y toca **Guardar**.

> **Si sale un aviso:** Android y Play Protect pueden avisar porque la app no viene de Play Store. Sigue solo si la has descargado tú de la página del punto 1: **Más detalles → Instalar de todas formas**.
> **En Samsung**, si no te deja, apaga un momento **Ajustes → Seguridad y privacidad → Bloqueador automático** y vuelve a activarlo al terminar.

<table><tr>
<td align="center"><img src="img/distancia/d02-permiso.jpg" width="190" alt="Aviso de Android"><br>① Continuar</td>
<td align="center"><img src="img/distancia/d03-instalar.jpg" width="190" alt="Instalar"><br>② Instalar</td>
<td align="center"><img src="img/distancia/d06-app-datos.jpg" width="190" alt="Datos pegados"><br>③ Pegar → Guardar</td>
<td align="center"><img src="img/distancia/d07-app-inicio.jpg" width="190" alt="App lista"><br>④ Lista</td>
</tr></table>

---

## 3. Vincular el móvil de la persona

1. **En tu móvil:** pulsa **Añadir un móvil**, escribe tu nombre y pulsa **Crear el código QR**. Vale 15 minutos.
2. **En el móvil de la persona:** mantén pulsado el **reloj 5 segundos**, escribe el **PIN** y entra en **Gestión a distancia**.
3. Pulsa **Leer el código QR** y apunta con la cámara a tu pantalla. No hay que hacer ninguna foto: se vincula solo y debe salir **✓ Vinculado**. (Antes de la versión 1.13, el botón es **Hacer una foto al código QR**.)
4. Escribe el **nombre de la persona**: así la verás en tu lista.
5. Si aparece **Permitir que funcione en segundo plano**, púlsalo y acepta. Así responde con la pantalla apagada.

> **¿No estáis juntos?** Manda una captura del código a su móvil. Allí, alguien tiene que usar **Elegir una foto del código QR**.

<table><tr>
<td align="center"><img src="img/distancia/d08-app-qr.jpg" width="190" alt="Código QR"><br>① Tu móvil</td>
<td align="center"><img src="img/distancia/v01-panel-sin-conectar.jpg" width="190" alt="Gestión a distancia: leer el código QR"><br>② Su móvil</td>
<td align="center"><img src="img/distancia/v05-leer-qr.jpg" width="190" alt="La cámara de LlamaditApp leyendo el código QR"><br>③ Apunta al código</td>
<td align="center"><img src="img/distancia/v03-vinculado.jpg" width="190" alt="Conectado"><br>④ Conectado</td>
<td align="center"><img src="img/distancia/v04-segundo-plano.jpg" width="190" alt="Permitir en segundo plano"><br>⑤ Permitir</td>
</tr></table>

**Compruébalo:** en tu app, toca el móvil y pulsa **¿Dónde está?**. En medio minuto, más o menos, sale en el mapa.

🎉 **Ya está.** Si cuida alguien más, mándale una invitación desde **Vinculación → Invitar a otro cuidador**: esa persona solo hace los pasos 2 y 3.

---

## Si algo no funciona

| Qué pasa | Qué revisar |
|---|---|
| **«No se encuentran apiKey, projectId y appId»** | Falta un trozo del texto: copia otra vez el bloque entero (paso 1E) |
| **«No se puede conectar con el proyecto»** (tu móvil) | Que **Anónimo** está habilitado (1B) y que los datos son los de la app web (1E) |
| **«No se ha podido conectar»** (móvil de la persona) | Que tiene datos móviles y que creaste la base de datos (1C) y publicaste las reglas (1D) |
| **El código ya no vale** | Han pasado 15 minutos o ya se usó: crea otro |
| **No lee el código** | Acerca o aleja un poco el móvil, con el código entero en el recuadro, sin reflejos y con el brillo de la otra pantalla alto |

---

<a name="6-varios-móviles-y-varias-familias"></a><a name="notificaciones"></a><a name="copia-de-seguridad-y-cambio-de-móvil"></a><a name="7-actualizaciones"></a>

## Y después

En **[Para sacarle más partido](GESTION-A-DISTANCIA-MAS.md)** tienes todo lo demás: [notificaciones](GESTION-A-DISTANCIA-MAS.md#notificaciones), [varios móviles y familias](GESTION-A-DISTANCIA-MAS.md#varios-móviles-y-varias-familias), [copia de seguridad y cambio de móvil](GESTION-A-DISTANCIA-MAS.md#copia-de-seguridad-y-cambio-de-móvil), [actualizaciones](GESTION-A-DISTANCIA-MAS.md#actualizaciones), [uso desde el ordenador](GESTION-A-DISTANCIA-MAS.md#usarla-desde-el-ordenador) y [preguntas](GESTION-A-DISTANCIA-MAS.md#preguntas).

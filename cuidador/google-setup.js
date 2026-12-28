// LlamaditApp · web del cuidador · crear el proyecto de la familia con la cuenta de Google
// Copyright (C) 2026 alvsanmun — GNU Affero General Public License v3 o posterior.
//
// En vez de crear a mano el proyecto de Firebase (docs/GESTION-A-DISTANCIA.md), el cuidador
// pulsa "Conectar con Google", elige su cuenta y acepta. Con ese permiso, esta página hace en
// su cuenta lo mismo que la guía: crea un proyecto de Google Cloud, le añade Firebase, la base
// de datos Firestore, el acceso anónimo, las reglas y una app web, y devuelve sus datos.
//
// El proyecto es de la familia (en su cuenta). LlamaditApp no guarda nada: el permiso de Google
// solo vive en esta página mientras se crea el proyecto y no se envía a ningún otro sitio.
//
// El permiso se pide:
//   - en la app del cuidador, a Android (window.LlamaditApp.googleToken → window.onGoogleToken);
//   - en un navegador, con una ventana de Google que vuelve a esta misma página con el permiso.

/** Cliente OAuth de LlamaditApp (tipo "Aplicación web"; no es secreto). Vacío = sin el botón. */
import { tr } from './i18n.js';

export const GOOGLE_CLIENT_ID = '974281083180-nvioi8jh3agdscbu03d20b3kufh3b0vd.apps.googleusercontent.com';

const SCOPE = 'https://www.googleapis.com/auth/cloud-platform';
const RULES_URL = 'https://raw.githubusercontent.com/alvsanmun/LlamaditApp/main/firebase/firestore.rules';
/** Madrid, como el proyecto de pruebas. */
export const FIRESTORE_LOCATION = 'europe-southwest1';

// --- Vuelta de la ventana de Google (navegador) ----------------------------------------------
// Google abre esta página con #access_token=… en la ventana emergente: se lo pasa a la ventana
// que la abrió y se cierra.
(() => {
  const h = new URLSearchParams(location.hash.slice(1));
  if (!h.has('access_token') && !h.has('error')) return;
  history.replaceState(null, '', location.pathname);
  const msg = { googleToken: h.get('access_token'), error: h.get('error'), state: h.get('state') };
  if (window.opener) {
    window.opener.postMessage(msg, location.origin);
    window.close();
  }
})();

const native = () => !!window.LlamaditApp?.googleToken;

/**
 * Oculto hasta que Google deje usarlo a cualquier cuenta: mientras el cliente OAuth esté "en
 * pruebas", solo entran las cuentas autorizadas y a las demás les sale "Acceso bloqueado".
 */
const ENABLED = false;

/** ¿Se puede ofrecer "Conectar con Google" aquí? */
export function googleSetupAvailable() {
  if (!ENABLED) return false;
  if (native()) return true;
  return !!GOOGLE_CLIENT_ID && /^https?:$/.test(location.protocol);
}

// El permiso dura una hora: se guarda en esta pestaña (sessionStorage, se borra al cerrarla)
// para que "Volver a probar" no tenga que abrir otra vez la ventana de Google.
const TOKEN_KEY = 'googleToken';
function cachedToken() {
  try {
    const t = JSON.parse(sessionStorage.getItem(TOKEN_KEY) || 'null');
    return t && t.exp > Date.now() ? t.token : null;
  } catch (e) { return null; }
}
export function forgetGoogleToken() { sessionStorage.removeItem(TOKEN_KEY); }

/** Pide el permiso de Google. Devuelve el token de acceso (válido ~1 hora). */
export async function getGoogleToken() {
  const cached = cachedToken();
  if (cached) return cached;
  const token = await requestGoogleToken();
  sessionStorage.setItem(TOKEN_KEY, JSON.stringify({ token, exp: Date.now() + 50 * 60 * 1000 }));
  return token;
}

function requestGoogleToken() {
  if (native()) {
    return new Promise((resolve, reject) => {
      window.onGoogleToken = (token, error) => {
        window.onGoogleToken = null;
        token ? resolve(token) : reject(new SetupError(error === 'cancelled' ? 'cancelled' : 'auth', error));
      };
      window.LlamaditApp.googleToken(SCOPE);
    });
  }
  return new Promise((resolve, reject) => {
    const state = Math.random().toString(36).slice(2);
    const url = 'https://accounts.google.com/o/oauth2/v2/auth?' + new URLSearchParams({
      client_id: GOOGLE_CLIENT_ID,
      redirect_uri: location.origin + location.pathname,
      response_type: 'token',
      scope: SCOPE,
      include_granted_scopes: 'true',
      prompt: 'select_account consent',
      state
    });
    const win = window.open(url, 'google', 'width=520,height=680');
    if (!win) { reject(new SetupError('popup')); return; }
    const timer = setInterval(() => {
      if (win.closed) { clearInterval(timer); window.removeEventListener('message', onMsg); reject(new SetupError('cancelled')); }
    }, 800);
    function onMsg(e) {
      if (e.origin !== location.origin || !e.data || !('googleToken' in e.data)) return;
      clearInterval(timer);
      window.removeEventListener('message', onMsg);
      if (e.data.state !== state) { reject(new SetupError('auth', 'state')); return; }
      e.data.googleToken ? resolve(e.data.googleToken) : reject(new SetupError(e.data.error === 'access_denied' ? 'cancelled' : 'auth', e.data.error));
    }
    window.addEventListener('message', onMsg);
  });
}

export class SetupError extends Error {
  constructor(kind, detail = '') {
    super(detail || kind);
    this.kind = kind;     // cancelled, popup, auth, terms, quota, api
    this.detail = detail;
  }
}

/** Explicación para el cuidador de cada error. */
export function setupErrorText(e) {
  switch (e.kind) {
    case 'cancelled': return tr`Has cancelado la conexión con Google.`;
    case 'popup': return tr`El navegador ha bloqueado la ventana de Google. Permite las ventanas emergentes de esta página y vuelve a probar.`;
    case 'terms': return tr`Tu cuenta de Google aún no ha aceptado las condiciones de Google Cloud y Firebase. Entra una vez en console.firebase.google.com con esa cuenta, acepta las condiciones y vuelve a pulsar el botón.`;
    case 'quota': return tr`Tu cuenta de Google ya tiene el máximo de proyectos que permite Google. Borra alguno que no uses en console.cloud.google.com o usa otra cuenta.`;
    case 'auth': return tr`Google no ha dado el permiso. Vuelve a probar.`;
    default: return tr`Google ha respondido con un error: ${e.detail || e.message}`;
  }
}

// --- Llamadas a Google -------------------------------------------------------------------------

const sleep = ms => new Promise(r => setTimeout(r, ms));

async function call(token, method, url, body, quotaProject) {
  const headers = { Authorization: `Bearer ${token}` };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (quotaProject) headers['x-goog-user-project'] = quotaProject;
  const r = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  const data = await r.json().catch(() => ({}));
  if (!r.ok) {
    const msg = data.error?.message || `HTTP ${r.status}`;
    const err = new SetupError('api', msg);
    err.status = r.status;
    err.reason = data.error?.status || '';
    if (r.status === 401) { forgetGoogleToken(); err.kind = 'auth'; }
    else if (/terms of service|tos/i.test(msg)) err.kind = 'terms';
    else if (/quota|limit/i.test(msg) && /project/i.test(msg) && url.includes('cloudresourcemanager')) err.kind = 'quota';
    throw err;
  }
  return data;
}

/** Repite una llamada mientras Google aún no se ha enterado de lo recién creado (403/404 al principio). */
async function retry(fn, tries = 12) {
  for (let i = 0; ; i++) {
    try { return await fn(); } catch (e) {
      if (i >= tries || !(e.status === 403 || e.status === 404 || e.status === 503 || e.status === 409 && e.reason === 'ABORTED')) throw e;
      await sleep(5000);
    }
  }
}

/** Espera a que acabe una operación larga de Google. */
async function wait(token, base, op, quotaProject) {
  const start = Date.now();
  while (!op.done) {
    if (Date.now() - start > 5 * 60000) throw new SetupError('api', tr`Google está tardando demasiado. Vuelve a probar en unos minutos.`);
    await sleep(2500);
    op = await call(token, 'GET', base + op.name, undefined, quotaProject);
  }
  if (op.error) throw new SetupError('api', op.error.message);
  return op.response || {};
}

async function loadRules() {
  for (const url of ['firestore.rules', RULES_URL]) {
    try {
      const r = await fetch(url, { cache: 'no-store' });
      if (r.ok) {
        const text = await r.text();
        if (text.includes('service cloud.firestore')) return text;
      }
    } catch (e) { /* siguiente */ }
  }
  throw new SetupError('api', tr`No se han podido leer las reglas de la base de datos.`);
}

const randomId = () => 'llamaditapp-' + Array.from(crypto.getRandomValues(new Uint8Array(6)), b => 'abcdefghijkmnpqrstuvwxyz23456789'[b % 32]).join('');

/**
 * Pasos en orden. Cada uno se apunta en localStorage al acabar: si algo falla a mitad, al volver
 * a pulsar el botón se sigue con el mismo proyecto en vez de crear otro.
 */
export const STEPS = [
  ['project', tr`Crear el proyecto en tu cuenta de Google`],
  ['firebase', tr`Añadirle Firebase`],
  ['services', tr`Activar la base de datos y el acceso`],
  ['database', tr`Crear la base de datos`],
  ['webapp', tr`Registrar la app del cuidador`],
  ['auth', tr`Activar el acceso anónimo`],
  ['rules', tr`Poner las reglas de seguridad`]
];

const PROGRESS_KEY = 'googleSetup';

export function pendingSetup() {
  try { return JSON.parse(localStorage.getItem(PROGRESS_KEY) || 'null'); } catch (e) { return null; }
}
export function forgetPendingSetup() { localStorage.removeItem(PROGRESS_KEY); }

/**
 * Crea (o termina de crear) el proyecto de la familia. `onStep(id, state)` con state = 'run' | 'ok'.
 * Devuelve los datos para conectarse ({apiKey, projectId, appId, …}).
 */
export async function createFamilyProject(token, familyName, onStep) {
  const prog = pendingSetup() || { projectId: randomId(), done: [] };
  const save = () => localStorage.setItem(PROGRESS_KEY, JSON.stringify(prog));
  save();
  const id = prog.projectId;
  const step = async (key, fn) => {
    if (prog.done.includes(key)) { onStep(key, 'ok'); return prog[key]; }
    onStep(key, 'run');
    const out = await fn();
    if (out !== undefined) prog[key] = out;
    prog.done.push(key);
    save();
    onStep(key, 'ok');
    return out;
  };

  await step('project', async () => {
    const CRM = 'https://cloudresourcemanager.googleapis.com/v1/';
    const name = `LlamaditApp ${familyName || 'familia'}`.replace(/[^\p{L}\p{N} '"!-]/gu, '').slice(0, 30);
    const op = await call(token, 'POST', CRM + 'projects', { projectId: id, name });
    await wait(token, CRM, op);
  });

  await step('firebase', async () => {
    const FB = 'https://firebase.googleapis.com/v1beta1/';
    const op = await retry(() => call(token, 'POST', `${FB}projects/${id}:addFirebase`, {}));
    await wait(token, FB, op);
  });

  await step('services', async () => {
    const SU = 'https://serviceusage.googleapis.com/v1/';
    const op = await retry(() => call(token, 'POST', `${SU}projects/${id}/services:batchEnable`, {
      serviceIds: ['firestore.googleapis.com', 'identitytoolkit.googleapis.com', 'firebaserules.googleapis.com']
    }));
    await wait(token, SU, op);
  });

  await step('database', async () => {
    const FS = 'https://firestore.googleapis.com/v1/';
    try {
      const op = await retry(() => call(token, 'POST', `${FS}projects/${id}/databases?databaseId=(default)`,
        { type: 'FIRESTORE_NATIVE', locationId: FIRESTORE_LOCATION }, id));
      await wait(token, FS, op, id);
    } catch (e) {
      if (e.status !== 409) throw e;   // ya existe
    }
  });

  const config = await step('webapp', async () => {
    const FB = 'https://firebase.googleapis.com/v1beta1/';
    const op = await retry(() => call(token, 'POST', `${FB}projects/${id}/webApps`, { displayName: 'Cuidador' }));
    const app = await wait(token, FB, op);
    // La clave de la app web la crea Google aparte y a veces tarda unos segundos.
    let cfg = {};
    for (let i = 0; i < 12 && !cfg.apiKey; i++) {
      cfg = await retry(() => call(token, 'GET', `${FB}projects/${id}/webApps/${app.appId}/config`));
      if (!cfg.apiKey) await sleep(5000);
    }
    if (!cfg.apiKey) throw new SetupError('api', tr`Google no ha dado la clave de la app web. Vuelve a probar en unos minutos.`);
    return {
      apiKey: cfg.apiKey, projectId: cfg.projectId || id, appId: cfg.appId || app.appId,
      authDomain: cfg.authDomain || `${id}.firebaseapp.com`,
      messagingSenderId: cfg.messagingSenderId || '', storageBucket: cfg.storageBucket || ''
    };
  });

  // Acceso anónimo. Va por la misma llamada que usa la herramienta oficial de Firebase
  // (firebase-tools, src/deploy/auth): la de Identity Platform (initializeAuth) pide activar la
  // facturación en un proyecto nuevo, y esta no. Necesita que ya haya una app registrada.
  await step('auth', async () => {
    const FB = 'https://firebase.googleapis.com/';
    const op = await retry(() => call(token, 'POST', `${FB}v1alpha/firebase:provisionFirebaseApp`, {
      parent: `projects/${id}`,
      appNamespace: config.appId,
      webInput: {},
      firebaseAuthInput: { anonymousAuthProviderMode: 'PROVIDER_ENABLED' }
    }));
    await wait(token, FB + 'v1beta1/', op);
  });

  await step('rules', async () => {
    const FR = `https://firebaserules.googleapis.com/v1/projects/${id}/`;
    const content = await loadRules();
    const ruleset = await retry(() => call(token, 'POST', FR + 'rulesets',
      { source: { files: [{ name: 'firestore.rules', content }] } }, id));
    const release = { name: `projects/${id}/releases/cloud.firestore`, rulesetName: ruleset.name };
    try {
      await call(token, 'POST', FR + 'releases', release, id);
    } catch (e) {
      if (e.status !== 409) throw e;
      await call(token, 'PATCH', FR + 'releases/cloud.firestore', { release }, id);
    }
  });

  forgetPendingSetup();
  forgetGoogleToken();   // ya no hace falta: no se guarda ni un minuto más
  return config;
}

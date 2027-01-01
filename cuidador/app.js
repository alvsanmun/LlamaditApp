// LlamaditApp · web del cuidador
// Copyright (C) 2026 alvsanmun — GNU Affero General Public License v3 o posterior.
//
// Gestiona a distancia el móvil de la persona: lee la copia del estado que publica el
// móvil (devices/{id}.state) y le deja órdenes (devices/{id}/commands), que el móvil
// ejecuta. Ver app/src/main/java/com/launcherfacil/app/remote/ y firebase/firestore.rules.
//
// Cada familia usa su propio proyecto de Firebase: la web no lleva ninguno dentro. El
// cuidador pega los datos de su proyecto (se guardan solo en este navegador) y la web le
// enseña un QR con esos datos y una invitación, que el móvil de la persona fotografía.

import { initializeApp } from './vendor/firebase-app.js';
import { getAuth, signInAnonymously, onAuthStateChanged } from './vendor/firebase-auth.js';
import {
  getFirestore, doc, getDoc, setDoc, addDoc, updateDoc, collection, query, where, orderBy, limit,
  onSnapshot, serverTimestamp, arrayRemove, deleteField, Timestamp, disableNetwork, enableNetwork, getDocsFromServer
} from './vendor/firebase-firestore.js';
import {
  googleSetupAvailable, getGoogleToken, createFamilyProject, pendingSetup, setupErrorText, STEPS
} from './google-setup.js';

import { tr, LANG, LANGS, LOCALE, setLang } from './i18n.js';
import { homePreview } from './home-preview.js';

const GUIDE_URL = 'https://github.com/alvsanmun/LlamaditApp/blob/main/docs/GESTION-A-DISTANCIA.md';
const INVITE_MINUTES = 15;

// --- Textos -------------------------------------------------------------------------------
// Se escriben en castellano con tr`…`; las traducciones están en i18n/ (ver i18n.js).
const HOME_ITEMS = {
  CLOCK: tr`Reloj`, BATTERY: tr`Batería`, CALL: tr`Llamar`, WHATSAPP: tr`Videollamada`, DIALPAD: tr`Teclado`,
  SOS: 'SOS', MESSAGES: tr`Mensajes`, MISSED_CALLS: tr`Llamadas perdidas`, GO_HOME: tr`Volver a casa`,
  WHATSAPP_APP: tr`WhatsApp completo`, EXERCISES: tr`Ejercicios`, RADIO: tr`Radio`,
  CAMERA: tr`Cámara`, PHOTOS: tr`Fotos`, NEWS: tr`Periódicos`
};
const SIZES = { SMALL: tr`Pequeño`, MEDIUM: tr`Mediano`, LARGE: tr`Grande` };
const SOS_ICONS = { TEXT: tr`Letras SOS`, AMBULANCE: tr`Ambulancia`, CROSS: tr`Cruz`, SIREN: tr`Sirena`, HEART: tr`Corazón`, WARNING: tr`Aviso` };
const EXERCISES = {
  MATH: tr`Cálculo`, PAIRS: tr`Parejas`, PAINT: tr`Pintar por números`, WORDS: tr`Sopa de letras`,
  FACES: tr`¿Quién es?`, SEQUENCE: tr`Repetir la secuencia`, MONEY: tr`Contar dinero`, PUZZLE: tr`Puzle`
};
const SLEEP = { 30: tr`30 minutos`, 60: tr`1 hora`, 120: tr`2 horas`, 180: tr`3 horas`, 0: tr`Nunca` };
const EVENTS = {
  sos: () => tr`¡Ha pulsado el SOS!`,
  goHome: () => tr`Ha pulsado Volver a casa`,
  arrived: () => tr`Ha llegado a casa`,
  lowBattery: e => tr`Batería baja (${e.percent} %)`,
  pillsTaken: e => tr`Se ha tomado las pastillas de las ${e.time}`,
  pillsMissed: e => tr`No ha confirmado las pastillas de las ${e.time}`,
  pillsSkipped: e => e.total > 1 && e.skipped < e.total
    ? tr`No se ha tomado ${e.skipped} de ${e.total} pastillas de las ${e.time}`
    : tr`Ha dicho que no se toma las pastillas de las ${e.time}`,
  pillsLow: e => tr`Quedan pocas pastillas de las ${e.time} (para ${e.days} días)`,
  linked: e => tr`Se ha vinculado ${e.name || tr`un móvil`}`,
  updated: e => tr`Se ha actualizado a la versión ${e.to}`
};

// Periódicos que puede ver (los mismos que app/.../news/News.kt).
const PAPER_GROUPS = [
  [tr`📰 Actualidad`, { 'elpais': 'El País', 'elmundo': 'El Mundo', 'abc': 'ABC', 'lavanguardia': 'La Vanguardia', '20minutos': '20minutos', 'eldiario': 'elDiario.es', 'elconfidencial': 'El Confidencial', 'larazon': 'La Razón', 'europapress': 'Europa Press', 'elespanol': 'El Español', 'huffpost': 'El HuffPost', 'okdiario': 'OKDIARIO', 'libertaddigital': 'Libertad Digital', 'elindependiente': 'El Independiente', 'infolibre': 'infoLibre', 'lasexta': 'laSexta', 'antena3': 'Antena 3 Noticias', 'newtral': 'Newtral', 'eldebate': 'El Debate', 'cope': 'COPE' }],
  [tr`⚽ Deportes`, { 'marca': 'Marca', 'as': 'AS', 'mundodeportivo': 'Mundo Deportivo', 'sport': 'Sport', 'relevo': 'Relevo' }],
  [tr`💶 Economía`, { 'cincodias': 'Cinco Días', 'elblogsalmon': 'El Blog Salmón' }],
  [tr`💻 Tecnología`, { 'xataka': 'Xataka', 'genbeta': 'Genbeta', 'xatakamovil': 'Xataka Móvil', 'applesfera': 'Applesfera', 'hipertextual': 'Hipertextual', 'computerhoy': 'Computer Hoy', 'andro4all': 'Andro4all' }],
  [tr`🔬 Ciencia`, { 'muyinteresante': 'Muy Interesante', 'xatakaciencia': 'Xataka Ciencia' }],
  [tr`❤️ Salud`, { 'vitonica': 'Vitónica', 'saludelmundo': 'Salud (El Mundo)' }],
  [tr`🚗 Motor`, { 'motorpasion': 'Motorpasión' }],
  [tr`🍳 Cocina`, { 'directoalpaladar': 'Directo al Paladar' }],
  [tr`🎬 Cine y televisión`, { 'espinof': 'Espinof', 'fotogramas': 'Fotogramas' }],
];
const PAPERS = Object.assign({}, ...PAPER_GROUPS.map(g => g[1]));
const LOW_BATTERY_LEVELS = [10, 15, 20, 25, 30, 40, 50];
const PILL_COUNTS = [0.5, 1, 1.5, 2, 2.5, 3, 4, 5];
const pillCount = c => (Math.floor(c) || '') + (c % 1 ? '½' : '');
const pillTime = m => `${Math.floor(m / 60)}:${String(m % 60).padStart(2, '0')}`;

// --- Iconos (trazo, como los del panel) -------------------------------------------------
const ICON = {
  back: '<path d="M15 5l-7 7 7 7"/>',
  chev: '<path d="M9 5l7 7-7 7"/>',
  up: '<path d="M6 15l6-6 6 6"/>',
  down: '<path d="M6 9l6 6 6-6"/>',
  people: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16 4.5a3.5 3.5 0 0 1 0 7"/><path d="M18 14a6.5 6.5 0 0 1 3.5 6"/>',
  sos: '<path d="M12 3l9 16H3z"/><path d="M12 10v4"/><path d="M12 17h.01"/>',
  grid: '<rect x="4" y="4" width="7" height="7" rx="1.5"/><rect x="13" y="4" width="7" height="7" rx="1.5"/><rect x="4" y="13" width="7" height="7" rx="1.5"/><rect x="13" y="13" width="7" height="7" rx="1.5"/>',
  pin: '<path d="M12 21s-7-6.5-7-12a7 7 0 0 1 14 0c0 5.5-7 12-7 12z"/><circle cx="12" cy="9" r="2.5"/>',
  house: '<path d="M4 11l8-7 8 7"/><path d="M6 10v10h12V10"/><path d="M10 20v-5h4v5"/>',
  puzzle: '<path d="M10 4a2 2 0 0 1 4 0v2h4v4h-2a2 2 0 0 0 0 4h2v4h-4v-2a2 2 0 0 0-4 0v2H6v-4h2a2 2 0 0 0 0-4H6V6h4z"/>',
  radio: '<rect x="3" y="8" width="18" height="12" rx="2"/><path d="M7 8l10-4"/><circle cx="15" cy="14" r="2.5"/><path d="M6 12h4M6 16h4"/>',
  wifi: '<path d="M2 9a15 15 0 0 1 20 0"/><path d="M5.5 12.5a10 10 0 0 1 13 0"/><path d="M9 16a5 5 0 0 1 6 0"/><path d="M12 19.5h.01"/>',
  link: '<path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1"/><path d="M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/>',
  bell: '<path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4z"/><path d="M10 21h4"/>',
  bellOff: '<path d="M8.5 6.1A6 6 0 0 1 18 11v4"/><path d="M6 11v5l-2 2h12"/><path d="M10 21h4"/><path d="M3 3l18 18"/>',
  person: '<circle cx="12" cy="9" r="4" fill="currentColor" stroke="none"/><path d="M4 21a8 8 0 0 1 16 0z" fill="currentColor" stroke="none"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  battery: '<rect x="7" y="4" width="10" height="17" rx="2"/><path d="M10 2h4"/><path d="M12 9v4"/><path d="M12 16.5h.01"/>',
  pill: '<rect x="3" y="8.5" width="18" height="7" rx="3.5" transform="rotate(-35 12 12)"/><path d="M9.5 8.5l5 7"/>',
  news: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 8h10M7 12h10M7 16h6"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"/>',
  backup: '<path d="M4 14v5a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-5"/><path d="M12 15V3M7.5 7.5L12 3l4.5 4.5M8 17.5h8"/>',
  week: '<rect x="4" y="5" width="16" height="15" rx="2"/><path d="M4 10h16M8 3v4M16 3v4M8 15l2.5 2.5L16 13"/>',
  download: '<circle cx="12" cy="12" r="9"/><path d="M12 7.5v8"/><path d="M8.5 12.5l3.5 3.5 3.5-3.5"/>'
};
const svg = (name, extra = '') =>
  `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" ${extra}>${ICON[name]}</svg>`;

// --- Utilidades -------------------------------------------------------------------------
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const $ = sel => document.querySelector(sel);
const app = $('#app');

/**
 * Títulos con una palabra que no cabe en la línea (letra grande del móvil, otros idiomas): se
 * hacen un poco más pequeños para no partirla por la mitad.
 */
function fitTitles() {
  for (const el of app.querySelectorAll('h1, .section-row .title, .home-item .nm, .week th')) {
    el.style.zoom = '';
    el.style.overflowWrap = 'normal';
    el.style.hyphens = 'manual';
    const room = el.clientWidth, needed = el.scrollWidth;
    if (room && needed > room) el.style.zoom = Math.max(0.6, (room - 1) / needed);
    el.style.overflowWrap = el.style.hyphens = '';
  }
}
new MutationObserver(fitTitles).observe(app, { childList: true });
addEventListener('resize', fitTitles);

let toastTimer;
function toast(text, ms = 3500) {
  const t = $('#toast');
  t.textContent = text;
  t.classList.add('show');
  clearTimeout(toastTimer);
  if (ms) toastTimer = setTimeout(() => t.classList.remove('show'), ms);
}

function ago(date) {
  if (!date) return tr`nunca`;
  const s = Math.round((Date.now() - date.getTime()) / 1000);
  if (s < 90) return tr`ahora mismo`;
  const m = Math.round(s / 60);
  if (m < 60) return tr`hace ${m} min`;
  const h = Math.round(m / 60);
  if (h < 24) return tr`hace ${h} h`;
  return date.toLocaleDateString(LOCALE, { day: 'numeric', month: 'short' }) + ' ' +
    date.toLocaleTimeString(LOCALE, { hour: '2-digit', minute: '2-digit' });
}

function when(date) {
  if (!date) return '';
  const today = new Date().toDateString() === date.toDateString();
  const time = date.toLocaleTimeString(LOCALE, { hour: '2-digit', minute: '2-digit' });
  return today ? tr`Hoy ${time}` : date.toLocaleDateString(LOCALE, { day: 'numeric', month: 'short' }) + ' ' + time;
}

/** Foto elegida → JPEG (base64) de [side] px de lado mayor, sin recortar (cajas de pastillas). */
function resizeImage(file, side) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => {
      const scale = Math.min(1, side / Math.max(img.width, img.height));
      const canvas = document.createElement('canvas');
      canvas.width = Math.round(img.width * scale);
      canvas.height = Math.round(img.height * scale);
      canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height);
      URL.revokeObjectURL(img.src);
      resolve(canvas.toDataURL('image/jpeg', 0.85));
    };
    img.onerror = reject;
    img.src = URL.createObjectURL(file);
  });
}

/** Foto elegida → cuadrado de 720 px en JPEG (base64), como guarda el panel. */
function resizePhoto(file, side = 720) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => {
      const s = Math.min(img.width, img.height);
      const out = Math.min(side, s);
      const canvas = document.createElement('canvas');
      canvas.width = canvas.height = out;
      canvas.getContext('2d').drawImage(img, (img.width - s) / 2, (img.height - s) / 2, s, s, 0, 0, out, out);
      URL.revokeObjectURL(img.src);
      resolve(canvas.toDataURL('image/jpeg', 0.85));
    };
    img.onerror = reject;
    img.src = URL.createObjectURL(file);
  });
}

// --- Proyecto de Firebase de la familia ---------------------------------------------------

/**
 * Lee los datos del proyecto del texto que da la consola de Firebase (el bloque
 * `const firebaseConfig = { apiKey: "…", … }`) o de un JSON. Null si falta algo.
 */
function parseConfig(text) {
  // También vale pegar el enlace de "Invitar a otro cuidador" (app del cuidador, web local).
  const link = String(text).match(/proyecto=([A-Za-z0-9_-]+)/);
  if (link) {
    try { text = unb64(link[1]); } catch (e) { return null; }
  }
  const c = {};
  for (const m of String(text).matchAll(/["']?(\w+)["']?\s*:\s*["']([^"']+)["']/g)) c[m[1]] = m[2].trim();
  if (!c.apiKey || !c.projectId || !c.appId) return null;
  return {
    apiKey: c.apiKey, projectId: c.projectId, appId: c.appId,
    authDomain: c.authDomain || `${c.projectId}.firebaseapp.com`,
    messagingSenderId: c.messagingSenderId || '', storageBucket: c.storageBucket || ''
  };
}

const b64 = s => btoa(unescape(encodeURIComponent(s))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
const unb64 = s => decodeURIComponent(escape(atob(s.replace(/-/g, '+').replace(/_/g, '/'))));

/** Enlace para otro cuidador: lleva los datos del proyecto después de #, que no llega a ningún servidor. */
const inviteLink = config => `${location.origin}${location.pathname}#proyecto=${b64(JSON.stringify(config))}`;

/**
 * Proyectos guardados en este navegador (uno por familia). Antes solo había uno ("project"):
 * se pasa a la lista nueva. Un enlace de invitación (#proyecto=…) añade el suyo.
 */
function loadProjects() {
  let list = [];
  try {
    list = (JSON.parse(localStorage.getItem('projects') || '[]') || [])
      .map(c => { const p = parseConfig(JSON.stringify(c)); return p && Object.assign(p, c.appName ? { appName: c.appName } : {}); })
      .filter(Boolean);
  } catch (e) { list = []; }
  const old = parseConfig(localStorage.getItem('project') || '');
  if (old && !list.some(c => c.projectId === old.projectId)) list.unshift(old);
  localStorage.removeItem('project');
  // Firebase guarda la sesión (el usuario anónimo vinculado a los móviles) con el nombre de
  // la conexión. El proyecto que ya se usaba antes de poder tener varios usaba la conexión
  // por defecto: la conserva, o se perdería el acceso a sus móviles. Los nuevos, la suya.
  for (const c of list) {
    if (c.appName) continue;
    c.appName = list.some(x => x.appName === DEFAULT_APP) ? c.projectId : DEFAULT_APP;
  }
  const hash = new URLSearchParams(location.hash.slice(1)).get('proyecto');
  if (hash) {
    history.replaceState(null, '', location.pathname);
    try {
      const fromLink = parseConfig(unb64(hash));
      if (fromLink) {
        const i = list.findIndex(c => c.projectId === fromLink.projectId);
        if (i >= 0) list[i] = Object.assign(fromLink, { appName: list[i].appName });
        else list.push(Object.assign(fromLink, { appName: list.some(x => x.appName === DEFAULT_APP) ? fromLink.projectId : DEFAULT_APP }));
      }
    } catch (e) { /* Enlace roto: se ignora. */ }
  }
  localStorage.setItem('projects', JSON.stringify(list));
  return list;
}

const DEFAULT_APP = '[DEFAULT]';

function saveProjects(list) {
  localStorage.setItem('projects', JSON.stringify(list));
}

const projects = loadProjects();

/** Por proyecto: conexión, usuario (anónimo) y móviles que cuida. */
const P = {};
for (const config of projects) {
  const { appName, ...options } = config;
  const fb = appName === DEFAULT_APP ? initializeApp(options) : initializeApp(options, appName || config.projectId);
  P[config.projectId] = {
    pid: config.projectId, config, auth: getAuth(fb), db: getFirestore(fb),
    uid: null, devices: [], loaded: false, error: null, last: {}, lastUnsub: {}
  };
}

const S = {
  cur: null,            // {pid, id}: el móvil abierto
  device: null,         // datos del móvil abierto
  photos: {},           // contactId → dataURL
  events: [],
  view: { name: 'home' },
  editList: false,      // portada en modo "quitar móviles"
  lastLocate: null,
  locating: null,       // petición de ¿Dónde está? en marcha (askWhere)
  locateError: '',
  ringWanted: null,     // true/false: sonar o parar pedido y aún sin confirmar
  jobs: {},             // "pid/id" → búsqueda o actualización pedida desde aquí (updateJob)
  unsub: []
};

/** Proyecto del móvil abierto (o el de la pantalla de vincular/invitar). */
const cur = () => P[S.cur?.pid] || null;
const curDb = () => cur()?.db;
/** Todos los móviles, de todos los proyectos, con el proyecto al que pertenecen. */
const allDevices = () => projects.flatMap(c => (P[c.projectId].devices || []).map(d => ({ pid: c.projectId, ...d })));
const projectName = pid => P[pid]?.config.projectId || pid;

for (const p of Object.values(P)) {
  onAuthStateChanged(p.auth, user => {
    if (!user) {
      signInAnonymously(p.auth).catch(e => {
        p.error = e.code || e.message;
        render();
      });
      return;
    }
    p.uid = user.uid;
    p.user = user;
    syncAlerts();
    p.error = null;
    listenDevices(p);
    render();
  });
}
if (!projects.length) viewSetup();

// --- Notificaciones (solo en la app del cuidador: las hace su parte nativa, Alerts.kt) ------

const canAlert = () => !!window.LlamaditApp?.alertsConfig;

/** Le da a la app lo que necesita para revisar los móviles estando cerrada. */
function syncAlerts() {
  if (!canAlert()) return;
  const accounts = Object.values(P).filter(p => p.user?.refreshToken)
    .map(p => ({ pid: p.pid, key: p.config.apiKey, uid: p.uid, token: p.user.refreshToken }));
  // Hasta conocer la sesión de todas las familias no se pisa lo que ya tenía guardado.
  if (accounts.length === projects.length) window.LlamaditApp.setAlertAccounts(JSON.stringify({ accounts, names: aliases }));
}

const alertsConfig = () => { try { return JSON.parse(window.LlamaditApp.alertsConfig()); } catch (e) { return null; } };

/** Lo que ya se ve en la actividad del móvil abierto no hace falta que llegue como notificación. */
function markAlertsSeen() {
  const at = S.events[0]?.at;
  if (!canAlert() || !at || document.hidden) return;
  const iso = new Date(at.seconds * 1000).toISOString().replace(/\.\d+Z$/, `.${String(at.nanoseconds).padStart(9, '0')}Z`);
  if (S.seenAt === iso) return;
  S.seenAt = iso;
  window.LlamaditApp.alertsSeen(`${S.cur.pid}/${S.cur.id}`, iso);
}

/** Al tocar una notificación se abre su móvil (en cuanto esté cargada la lista). */
let deviceToOpen = '';
function openFromAlert() {
  deviceToOpen = window.LlamaditApp?.takeDeviceToOpen?.() || deviceToOpen;
  const [pid, id] = deviceToOpen.split('/');
  if (!id || !P[pid]?.devices.some(d => d.id === id)) return;
  deviceToOpen = '';
  if (S.cur?.pid !== pid || S.cur?.id !== id) openDevice(pid, id);
  go({ name: 'device' });
}
window.onOpenDevice = openFromAlert;

const ALERT_TIMES = { 15: tr`15 minutos`, 30: tr`30 minutos`, 60: tr`1 hora`, 120: tr`2 horas`, 240: tr`4 horas`, 360: tr`6 horas`, 720: tr`12 horas`, 1440: tr`1 día`, 0: tr`Nunca` };
const ALERT_KINDS = {
  sos: tr`Ha pulsado el SOS`, pills: tr`Pastillas sin tomar`, stock: tr`Quedan pocas pastillas`, battery: tr`Batería baja`,
  home: tr`Volver a casa: ha salido o ha llegado`, offline: tr`El móvil lleva 6 horas sin dar señales`
};

/** Cada cuánto se revisan los móviles y de qué se avisa. */
function viewAlerts() {
  const c = alertsConfig();
  if (!c) return viewHome();
  const last = c.lastCheck ? new Date(c.lastCheck) : null;
  app.innerHTML = `${top(tr`Notificaciones`, 'home')}
    ${c.allowed ? '' : `<div class="card">
      <p class="warn">${tr`Android no deja que esta app te mande notificaciones.`}</p>
      <button class="btn green" id="allow">${tr`Permitirlas`}</button>
    </div>`}
    <div class="card">
      <label class="field">${tr`Revisar los móviles cada`}<select id="every">${[15, 30, 60, 120, 240, 360, 720, 1440, 0].map(m => `<option value="${m}" ${m === c.minutes ? 'selected' : ''}>${ALERT_TIMES[m]}</option>`).join('')}</select></label>
      <p class="hint">${tr`Aunque la app esté cerrada, mira si ha pasado algo en tus móviles y te avisa. Cuanto más a menudo, antes te enteras y algo más de batería gasta. Android puede retrasarlo un poco.`}</p>
      ${c.minutes ? `<button class="btn" id="now">${tr`Revisar ahora`}</button>` : ''}
      ${last ? `<p class="hint">${tr`Última revisión: ${esc(when(last))}`}</p>` : ''}
      ${c.failed ? `<p class="warn">${tr`La última vez no se pudo conectar con alguna familia. Se volverá a intentar.`}</p>` : ''}
      <p class="warn">${tr`Para una emergencia no cuentes con estas notificaciones: el SOS llama por teléfono y manda un SMS en el momento.`}</p>
    </div>
    ${c.minutes && !c.unrestricted ? `<div class="card">
      <p class="hint">${tr`Si abres poco esta app, Android retrasa las revisiones para ahorrar batería. Puedes pedirle que no lo haga.`}</p>
      <button class="btn" id="bg">${tr`Permitir en segundo plano`}</button>
    </div>` : ''}
    ${c.minutes ? `<div class="label">${tr`De qué te avisa`}</div>
    <div class="card">${Object.entries(ALERT_KINDS).map(([k, text]) => switchRow('ak' + k, text, c.kinds.includes(k))).join('')}</div>` : ''}`;
  bind();
  const save = o => window.LlamaditApp.setAlerts(JSON.stringify(o));
  $('#allow')?.addEventListener('click', () => window.LlamaditApp.allowAlerts());
  $('#bg')?.addEventListener('click', () => window.LlamaditApp.allowBackground());
  $('#every').onchange = e => { save({ minutes: Number(e.target.value) }); render(true); };
  $('#now')?.addEventListener('click', () => { S.checkingAlerts = true; toast(tr`Revisando los móviles…`, 0); window.LlamaditApp.checkAlerts(); });
  Object.keys(ALERT_KINDS).forEach(k => $('#ak' + k) && ($('#ak' + k).onchange = () =>
    save({ kinds: Object.keys(ALERT_KINDS).filter(x => $('#ak' + x).checked) })));
}
window.onAlertsChanged = n => {
  if (n !== null && S.checkingAlerts) {
    S.checkingAlerts = false;
    toast(n < 0 ? tr`No se ha podido revisar. Comprueba la conexión.` : n ? tr`Hay avisos nuevos: están en las notificaciones` : tr`Nada nuevo`);
  }
  if (S.view.name === 'alerts') render(true);
};

/** Resumen de los avisos para la portada. */
function alertsSummary() {
  const c = alertsConfig();
  if (!c) return ['', false];
  if (!c.allowed) return [tr`Android no las permite`, true];
  return c.minutes ? [tr`Cada ${ALERT_TIMES[c.minutes]}`, false] : [tr`Desactivadas`, true];
}

/** Quita un proyecto de este navegador (los móviles no cambian). */
function forgetProject(pid) {
  if (!confirm(tr`¿Quitar la familia «${projectName(pid)}» de esta app? Dejarás de ver sus móviles hasta volver a poner los datos del proyecto.`)) return;
  forgetLocations(pid);
  saveProjects(projects.filter(c => c.projectId !== pid));
  localStorage.removeItem('device');
  location.reload();
}

/** Pegar los datos del proyecto de Firebase de una familia (la primera vez, o para añadir otra). */
function viewSetup() {
  const adding = projects.length > 0;
  if (adding) S.view.form = true;
  app.innerHTML = `${top(adding ? tr`Añadir una familia` : tr`LlamaditApp · Cuidador`, adding ? 'home' : '')}
    <div class="card">
      <p class="hint">${tr`Para gestionar a distancia el móvil de una persona, su familia necesita su propio <b>proyecto de Firebase</b> (de Google, gratuito). Los datos se guardan ahí, en la cuenta de la familia: ni LlamaditApp ni nadie más puede verlos.`}</p>
      ${adding ? `<p class="hint">${tr`Si los móviles son de la misma familia, no hace falta: vincúlalos al mismo proyecto con <b>Añadir un móvil</b>.`}</p>` : ''}
    </div>
    ${googleSetupAvailable() ? `<div class="card">
      <div class="label" style="margin-top:0">${tr`Crearlo ahora con tu cuenta de Google`}</div>
      <p class="hint">${tr`LlamaditApp crea el proyecto en tu cuenta de Google en un par de minutos. Solo tienes que elegir la cuenta y dar permiso.`}</p>
      <label class="field">${tr`Nombre de la familia`}<input id="fam" type="text" maxlength="20" placeholder="${tr`Por ejemplo, García`}"></label>
      <button class="btn primary" id="google">${pendingSetup() ? tr`Seguir creando el proyecto` : tr`Conectar con Google`}</button>
    </div>
    <div class="label">${tr`O, si ya tenéis proyecto`}</div>` : ''}
    <div class="card">
      ${googleSetupAvailable() ? '' : `<p class="hint">${tr`Si no lo tenéis, créalo siguiendo la <a href="${GUIDE_URL}" target="_blank" rel="noopener">guía paso a paso</a> (unos 15 minutos).`}</p>`}
      <p class="hint">${tr`Si otro cuidador ya lo tiene, pídele su enlace de invitación y pégalo aquí.`}</p>
      <label class="field">${tr`Datos del proyecto (la configuración de la app web que da Firebase) o enlace de invitación`}
        <textarea id="cfg" rows="8" spellcheck="false" placeholder="const firebaseConfig = {&#10;  apiKey: &quot;…&quot;,&#10;  projectId: &quot;…&quot;,&#10;  appId: &quot;…&quot;&#10;};"></textarea></label>
      <button class="btn primary" id="save">${tr`Guardar`}</button>
      <p class="warn" id="err" hidden></p>
      <p class="hint">${tr`Se guardan solo en este dispositivo.`}</p>
    </div>`;
  if (adding) bind();
  $('#google')?.addEventListener('click', () => googleSetup($('#fam').value.trim()));
  $('#save').onclick = () => {
    const parsed = parseConfig($('#cfg').value);
    if (!parsed) {
      $('#err').textContent = tr`No se encuentran apiKey, projectId y appId. Copia el bloque entero de la consola de Firebase, o el enlace de invitación completo.`;
      $('#err').hidden = false;
      return;
    }
    addProjectConfig(parsed);
  };
}

/** Guarda los datos de un proyecto (pegados o recién creados) y vuelve a empezar con él. */
function addProjectConfig(parsed) {
  const same = projects.find(c => c.projectId === parsed.projectId);
  const list = projects.filter(c => c !== same);
  parsed.appName = same?.appName || (list.some(x => x.appName === DEFAULT_APP) ? parsed.projectId : DEFAULT_APP);
  list.push(parsed);
  saveProjects(list);
  location.reload();
}

/** "Conectar con Google": pide permiso y crea el proyecto de la familia enseñando cada paso. */
async function googleSetup(family) {
  const adding = projects.length > 0;
  S.view = { name: 'setup', form: true };
  const state = {};
  const draw = (error) => {
    app.innerHTML = `${top(tr`Creando el proyecto`, '')}
      <div class="card steps">
        ${STEPS.map(([k, t]) => `<div class="step ${state[k] || ''}"><span class="mark">${state[k] === 'ok' ? '✓' : state[k] === 'run' ? '…' : ''}</span>${esc(t)}</div>`).join('')}
      </div>
      ${error ? `<div class="card"><p class="warn">${esc(error)}</p>
        <button class="btn primary" id="retry">${tr`Volver a probar`}</button>
        <button class="btn" id="cancel">${tr`Volver`}</button></div>`
        : `<p class="hint center">${tr`No cierres la app hasta que acabe (suele tardar uno o dos minutos).`}</p>`}`;
    $('#retry')?.addEventListener('click', () => googleSetup(family));
    $('#cancel')?.addEventListener('click', () => { S.view = { name: adding ? 'setup' : 'home' }; viewSetup(); });
  };
  draw();
  try {
    const token = await getGoogleToken();
    const config = await createFamilyProject(token, family, (k, st) => { state[k] = st; draw(); });
    toast(tr`Proyecto creado`);
    addProjectConfig(config);
  } catch (e) {
    console.warn('googleSetup', e);
    for (const k in state) if (state[k] === 'run') state[k] = 'fail';
    draw(setupErrorText(e));
  }
}

function listenDevices(p) {
  clearTimeout(p.retryTimer);
  p.devicesUnsub?.();
  p.devicesUnsub = onSnapshot(query(collection(p.db, 'devices'), where('caregivers', 'array-contains', p.uid)), snap => {
    const before = new Set(p.devices.map(d => d.id));
    p.devices = snap.docs.map(d => ({ id: d.id, data: d.data() }));
    // Un móvil nuevo mientras se enseña el QR: acaba de aceptar la invitación.
    const added = S.view.name === 'link' && S.view.pid === p.pid && p.loaded && p.devices.find(d => !before.has(d.id));
    p.loaded = true;
    p.error = null;
    p.deniedAt = null;
    listenLastEvents(p);
    openFromAlert();
    if (added) {
      clearInterval(S.linkTimer);
      toast(tr`Móvil vinculado ✓`);
      openDevice(p.pid, added.id);
      render(true);
      return;
    }
    if (S.cur?.pid === p.pid && !p.devices.some(d => d.id === S.cur.id)) {
      closeDevice();
      S.view = { name: 'home' };
    }
    render();
  }, e => {
    // En un proyecto recién creado, Google tarda un poco en aplicar las reglas y hasta entonces
    // lo niega todo: se sigue probando, y solo se enseña el error si pasan dos minutos.
    if (e.code === 'permission-denied') {
      p.deniedAt ||= Date.now();
      const waiting = Date.now() - p.deniedAt < 2 * 60000;
      p.retryTimer = setTimeout(() => listenDevices(p), waiting ? 5000 : 30000);
      if (waiting) return;
    }
    p.error = e.code || e.message;
    render();
  });
}

// --- Conexión siempre al día --------------------------------------------------------------
// Con la app en segundo plano (o al cambiar de red) la conexión con Firebase se queda muerta sin
// avisar, y los cambios no llegan hasta pasado un buen rato: al volver se conecta de nuevo.

const STALE_HIDDEN_MS = 3000;
const CHECK_MS = 25000;
const CHECK_TIMEOUT_MS = 8000;

async function reconnect(p) {
  if (!p?.db || p.reconnecting) return;
  p.reconnecting = true;
  try {
    await disableNetwork(p.db);
    await enableNetwork(p.db);
  } catch (e) {
    console.warn('reconnect', e);
  } finally {
    p.reconnecting = false;
  }
}

let hiddenAt = 0;
document.addEventListener('visibilitychange', () => {
  if (document.hidden) { hiddenAt = Date.now(); return; }
  if (Date.now() - hiddenAt > STALE_HIDDEN_MS) Object.values(P).forEach(reconnect);
  render();
});
addEventListener('online', () => Object.values(P).forEach(reconnect));

/**
 * Con un móvil abierto se comprueba cada poco que la conexión responde; si no, otra nueva. La consulta
 * lleva la hora para que sea distinta cada vez: si no, Firebase contesta con lo que ya tiene.
 */
setInterval(async () => {
  if (document.hidden) return;
  const p = cur();
  if (p?.uid && !p.reconnecting) {
    const probe = query(collection(p.db, 'devices', S.cur.id, 'events'), where('at', '>', new Date()), limit(1));
    const answer = getDocsFromServer(probe).then(() => true, () => true);
    if (!await Promise.race([answer, new Promise(ok => setTimeout(ok, CHECK_TIMEOUT_MS, false))])) reconnect(p);
  }
  // De paso se ponen al día los "hace 5 min", salvo con una lista o un campo abiertos o el mapa.
  if (S.view.name !== 'where' && !/^(INPUT|SELECT|TEXTAREA)$/.test(document.activeElement?.tagName || '')) render();
}, CHECK_MS);

/** Lo último que ha pasado en cada móvil (para avisar de un SOS en la portada). */
function listenLastEvents(p) {
  const ids = new Set(p.devices.map(d => d.id));
  for (const id of Object.keys(p.lastUnsub)) {
    if (!ids.has(id)) { p.lastUnsub[id](); delete p.lastUnsub[id]; delete p.last[id]; }
  }
  for (const id of ids) {
    if (p.lastUnsub[id]) continue;
    p.lastUnsub[id] = onSnapshot(query(collection(p.db, 'devices', id, 'events'), orderBy('at', 'desc'), limit(1)), snap => {
      p.last[id] = snap.docs[0]?.data() || null;
      render();
    }, () => {});
  }
}

function openDevice(pid, id) {
  closeDevice();
  const p = P[pid];
  if (!p) return;
  S.cur = { pid, id };
  localStorage.setItem('device', `${pid}/${id}`);
  S.view = { name: 'device' };
  S.lastLocate = savedLocation(pid, id);
  S.locating = null;
  S.locateError = '';
  S.ringWanted = null;
  const ref = doc(p.db, 'devices', id);
  S.unsub.push(onSnapshot(ref, snap => {
    S.device = snap.data() || null;
    if (S.ringWanted !== null && S.device?.state?.ringing === S.ringWanted) S.ringWanted = null;
    render();
  },
    () => { closeDevice(); S.view = { name: 'home' }; render(); }));
  S.unsub.push(onSnapshot(collection(ref, 'photos'), snap => {
    snap.docChanges().forEach(c => {
      if (c.type === 'removed') delete S.photos[c.doc.id];
      else S.photos[c.doc.id] = 'data:image/jpeg;base64,' + c.doc.data().jpeg;
    });
    render();
  }));
  S.unsub.push(onSnapshot(query(collection(ref, 'events'), orderBy('at', 'desc'), limit(15)), snap => {
    S.events = snap.docs.map(d => d.data());
    render();
  }));
}

function closeDevice() {
  S.unsub.forEach(u => u());
  S.unsub = [];
  S.cur = null;
  S.device = null;
  S.photos = {};
  S.events = [];
  localStorage.removeItem('device');
}

/**
 * Deja una orden a un móvil y espera a que la haga. Devuelve el resultado, o lanza un
 * error si el móvil dice que ha fallado. Si tarda, avisa de que se hará en cuanto tenga
 * conexión (la orden se queda guardada).
 */
async function sendTo(pid, id, type, args = {}, { quiet = false, timeout = 25000 } = {}) {
  const p = P[pid];
  const ref = await addDoc(collection(p.db, 'devices', id, 'commands'), {
    type, args, by: p.uid, status: 'pending', at: serverTimestamp()
  });
  if (!quiet) toast(tr`Enviado al móvil…`, 0);
  return new Promise((resolve, reject) => {
    const slow = setTimeout(() => {
      if (!quiet) toast(tr`El móvil no responde ahora. Se hará en cuanto tenga conexión.`, 6000);
    }, timeout);
    const stop = onSnapshot(ref, snap => {
      const c = snap.data();
      if (!c || c.status === 'pending') return;
      clearTimeout(slow);
      stop();
      if (c.status === 'done') {
        if (!quiet) toast(tr`Hecho ✓`);
        resolve(c.result || {});
      } else {
        if (!quiet) toast(tr`No se ha podido: ${c.error || 'error'}`, 6000);
        reject(new Error(c.error));
      }
    });
  });
}

/** El móvil abierto, con la misma forma que los de la lista. */
const curDevice = () => ({ pid: S.cur.pid, id: S.cur.id, data: S.device || {} });

/** Orden al móvil abierto. */
const send = (type, args, opts) => sendTo(S.cur.pid, S.cur.id, type, args, opts);

// --- Navegación ---------------------------------------------------------------------------
function go(view) {
  S.view = view;
  render(true);
  scrollTo(0, 0);
}

window.addEventListener('popstate', () => {});

/**
 * Dibuja la pantalla. Las de formulario solo se dibujan al entrar ([force]): si se
 * redibujaran con cada cambio del móvil, se perdería lo que se está escribiendo.
 */
function render(force = false) {
  if (!projects.length) return;
  const v = S.view;
  if (!force && v.form) { v.onData?.(); return; }
  if (!force && pressing) { renderLater = true; return; }
  const views = {
    home: viewHome, link: viewLink, share: viewShare, device: viewDevice, people: viewPeople, person: viewPerson,
    personForm: viewPersonForm, sos: viewSos, screen: viewScreen, locate: viewLocate, house: viewHouse,
    exercises: viewExercises, radio: viewRadio, connection: viewConnection, settings: viewSettings, where: viewWhere,
    battery: viewBattery, pills: viewPills, pillForm: viewPillForm, pillHistory: viewPillHistory, news: viewNews,
    update: viewUpdate, setup: viewSetup, alerts: viewAlerts, week: viewWeek, backup: viewBackup
  };
  const free = ['home', 'link', 'share', 'setup', 'alerts'].includes(v.name);
  if (!free && !S.cur) return viewHome();
  if (S.cur && !S.device && !free) {
    app.innerHTML = `<p class="loading">${tr`Conectando con el móvil…`}</p>`;
    return;
  }
  (views[v.name] || viewHome)();
}

// Con el dedo en la pantalla no se redibuja: el botón cambiaría de sitio y se pulsaría otro.
let pressing = false;
let renderLater = false;
function released() {
  // Un momento después de levantar el dedo, para que antes llegue la pulsación ("click").
  setTimeout(() => {
    pressing = false;
    if (renderLater) { renderLater = false; render(); }
  }, 60);
}
addEventListener('pointerdown', () => { pressing = true; }, true);
for (const type of ['pointerup', 'pointercancel', 'blur']) addEventListener(type, released, true);

function top(title, back) {
  return `<div class="top">${back ? `<button class="nav" data-go="${back}" aria-label="${tr`Atrás`}">${svg('back')}</button>` : ''}<h1>${esc(title)}</h1></div>`;
}

function bind() {
  app.querySelectorAll('[data-go]').forEach(b => b.onclick = () => go({ name: b.dataset.go }));
}

function switchRow(id, label, checked) {
  return `<label class="switch-row"><span>${esc(label)}</span><span class="switch"><input type="checkbox" id="${id}" ${checked ? 'checked' : ''}><i></i></span></label>`;
}

const st = () => S.device?.state || {};

// --- Pantallas ----------------------------------------------------------------------------

/**
 * Lo que hay que mirar en un móvil, de más a menos grave: [texto, 'bad' | 'warn'].
 * Lo usan la portada (resumen de todos) y el selector de móviles.
 */
function deviceAlerts(d, last) {
  const s = d.data.state || {};
  const out = [];
  const lastAt = last?.at?.toDate?.();
  if (last?.type === 'sos' && lastAt && Date.now() - lastAt.getTime() < 24 * 3600000) out.push([tr`¡SOS! ${when(lastAt)}`, 'bad']);
  const seen = s.lastSeen?.toDate?.();
  if (!seen || Date.now() - seen.getTime() > 3 * 3600000) out.push([seen ? tr`Sin conexión ${ago(seen)}` : tr`Sin conexión`, 'warn']);
  const b = s.battery;
  if (b && !b.charging && b.percent <= (s.lowBattery?.percent || 20)) out.push([tr`Batería baja: ${b.percent} %`, 'bad']);
  if (s.kiosk === 'paused' || s.kiosk === 'session') out.push([tr`Modo quiosco en pausa`, 'warn']);
  if (s.kiosk === 'off') out.push([tr`Sin modo quiosco`, 'warn']);
  if (s.pills?.enabled) {
    const w = pillWeek(s.pills);
    const n = w.total - w.taken;
    if (n > 0) out.push([n === 1 ? tr`1 toma de pastillas sin hacer en 7 días` : tr`${n} tomas de pastillas sin hacer en 7 días`, 'warn']);
    if ((s.pills.doses || []).some(x => x.low)) out.push([tr`Quedan pocas pastillas`, 'warn']);
  }
  if (!updateJob(d)) {
    if (s.update?.status === 'available') out.push([tr`Versión nueva: ${s.update.available?.versionName || ''}`, 'warn', 'update']);
    if (s.update?.status === 'error') out.push([tr`No se ha podido actualizar`, 'warn', 'update']);
  }
  return out;
}

// Alias que cada cuidador pone a sus móviles para distinguirlos ("Abuela Rosa · Sevilla").
// Se guardan solo aquí (localStorage): no cambian el nombre para los demás cuidadores.
let aliases = {};
try { aliases = JSON.parse(localStorage.getItem('aliases') || '{}') || {}; } catch (e) { aliases = {}; }
const aliasKey = (pid, id) => `${pid}/${id}`;
const aliasOf = d => aliases[aliasKey(d.pid, d.id)] || '';
function setAlias(pid, id, text) {
  const t = (text || '').trim().slice(0, 40);
  if (t) aliases[aliasKey(pid, id)] = t; else delete aliases[aliasKey(pid, id)];
  localStorage.setItem('aliases', JSON.stringify(aliases));
  syncAlerts();
}
const deviceName = d => aliasOf(d) || d.data.state?.name || tr`Sin nombre`;

/** Pide el alias de un móvil (vacío = volver al nombre que tiene en el móvil). */
function renameDevice(pid, id) {
  const d = P[pid]?.devices.find(x => x.id === id);
  if (!d) return;
  const real = d.data.state?.name || '';
  const text = prompt(tr`Nombre en tu lista (solo lo ves tú).` + (real ? ' ' + tr`Vacío = «${real}».` : ''), aliasOf(d));
  if (text === null) return;
  setAlias(pid, id, text);
  render(true);
}

/** Móviles con una versión nueva de LlamaditApp esperando a que el cuidador la instale. */
const updatable = () => allDevices().filter(d => newVersion(d) && !updateBusy(d));

/**
 * La versión nueva que tiene esperando un móvil, o null. Al buscar, el móvil contesta enseguida
 * pero tarda unos segundos en publicar su estado: vale ya la respuesta, para que el botón de
 * actualizar salga a la vez que el aviso (al instalar, el móvil vuelve a mirarlo todo).
 */
function newVersion(d) {
  const u = d.data.state?.update || {};
  if (u.status === 'available') return u.available || {};
  const found = updateJob(d)?.found;
  return found ? { versionName: found } : null;
}

const CHECK_MIN_MS = 1500;
const JOB_SLOW_MS = 40000;          // sin respuesta: el móvil no tiene conexión
const JOB_INSTALL_SLOW_MS = 3 * 60000;
const JOB_DONE_MS = 10 * 60000;     // lo que se queda a la vista el resultado

/**
 * Cómo va la búsqueda o la actualización de un móvil, para que siempre haya algo escrito desde
 * que se pulsa el botón hasta que acaba: junta lo que se ha pedido desde aquí (S.jobs) con lo que
 * va contando el móvil (state.update). null = no hay nada en marcha ni un resultado reciente.
 * kind: run (en marcha), slow (tarda), ok, bad.
 */
function updateJob(d) {
  const key = aliasKey(d.pid, d.id);
  const j = S.jobs[key];
  const s = d.data.state || {};
  const u = s.update || {};
  const now = Date.now();
  const v = u.available?.versionName || j?.target || '';
  // Un resultado viejo, o que ya no vale porque el móvil ha empezado otra descarga.
  const working = u.status === 'downloading' || u.status === 'installing';
  const updated = j?.type === 'install' && j.end?.kind === 'ok';
  if (j?.end && (now - j.endAt > JOB_DONE_MS || (working && !updated))) { delete S.jobs[key]; return updateJob(d); }
  // El móvil ya ha publicado la versión encontrada: lo cuenta su propio aviso.
  if (j?.end?.found && u.status === 'available') { delete S.jobs[key]; return null; }
  if (j?.end) return j.end;
  const finish = end => { j.end = end; j.endAt = now; return end; };

  if (j?.type === 'install' && j.from && s.appVersion && s.appVersion !== j.from) {
    return finish({ kind: 'ok', text: tr`Actualizado ✓ Ya tiene la versión ${s.appVersion}.` });
  }
  if (working) {
    if (j) { j.seen = true; if (u.status === 'installing') j.installAt ||= now; }
    const seen = s.lastSeen?.toDate?.()?.getTime() || now;
    if (u.status === 'installing') {
      return now - (j?.installAt || seen) > JOB_INSTALL_SLOW_MS
        ? { kind: 'slow', text: tr`La instalación tarda más de lo normal. Mira si el móvil está encendido y tiene conexión.` }
        : { kind: 'run', step: 3, text: tr`Instalando… LlamaditApp se cerrará y volverá a abrirse sola en unos segundos.` };
    }
    const percent = u.progress ?? 0;
    return percent >= 100
      ? { kind: 'run', step: 3, percent, text: tr`Descargada. Se instalará ahora o, si hay una llamada, cuando cuelgue.` }
      : { kind: 'run', step: 2, percent, text: tr`Descargando la ${v}… ${percent} %` };
  }
  if (!j) return null;
  // Un error de un intento anterior puede seguir unos segundos en el estado del móvil.
  if (j.type === 'install' && u.status === 'error' && (j.seen || (j.accepted && now - j.accepted > 8000))) {
    return finish({ kind: 'bad', text: tr`No se ha podido actualizar: ${u.error || ''}`, retry: 'install' });
  }
  if (!j.accepted && now - j.at > JOB_SLOW_MS) {
    return { kind: 'slow', text: tr`El móvil no responde ahora. Se hará en cuanto tenga conexión.` };
  }
  if (j.type === 'check') return { kind: 'run', text: tr`Buscando una versión nueva…` };
  return j.accepted
    ? { kind: 'run', step: 2, text: tr`El móvil está empezando la descarga…` }
    : { kind: 'run', step: 1, text: tr`Avisando al móvil…` };
}

const updateBusy = d => ['run', 'slow'].includes(updateJob(d)?.kind);

/** Recuadro con el progreso (portada, ficha del móvil y página de actualizaciones). */
function updateBox(d) {
  const job = updateJob(d);
  if (!job) return '';
  const key = esc(aliasKey(d.pid, d.id));
  const live = job.kind === 'run';
  return `<div class="upd-box ${job.kind}" role="status">
    <p>${live ? '<i class="spin"></i>' : ''}<span>${job.step ? `<b>${tr`Paso ${job.step} de 3`}</b> · ` : ''}${esc(job.text)}</span></p>
    ${live && job.percent !== undefined ? `<div class="progress"><i style="width:${job.percent}%"></i></div>` : ''}
    ${job.step ? `<p class="hint">${tr`Puedes salir de aquí: el móvil sigue solo.`}</p>` : ''}
    ${job.retry ? `<button class="btn small" data-upd-retry="${key}">${tr`Volver a probar`}</button>` : ''}
  </div>`;
}

function bindUpdateBox() {
  app.querySelectorAll('[data-upd-retry]').forEach(b => b.onclick = () => {
    const d = allDevices().find(x => aliasKey(x.pid, x.id) === b.dataset.updRetry);
    if (d) startJob(d, 'install');
  });
}

/** Mientras haya algo en marcha se redibuja de vez en cuando (los avisos de "tarda" van por tiempo). */
let jobTimer;
function watchJobs() {
  clearInterval(jobTimer);
  jobTimer = setInterval(() => {
    if (!Object.values(S.jobs).some(j => !j.end)) clearInterval(jobTimer);
    if (['home', 'device', 'update'].includes(S.view.name)) render();
  }, 5000);
}

/** Pide a un móvil que busque ('check') o instale ('install') y sigue cómo va en S.jobs. */
async function startJob(d, type) {
  const key = aliasKey(d.pid, d.id);
  const s = d.data.state || {};
  const job = { type, at: Date.now(), from: s.appVersion, target: newVersion(d)?.versionName };
  S.jobs[key] = job;
  const end = e => { job.end = e; job.endAt = Date.now(); };
  watchJobs();
  render();
  try {
    const r = await sendTo(d.pid, d.id, type === 'check' ? 'checkUpdate' : 'installUpdate', {}, { quiet: true });
    // Que «Buscando…» se llegue a leer aunque el móvil conteste al momento.
    if (type === 'check') await new Promise(ok => setTimeout(ok, Math.max(0, job.at + CHECK_MIN_MS - Date.now())));
    job.accepted = Date.now();
    if (type === 'check') {
      end(r.available ? { kind: 'ok', found: r.available, text: tr`Hay una versión nueva: ${r.available}` } : { kind: 'ok', text: tr`Tiene la última versión.` });
    }
  } catch (e) {
    const why = e.message || e.code || '';
    end(type === 'check' ? { kind: 'bad', text: tr`No se ha podido buscar: ${why}` }
      : { kind: 'bad', text: tr`No se ha podido actualizar: ${why}`, retry: 'install' });
  }
  if (S.jobs[key] === job) render();
  return job.end;
}

/** Busca en uno o varios móviles, con un aviso fijo abajo hasta que hay respuesta. */
async function searchUpdates(list) {
  if (!list.length) return;
  toast(tr`Buscando una versión nueva…`, 0);
  const late = new Promise(ok => setTimeout(ok, JOB_SLOW_MS, null));
  const ends = await Promise.all(list.map(d => Promise.race([startJob(d, 'check'), late])));
  const found = ends.find(e => e?.found);
  const bad = ends.find(e => e?.kind === 'bad');
  toast(found ? found.text : bad ? bad.text
    : ends.includes(null) ? tr`El móvil no responde ahora. Se hará en cuanto tenga conexión.`
      : tr`Tiene la última versión.`, 5000);
}

/** Versión nueva de esta app del cuidador (la sabe la parte nativa), o null. */
function appUpdate() {
  try {
    const info = window.LlamaditApp?.appUpdateInfo?.();
    return info ? JSON.parse(info) : null;
  } catch (e) { return null; }
}

/**
 * Portada: resumen de todos los móviles que cuida (de todas las familias), con lo que
 * necesita atención arriba, y desde aquí se abren, se añaden, se quitan y se actualizan.
 */
function viewHome() {
  const devices = allDevices();
  const families = projects.length;
  const withAlerts = devices.map(d => ({ d, alerts: deviceAlerts(d, P[d.pid].last[d.id]) }));
  // Primero los que tienen algo grave, luego los que tienen algo que mirar, luego por nombre.
  // Las actualizaciones no cuentan: la lista no puede cambiar de orden mientras se buscan o se instalan.
  const rank = a => a.alerts.some(x => x[1] === 'bad') ? 0 : a.alerts.some(x => x[2] !== 'update') ? 1 : 2;
  withAlerts.sort((a, b) => rank(a) - rank(b) || deviceName(a.d).localeCompare(deviceName(b.d)));
  const attention = withAlerts.filter(a => a.alerts.length).length;
  const loading = projects.some(c => !P[c.projectId].loaded && !P[c.projectId].error);
  const upd = updatable();
  const own = appUpdate();
  const checking = devices.some(d => S.jobs[aliasKey(d.pid, d.id)]?.type === 'check' && updateJob(d)?.kind === 'run');

  const card = ({ d, alerts }) => {
    const s = d.data.state || {};
    const seen = s.lastSeen?.toDate?.();
    const online = seen && Date.now() - seen.getTime() < 45 * 60000;
    const b = s.battery;
    const name = deviceName(d);
    const hue = [...d.id].reduce((h, c) => (h * 31 + c.charCodeAt(0)) % 360, 0);
    const photo = `<span class="av" style="background:hsl(${hue} 45% 42%)">${esc(name.trim().charAt(0).toUpperCase() || '?')}</span>`;
    return `<div class="dev-card ${S.editList ? 'editing' : ''} ${alerts.some(x => x[1] === 'bad') ? 'lvl-bad' : alerts.length ? 'lvl-warn' : ''}">
      <button class="dev-main" data-dev="${esc(d.pid)}/${esc(d.id)}">
        ${photo}
        <span class="dev-text">
          <span class="dev-name">${esc(deviceName(d))}</span>
          <span class="dev-sub"><span class="dot" style="background:${online ? '#2E7D32' : '#F9A825'}"></span>${online ? tr`Conectado` : tr`Visto ${esc(ago(seen))}`}${b ? ` · 🔋 ${b.percent} %${b.charging ? ' ⚡' : ''}` : ''}</span>
          ${aliasOf(d) && s.name && s.name !== aliasOf(d) ? `<span class="dev-fam">${tr`En el móvil: ${esc(s.name)}`}</span>` : ''}
          ${families > 1 ? `<span class="dev-fam">${tr`Familia: ${esc(projectName(d.pid))}`}</span>` : ''}
          ${alerts.length ? alerts.map(([t, k]) => `<span class="dev-alert ${k}">${esc(t)}</span>`).join('') : updateJob(d) ? '' : `<span class="dev-ok">${tr`Todo bien`}</span>`}
        </span>${S.editList ? '' : svg('chev', 'class="chev"')}
      </button>
      ${updateBox(d)}
      ${S.editList ? `<div class="row2 dev-edit">
        <button class="btn small" data-ren="${esc(d.pid)}/${esc(d.id)}">${tr`Cambiar el nombre`}</button>
        <button class="btn danger small" data-del="${esc(d.pid)}/${esc(d.id)}">${tr`Quitar`}</button>
      </div>` : ''}
    </div>`;
  };

  app.innerHTML = `${top(tr`Mis móviles`)}
    ${own ? `<div class="card">
      <p class="warn">${tr`Hay una versión nueva de esta app del cuidador: ${esc(own.versionName)}`}</p>
      ${own.notes ? `<p class="hint">${esc(own.notes)}</p>` : ''}
      <button class="btn green" id="ownupd">${tr`Actualizar esta app`}</button>
    </div>` : ''}
    ${devices.length ? `<div class="summary">
        <div><b>${devices.length}</b><span>${devices.length === 1 ? tr`móvil` : tr`móviles`}</span></div>
        <div class="${attention ? 'att' : ''}"><b>${attention}</b><span>${tr`con avisos`}</span></div>
        <div class="${upd.length ? 'att' : ''}"><b>${upd.length}</b><span>${tr`por actualizar`}</span></div>
      </div>` : ''}
    ${upd.length ? `<div class="card">
      <p class="warn">${upd.length === 1 ? tr`El móvil de ${esc(deviceName(upd[0]))} tiene una versión nueva de LlamaditApp.` : tr`${upd.length} móviles tienen una versión nueva de LlamaditApp.`}</p>
      <button class="btn green" id="updall">${upd.length === 1 ? tr`Actualizarlo` : tr`Actualizar los ${upd.length}`}</button>
    </div>` : ''}
    ${devices.length ? withAlerts.map(card).join('')
      : `<div class="card"><p class="hint">${loading ? tr`Conectando…` : tr`Todavía no has vinculado ningún móvil.`}</p></div>`}
    <button class="btn primary" id="link">${svg('plus', 'class="ico"')}${tr`Añadir un móvil`}</button>
    ${devices.length ? `<div class="row2">
      <button class="btn" id="edit">${S.editList ? tr`Terminar` : tr`Editar la lista`}</button>
      <button class="btn" id="checkall" ${checking ? 'disabled' : ''}>${checking ? '<i class="spin"></i>' + tr`Buscando…` : tr`Buscar actualizaciones`}</button>
    </div>` : ''}
    ${canAlert() ? (([sub, warn]) => `<button class="section-row" data-go="alerts">
      <span class="icon" style="background:#EF6C00">${svg('bell')}</span>
      <span class="text"><span class="title">${tr`Notificaciones`}</span><span class="sub ${warn ? 'warn' : ''}">${esc(sub)}</span></span>${svg('chev', 'class="chev"')}
    </button>`)(alertsSummary()) : ''}
    <div class="label">${families === 1 ? tr`Familia (proyecto de Firebase)` : tr`Familias (proyectos de Firebase)`}</div>
    ${projects.map(c => {
      const p = P[c.projectId];
      const n = p.devices.length;
      return `<div class="card fam">
        <div class="fam-head"><b>${esc(c.projectId)}</b><span class="hint">${p.error ? '' : !p.loaded ? tr`Conectando…` : n === 1 ? tr`1 móvil` : tr`${n} móviles`}</span></div>
        ${p.error ? `<p class="warn">${tr`No se puede conectar: ${esc(p.error)}. Comprueba el acceso anónimo y los datos del proyecto (<a href="${GUIDE_URL}" target="_blank" rel="noopener">guía</a>).`}</p>` : ''}
        <div class="row2">
          <button class="btn" data-share="${esc(c.projectId)}">${tr`Invitar a otro cuidador`}</button>
          <button class="btn" data-forget="${esc(c.projectId)}">${tr`Quitar`}</button>
        </div>
      </div>`;
    }).join('')}
    <button class="btn" id="addfam">${tr`Añadir otra familia`}</button>
    ${window.LlamaditApp?.appVersion ? `<p class="hint center">${tr`App del cuidador`} ${esc(window.LlamaditApp.appVersion())} · <a href="#" id="owncheck">${tr`buscar actualizaciones`}</a></p>` : ''}
    <label class="field lang">${svg('globe', 'class="ico"')}<select id="lang" aria-label="${tr`Idioma`}">${Object.entries(LANGS).map(([k, n]) => `<option value="${k}" ${k === LANG ? 'selected' : ''}>${n}</option>`).join('')}</select></label>`;

  bind();
  app.querySelectorAll('[data-dev]').forEach(b => b.onclick = () => {
    const [pid, id] = b.dataset.dev.split('/');
    S.editList = false;
    openDevice(pid, id);
    render(true);
    scrollTo(0, 0);
  });
  app.querySelectorAll('[data-del]').forEach(b => b.onclick = () => removeDevice(...b.dataset.del.split('/')));
  app.querySelectorAll('[data-ren]').forEach(b => b.onclick = () => renameDevice(...b.dataset.ren.split('/')));
  app.querySelectorAll('[data-share]').forEach(b => b.onclick = () => go({ name: 'share', form: true, pid: b.dataset.share }));
  app.querySelectorAll('[data-forget]').forEach(b => b.onclick = () => forgetProject(b.dataset.forget));
  $('#lang').onchange = e => setLang(e.target.value);
  $('#link').onclick = () => go({ name: 'link', form: true, pid: projects.length === 1 ? projects[0].projectId : null });
  $('#addfam').onclick = () => { S.view = { name: 'setup' }; viewSetup(); };
  $('#edit')?.addEventListener('click', () => { S.editList = !S.editList; render(true); });
  bindUpdateBox();
  $('#updall')?.addEventListener('click', updateAll);
  $('#checkall')?.addEventListener('click', checkAll);
  $('#ownupd')?.addEventListener('click', () => window.LlamaditApp.installAppUpdate());
  $('#owncheck')?.addEventListener('click', e => { e.preventDefault(); window.LlamaditApp.checkAppUpdate(); });
}

/** Deja de cuidar un móvil (se quita de la lista; para volver, vincularlo otra vez). */
async function removeDevice(pid, id) {
  const p = P[pid];
  const d = p?.devices.find(x => x.id === id);
  if (!d || !confirm(tr`¿Quitar el móvil de ${deviceName(d)} de tu lista? Dejarás de gestionarlo; para volver habrá que vincularlo otra vez con un código QR. El móvil sigue funcionando igual.`)) return;
  try {
    await updateDoc(doc(p.db, 'devices', id), { caregivers: arrayRemove(p.uid), ['caregiverNames.' + p.uid]: deleteField() });
    if (S.cur?.pid === pid && S.cur?.id === id) closeDevice();
    forgetLocations(pid, id);
    toast(tr`Móvil quitado de tu lista`);
  } catch (e) {
    toast(tr`No se ha podido quitar: ${e.code || e.message}`, 6000);
  }
}

/** Instala la versión nueva en todos los móviles que la tienen esperando. */
function updateAll() {
  const list = updatable();
  if (!list.length) return;
  const names = list.map(deviceName).join(', ');
  if (!confirm(tr`¿Actualizar LlamaditApp en estos móviles: ${names}? Se cerrará un momento y volverá a abrirse sola. Si alguno está en una llamada, esperará a que cuelgue.`)) return;
  list.forEach(d => startJob(d, 'install'));
}

/** Pide a todos los móviles que miren ahora si hay una versión nueva (el resultado, en cada tarjeta). */
function checkAll() {
  searchUpdates(allDevices().filter(d => updateJob(d)?.kind !== 'run'));
}

/** Cambiar de móvil sin volver a la portada (solo si cuida más de uno). */
function deviceSwitcher() {
  const devices = allDevices();
  if (devices.length < 2) return '';
  return `<div class="switcher">${devices.map(d => {
    const on = S.cur?.pid === d.pid && S.cur?.id === d.id;
    const alerts = deviceAlerts(d, P[d.pid].last[d.id]);
    const k = alerts.some(x => x[1] === 'bad') ? 'lvl-bad' : alerts.length ? 'lvl-warn' : '';
    return `<button class="chip ${on ? 'on' : ''} ${k}" data-sw="${esc(d.pid)}/${esc(d.id)}">${esc(deviceName(d))}</button>`;
  }).join('')}</div>`;
}

function bindSwitcher() {
  app.querySelectorAll('[data-sw]').forEach(b => b.onclick = () => {
    const [pid, id] = b.dataset.sw.split('/');
    if (S.cur?.pid === pid && S.cur?.id === id) return;
    openDevice(pid, id);
    render(true);
    scrollTo(0, 0);
  });
}

/** Código QR (SVG) de un texto, con la librería qrcode-generator. */
function qrSvg(text) {
  const qr = qrcode(0, 'M');
  qr.addData(text);
  qr.make();
  return qr.createSvgTag({ cellSize: 6, margin: 4, scalable: true });
}

/** Token aleatorio para la invitación (24 caracteres). */
function randomToken() {
  const abc = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
  return Array.from(crypto.getRandomValues(new Uint8Array(24)), b => abc[b % abc.length]).join('');
}

/**
 * Vincular un móvil: la web crea una invitación (invites/{token}) y enseña un QR con los
 * datos del proyecto y la invitación. El móvil de la persona le hace una foto, se conecta
 * al proyecto y acepta la invitación; entonces aparece en la lista (listenDevices).
 */
function viewLink() {
  const v = S.view;
  v.form = true;
  clearInterval(S.linkTimer);
  const backTo = S.cur ? 'device' : 'home';
  if (!v.pid && projects.length === 1) v.pid = projects[0].projectId;
  const p = P[v.pid];
  app.innerHTML = `${top(tr`Añadir un móvil`, backTo)}
    ${projects.length > 1 ? `<div class="card">
      <p class="hint">${tr`¿De qué familia es el móvil? Los móviles de la misma familia van en su mismo proyecto.`}</p>
      ${projects.map(c => `<label class="radio-row"><input type="radio" name="fam" value="${esc(c.projectId)}" ${c.projectId === v.pid ? 'checked' : ''}>${esc(c.projectId)}</label>`).join('')}
      <button class="btn" id="newfam">${tr`Es de otra familia`}</button>
    </div>` : `<div class="card"><p class="hint">${tr`Se añadirá a la familia <b>${esc(projects[0].projectId)}</b>. Si es de otra familia, <a href="#" id="newfam">añade antes su proyecto</a>.`}</p></div>`}
    <div class="card">
      <label class="field">${tr`Tu nombre (lo verá en el móvil de la persona)`}<input id="me" type="text" maxlength="40" value="${esc(localStorage.getItem('me') || '')}"></label>
      <button class="btn primary" id="go">${tr`Crear el código QR`}</button>
      <p class="warn" id="err" hidden></p>
    </div>
    <div id="qr"></div>`;
  app.querySelector('[data-go]').onclick = () => { clearInterval(S.linkTimer); go({ name: backTo }); };
  app.querySelectorAll('[name=fam]').forEach(r => r.onchange = () => { v.pid = r.value; clearInterval(S.linkTimer); $('#qr').innerHTML = ''; });
  $('#newfam').onclick = e => { e.preventDefault(); clearInterval(S.linkTimer); S.view = { name: 'setup' }; viewSetup(); };
  $('#go').onclick = async () => {
    const p = P[v.pid];
    if (!p) {
      $('#err').textContent = tr`Elige primero de qué familia es el móvil.`;
      $('#err').hidden = false;
      return;
    }
    const pid = p.pid;
    const name = $('#me').value.trim();
    localStorage.setItem('me', name);
    $('#go').disabled = true;
    $('#err').hidden = true;
    const token = randomToken();
    const expires = Date.now() + INVITE_MINUTES * 60000;
    try {
      await setDoc(doc(p.db, 'invites', token), { caregiver: p.uid, name, expires: Timestamp.fromMillis(expires) });
    } catch (e) {
      $('#err').textContent = tr`No se ha podido crear el código: ${e.code || e.message}. Comprueba la conexión y las reglas del proyecto (guía).`;
      $('#err').hidden = false;
      $('#go').disabled = false;
      return;
    }
    const payload = 'LLAMADITAPP:' + JSON.stringify({ p: p.config.projectId, k: p.config.apiKey, a: p.config.appId, i: token });
    $('#qr').innerHTML = `<div class="card qr-card">
        <div class="qr">${qrSvg(payload)}</div>
        <p class="hint" id="left"></p>
        <p class="hint">${tr`En el móvil de la persona: mantén pulsado el reloj 5 segundos, escribe el PIN, entra en <b>Gestión a distancia</b> y pulsa <b>Leer el código QR</b> (o <b>Hacer una foto al código QR</b>, si su LlamaditApp es anterior a la 1.13). Enfoca este código.`}</p>
        <p class="hint">${tr`Si no estás junto a ella, haz una captura de esta pantalla, mándala al móvil de la persona y allí usa <b>Elegir una foto del código QR</b>.`}</p>
      </div>`;
    $('#go').textContent = tr`Crear otro código`;
    $('#go').disabled = false;
    let polls = 0;
    const tick = () => {
      // Cada 3 s: si el móvil ya ha usado la invitación, se vuelve a pedir la lista de móviles
      // (la escucha puede haberse dormido, por ejemplo con la app en segundo plano).
      if (++polls % 3 === 0) {
        getDoc(doc(p.db, 'invites', token)).then(d => { if (!d.exists() && S.view.name === 'link' && v.pid === pid) listenDevices(p); }).catch(() => {});
      }
      const s = Math.max(0, Math.round((expires - Date.now()) / 1000));
      const left = $('#left');
      if (!left) return clearInterval(S.linkTimer);
      left.textContent = s ? tr`Vale ${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')} más.` : tr`Este código ha caducado. Crea otro.`;
      if (!s) {
        clearInterval(S.linkTimer);
        $('#qr .qr')?.classList.add('expired');
      }
    };
    clearInterval(S.linkTimer);
    S.linkTimer = setInterval(tick, 1000);
    tick();
  };
}

/** Invitar a otro cuidador: enlace (y su QR) con los datos del proyecto de la familia. */
function viewShare() {
  S.view.form = true;
  // Con la web publicada, un enlace que basta con abrir (y su QR). En la app del cuidador y en
  // la web local la dirección no le sirve a nadie más: se comparte un texto para pegar.
  const published = !window.LlamaditApp && !/^(localhost|127\.|\[::1\])/.test(location.hostname);
  const p = P[S.view.pid || S.cur?.pid] || P[projects[0].projectId];
  const link = inviteLink(p.config);
  const code = link.slice(link.indexOf('proyecto='));
  const message = published ? link
    : tr`Invitación a la gestión a distancia de LlamaditApp. Pega este texto en «Datos del proyecto» de la app o la web del cuidador:` + '\n' + code;
  app.innerHTML = `${top(tr`Invitar a otro cuidador`, S.view.back || 'home')}
    ${projects.length > 1 ? `<div class="card"><p class="hint">${tr`Familia: <b>${esc(p.pid)}</b>`}</p></div>` : ''}
    <div class="card">
      <p class="hint">${published
        ? `${tr`Manda este enlace a la otra persona que cuida (por WhatsApp, por correo…) o que escanee el código con la cámara de su móvil. Si usa la app del cuidador o la web en su ordenador, lo pega en <b>Datos del proyecto</b>.`}`
        : `${tr`Manda la invitación a la otra persona que cuida (por WhatsApp, por correo…). La primera vez que abra la app o la web del cuidador, la pega en <b>Datos del proyecto</b>.`}`}</p>
      <p class="hint">${tr`Después tiene que vincular el móvil de la persona con su propio código QR.`}</p>
      ${published ? `<div class="qr">${qrSvg(link)}</div>` : ''}
      <button class="btn primary" id="sharebtn">${tr`Compartir la invitación`}</button>
      <button class="btn" id="copy">${tr`Copiar la invitación`}</button>
      <p class="warn">${tr`Quien tenga la invitación puede conectarse al proyecto, pero no ve ningún móvil hasta que lo vincule con el móvil de la persona delante (o con la foto de su código).`}</p>
    </div>`;
  bind();
  $('#sharebtn').hidden = !navigator.share && !window.LlamaditApp;
  $('#sharebtn').onclick = () => window.LlamaditApp
    ? window.LlamaditApp.share(message)
    : navigator.share(published ? { title: tr`LlamaditApp · Cuidador`, url: link } : { text: message }).catch(() => {});
  $('#copy').onclick = () => navigator.clipboard.writeText(message).then(() => toast(tr`Invitación copiada ✓`), () => prompt(tr`Copia la invitación:`, message));
}

function viewDevice() {
  const s = st();
  const b = s.battery;
  const seen = s.lastSeen?.toDate?.();
  const online = seen && Date.now() - seen.getTime() < 45 * 60000;
  // Lo que se acaba de pedir manda hasta que el móvil lo confirma.
  const ringing = S.ringWanted ?? !!s.ringing;
  const paused = s.kiosk === 'paused' || s.kiosk === 'session';
  const kiosk = { locked: tr`Modo quiosco activo`, paused: tr`Modo quiosco en pausa`, session: tr`El cuidador está configurando`, off: tr`Sin modo quiosco` }[s.kiosk] || '';
  const people = s.people || [];
  const sosPerson = people.find(p => p.sos);
  const nophoto = people.filter(p => !p.photo).length;
  const visible = item => (s.homeLayout || '').split(',').some(e => e.startsWith(item + ':') && e.endsWith(':1'));
  const pillsLow = s.pills?.enabled && (s.pills.doses || []).some(d => d.low);
  const rows = [
    ['week', 'week', '#5E35B1', tr`Resumen semanal`, tr`Pastillas, llamadas perdidas y batería`, false],
    ['people', 'people', '#2E7D32', tr`Personas`, people.length ? (people.length === 1 ? tr`1 persona` : tr`${people.length} personas`) + (nophoto ? ' · ' + tr`${nophoto} sin foto` : '') : tr`Ninguna`, !people.length || nophoto],
    ['sos', 'sos', '#C62828', tr`Emergencia (SOS)`, sosPerson ? tr`Llama a ${sosPerson.name}` : tr`Sin contacto`, !sosPerson],
    ['screen', 'grid', '#1565C0', tr`Pantalla principal`, tr`${(s.homeLayout || '').split(',').filter(e => e.endsWith(':1') && !/^(CLOCK|BATTERY)/.test(e)).length} botones`, false],
    ['locate', 'pin', '#00796B', tr`Ubicación por SMS`, tr`${people.filter(p => p.locate).length} personas pueden pedirla`, false],
    ['house', 'house', '#795548', tr`Volver a casa`, !visible('GO_HOME') ? tr`Desactivado` : s.goHome?.hasHouse ? (s.goHome.address || tr`Casa marcada`) : tr`Falta marcar la casa`, visible('GO_HOME') && !s.goHome?.hasHouse],
    ['exercises', 'puzzle', '#AD1457', tr`Ejercicios`, !visible('EXERCISES') ? tr`Desactivados` : tr`${(s.exercises || []).filter(e => e.enabled).length} de 8 activos`, false],
    ['radio', 'radio', '#3949AB', tr`Radio`, !visible('RADIO') ? tr`Desactivada` : tr`${s.radio?.stations?.length || 0} emisoras`, false],
    ['battery', 'battery', '#EF6C00', tr`Batería baja`, s.lowBattery?.on ? tr`Aviso al ${s.lowBattery.percent} %` : tr`Desactivado`, false],
    (() => {
      const w = pillWeek(s.pills);
      const missed = s.pills?.enabled ? w.total - w.taken : 0;
      return ['pills', 'pill', '#00897B', tr`Pastillas`, missed > 0 ? tr`${missed} sin tomar en 7 días` : pillsLow ? tr`Quedan pocas pastillas`
        : s.pills?.enabled && s.pills.doses?.length ? (n => s.pills.doses.some(d => (d.days ?? 127) !== 127) ? tr`Hoy: ${new Set(s.pills.doses.filter(d => dayOn(d.days, new Date())).map(d => d.minutes)).size}`
            : n === 1 ? tr`1 toma al día` : tr`${n} tomas al día`)(new Set(s.pills.doses.map(d => d.minutes)).size) : tr`Desactivadas`, missed > 0 || pillsLow];
    })(),
    ['news', 'news', '#4E5B65', tr`Periódicos`, visible('NEWS') ? tr`${(s.news || []).length} periódicos` : tr`Desactivados`, false],
    ['connection', 'wifi', '#455A64', tr`Conexión`, s.wifi ? tr`Wi-Fi y datos móviles` : tr`Solo datos móviles`, false],
    ['update', 'download', '#0277BD', tr`Actualizaciones`, ...updateSummary(s)],
    ...(s.backup ? [['backup', 'backup', '#5D4037', tr`Copia de seguridad`, s.backup.at ? tr`Última: ${when(new Date(s.backup.at))}` : tr`Aún no hay ninguna copia`, false]] : []),
    ['settings', 'link', '#6A1B9A', tr`Vinculación`, (S.device.caregivers || []).length === 1 ? tr`1 cuidador` : tr`${(S.device.caregivers || []).length} cuidadores`, false]
  ];
  const events = S.events.map(e => {
    const f = EVENTS[e.type];
    return f ? `<div class="event ${e.type === 'sos' ? 'sos' : ''}"><span class="when">${esc(when(e.at?.toDate?.()))}</span><span class="what">${esc(f(e))}</span></div>` : '';
  }).join('');
  const box = updateBox(curDevice());
  const fresh = newVersion(curDevice());
  app.innerHTML = `${top(deviceName(curDevice()), 'home')}
    ${deviceSwitcher()}
    <div class="status">
      <div class="row">
        <span><span class="dot" style="background:${online ? '#69F0AE' : '#FFD54F'}"></span>${online ? tr`Conectado` : tr`Sin conexión`} · ${ago(seen)}</span>
        ${b ? `<span>🔋 ${b.percent} % ${b.charging ? tr`(cargando)` : ''}</span>` : ''}
      </div>
      <div class="sub">${esc(kiosk)}${s.appVersion ? ' · LlamaditApp ' + esc(s.appVersion) : ''}</div>
    </div>
    ${paused ? `<div class="card">
      <p class="warn">${tr`Con el modo quiosco en pausa, el móvil no tiene el botón SOS a la vista.`}</p>
      <button class="btn green" id="kioskon">${tr`Activar el modo quiosco`}</button>
    </div>` : ''}
    ${box ? `<div class="card">${box}</div>` : ''}
    ${fresh && !updateBusy(curDevice()) ? `<div class="card">
      <p class="warn">${tr`Hay una versión nueva de LlamaditApp: ${esc(fresh.versionName)}`}</p>
      <button class="btn green" id="updnow">${tr`Actualizar el móvil`}</button>
      <button class="btn" data-go="update">${tr`Ver las novedades`}</button>
    </div>` : ''}
    <div class="big-actions">
      <button class="big locate" id="where">${svg('pin')}${tr`¿Dónde está?`}</button>
      ${ringing
        ? `<button class="big ring stop" id="ring">${svg('bellOff')}${tr`Dejar de sonar`}</button>`
        : `<button class="big ring" id="ring">${svg('bell')}${tr`Hacer sonar`}</button>`}
    </div>
    ${events ? `<div class="label">${tr`Actividad`}</div><div class="card">${events}</div>` : ''}
    <div class="label">${tr`Apartados`}</div>
    ${rows.map(([view, icon, color, title, sub, warn]) => `
      <button class="section-row" data-go="${view}">
        <span class="icon" style="background:${color}">${svg(icon)}</span>
        <span class="text"><span class="title">${esc(title)}</span><span class="sub ${warn ? 'warn' : ''}">${esc(sub)}</span></span>${svg('chev', 'class="chev"')}
      </button>`).join('')}`;
  bind();
  app.querySelector('.top [data-go]').onclick = () => { closeDevice(); go({ name: 'home' }); };
  bindSwitcher();
  markAlertsSeen();
  // Al entrar se pide siempre una posición nueva (la anterior se enseña marcada como antigua).
  $('#where').onclick = () => { go({ name: 'where' }); askWhere(); };
  bindUpdateBox();
  $('#updnow')?.addEventListener('click', installUpdate);
  if (paused) $('#kioskon').onclick = () => {
    if (!confirm(tr`¿Activar el modo quiosco ahora? Si alguien está usando el móvil, se le cerrará lo que tenga abierto.`)) return;
    send('resumeKiosk').then(() => toast(tr`Modo quiosco activado ✓`)).catch(() => {});
  };
  $('#ring').onclick = () => {
    // Se cambia el botón al momento; el móvil confirma con su estado (ringing).
    const want = !ringing;
    S.ringWanted = want;
    clearTimeout(S.ringTimer);
    S.ringTimer = setTimeout(() => { S.ringWanted = null; render(); }, 15000);
    render();
    send(want ? 'ring' : 'stopRing').then(() => toast(want ? tr`Sonando 30 segundos` : tr`Ya no suena`))
      .catch(() => { S.ringWanted = null; render(); });
  };
}

/**
 * La última posición que ha dado cada móvil ("pid/id" → respuesta). Se guarda solo en el móvil
 * del cuidador (localStorage) para seguir viéndola al cerrar y abrir la app; solo la última.
 */
function savedLocations() {
  try { return JSON.parse(localStorage.getItem('locations') || '{}') || {}; } catch (e) { return {}; }
}
const savedLocation = (pid, id) => {
  const r = savedLocations()[`${pid}/${id}`];
  return r?.found && Number.isFinite(r.lat) && Number.isFinite(r.lng) && Number.isFinite(r.time) ? r : null;
};
function saveLocation(pid, id, r) {
  const all = savedLocations();
  all[`${pid}/${id}`] = r;
  try { localStorage.setItem('locations', JSON.stringify(all)); } catch (e) { /* sin sitio: solo en memoria */ }
}
/** Al quitar un móvil (o una familia entera, sin id) no se guarda dónde estaba. */
function forgetLocations(pid, id) {
  const all = savedLocations();
  for (const k of Object.keys(all)) if (id ? k === `${pid}/${id}` : k.startsWith(pid + '/')) delete all[k];
  localStorage.setItem('locations', JSON.stringify(all));
}

const LOCATE_SLOW_MS = 60000;
const OLD_LOCATION_MS = 3 * 60000;

/**
 * Pide la posición al móvil abierto: una sola petición a la vez, aunque la pantalla se redibuje.
 * S.locating = la petición en marcha ({ slow: true } si el móvil tarda en contestar).
 */
async function askWhere() {
  if (S.locating) return;
  const ask = S.locating = { slow: false, error: '' };
  const { pid, id } = S.cur;
  const show = () => { if (S.view.name === 'where') render(true); };
  const timer = setTimeout(() => { ask.slow = true; if (S.locating === ask) show(); }, LOCATE_SLOW_MS);
  S.locateError = '';
  show();
  let r = null, error = '';
  try {
    r = await send('locate', {}, { quiet: true });
  } catch (e) { error = e.message || e.code || 'error'; }
  clearTimeout(timer);
  if (r?.found) saveLocation(pid, id, r);
  if (S.locating !== ask) return; // se ha abierto otro móvil
  S.locating = null;
  S.locateError = error;
  // Si no ha podido, se sigue enseñando la última conocida (marcada como antigua).
  if (r?.found || (r && !S.lastLocate?.found)) S.lastLocate = r;
  show();
}

function viewWhere() {
  const r = S.lastLocate;
  const asking = S.locating;
  const age = r?.found ? Date.now() - r.time : 0;
  const old = r?.found && (r.old || age > OLD_LOCATION_MS);
  const status = asking
    ? `<div class="upd-box ${asking.slow ? 'slow' : 'run'}" role="status"><p><i class="spin"></i><span>${asking.slow
      ? tr`El móvil no responde ahora. La ubicación saldrá aquí en cuanto tenga conexión.`
      : tr`Pidiendo al móvil dónde está ahora… (hasta 1 minuto)`}</span></p></div>`
    : S.locateError ? `<p class="warn">${tr`No se ha podido: ${esc(S.locateError)}`}</p>` : '';
  const map = r?.found
    ? (() => {
      const d = 0.004;
      const bbox = [r.lng - d, r.lat - d * 0.7, r.lng + d, r.lat + d * 0.7].join(',');
      return `${old ? `<div class="upd-box slow"><p><span><b>${tr`Última posición conocida, de ${esc(ago(new Date(r.time)))}`}</b>${asking ? '' : '<br>' + tr`El móvil no ha dado una más nueva: puede que ya no esté ahí.`}</span></p></div>`
        : `<div class="upd-box ok"><p><b>${tr`Está aquí ahora`}</b></p></div>`}
        <iframe class="map" src="https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${r.lat},${r.lng}" title="${tr`Mapa`}"></iframe>
        <p class="hint">${tr`Precisión: unos ${Math.round(r.accuracy || 0)} m`} · ${esc(when(new Date(r.time)))}${r.battery != null ? ' · ' + (r.charging ? tr`Batería ${r.battery} % (cargando)` : tr`Batería ${r.battery} %`) : ''}</p>
        <a class="btn primary" style="display:grid;place-items:center;text-decoration:none" href="https://www.google.com/maps/search/?api=1&query=${r.lat},${r.lng}" target="_blank" rel="noopener">${tr`Abrir en Google Maps`}</a>`;
    })()
    : r && !asking ? `<p class="warn">${tr`El móvil no ha podido saber dónde está ahora mismo (sin GPS ni red). Prueba otra vez en un rato.`}</p>`
      : `<p class="hint">${tr`Se pide la ubicación al móvil en este momento (tarda unos segundos). Nada de seguimiento: solo cuando tú la pides.`}</p>`;
  const html = `${status}${map}
      ${asking ? '' : `<button class="btn green" id="ask">${r ? tr`Volver a pedirla` : tr`Pedir la ubicación`}</button>`}`;
  // Solo se redibuja si cambia algo: si no, el mapa se recargaría con cada dato del móvil.
  if (S.whereHtml === html && $('#where-card')) return;
  S.whereHtml = html;
  app.innerHTML = `${top(tr`¿Dónde está?`, 'device')}<div class="card" id="where-card">${html}</div>`;
  bind();
  $('#ask')?.addEventListener('click', askWhere);
}

function personPhoto(p, cls = 'ph') {
  const src = S.photos[String(p.id)];
  return src ? `<img class="${cls}" src="${src}" alt="">` : `<span class="${cls}">${svg('person')}</span>`;
}

function tags(p) {
  return `<div class="tags">${p.sos ? '<span class="tag sos">SOS</span>' : ''}${p.whatsapp ? `<span class="tag video">${tr`Vídeo`}</span>` : ''}${p.locate ? `<span class="tag loc">${tr`Ubicación`}</span>` : ''}${!p.photo ? `<span class="tag nophoto">${tr`Sin foto`}</span>` : ''}</div>`;
}

function viewPeople() {
  const people = st().people || [];
  app.innerHTML = `${top(tr`Personas`, 'device')}
    <p class="hint" style="margin:0 4px 10px">${tr`Las personas que salen en Llamar y en Videollamada, en este orden. Toca una para cambiarla.`}</p>
    ${people.map((p, i) => `
      <div class="card"><div class="person">
        <div class="move">
          <button class="mini" data-move="${i}" data-dir="-1" ${i === 0 ? 'disabled' : ''} aria-label="${tr`Subir`}">${svg('up')}</button>
          <button class="mini" data-move="${i}" data-dir="1" ${i === people.length - 1 ? 'disabled' : ''} aria-label="${tr`Bajar`}">${svg('down')}</button>
        </div>
        ${personPhoto(p)}
        <button class="info" data-person="${p.id}" style="border:0;background:none;text-align:left;cursor:pointer;color:inherit;padding:0">
          <div class="nm">${esc(p.name)}</div><div class="tel">${esc(p.phone)}</div>${tags(p)}
        </button>${svg('chev', 'class="chev"')}
      </div></div>`).join('') || `<div class="card"><p class="hint">${tr`Todavía no hay nadie.`}</p></div>`}
    <button class="btn primary" id="add">${tr`Añadir persona`}</button>`;
  bind();
  app.querySelectorAll('[data-person]').forEach(b => b.onclick = () => go({ name: 'person', id: Number(b.dataset.person) }));
  app.querySelectorAll('[data-move]').forEach(b => b.onclick = () => {
    const i = Number(b.dataset.move), j = i + Number(b.dataset.dir);
    const ids = people.map(p => p.id);
    [ids[i], ids[j]] = [ids[j], ids[i]];
    send('reorder', { ids }).catch(() => {});
  });
  $('#add').onclick = () => go({ name: 'personForm', form: true });
}

function viewPerson() {
  const p = (st().people || []).find(x => x.id === S.view.id);
  // Recién creada, el móvil aún no ha publicado la lista nueva: se dibuja al llegar.
  if (!p) {
    app.innerHTML = `${top('', 'people')}<p class="loading">${tr`Cargando…`}</p>`;
    bind();
    return;
  }
  app.innerHTML = `${top(p.name, 'people')}
    <div class="card">
      <div class="person-big">${personPhoto(p)}<div><div style="font-size:22px;font-weight:900">${esc(p.name)}</div><div class="tel">${esc(p.phone)}</div>${tags(p)}</div></div>
      <button class="btn" id="edit">${tr`Cambiar foto, nombre o teléfono`}</button>
    </div>
    <div class="label">${tr`Qué puede hacer`}</div>
    <div class="card">
      ${switchRow('sos', tr`Contacto de emergencia (SOS)`, p.sos)}
      <p class="hint">${tr`El botón SOS le llama y le envía avisos por SMS. Solo puede haber uno.`}</p>
      ${switchRow('wa', tr`Tiene WhatsApp (videollamada)`, p.whatsapp)}
      ${switchRow('loc', tr`Puede pedir la ubicación por SMS`, p.locate)}
    </div>
    <button class="btn danger" id="remove">${tr`Quitar de la lista`}</button>`;
  bind();
  $('#edit').onclick = () => go({ name: 'personForm', id: p.id, form: true });
  $('#sos').onchange = e => { if (e.target.checked) send('setSos', { id: p.id }).catch(() => {}); else e.target.checked = true; };
  $('#wa').onchange = e => send('setWhatsApp', { id: p.id, on: e.target.checked }).catch(() => {});
  $('#loc').onchange = e => send('setLocate', { id: p.id, on: e.target.checked }).catch(() => {});
  $('#remove').onclick = () => {
    if (confirm(tr`¿Quitar a ${p.name} de la lista? Seguirá en la agenda del móvil.`)) {
      send('removePerson', { id: p.id }).then(() => go({ name: 'people' })).catch(() => {});
    }
  };
}

function viewPersonForm() {
  const p = S.view.id != null ? (st().people || []).find(x => x.id === S.view.id) : null;
  const accounts = st().googleAccounts || [];
  let photo = null;
  let removePhoto = false;
  app.innerHTML = `${top(p ? tr`Cambiar datos` : tr`Nueva persona`, p ? '' : 'people')}
    <div class="card">
      <div class="photo-pick">
        <span id="ph">${p ? personPhoto(p) : `<span class="ph">${svg('person')}</span>`}</span>
        <div class="btns">
          <span class="btn file-btn" style="display:grid;place-items:center">${tr`Elegir una foto`}<input type="file" accept="image/*" id="file"></span>
          ${p && p.photo ? `<button class="btn" id="nophoto">${tr`Quitar la foto`}</button>` : ''}
        </div>
      </div>
      <p class="hint">${tr`Una foto de la cara, de cerca y con luz: es lo que verá para reconocer a la persona.`}</p>
    </div>
    <div class="card">
      <label class="field">${tr`Nombre`}<input id="name" type="text" maxlength="60" value="${esc(p?.name || '')}"></label>
      <label class="field">${tr`Teléfono`}<input id="phone" type="tel" value="${esc(p?.phone || '')}"></label>
      <p class="hint">${tr`Con el prefijo si es de otro país (+351…).`}</p>
    </div>
    ${p ? '' : `<div class="card">${switchRow('wa', tr`Tiene WhatsApp (videollamada)`, false)}</div>
      ${accounts.length ? `<div class="label">${tr`Dónde se guarda`}</div><div class="card">
        ${[...accounts, ''].map((a, i) => `<label class="radio-row"><input type="radio" name="acc" value="${esc(a)}" ${i === 0 ? 'checked' : ''}><span>${esc(a || tr`Solo en ese móvil`)}</span></label>`).join('')}
      </div>` : ''}`}
    <p class="warn" id="err" hidden></p>
    <button class="btn green" id="save">${tr`Guardar`}</button>`;
  bind();
  if (p) app.querySelector('.top .nav')?.remove();
  const back = () => go(p ? { name: 'person', id: p.id } : { name: 'people' });
  if (p) $('.top').insertAdjacentHTML('afterbegin', `<button class="nav" id="bk" aria-label="${tr`Atrás`}">${svg('back')}</button>`), $('#bk').onclick = back;
  $('#file').onchange = async e => {
    const f = e.target.files[0];
    if (!f) return;
    photo = await resizePhoto(f);
    removePhoto = false;
    $('#ph').innerHTML = `<img class="ph" src="${photo}" alt="">`;
  };
  $('#nophoto') && ($('#nophoto').onclick = () => {
    removePhoto = true;
    photo = null;
    $('#ph').innerHTML = `<span class="ph">${svg('person')}</span>`;
  });
  $('#save').onclick = async () => {
    const name = $('#name').value.trim();
    const phone = $('#phone').value.trim();
    const err = $('#err');
    err.hidden = true;
    if (!name) { err.textContent = tr`Escribe el nombre.`; err.hidden = false; return; }
    if ((phone.match(/\d/g) || []).length < 3) { err.textContent = tr`Escribe un teléfono válido.`; err.hidden = false; return; }
    $('#save').disabled = true;
    try {
      if (p) {
        const args = { id: p.id, name, phone };
        if (photo) args.photo = photo;
        if (removePhoto) args.removePhoto = true;
        await send('updatePerson', args, { timeout: 30000 });
        back();
      } else {
        const args = { name, phone, whatsapp: $('#wa').checked };
        if (photo) args.photo = photo;
        const acc = app.querySelector('input[name=acc]:checked');
        if (acc) args.account = acc.value || null;
        const r = await send('addPerson', args, { timeout: 30000 });
        go({ name: 'person', id: r.id });
      }
    } catch (e) {
      $('#save').disabled = false;
    }
  };
}

function viewSos() {
  const s = st();
  const people = s.people || [];
  app.innerHTML = `${top(tr`Emergencia (SOS)`, 'device')}
    <div class="label">${tr`A quién llama`}</div>
    <div class="card">
      ${people.map(p => `<label class="radio-row"><input type="radio" name="sos" value="${p.id}" ${p.sos ? 'checked' : ''}><span>${esc(p.name)} · <span class="tel">${esc(p.phone)}</span></span></label>`).join('') || `<p class="hint">${tr`Primero añade personas.`}</p>`}
      <p class="hint">${tr`Mantener pulsado el SOS 2 segundos le llama y le envía la ubicación por SMS (y 3 avisos más, cada 10 minutos).`}</p>
    </div>
    <div class="label">${tr`Dibujo del botón`}</div>
    <div class="card"><div class="choice-grid">
      ${Object.entries(SOS_ICONS).map(([k, t]) => `<button class="choice ${s.sosIcon === k ? 'on' : ''}" data-icon="${k}">${esc(t)}</button>`).join('')}
    </div></div>`;
  bind();
  app.querySelectorAll('input[name=sos]').forEach(r => r.onchange = () => send('setSos', { id: Number(r.value) }).catch(() => {}));
  app.querySelectorAll('[data-icon]').forEach(b => b.onclick = () => send('setSosIcon', { value: b.dataset.icon }).catch(() => {}));
}

function parseLayout(text) {
  return (text || '').split(',').filter(Boolean).map(e => {
    const [item, size, vis] = e.split(':');
    return { item, size: size || 'MEDIUM', visible: vis !== '0' };
  });
}
const encodeLayout = l => l.map(e => `${e.item}:${e.size}:${e.visible ? 1 : 0}`).join(',');

/**
 * El diseño que se está viendo: lo último que ha puesto el cuidador y, si no hay nada a medias,
 * lo que dice el móvil. Así la vista previa cambia al momento, sin esperar su respuesta.
 */
function currentLayout() {
  const published = st().homeLayout;
  const draft = S.layoutDraft;
  if (draft && (draft.id !== S.cur.id || draft.text === published || Date.now() > draft.until)) S.layoutDraft = null;
  return parseLayout(S.layoutDraft?.text ?? published);
}

function saveLayout(layout) {
  const draft = S.layoutDraft = { id: S.cur.id, text: encodeLayout(layout), until: Infinity };
  render(true);
  send('setHomeLayout', { layout: draft.text }).then(
    // Hecho: el móvil publica su estado unos segundos después.
    () => { draft.until = Date.now() + 15000; },
    () => { if (S.layoutDraft === draft) { S.layoutDraft = null; render(); } });
}

function viewScreen() {
  const s = st();
  const layout = currentLayout();
  const preview = layout.length ? homePreview({ layout, sosIcon: s.sosIcon, battery: s.battery, locale: LOCALE }) : null;
  app.innerHTML = `${top(tr`Pantalla principal`, 'device')}
    <p class="hint" style="margin:0 4px 10px">${tr`Qué botones se ven, su tamaño y su orden (de arriba abajo). El reloj siempre se ve: es la entrada al panel.`}</p>
    ${preview ? `<div class="card phone-card">
      <button class="phone" id="zoom" aria-label="${tr`Ver en grande`}"><img src="${preview.src}" alt=""></button>
      <div>
        <strong>${tr`Así la verá en su móvil`}</strong>
        ${preview.tight ? `<p class="warn">${tr`No caben bien todos los botones: oculta alguno.`}</p>`
          : `<p class="hint">${tr`Toca la imagen para verla en grande. Puede variar un poco según el móvil.`}</p>`}
      </div>
    </div>
    ${S.view.zoom ? `<button class="phone-big" id="unzoom" aria-label="${tr`Cerrar`}"><img src="${preview.src}" alt=""></button>` : ''}` : ''}
    <div class="card">
      ${layout.map((e, i) => `<div class="home-item${/^(CLOCK|BATTERY)$/.test(e.item) ? '' : ' sized'}">
        <label class="switch"><input type="checkbox" data-vis="${i}" ${e.visible ? 'checked' : ''} ${e.item === 'CLOCK' ? 'disabled' : ''} aria-label="${esc(HOME_ITEMS[e.item] || e.item)}"><i></i></label>
        <span class="nm">${esc(HOME_ITEMS[e.item] || e.item)}</span>
        ${/^(CLOCK|BATTERY)$/.test(e.item) ? '' : `<select data-size="${i}">${Object.entries(SIZES).map(([k, t]) => `<option value="${k}" ${e.size === k ? 'selected' : ''}>${t}</option>`).join('')}</select>`}
        <button class="mini" data-mv="${i}" data-dir="-1" ${i === 0 ? 'disabled' : ''} aria-label="${tr`Subir`}">${svg('up')}</button>
        <button class="mini" data-mv="${i}" data-dir="1" ${i === layout.length - 1 ? 'disabled' : ''} aria-label="${tr`Bajar`}">${svg('down')}</button>
      </div>`).join('')}
    </div>
    <div class="label">${tr`Botón para volver`}</div>
    <div class="card"><div class="choice-grid">
      <button class="choice ${s.backButton === 'HOUSE_TOP' ? 'on' : ''}" data-back="HOUSE_TOP">${tr`Casa arriba`}</button>
      <button class="choice ${s.backButton === 'ARROW_BOTTOM' ? 'on' : ''}" data-back="ARROW_BOTTOM">${tr`Flecha abajo`}</button>
    </div></div>`;
  bind();
  const save = () => saveLayout(layout);
  const zoom = on => { S.view.zoom = on; render(true); };
  $('#zoom')?.addEventListener('click', () => zoom(true));
  $('#unzoom')?.addEventListener('click', () => zoom(false));
  app.querySelectorAll('[data-vis]').forEach(c => c.onchange = () => { layout[c.dataset.vis].visible = c.checked; save(); });
  app.querySelectorAll('[data-size]').forEach(c => c.onchange = () => { layout[c.dataset.size].size = c.value; save(); });
  app.querySelectorAll('[data-mv]').forEach(b => b.onclick = () => {
    const i = Number(b.dataset.mv), j = i + Number(b.dataset.dir);
    [layout[i], layout[j]] = [layout[j], layout[i]];
    save();
  });
  app.querySelectorAll('[data-back]').forEach(b => b.onclick = () => send('setBackButton', { value: b.dataset.back }).catch(() => {}));
}

function viewLocate() {
  const s = st();
  S.view.form = true;
  app.innerHTML = `${top(tr`Ubicación por SMS`, 'device')}
    <div class="card">
      <p class="hint">${tr`Estas personas pueden escribir un SMS con una palabra clave al móvil, que responde con un enlace a su posición. Tú no lo necesitas: usa «¿Dónde está?».`}</p>
      ${(s.people || []).map(p => switchRow('l' + p.id, p.name, p.locate)).join('')}
    </div>
    <div class="label">${tr`Palabras clave`}</div>
    <div class="card">
      <label class="field">${tr`Separadas por comas`}<input id="kw" type="text" value="${esc((s.keywords || []).join(', '))}"></label>
      <button class="btn" id="savekw">${tr`Guardar las palabras`}</button>
      <p class="warn">${tr`Cada respuesta es un SMS: según la tarifa, podrían cobrarse.`}</p>
    </div>`;
  bind();
  (s.people || []).forEach(p => $('#l' + p.id).onchange = e => send('setLocate', { id: p.id, on: e.target.checked }).catch(() => {}));
  $('#savekw').onclick = () => send('setKeywords', { keywords: $('#kw').value.split(',') }).catch(() => {});
}

function viewHouse() {
  const g = st().goHome || {};
  S.view.form = true;
  app.innerHTML = `${top(tr`Volver a casa`, 'device')}
    <div class="card">
      <label class="field">${tr`Dirección de casa`}<input id="addr" type="text" value="${esc(g.address || '')}"></label>
      <button class="btn" id="saveaddr">${tr`Guardar la dirección`}</button>
      ${g.hasHouse ? '' : `<p class="warn">${tr`Todavía no está marcada la casa.`}</p>`}
      ${g.portalPhoto ? '' : `<p class="warn">${tr`Falta la foto del portal: se pone en el propio móvil (Panel → Volver a casa).`}</p>`}
    </div>
    <div class="card">
      ${switchRow('alert', tr`Avisarte por SMS cuando pulse el botón`, g.alert)}
      ${switchRow('upd', tr`Ubicación por SMS cada 10 min durante la ruta`, g.updates)}
      <p class="warn">${tr`Envía SMS al contacto del SOS: según la tarifa, podrían cobrarse.`}</p>
    </div>
    <p class="hint" style="margin:0 4px">${tr`El botón marrón se muestra u oculta en «Pantalla principal».`}</p>`;
  bind();
  $('#saveaddr').onclick = () => send('setHouse', { address: $('#addr').value }).catch(() => {});
  $('#alert').onchange = e => send('setGoHome', { alert: e.target.checked }).catch(() => {});
  $('#upd').onchange = e => send('setGoHome', { updates: e.target.checked }).catch(() => {});
}

function viewExercises() {
  const list = st().exercises || [];
  app.innerHTML = `${top(tr`Ejercicios`, 'device')}
    <p class="hint" style="margin:0 4px 10px">${tr`El nivel sube solo tras 5 partidas seguidas bien hechas y baja tras 3 con fallos. Aquí puedes elegirlo.`}</p>
    ${list.map(e => `<div class="card">
      ${switchRow('e' + e.id, EXERCISES[e.id] || e.id, e.enabled)}
      <div class="levels">${[1, 2, 3, 4, 5].map(n => `<button class="${e.level === n ? 'on' : ''}" data-ex="${e.id}" data-lv="${n}">${n}</button>`).join('')}</div>
      <p class="hint">${tr`${e.played} partidas · ${e.wellDone} bien hechas`}</p>
    </div>`).join('')}`;
  bind();
  list.forEach(e => $('#e' + e.id).onchange = ev => send('setExercise', { id: e.id, enabled: ev.target.checked }).catch(() => {}));
  app.querySelectorAll('[data-lv]').forEach(b => b.onclick = () => send('setExercise', { id: b.dataset.ex, level: Number(b.dataset.lv) }).catch(() => {}));
}

function viewRadio() {
  const r = st().radio || {};
  app.innerHTML = `${top(tr`Radio`, 'device')}
    <div class="card">
      ${(r.stations || []).map(x => `<div class="home-item"><span class="nm">${esc(x.name)}</span><button class="mini" data-del="${esc(x.uuid)}" aria-label="${tr`Quitar`}" style="color:var(--red)">✕</button></div>`).join('') || `<p class="hint">${tr`No hay emisoras.`}</p>`}
      <p class="hint">${tr`Las emisoras nuevas se añaden en el propio móvil (Panel → Radio), porque hay que buscarlas y escucharlas.`}</p>
    </div>
    <div class="card">
      <label class="field">${tr`Se apaga sola tras`}<select id="sleep">${Object.entries(SLEEP).map(([k, t]) => `<option value="${k}" ${Number(k) === r.sleepMinutes ? 'selected' : ''}>${t}</option>`).join('')}</select></label>
    </div>`;
  bind();
  app.querySelectorAll('[data-del]').forEach(b => b.onclick = () => send('removeStation', { uuid: b.dataset.del }).catch(() => {}));
  $('#sleep').onchange = e => send('setRadioSleep', { minutes: Number(e.target.value) }).catch(() => {});
}

function viewBattery() {
  const b = st().lowBattery || { on: false, percent: 20 };
  app.innerHTML = `${top(tr`Batería baja`, 'device')}
    <div class="card">
      ${switchRow('lbon', tr`Recordarle que cargue el móvil`, b.on)}
      <p class="hint">${tr`Cuando la batería baja a este nivel y el móvil no está cargando, sale en grande el dibujo del móvil y el cargador. Se quita con el botón verde o al enchufar el cargador.`}</p>
      ${b.on ? `<label class="field">${tr`Avisar al`}<select id="lbpc">${LOW_BATTERY_LEVELS.map(p => `<option value="${p}" ${p === b.percent ? 'selected' : ''}>${p} %</option>`).join('')}</select></label>` : ''}
    </div>`;
  bind();
  $('#lbon').onchange = e => send('setLowBattery', { on: e.target.checked }).catch(() => {});
  $('#lbpc') && ($('#lbpc').onchange = e => send('setLowBattery', { percent: Number(e.target.value) }).catch(() => {}));
}

/** Foto de la caja de una pastilla (o el dibujo de una pastilla si no tiene). */
function pillPhoto(d) {
  const src = S.photos['pill_' + d.id];
  return src ? `<img class="ph" src="${src}" alt="">` : `<span class="ph">${svg('pill')}</span>`;
}

function viewPills() {
  const p = st().pills || { enabled: false, doses: [] };
  const doses = p.doses || [];
  const times = [...new Set(doses.map(d => d.minutes))].sort((a, b) => a - b);
  app.innerHTML = `${top(tr`Pastillas`, 'device')}
    <div class="card">
      ${switchRow('pon', tr`Avisos de las pastillas`, p.enabled)}
      <p class="hint">${tr`A cada hora el móvil suena y enseña la foto de cada caja con las pastillas que hay que tomar. La persona confirma cada una con el botón verde. Si no, se lo vuelve a recordar cada 15 minutos y a la hora lo verás en la actividad.`}</p>
    </div>
    ${pillHistoryCard(p)}
    ${times.map(t => `<div class="label">${pillTime(t)}</div><div class="card">
      ${doses.filter(d => d.minutes === t).map(d => `<button class="pill-row" data-pill="${esc(d.id)}">${pillPhoto(d)}<span class="nm">× ${pillCount(d.count)}${
        (d.days ?? 127) !== 127 ? `<small>${esc(daysText(d.days))}</small>` : ''}${
        d.stock != null ? `<small class="${d.low ? 'low' : ''}">${tr`Quedan ${number(d.stock)} (para ${d.daysLeft ?? 0} días)`}</small>` : ''}</span>${svg('chev', 'class="chev"')}</button>`).join('')}
    </div>`).join('')}
    <button class="btn primary" id="addpill">${tr`Añadir una pastilla`}</button>`;
  bind();
  $('#pon').onchange = e => send('setPills', { on: e.target.checked }).catch(() => {});
  $('#addpill').onclick = () => go({ name: 'pillForm' });
  app.querySelectorAll('[data-pill]').forEach(b => b.onclick = () => go({ name: 'pillForm', id: b.dataset.pill }));
}

// Días de la semana en un número: un bit por día (lunes = 1 … domingo = 64), como en el móvil.
const WEEK = [0, 1, 2, 3, 4, 5, 6];
const weekday = (i, style) => new Date(2024, 0, 1 + i).toLocaleDateString(LOCALE, { weekday: style });
const dayOn = (days, date) => !!((days ?? 127) & (1 << ((date.getDay() + 6) % 7)));
const daysText = days => WEEK.filter(i => days & (1 << i)).map(i => weekday(i, 'short')).join(', ');
const number = n => Number(n).toLocaleString(LOCALE, { maximumFractionDigits: 1 });

/**
 * Los últimos 7 días de un vistazo: tomas hechas, llamadas perdidas y lo más bajo que ha
 * estado la batería. Los datos diarios los apunta el móvil (state.week, WeekStats.kt).
 */
function viewWeek() {
  const s = st();
  const dates = WEEK.map(i => { const d = new Date(); d.setDate(d.getDate() - 6 + i); return d; });
  const history = pillHistory(s.pills).filter(r => r.status !== 'pending');
  const day = Object.fromEntries((s.week || []).map(d => [d.date, d]));
  const limit = s.lowBattery?.percent || 20;
  const cols = dates.map(d => {
    const key = localDate(d);
    const pills = history.filter(r => r.date === key);
    return { d, taken: pills.filter(r => r.status === 'taken').length, pills: pills.length, missed: day[key]?.missed, battery: day[key]?.battery };
  });
  const sum = k => cols.reduce((n, c) => n + (c[k] || 0), 0);
  const total = sum('pills'), taken = sum('taken'), missed = sum('missed');
  const levels = cols.map(c => c.battery).filter(b => b != null);
  const lowest = levels.length ? Math.min(...levels) : null;
  const lowDays = levels.filter(b => b <= limit).length;
  const table = (label, cell) => `<table class="week"><caption>${esc(label)}</caption>
    <tr>${cols.map(c => `<th scope="col">${esc(c.d.toLocaleDateString(LOCALE, { weekday: 'short' }).slice(0, 3))}<br>${c.d.getDate()}</th>`).join('')}</tr>
    <tr>${cols.map(c => { const [text, cls] = cell(c); return `<td class="${cls}">${text}</td>`; }).join('')}</tr></table>`;
  app.innerHTML = `${top(tr`Resumen semanal`, 'device')}
    ${s.week ? '' : `<div class="card"><p class="warn">${tr`Para ver las llamadas perdidas y la batería, actualiza LlamaditApp en el móvil.`}</p></div>`}
    ${s.pills?.enabled || total ? `<div class="label">${tr`Pastillas`}</div><div class="card">
      <p class="pill-sum ${taken < total ? 'bad' : ''}">${total ? tr`Se ha tomado ${taken} de ${total} tomas` : tr`Todavía no hay ninguna toma apuntada.`}</p>
      ${table(tr`Tomas hechas cada día`, c => c.pills ? [`${c.taken}/${c.pills}`, c.taken < c.pills ? 'bad' : 'good'] : ['–', ''])}
      <button class="btn" data-go="pillHistory">${tr`Ver todo el historial`}</button>
    </div>` : ''}
    ${s.week ? `<div class="label">${tr`Llamadas perdidas`}</div><div class="card">
      <p class="pill-sum">${missed === 0 ? tr`Ninguna` : missed === 1 ? tr`1 llamada perdida` : tr`${missed} llamadas perdidas`}</p>
      ${table(tr`Perdidas cada día`, c => c.missed == null ? ['–', ''] : [c.missed, c.missed ? 'warn' : ''])}
    </div>
    <div class="label">${tr`Batería`}</div><div class="card">
      <p class="pill-sum ${lowDays ? 'bad' : ''}">${lowest == null ? tr`Todavía no hay datos` : lowDays === 1 ? tr`Ha bajado del ${limit} % 1 día` : lowDays ? tr`Ha bajado del ${limit} % ${lowDays} días` : tr`Lo más bajo: ${lowest} %`}</p>
      ${table(tr`Nivel más bajo de cada día`, c => c.battery == null ? ['–', ''] : [`${c.battery} %`, c.battery <= limit ? 'bad' : ''])}
      <p class="hint">${tr`Se apunta desde que el móvil tiene esta versión: los días anteriores salen con un guion.`}</p>
    </div>` : ''}`;
  bind();
}

/** Historial de tomas: { date, minutes, status: taken|missed|pending, at }. */
function pillHistory(p) {
  const today = localDate(new Date());
  return (p?.history || []).map(r => ({ ...r, status: r.status === 'pending' && r.date < today ? 'missed' : r.status }));
}

function localDate(d) {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/** Tomas confirmadas y en total de los últimos 7 días (sin las que están sonando). */
function pillWeek(p) {
  const from = localDate(new Date(Date.now() - 7 * 86400000));
  const done = pillHistory(p).filter(r => r.date > from && r.status !== 'pending');
  return { taken: done.filter(r => r.status === 'taken').length, total: done.length };
}

function pillDay(date) {
  const today = localDate(new Date());
  const yesterday = localDate(new Date(Date.now() - 86400000));
  if (date === today) return tr`Hoy`;
  if (date === yesterday) return tr`Ayer`;
  const [y, m, d] = date.split('-').map(Number);
  const s = new Date(y, m - 1, d).toLocaleDateString(LOCALE, { weekday: 'long', day: 'numeric', month: 'long' });
  return s.charAt(0).toUpperCase() + s.slice(1);
}

function pillRecord(r) {
  const [cls, mark, text] = r.status === 'taken' ? ['taken', '✓', tr`Tomada a las ${pillTime(r.at ?? r.minutes)}`]
    : r.status === 'skipped' ? ['skipped', '✗', r.total > 1 && r.skipped < r.total ? tr`No se ha tomado ${r.skipped} de ${r.total}` : tr`Ha dicho que no se la toma`]
    : r.status === 'missed' ? ['missed', '✗', tr`No la ha confirmado`] : ['wait', '…', tr`Avisando ahora`];
  // Qué pastillas eran: la foto de cada caja, cuántas y si la tomó (✓) o no (✗).
  const boxes = (r.boxes || []).map(b => `<span class="pill-box">${pillPhoto(b)}<b class="n">× ${pillCount(b.count)}</b>${
    b.taken === true ? '<b class="ans y">✓</b>' : b.taken === false ? '<b class="ans n2">✗</b>' : ''}</span>`).join('');
  return `<div class="pill-rec ${cls}"><span class="t">${pillTime(r.minutes)}</span><span class="dot">${mark}</span><span class="tx">${text}</span></div>${
    boxes ? `<div class="pill-boxes">${boxes}</div>` : ''}`;
}

function pillHistoryCard(p) {
  const h = pillHistory(p);
  if (!h.length) return '';
  const w = pillWeek(p);
  const today = h.filter(r => r.date === localDate(new Date()));
  return `<div class="label">${tr`Historial`}</div><div class="card">
    <p class="pill-sum ${w.taken < w.total ? 'bad' : ''}">${tr`Últimos 7 días: se ha tomado ${w.taken} de ${w.total} tomas`}</p>
    ${today.map(pillRecord).join('')}
    <button class="btn" data-go="pillHistory">${tr`Ver todo el historial`}</button>
  </div>`;
}

function viewPillHistory() {
  const h = pillHistory(st().pills);
  const days = [...new Set(h.map(r => r.date))].sort().reverse();
  app.innerHTML = `${top(tr`Historial de pastillas`, 'pills')}
    ${days.length ? '' : `<p class="hint">${tr`Todavía no hay ninguna toma apuntada.`}</p>`}
    ${days.map(d => `<div class="label">${esc(pillDay(d))}</div><div class="card">
      ${h.filter(r => r.date === d).sort((a, b) => a.minutes - b.minutes).map(pillRecord).join('')}
    </div>`).join('')}`;
  bind();
}

function viewPillForm() {
  const d = (st().pills?.doses || []).find(x => x.id === S.view.id);
  const minutes = d ? d.minutes : 9 * 60;
  const time = `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;
  let photo = null;
  // Un móvil con una versión anterior no sabe de días ni de existencias: no se le ofrecen.
  const full = !!st().week;
  let days = d?.days ?? 127;
  const others = (st().pills?.doses || []).filter((x, i, all) => x.id !== d?.id && all.findIndex(y => y.box === x.box && y.id !== d?.id) === i);
  const shared = d && others.some(x => x.box === d.box) ? d.box : '';
  const stockOf = box => {
    const now = st().pills?.doses || []; // Lo de ahora: puede haberse tomado alguna con esto abierto.
    return (box ? now.find(x => x.box === box) : shared ? null : now.find(x => x.id === d?.id))?.stock ?? '';
  };
  let stockChanged = false;
  S.view.form = true;
  S.view.onData = () => {
    const el = $('#stock');
    if (el && !stockChanged && document.activeElement !== el) el.value = stockOf($('#box')?.value || '');
  };
  app.innerHTML = `${top(d ? tr`Pastilla` : tr`Nueva pastilla`, 'pills')}
    <div class="card">
      <label class="field">${tr`Hora`}<input id="tm" type="time" value="${time}"></label>
      <label class="field">${tr`Cuántas`}<select id="cnt">${PILL_COUNTS.map(c => `<option value="${c}" ${(d ? d.count : 1) === c ? 'selected' : ''}>${pillCount(c)}</option>`).join('')}</select></label>
    </div>
    ${full ? `<div class="label">${tr`Días`}</div>
    <div class="card"><div class="days">${WEEK.map(i => `<button type="button" data-day="${i}" aria-label="${esc(weekday(i, 'long'))}" aria-pressed="${!!(days & (1 << i))}">${esc(weekday(i, 'narrow'))}</button>`).join('')}</div></div>
    <div class="label">${tr`Existencias`}</div>
    <div class="card">
      ${others.length ? `<label class="field">${tr`Caja`}<select id="box"><option value="">${tr`Su propia caja`}</option>${others.map(x => `<option value="${esc(x.box)}" ${x.box === shared ? 'selected' : ''}>${tr`La misma que la de las ${pillTime(x.minutes)}`} (× ${pillCount(x.count)})</option>`).join('')}</select></label>
      <p class="hint">${tr`Si es la misma pastilla a varias horas, elige la misma caja para contar juntas las que quedan.`}</p>` : ''}
      <label class="field">${tr`Cuántas quedan (opcional)`}<input id="stock" type="text" inputmode="decimal" maxlength="6" value="${stockOf(shared)}"></label>
      <p class="hint">${tr`Se van descontando al tomarlas y te avisa cuando quedan para 7 días o menos. Al comprar otra caja, súmala aquí. Vacío = no llevar la cuenta.`}</p>
    </div>` : ''}
    <div class="card">
      <div class="photo-pick">
        <span id="ph">${d ? pillPhoto(d) : `<span class="ph">${svg('pill')}</span>`}</span>
        <div class="btns"><span class="btn file-btn" style="display:grid;place-items:center">${tr`Elegir una foto`}<input type="file" accept="image/*" id="file"></span></div>
      </div>
      <p class="hint">${tr`Una foto de la caja, de frente y con luz: es lo que verá.`}</p>
    </div>
    <p class="warn" id="err" hidden></p>
    <button class="btn green" id="save">${tr`Guardar`}</button>
    ${d ? `<button class="btn danger" id="del">${tr`Quitar esta pastilla`}</button>` : ''}`;
  bind();
  app.querySelectorAll('[data-day]').forEach(b => b.onclick = () => {
    const next = days ^ (1 << Number(b.dataset.day));
    if (!next) return; // Al menos un día.
    days = next;
    b.setAttribute('aria-pressed', !!(days & (1 << Number(b.dataset.day))));
  });
  $('#box')?.addEventListener('change', e => { $('#stock').value = stockOf(e.target.value); stockChanged = false; });
  $('#stock')?.addEventListener('input', () => { stockChanged = true; });
  $('#file').onchange = async e => {
    const f = e.target.files[0];
    if (!f) return;
    photo = await resizeImage(f, 1080);
    $('#ph').innerHTML = `<img class="ph" src="${photo}" alt="">`;
  };
  $('#save').onclick = async () => {
    const [h, m] = ($('#tm').value || '').split(':').map(Number);
    if (Number.isNaN(h) || Number.isNaN(m)) { $('#err').textContent = tr`Elige la hora.`; $('#err').hidden = false; return; }
    const args = { minutes: h * 60 + m, count: Number($('#cnt').value) };
    if (photo) args.photo = photo;
    if (d) args.id = d.id;
    if (full) {
      args.days = days;
      const box = $('#box')?.value || '';
      if (box) args.box = box;
      else if (d) args.box = shared ? d.id : d.box; // Deja de compartir la caja.
      // Solo si se ha cambiado: mientras tanto puede haberse tomado alguna.
      if (stockChanged) {
        const text = $('#stock').value.trim().replace(',', '.');
        if (text && !(Number(text) >= 0)) { $('#err').textContent = tr`Escribe un número de pastillas.`; $('#err').hidden = false; return; }
        args.stock = text ? Number(text) : null;
      }
    }
    $('#save').disabled = true;
    try {
      await send(d ? 'updatePill' : 'addPill', args, { timeout: 30000 });
      go({ name: 'pills' });
    } catch (e) {
      $('#save').disabled = false;
    }
  };
  $('#del') && ($('#del').onclick = () => {
    if (!confirm(tr`¿Quitar esta pastilla de los avisos?`)) return;
    send('removePill', { id: d.id }).then(() => go({ name: 'pills' })).catch(() => {});
  });
}

function viewNews() {
  const s = st();
  const layout = currentLayout();
  const shown = layout.some(e => e.item === 'NEWS' && e.visible);
  const chosen = new Set(s.news || []);
  app.innerHTML = `${top(tr`Periódicos`, 'device')}
    <div class="card">
      ${switchRow('nwon', tr`Mostrar el botón Periódicos`, shown)}
      <p class="hint">${tr`La persona pasa de un periódico a otro con las flechas, baja por las noticias y toca una para verla en grande, escucharla o abrirla entera.`}</p>
      <p class="warn">${tr`Gasta datos móviles: unos pocos MB cada vez que se abre un periódico.`}</p>
    </div>
    ${PAPER_GROUPS.map(([group, list]) => `<div class="label">${esc(group)}</div>
      <div class="card">${Object.entries(list).map(([id, name]) => switchRow('np' + id, name, chosen.has(id))).join('')}</div>`).join('')}`;
  bind();
  $('#nwon').onchange = e => {
    layout.forEach(x => { if (x.item === 'NEWS') x.visible = e.target.checked; });
    saveLayout(layout);
  };
  Object.keys(PAPERS).forEach(id => $('#np' + id).onchange = e => {
    if (e.target.checked) chosen.add(id); else chosen.delete(id);
    send('setNewspapers', { ids: Object.keys(PAPERS).filter(x => chosen.has(x)) }).catch(() => {});
  });
}

/** Texto corto del estado de las actualizaciones del móvil (fila de la portada). */
function updateSummary(s) {
  const u = s.update || {};
  if (!u.configured) return [s.appVersion ? `LlamaditApp ${s.appVersion}` : tr`Sin actualizaciones por internet`, false];
  switch (u.status) {
    case 'available': return [tr`Versión nueva: ${u.available?.versionName || ''}`, true];
    case 'downloading': return [tr`Descargando… ${u.progress ?? 0} %`, false];
    case 'installing': return [tr`Instalando…`, false];
    case 'error': return [tr`No se ha podido actualizar`, true];
    default: return [tr`Al día · ${s.appVersion || ''}`, false];
  }
}

/** Pide al móvil que instale la versión nueva (se queda en pantalla viendo el progreso). */
function installUpdate() {
  const v = newVersion(curDevice())?.versionName || st().update?.available?.versionName || 'nueva';
  if (!confirm(tr`¿Actualizar el móvil a la versión ${v}? LlamaditApp se cerrará un momento y volverá a abrirse sola. Si está en una llamada, esperará a que cuelgue.`)) return;
  startJob(curDevice(), 'install');
}

/**
 * Actualizaciones del móvil: versión instalada, si hay una nueva y el botón para
 * instalarla. En la app del cuidador, también las de la propia app (las instala Android
 * después de que el cuidador lo confirme).
 */
function viewUpdate() {
  const s = st();
  const u = s.update || {};
  const a = newVersion(curDevice()) || u.available;
  const job = updateJob(curDevice());
  const checked = u.checkedAt ? new Date(u.checkedAt) : null;
  let body;
  if (!u.configured) {
    body = `<p class="hint">${tr`Esta versión de LlamaditApp no tiene actualizaciones por internet. Actualízala una vez con el instalador del ordenador.`}</p>`;
  } else {
    const status = {
      checking: job ? ' ' : `<p class="hint">${tr`Buscando una versión nueva…`}</p>`,
      downloading: ' ', installing: ' ', // lo cuenta updateBox
      error: job ? ' ' : `<p class="warn">${tr`No se ha podido actualizar: ${esc(u.error)}`}</p>`,
      available: `<p class="warn">${tr`Hay una versión nueva: ${esc(a?.versionName)}`}</p>${a?.notes ? `<p class="hint">${esc(a.notes)}</p>` : ''}`
    }[u.status] || (job ? '' : `<p class="hint">${tr`Tiene la última versión.`}</p>`);
    const busy = updateBusy(curDevice()) || u.status === 'checking';
    const searching = u.status === 'checking' || (S.jobs[aliasKey(S.cur.pid, S.cur.id)]?.type === 'check' && job?.kind === 'run');
    body = `${updateBox(curDevice())}${status}
      ${a && !busy && !job?.retry && (newVersion(curDevice()) || u.status === 'error') ? `<button class="btn green" id="install">${tr`Actualizar el móvil`}</button>` : ''}
      ${searching ? `<button class="btn" disabled><i class="spin"></i>${tr`Buscando…`}</button>`
        : busy ? '' : `<button class="btn" id="check">${tr`Buscar actualizaciones`}</button>`}
      <p class="hint">${checked ? tr`Última comprobación: ${esc(when(checked))}.` + '</p><p class="hint">' : ''}${tr`El móvil mira una vez al día si hay una versión nueva, pero nunca se actualiza solo: lo decides tú.`}</p>`;
  }
  const native = window.LlamaditApp?.appVersion ? window.LlamaditApp.appVersion() : '';
  app.innerHTML = `${top(tr`Actualizaciones`, 'device')}
    <div class="label">${tr`Móvil de ${esc(s.name || tr`la persona`)}`}</div>
    <div class="card">
      <p><b>LlamaditApp ${esc(s.appVersion || '')}</b></p>
      ${body}
    </div>
    ${native ? `<div class="label">${tr`Esta app del cuidador`}</div>
    <div class="card">
      <p><b>${tr`App del cuidador`} ${esc(native)}</b></p>
      <button class="btn" id="appcheck">${tr`Buscar actualizaciones de esta app`}</button>
      <p class="hint">${tr`La app mira sola si hay una versión nueva y te avisa. La primera vez Android te pedirá que confirmes la instalación; después ya no.`}</p>
    </div>` : ''}`;
  bind();
  $('#install')?.addEventListener('click', installUpdate);
  $('#check')?.addEventListener('click', () => searchUpdates([curDevice()]));
  bindUpdateBox();
  $('#appcheck')?.addEventListener('click', () => window.LlamaditApp.checkAppUpdate());
}

/**
 * Copia de seguridad: el móvil la guarda sola cada día en el proyecto de la familia
 * (`events/backup` con los ajustes y `events/backup_<huella>` con cada foto). Para ponerla en
 * otro móvil, esta página la lee y se la reenvía por partes: un móvil no puede leer los datos
 * de otro, pero su cuidador sí. Vale también entre familias distintas.
 */
function viewBackup() {
  S.view.form = true;
  const { pid, id } = S.cur;
  const s = st();
  const copies = allDevices().filter(d => d.data.state?.backup?.at)
    .sort((a, b) => (b.id !== id) - (a.id !== id) || b.data.state.backup.at - a.data.state.backup.at);
  app.innerHTML = `${top(tr`Copia de seguridad`, 'device')}
    <div class="card">
      <p><b>${s.backup?.at ? tr`Última copia de este móvil: ${esc(when(new Date(s.backup.at)))}` : tr`Este móvil aún no tiene ninguna copia.`}</b></p>
      <p class="hint">${tr`Lleva las personas con sus fotos, el SOS, la pantalla principal, las pastillas, la radio, los ejercicios y la casa. El PIN no se incluye.`}</p>
      <p class="hint">${s.backup?.auto === false ? tr`La copia automática está apagada en el panel del móvil.` : tr`El móvil la hace solo cada día, en el proyecto de Firebase de la familia.`}</p>
      <button class="btn" id="now">${tr`Hacer una copia ahora`}</button>
    </div>
    <div class="label">${tr`Poner una copia en este móvil`}</div>
    <div class="card">
      <p class="hint">${tr`Para un móvil nuevo o recién restablecido: vincúlalo y elige aquí la copia del móvil de antes. No quites el móvil antiguo de tu lista hasta haberla restaurado.`}</p>
      ${copies.map((d, i) => `<button class="btn" data-copy="${i}">${esc(d.id === id ? tr`Este mismo móvil` : deviceName(d))}<br><small>${esc(when(new Date(d.data.state.backup.at)))} · ${d.data.state.backup.people === 1 ? tr`1 persona` : tr`${d.data.state.backup.people} personas`}</small></button>`).join('')
        || `<p class="warn">${tr`Ninguno de tus móviles tiene una copia todavía.`}</p>`}
      <p id="progress" class="hint" hidden></p>
    </div>`;
  bind();
  $('#now').onclick = () => {
    $('#now').disabled = true;
    send('backupNow', {}, { timeout: 60000 }).catch(() => {}).finally(() => {
      // El móvil publica la fecha nueva un momento después.
      setTimeout(() => { if (S.view.name === 'backup' && !S.restoring) render(true); }, 4000);
    });
  };
  app.querySelectorAll('[data-copy]').forEach(b => {
    b.disabled = !!S.restoring;
    b.onclick = () => restoreBackup(copies[+b.dataset.copy], pid, id);
  });
}

async function restoreBackup(from, pid, id) {
  if (S.restoring) return;
  const target = deviceName({ pid, id, data: { state: st() } });
  if (!confirm(tr`¿Poner en «${target}» la copia de «${deviceName(from)}»? Sus ajustes se cambiarán por los de la copia. Las personas que ya tiene no se borran.`)) return;
  S.restoring = true;
  app.querySelectorAll('[data-copy], #now').forEach(b => { b.disabled = true; });
  const show = text => { const p = $('#progress'); if (p) { p.hidden = false; p.textContent = text; } };
  const slow = setTimeout(() => toast(tr`Puede tardar un poco. No cierres la app.`, 6000), 20000);
  try {
    show(tr`Leyendo la copia…`);
    const docs = n => doc(P[from.pid].db, 'devices', from.id, 'events', n);
    const json = (await getDoc(docs('backup'))).data()?.json;
    if (!json) throw new Error(tr`No se encuentra la copia.`);
    const files = [...new Set(Object.values(JSON.parse(json).files || {}))];
    for (const [i, sha] of files.entries()) {
      show(tr`Enviando las fotos: ${i + 1} de ${files.length}…`);
      const data = (await getDoc(docs(`backup_${sha}`))).data()?.data;
      if (!data) throw new Error(tr`Falta una foto de la copia. Haz una copia nueva y vuelve a probar.`);
      await sendTo(pid, id, 'restoreFile', { sha, data }, { quiet: true });
    }
    show(tr`Poniendo los ajustes…`);
    const r = await sendTo(pid, id, 'restoreBackup', { json }, { quiet: true });
    show(tr`Copia restaurada ✓ Personas: ${r.people}. Pastillas: ${r.pills}.`);
    toast(tr`Copia restaurada ✓`);
  } catch (e) {
    console.warn('restoreBackup', e);
    show(tr`No se ha podido restaurar: ${e.message}`);
    toast(tr`No se ha podido restaurar: ${e.message}`, 6000);
  } finally {
    clearTimeout(slow);
    S.restoring = false;
    app.querySelectorAll('[data-copy], #now').forEach(b => { b.disabled = false; });
  }
}

function viewConnection() {
  const s = st();
  app.innerHTML = `${top(tr`Conexión`, 'device')}
    <div class="card">
      ${switchRow('wifi', 'Wi-Fi', s.wifi)}
      <p class="hint">${tr`Apagado, el móvil solo usa los datos móviles (y la gestión a distancia sigue funcionando por ellos). La red Wi-Fi se elige en el propio móvil.`}</p>
    </div>`;
  bind();
  $('#wifi').onchange = e => send('setWifi', { on: e.target.checked }).catch(() => {});
}

function viewSettings() {
  const s = st();
  const names = S.device.caregiverNames || {};
  S.view.form = true;
  app.innerHTML = `${top(tr`Vinculación`, 'device')}
    <div class="card">
      <label class="field">${tr`Nombre en mi lista`}<input id="alias" type="text" maxlength="40" placeholder="${esc(s.name || '')}" value="${esc(aliases[aliasKey(S.cur.pid, S.cur.id)] || '')}"></label>
      <p class="hint">${tr`Solo lo ves tú, para distinguir tus móviles (por ejemplo «Abuela Rosa · Sevilla»). Vacío = el nombre del móvil.`}</p>
      <button class="btn" id="savealias">${tr`Guardar`}</button>
    </div>
    <div class="card">
      <label class="field">${tr`Nombre de la persona`}<input id="nm" type="text" maxlength="40" value="${esc(s.name || '')}"></label>
      <p class="hint">${tr`Es el nombre del móvil: lo ven todos los cuidadores.`}</p>
      <button class="btn" id="savenm">${tr`Guardar el nombre`}</button>
    </div>
    <div class="label">${tr`Cuidadores vinculados`}</div>
    <div class="card">${(S.device.caregivers || []).map(u => `<div>${esc(names[u] || tr`Sin nombre`)}${u === cur().uid ? ` <span class="ok">${tr`(tú)`}</span>` : ''}</div>`).join('')}
    </div>
    <div class="label">${tr`Proyecto de la familia`}</div>
    <div class="card">
      <p class="hint">${tr`Proyecto de Firebase: <b>${esc(cur().pid)}</b>`}</p>
      <button class="btn" id="share">${tr`Invitar a otro cuidador`}</button>
      <button class="btn" id="link">${tr`Añadir otro móvil de esta familia`}</button>
    </div>
    <button class="btn danger" id="unlink">${tr`Quitar este móvil de mi lista`}</button>`;
  bind();
  $('#share').onclick = () => go({ name: 'share', form: true, back: 'settings', pid: cur().pid });
  $('#link').onclick = () => go({ name: 'link', form: true, pid: cur().pid });
  $('#savenm').onclick = () => send('setName', { name: $('#nm').value }).catch(() => {});
  $('#savealias').onclick = () => { setAlias(S.cur.pid, S.cur.id, $('#alias').value); toast(tr`Nombre guardado`); };
  $('#unlink').onclick = async () => {
    const { pid, id } = S.cur;
    await removeDevice(pid, id);
    if (!S.cur) go({ name: 'home' });
  };
}

// Instalar como app (pantalla de inicio).
// (No en la app del cuidador, que ya lleva la web dentro: window.LlamaditApp.)
if ('serviceWorker' in navigator && !window.LlamaditApp) navigator.serviceWorker.register('sw.js').catch(() => {});

// La app del cuidador avisa cuando sabe que hay (o deja de haber) una versión nueva de sí misma.
window.onAppUpdate = () => { if (S.view.name === 'home') render(true); };

// Botón Atrás de Android en la app del cuidador: pulsa la flecha de la pantalla, si la hay.
// Devuelve false en la primera pantalla (entonces la app se cierra).
window.appBack = () => {
  const zoomed = $('#unzoom');
  if (zoomed) { zoomed.click(); return true; }
  const back = document.querySelector('.top .nav');
  if (!back) return false;
  back.click();
  return true;
};

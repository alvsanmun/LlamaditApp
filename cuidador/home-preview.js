// LlamaditApp · web del cuidador: vista previa de la pantalla principal del móvil.
// Copyright (C) 2026 alvsanmun - GNU AGPL v3 o posterior.
//
// Copia el diseño de HomeScreen.kt, HomeLayout.kt (toRows), Clock.kt, Battery.kt y SosButton.kt:
// si cambian allí los colores, los iconos o el reparto de las filas, hay que cambiarlos aquí.
// Las medidas son dp de Android.

/** Color y dibujo ([ancho del dibujo, trazos]) de cada botón; son los mismos de res/drawable. */
const TILES = {
  CALL: ['#2E7D32', [24, "<path d=\"M20.01,15.38c-1.23,0 -2.42,-0.2 -3.53,-0.56 -0.35,-0.12 -0.74,-0.03 -1.01,0.24l-1.57,1.97c-2.83,-1.35 -5.48,-3.9 -6.89,-6.83l1.95,-1.66c0.27,-0.28 0.35,-0.67 0.24,-1.02 -0.37,-1.11 -0.56,-2.3 -0.56,-3.53 0,-0.54 -0.45,-0.99 -0.99,-0.99H4.19C3.65,3 3,3.24 3,3.99 3,13.28 10.73,21 20.01,21c0.71,0 0.99,-0.63 0.99,-1.18v-3.45c0,-0.54 -0.45,-0.99 -0.99,-0.99z\"/>"]],
  WHATSAPP: ['#128C7E', [24, "<path fill-rule=\"evenodd\" d=\"M17,10.5V7c0,-0.55 -0.45,-1 -1,-1H4c-0.55,0 -1,0.45 -1,1v10c0,0.55 0.45,1 1,1h12c0.55,0 1,-0.45 1,-1v-3.5l4,4v-11l-4,4z M10,8.2a2,2 0,1 0,0.001 0z M6.4,16c0.5,-1.9 2,-3 3.6,-3s3.1,1.1 3.6,3z\"/>"]],
  DIALPAD: ['#1565C0', [24, "<path d=\"M12,19c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM6,1c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM6,7c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM6,13c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM18,5c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2zM12,13c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM18,13c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM18,7c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM12,7c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM12,1c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2z\"/>"]],
  SOS: ['#D32F2F', null],
  MESSAGES: ['#EF6C00', [24, "<path d=\"M20,4H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2zM20,8l-8,5 -8,-5V6l8,5 8,-5v2z\"/>"]],
  MISSED_CALLS: ['#6A1B9A', [24, "<path d=\"M6.5,5.5L12,11l7,-7 -1,-1 -6,6 -4.5,-4.5H11V3H5v6h1.5V5.5zM23.71,16.67C20.66,13.78 16.54,12 12,12 7.46,12 3.34,13.78 0.29,16.67c-0.18,0.18 -0.29,0.43 -0.29,0.71s0.11,0.53 0.29,0.71l2.48,2.48c0.18,0.18 0.43,0.29 0.71,0.29 0.27,0 0.52,-0.11 0.7,-0.28 0.79,-0.74 1.69,-1.36 2.66,-1.85 0.33,-0.16 0.56,-0.5 0.56,-0.9v-3.1c1.45,-0.48 3,-0.73 4.6,-0.73 1.6,0 3.15,0.25 4.6,0.72v3.1c0,0.39 0.23,0.74 0.56,0.9 0.98,0.49 1.87,1.12 2.67,1.85 0.18,0.18 0.43,0.28 0.7,0.28 0.28,0 0.53,-0.11 0.71,-0.29l2.48,-2.48c0.18,-0.18 0.29,-0.43 0.29,-0.71s-0.12,-0.52 -0.3,-0.7z\"/>"]],
  GO_HOME: ['#795548', [48, "<path fill-rule=\"evenodd\" d=\"M24,2C15.2,2 8,9.2 8,18c0,11.8 16,28 16,28s16,-16.2 16,-28C40,9.2 32.8,2 24,2z M24,9L14.5,17.5H17.5V26.5H22V21.5H26V26.5H30.5V17.5H33.5Z\"/>"]],
  WHATSAPP_APP: ['#7CB342', [24, "<path fill-rule=\"evenodd\" d=\"M12,2.5a9.5,9.5 0,1 1,-4.6 17.8L2.5,21.5l1.3,-4.7A9.5,9.5 0,0 1,12 2.5z M 9.645,11.363 c 0.662,1.302,1.73,2.364,3.031,3.031 l 1.012,-1.012 c 0.124,-0.124,0.308,-0.166,0.469,-0.11 0.515,0.17,1.072,0.262,1.642,0.262 0.253,0,0.46,0.207,0.46,0.46 V 15.6 c 0,0.253,-0.207,0.46,-0.46,0.46 -4.319,0,-7.82,-3.501,-7.82,-7.82 0,-0.253,0.207,-0.46,0.46,-0.46 h 1.61 c 0.253,0,0.46,0.207,0.46,0.46 0,0.575,0.092,1.127,0.262,1.642 0.051,0.161,0.014,0.34,-0.115,0.469 l -1.012,1.012 z\"/>"]],
  EXERCISES: ['#AD1457', [24, "<path d=\"M20.5,11H19V7c0,-1.1 -0.9,-2 -2,-2h-4V3.5C13,2.12 11.88,1 10.5,1S8,2.12 8,3.5V5H4c-1.1,0 -1.99,0.9 -1.99,2v3.8H3.5c1.49,0 2.7,1.21 2.7,2.7s-1.21,2.7 -2.7,2.7H2V20c0,1.1 0.9,2 2,2h3.8v-1.5c0,-1.49 1.21,-2.7 2.7,-2.7 1.49,0 2.7,1.21 2.7,2.7V22H17c1.1,0 2,-0.9 2,-2v-4h1.5c1.38,0 2.5,-1.12 2.5,-2.5S21.88,11 20.5,11z\"/>"]],
  RADIO: ['#3949AB', [24, "<path d=\"M3.24,6.15C2.51,6.43 2,7.17 2,8v12c0,1.1 0.89,2 2,2h16c1.11,0 2,-0.9 2,-2L22,8c0,-1.11 -0.89,-2 -2,-2L8.3,6l8.26,-3.34L15.88,1 3.24,6.15zM7,20c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3zM20,12h-2v-2h-2v2L4,12L4,8h16v4z\"/>"]],
  CAMERA: ['#00838F', [24, "<path d=\"M12,12m-3.2,0a3.2,3.2 0,1 1,6.4 0a3.2,3.2 0,1 1,-6.4 0\"/><path d=\"M9,2L7.17,4H4c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2h-3.17L15,2H9zM12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5 5,2.24 5,5 -2.24,5 -5,5z\"/>"]],
  PHOTOS: ['#7B1FA2', [24, "<path d=\"M22,16V4c0,-1.1 -0.9,-2 -2,-2H8c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2zM11,12l2.03,2.71L16,11l4,5H8l3,-4zM2,6v14c0,1.1 0.9,2 2,2h14v-2H4V6H2z\"/>"]],
  NEWS: ['#4E5B65', [24, "<path d=\"M22,3l-1.67,1.67L18.67,3L17,4.67L15.33,3l-1.66,1.67L12,3l-1.67,1.67L8.67,3L7,4.67L5.33,3L3.67,4.67L2,3v16c0,1.1 0.9,2 2,2l16,0c1.1,0 2,-0.9 2,-2V3zM11,19H4v-6h7V19zM20,19h-7v-2h7V19zM20,15h-7v-2h7V15zM20,11H4V8h16V11z\"/>"]],
};

/** Dibujos del botón SOS (sin dibujo = las letras). */
const SOS_ART = {
  AMBULANCE: [48, "<path fill-rule=\"evenodd\" d=\"M2,12h28v23h-28z M13,16.5h4v5h5v4h-5v5h-4v-5h-5v-4h5z M31,18h7l8,10v7h-15z M33,21h4l5,6.5h-9z\"/><path d=\"M33,13.5h5v3h-5z\"/><path fill-rule=\"evenodd\" d=\"M6,38a5,5 0 1,0 10,0a5,5 0 1,0 -10,0z M9,38a2,2 0 1,0 4,0a2,2 0 1,0 -4,0z M32,38a5,5 0 1,0 10,0a5,5 0 1,0 -10,0z M35,38a2,2 0 1,0 4,0a2,2 0 1,0 -4,0z\"/>"],
  CROSS: [48, "<path d=\"M18,5h12v13h13v12h-13v13h-12v-13h-13v-12h13z\"/>"],
  SIREN: [48, "<path fill-rule=\"evenodd\" d=\"M12,36v-10a12,12 0 0,1 24,0v10z M16.5,27a7.5,7.5 0 0,1 5,-6.8v2.5a5,5 0 0,0 -2.5,4.3z\"/><path d=\"M7,37.5h34v6h-34z\"/><path d=\"M22.5,2h3v7h-3z\"/><g transform=\"rotate(-50 24 26)\"><path d=\"M22.5,2h3v7h-3z\"/></g><g transform=\"rotate(50 24 26)\"><path d=\"M22.5,2h3v7h-3z\"/></g>"],
  HEART: [48, "<path d=\"M24,42.5l-2.9,-2.64C10.8,30.5 4,24.4 4,16.9C4,10.8 8.8,6 14.9,6c3.44,0 6.75,1.6 9.1,4.13C26.35,7.6 29.66,6 33.1,6C39.2,6 44,10.8 44,16.9c0,7.5 -6.8,13.6 -17.1,23z\"/>"],
  WARNING: [48, "<path fill-rule=\"evenodd\" d=\"M24,3L46.5,43H1.5Z M21.75,16h4.5v14h-4.5z M21.75,34h4.5v4.5h-4.5z\"/>"],
};

const GAP = 16;
const SMALL_ROW = 76;
const CLOCK_HEIGHT = 153;
const BATTERY_HEIGHT = 70;
/** Por debajo de esta altura un botón ya cuesta verlo y pulsarlo. */
const TOO_LOW = 60;
/** Pantalla de un móvil corriente (la del Samsung A16); la barra de estado ocupa lo de arriba. */
export const PHONE = { width: 384, height: 832, statusBar: 32 };

const isButton = e => !/^(CLOCK|BATTERY)$/.test(e.item);

/** Igual que toRows() en HomeLayout.kt: los pequeños y medianos, de dos en dos. */
function toRows(layout) {
  const rows = [];
  let pending = null;
  const flush = () => { if (pending) rows.push([pending]); pending = null; };
  for (const e of layout.filter(x => x.item === 'CLOCK' || (x.visible && (!isButton(x) || TILES[x.item])))) {
    if (!isButton(e) || e.size === 'LARGE') { flush(); rows.push([e]); }
    else if (!pending) pending = e;
    else { rows.push([pending, e]); pending = null; }
  }
  flush();
  return rows;
}

const stretches = row => row.some(e => isButton(e) && e.size !== 'SMALL');

function art([box, paths], cx, cy, size) {
  return `<g fill="#fff" transform="translate(${cx - size / 2} ${cy - size / 2}) scale(${size / box})">${paths}</g>`;
}

function clock(y, cx, now, locale) {
  const time = `${now.getHours()}:${String(now.getMinutes()).padStart(2, '0')}`;
  const part = o => now.toLocaleDateString(locale, o);
  const day = `${part({ weekday: 'long' })} ${now.getDate()} ${part({ month: 'long' })}`;
  return `<text x="${cx}" y="${y + 90}" font-size="120" font-weight="700" fill="#fff" text-anchor="middle">${time}</text>
    <text x="${cx}" y="${y + 146}" font-size="28" fill="#B0BEC5" text-anchor="middle">${day[0].toUpperCase() + day.slice(1)}</text>`;
}

function battery(y, cx, { percent, charging }) {
  const color = percent > 50 ? '#43A047' : percent > 20 ? '#FFB300' : '#E53935';
  const text = `${percent}%`;
  const x = cx - (140 + 20 + 56 * (0.57 * (text.length - 1) + 0.72)) / 2;
  const fill = (130.2 - 22.7) * Math.min(100, Math.max(3, percent)) / 100;
  return `<g transform="translate(${x} ${y})">
    <rect x="3.15" y="3.15" width="123.9" height="63.7" rx="10.5" fill="none" stroke="#fff" stroke-width="6.3"/>
    <rect x="130.2" y="21" width="9.8" height="28" rx="4.9" fill="#fff"/>
    <rect x="11.35" y="11.35" width="${fill}" height="47.3" rx="5.6" fill="${color}"/>
    ${charging ? '<path d="M72.1 8.4L49.7 38.5H63.7L58.1 61.6L80.5 31.5H66.5Z" fill="#fff" stroke="#000" stroke-opacity=".55" stroke-width="7.5" paint-order="stroke"/>' : ''}
    <text x="160" y="54" font-size="56" font-weight="700" fill="${color}">${text}</text></g>`;
}

function tile(e, x, y, w, h, sosIcon) {
  const [color, icon] = TILES[e.item];
  const cx = x + w / 2, cy = y + h / 2, side = Math.min(w, h);
  let face;
  if (e.item === 'SOS') {
    const ring = side * 0.85;
    face = `<circle cx="${cx}" cy="${cy}" r="${ring * 0.4625}" fill="none" stroke="#fff" stroke-opacity=".25" stroke-width="${ring * 0.075}"/>` +
      (SOS_ART[sosIcon] ? art(SOS_ART[sosIcon], cx, cy, ring * 0.62)
        : `<text x="${cx}" y="${cy + ring * 0.114}" font-size="${ring * 0.32}" font-weight="900" fill="#fff" text-anchor="middle">SOS</text>`);
  } else {
    face = art(icon, cx, cy, side * (e.size === 'SMALL' && !/^(CAMERA|PHOTOS|NEWS)$/.test(e.item) ? 0.65 : 0.55));
  }
  return `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${Math.min(28, side / 2)}" fill="${color}"/>${face}`;
}

/**
 * Dibuja la pantalla principal tal como la verá la persona. Devuelve { src, tight }: la imagen
 * (para un <img>: así el tamaño de letra de Android no la cambia) y si algún botón se queda tan
 * bajo que apenas se ve.
 */
export function homePreview({ layout, sosIcon, battery: level, locale, now = new Date(), phone = PHONE }) {
  const { width, height, statusBar } = phone;
  const rows = toRows(layout);
  const natural = row => !isButton(row[0]) ? (row[0].item === 'CLOCK' ? CLOCK_HEIGHT : BATTERY_HEIGHT) : SMALL_ROW;
  // Como en Android: primero las filas de alto fijo, y las demás se reparten lo que sobra.
  let free = height - statusBar - 2 * GAP - GAP * (rows.length - 1);
  const heights = rows.map(row => {
    if (stretches(row)) return null;
    const h = Math.max(0, Math.min(natural(row), free));
    free -= h;
    return h;
  });
  const share = Math.max(0, free) / (heights.filter(h => h === null).length || 1);

  const inner = width - 2 * GAP, cx = width / 2;
  let y = statusBar + GAP, tight = false, body = '';
  rows.forEach((row, i) => {
    const h = heights[i] ?? share;
    if (row[0].item === 'CLOCK') body += clock(y, cx, now, locale);
    else if (row[0].item === 'BATTERY') body += battery(y, cx, level || { percent: 80 });
    else {
      tight ||= h < TOO_LOW;
      const w = (inner - GAP * (row.length - 1)) / row.length;
      if (h > 0) row.forEach((e, n) => { body += tile(e, GAP + n * (w + GAP), y, w, h, sosIcon); });
    }
    y += h + GAP;
  });
  const image = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" width="${width}" height="${height}" font-family="Roboto, system-ui, 'Segoe UI', sans-serif"><rect width="100%" height="100%" fill="#101418"/>${body}</svg>`;
  return { src: 'data:image/svg+xml,' + encodeURIComponent(image), tight };
}

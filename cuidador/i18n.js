// LlamaditApp · idiomas de la web del cuidador. Copyright (C) 2026 alvsanmun. Licencia AGPLv3.
//
// Los textos se escriben en castellano en el código, con tr`Hola, ${nombre}`. La traducción se
// busca en i18n/<idioma>.js por el texto en castellano, con {0}, {1}… en lugar de cada hueco.
// Si falta una traducción sale en castellano.

export const LANGS = {
  es: 'Español', en: 'English', ca: 'Català', gl: 'Galego', eu: 'Euskara',
  pt: 'Português', fr: 'Français', it: 'Italiano', de: 'Deutsch'
};

const native = window.LlamaditApp;

function detect() {
  const wanted = [
    native?.language ? native.language() : localStorage.getItem('lang'),
    ...(navigator.languages || [navigator.language])
  ];
  return wanted.map(x => (x || '').slice(0, 2).toLowerCase()).find(x => LANGS[x]) || 'en';
}

export const LANG = detect();
/** Para fechas y números. */
export const LOCALE = { es: 'es-ES', pt: 'pt-PT', en: 'en-GB' }[LANG] || LANG;

const texts = LANG === 'es' ? {} : await import(`./i18n/${LANG}.js`).then(m => m.default, () => ({}));

export function tr(strings, ...values) {
  const key = strings.reduce((out, s, i) => out + `{${i - 1}}` + s);
  return (texts[key] ?? key).replace(/\{(\d)\}/g, (_, i) => values[i]);
}

/** Cambia el idioma y vuelve a cargar la página (en la app también cambia sus notificaciones). */
export function setLang(lang) {
  localStorage.setItem('lang', lang);
  if (native?.setLanguage) native.setLanguage(lang);
  else location.reload();
}

document.documentElement.lang = LANG;
document.title = tr`LlamaditApp · Cuidador`;

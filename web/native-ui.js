import { escape } from './operacion.js';

const paths = {
  back: 'M20 12H4m7-7-7 7 7 7',
  forward: 'M4 12h16m-7-7 7 7-7 7',
  down: 'm6 9 6 6 6-6',
  check: 'm5 12 5 5L20 7',
  close: 'm6 6 12 12M18 6 6 18',
  shield: 'M12 22s7-3 7-10V5l-7-3-7 3v7c0 7 7 10 7 10Z',
  flag: 'M4 22V3m0 2c5-5 8 4 16 0v11c-8 4-11-5-16 0',
  person: 'M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2m12-14a4 4 0 1 1-8 0 4 4 0 0 1 8 0Z',
  id: 'M3 5h18v14H3zM7 14h3m-3-4h3m4 0h4m-4 4h4',
  lock: 'M6 11h12v10H6zm2 0V7a4 4 0 1 1 8 0v4m-4 4v3',
  eye: 'M2 12s4-6 10-6 10 6 10 6-4 6-10 6-10-6-10-6Zm13 0a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z',
  home: 'M3 3h8v8H3zm10 0h8v5h-8zm0 7h8v11h-8zM3 13h8v8H3z',
  history: 'M4 3h16v18H4zm3 5h5m-5 4h3m-3 4h3m4-2 2 2 3-4',
  cloud: 'M6 19a4 4 0 1 1 1-8 5 5 0 0 1 10-1 4.5 4.5 0 0 1 1 9Z',
  refresh: 'M20 7v5h-5m5-1a8 8 0 1 0-2 7',
  more: 'M12 5h.01M12 12h.01M12 19h.01',
  wave: 'M3 13c3-7 5 7 9 0 4-7 6 7 9 0',
  calendar: 'M3 5h18v16H3zm4-3v6m10-6v6M3 10h18',
  camera: 'M3 7h4l2-3h6l2 3h4v13H3zm13 6a4 4 0 1 1-8 0 4 4 0 0 1 8 0Z'
};

export function icon(name) {
  return `<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${name === 'more' ? 3.5 : 2}" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[name]}"/></svg>`;
}

export function topBar(title, subtitle = '', action = '', back = '#inicio') {
  return `<div class="app-bar">
    ${back ? `<a class="round-button" href="${back}" aria-label="Volver">${icon('back')}</a>` : ''}
    <div class="bar-title"><h1>${title}</h1>${subtitle ? `<p>${subtitle}</p>` : ''}</div>${action}
  </div>`;
}

export function nativeCard(title, content, { subtitle = '', glyph = '', collapsible = false, open = false } = {}) {
  const header = `<span class="native-card-title">${glyph ? icon(glyph) : ''}<span><strong>${title}</strong>${subtitle ? `<small>${subtitle}</small>` : ''}</span></span>`;
  return collapsible ? `<details class="native-card"${open ? ' open' : ''}><summary>${header}${icon('down')}</summary><div class="native-card-body">${content}</div></details>` :
    `<section class="native-card">${header}<div class="native-card-body">${content}</div></section>`;
}

const stepNames = ['Apertura y buceo', 'Inspección de equipos', 'Encuesta de salud', 'Formulario AST', 'Tareas de la faena'];
export function progress(step) {
  return `<section class="step-card" aria-label="Paso ${step} de 5"><div>
    <strong>${stepNames[step - 1]}</strong><span>Paso ${step} de 5</span></div>
    <progress max="5" value="${step}" aria-label="Progreso del prechequeo"></progress>
    ${step < 5 ? `<small>Siguiente: ${stepNames[step]}</small>` : ''}
  </section>`;
}

export function profileLabel(role) {
  return role === 'JEFE' ? 'Jefatura' : 'Supervisor';
}

export function profileHeader(account) {
  return `<div class="home-brand"><span class="app-symbol" aria-hidden="true">AF</span>
    <div><h1>AquaChile</h1><p>Puerto Montt · Operaciones</p></div></div>
  <details class="profile"><summary>${icon('person')}<span>${profileLabel(account.rol)}</span>${icon('down')}</summary>
    <div class="profile-menu"><strong>${escape(account.nombre)}</strong>
      <a href="#buzos">Buzos</a><button id="theme" type="button" class="secondary">Modo claro</button>
      <button id="logout" type="button" class="secondary">Cerrar sesión</button></div></details>`;
}

const storageKey = 'aquaflow-web-faenas-v1';
const stages = ['Apertura', 'Equipos', 'Salud', 'AST', 'Tareas'];
const sample = {
  id: 'demo-001',
  status: 'Finalizada',
  fields: {
    centro: 'Centro Demo Nébula', buzo: 'Buzo Demo Alfa', fecha: '2026-12-02',
    hora: '09:10', supervisor: 'Supervisor Demo', tarea: 'Inspección visual de la red de la jaula 04',
    riesgos: 'Visibilidad reducida en el área de inspección', controles: 'Comunicación con el equipo de superficie'
  },
  close: {
    minutos: '32', profundidad: '12.5', duracion: '36', descenso: '8', ascenso: '6',
    observaciones: 'Inspección visual completada. Revisión de salida registrada en la demostración.'
  }
};

const stageFields = [
  [
    ['centro', 'Centro de cultivo', ['Centro Demo Aurora - Jaula 04', 'Centro Demo Nébula', 'Centro Demo Fiordo Esmeralda']],
    ['buzo', 'Buzo técnico', 'text'], ['fecha', 'Fecha', 'date'], ['hora', 'Hora', 'time'],
    ['supervisor', 'Supervisor', 'text'], ['reserva', 'Buzo de emergencia', 'text']
  ],
  [
    ['aire', 'Suministro de aire', ['Cumple', 'No cumple', 'Observado']],
    ['compresor', 'Filtros del compresor', ['Cumple', 'No cumple', 'Observado']],
    ['personal', 'Equipamiento personal', ['Cumple', 'No cumple', 'Observado']]
  ],
  [
    ['sistolica', 'Presión sistólica (mmHg)', 'number'], ['diastolica', 'Presión diastólica (mmHg)', 'number'],
    ['spo2', 'Saturación de oxígeno (%)', 'number'],
    ['condicion', '¿Se siente apto físicamente?', ['Sí', 'No']]
  ],
  [
    ['riesgos', 'Riesgos identificados', 'textarea'],
    ['controles', 'Medidas de control', 'textarea'],
    ['emergencia', '¿Se revisó el plan de emergencia?', ['Sí', 'No']]
  ],
  [
    ['tarea', 'Descripción de la tarea', 'textarea'],
    ['confirmacion', '¿Se revisó la tarea con el equipo?', ['Sí', 'No']]
  ]
];

const closeFields = [
  ['minutos', 'Tiempo de fondo (min)', 'number'], ['profundidad', 'Profundidad máxima (m)', 'number'],
  ['duracion', 'Duración total (min)', 'number'], ['descenso', 'Descenso máximo (m/min)', 'number'],
  ['ascenso', 'Ascenso máximo (m/min)', 'number'], ['observaciones', 'Observaciones de salida', 'textarea']
];

const app = document.querySelector('#app');
const theme = document.querySelector('#theme');
const notice = document.querySelector('#notice');
const dateFormat = new Intl.DateTimeFormat('es-CL', { dateStyle: 'medium', timeZone: 'UTC' });
const numberFormat = new Intl.NumberFormat('es-CL');
let noticeTimer;
let records = [];
let storageUnavailable = false;

try {
  const stored = JSON.parse(localStorage.getItem(storageKey) || '[]');
  if (Array.isArray(stored)) records = stored.filter(item => item?.id && item.fields);
  document.documentElement.dataset.theme = localStorage.getItem('aquaflow-web-tema') === 'light' ? 'light' : 'dark';
} catch {
  storageUnavailable = true;
}

function notify(message) {
  notice.textContent = message;
  clearTimeout(noticeTimer);
  noticeTimer = setTimeout(() => { notice.textContent = ''; }, 4500);
}

function store(record) {
  const updated = [record, ...records.filter(item => item.id !== record.id)];
  try {
    localStorage.setItem(storageKey, JSON.stringify(updated));
    records = updated;
    return true;
  } catch {
    notify('No se pudo guardar en este navegador.');
    return false;
  }
}

function syncThemeLabel() {
  theme.textContent = document.documentElement.dataset.theme === 'light' ? 'Modo oscuro' : 'Modo claro';
}

theme.addEventListener('click', () => {
  const next = document.documentElement.dataset.theme === 'light' ? 'dark' : 'light';
  document.documentElement.dataset.theme = next;
  try { localStorage.setItem('aquaflow-web-tema', next); } catch { /* Solo para esta visita. */ }
  syncThemeLabel();
});

function escapeHtml(value = '') {
  return String(value).replace(/[&<>"']/g, character => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[character]);
}

function displayDate(value) {
  const date = new Date(value || '');
  return Number.isNaN(date.getTime()) ? 'Fecha pendiente' : dateFormat.format(date);
}

function heading(title, description, action = '') {
  return `<section class="page-head"><div><h1>${title}</h1><p class="muted">${description}</p></div>${action}</section>`;
}

function metrics(record) {
  return `<dl class="metrics">
    <div><dt>Tiempo de fondo</dt><dd>${numberFormat.format(record.close.minutos)} <small>min</small></dd></div>
    <div><dt>Profundidad máxima</dt><dd>${numberFormat.format(record.close.profundidad)} <small>m</small></dd></div>
  </dl>`;
}

function card(record) {
  const { fields } = record;
  const isSample = record.id === sample.id;
  return `<article class="panel stack">
    <div class="row"><h2>${isSample ? 'Faena de demostración' : escapeHtml(fields.centro || 'Centro por completar')}</h2><span class="pill">${escapeHtml(record.status)}</span></div>
    <div><h3>${escapeHtml(fields.buzo || 'Buzo por asignar')}</h3>
      <p class="muted">${escapeHtml(fields.centro || 'Centro por completar')} · ${displayDate(fields.fecha)}</p></div>
    ${record.close ? metrics(record) : ''}
    <div><a class="button secondary" href="#faena/${encodeURIComponent(record.id)}">${record.status === 'Borrador' ? 'Retomar borrador' : 'Ver detalle'}</a></div>
  </article>`;
}

function home() {
  const latest = records.find(record => record.close) || sample;
  const drafts = records.filter(record => record.status === 'Borrador').length;
  app.innerHTML = heading('Panel operativo', 'Registra y consulta las faenas de buceo en esta demostración.', '<a class="button" href="#nueva">Nueva faena</a>') +
    `<div class="grid">${card(latest)}
      <aside class="panel stack">
        <h2>Continuar el trabajo</h2>
        <div class="row line"><span>Borradores</span><a href="#borradores">${drafts} pendientes</a></div>
        <div class="row line"><span>Bitácora de inmersión</span><a href="#historial">Ver historial</a></div>
      </aside>
    </div>`;
}

function list(drafts) {
  const entries = drafts ? records.filter(record => record.status === 'Borrador') :
    [...records.filter(record => record.status !== 'Borrador'), sample];
  app.innerHTML = heading(drafts ? 'Borradores' : 'Historial',
    drafts ? 'Retoma los registros guardados en este navegador.' : 'Consulta las faenas y su bitácora.') +
    (entries.length ? `<div class="grid">${entries.map(card).join('')}</div>` :
      '<div class="panel stack"><h2>Sin borradores pendientes</h2><div><a class="button" href="#nueva">Nueva faena</a></div></div>');
}

function field([key, label, type], values, required = false) {
  const value = escapeHtml(values[key]);
  const attrs = `name="${key}"${required ? ' required' : ''}`;
  if (Array.isArray(type)) {
    const options = type.map(option => `<option${option === values[key] ? ' selected' : ''}>${escapeHtml(option)}</option>`).join('');
    return `<label>${label}<select ${attrs}><option value="">Seleccionar</option>${options}</select></label>`;
  }
  if (type === 'textarea') return `<label class="full">${label}<textarea ${attrs} rows="3">${value}</textarea></label>`;
  const numeric = type === 'number' ? ' min="0.1" step="any"' : '';
  return `<label>${label}<input type="${type}" ${attrs}${numeric} value="${value}"></label>`;
}

function formValues(form) {
  return Object.fromEntries([...new FormData(form)].map(([key, value]) => [key, value.trim()]));
}

function editor(record) {
  const step = Math.max(0, Math.min(stages.length - 1, record.step || 0));
  const last = step === stages.length - 1;
  app.innerHTML = heading('Apertura de faena', 'Registro de demostración') +
    `<form id="editor" class="panel stack">
      <ol class="progress" aria-label="Pasos de la faena">${stages.map((name, index) =>
        `<li${step === index ? ' aria-current="step"' : ''}>${name}</li>`).join('')}</ol>
      <h2>${stages[step]}</h2>
      <div class="fields">${stageFields[step].map(definition => field(definition, record.fields, true)).join('')}</div>
      <div class="row">
        ${step > 0 ? '<button class="secondary" type="button" id="previous">Atrás</button>' : '<a href="#inicio">Volver al inicio</a>'}
        <div class="row"><button id="save" class="secondary" type="button">Guardar borrador</button>
          <button type="submit">${last ? 'Guardar faena' : 'Continuar'}</button></div>
      </div>
    </form>`;
  const form = app.querySelector('#editor');
  const current = () => ({ ...record, fields: { ...record.fields, ...formValues(form) } });
  app.querySelector('#save').onclick = () => {
    if (store(current())) {
      location.hash = 'borradores';
      notify('Borrador guardado.');
    }
  };
  app.querySelector('#previous')?.addEventListener('click', () => editor({ ...current(), step: step - 1 }));
  form.onsubmit = event => {
    event.preventDefault();
    const updated = current();
    if (!last) { editor({ ...updated, step: step + 1 }); return; }
    if (store({ ...updated, status: 'Registrada' })) {
      const destination = `#faena/${encodeURIComponent(record.id)}`;
      if (location.hash === destination) render();
      else location.hash = destination;
      notify('Faena guardada en este navegador.');
    }
  };
}

function detail(record) {
  const { fields, close } = record;
  const info = [
    ['Centro', fields.centro], ['Buzo técnico', fields.buzo], ['Supervisor', fields.supervisor],
    ['Fecha y hora', `${displayDate(fields.fecha)} · ${fields.hora || 'Hora pendiente'}`],
    ['Tarea', fields.tarea], ['Riesgos', fields.riesgos], ['Medidas de control', fields.controles]
  ].filter(([, value]) => value);
  app.innerHTML = heading(record.id === sample.id ? 'Faena de demostración' : 'Detalle de faena',
    escapeHtml(record.status), '<a class="button secondary" href="#historial">Volver al historial</a>') +
    `<div class="grid">
      <section class="panel stack"><h2>Datos de la faena</h2>
        ${info.map(([label, value]) => `<div class="line"><h3>${label}</h3><p class="muted">${escapeHtml(value)}</p></div>`).join('')}
      </section>
      <section class="panel stack"><h2>Bitácora de inmersión</h2>
        ${close ? `${metrics(record)}
          <p>Duración total · ${numberFormat.format(close.duracion)} min</p>
          <p>Descenso máximo · ${numberFormat.format(close.descenso)} m/min</p>
          <p>Ascenso máximo · ${numberFormat.format(close.ascenso)} m/min</p>
          <p class="muted">${escapeHtml(close.observaciones)}</p>` :
        `<form id="close" class="stack"><div class="fields">${closeFields.map(definition => field(definition, {}, true)).join('')}</div>
          <p class="error" id="close-error" role="alert"></p><button type="submit">Guardar cierre de demostración</button></form>`}
      </section>
    </div>`;
  app.querySelector('#close')?.addEventListener('submit', event => {
    event.preventDefault();
    const measurements = formValues(event.currentTarget);
    if (Number(measurements.minutos) > Number(measurements.duracion)) {
      app.querySelector('#close-error').textContent = 'El tiempo de fondo debe ser menor o igual a la duración total.';
      return;
    }
    const updated = { ...record, close: measurements, status: 'Finalizada' };
    if (store(updated)) {
      detail(updated);
      notify('Cierre guardado en este navegador.');
    }
  });
}

function render() {
  const path = location.hash.slice(1) || 'inicio';
  document.querySelectorAll('nav a').forEach(link => {
    if (link.hash === `#${path}`) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  if (path === 'historial' || path === 'borradores') list(path === 'borradores');
  else if (path === 'nueva') editor({ id: crypto.randomUUID(), status: 'Borrador', step: 0, fields: {} });
  else if (path.startsWith('faena/')) {
    const id = path.slice('faena/'.length);
    const record = id === sample.id ? sample : records.find(item => encodeURIComponent(item.id) === id);
    if (record?.status === 'Borrador') editor(record);
    else if (record) detail(record);
    else app.innerHTML = heading('Faena no encontrada', 'El registro no está disponible en este navegador.', '<a class="button" href="#historial">Ir al historial</a>');
  } else home();
  window.scrollTo(0, 0);
}

window.addEventListener('hashchange', render);
syncThemeLabel();
render();
if (storageUnavailable) notify('No se pudo leer el almacenamiento local.');

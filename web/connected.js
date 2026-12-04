import { aperturaCampos, categorias, camposExpediente, equipos, escape, field, group,
  leerApertura, leerExpediente, leerSalud, pasosAstCampos, prepararFoto, saludCampos, tareasCampos } from './operacion.js';
import { pronosticoMaritimo, pronosticoUbicacion } from './meteorologia.js';

const app = document.querySelector('#app');
const nav = document.querySelector('#navigation');
const theme = document.querySelector('#theme');
const notice = document.querySelector('#notice');
const number = new Intl.NumberFormat('es-CL');
const emptyExpediente = { checklist: [], tareas: [] };
let credentials;
let user;
let navigation = 0;
let noticeTimer;
let images = [];

function themeLabel() {
  theme.textContent = document.documentElement.dataset.theme === 'light' ? 'Modo oscuro' : 'Modo claro';
}
try { document.documentElement.dataset.theme = localStorage.getItem('aquaflow-web-tema') || 'dark'; } catch {}
themeLabel();
theme.onclick = () => {
  const next = document.documentElement.dataset.theme === 'light' ? 'dark' : 'light';
  document.documentElement.dataset.theme = next;
  try { localStorage.setItem('aquaflow-web-tema', next); } catch {}
  themeLabel();
};

function notify(text) {
  notice.textContent = text;
  clearTimeout(noticeTimer);
  noticeTimer = setTimeout(() => { notice.textContent = ''; }, 4500);
}

async function api(route, { method = 'GET', data, query = {}, blob = false, authorization = credentials } = {}) {
  const params = new URLSearchParams({ ruta: route, ...query });
  const headers = { Authorization: authorization };
  let body = data;
  if (data && !(data instanceof FormData)) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(data);
  }
  let response;
  try { response = await fetch('/api/aquaflow?' + params, { method, headers, body, cache: 'no-store' }); }
  catch { throw new Error('No se pudo conectar con AquaFlow.'); }
  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    const failure = new Error(error.detail || (response.status === 401 ? 'Usuario o contraseña incorrectos.' : `No se pudo completar la operación (${response.status}).`));
    failure.status = response.status;
    throw failure;
  }
  if (response.status === 204) return null;
  return blob ? response.blob() : response.json();
}

function go(path) {
  if (location.hash === '#' + path) render();
  else location.hash = path;
}

function title(main, subtitle = '', button = '') {
  return `<header class="page-head"><div><h1>${main}</h1>${subtitle ? `<p class="muted">${subtitle}</p>` : ''}</div>${button}</header>`;
}

function bind(form, handler) {
  form.onsubmit = async event => {
    event.preventDefault();
    const error = form.querySelector('[role="alert"]');
    const buttons = [...form.querySelectorAll('button')];
    if (error) error.textContent = '';
    buttons.forEach(button => { button.disabled = true; });
    try { await handler(new FormData(form), event.submitter); }
    catch (failure) {
      if (error) error.textContent = failure.message;
      else notify(failure.message);
    } finally {
      buttons.forEach(button => { button.disabled = false; });
    }
  };
}

const errorArea = '<p class="form-error error" role="alert"></p>';

function login() {
  nav.textContent = '';
  app.innerHTML = `<section class="access"><img class="access-logo" src="logo-aquachile.png" alt="AquaChile" width="220">
    <form class="panel stack" id="login"><h1>Ingreso de credenciales</h1>
      <label>Usuario<input name="username" autocomplete="username" autocapitalize="none" maxlength="80" required></label>
      <label>Contraseña<input type="password" name="password" autocomplete="current-password" maxlength="120" required></label>
      ${errorArea}<button>Ingresar</button>
    </form><p><a href="demo.html">Explorar la demostración</a></p></section>`;
  bind(app.querySelector('#login'), async values => {
    const raw = `${values.get('username').trim()}:${values.get('password')}`;
    const encoded = 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(raw)));
    const account = await api('/sesion', { authorization: encoded });
    if (!['JEFE', 'SUPERVISOR'].includes(account.rol)) throw new Error('El perfil no tiene acceso a AquaFlow.');
    credentials = encoded;
    user = account;
    go('inicio');
  });
}

function menu(path) {
  const entries = [['inicio', 'Inicio'], ['historial', 'Historial'], ['borradores', 'Borradores'], ['buzos', 'Buzos']];
  nav.innerHTML = entries.filter(([key]) => key !== 'borradores' || user.rol === 'SUPERVISOR')
    .map(([key, label]) => `<a href="#${key}"${key === path ? ' aria-current="page"' : ''}>${label}</a>`).join('') +
    '<button class="secondary" id="logout" type="button">Salir</button>';
  nav.querySelector('#logout').onclick = () => {
    credentials = undefined;
    user = undefined;
    go('ingreso');
  };
}

function estado(exp) {
  if (exp.bitacora || exp.apertura.cierre) return 'Finalizada';
  if (exp.inicio) return 'En ejecución';
  if (exp.decision?.resultado === 'AUTORIZADA') return 'Por iniciar';
  if (exp.decision?.resultado === 'RECHAZADA') return 'Rechazada';
  return exp.publicado ? 'Por decidir' : 'Borrador';
}

function mediciones(value) {
  if (!value) return '';
  return `<dl class="metrics"><div><dt>Tiempo de fondo</dt><dd>${number.format(value.tiempoFondoMinutos)} <small>min</small></dd></div>
    <div><dt>Profundidad máxima</dt><dd>${number.format(value.profundidadMaximaMetros)} <small>m</small></dd></div></dl>`;
}

function record(exp, label) {
  const { id, datos, cierre } = exp.apertura;
  return `<article class="panel stack">
    <div class="row"><h2>${escape(label || datos.centroCultivo)}</h2><span class="pill">${estado(exp)}</span></div>
    <div><h3>${escape(datos.buzoAsignado)}</h3><p class="muted">${escape(datos.centroCultivo)} · ${escape(datos.fecha)} · ${escape(datos.hora)}</p></div>
    ${mediciones(exp.bitacora?.mediciones || cierre)}
    <div><a class="button secondary" href="#faena/${encodeURIComponent(id)}">Ver expediente</a></div>
  </article>`;
}

async function listar(path, current) {
  const aperturas = await api('/faenas');
  const expedientes = [];
  for (let offset = 0; offset < aperturas.length && current === navigation; offset += 6) {
    const page = await Promise.all(aperturas.slice(offset, offset + 6).map(apertura => consultarExpediente(apertura.id, apertura)));
    expedientes.push(...page);
  }
  if (current !== navigation) return;
  const drafts = expedientes.filter(exp => estado(exp) === 'Borrador');
  if (path === 'inicio') {
    const latest = expedientes.find(exp => exp.bitacora || exp.apertura.cierre) || expedientes[0];
    const newButton = user.rol === 'SUPERVISOR' ? '<a href="#apertura/nueva" class="button">Nueva faena</a>' : '';
    const panel = user.rol === 'JEFE' ? 'Panel de jefatura' : 'Panel operativo';
    app.innerHTML = title(panel, `Sesión de ${escape(user.nombre)}`, newButton) +
      `<div class="grid">${latest ? record(latest, 'Última faena registrada') : '<section class="panel"><h2>Última faena registrada</h2><p>Aún no hay faenas.</p></section>'}
      <aside class="panel stack"><h2>Estado de las faenas</h2>${['Por decidir', 'Por iniciar', 'En ejecución', 'Finalizada']
        .map(status => `<div class="row line"><span>${status}</span><strong>${expedientes.filter(exp => estado(exp) === status).length}</strong></div>`).join('')}
        <div class="stack line"><button type="button" class="secondary" id="forecast">Ver pronóstico de mi ubicación</button><p id="weather" role="status"></p></div></aside></div>`;
    const forecast = app.querySelector('#forecast');
    const weather = app.querySelector('#weather');
    forecast.onclick = async () => {
      forecast.disabled = true;
      weather.textContent = 'Consultando Open-Meteo…';
      try {
        const result = await pronosticoUbicacion();
        const labels = [];
        if (Number.isFinite(result.current?.temperature_2m)) labels.push(`${number.format(result.current.temperature_2m)} °C`);
        if (Number.isFinite(result.current?.wind_speed_10m)) labels.push(`Viento ${number.format(result.current.wind_speed_10m)} kn`);
        if (Number.isFinite(result.daily?.precipitation_probability_max?.[0])) labels.push(`Lluvia ${result.daily.precipitation_probability_max[0]} %`);
        weather.textContent = labels.join(' · ') || 'Pronóstico no disponible.';
      } catch (error) { weather.textContent = error.message; }
      finally { forecast.disabled = false; }
    };
    return;
  }
  const pending = path === 'borradores';
  const entries = pending ? drafts : expedientes.filter(exp => estado(exp) !== 'Borrador');
  app.innerHTML = title(pending ? 'Borradores' : 'Historial de faenas') +
    (entries.length ? `<div class="panel stack"><div class="fields">
      <label>Buscar por buzo o centro<input id="search" type="search"></label>
      ${field('dateFilter', 'Fecha de faena', { type: 'date', required: false })}
      ${pending ? '' : field('statusFilter', 'Estado', { type: ['Por decidir', 'Por iniciar', 'En ejecución', 'Finalizada', 'Rechazada'].map(value => [value, value]), required: false })}
      </div>
      <div id="results" class="grid">${entries.map(exp => record(exp)).join('')}</div></div>` :
      `<section class="panel"><p>${pending ? 'Sin borradores pendientes.' : 'Aún no hay faenas registradas.'}</p></section>`);
  const search = app.querySelector('#search');
  const dateFilter = app.querySelector('[name="dateFilter"]');
  const statusFilter = app.querySelector('[name="statusFilter"]');
  const filter = () => {
    const query = search.value.trim().toLocaleLowerCase('es-CL');
    const date = dateFilter.value.split('-').reverse().join('/');
    const status = statusFilter?.value;
    app.querySelector('#results').innerHTML = entries.filter(exp => {
      const { centroCultivo, buzoAsignado, fecha } = exp.apertura.datos;
      return (!date || fecha === date) && (!status || estado(exp) === status) &&
        [centroCultivo, buzoAsignado].some(value => value.toLocaleLowerCase('es-CL').includes(query));
    }).map(exp => record(exp)).join('') || '<p>Sin resultados.</p>';
  };
  for (const control of [search, dateFilter, statusFilter]) control?.addEventListener('input', filter);
}

async function consultarExpediente(id, apertura) {
  const root = '/faenas/' + id;
  try { return await api(root + '/expediente'); }
  catch (error) {
    if (error.status !== 404) throw error;
    return { apertura: apertura || await api(root), version: 0, fotos: [], publicado: false };
  }
}

async function editarApertura(id, current) {
  const [buzos, existing] = await Promise.all([api('/buzos'), id ? api(`/faenas/${id}`) : null]);
  if (current !== navigation) return;
  const choices = buzos.filter(buzo => buzo.activo || [existing?.datos.buzoId, existing?.datos.buzoEmergencia?.id].includes(buzo.id));
  const target = id || crypto.randomUUID();
  let meteorologia = existing?.datos.meteorologia || null;
  let centroConsultado = existing?.datos.centroId;
  app.innerHTML = title('Apertura de faena') + `<form id="opening" class="panel stack">
    ${aperturaCampos(existing?.datos || {}, choices)}
    <div class="stack"><button type="button" class="secondary" id="marine">Consultar pronóstico marítimo</button><p id="marine-result" role="status"></p></div>
    ${errorArea}<button>Guardar y continuar al checklist</button></form>`;
  const form = app.querySelector('#opening');
  const marine = form.querySelector('#marine');
  const marineResult = form.querySelector('#marine-result');
  const centro = form.elements.namedItem('centro');
  marine.onclick = async () => {
    const id = centro.value;
    marine.disabled = true;
    marineResult.textContent = 'Consultando Open-Meteo…';
    try {
      const result = await pronosticoMaritimo(id);
      if (id !== centro.value) return;
      meteorologia = result;
      centroConsultado = id;
      const ola = result.alturaOla == null ? '' : `Olas ${number.format(result.alturaOla)} m`;
      const periodo = result.periodoOla == null ? '' : `Período ${number.format(result.periodoOla)} s`;
      const temperatura = result.temperaturaSuperficial == null ? '' : `Agua ${number.format(result.temperaturaSuperficial)} °C`;
      marineResult.textContent = [ola, periodo, temperatura].filter(Boolean).join(' · ') || 'Sin mediciones disponibles.';
    } catch (error) { if (id === centro.value) marineResult.textContent = error.message; }
    finally { marine.disabled = false; }
  };
  centro.onchange = () => { marineResult.textContent = ''; };
  bind(form, async values => {
    const data = leerApertura(values, choices, existing?.datos);
    data.meteorologia = data.centroId === centroConsultado ? meteorologia : null;
    await api(`/faenas/${target}`, { method: 'PUT', data });
    go('faena/' + target);
  });
}

function resumen(exp) {
  const { datos, supervisorACargo } = exp.apertura;
  const pre = exp.prechequeo;
  const items = [
    ['Centro', datos.centroCultivo], ['Buzo técnico', datos.buzoAsignado],
    ['Buzo de emergencia', datos.buzoEmergencia?.nombre], ['Supervisor', supervisorACargo],
    ['Fecha y hora', `${datos.fecha} · ${datos.hora}`],
    ['Tipo de tarea', pre?.ast?.tipologia], ['Decisión', exp.decision?.resultado], ['Motivo', exp.decision?.motivo]
  ];
  return `<section class="panel stack"><h2>Datos operativos</h2>${items.filter(([, value]) => value)
    .map(([label, value]) => `<div class="row line"><strong>${label}</strong><span>${escape(value)}</span></div>`).join('')}</section>`;
}

function semaforo(exp) {
  const state = exp.semaforo;
  if (!state) return '';
  const messages = [...state.bloqueos, ...state.observaciones];
  return `<section class="panel stack"><div class="row"><h2>Resultado del prechequeo</h2><span class="chip">${escape(state.nivel)}</span></div>
    ${messages.length ? `<ul class="readonly-list">${messages.map(msg => '<li>' + escape(msg) + '</li>').join('')}</ul>` : '<p>Sin observaciones registradas.</p>'}</section>`;
}

function expedienteLectura(exp) {
  const pre = exp.prechequeo;
  if (!pre) return '';
  const items = pre.checklist.map(item => [equipos.find(([id]) => id === item.equipo)?.[1] || item.equipo, item.estado]);
  const health = [pre.saludInicial && ['Salud inicial', pre.saludInicial], pre.saludReserva?.encuesta && ['Salud de reserva', pre.saludReserva.encuesta]];
  return `<section class="panel stack"><h2>Prechequeo</h2>
    ${items.map(([name, status]) => `<div class="row line"><span>${escape(name)}</span><strong>${escape(status)}</strong></div>`).join('')}
    ${health.filter(Boolean).map(([label, value]) => `<div class="row line"><strong>${label}</strong><span>${escape(value.sistolica)}/${escape(value.diastolica)} mmHg · SpO₂ ${escape(value.saturacion)} %</span></div>`).join('')}
    ${(pre.ast?.pasos || []).map(step => `<div class="line"><strong>${escape(step.tarea)}</strong><p>${escape(step.peligro)} · ${escape(step.control)}</p></div>`).join('')}
    ${pre.tareas.map(task => `<div class="line"><strong>${escape(task.descripcion)}</strong><p>${escape(task.riesgos)}</p></div>`).join('')}
    </section>`;
}

function evidencia(exp, editable) {
  if (!exp.prechequeo && !exp.fotos.length) return '';
  const kinds = exp.apertura.datos.buzoEmergencia ? [['CAPTURA', 'Buzo técnico'], ['RESERVA', 'Buzo de emergencia'], ['REFERENCIA', 'Referencia']]
    : [['CAPTURA', 'Buzo técnico'], ['REFERENCIA', 'Referencia']];
  return `<section class="panel stack"><h2>Evidencias fotográficas</h2>
    ${equipos.map(([id, name]) => `<div class="stack line"><h3>${name}</h3>${kinds.map(([key, label]) => {
      const hasPhoto = exp.fotos.some(photo => photo.equipo === id && photo.tipo === key);
      return `<div class="row"><span>${label}</span>
        ${hasPhoto ? `<button type="button" class="secondary" data-image="${id}/${key}">Ver foto</button>` : ''}
        ${editable ? `<label>Seleccionar foto<input data-photo="${id}/${key}" type="file" accept="image/*" capture="environment"></label>` : ''}
      </div>`;
    }).join('')}</div>`).join('')}<div id="photo-view"></div></section>`;
}

function cierre(exp) {
  const book = exp.bitacora;
  const measurements = book?.mediciones || exp.apertura.cierre;
  if (!measurements) return '';
  return `<section class="panel stack"><h2>Bitácora de inmersión</h2>${mediciones(measurements)}
    ${book ? `<p>Duración total · ${number.format(book.duracionMinutos)} min</p><p>${escape(book.observaciones)}</p>` : ''}
    <p>Descenso máximo · ${number.format(measurements.descensoMaximo)} m/min</p>
    <p>Ascenso máximo · ${number.format(measurements.ascensoMaximo)} m/min</p>
    ${(book?.alertas || []).map(alert => `<div class="row line">
      <span>${escape(alert.tipo)} · ${number.format(alert.velocidad)} m/min</span>
      ${alert.revisadaEn ? '<span>Revisada</span>' : user.rol === 'JEFE' ? `<button type="button" data-alert="${escape(alert.tipo)}">Revisar alerta</button>` : '<span>Pendiente de revisión</span>'}
    </div>`).join('')}</section>`;
}

function cierreForm() {
  const positive = { type: 'number', min: 1, step: '1' };
  const decimal = { type: 'number', min: 0.1, step: 'any' };
  return `<form id="close" class="panel stack"><h2>Cierre de faena</h2><div class="fields">
    ${field('duracionMinutos', 'Duración total (min)', positive)}
    ${field('tiempoFondoMinutos', 'Tiempo de fondo (min)', positive)}
    ${field('profundidadMaximaMetros', 'Profundidad máxima (m)', decimal)}
    ${field('descensoMaximo', 'Descenso máximo (m/min)', decimal)}
    ${field('ascensoMaximo', 'Ascenso máximo (m/min)', decimal)}
    ${field('origen', 'Origen de las mediciones', { type: [['MANUAL','Registro manual'], ['CENSUS','Lectura de Census']] })}
    ${field('observaciones', 'Observaciones', { type: 'textarea' })}</div>
    ${group('Encuesta de salud de salida', saludCampos('salida-'))}
    ${field('revisionSalida', 'Confirmo la revisión de salida', { type: 'checkbox' })}
    ${errorArea}<button>Confirmar cierre</button></form>`;
}

function consultaTablas() {
  const resource = 'https://www.directemar.cl/directemar/site/docs/20210827/20210827121836/8330_1_160821_directemar.pdf';
  return `<section class="panel stack"><h2>Tablas de descompresión</h2><div class="row">
    <a href="${resource}#page=2" target="_blank" rel="noopener">Tabla americana</a>
    <a href="${resource}#page=39" target="_blank" rel="noopener">Tabla española</a>
  </div></section>`;
}

async function detalle(id, current) {
  const root = '/faenas/' + id;
  let exp = await consultarExpediente(id);
  if (current !== navigation) return;
  const owner = user.rol === 'SUPERVISOR' && exp.apertura.supervisorACargo === user.nombre;
  const editable = owner && !exp.publicado && !exp.decision && !exp.apertura.cierre;
  const showDecision = user.rol === 'JEFE' && exp.publicado && !exp.decision;
  const start = owner && exp.decision?.resultado === 'AUTORIZADA' && !exp.inicio && !exp.apertura.cierre;
  const canClose = owner && exp.inicio && !exp.bitacora && !exp.apertura.cierre;
  const data = exp.prechequeo || emptyExpediente;
  const opening = editable && exp.version === 0 ? `<a class="button secondary" href="#apertura/${id}">Editar apertura</a>` : '';
  const preForm = editable ? `<form id="precheck" class="panel stack"><h2>Prechequeo</h2>
    ${camposExpediente({ ...data, tareas: data.tareas.length ? data.tareas : [{}] }, exp.apertura.datos.buzoEmergencia)}
    <div id="extra-tasks" class="stack"></div><button type="button" class="secondary" id="add-task">Agregar tarea</button>
    ${errorArea}<div class="row"><button class="secondary" name="guardar">Guardar borrador</button>
    <button name="publicar">Enviar a jefatura</button></div></form>` : expedienteLectura(exp);
  const decision = showDecision ? `<form class="panel stack" id="decision"><h2>Decisión de jefatura</h2>
    ${field('motivo','Motivo de la decisión', { type: 'textarea' })}${errorArea}
    <div class="row"><button class="secondary" value="RECHAZADA">Rechazar</button><button value="AUTORIZADA">Autorizar</button></div></form>` : '';
  const print = !editable ? '<button type="button" id="print" class="secondary">Imprimir / Guardar PDF</button>' : '';
  app.innerHTML = title('Expediente de faena', estado(exp), opening + print) + `<div class="grid">
    <div class="stack">${resumen(exp)}${preForm}${decision}${start ? '<div><button id="start">Iniciar faena</button></div>' : ''}${canClose ? cierreForm() : ''}</div>
    <div class="stack">${semaforo(exp)}${cierre(exp)}${evidencia(exp, editable)}${consultaTablas()}</div></div>`;

  let taskIndex = Math.max(1, data.tareas.length);
  let astIndex = data.ast?.pasos.length || 0;
  const astButton = app.querySelector('#add-ast-step');
  if (astButton) astButton.onclick = () => {
    if (astIndex >= 50) return;
    app.querySelector('#ast-steps').insertAdjacentHTML('beforeend', pasosAstCampos([{}], astIndex++));
  };
  const taskButton = app.querySelector('#add-task');
  if (taskButton) taskButton.onclick = () => {
    if (taskIndex >= 50) return;
    app.querySelector('#extra-tasks').insertAdjacentHTML('beforeend', tareasCampos([{}], taskIndex++));
  };
  const pre = app.querySelector('#precheck');
  const printButton = app.querySelector('#print');
  if (printButton) printButton.onclick = () => window.print();
  if (pre) bind(pre, async (values, button) => {
    const payload = leerExpediente(values, data, exp.apertura.datos.buzoEmergencia?.id);
    const publishing = button?.name === 'publicar';
    await api(root + '/expediente', { method: 'PUT', data: payload, query: { version: exp.version, publicar: publishing } });
    notify(publishing ? 'Expediente enviado a jefatura.' : 'Borrador guardado. Ya puedes adjuntar evidencias.');
    render();
  });
  const decisionForm = app.querySelector('#decision');
  if (decisionForm) bind(decisionForm, async (values, button) => {
    if (!button?.value) return;
    await api(root + '/decision', { method: 'POST', query: { version: exp.version },
      data: { resultado: button.value, motivo: values.get('motivo').trim() } });
    notify('Decisión registrada.');
    render();
  });
  const startButton = app.querySelector('#start');
  if (startButton) startButton.onclick = async () => {
    startButton.disabled = true;
    try { await api(root + '/inicio', { method: 'PUT' }); render(); }
    catch (error) { notify(error.message); startButton.disabled = false; }
  };
  const closeForm = app.querySelector('#close');
  if (closeForm) bind(closeForm, async values => {
    const metrics = { cerradoEn: Date.now(), origen: values.get('origen') };
    for (const key of ['tiempoFondoMinutos', 'profundidadMaximaMetros', 'descensoMaximo', 'ascensoMaximo']) metrics[key] = Number(values.get(key));
    const duration = Number(values.get('duracionMinutos'));
    if (duration < metrics.tiempoFondoMinutos) throw new Error('El tiempo de fondo supera la duración total.');
    await api(root + '/bitacora', { method: 'PUT', data: {
      duracionMinutos: duration, observaciones: values.get('observaciones').trim(),
      revisionSalida: values.has('revisionSalida'), saludSalida: leerSalud('salida-', values), mediciones: metrics
    } });
    render();
  });
  app.querySelectorAll('[data-alert]').forEach(button => button.onclick = async () => {
    try { await api(`${root}/bitacora/alertas/${button.dataset.alert}/revision`, { method: 'PUT' }); render(); }
    catch (error) { notify(error.message); }
  });
  const photoView = app.querySelector('#photo-view');
  async function showPhoto(key) {
    try {
      const image = await api(root + '/evidencias/' + key, { blob: true });
      if (current !== navigation) return;
      const element = document.createElement('img');
      element.alt = 'Evidencia fotográfica';
      element.className = 'evidence';
      element.src = URL.createObjectURL(image);
      images.push(element.src);
      photoView.replaceChildren(element);
      photoView.scrollIntoView({ block: 'nearest' });
    } catch (error) { notify(error.message); }
  }
  app.querySelectorAll('[data-image]').forEach(button => button.onclick = () => showPhoto(button.dataset.image));
  const uploads = [...app.querySelectorAll('[data-photo]')];
  uploads.forEach(input => input.onchange = async () => {
    const file = input.files[0];
    if (!file) return;
    uploads.forEach(element => { element.disabled = true; });
    try {
      const data = new FormData();
      data.append('archivo', await prepararFoto(file));
      await api(root + '/evidencias/' + input.dataset.photo, { method: 'PUT', data, query: { version: exp.version } });
      exp = await api(root + '/expediente');
      notify('Evidencia guardada.');
      const photoKey = input.dataset.photo;
      const row = input.closest('.row');
      if (!row.querySelector('button')) {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'secondary';
        button.textContent = 'Ver foto';
        button.onclick = () => showPhoto(photoKey);
        row.append(button);
      }
    } catch (error) { notify(error.message); }
    finally { uploads.forEach(element => { element.disabled = false; }); input.value = ''; }
  });
}

async function buzos(current) {
  const rows = await api('/buzos');
  if (current !== navigation) return;
  const canEdit = user.rol === 'JEFE';
  app.innerHTML = title('Buzos') + `<div class="grid"><section class="panel stack"><h2>Registro de buzos</h2>
    ${rows.map(buzo => `<div class="row line"><div><strong>${escape(buzo.nombre)}</strong><p class="muted">${escape(categorias.find(([id]) => id === buzo.categoria)?.[1])} · ${buzo.activo ? 'Activo' : 'Inactivo'}</p></div>
      ${canEdit ? `<button type="button" class="secondary" data-buzo="${escape(buzo.id)}">Editar</button>` : ''}</div>`).join('')}</section>
    ${canEdit ? '<div id="buzo-form"></div>' : ''}</div>`;
  if (!canEdit) return;
  function edit(buzo = { id: crypto.randomUUID(), activo: true }) {
    const element = app.querySelector('#buzo-form');
    element.innerHTML = `<form class="panel stack"><h2>${buzo.nombre ? 'Editar buzo' : 'Nuevo buzo'}</h2>
      ${field('nombre', 'Nombre', { value: buzo.nombre })}
      ${field('categoria', 'Categoría', { type: categorias, value: buzo.categoria })}
      ${field('activo', 'Activo', { type: 'checkbox', value: buzo.activo, required: false })}${errorArea}
      <div class="row"><button>Guardar ficha</button><button type="button" class="secondary" id="new-buzo">Nueva ficha</button></div></form>`;
    element.querySelector('#new-buzo').onclick = () => edit();
    bind(element.querySelector('form'), async values => {
      await api('/buzos/' + buzo.id, { method: 'PUT', data: {
        nombre: values.get('nombre').trim(), categoria: values.get('categoria'), activo: values.has('activo')
      } });
      notify('Ficha guardada.');
      render();
    });
  }
  edit();
  app.querySelectorAll('[data-buzo]').forEach(button => button.onclick = () => edit(rows.find(buzo => buzo.id === button.dataset.buzo)));
}

async function render() {
  const current = ++navigation;
  images.forEach(url => URL.revokeObjectURL(url));
  images = [];
  if (!user) { login(); return; }
  const [requested, id] = (location.hash.slice(1) || 'inicio').split('/');
  const path = requested === 'ingreso' ? 'inicio' : requested;
  menu(path);
  app.innerHTML = '<p role="status">Cargando AquaFlow…</p>';
  window.scrollTo(0, 0);
  try {
    if (path === 'buzos') await buzos(current);
    else if (path === 'apertura' && user.rol === 'SUPERVISOR') await editarApertura(id === 'nueva' ? null : id, current);
    else if (path === 'faena' && id) await detalle(id, current);
    else await listar(['historial', 'borradores'].includes(path) ? path : 'inicio', current);
  } catch (error) {
    if (current !== navigation) return;
    app.innerHTML = `<section class="panel stack"><h1>No se pudo abrir esta pantalla</h1>
      <p class="error">${escape(error.message)}</p><div class="row"><a href="#inicio">Volver al inicio</a><button id="retry">Reintentar</button></div></section>`;
    app.querySelector('#retry').onclick = render;
  }
}

window.addEventListener('hashchange', render);
render();

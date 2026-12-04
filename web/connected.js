import { aperturaCampos, categorias, camposExpediente, equipos, escape, field, group,
  leerApertura, leerExpediente, leerSalud, pasosAstCampos, prepararFoto, saludCampos, tareasCampos } from './operacion.js';
import { pronosticoMaritimo, pronosticoUbicacion } from './meteorologia.js';
import { icon, nativeCard, profileHeader, progress, topBar } from './native-ui.js';
const demo = new URLSearchParams(location.search).get('demo') === '1';

const app = document.querySelector('#app');
const nav = document.querySelector('#navigation');
const chrome = document.querySelector('#chrome');
const notice = document.querySelector('#notice');
const number = new Intl.NumberFormat('es-CL');
const emptyExpediente = { checklist: [], tareas: [] };
let credentials;
let user;
let navigation = 0;
let noticeTimer;
let images = [];

function themeLabel() {
  const toggle = document.querySelector('[data-theme-toggle]');
  if (toggle) toggle.textContent = document.documentElement.dataset.theme === 'light' ? 'Modo oscuro' : 'Modo claro';
}
try { document.documentElement.dataset.theme = localStorage.getItem('aquaflow-web-tema') || 'dark'; } catch {}
themeLabel();
function toggleTheme() {
  const next = document.documentElement.dataset.theme === 'light' ? 'dark' : 'light';
  document.documentElement.dataset.theme = next;
  try { localStorage.setItem('aquaflow-web-tema', next); } catch {}
  themeLabel();
}

function notify(text) {
  notice.textContent = text;
  clearTimeout(noticeTimer);
  noticeTimer = setTimeout(() => { notice.textContent = ''; }, 4500);
}

async function api(route, { method = 'GET', data, query = {}, blob = false, authorization = credentials } = {}) {
  if (demo) {
    const { demoRequest } = await import('./demo-api.js');
    return demoRequest(route, { method, data, query, authorization });
  }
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
  chrome.textContent = '';
  app.dataset.screen = 'ingreso';
  let profile = 'SUPERVISOR', remembered = '';
  try {
    profile = localStorage.getItem('aquaflow-web-perfil') ?? profile;
    remembered = localStorage.getItem('aquaflow-web-usuario') ?? '';
  } catch {}
  const roles = [['SUPERVISOR','Supervisor de Buceo','Responsable AST, Cuadrilla, etc.','flag'],
    ['JEFE','Jefe de Centro / Prevención','Auditoría Portón, trazabilidad, etc.','shield']];
  app.innerHTML = `<div class="login-view"><div class="login-logo"><img src="logo-aquachile.png" alt="AquaChile"></div>
    <form id="login">
      <fieldset class="login-roles" aria-label="Perfil">${roles.map(([role, label, sub, glyph]) =>
        `<label><input type="radio" name="perfil" value="${role}" ${profile === role ? 'checked' : ''}><span class="role-glyph">${icon(glyph)}</span>
          <span><strong>${label}</strong><small>${sub}</small></span><span class="role-check">${icon('check')}</span></label>`).join('')}</fieldset>
      <div class="login-credentials"><h1>INGRESO DE CREDENCIALES</h1>
        <label><span>USUARIO DEL OPERADOR</span><span class="login-input">${icon('id')}<input name="username" aria-label="Usuario" value="${escape(remembered)}" placeholder="Rol" autocomplete="username" autocapitalize="none" maxlength="80" required></span></label>
        <label><span>CONTRASEÑA</span><span class="login-input">${icon('lock')}<input type="password" name="password" aria-label="Contraseña" placeholder="Contraseña" autocomplete="current-password" maxlength="120" required>
          <button type="button" id="show-password" aria-label="Mostrar contraseña">${icon('eye')}</button></span></label>
        ${errorArea}<label class="check login-remember"><input name="recordar" type="checkbox" ${remembered ? 'checked' : ''}>Recordar usuario</label>
        <button class="login-submit" aria-label="Ingresar">INGRESAR ${icon('forward')}</button>
      </div>
    </form>
    <section class="login-hint"><h2>USUARIOS POR PERFIL</h2><p><strong>Supervisor de Buceo · supervisor<br>Jefe de Centro / Prevención · jefe</strong></p><small>${demo ? 'Contraseña: aquaflow123 · Datos ficticios' : 'Usa la contraseña asignada a tu cuenta.'}</small></section>
    <p class="login-links"><a href="${demo ? '/' : 'demo.html'}">${demo ? 'Volver al acceso conectado' : 'Explorar la demostración'}</a><button data-theme-toggle type="button">Modo claro</button></p></div>`;
  themeLabel();
  app.querySelector('[data-theme-toggle]').onclick = toggleTheme;
  const password = app.querySelector('[name="password"]');
  const eye = app.querySelector('#show-password');
  eye.onclick = () => {
    password.type = password.type === 'password' ? 'text' : 'password';
    eye.setAttribute('aria-label', password.type === 'password' ? 'Mostrar contraseña' : 'Ocultar contraseña');
  };
  bind(app.querySelector('#login'), async values => {
    const raw = `${values.get('username').trim()}:${values.get('password')}`;
    const encoded = 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(raw)));
    const account = await api('/sesion', { authorization: encoded });
    if (!['JEFE', 'SUPERVISOR'].includes(account.rol)) throw new Error('El perfil no tiene acceso a AquaFlow.');
    if (account.rol !== values.get('perfil')) throw new Error('Selecciona el perfil asociado a tu cuenta.');
    try {
      localStorage.setItem('aquaflow-web-perfil', account.rol);
      if (values.has('recordar')) localStorage.setItem('aquaflow-web-usuario', account.nombre);
      else localStorage.removeItem('aquaflow-web-usuario');
    } catch {}
    credentials = encoded;
    user = account;
    go('inicio');
  });
}

function menu(path) {
  app.dataset.screen = path;
  const showTabs = ['inicio', 'historial', 'buzos'].includes(path);
  nav.innerHTML = showTabs ? [['inicio', 'Inicio', 'home'], ['historial', 'Historial', 'history']]
    .map(([key, label, glyph]) => `<a href="#${key}"${key === path ? ' aria-current="page"' : ''}><span>${icon(glyph)}</span><span>${label}</span></a>`).join('') : '';
  chrome.innerHTML = path === 'inicio' ? `<div class="home-chrome">${profileHeader(user)}</div>${demo ? '<div class="demo-strip">Demostración · Datos ficticios</div>' : ''}` :
    topBar({ historial: 'Historial de faenas', borradores: 'Borradores por completar', buzos: 'Buzos', apertura: 'Apertura de faena', faena: 'Detalle de faena' }[path] || 'AquaChile', '', '', path === 'historial' ? '' : '#inicio');
  const toggle = chrome.querySelector('#theme');
  if (toggle) {
    toggle.dataset.themeToggle = '';
    toggle.onclick = toggleTheme;
  }
  themeLabel();
  const logout = chrome.querySelector('#logout');
  if (logout) logout.onclick = () => {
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
  return `<dl class="metrics"><div><dt>TIEMPO FONDO</dt><dd>${number.format(value.tiempoFondoMinutos)} <small>MIN</small></dd></div>
    <div><dt>PROF. MÁX</dt><dd>${number.format(value.profundidadMaximaMetros)} <small>M</small></dd></div></dl>`;
}

function record(exp, label) {
  const { id, datos, cierre } = exp.apertura;
  return `<article class="panel stack last-card">
    <div class="row"><h2 class="record-title">${escape((label || datos.centroCultivo).toLocaleUpperCase('es-CL'))}</h2><span class="record-id">ID: F-${escape(id.slice(0,8).toUpperCase())}</span></div>
    <div class="line record-body"><span class="record-icon">${icon('wave')}</span><div><h3>${escape(datos.buzoAsignado)}</h3>
      <small>${escape(datos.fecha)} · ${escape(datos.hora)} - ${escape(datos.centroCultivo)}</small></div><span class="pill">${estado(exp)}</span></div>
    ${exp.bitacora?.mediciones || cierre ? `<div class="line">${mediciones(exp.bitacora?.mediciones || cierre)}</div>` : ''}
    <div><a class="button secondary" href="#faena/${encodeURIComponent(id)}">${label ? 'Ver Bitácora de Inmersión Completa' : 'Ver expediente'} ${icon('forward')}</a></div>
  </article>`;
}

async function listar(path, current, initialFilter) {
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
    const supervisor = user.rol === 'SUPERVISOR';
    const panel = supervisor ? 'PANEL OPERATIVO' : 'PANEL OPERATIVO · CONTROL DE GESTIÓN';
    app.innerHTML = `<div class="stack"><div class="weather-bar">${icon('cloud')}<p id="weather" role="status">Ver pronóstico de mi ubicación</p>
        <button type="button" id="forecast" aria-label="Ver pronóstico de mi ubicación">${icon('refresh')}</button></div>
      <section class="home-hero"><small>${panel}</small><h2>${supervisor ? `Hola, ${escape(user.nombre.split(' ')[0])}` : 'Hola, Jefe!'}</h2>
        <p>${supervisor ? 'Gestiona la preparación y seguridad de cada faena.' : 'Supervisa faenas en tiempo real, audita pre-chequeos normativos DPR-24 / DS 752 y valida las operaciones pendientes de tu autorización formal.'}</p></section>
      ${supervisor ? nativeCard('Comenzar una faena', `<a href="#apertura/nueva" class="button home-primary">${icon('check')}<span>Nueva faena y checklist AST</span>${icon('forward')}</a>`, { subtitle:'Registra al equipo, las condiciones y los controles previos.' }) : ''}
      ${latest && supervisor ? record(latest, 'Última faena registrada') : supervisor ? nativeCard('Última faena registrada', '<p>Aún no hay faenas registradas.</p>') : ''}
      ${supervisor ? `<div class="stack"><strong>MÓDULOS DE TERRENO</strong>${nativeCard('Borradores por completar',
        `<div class="row"><a href="#borradores">Continuar borradores</a><span class="chip">${drafts.length} pendientes</span></div>`,
        { subtitle:'Continúa con las faenas que guardaste.', glyph:'check' })}</div>` : adminHome(expedientes)}
      </div>`;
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
  const totalMinutes = expedientes.reduce((total, exp) => total + (exp.bitacora?.mediciones?.tiempoFondoMinutos ?? exp.apertura.cierre?.tiempoFondoMinutos ?? 0), 0);
  const stats = pending ? '<div class="section-heading"><h2>Faenas guardadas</h2><p>Retoma la preparación donde la dejaste.</p></div>' :
    `<div class="stack"><div class="history-switch"><strong>${icon('history')} Faenas</strong><a href="#buzos">${icon('person')} Buzos</a></div>
      <div class="history-metrics">${[
        ['TOTAL FAENAS', expedientes.length, 'faenas registradas'],
        ['TIEMPO FONDO', `${Math.floor(totalMinutes / 60)}h ${totalMinutes % 60}m`, 'acumulado'],
        ['ALERTAS DE VELOCIDAD', expedientes.reduce((sum, exp) => sum + (exp.bitacora?.alertas?.length || 0), 0), 'ascenso y descenso'],
        ['BUZOS ACTIVOS', expedientes.filter(exp => estado(exp) === 'En ejecución').length, 'inmersiones en ejecución']
      ].map(([label,value,description]) => `<div class="panel"><small>${label}</small><strong>${value}</strong><small>${description}</small></div>`).join('')}</div></div>`;
  app.innerHTML = stats +
    (entries.length ? `<div class="panel stack"><div class="fields">
      <label>Buscar por buzo o centro<input id="search" type="search" placeholder="Buscar por buzo o jaula…"></label>
      ${field('dateFilter', 'Fecha de faena', { type: 'date', required: false })}
      ${pending ? '' : field('statusFilter', 'Estado', { type: ['Por decidir', 'Por iniciar', 'En ejecución', 'Finalizada', 'Rechazada'].map(value => [value, value]), required: false })}
      </div>
      <strong>BITÁCORA OFICIAL DE INMERSIONES</strong><div id="results" class="grid">${entries.map(exp => record(exp)).join('')}</div></div>` :
      `<section class="panel empty-list"><p>${pending ? 'Sin borradores pendientes.' : 'Aún no hay faenas registradas.'}</p></section>`);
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
  if (statusFilter && initialFilter) {
    const matching = [...statusFilter.options].find(option => encodeURIComponent(option.value) === initialFilter);
    if (matching) { statusFilter.value = matching.value; filter(); }
  }
}

function adminHome(expedientes) {
  const groups = [['Por decidir','Expedientes por revisar'], ['Por iniciar','Autorizadas'], ['En ejecución','En agua / En proceso'], ['Finalizada','Bitácora histórica'], ['Rechazada','Clima o equipos']];
  return `<section class="stack"><h2>Estado de las faenas</h2>
    <p class="muted">Selecciona una tarjeta para consultar y auditar sus faenas en terreno.</p>
    <div class="admin-tiles">${groups.map(([status, caption]) => {
      const count = expedientes.filter(item => estado(item) === status).length;
      return `<a class="panel" href="#historial/${encodeURIComponent(status)}"><strong>${count}</strong><span>${status}</span><small>${caption}</small></a>`;
    }).join('')}</div>${expedientes.filter(item => estado(item) === 'Por decidir').map(item => record(item)).join('')}</section>`;
}

async function consultarExpediente(id, apertura) {
  const root = '/faenas/' + id;
  try { return await api(root + '/expediente'); }
  catch (error) {
    if (error.status !== 404) throw error;
    return { apertura: apertura || await api(root), version: 0, fotos: [], publicado: false };
  }
}

async function editarApertura(id, current, recuperada) {
  const [buzos, existing] = await Promise.all([api('/buzos'), id ? api(`/faenas/${id}`) : null]);
  if (current !== navigation) return;
  const choices = buzos.filter(buzo => buzo.activo || [existing?.datos.buzoId, existing?.datos.buzoEmergencia?.id].includes(buzo.id));
  const target = id || crypto.randomUUID();
  const datosActuales = recuperada || existing?.datos || {};
  let meteorologia = datosActuales.meteorologia || null;
  let centroConsultado = datosActuales.centroId;
  const campos = aperturaCampos(datosActuales, choices);
  const acciones = `<details class="profile opening-menu"><summary aria-label="Opciones de apertura">${icon('more')}</summary>
    <div class="profile-menu"><button class="secondary" type="button" id="recover-opening">Recuperar última apertura</button></div></details>`;
  chrome.innerHTML = topBar('Apertura de faena', escape(datosActuales.centroCultivo || 'Centro sin asignar'), acciones);
  app.innerHTML = `${progress(1)}<form id="opening" class="stack">
    ${nativeCard('Datos Operativos de Faena', campos.operativo)}
    ${nativeCard('Meteorología marítima', `<p id="marine-result" role="status">Selecciona un centro para consultar las condiciones.</p>
      <button type="button" class="secondary" id="marine">Consultar pronóstico marítimo</button>
      ${field('condicionesListas','Verifiqué las condiciones en terreno', {type:'checkbox',value:datosActuales.condicionesListas})}`,
      { subtitle:'Datos de referencia · Consulta Open-Meteo', glyph:'wave' })}
    ${nativeCard('Buzo técnico asignado', campos.titular, { subtitle:escape(datosActuales.buzoAsignado || 'Sin asignar'), collapsible:true, open:true })}
    ${nativeCard('Buzo de emergencia', campos.reserva, { subtitle:escape(datosActuales.buzoEmergencia?.nombre || 'Sin asignar'), collapsible:true, open:!!datosActuales.buzoEmergencia })}
    ${nativeCard('Condiciones Iniciales', campos.condiciones, { subtitle:'Confirma cada condición antes de continuar' })}
    <div class="action-dock">${errorArea}<button name="continuar">Continuar al Checklist</button><button name="borrador" class="secondary">Guardar Borrador</button></div></form>
    <dialog id="opening-dialog" class="confirm-dialog"></dialog>`;
  const form = app.querySelector('#opening');
  const marine = form.querySelector('#marine');
  const marineResult = form.querySelector('#marine-result');
  const centro = form.elements.namedItem('centro');
  const dialog = app.querySelector('#opening-dialog');
  function openingConfirmation({ title, message, primary, cancel, destructive, confirm }) {
    dialog.setAttribute('aria-label', title);
    dialog.innerHTML = `<div class="stack"><h2>${title}</h2><p>${message}</p>
      <div class="stack"><button type="button" data-primary>${primary}</button>
      <button type="button" data-secondary class="secondary${destructive ? ' destructive' : ''}">${cancel}</button></div></div>`;
    dialog.querySelector('[data-primary]').onclick = () => { dialog.close(); if (!destructive) confirm(); };
    dialog.querySelector('[data-secondary]').onclick = () => { dialog.close(); if (destructive) confirm(); };
    dialog.showModal();
  }
  chrome.querySelector('.round-button').onclick = event => {
    event.preventDefault();
    openingConfirmation({ title:'¿Salir de la apertura?', message:'Si sales ahora, perderás los cambios sin guardar. El borrador que ya guardaste se conservará.',
      primary:'Seguir editando', cancel:'Salir sin guardar', destructive:true, confirm:() => go('inicio') });
  };
  chrome.querySelector('#recover-opening').onclick = () => {
    chrome.querySelector('.opening-menu').open = false;
    openingConfirmation({ title:'Recuperar última apertura',
      message:'La apertura guardada reemplazará los datos en pantalla. Cancela si necesitas guardar primero los cambios actuales.',
      primary:'Recuperar apertura', cancel:'Cancelar', confirm:async () => {
        try {
          const list = await api('/faenas');
          const latest = list.find(record => record.supervisorACargo === user.nombre && record.datos.centroId);
          if (latest && current === navigation) await editarApertura(id, current, latest.datos);
          else notify('No tienes aperturas guardadas.');
        } catch (error) { notify(error.message); }
      } });
  };
  setupPickers(form, ['centro','titular-id','reserva-id']);
  form.addEventListener('invalid', event => {
    const card = event.target.closest('details');
    if (card) card.open = true;
  }, true);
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
  centro.onchange = () => {
    marineResult.textContent = 'Consulta las condiciones para el centro seleccionado.';
    chrome.querySelector('.bar-title p').textContent = centro.value ? centro.selectedOptions[0].textContent : 'Centro sin asignar';
  };
  bind(form, async (values, button) => {
    const data = leerApertura(values, choices, existing?.datos);
    data.meteorologia = data.centroId === centroConsultado ? meteorologia : null;
    await api(`/faenas/${target}`, { method: 'PUT', data });
    if (button?.name === 'borrador') { notify('Borrador guardado.'); go('borradores'); }
    else go('faena/' + target + '/2');
  });
}

function setupPickers(form, names) {
  for (const name of names) {
    const select = form.elements.namedItem(name);
    if (!select) continue;
    const caption = select.getAttribute('aria-label');
    const placeholder = name === 'centro' ? 'Selecciona un centro' : 'Selecciona un buzo';
    const trigger = Object.assign(document.createElement('button'), { type:'button', className:'select-trigger' });
    const sheet = document.createElement('dialog');
    sheet.className = 'option-sheet';
    const options = [...select.options].filter(option => option.value);
    const update = () => {
      trigger.innerHTML = `<span>${escape(select.value ? select.selectedOptions[0].textContent : placeholder)}</span>${icon('down')}`;
      trigger.setAttribute('aria-label', caption + ': ' + (select.value ? select.selectedOptions[0].textContent : placeholder));
      if (name !== 'centro') {
        const section = select.closest('.native-card');
        const subtitle = section?.querySelector('.native-card-title small');
        if (subtitle) subtitle.textContent = select.value ? select.selectedOptions[0].textContent : 'Sin asignar';
      }
    };
    select.classList.add('native-select');
    select.after(trigger);
    form.append(sheet);
    trigger.onclick = () => {
      sheet.setAttribute('aria-label', placeholder);
      sheet.innerHTML = `<div class="sheet-handle"></div><div class="row"><h2>${placeholder}</h2><button type="button" class="round-button" data-sheet-close aria-label="Cerrar selector">${icon('close')}</button></div>
        <div class="sheet-options">${options.map(option => `<button type="button" data-option="${escape(option.value)}" aria-pressed="${option.value === select.value}"><span class="sheet-radio"></span>${escape(option.textContent)}</button>`).join('')}</div>`;
      sheet.querySelector('[data-sheet-close]').onclick = () => sheet.close();
      sheet.querySelectorAll('[data-option]').forEach(button => button.onclick = () => {
        select.value = button.dataset.option;
        select.dispatchEvent(new Event('change', { bubbles:true }));
        sheet.close();
      });
      sheet.showModal();
    };
    select.addEventListener('change', update);
    select.addEventListener('invalid', () => trigger.focus());
    update();
  }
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
  return nativeCard('Datos operativos', items.filter(([, value]) => value)
    .map(([label, value]) => `<div class="row line"><strong>${label}</strong><span>${escape(value)}</span></div>`).join(''),
    { subtitle:escape(datos.centroCultivo), collapsible:true, open:true });
}

function resumenPrechequeo(values, exp) {
  const checked = equipos.filter(([id]) => values.get(id)).length;
  const health = name => [0,1,2].filter(index => values.get(name + index)).length;
  const ast = [0,1,2,3,4].filter(index => values.get('ast-' + index)).length;
  const tasks = [...values.keys()].filter(key => key.startsWith('tarea-') && values.get(key).trim()).length;
  const sections = [
    [2, 'Checklist de equipos', `${checked} de ${equipos.length} equipos revisados`],
    [3, 'Encuesta de salud', `Buzo técnico · ${health('titular-')} de 3 respuestas${exp.apertura.datos.buzoEmergencia ? ` · Reserva · ${health('reserva-')} de 3` : ''}`],
    [4, 'Análisis Seguro de Trabajo', `${ast} de 5 condiciones respondidas`],
    [5, 'Checklist de tareas', `${tasks} tareas registradas`]
  ];
  return nativeCard('Estado de la faena', '<p>Revisa las secciones antes de enviar a Jefatura.</p>', { glyph:'shield' }) +
    resumen(exp) + sections.map(([step, title, subtitle]) =>
      nativeCard(title, `<button type="button" class="secondary" data-go-step="${step}">Editar sección</button>`, { subtitle, collapsible:true })).join('');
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
  const health = [['Salud del buzo técnico', pre.saludInicial], ['Salud del buzo de reserva', pre.saludReserva?.encuesta]];
  return nativeCard('Checklist de equipos', items.map(([name, status]) =>
    `<div class="row line"><span>${escape(name)}</span><strong>${escape(status.replaceAll('_',' '))}</strong></div>`).join('') || '<p>Sin equipo registrado.</p>',
    { subtitle:`${items.length} equipos revisados`, collapsible:true }) +
    health.filter(([, value]) => value).map(([label, value]) =>
      nativeCard(label, `<dl class="metrics">
      <div><dt>PRESIÓN ARTERIAL</dt><dd>${escape(value.sistolica)}/${escape(value.diastolica)} <small>mmHg</small></dd></div>
      <div><dt>SPO₂</dt><dd>${escape(value.saturacion)} <small>%</small></dd></div></dl>`,
      { collapsible:true, glyph:'shield' })).join('') +
    nativeCard('Análisis de seguridad (AST)', (pre.ast?.pasos || []).map(step =>
      `<div class="line"><strong>${escape(step.tarea)}</strong><p>${escape(step.peligro)} · ${escape(step.control)}</p></div>`).join('') || '<p>Sin pasos adicionales.</p>',
      { subtitle:escape(pre.ast?.tipologia || 'Sin registrar'), collapsible:true }) +
    nativeCard('Checklist de tareas', pre.tareas.map(task =>
      `<div class="line"><strong>${escape(task.descripcion)}</strong><p>${escape(task.riesgos)}</p></div>`).join('') || '<p>Sin tareas registradas.</p>',
      { subtitle:`${pre.tareas.filter(task => task.verificada).length} de ${pre.tareas.length} tareas verificadas`, collapsible:true });
}

function evidencia(exp, editable) {
  if (!editable && !exp.prechequeo && !exp.fotos.length) return '';
  const kinds = exp.apertura.datos.buzoEmergencia ? [['CAPTURA', 'Buzo técnico'], ['RESERVA', 'Buzo de emergencia'], ['REFERENCIA', 'Referencia']]
    : [['CAPTURA', 'Buzo técnico'], ['REFERENCIA', 'Referencia']];
  return `<section class="panel stack" id="evidence-groups"><h2>Evidencia fotográfica</h2>
    ${equipos.map(([id, name]) => `<div class="stack line" data-evidence-group="${id}"><h3>${name}</h3>${kinds.map(([key, label]) => {
      const hasPhoto = exp.fotos.some(photo => photo.equipo === id && photo.tipo === key);
      return `<div class="row equipment-photo"><span>${label}</span>
        ${hasPhoto ? `<button type="button" class="secondary" data-image="${id}/${key}">Ver foto</button>` : ''}
        ${editable ? `<label class="photo-action">${icon('camera')}${key === 'REFERENCIA' ? 'Registrar referencia' : hasPhoto ? 'Volver a tomar foto' : 'Tomar foto'}
          <input data-photo="${id}/${key}" aria-label="Seleccionar foto de ${label}" type="file" accept="image/*" capture="environment"></label>` : ''}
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

async function detalle(id, current, initialStep) {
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
  const preForm = editable ? `<div id="stage-progress"></div><form id="precheck" class="stack">
    ${camposExpediente({ ...data, tareas: data.tareas.length ? data.tareas : [{}] }, exp.apertura.datos.buzoEmergencia, exp.apertura.datos.buzoAsignado)}
    <div hidden data-pre-stage="6" class="stack"></div>
    <div class="action-dock">${errorArea}<button type="button" id="next-stage"></button>
    <button name="publicar" hidden>Enviar a jefatura</button><button class="secondary" name="guardar">Guardar Borrador</button></div></form>` : expedienteLectura(exp);
  const decision = showDecision ? `<form class="panel stack" id="decision"><h2>Decisión de jefatura</h2>
    ${field('motivo','Motivo de la decisión', { type: 'textarea' })}${errorArea}
    <div class="row"><button class="secondary" value="RECHAZADA">Rechazar</button><button value="AUTORIZADA">Autorizar</button></div></form>` : '';
  const print = !editable ? '<button type="button" id="print" class="secondary">Imprimir / Guardar PDF</button>' : '';
  chrome.innerHTML = topBar('Detalle de faena', escape(exp.apertura.datos.centroCultivo), opening + print, '#historial');
  app.innerHTML = editable ? `${preForm}${evidencia(exp, true)}<dialog id="evidence-dialog" class="evidence-dialog" aria-label="Evidencia fotográfica"><div class="row"><h2>Evidencia fotográfica</h2><button type="button" class="round-button" aria-label="Cerrar imagen">${icon('close')}</button></div><div id="evidence-preview"></div></dialog>` :
    `<div class="grid"><div class="stack">${resumen(exp)}${preForm}${decision}${start ? '<div><button id="start">Iniciar faena</button></div>' : ''}${canClose ? cierreForm() : ''}</div>
    <div class="stack">${semaforo(exp)}${cierre(exp)}${evidencia(exp, false)}${consultaTablas()}</div></div>`;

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
  const printButton = chrome.querySelector('#print');
  if (printButton) printButton.onclick = () => window.print();
  let step = Math.min(6, Math.max(2, Number(initialStep) || 2));
  if (pre) {
    for (const group of app.querySelectorAll('[data-evidence-group]')) {
      const target = pre.querySelector(`[data-equipment-photos="${group.dataset.evidenceGroup}"]`);
      if (target) target.append(...group.querySelectorAll('.equipment-photo'));
    }
    app.querySelector('#evidence-groups').hidden = true;
    const next = pre.querySelector('#next-stage');
    const publish = pre.querySelector('[name="publicar"]');
    const titles = ['Checklist de equipos','Encuesta de salud','Formulario AST','Checklist de tareas','Resumen de faena'];
    const labels = ['Continuar a Encuesta de Salud','Continuar al AST','Continuar a Checklist de Tareas','Guardar tareas y revisar'];
    const showStep = (value, resetScroll = true) => {
      step = value;
      chrome.innerHTML = topBar(titles[step - 2], escape(exp.apertura.datos.centroCultivo), '', step === 2 ? '#borradores' : '#');
      if (step > 2) chrome.querySelector('.round-button').onclick = event => {
        event.preventDefault(); showStep(step - 1);
      };
      app.querySelector('#stage-progress').innerHTML = step <= 5 ? progress(step) : '';
      for (const pane of pre.querySelectorAll('[data-pre-stage]')) pane.hidden = Number(pane.dataset.preStage) !== step;
      if (step === 6) {
        const summary = pre.querySelector('[data-pre-stage="6"]');
        summary.innerHTML = resumenPrechequeo(new FormData(pre), exp);
        summary.querySelectorAll('[data-go-step]').forEach(button => button.onclick = () => showStep(Number(button.dataset.goStep)));
      }
      next.hidden = step === 6;
      next.textContent = labels[step - 2] || '';
      publish.hidden = step !== 6;
      if (resetScroll) window.scrollTo(0,0);
    };
    next.onclick = () => showStep(step + 1);
    pre.addEventListener('change', event => {
      const card = event.target.closest('[data-equipment]');
      if (card && event.target.type === 'radio') card.dataset.status = event.target.value;
    });
    showStep(step, false);
  }
  if (pre) bind(pre, async (values, button) => {
    const payload = leerExpediente(values, data, exp.apertura.datos.buzoEmergencia?.id);
    const publishing = button?.name === 'publicar';
    await api(root + '/expediente', { method: 'PUT', data: payload, query: { version: exp.version, publicar: publishing } });
    notify(publishing ? 'Expediente enviado a jefatura.' : 'Borrador guardado. Ya puedes adjuntar evidencias.');
    go(publishing ? 'faena/' + id : 'faena/' + id + '/' + step);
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
  const imageDialog = app.querySelector('#evidence-dialog');
  if (imageDialog) imageDialog.querySelector('button').onclick = () => imageDialog.close();
  const photoView = app.querySelector('#evidence-preview') || app.querySelector('#photo-view');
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
      if (imageDialog && !imageDialog.open) imageDialog.showModal();
      else if (!imageDialog) photoView.scrollIntoView({ block: 'nearest' });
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
      if (!exp.version) {
        exp = await api(root + '/expediente', { method:'PUT', data:emptyExpediente, query:{version:0,publicar:false} });
      }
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
  const [requested, id, step] = (location.hash.slice(1) || 'inicio').split('/');
  const path = requested === 'ingreso' ? 'inicio' : requested;
  menu(path);
  app.innerHTML = '<p role="status">Cargando AquaFlow…</p>';
  window.scrollTo(0, 0);
  try {
    if (path === 'buzos') await buzos(current);
    else if (path === 'apertura' && user.rol === 'SUPERVISOR') await editarApertura(id === 'nueva' ? null : id, current);
    else if (path === 'faena' && id) await detalle(id, current, step);
    else await listar(['historial', 'borradores'].includes(path) ? path : 'inicio', current, id);
  } catch (error) {
    if (current !== navigation) return;
    app.innerHTML = `<section class="panel stack"><h1>No se pudo abrir esta pantalla</h1>
      <p class="error">${escape(error.message)}</p><div class="row"><a href="#inicio">Volver al inicio</a><button id="retry">Reintentar</button></div></section>`;
    app.querySelector('#retry').onclick = render;
  }
}

window.addEventListener('hashchange', render);
app.addEventListener('click', event => {
  const control = event.target.closest('[data-measure]');
  if (!control) return;
  const card = control.closest('.measurement');
  const input = card.querySelector('input');
  const current = Number(input.value) || 0;
  if (!current && control.dataset.measure === '-1') return;
  input.value = Math.max(Number(input.min), Math.min(Number(input.max), current + Number(control.dataset.measure)));
  input.dispatchEvent(new Event('input', { bubbles:true }));
});
app.addEventListener('input', event => {
  const card = event.target.closest('.measurement');
  if (card) {
    card.querySelector('[data-measure-status]').textContent = event.target.value ? 'REGISTRADO' : 'PENDIENTE';
    card.querySelector('[data-measure="-1"]').disabled = Number(event.target.value) <= Number(event.target.min);
    card.querySelector('[data-measure="1"]').disabled = Number(event.target.value) >= Number(event.target.max);
  }
  const health = event.target.closest('.health-card');
  if (health && event.target.type === 'radio') {
    health.querySelector('[data-health-count]').textContent = health.querySelectorAll('input[type="radio"]:checked').length;
  }
});
render();

export const centros = [
  'Aurora - Jaula 04', 'Nébula', 'Fiordo Esmeralda', 'Bahía Horizonte', 'Estero Boreal', 'Faro Sur'
].map((nombre, index) => [`CENTRO-${index + 1}`, `Centro Demo ${nombre}`]);

export const equipos = [
  ['MALETA_AIRE', 'Maleta de Suministro de Aire', 'SUMINISTRO PRIMARIO', 'Verificación de manifold, válvulas de alivio, manómetro análogo y presurización de línea principal.'],
  ['FILTROS_COMPRESOR', 'Filtros del Compresor', 'COMPRESOR', 'Test de CO/CO2 con tubo colorimétrico OK. Purgas automáticas drenadas y carbón activo.'],
  ['ALETAS', 'Aletas y Equipamiento Personal', 'INDIVIDUAL BUZO', 'Prueba de tirantes de aletas, ensamble de hebillas y estanqueidad de traje seco/casco KMB.'],
  ['CENSUS', 'Dispositivo Census', 'MONITOREO Y CONTROL', 'Consola de monitoreo de profundidad, velocidad de ascenso/descenso y telemetría conectada.']
];

export const categorias = [
  ['BASICO_MARISCADOR', 'Básico mariscador'],
  ['INTERMEDIO', 'Intermedio'],
  ['AVANZADO', 'Avanzado']
];

export const saludPreguntas = [
  '¿Apto físicamente hoy? (Sin dolor de oídos, congestión ni barotraumas)',
  '¿Descansó adecuado y sin fatiga? (Mínimo 8 horas de sueño en pontón)',
  '¿Libre de fármacos y alcohol en las últimas 24 horas?'
];

export const astPreguntas = [
  '¿El equipo fue informado de los riesgos de la tarea?',
  '¿El plan de emergencia y el buzo de emergencia están definidos?',
  '¿Las condiciones ambientales son aptas?',
  '¿El sistema de comunicación está operativo?',
  '¿Se delimitó y señalizó el área de trabajo?'
];

export const escape = (value) => String(value ?? '').replace(/[&<>"']/g,
  ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch]);

export function field(name, label, options = {}) {
  const { value = '', type = 'text', required = true, min, max, step } = options;
  const attrs = `name="${name}" aria-label="${escape(label)}"${required ? ' required' : ''}`;
  if (Array.isArray(type)) {
    return `<label>${label}<select ${attrs}><option value="">Seleccionar</option>${type.map(([id, title]) =>
      `<option value="${escape(id)}"${String(value) === id ? ' selected' : ''}>${escape(title)}</option>`).join('')}</select></label>`;
  }
  if (type === 'checkbox') return `<label class="check"><input ${attrs} type="checkbox"${value === true ? ' checked' : ''}>${label}</label>`;
  if (type === 'textarea') return `<label class="full">${label}<textarea ${attrs} maxlength="1000" rows="3">${escape(value)}</textarea></label>`;
  const limits = Object.entries({ min, max, step }).filter(([, v]) => v !== undefined).map(([k, v]) => ` ${k}="${v}"`).join('');
  return `<label>${label}<input ${attrs} type="${type}" value="${escape(value)}"${limits}${type === 'text' ? ' maxlength="120"' : ''}></label>`;
}

const siNo = [['true', 'Sí'], ['false', 'No']];
const iso = value => value?.split('/').reverse().join('-') || '';
const fechaApi = value => value.split('-').reverse().join('/');
export const group = (title, body) => `<fieldset class="form-group stack"><legend>${title}</legend>${body}</fieldset>`;

function fichaCampos(prefix, ficha, buzos) {
  return field(prefix + 'id', 'Buzo', { type: buzos, value: ficha.id }) +
    '<strong>Ficha de salud del buzo</strong><div class="fields">' +
    field(prefix + 'edad', 'Edad', { type: 'number', min: 18, max: 80, value: ficha.edad }) +
    field(prefix + 'imc', 'IMC', { type: 'number', min: 10, max: 60, step: '0.1', value: ficha.imc }) + '</div>' +
    respuesta(prefix + 'examen', 'Examen preocupacional vigente', ficha.examenPreocupacionalVigente, true) +
    field(prefix + 'vigencia', 'Vigencia examen', { type: 'date', value: iso(ficha.vigenciaExamenPreocupacional) }) +
    field(prefix + 'puntaje', 'Puntaje Calbuco', { type: 'number', min: 0, max: 100, value: ficha.puntajeCalbuco }) +
    respuesta(prefix + 'test', 'Test de esfuerzo vigente', ficha.testEsfuerzoVigente) +
    field(prefix + 'vigenciaTest', 'Vigencia test de esfuerzo', { type: 'date', required: false, value: iso(ficha.vigenciaTestEsfuerzo) });
}

export function aperturaCampos(datos, buzos) {
  const opciones = buzos.map(buzo => [buzo.id, buzo.nombre]);
  const titular = { id: datos.buzoId, edad: datos.edadBuzo, imc: datos.imcBuzo, ...datos };
  return {
    operativo: `<div class="stack">${field('centro', 'Centro de Cultivo', { type: centros, value: datos.centroId })}
      ${field('fecha', 'Fecha de Faena', { type: 'date', value: iso(datos.fecha) })}
      <div class="field-readonly"><strong>Turno de Marea</strong><span>Mañana (08:30 - 14:30)</span></div>
      ${field('hora', 'Hora de la Faena', { type: 'time', value: datos.hora })}</div>`,
    titular: `<div class="stack">${fichaCampos('titular-', titular, opciones)}</div>`,
    reserva: `<div class="stack">${fichaCampos('reserva-', datos.buzoEmergencia || {}, opciones)}</div>`,
    condiciones: [
      ['embarcacionLista', 'Embarcación o plataforma de apoyo lista'],
      ['buzoEmergenciaDisponible', 'Buzo de emergencia disponible y apto'],
      ['comunicacionesOperativas', 'Comunicaciones y respuesta de emergencia operativas']
    ].map(([key, label]) => respuesta(key, label, datos[key], true)).join('')
  };
}

function respuesta(name, label, value, required = false) {
  return `<fieldset class="answer-group"><legend>${label}</legend><div>
    ${siNo.map(([answer, title]) => `<label><input type="radio" name="${name}" value="${answer}"${required ? ' required' : ''}
      ${String(value) === answer ? ' checked' : ''}><span>${title}</span></label>`).join('')}
  </div></fieldset>`;
}

function leerFicha(prefix, values, buzos) {
  const buzo = buzos.find(item => item.id === values.get(prefix + 'id'));
  if (!buzo) throw new Error('Selecciona un buzo del registro.');
  return {
    id: buzo.id, nombre: buzo.nombre, categoria: buzo.categoria,
    edad: Number(values.get(prefix + 'edad')), imc: Number(values.get(prefix + 'imc')),
    puntajeCalbuco: Number(values.get(prefix + 'puntaje')),
    examenPreocupacionalVigente: values.get(prefix + 'examen') === 'true',
    vigenciaExamenPreocupacional: fechaApi(values.get(prefix + 'vigencia')),
    testEsfuerzoVigente: values.get(prefix + 'test') === 'true',
    vigenciaTestEsfuerzo: fechaApi(values.get(prefix + 'vigenciaTest'))
  };
}

export function leerApertura(values, buzos, original = {}) {
  const titular = leerFicha('titular-', values, buzos);
  const reserva = leerFicha('reserva-', values, buzos);
  if (titular.id === reserva.id) throw new Error('Selecciona personas distintas como buzo técnico y de emergencia.');
  const centroId = values.get('centro');
  return {
    ...original,
    centroId, centroCultivo: centros.find(([id]) => id === centroId)?.[1],
    fecha: fechaApi(values.get('fecha')), hora: values.get('hora'),
    buzoId: titular.id, buzoAsignado: titular.nombre, edadBuzo: titular.edad, imcBuzo: titular.imc,
    categoria: titular.categoria, puntajeCalbuco: titular.puntajeCalbuco,
    examenPreocupacionalVigente: titular.examenPreocupacionalVigente,
    vigenciaExamenPreocupacional: titular.vigenciaExamenPreocupacional,
    testEsfuerzoVigente: titular.testEsfuerzoVigente, vigenciaTestEsfuerzo: titular.vigenciaTestEsfuerzo,
    buzoEmergencia: reserva, buzoEmergenciaDisponible: values.get('buzoEmergenciaDisponible') === 'true',
    condicionesListas: values.has('condicionesListas'), embarcacionLista: values.get('embarcacionLista') === 'true',
    comunicacionesOperativas: values.get('comunicacionesOperativas') === 'true'
  };
}

export function saludCampos(prefix, values = {}, required = true) {
  const measurement = (key, label, unit, min, max, wide = '') =>
    `<div class="measurement ${wide}"><strong>${label}</strong>
      <span class="chip" data-measure-status>${values[key] ? 'REGISTRADO' : 'PENDIENTE'}</span>
      <div class="measurement-value"><input type="number" name="${prefix + key}" aria-label="${label}" placeholder="0" min="${min}" max="${max}"
        value="${escape(values[key])}"${required ? ' required' : ''}><b>${unit}</b></div>
      <small>${min}–${max} ${unit}</small>
      <div class="fields"><button type="button" class="secondary" data-measure="-1" aria-label="Disminuir ${label}"${!values[key] || values[key] <= min ? ' disabled' : ''}>−</button>
      <button type="button" class="secondary" data-measure="1" aria-label="Aumentar ${label}">+</button></div></div>`;
  return `<strong class="pressure-heading"><span aria-hidden="true">♡</span> PRESIÓN ARTERIAL</strong><div class="fields">${measurement('sistolica','SISTÓLICA','mmHg',70,250)}
    ${measurement('diastolica','DIASTÓLICA','mmHg',40,150)}
    ${measurement('saturacion','SPO₂','%',50,100,'full')}</div>` +
    `<section class="native-card stack"><h3>Encuesta preventiva</h3>${saludPreguntas.map((question, i) => respuesta(prefix + i, `${i + 1}. ${question}`, values.respuestas?.[i], required)).join('')}</section>`;
}

export function leerSalud(prefix, values) {
  const numbers = ['sistolica', 'diastolica', 'saturacion'].map(key => values.get(prefix + key));
  const answers = saludPreguntas.map((_, i) => values.get(prefix + i));
  if ([...numbers, ...answers].some(item => !item)) return null;
  return { sistolica: +numbers[0], diastolica: +numbers[1], saturacion: +numbers[2], respuestas: answers.map(v => v === 'true') };
}

export function camposExpediente(data, reserva, buzo) {
  const ast = data.ast || {};
  const healthCard = (label, name, prefix, values = {}, open = false) => `<details class="native-card health-card"${open ? ' open' : ''}>
    <summary><span class="native-card-title"><span class="health-shield" aria-hidden="true">⬟</span><span><strong>${label}</strong>
      <small>${escape(name)} · <span data-health-count>${values.respuestas?.length || 0}</span> de 3 respuestas</small></span></span><span aria-hidden="true">⌄</span></summary>
    <div class="native-card-body">${saludCampos(prefix, values, false)}</div></details>`;
  const stages = [equipos.map(([id, name, category, description], index) => {
    const item = data.checklist.find(row => row.equipo === id);
    const options = [['CUMPLE', 'Cumple', '✓'], ['NO_CUMPLE', 'No Cumple', '×'], ['OBSERVADO', 'Observado', '▲']];
    return `<fieldset class="equipment" data-equipment="${id}" data-status="${item?.estado || 'PENDIENTE'}" aria-label="${name}">
      <div class="equipment-head"><span class="equipment-glyph" aria-hidden="true">${['▣','⚙','⬟','◫'][index]}</span><div>
      <div class="row"><small>EQUIPO ${String(index + 1).padStart(2,'0')} · ${category}</small><small class="chip">FOTO OBLIGATORIA</small></div>
      <h3>${name}</h3><p>${description}</p></div></div><div class="equipment-status">${options.map(([value, label, glyph]) =>
        `<label><input type="radio" name="${id}" value="${value}"${item?.estado === value ? ' checked' : ''}><span>${glyph} ${label}</span></label>`).join('')}</div>
      <div data-equipment-photos="${id}"></div></fieldset>`;
  }).join(''),
  healthCard('Buzo técnico', buzo, 'titular-', data.saludInicial, true) +
  (reserva ? healthCard('Buzo de emergencia', reserva.nombre, 'reserva-', data.saludReserva?.encuesta) : ''),
  group('Formulario AST', field('tipologia', 'Tipo de tarea', { value: ast.tipologia, required: false }) +
    astPreguntas.map((question, i) => respuesta('ast-' + i, question, ast.respuestas?.[i])).join('') +
    field('nuevoAst', 'Requiere un nuevo AST', { type: 'checkbox', value: ast.requiereNuevoAst, required: false }) +
    `<div id="ast-steps" class="stack">${pasosAstCampos(ast.pasos || [])}</div>
      <button type="button" class="secondary" id="add-ast-step">Agregar paso al AST</button>`),
  group('Checklist de tareas', `${tareasCampos(data.tareas)}<div id="extra-tasks" class="stack"></div>
    <button type="button" class="secondary" id="add-task">Agregar tarea</button>`)];
  return stages.map((body, i) => `<section data-pre-stage="${i + 2}" class="stack"${i === 0 ? '' : ' hidden'}>${body}</section>`).join('');
}

export function pasosAstCampos(items, offset = 0) {
  return items.map((item, index) => {
    const i = index + offset;
    return `<div class="stack line">
      ${field(`paso-${i}`, 'Paso de la tarea', { value: item.tarea, required: false })}
      ${field(`peligro-${i}`, 'Peligro identificado', { value: item.peligro, required: false })}
      ${field(`control-${i}`, 'Medida de control', { value: item.control, required: false })}
      ${field(`critico-${i}`, 'Paso crítico', { type: 'checkbox', value: item.critico, required: false })}
    </div>`;
  }).join('');
}

export function tareasCampos(items, offset = 0) {
  return items.map((item, index) => {
    const i = index + offset;
    return `<div class="stack line">${field(`tarea-${i}`, 'Descripción', { value: item.descripcion, required: false })}
    ${field(`riesgo-${i}`, 'Riesgos y controles de la tarea', { value: item.riesgos, type: 'textarea', required: false })}
    ${field(`verificada-${i}`, 'Tarea revisada con el equipo', { type: 'checkbox', value: item.verificada, required: false })}</div>`;
  }).join('');
}

export function leerExpediente(values, original, reserva) {
  const respuestas = astPreguntas.map((_, i) => values.get('ast-' + i));
  const tipologia = values.get('tipologia').trim();
  const saludReserva = leerSalud('reserva-', values);
  const pasos = [...values.keys()].filter(key => key.startsWith('paso-')).map(key => {
    const i = key.slice(5);
    return { tarea: values.get(key).trim(), peligro: values.get('peligro-' + i).trim(),
      control: values.get('control-' + i).trim(), critico: values.has('critico-' + i) };
  }).filter(paso => paso.tarea || paso.peligro || paso.control || paso.critico);
  if (pasos.some(paso => !paso.tarea || !paso.peligro || !paso.control)) {
    throw new Error('Completa la tarea, el peligro y el control de cada paso del AST.');
  }
  const tareas = [...values.keys()].filter(key => key.startsWith('tarea-'))
    .map(key => key.slice(6)).filter(i => values.get('tarea-' + i).trim())
    .map(i => ({ descripcion: values.get('tarea-' + i).trim(), riesgos: values.get('riesgo-' + i).trim(), verificada: values.has('verificada-' + i) }));
  return {
    ...original,
    checklist: equipos.map(([equipo]) => ({
      ...original.checklist.find(item => item.equipo === equipo),
      equipo, estado: values.get(equipo) || 'PENDIENTE'
    })),
    saludInicial: leerSalud('titular-', values),
    saludReserva: reserva && saludReserva ? { buzoId: reserva, encuesta: saludReserva } : null,
    ast: tipologia && respuestas.every(Boolean) ? {
      tipologia, respuestas: respuestas.map(v => v === 'true'),
      pasos, requiereNuevoAst: values.has('nuevoAst')
    } : null,
    tareas
  };
}

export async function prepararFoto(file) {
  if (file.size <= 3_800_000 && ['image/jpeg', 'image/png'].includes(file.type)) return file;
  const url = URL.createObjectURL(file);
  try {
    const image = new Image();
    image.src = url;
    await image.decode();
    const scale = Math.min(1, 1600 / Math.max(image.naturalWidth, image.naturalHeight));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(image.naturalWidth * scale));
    canvas.height = Math.max(1, Math.round(image.naturalHeight * scale));
    const context = canvas.getContext('2d');
    context.fillStyle = '#fff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.82));
    if (!blob || blob.size > 3_800_000) throw new Error();
    return new File([blob], 'evidencia.jpg', { type: 'image/jpeg' });
  } catch {
    throw new Error('No se pudo preparar la foto. Selecciona una imagen JPEG o PNG.');
  } finally {
    URL.revokeObjectURL(url);
  }
}

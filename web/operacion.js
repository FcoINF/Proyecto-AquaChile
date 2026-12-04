export const centros = [
  'Aurora - Jaula 04', 'Nébula', 'Fiordo Esmeralda', 'Bahía Horizonte', 'Estero Boreal', 'Faro Sur'
].map((nombre, index) => [`CENTRO-${index + 1}`, `Centro Demo ${nombre}`]);

export const equipos = [
  ['MALETA_AIRE', 'Maleta de suministro de aire'],
  ['FILTROS_COMPRESOR', 'Filtros del compresor'],
  ['ALETAS', 'Aletas y equipamiento personal'],
  ['CENSUS', 'Equipo Census']
];

export const categorias = [
  ['BASICO_MARISCADOR', 'Básico mariscador'],
  ['INTERMEDIO', 'Intermedio'],
  ['AVANZADO', 'Avanzado']
];

export const saludPreguntas = [
  '¿Se siente apto físicamente?',
  '¿Descansó adecuadamente y se encuentra sin fatiga?',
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
    field(prefix + 'edad', 'Edad', { type: 'number', min: 18, max: 80, value: ficha.edad }) +
    field(prefix + 'imc', 'IMC', { type: 'number', min: 10, max: 60, step: '0.1', value: ficha.imc }) +
    field(prefix + 'puntaje', 'Puntaje Calbuco', { type: 'number', min: 0, max: 100, value: ficha.puntajeCalbuco }) +
    field(prefix + 'vigencia', 'Vigencia examen preocupacional', { type: 'date', value: iso(ficha.vigenciaExamenPreocupacional) }) +
    field(prefix + 'examen', 'Examen preocupacional vigente', { type: 'checkbox', value: ficha.examenPreocupacionalVigente }) +
    field(prefix + 'test', 'Test de esfuerzo vigente', { type: 'checkbox', required: false, value: ficha.testEsfuerzoVigente }) +
    field(prefix + 'vigenciaTest', 'Vigencia test de esfuerzo', { type: 'date', required: false, value: iso(ficha.vigenciaTestEsfuerzo) });
}

export function aperturaCampos(datos, buzos) {
  const opciones = buzos.map(buzo => [buzo.id, buzo.nombre]);
  const titular = { id: datos.buzoId, edad: datos.edadBuzo, imc: datos.imcBuzo, ...datos };
  return group('Datos operativos', `<div class="fields">${field('centro', 'Centro de cultivo', { type: centros, value: datos.centroId })}
    ${field('fecha', 'Fecha', { type: 'date', value: iso(datos.fecha) })}
    ${field('hora', 'Hora', { type: 'time', value: datos.hora })}</div>`) +
    group('Buzo técnico asignado', `<div class="fields">${fichaCampos('titular-', titular, opciones)}</div>`) +
    group('Buzo de emergencia', `<div class="fields">${fichaCampos('reserva-', datos.buzoEmergencia || {}, opciones)}</div>`) +
    group('Condiciones iniciales', [
      ['condicionesListas', 'Verifiqué las condiciones ambientales en terreno'],
      ['embarcacionLista', 'Embarcación o plataforma de apoyo lista'],
      ['buzoEmergenciaDisponible', 'Buzo de emergencia disponible y apto'],
      ['comunicacionesOperativas', 'Comunicaciones y respuesta de emergencia operativas']
    ].map(([key, label]) => field(key, label, { type: 'checkbox', value: datos[key] })).join(''));
}

function leerFicha(prefix, values, buzos) {
  const buzo = buzos.find(item => item.id === values.get(prefix + 'id'));
  if (!buzo) throw new Error('Selecciona un buzo del registro.');
  return {
    id: buzo.id, nombre: buzo.nombre, categoria: buzo.categoria,
    edad: Number(values.get(prefix + 'edad')), imc: Number(values.get(prefix + 'imc')),
    puntajeCalbuco: Number(values.get(prefix + 'puntaje')),
    examenPreocupacionalVigente: values.has(prefix + 'examen'),
    vigenciaExamenPreocupacional: fechaApi(values.get(prefix + 'vigencia')),
    testEsfuerzoVigente: values.has(prefix + 'test'),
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
    buzoEmergencia: reserva, buzoEmergenciaDisponible: values.has('buzoEmergenciaDisponible'),
    condicionesListas: values.has('condicionesListas'), embarcacionLista: values.has('embarcacionLista'),
    comunicacionesOperativas: values.has('comunicacionesOperativas')
  };
}

export function saludCampos(prefix, values = {}, required = true) {
  return `<div class="fields">${field(prefix + 'sistolica', 'Presión sistólica', { type: 'number', min: 70, max: 250, value: values.sistolica, required })}
    ${field(prefix + 'diastolica', 'Presión diastólica', { type: 'number', min: 40, max: 150, value: values.diastolica, required })}
    ${field(prefix + 'saturacion', 'Saturación de oxígeno (%)', { type: 'number', min: 50, max: 100, value: values.saturacion, required })}</div>` +
    saludPreguntas.map((question, i) => field(prefix + i, question, { type: siNo, value: values.respuestas?.[i], required })).join('');
}

export function leerSalud(prefix, values) {
  const numbers = ['sistolica', 'diastolica', 'saturacion'].map(key => values.get(prefix + key));
  const answers = saludPreguntas.map((_, i) => values.get(prefix + i));
  if ([...numbers, ...answers].some(item => !item)) return null;
  return { sistolica: +numbers[0], diastolica: +numbers[1], saturacion: +numbers[2], respuestas: answers.map(v => v === 'true') };
}

export function camposExpediente(data, reserva) {
  const ast = data.ast || {};
  return group('Checklist de equipos', equipos.map(([id, name]) => {
    const item = data.checklist.find(row => row.equipo === id);
    return field(id, name, {
      type: [['CUMPLE', 'Cumple'], ['NO_CUMPLE', 'No cumple'], ['OBSERVADO', 'Observado'], ['PENDIENTE', 'Pendiente']],
      value: item?.estado, required: false
    });
  }).join('')) +
  group('Salud inicial · Buzo técnico', saludCampos('titular-', data.saludInicial || {}, false)) +
  (reserva ? group('Salud inicial · Buzo de emergencia', saludCampos('reserva-', data.saludReserva?.encuesta || {}, false)) : '') +
  group('Análisis Seguro de Trabajo', field('tipologia', 'Tipo de tarea', { value: ast.tipologia, required: false }) +
    astPreguntas.map((question, i) => field('ast-' + i, question, { type: siNo, value: ast.respuestas?.[i], required: false })).join('') +
    field('nuevoAst', 'Requiere un nuevo AST', { type: 'checkbox', value: ast.requiereNuevoAst, required: false }) +
    `<div id="ast-steps" class="stack">${pasosAstCampos(ast.pasos || [])}</div>
      <button type="button" class="secondary" id="add-ast-step">Agregar paso al AST</button>`) +
  group('Tareas', tareasCampos(data.tareas));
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

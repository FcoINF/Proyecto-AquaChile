const idDemo = '00000000-0000-4000-8000-000000000001';
const buzos = ['Alfa','Bravo','Charlie','Delta','Eco'].map((nombre, i) =>
  ({ id:`BUZO-${i + 1}`, nombre:`Buzo Demo ${nombre}`, activo:true, categoria:'BASICO_MARISCADOR' }));
const mediciones = { tiempoFondoMinutos:32, profundidadMaximaMetros:12.5, descensoMaximo:8, ascensoMaximo:6, origen:'MANUAL' };
const demo = {
  apertura:{ id:idDemo, supervisorACargo:'supervisor', cierre:mediciones, datos:{
    centroCultivo:'Centro Demo Nébula', buzoAsignado:'Buzo Demo Alfa', fecha:'02/12/2026', hora:'09:10'
  }},
  version:1, publicado:true, fotos:[], prechequeo:{ checklist:[], tareas:[] },
  decision:{ resultado:'AUTORIZADA', motivo:'Faena ficticia de demostración.' },
  bitacora:{ duracionMinutos:36, observaciones:'Inspección visual de la red de la jaula 04.', mediciones, alertas:[] }
};

async function dbRequest(mode, action, table = 'faenas') {
  const db = await new Promise((resolve, reject) => {
    const request = indexedDB.open('aquaflow-web-demo-visual', 2);
    request.onupgradeneeded = () => {
      const db = request.result;
      for (const name of ['faenas','buzos']) if (!db.objectStoreNames.contains(name)) db.createObjectStore(name);
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(new Error('No se pudo abrir el almacenamiento de la demostración.'));
  });
  try {
    return await new Promise((resolve, reject) => {
      const transaction = db.transaction(table, mode);
      const request = action(transaction.objectStore(table));
      transaction.oncomplete = () => resolve(request.result);
      transaction.onabort = () => reject(new Error('No se pudo guardar la demostración en este navegador.'));
    });
  } finally { db.close(); }
}

function fail(status, message) {
  const error = new Error(message);
  error.status = status;
  throw error;
}

export async function demoRequest(route, { method, data, query, authorization }) {
  const login = atob(authorization.slice(6));
  const nombre = login.split(':')[0];
  if (!['supervisor','jefe'].includes(nombre) || login !== nombre + ':aquaflow123') fail(401,'Usa las credenciales de demostración.');
  const rol = nombre === 'jefe' ? 'JEFE' : 'SUPERVISOR';
  if (route === '/sesion') return { nombre, rol };
  if (route === '/buzos') {
    const custom = await dbRequest('readonly', store => store.getAll(), 'buzos');
    return [...buzos.filter(person => !custom.some(item => item.id === person.id)), ...custom];
  }
  if (route.startsWith('/buzos/') && rol === 'JEFE' && method === 'PUT') {
    const id = route.split('/').at(-1);
    const updated = { ...data, id };
    await dbRequest('readwrite', store => store.put(updated, id), 'buzos');
    return updated;
  }
  if (route === '/faenas') return [...await dbRequest('readonly', store => store.getAll()), demo].map(item => item.apertura);

  const [, , id, action, equipo, tipo] = route.split('/');
  const record = id === idDemo ? demo : await dbRequest('readonly', store => store.get(id));
  if (!action && method === 'PUT' && rol === 'SUPERVISOR' && id !== idDemo) {
    const updated = { ...record, apertura:{ id, supervisorACargo:nombre, datos:data }, version:record?.version || 0, fotos:record?.fotos || [] };
    await dbRequest('readwrite', store => store.put(updated, id));
    return updated.apertura;
  }
  if (!record) fail(404,'Faena no encontrada.');
  if (!action && method === 'GET') return record.apertura;
  const summary = () => ({ ...record, fotos:record.fotos.map(({ bytes, ...photo }) => photo) });
  if (action === 'expediente' && method === 'GET') {
    if (!record.version) fail(404,'Expediente no encontrado.');
    return summary();
  }
  if (action === 'evidencias' && method === 'GET') {
    const photo = record.fotos.find(item => item.equipo === equipo && item.tipo === tipo);
    if (!photo) fail(404,'Foto no disponible.');
    return photo.bytes;
  }
  if (id === idDemo) fail(403,'La faena de ejemplo es de solo lectura.');
  if (action === 'expediente' && method === 'PUT' && rol === 'SUPERVISOR') {
    record.prechequeo = data;
    record.publicado = query.publicar;
    record.version++;
  } else if (action === 'evidencias' && method === 'PUT' && rol === 'SUPERVISOR') {
    record.fotos = record.fotos.filter(item => item.equipo !== equipo || item.tipo !== tipo);
    record.fotos.push({ equipo, tipo, bytes:data.get('archivo') });
    record.version++;
  } else if (action === 'decision' && method === 'POST' && rol === 'JEFE' && record.publicado && !record.decision) {
    record.decision = data;
  } else if (action === 'inicio' && method === 'PUT' && rol === 'SUPERVISOR' && record.decision?.resultado === 'AUTORIZADA') {
    record.inicio = { responsable:nombre };
  } else if (action === 'bitacora' && method === 'PUT' && rol === 'SUPERVISOR' && record.inicio && !record.bitacora) {
    record.bitacora = data;
    record.apertura.cierre = data.mediciones;
  } else fail(409,'Acción no disponible en esta demostración.');
  await dbRequest('readwrite', store => store.put(record, id));
  return summary();
}

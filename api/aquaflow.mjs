const uuid = '[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}';
const faena = `/faenas/${uuid}`;
const paths = {
  GET: new RegExp(`^/(?:sesion|faenas|buzos(?:/[\\w-]+)?|${faena.slice(1)}(?:/(?:expediente|bloqueos|bitacora|evidencias/[A-Z_]+/[A-Z]+))?)$`, 'i'),
  PUT: new RegExp(`^(?:${faena}(?:/(?:expediente|inicio|bitacora|bitacora/alertas/[A-Z]+/revision|evidencias/[A-Z_]+/[A-Z]+))?|/buzos/[\\w-]+)$`, 'i'),
  POST: new RegExp(`^${faena}/decision$`, 'i'),
  DELETE: new RegExp(`^(?:${faena}(?:/(?:expediente|evidencias/[A-Z_]+/[A-Z]+))?|/buzos/[\\w-]+)$`, 'i')
};

function problem(status, detail) {
  return Response.json({ detail }, { status, headers: { 'Cache-Control': 'no-store' } });
}

export default {
  async fetch(request) {
    const url = new URL(request.url);
    const route = url.searchParams.get('ruta') || '';
    if (!paths[request.method]?.test(route) || /[\r\n]/.test(route)) return problem(404, 'Ruta no disponible.');

    const authorization = request.headers.get('Authorization');
    if (!authorization?.startsWith('Basic ') || authorization.length > 384) {
      return problem(401, 'Inicia sesión con tu cuenta AquaFlow.');
    }

    let backend;
    try {
      backend = new URL(process.env.AQUAFLOW_API_URL || '');
      const local = !process.env.VERCEL && ['localhost', '127.0.0.1'].includes(backend.hostname);
      if ((!local && backend.protocol !== 'https:') || backend.username || backend.password) throw new Error();
    } catch {
      return problem(503, 'La API AquaFlow todavía no está configurada.');
    }

    const target = new URL('/api' + route, backend);
    for (const key of ['version', 'publicar', 'operacion']) {
      if (url.searchParams.has(key)) target.searchParams.set(key, url.searchParams.get(key));
    }
    const headers = new Headers({ Authorization: authorization });
    const type = request.headers.get('Content-Type');
    if (type) headers.set('Content-Type', type);
    try {
      const body = request.body ? await request.arrayBuffer() : undefined;
      if (body?.byteLength > 4_000_000) return problem(413, 'El archivo supera el tamaño permitido.');
      const upstream = await fetch(target, {
        method: request.method, headers, body, redirect: 'error', signal: AbortSignal.timeout(12000)
      });
      return new Response(upstream.body, {
        status: upstream.status,
        headers: {
          'Cache-Control': 'no-store',
          'Content-Type': upstream.headers.get('Content-Type') || 'application/json',
          'X-Content-Type-Options': 'nosniff'
        }
      });
    } catch {
      return problem(502, 'No se pudo contactar al servidor AquaFlow.');
    }
  }
};

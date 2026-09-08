// Asset Registry MOCK para desarrollo (consultoría GIZ · Hito 6).
// Implementa el contrato mínimo que consume INATrace: /login y /register-field-boundary.
const http = require('http');
const crypto = require('crypto');

function readBody(req) {
  return new Promise((res) => { let d = ''; req.on('data', c => d += c); req.on('end', () => res(d)); });
}
const server = http.createServer(async (req, res) => {
  const body = await readBody(req);
  let json = {}; try { json = JSON.parse(body || '{}'); } catch (e) {}
  res.setHeader('Content-Type', 'application/json');

  if (req.method === 'POST' && req.url.startsWith('/login')) {
    console.log('[mock] login:', json.email);
    return res.end(JSON.stringify({ access_token: 'mock-token-' + Date.now(), refresh_token: 'mock-refresh' }));
  }
  if (req.method === 'POST' && req.url.startsWith('/register-field-boundary')) {
    const wkt = json.wkt || '';
    // GeoID determinístico de 64 chars a partir del WKT (como el hash real del registry)
    const geoId = crypto.createHash('sha256').update(wkt).digest('hex');
    console.log('[mock] register-field-boundary wkt=', wkt.slice(0, 60), '=> GeoID', geoId.slice(0, 12) + '…');
    return res.end(JSON.stringify({ 'Geo Id': geoId, 'matched geo ids': [], message: null }));
  }
  res.statusCode = 404; res.end(JSON.stringify({ error: 'not found' }));
});
server.listen(5001, '0.0.0.0', () => console.log('AgStack MOCK escuchando en :5001'));

import http from 'node:http';
import { mkdirSync, readFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { fileURLToPath } from 'node:url';
import worker from '../dist/server/index.js';

const root = new URL('..', import.meta.url);

/** Open a local SQLite database and wrap it with the D1 query interface expected by worker/index.js. */
export function openLocalDb(dbPath = fileURLToPath(new URL('data/safal.db', root))) {
  if (dbPath !== ':memory:') mkdirSync(dirname(dbPath), { recursive: true });
  const sqlite = new DatabaseSync(dbPath);
  const exists = sqlite.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name='menu_items'").get();
  if (!exists) {
    for (const file of ['drizzle/0000_cafe.sql', 'drizzle/0001_menu_and_admin.sql']) {
      sqlite.exec(readFileSync(new URL(file, root), 'utf8').replaceAll('--> statement-breakpoint', ''));
    }
  }
  return {
    close: () => sqlite.close(),
    prepare(sql) {
      const stmt = sqlite.prepare(sql);
      let args = [];
      return {
        bind(...a) { args = a; return this; },
        all: async () => ({ results: stmt.all(...args) }),
        first: async () => stmt.get(...args) ?? null,
        run: async () => { stmt.run(...args); return { success: true }; }
      };
    }
  };
}

/** Create a local SQLite-backed Request/Response handler around the built worker bundle. */
export function createLocalApp({ dbPath } = {}) {
  const DB = openLocalDb(dbPath);
  // Local prototype defaults; production deployments provide secrets via Worker environment variables.
  const env = {
    DB,
    ADMIN_EMAIL: process.env.ADMIN_EMAIL || 'adminsafalnsut@gmail.com',
    ADMIN_PASSWORD: process.env.ADMIN_PASSWORD || '123456789101112',
    AUTH_PEPPER: process.env.AUTH_PEPPER || 'safal-local-prototype-pepper',
    BUSINESS_PHONE: process.env.BUSINESS_PHONE || '919548844115'
  };
  return {
    fetch: request => worker.fetch(request, env),
    close: () => DB.close()
  };
}

/** Start the local Node HTTP server backed by SQLite and the built worker bundle. */
export async function createLocalServer({ dbPath, port = Number(process.env.PORT || 3000) } = {}) {
  const app = createLocalApp({ dbPath });
  const server = http.createServer(async (req, res) => {
    try {
      const chunks = [];
      for await (const chunk of req) chunks.push(chunk);
      const headers = new Headers();
      for (const [k, v] of Object.entries(req.headers)) {
        if (v !== undefined) headers.set(k, Array.isArray(v) ? v.join(', ') : v);
      }
      if (!headers.has('cf-connecting-ip')) headers.set('cf-connecting-ip', req.socket.remoteAddress || '127.0.0.1');
      const addr = server.address();
      const url = `http://${req.headers.host || `127.0.0.1:${addr.port}`}${req.url || '/'}`;
      const init = { method: req.method, headers };
      if (req.method !== 'GET' && req.method !== 'HEAD' && chunks.length) init.body = Buffer.concat(chunks);
      const response = await app.fetch(new Request(url, init));
      const cookies = response.headers.getSetCookie?.() || [];
      for (const [k, v] of response.headers.entries()) {
        if (k.toLowerCase() !== 'set-cookie') res.setHeader(k, v);
      }
      if (cookies.length) res.setHeader('Set-Cookie', cookies);
      res.writeHead(response.status);
      const body = response.status === 204 || req.method === 'HEAD' ? null : Buffer.from(await response.arrayBuffer());
      res.end(body);
    } catch {
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end('{"error":"Local server error."}');
    }
  });

  await new Promise((resolve, reject) => {
    const listen = targetPort => {
      server.once('error', err => {
        if (err.code === 'EADDRINUSE' && targetPort !== 0 && !process.env.PORT) return listen(0);
        reject(err);
      });
      server.listen(targetPort, '127.0.0.1', resolve);
    };
    listen(port);
  });

  const activePort = server.address().port;
  return {
    port: activePort,
    close: () => new Promise(resolve => server.close(() => { app.close(); resolve(); }))
  };
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const app = await createLocalServer();
  console.log(`SAFAL prototype running at http://localhost:${app.port}`);
  for (const sig of ['SIGINT', 'SIGTERM']) process.on(sig, () => app.close().then(() => process.exit(0)));
}

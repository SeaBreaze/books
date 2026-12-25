import { createServer } from "http";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";

const { mkdir, readFile, rename, writeFile } = fs.promises;
const root = path.dirname(fileURLToPath(import.meta.url));
const dataDir = path.join(root, "data");
const dataFile = path.join(dataDir, "library-sync.json");
const host = process.env.HOME_LIBRARY_HOST || "0.0.0.0";
const port = Number(process.env.HOME_LIBRARY_PORT || 8787);

function recordKey(entity, syncId) {
  return entity + "::" + syncId;
}

async function readStore() {
  try {
    return JSON.parse(await readFile(dataFile, "utf8"));
  } catch (error) {
    return {};
  }
}

async function writeStore(store) {
  await mkdir(dataDir, { recursive: true });
  const temp = dataFile + "." + process.pid + ".tmp";
  await writeFile(temp, JSON.stringify(store), "utf8");
  await rename(temp, dataFile);
}

async function mergeRecords(libraryKey, incoming) {
  const store = await readStore();
  const library = store[libraryKey] || {};

  for (const item of incoming) {
    const entity = String((item && item.entity) || "");
    const syncId = String((item && item.syncId) || "");
    if (!entity || !syncId) continue;
    const key = recordKey(entity, syncId);
    const current = library[key];
    const updatedAt = Number((item && item.updatedAt) || 0);
    if (!current || updatedAt >= current.updatedAt) {
      library[key] = {
        entity: entity,
        syncId: syncId,
        updatedAt: updatedAt,
        deleted: Boolean(item && item.deleted),
        data: item && item.data && typeof item.data === "object" ? item.data : {},
      };
    }
  }

  store[libraryKey] = library;
  await writeStore(store);
  return Object.values(library);
}

function send(response, status, payload, type) {
  const body = Buffer.isBuffer(payload)
    ? payload
    : typeof payload === "string"
      ? payload
      : JSON.stringify(payload);
  response.writeHead(status, {
    "Content-Type": type || "application/json; charset=utf-8",
    "Content-Length": Buffer.byteLength(body),
  });
  response.end(body);
}

const STATIC_TYPES = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".ttf": "font/ttf",
  ".js": "text/javascript; charset=utf-8",
  ".md": "text/markdown; charset=utf-8",
};

async function sendStatic(response, pathname) {
  const relative = pathname === "/" ? "index.html" : pathname.replace(/^\/+/, "");
  if (relative.indexOf("..") >= 0) return false;
  const file = path.join(root, relative);
  if (file.indexOf(root) !== 0) return false;
  const ext = path.extname(file);
  const type = STATIC_TYPES[ext];
  if (!type) return false;
  try {
    const body = await readFile(file);
    send(response, 200, body, type);
    return true;
  } catch (error) {
    return false;
  }
}

function readBody(request) {
  return new Promise(function (resolve, reject) {
    const chunks = [];
    request.on("data", function (chunk) {
      chunks.push(chunk);
    });
    request.on("end", function () {
      resolve(Buffer.concat(chunks).toString("utf8"));
    });
    request.on("error", reject);
  });
}

const server = createServer(async function (request, response) {
  const url = new URL(request.url || "/", "http://" + (request.headers.host || "localhost"));

  if (request.method === "GET" && (await sendStatic(response, url.pathname))) {
    return;
  }

  if (request.method === "GET" && url.pathname === "/health") {
    send(response, 200, { ok: true, time: Date.now() });
    return;
  }

  if (request.method === "POST" && url.pathname === "/v1/sync") {
    const libraryKey = String(request.headers["x-library-key"] || "").trim();
    if (!libraryKey) {
      send(response, 400, { error: "missing library key" });
      return;
    }

    let body;
    try {
      body = JSON.parse((await readBody(request)) || "{}");
    } catch (error) {
      send(response, 400, { error: "invalid json" });
      return;
    }

    if (!Array.isArray(body.records)) {
      send(response, 400, { error: "records must be a list" });
      return;
    }

    const records = await mergeRecords(libraryKey, body.records);
    send(response, 200, { serverTime: Date.now(), records: records });
    return;
  }

  send(response, 404, { error: "not found" });
});

server.listen(port, host, function () {
  console.log("Home library sync server http://" + host + ":" + port);
});

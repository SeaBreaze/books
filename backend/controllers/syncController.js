const fs = require("fs");
const path = require("path");
const ApiError = require("../error/apiError");

const dataDir = path.join(__dirname, "..", "data");
const dataFile = path.join(dataDir, "library-sync.json");

function readStore() {
  try {
    return JSON.parse(fs.readFileSync(dataFile, "utf8"));
  } catch (error) {
    return {};
  }
}

function writeStore(store) {
  fs.mkdirSync(dataDir, { recursive: true });
  const temp = dataFile + "." + process.pid + ".tmp";
  fs.writeFileSync(temp, JSON.stringify(store));
  fs.renameSync(temp, dataFile);
}

exports.sync = (req, res, next) => {
  const records = req.body && req.body.records;
  if (!Array.isArray(records)) return next(ApiError.badRequest("records must be a list"));
  const store = readStore();
  const libraryKey = req.user.id;
  const library = store[libraryKey] || {};
  records.forEach((item) => {
    const entity = String((item && item.entity) || "");
    const syncId = String((item && item.syncId) || "");
    if (!entity || !syncId) return;
    const key = entity + "::" + syncId;
    const current = library[key];
    const updatedAt = Number((item && item.updatedAt) || 0);
    if (!current || updatedAt >= current.updatedAt) {
      library[key] = {
        entity,
        syncId,
        updatedAt,
        deleted: Boolean(item && item.deleted),
        data: item && item.data && typeof item.data === "object" ? item.data : {},
      };
    }
  });
  store[libraryKey] = library;
  writeStore(store);
  return res.json({ serverTime: Date.now(), records: Object.values(library) });
};

exports.dropLibrary = (libraryKey) => {
  const store = readStore();
  delete store[libraryKey];
  writeStore(store);
};

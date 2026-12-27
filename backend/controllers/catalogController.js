const fs = require("fs");
const path = require("path");
const ApiError = require("../error/apiError");

const dataDir = path.join(__dirname, "..", "data");
const dataFile = path.join(dataDir, "book-catalog.json");

/** Читает общий каталог книг с диска. */
function readCatalog() {
  try {
    return JSON.parse(fs.readFileSync(dataFile, "utf8"));
  } catch (error) {
    return {};
  }
}

/** Записывает общий каталог книг на диск. */
function writeCatalog(catalog) {
  fs.mkdirSync(dataDir, { recursive: true });
  const temp = dataFile + "." + process.pid + ".tmp";
  fs.writeFileSync(temp, JSON.stringify(catalog));
  fs.renameSync(temp, dataFile);
}

/** Возвращает карточку книги по ISBN. */
exports.getByIsbn = (req, res, next) => {
  const isbn = String(req.params.isbn || "").replace(/\D/g, "");
  if (isbn.length !== 13) return next(ApiError.badRequest("Нужен ISBN-13"));
  const card = readCatalog()[isbn];
  if (!card) return next(ApiError.badRequest("Книга не найдена"));
  return res.json(card);
};

/** Сохраняет карточку книги в общем каталоге. */
exports.save = (req, res, next) => {
  const isbn = String((req.body && req.body.isbn) || "").replace(/\D/g, "");
  const title = String((req.body && req.body.title) || "").trim();
  if (isbn.length !== 13 || !title) return next(ApiError.badRequest("Нужны ISBN и название"));
  const catalog = readCatalog();
  catalog[isbn] = {
    isbn,
    title,
    authors: Array.isArray(req.body.authors) ? req.body.authors : [],
    translators: Array.isArray(req.body.translators) ? req.body.translators : [],
    publisher: req.body.publisher || null,
    year: req.body.year || null,
    languageCode: req.body.languageCode || null,
    pageCount: req.body.pageCount || null,
    coverUrl: req.body.coverUrl || null,
    seriesName: req.body.seriesName || null,
    genres: Array.isArray(req.body.genres) ? req.body.genres : [],
    annotation: req.body.annotation || null,
    ageRating: req.body.ageRating || null,
    restrictionFlags: req.body.restrictionFlags || null,
    updatedAt: Date.now(),
  };
  writeCatalog(catalog);
  return res.json(catalog[isbn]);
};

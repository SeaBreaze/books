const crypto = require("crypto");

const memory = new Map();
const attempts = new Map();

function keyOf(salt, hash) {
  return salt + ":" + hash;
}

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = crypto.scryptSync(password, salt, 32).toString("hex");
  memory.set(keyOf(salt, hash), true);
  return { salt, hash };
}

function checkPassword(password, salt, hash) {
  const cached = memory.get(keyOf(salt, hash));
  const actual = crypto.scryptSync(password, salt, 32).toString("hex");
  const left = Buffer.from(actual);
  const right = Buffer.from(hash);
  const same = left.length === right.length && crypto.timingSafeEqual(left, right);
  if (same && !cached) memory.set(keyOf(salt, hash), true);
  return same;
}

function registerFailure(email) {
  const now = Date.now();
  const current = attempts.get(email) || { count: 0, until: 0 };
  if (current.until > now) return current.until - now;
  const count = current.count + 1;
  const until = count >= 5 ? now + 15 * 60 * 1000 : 0;
  attempts.set(email, { count: until ? 0 : count, until });
  return until > now ? until - now : 0;
}

function clearFailures(email) {
  attempts.delete(email);
}

function lockedFor(email) {
  const current = attempts.get(email);
  if (!current || current.until <= Date.now()) return 0;
  return current.until - Date.now();
}

module.exports = {
  hashPassword,
  checkPassword,
  registerFailure,
  clearFailures,
  lockedFor,
};

const crypto = require("crypto");

const secret = () => process.env.JWT_SECRET || "change-me";

function sign(payload, ttlMs) {
  const body = Buffer.from(
    JSON.stringify({ ...payload, exp: Date.now() + ttlMs }),
  ).toString("base64url");
  const signature = crypto.createHmac("sha256", secret()).update(body).digest("base64url");
  return body + "." + signature;
}

function validateAccessToken(token) {
  if (!token || token.indexOf(".") < 0) return null;
  const parts = token.split(".");
  const body = parts[0];
  const signature = parts[1];
  const expected = crypto.createHmac("sha256", secret()).update(body).digest("base64url");
  const left = Buffer.from(signature);
  const right = Buffer.from(expected);
  if (left.length !== right.length || !crypto.timingSafeEqual(left, right)) return null;
  const payload = JSON.parse(Buffer.from(body, "base64url").toString("utf8"));
  if (!payload.exp || payload.exp < Date.now()) return null;
  return payload;
}

module.exports = {
  generateAccessToken(user) {
    return sign({ id: user.id, email: user.email }, 1000 * 60 * 60 * 12);
  },
  validateAccessToken,
};

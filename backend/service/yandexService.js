const pending = new Map();

function rememberTicket(ticket, profile) {
  pending.set(ticket, { profile, exp: Date.now() + 10 * 60 * 1000 });
}

function takeTicket(ticket) {
  const item = pending.get(ticket);
  pending.delete(ticket);
  if (!item || item.exp < Date.now()) return null;
  return item.profile;
}

async function exchangeCode(code) {
  const body = new URLSearchParams({
    grant_type: "authorization_code",
    code,
    client_id: process.env.YANDEX_CLIENT_ID,
    client_secret: process.env.YANDEX_CLIENT_SECRET,
  });
  const tokenResponse = await fetch("https://oauth.yandex.ru/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body,
  });
  if (!tokenResponse.ok) {
    throw new Error("yandex token");
  }
  const token = await tokenResponse.json();
  const infoResponse = await fetch("https://login.yandex.ru/info?format=json", {
    headers: { Authorization: "OAuth " + token.access_token },
  });
  if (!infoResponse.ok) {
    throw new Error("yandex info");
  }
  return infoResponse.json();
}

module.exports = { rememberTicket, takeTicket, exchangeCode };

const crypto = require("crypto");
const { v4: uuid } = require("uuid");
const ApiError = require("../error/apiError");
const passwordCache = require("../service/passwordCache");
const tokenService = require("../service/tokenService");
const yandexService = require("../service/yandexService");

const CONSENT_VERSION = "2026-12-25";

function publicUser(user) {
  return {
    id: user.id,
    email: user.email,
    firstName: user.first_name,
    lastName: user.last_name,
    profileOpen: user.profile_open,
    consentAt: user.consent_at,
  };
}

function issue(user) {
  return {
    token: tokenService.generateAccessToken(user),
    user: publicUser(user),
  };
}

function requireConsent(body) {
  return body.consent === true && body.ageConfirmed === true;
}

exports.register = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const body = req.body || {};
    const email = String(body.email || "").trim().toLowerCase();
    const firstName = String(body.firstName || "").trim();
    const lastName = String(body.lastName || "").trim();
    const password = String(body.password || "");
    const repeat = String(body.repeatPassword || "");
    if (!firstName || !lastName || !email || !password) {
      return next(ApiError.badRequest("Заполните имя, фамилию, почту и пароль"));
    }
    if (!email.includes("@")) return next(ApiError.badRequest("Укажите почту"));
    if (password.length < 8) return next(ApiError.badRequest("Пароль должен быть не короче 8 символов"));
    if (password !== repeat) return next(ApiError.badRequest("Пароли не совпадают"));
    if (!requireConsent(body)) {
      return next(ApiError.badRequest("Нужно отдельное согласие на обработку персональных данных"));
    }
    const existing = await User.findOne({ where: { email } });
    if (existing) return next(ApiError.badRequest("Такая почта уже зарегистрирована"));
    const { salt, hash } = passwordCache.hashPassword(password);
    const user = await User.create({
      id: uuid(),
      email,
      first_name: firstName,
      last_name: lastName,
      password_hash: hash,
      password_salt: salt,
      profile_open: body.profileOpen === true,
      consent_at: new Date(),
      consent_version: CONSENT_VERSION,
    });
    return res.json(issue(user));
  } catch (e) {
    return next(ApiError.internal("Не удалось зарегистрировать"));
  }
};

exports.login = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const email = String((req.body && req.body.email) || "").trim().toLowerCase();
    const password = String((req.body && req.body.password) || "");
    const wait = passwordCache.lockedFor(email);
    if (wait > 0) return next(ApiError.forbidden("Слишком много попыток. Подождите и попробуйте снова"));
    const user = await User.findOne({ where: { email } });
    const valid = user && passwordCache.checkPassword(password, user.password_salt, user.password_hash);
    if (!valid) {
      passwordCache.registerFailure(email);
      return next(new ApiError(401, "Неверная почта или пароль"));
    }
    passwordCache.clearFailures(email);
    return res.json(issue(user));
  } catch (e) {
    return next(ApiError.internal("Не удалось войти"));
  }
};

exports.me = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const user = await User.findByPk(req.user.id);
    if (!user) return next(ApiError.unauthorizedError());
    return res.json(publicUser(user));
  } catch (e) {
    return next(ApiError.internal("Не удалось прочитать профиль"));
  }
};

exports.remove = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const syncController = require("./syncController");
    await User.destroy({ where: { id: req.user.id } });
    syncController.dropLibrary(req.user.id);
    return res.json({ ok: true });
  } catch (e) {
    return next(ApiError.internal("Не удалось удалить аккаунт"));
  }
};

exports.wipe = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const user = await User.findByPk(req.user.id);
    if (!user) return next(ApiError.unauthorizedError());
    const password = String((req.body && req.body.password) || "");
    if (!password) return next(ApiError.badRequest("Введите пароль"));
    const valid = passwordCache.checkPassword(password, user.password_salt, user.password_hash);
    if (!valid) return next(new ApiError(401, "Неверный пароль"));
    const syncController = require("./syncController");
    await User.destroy({ where: { id: user.id } });
    syncController.dropLibrary(user.id);
    return res.json({ ok: true });
  } catch (e) {
    return next(ApiError.internal("Не удалось удалить данные"));
  }
};

exports.yandexStart = (req, res, next) => {
  const clientId = process.env.YANDEX_CLIENT_ID;
  const redirect = process.env.YANDEX_REDIRECT_URI;
  if (!clientId || !redirect || !process.env.YANDEX_CLIENT_SECRET) {
    return res.status(400).send("Вход через Яндекс ID ещё не настроен");
  }
  const from = req.query.from === "app" ? "app" : "web";
  const url =
    "https://oauth.yandex.ru/authorize?response_type=code&client_id=" +
    encodeURIComponent(clientId) +
    "&redirect_uri=" +
    encodeURIComponent(redirect) +
    "&state=" +
    encodeURIComponent(from);
  return res.redirect(url);
};

exports.yandexCallback = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const code = String(req.query.code || "");
    const from = req.query.state === "app" ? "app" : "web";
    if (!code) return next(ApiError.badRequest("Яндекс ID не вернул код"));
    const info = await yandexService.exchangeCode(code);
    const yandexId = String(info.id || "");
    const email = String(info.default_email || info.emails && info.emails[0] || "").toLowerCase();
    const firstName = String(info.first_name || info.real_name || "Пользователь");
    const lastName = String(info.last_name || "Яндекс");
    if (!yandexId) return next(ApiError.badRequest("Не удалось получить Яндекс ID"));
    let user = await User.findOne({ where: { yandex_id: yandexId } });
    if (!user && email) user = await User.findOne({ where: { email } });
    const client = process.env.CLIENT_URL || "http://localhost:3000";
    if (user) {
      if (!user.yandex_id) {
        user.yandex_id = yandexId;
        await user.save();
      }
      const token = tokenService.generateAccessToken(user);
      if (from === "app") return res.redirect("homelibrary://auth?token=" + encodeURIComponent(token));
      return res.redirect(client + "/library?token=" + encodeURIComponent(token));
    }
    const ticket = crypto.randomBytes(16).toString("hex");
    yandexService.rememberTicket(ticket, { yandexId, email, firstName, lastName });
    if (from === "app") return res.redirect("homelibrary://auth?yandexTicket=" + encodeURIComponent(ticket));
    return res.redirect(client + "/register?yandexTicket=" + encodeURIComponent(ticket));
  } catch (e) {
    return next(ApiError.internal("Не удалось войти через Яндекс ID"));
  }
};

exports.yandexComplete = async (req, res, next) => {
  try {
    const User = req.app.get("User");
    const body = req.body || {};
    const profile = yandexService.takeTicket(String(body.yandexTicket || ""));
    if (!profile) return next(ApiError.badRequest("Сессия Яндекс ID истекла, начните вход снова"));
    if (!requireConsent(body)) {
      return next(ApiError.badRequest("Нужно отдельное согласие на обработку персональных данных"));
    }
    const firstName = String(body.firstName || profile.firstName || "").trim();
    const lastName = String(body.lastName || profile.lastName || "").trim();
    const email = String(body.email || profile.email || "").trim().toLowerCase();
    if (!firstName || !lastName || !email) {
      return next(ApiError.badRequest("Заполните имя, фамилию и почту"));
    }
    const existing = await User.findOne({ where: { email } });
    if (existing) return next(ApiError.badRequest("Такая почта уже зарегистрирована"));
    const randomPassword = crypto.randomBytes(24).toString("hex");
    const { salt, hash } = passwordCache.hashPassword(randomPassword);
    const user = await User.create({
      id: uuid(),
      email,
      first_name: firstName,
      last_name: lastName,
      password_hash: hash,
      password_salt: salt,
      profile_open: body.profileOpen === true,
      consent_at: new Date(),
      consent_version: CONSENT_VERSION,
      yandex_id: profile.yandexId,
    });
    return res.json(issue(user));
  } catch (e) {
    return next(ApiError.internal("Не удалось завершить регистрацию через Яндекс ID"));
  }
};

exports.consent = (req, res) => {
  res.json({
    version: CONSENT_VERSION,
    title: "Согласие на обработку персональных данных",
  });
};

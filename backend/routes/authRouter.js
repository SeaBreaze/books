const express = require("express");
const auth = require("../middleware/authMiddleware");
const controller = require("../controllers/authController");

const router = express.Router();

router.post("/register", controller.register);
router.post("/login", controller.login);
router.get("/me", auth, controller.me);
router.delete("/me", auth, controller.remove);
router.post("/wipe", auth, controller.wipe);
router.get("/yandex", controller.yandexStart);
router.get("/yandex/callback", controller.yandexCallback);
router.post("/yandex/complete", controller.yandexComplete);
router.get("/consent", controller.consent);

module.exports = router;

const express = require("express");
const auth = require("../middleware/authMiddleware");
const controller = require("../controllers/syncController");

const router = express.Router();

router.post("/", auth, controller.sync);

module.exports = router;

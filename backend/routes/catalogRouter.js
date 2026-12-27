const express = require("express");
const auth = require("../middleware/authMiddleware");
const controller = require("../controllers/catalogController");

const router = express.Router();

router.get("/:isbn", controller.getByIsbn);
router.put("/:isbn", auth, controller.save);

module.exports = router;

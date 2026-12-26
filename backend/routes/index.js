const express = require("express");
const authRouter = require("./authRouter");
const syncRouter = require("./syncRouter");
const catalogRouter = require("./catalogRouter");

const router = express.Router();

router.get("/health", (req, res) => res.json({ ok: true, time: Date.now() }));
router.use("/auth", authRouter);
router.use("/v1/sync", syncRouter);
router.use("/v1/catalog", catalogRouter);

module.exports = router;

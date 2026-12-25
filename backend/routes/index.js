const express = require("express");
const authRouter = require("./authRouter");
const syncRouter = require("./syncRouter");

const router = express.Router();

router.get("/health", (req, res) => res.json({ ok: true, time: Date.now() }));
router.use("/auth", authRouter);
router.use("/v1/sync", syncRouter);

module.exports = router;

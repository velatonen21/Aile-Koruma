require("dotenv").config();
const express = require("express");
const cors = require("cors");
const helmet = require("helmet");
const rateLimit = require("express-rate-limit");

const authRoutes = require("./routes/auth");
const deviceRoutes = require("./routes/devices");
const commandRoutes = require("./routes/commands");

const app = express();
app.use(helmet());
app.use(cors({ origin: process.env.CORS_ORIGIN || "*" }));
app.use(express.json());
app.use(rateLimit({ windowMs: 60 * 1000, max: 120 })); // asiri istek koruma

app.get("/health", (req, res) => res.json({ ok: true, time: Date.now() }));

app.use("/auth", authRoutes);
app.use("/devices", deviceRoutes);
app.use("/commands", commandRoutes);

// Merkezi hata yakalayici
app.use((err, req, res, next) => {
  console.error(err);
  res.status(err.status || 500).json({ error: err.message || "internal_error" });
});

const PORT = process.env.PORT || 8080;
app.listen(PORT, () => console.log(`Aile Koruma backend ${PORT} portunda calisiyor`));

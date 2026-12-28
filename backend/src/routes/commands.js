const express = require("express");
const { db } = require("../firebase");
const { requireAuth } = require("../middleware/auth");
const { sendCommandToDevice } = require("../services/fcm");

const router = express.Router();

async function updateStateAndPush(deviceId, familyId, patch, command) {
  const ref = db.collection("devices").doc(deviceId);
  const doc = await ref.get();
  if (!doc.exists || doc.data().familyId !== familyId) {
    const err = new Error("device_not_found");
    err.status = 404;
    throw err;
  }
  const newState = { ...doc.data().state, ...patch, updatedAt: Date.now() };
  await ref.update({ state: newState });

  // 1) Anlik: FCM data message ile cocuk cihazina ANINDA push et.
  // 2) Yedek: push kacirilirsa (cihaz offline/Doze) SyncWorker zaten
  //    birkac dakika icinde /devices/:id/state okuyup ayni sonuca varir.
  try {
    await sendCommandToDevice(doc.data().fcmToken, command, newState);
  } catch (e) {
    // FCM basarisiz olsa bile state Firestore'da guncellendi - reconciliation
    // bir sonraki periyodik sync'te veya aga baglaninca devreye girecek.
    console.warn("FCM push basarisiz, periyodik sync'e birakiliyor:", e.message);
  }
  return newState;
}

// Kilitle / kilidi ac
router.post("/:deviceId/lock", requireAuth(["parent"]), async (req, res, next) => {
  try {
    const { reason } = req.body;
    const state = await updateStateAndPush(
      req.params.deviceId,
      req.auth.familyId,
      { locked: true, lockReason: reason || "Ebeveyn tarafindan kilitlendi" },
      "LOCK"
    );
    res.json({ state });
  } catch (e) {
    next(e);
  }
});

router.post("/:deviceId/unlock", requireAuth(["parent"]), async (req, res, next) => {
  try {
    const state = await updateStateAndPush(
      req.params.deviceId,
      req.auth.familyId,
      { locked: false, lockReason: null },
      "UNLOCK"
    );
    res.json({ state });
  } catch (e) {
    next(e);
  }
});

// Ekran suresi limitlerini guncelle: { "com.whatsapp": 60, "com.instagram.android": 30 }
router.post("/:deviceId/screen-time", requireAuth(["parent"]), async (req, res, next) => {
  try {
    const { limits } = req.body;
    const state = await updateStateAndPush(
      req.params.deviceId,
      req.auth.familyId,
      { screenTimeLimits: limits },
      "SET_SCREEN_TIME"
    );
    res.json({ state });
  } catch (e) {
    next(e);
  }
});

// Seffaf canli dinleme/izleme baslat - sure SINIRLI, cihazda bildirim ZORUNLU gorunur
router.post("/:deviceId/live-session", requireAuth(["parent"]), async (req, res, next) => {
  try {
    const { mode, durationSeconds } = req.body; // mode: "audio" | "video"
    const command = mode === "video" ? "START_LIVE_VIDEO" : "START_LIVE_AUDIO";
    const doc = await db.collection("devices").doc(req.params.deviceId).get();
    if (!doc.exists || doc.data().familyId !== req.auth.familyId) {
      return res.status(404).json({ error: "device_not_found" });
    }
    await sendCommandToDevice(doc.data().fcmToken, command, {
      durationSeconds: Math.min(durationSeconds || 120, 120), // sert tavan: 2 dk
      requestedBy: req.auth.familyId,
      requestedAt: Date.now(),
    });
    res.json({ ok: true, maxDurationSeconds: 120 });
  } catch (e) {
    next(e);
  }
});

module.exports = router;

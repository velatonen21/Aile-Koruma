const express = require("express");
const { db } = require("../firebase");
const { requireAuth, signToken } = require("../middleware/auth");

const router = express.Router();

/**
 * SUNUCU OTORITER DURUM MODELI
 * -----------------------------------------------------------------------
 * Cocuk cihazi ASLA kendi basina "kilit suresi doldu, ac" karari vermez.
 * Firestore'daki devices/{deviceId} dokumani tek gercek kaynagidir (source
 * of truth). Cihaz, FCM push ile ANINDA veya SyncWorker ile PERIYODIK
 * olarak (her durumda) bu dokumani okur ve uygular. Baglanti kesilirse
 * cihaz SON OKUDUGU durumu korur - kilidi kendiliginden acmaz.
 */

// Yeni cocuk cihazi eslestirme kodu uret (ebeveyn uygulamasinda gosterilir)
router.post("/pair/start", requireAuth(["parent"]), async (req, res) => {
  const code = Math.floor(100000 + Math.random() * 900000).toString();
  await db.collection("pairingCodes").doc(code).set({
    familyId: req.auth.familyId,
    createdAt: Date.now(),
    expiresAt: Date.now() + 10 * 60 * 1000, // 10 dakika gecerli
  });
  res.json({ code, expiresIn: 600 });
});

// Cocuk cihazi, kurulum sirasinda bu kodu girerek ailesine baglanir
router.post("/pair/complete", async (req, res) => {
  const { code, fcmToken, deviceModel } = req.body;
  if (!code || !fcmToken) {
    return res.status(400).json({ error: "code_and_fcmToken_required" });
  }
  const codeDoc = await db.collection("pairingCodes").doc(code).get();
  if (!codeDoc.exists || codeDoc.data().expiresAt < Date.now()) {
    return res.status(400).json({ error: "code_invalid_or_expired" });
  }
  const { familyId } = codeDoc.data();
  const deviceRef = db.collection("devices").doc();
  const now = Date.now();

  await deviceRef.set({
    familyId,
    deviceModel: deviceModel || "unknown",
    fcmToken,
    createdAt: now,
    lastSeenAt: now,
    // --- Sunucu otoriter durum: varsayilan ayarlar ---
    state: {
      locked: false,
      lockReason: null,
      screenTimeLimits: {}, // { "com.app.package": dakika }
      geofences: [],
      updatedAt: now,
    },
  });
  await codeDoc.ref.delete();

  const token = signToken({ familyId, role: "child", deviceId: deviceRef.id });
  res.json({ deviceId: deviceRef.id, token });
});

// Cocuk cihazi FCM token'i yenilendiginde (uygulama token rotation yapar) gunceller
router.post("/:deviceId/fcm-token", requireAuth(["child"]), async (req, res) => {
  const { fcmToken } = req.body;
  await db.collection("devices").doc(req.params.deviceId).update({ fcmToken });
  res.json({ ok: true });
});

/**
 * COCUK CIHAZININ OKUDUGU ENDPOINT - hem FCM push geldiginde hem de
 * SyncWorker periyodik calistiginda cagrilir. HER ZAMAN sunucudaki
 * guncel durumu dondurur; cihaz bunu birebir uygular.
 */
router.get("/:deviceId/state", requireAuth(["child"]), async (req, res) => {
  const ref = db.collection("devices").doc(req.params.deviceId);
  await ref.update({ lastSeenAt: Date.now() });
  const doc = await ref.get();
  if (!doc.exists) return res.status(404).json({ error: "device_not_found" });
  res.json(doc.data().state);
});

// Ebeveyn uygulamasi aileye ait tum cihazlari ve durumlarini listeler
router.get("/", requireAuth(["parent"]), async (req, res) => {
  const snap = await db
    .collection("devices")
    .where("familyId", "==", req.auth.familyId)
    .get();
  const devices = snap.docs.map((d) => ({ id: d.id, ...d.data(), fcmToken: undefined }));
  res.json({ devices });
});

module.exports = router;

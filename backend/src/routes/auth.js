const express = require("express");
const bcrypt = require("bcryptjs");
const { db } = require("../firebase");
const { signToken } = require("../middleware/auth");

const router = express.Router();

router.post("/register", async (req, res) => {
  const { email, password, familyName } = req.body;
  if (!email || !password) {
    return res.status(400).json({ error: "email_password_required" });
  }
  const existing = await db.collection("parents").where("email", "==", email).get();
  if (!existing.empty) {
    return res.status(409).json({ error: "email_taken" });
  }
  const passwordHash = await bcrypt.hash(password, 12);
  const familyRef = db.collection("families").doc();
  await familyRef.set({ name: familyName || "Ailem", createdAt: Date.now() });

  const parentRef = db.collection("parents").doc();
  await parentRef.set({
    email,
    passwordHash,
    familyId: familyRef.id,
    createdAt: Date.now(),
  });

  const token = signToken({ familyId: familyRef.id, role: "parent", parentId: parentRef.id }, "30d");
  res.json({ token, familyId: familyRef.id });
});

router.post("/login", async (req, res) => {
  const { email, password } = req.body;
  const snap = await db.collection("parents").where("email", "==", email).limit(1).get();
  if (snap.empty) return res.status(401).json({ error: "invalid_credentials" });

  const parent = snap.docs[0];
  const ok = await bcrypt.compare(password, parent.data().passwordHash);
  if (!ok) return res.status(401).json({ error: "invalid_credentials" });

  const token = signToken(
    { familyId: parent.data().familyId, role: "parent", parentId: parent.id },
    "30d"
  );
  res.json({ token, familyId: parent.data().familyId });
});

module.exports = router;

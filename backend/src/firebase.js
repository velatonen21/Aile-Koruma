const admin = require("firebase-admin");

// firebase-service-account.json dosyasini Firebase Console > Project Settings >
// Service accounts > Generate new private key'den indirip backend/ klasorune koyun.
// GOOGLE_APPLICATION_CREDENTIALS .env degiskeni bu dosyayi gosterir.
if (!admin.apps.length) {
  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
  });
}

const db = admin.firestore();
const messaging = admin.messaging();

module.exports = { admin, db, messaging };

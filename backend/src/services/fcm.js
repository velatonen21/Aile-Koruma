const { messaging } = require("../firebase");

/**
 * Cocuk cihazina YUKSEK ONCELIKLI veri mesaji gonderir (bildirim degil).
 * Android tarafinda bu mesaj Doze modunda bile hizlica (saniyeler icinde) iletilir
 * ve FcmListenerService.onMessageReceived() icinde islenir.
 *
 * command: "LOCK" | "UNLOCK" | "SET_SCREEN_TIME" | "REQUEST_LOCATION" |
 *          "START_LIVE_AUDIO" | "START_LIVE_VIDEO" | "SYNC_NOW"
 */
async function sendCommandToDevice(fcmToken, command, data = {}) {
  const message = {
    token: fcmToken,
    data: {
      command,
      payload: JSON.stringify(data),
      issuedAt: new Date().toISOString(),
    },
    android: {
      priority: "high",
      // TTL kisa tutulur: eski bir kilit komutu, cihaz saatler sonra online
      // oldugunda uygulansin istemiyoruz - SyncWorker zaten en guncel durumu cekecek.
      ttl: 120 * 1000,
    },
  };
  return messaging.send(message);
}

module.exports = { sendCommandToDevice };

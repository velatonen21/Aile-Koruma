# Aile Koruma Uygulamasi

Android icin profesyonel bir aile koruma (ebeveyn kontrol) uygulamasi.
Kurulum icin `docs/KURULUM.md` dosyasina bakin.

## Yapi

- `backend/` - Node.js + Firebase (Firestore + FCM) API: cihaz kaydi, sunucu
  otoriter kilit durumu, komut kuyrugu, FCM push.
- `child-app/` - Cocugun cihazina Device Owner olarak kurulan Android
  uygulamasi: kilit senkronu, ekran suresi, konum, seffaf ses/goruntu, SOS.
- `parent-app/` - Ebeveynin kendi telefonuna kurdugu kontrol uygulamasi:
  cihaz listesi, kilitle/ac, ekran suresi ayarlama, canli dinleme baslatma.

## Cozulen ana sorunlar

1. **"Kilit bir sure islevsiz kaliyor"** → Sunucu-otoriter durum modeli +
   FCM anlik push + WorkManager periyodik yedek senkron + fail-safe (ag
   kesilirse son durum korunur, kendiliginden acilmaz). Bkz.
   `child-app/.../sync/` ve `child-app/.../lock/LockForegroundService.kt`.
2. **"Her seferinde cihazdan izin vermem gerekiyor"** → Device Owner
   provisioning (`child-app/.../admin/DeviceOwnerManager.kt`): izinler
   kurulumda tek seferlik, kalici ve sessiz verilir.
3. **Ses/goruntu talebi ulasmiyor** → `livesession/LiveSessionService.kt`:
   seffaf (Android'in zorunlu gosterge isigi/bildirimiyle), sure sinirli
   (en fazla 2 dk) canli oturum + SOS modulu.

## iOS

Apple, Device Owner'in karsiligi olan hicbir mekanizma sunmuyor: arka planda
kalici mikrofon/kamera erisimi veya uygulamanin kaldirilamaz olmasi iOS'ta
teknik olarak mumkun degil. iOS tarafinda ancak Apple'in kendi Screen Time
API'si ile ekran suresi + uygulama engelleme + icerik filtresi yapilabilir.
Bu depo su an icin Android'e odaklanmistir.

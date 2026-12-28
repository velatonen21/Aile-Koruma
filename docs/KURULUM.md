# Aile Koruma Uygulamasi - Kurulum Rehberi

Bu depo uc parcadan olusur:
- `backend/` - Node.js + Firebase (Firestore + FCM) API sunucusu
- `child-app/` - Cocugun Android cihazina kurulan uygulama (Device Owner)
- `parent-app/` - Ebeveynin kendi telefonuna kurdugu kontrol uygulamasi

iOS notu: Apple, Device Owner'in Android'deki karsiligi olan bir mekanizmayi
(arka planda kalici mikrofon/kamera erisimi, uygulamanin kaldirilamaz olmasi)
hicbir sekilde sunmuyor. iOS tarafinda ancak Apple'in kendi Screen Time /
Family Controls API'si ile ekran suresi + uygulama engelleme + icerik filtresi
yapilabilir; ses/goruntu/SOS modulu iOS'ta uygulanamaz. Bu depo Android
odaklidir.

---

## 1) Backend'i ayaga kaldirma

1. Firebase Console'da yeni bir proje olusturun (https://console.firebase.google.com).
2. **Project Settings > Service accounts > Generate new private key** ile
   `firebase-service-account.json` dosyasini indirin, `backend/` klasorune koyun.
3. Firestore'u **Native mode**'da etkinlestirin.
4. Cloud Messaging (FCM) etkin olsun (varsayilan olarak etkindir).
5. Kurulum:
   ```bash
   cd backend
   npm install
   cp .env.example .env
   # .env icindeki JWT_SECRET'i degistirin (32+ karakter rastgele deger)
   export GOOGLE_APPLICATION_CREDENTIALS=./firebase-service-account.json
   npm start
   ```
6. Saglik kontrolu: `curl http://localhost:8080/health` → `{"ok":true,...}` donmeli.
7. **Production'a deploy:** Cloud Run, Render, Railway veya benzeri bir servise
   deploy edin (Node.js destekleyen herhangi biri calisir). HTTPS zorunludur
   (Android cihazlar HTTP'ye izin vermez, cleartext trafik kapalidir).

---

## 2) Android projelerini Firebase'e baglama

1. Firebase Console'da ayni projeye **iki ayri Android uygulamasi** ekleyin:
   - Paket adi: `com.ailekoruma.child` (cocuk uygulamasi)
   - Paket adi: `com.ailekoruma.parent` (ebeveyn uygulamasi)
2. Her biri icin indirilen `google-services.json` dosyasini ilgili
   `child-app/app/` ve `parent-app/app/` klasorlerine kopyalayin.
3. `child-app/app/src/main/java/.../sync/ApiClient.kt` ve
   `parent-app/app/src/main/java/.../network/ParentApiClient.kt`
   icindeki `BASE_URL` degerini kendi backend adresinizle degistirin.

---

## 3) APK derleme

```bash
cd child-app && ./gradlew assembleRelease   # app/build/outputs/apk/release/
cd parent-app && ./gradlew assembleRelease
```

Ebeveyn uygulamasini normal yoldan (APK kurulumu veya kendi Play Console
hesabinizdan kapali test kanali olarak) kendi telefonunuza kurun.

---

## 4) Cocugun cihazinda Device Owner kurulumu (EN ONEMLI ADIM)

Mevcut uygulamanin "izinler surekli sifirlaniyor / kilit bir sure
islevsiz kaliyor" sorununun koku, cocuk uygulamasinin normal bir kullanici
uygulamasi gibi kurulmus olmasidir. Asagidaki adimlar, Google'in resmi
Android Enterprise "Device Owner" provisioning akisidir (Family Link, Bark
gibi uygulamalarin kullandigi AYNI resmi mekanizma - gizli bir yontem
degildir):

### Onemli: Bu islem cihazdaki TUM verileri siler (fabrika sifirlama)

1. **APK'yi bir web sunucusuna veya Firebase App Distribution'a yukleyin**,
   indirilebilir bir URL elde edin (QR kod bu URL'i + checksum'i tasiyacak).
2. Cocugun cihazini fabrika ayarlarina sifirlayin (Ayarlar > Sistem > Sifirla,
   veya kutudan cikmis sifir cihaz).
3. Ilk kurulum ekraninda (dil secimi sonrasi, Wi-Fi'ye baglanmadan once) ekrana
   **6 kez hizlica dokunun**. Bu, Android'in QR kod ile Device Owner
   provisioning akisini acar.
4. Acilan kamerayla, asagidaki alanlari iceren bir QR kod okutun (QR kodu
   https://www.qr-code-generator.com gibi bir araçla veya `zxing` kutuphanesi
   ile kendiniz olusturabilirsiniz):
   ```json
   {
     "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME":
       "com.ailekoruma.child/.admin.ChildDeviceAdminReceiver",
     "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION":
       "https://sizin-sunucunuz.com/aile-koruma-child.apk",
     "android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM":
       "<APK'nin SHA-256 checksum'i, base64url>",
     "android.app.extra.PROVISIONING_WIFI_SSID": "EvinizinWifiAdi",
     "android.app.extra.PROVISIONING_WIFI_PASSWORD": "wifi-sifresi",
     "android.app.extra.PROVISIONING_SKIP_ENCRYPTION": false
   }
   ```
   Checksum'i hesaplamak icin:
   ```bash
   # SHA-256 checksum'i (provisioning'in istedigi formatta, base64url, padding'siz)
   keytool -printcert -jarfile aile-koruma-child.apk # veya apksigner ile
   ```
5. Cihaz APK'yi indirir, kurar ve otomatik olarak **Device Owner** yapar.
   `ChildDeviceAdminReceiver.onProfileProvisioningComplete()` tetiklenir ve
   izinler (mikrofon, kamera, konum) OTOMATIK + KALICI olarak verilir -
   **bir daha asla sorulmaz**.
6. Uygulama acilinca cikan **PairingActivity** ekraninda, ebeveyn
   uygulamasindan (+ Cihaz Ekle) aldiginiz 6 haneli kodu girin. Cihaz artik
   ailenize baglidir.

### Alternatif (daha kolay ama daha az saglam): Device Admin modu

Yukaridaki QR akisini uygulamak istemiyorsaniz, uygulamayi normal APK olarak
kurup Ayarlar > Guvenlik > Cihaz Yoneticileri'nden `ChildDeviceAdminReceiver`'i
elle etkinlestirebilirsiniz. Bu durumda:
- Kilit/senkron mimarisi (Bolum budaki en buyuk sikayetiniz) **yine de tam
  calisir** - o sorunu cozen sey Device Owner degil, sunucu-otoriter durum +
  FCM + WorkManager mimarisidir (bkz. `sync/` paketi).
- Ancak mikrofon/kamera/konum izinleri **normal Android izin dialoglariyla**
  tek tek verilmesi gerekir ve kullanici (cocuk) bunlari istedigi an geri
  alabilir - Device Owner'daki gibi "kalici ve sessiz" olmaz.

---

## 5) Pil optimizasyonu

Device Owner modunda otomatik yapilir. Device Admin modunda, cihazda elle:
Ayarlar > Pil > Aile Koruma > Kisitlanmamis (OEM'e gore adim degisebilir;
Xiaomi/Huawei/Samsung ozellikle agresif pil yonetimine sahiptir ve ek olarak
o markaya ozel "otomatik baslatma" izni de verilmelidir).

---

## 6) Test senaryolari

`docs` artifact'indaki Bolum 8'deki tabloyu kullanarak kurulumu dogrulayin:
kilit push, ucak modu/kilit kalicilig, reboot sonrasi otomatik baslama,
24 saat sonra izinlerin tekrar sorulmamasi, uninstall engeli, canli dinleme
suresi, SOS, sunucu erisilemezliginde fail-safe davranis.

---

## 7) Yasal hatirlatma

Bu uygulama, Android'in mikrofon/kamera gostergesini gizlemez ve gizlemeye
calismaz; bu gostergeler isletim sistemi tarafindan zorunlu kilinir.
Reşit olmayan cocuklar icin ebeveyn gozetimi amaciyla kullanim, KVKK/GDPR
kapsaminda genel olarak mesru bir gerekcedir, ancak yerel mevzuati (ozellikle
18 yasini doldurmus bireyler icin kullanilmamasi gerektigini) kendi
hukuki danismaniniza teyit ettirmenizi oneririz.

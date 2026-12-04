# Yayın Kontrol Listesi

## 1. Yasal ve içerik onayları (yayından önce zorunlu)

- [ ] **Ezan sesleri lisansı**: `azan1.ogg` ve `azan2.ogg` için cami yönetiminden yazılı izin alındı; belge `docs/licenses/` altında; [AUDIO_LICENSES.md](AUDIO_LICENSES.md) güncellendi. *(Şu an: EXTERNAL RESOURCE REQUIRED)*
- [ ] **Hesaplama profili**: PrayerTime.info Brüksel saatleri caminin resmi takvimiyle karşılaştırıldı; farklar açıkça belirtildi.
- [ ] Cami bilgileri (adres, telefon, sosyal medya) son kez teyit edildi.
- [ ] [PRIVACY.md](PRIVACY.md) mağaza gizlilik formuyla eşleşiyor.

## 2. İmzalama

Proje kökünde `keystore.properties` (depoya **eklenmez**, `.gitignore`'da):

```properties
storeFile=release-keystore.jks
storePassword=********
keyAlias=balkancami
keyPassword=********
```

Keystore üretimi (bir kez, güvenli yerde sakla):

```bash
keytool -genkeypair -v -keystore release-keystore.jks \
  -alias balkancami -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Balkan Cami, O=Balkan Cami, L=Bruxelles, C=BE"
```

`keystore.properties` yoksa `assembleRelease` **imzasız** APK üretir; bu durumda yayın yapılmamalıdır.

## 3. Sürüm numaraları

- [x] `app/build.gradle.kts` → `versionCode` artırıldı (şu an `8`).
- [x] `versionName` güncellendi (şu an `1.3.3`).
- [ ] [CHANGELOG.md](CHANGELOG.md) güncellendi.

## 4. Derleme ve doğrulama

```bash
./gradlew clean
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest     # tüm güncel testler geçmeli
./gradlew :app:lintDebug             # 0 hata
./gradlew :app:assembleRelease       # imzalı APK / AAB
```

- [ ] `app/build/outputs/apk/release/app-release.apk` imzalı üretildi.
- [ ] Play için AAB: `./gradlew :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`
- [ ] APK imzası doğrulandı: `apksigner verify --print-certs app-release.apk`
- [ ] R8 sonrası uygulama açılıyor (mapping dosyası `app/build/outputs/mapping/release/mapping.txt` arşivlendi).

## 5. Cihaz testi (en az 3 cihaz: Android 8, 12, 14+)

- [ ] Temiz kurulum, ilk açılış, onboarding.
- [ ] Bildirim izni akışı (13+), kesin alarm izni (12+).
- [ ] Bir vakit alarmı: görsel bildirim doğru saatte.
- [ ] Tam ezan: yalnızca tam ezan, kısa ses yok, çakışma yok, durdurma çalışıyor.
- [ ] Sunrise'ta tam ezan çalmıyor.
- [ ] Ön hatırlatma doğru dakikada, tam ezan içermiyor.
- [ ] Yeniden başlatma / saat dilimi değişimi sonrası alarmlar geri kuruluyor.
- [ ] Kıble: sensör, kalibrasyon, konum izni, red durumu.
- [ ] Üç widget boyutu.
- [ ] Altı dil, karanlık/aydınlık tema, 12/24 saat.
- [ ] Uçak modu / çevrimdışı açılış.

## 6. Mağaza hazırlığı

- [ ] 512×512 ikon (`docs/play-icon-512.png`), 1024×500 feature graphic.
- [ ] En az 2 telefon ekran görüntüsü (gerçek cihazdan).
- [ ] Kısa açıklama (80 karakter) ve tam açıklama; `tr`, `en` (gerekirse `fr`, `nl`).
- [ ] Veri güvenliği formu: FCM kurulum/kayıt belirteçleri, konu abonelikleri ve sağlayıcıların veri işleme faaliyetleri güncel SDK dokümantasyonuna göre değerlendirilir; konum yalnızca cihazda işlenir.
- [ ] İzin beyanları: `SCHEDULE_EXACT_ALARM` (çekirdek işlev: namaz vakti alarmı), `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (ezan), konum isteğe bağlı.
- [ ] İçerik derecelendirmesi anketi.

## 7. Sonrası

- [ ] Sürüm etiketi: `git tag v1.3.2`.
- [ ] `mapping.txt` ve keystore yedeği güvenli arşivde.
- [ ] [IMPLEMENTATION_STATUS.md](../IMPLEMENTATION_STATUS.md) son duruma göre güncellendi.

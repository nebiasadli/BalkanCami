# Kıble Düzeltme Raporu — V7.0

## 1. Bulunan gerçek hatalar (dosya ve satır düzeyinde)

| # | Hata | Nerede | Etki | Düzeltme |
|---|---|---|---|---|
| 1 | Ekran dönüşü **her zaman 0** okunuyordu | `QiblaSensorEngine.displayRotation()` — `context.display?.rotation`, motor `@Singleton` ve `ApplicationContext` ile oluşturuluyor | Uygulama döndürülebilir (manifest'te `screenOrientation` yok). Landscape'te sensör matrisi yeniden eşlenmediği için yön **90° hatalı** | Döndürme artık ekrandan geliyor: `QiblaScreen` `LocalView.display.rotation` değerini `setDisplayRotation()` ile veriyor; matris buna göre `remapCoordinateSystem` ile dönüştürülüyor |
| 2 | İki rakip kıble göstergesi | `QiblaScreen.QiblaCompass` — kadranla birlikte dönen dekoratif üçgen + ayrı ok | Kadran üzerindeki üçgen kuzeyi işaret ederken ok kıbleyi gösteriyordu; kullanıcı yanlış işareti kıble sanabiliyordu | Dekoratif üçgen kaldırıldı; tek kıble oku `shortestAngleDifference(kıble, yön)` ile çiziliyor |
| 3 | Filtre durumu ekranlar arasında taşınıyordu | `QiblaSensorEngine` `@Singleton`, `smoothHeading` önceki açıyı saklıyor | Ekrana dönüldüğünde ilk kare eski açıdan yeni açıya animasyon yapıyor, yön bir an yanlış görünüyordu | `start()` ve konum değişiminde `resetHeading()`; ayrıca `stop()` temizliği |
| 4 | Gerçek kuzey düzeltmesi konum gelmeden 0 kabul ediliyordu | `declinationDegrees()` konum yoksa 0 dönüyordu | Konum gelene kadar manyetik kuzey gerçek kuzey sayılıyor (Brüksel'de ~1.5°, başka yerlerde 20°'ye kadar) | Sapma konuma bağlı önbelleklendi (10 dk TTL, konum değişince geçersiz); konum gelince filtre sıfırlanıyor |
| 5 | Doğruluk yetersizken "hizalandınız" ve titreşim | `QiblaUiState.aligned` yalnızca açıya bakıyordu | Güvenilmez manyetometre ile yanlış onay/titreşim | `aligned` artık `accuracy >= MEDIUM` şartına bağlı; düşük doğrulukta kalibrasyon uyarısı |
| 6 | Tolerans 5°, şartname ±3° | `QiblaCalculator.isAligned` varsayılanı | Tutarsız eşik | `ALIGNMENT_TOLERANCE_DEGREES = 3.0` |
| 7 | Göreceli açı normalize edilmiyordu | `markerRotation = bearing - heading` | 180°'yi aşan durumlarda gereksiz uzun dönüş | `shortestAngleDifference` (−180..180) |
| 8 | Matematiksel olarak belirsiz yön | Kâbe'de/antipodda `atan2(0,0)` | Tanımsız açı üretilebiliyordu | `hypot < 1e-12` → `null`; UI "Kıble yönü bu konumda hesaplanamıyor" gösterir |
| 9 | Kâbe sabiti referanstan 0.000013° farklı | `Kaaba.LATITUDE` | Ölçülemeyecek kadar küçük ama referansla birebir değil | 21.4225 / 39.8262 (PrayerTime.info referansı) |
| 10 | Sabit şehir/konum kalıntısı | Önceki sürümde `QiblaLocationMode` kaldırılmıştı | — | Kıble kodunda Brüksel koordinatı/açısı yok; `PrayerApiConfig` kıble tarafından import edilmiyor |

## 2. Kaldırılan sabit konum bağımlılıkları

- Brüksel/Belçika koordinatı, cami adresi, 123.5° kıble açısı ve `PrayerTime.info` JSON'undaki
  `latitude`/`longitude`/`qibla_degrees_from_north` kıble hesaplamasında **kullanılmıyor**.
- Konum yoksa Belçika'ya dönüş yok: `qiblaBearing = null`, "--" ve açıklama gösterilir.
- Namaz vakitleri sabit Brüksel endpoint'ini kullanmaya devam eder; iki sistem arasında kod
  bağımlılığı yoktur.

## 3. Yeni konum altyapısı

`core/qibla/LocationProvider.kt`

- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`, yalnızca kıble ekranı açıkken.
- `LocationManager` (Play Services gerekmez): GPS → NETWORK → PASSIVE.
- 2 dakikadan yeni önbellek anında kabul; değilse tek taze fix, 12 sn sınır; en fazla 30 dk eski
  önbellek; daha eskisi kullanılmaz.
- `isLocationEnabled()` ve sistem konum ayarı intent'i; arka plan konum izni istenmez.

## 4. Great-circle hesaplama motoru

`core/qibla/QiblaCalculator.kt`

```text
y = sin(Δλ) · cos(φ2)
x = cos(φ1) · sin(φ2) − sin(φ1) · cos(φ2) · cos(Δλ)
bearing = atan2(y, x) → derece → 0..360 normalizasyon
```

- Kâbe: 21.4225 N, 39.8262 E; Double hassasiyet.
- Geçersiz enlem/boylam, (0,0), NaN/sonsuz, Kâbe'nin kendisi ve antipod → `null`.
- `trueHeading = magneticHeading + declination` (sapma **bir kez**).
- `relativeQibla = qiblaBearing − trueHeading`, en kısa yoldan (−180..180).
- `shortestAngleDifference`, `isAligned(±3°)`, `isHeadingReliable(accuracy)`.

## 5. Sensör yönetimi

`core/qibla/QiblaSensorEngine.kt`

- Öncelik: `TYPE_ROTATION_VECTOR` → `TYPE_GEOMAGNETIC_ROTATION_VECTOR` → ivmeölçer + manyetometre.
- `TYPE_GAME_ROTATION_VECTOR` mutlak kuzey için kullanılmaz.
- `getRotationMatrixFromVector` / `getRotationMatrix`, ardından `remapCoordinateSystem`
  (0/90/180/270) ve `getOrientation`; matris geçersizse yön üretilmez.
- `GeomagneticField(lat, lon, alt, zaman)` ile sapma; konum anahtarlı 10 dk önbellek.
- Açısal low-pass (α = 0.2) en kısa yolda; 359°→0° tam tur yok.
- Sensör doğruluğu `onAccuracyChanged` ile izlenir; `UNRELIABLE`/`LOW` → kalibrasyon uyarısı.
- Ekran kapanınca `unregisterListener` + filtre sıfırlama.

## 6. Ekran dönüşü

| Ekran | remap eksenleri |
|---|---|
| ROTATION_0 | yok |
| ROTATION_90 | `AXIS_Y`, `AXIS_MINUS_X` |
| ROTATION_180 | `AXIS_MINUS_X`, `AXIS_MINUS_Y` |
| ROTATION_270 | `AXIS_MINUS_Y`, `AXIS_X` |

Ekran açısı yalnızca bir kez uygulanır; Compose çiziminde kadran `-heading`, ok
`shortestAngleDifference(bearing, heading)` ile döner.

## 7. Açısal filtreleme ve hizalama

- Filtre kısa yay üzerinde çalışır; gerçek dönüşe ~0.5 sn içinde tepki verir.
- Hizalama toleransı ±3°; matematiksel eşik olduğu, sensörün 3° hassasiyet garantisi olmadığı
  arayüzde belirtilir.
- Sensör doğruluğu düşükse "hizalandınız" gösterilmez, titreşim tetiklenmez.
- Sensör yoksa pusula canlıymış gibi çizilmez: kadran sabit, ok çizilmez, sayısal kıble açısı
  gösterilir.

## 8. Değiştirilen Kotlin dosyaları

- `core/qibla/QiblaCalculator.kt` (yeniden yazıldı)
- `core/qibla/QiblaSensorEngine.kt` (yeniden yazıldı)
- `core/qibla/LocationProvider.kt` (mevcut yapı korundu, doğrulama aynı)
- `presentation/qibla/QiblaViewModel.kt` (doğruluk kapısı, `bearingUndefined`, döndürme aktarımı)
- `presentation/qibla/QiblaScreen.kt` (tek gösterge, canlı yön kapısı, yeni uyarılar)
- `domain/model/MosqueInfo.kt` (Kâbe sabiti referans değere çekildi)
- `presentation/qibla/QiblaScreen.kt`, `SettingsScreen.kt` yeni 6 dil stringleri

## 9. Bilinmeyenler

Manyetometre hatası cihaz/kılıf ortamına bağlıdır; yazılım bunu tamamen gideremez. Gerçek cihaz
karşılaştırması bu ortamda yapılamadı (bkz. QIBLA_VALIDATION_REPORT.md).

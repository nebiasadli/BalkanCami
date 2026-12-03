# Kıble Motoru — 1.3.0

## Temel kural

Kıble **yalnızca cihazın gerçek GPS/konum verisinden** hesaplanır. Sabit Brüksel/Belçika
koordinatı, cami adresi, sabit açı, sistem dili, SIM ülkesi veya saat dilimi hiçbir kod yolunda
kullanılmaz. Konum yoksa açı da yoktur; ekran sahte bir yön göstermez.

Namaz vakitleri ayrı bir motordur ve **her zaman** Balkan Cami/Brüksel konumu ve
`Europe/Brussels` saat dilimi ile çalışır (`PrayerCalculationProfile`, `BrusselsTimeProvider`).
Kıble konumu bu hesaba hiçbir şekilde karışmaz.

## Yön hesabı (`QiblaCalculator`)

Kabe koordinatları: 21.422487° K, 39.826206° D (doğrulanmış sabit, `Kaaba`).

```
Δλ = λ₂ − λ₁
y = sin(Δλ) · cos(φ₂)
x = cos(φ₁) · sin(φ₂) − sin(φ₁) · cos(φ₂) · cos(Δλ)
bearing = atan2(y, x)      // 0..360, kuzeyden saat yönünde
```

Sonuç **gerçek kuzey** (true north) yönüdür; manyetik sapma bu değere gömülmez, sensör okumasına
ayrıca uygulanır.

Yardımcılar:

- `normalizeDegrees` → 0..360,
- `shortestDelta(from, to)` → −180..180 kısa dönüş; 0° sınırını doğru geçer,
- `smoothHeading(previous, next, alpha)` → en kısa açısal yolda alçak geçiren filtre,
- `isValidCoordinate` → aralık + NaN + "Null Island" (0,0) reddi,
- `isAligned(heading, bearing, tolerance = 5°)`.

## Sensör (`QiblaSensorEngine`)

- Öncelik: `TYPE_ROTATION_VECTOR` (ivmeölçer + jiroskop + manyetometre füzyonu, konum gerekmez).
- Yedek: `TYPE_GEOMAGNETIC_ROTATION_VECTOR`, ardından `TYPE_ACCELEROMETER` + `TYPE_MAGNETIC_FIELD`
  → `getRotationMatrix` → `getOrientation`.
- **Ekran dönüşü:** matris, `Surface.ROTATION_90/180/270` için `remapCoordinateSystem` ile yeniden
  eşlenir; yatay tutuşta pusula 90° kaymaz.
- **Manyetik sapma:** gerçek enlem, boylam, rakım (varsa) ve zaman ile
  `GeomagneticField(...).declination` hesaplanır; manyetik kuzey gerçek kuzeye çevrilir.
- **Titremesizlik:** `smoothHeading` en kısa açısal farkı %20 oranında uygular. 359°→0° geçişinde
  tam tur oluşmaz, küçük sensör gürültüsü sönümlenir; gerçek dönüşler ~yarım saniyede izlenir.
- `CompassReading(headingDegrees, accuracy, hasSensor, needsCalibration)` akışı `StateFlow` ile
  arayüze verilir; doğruluk `SENSOR_STATUS_*` üzerinden izlenir.
- Sensörler yalnızca ekran görünürken kayıtlıdır (`start`/`stop`); arka planda dinleyici kalmaz.
- Sensör yoksa ekran bunu söyler ve yalnızca hesaplanan kıble açısını gösterir; çalışan pusula
  taklidi yapılmaz.

## Konum (`LocationProvider`)

- Yalnızca framework konum API'si (`LocationManager`) — Google Play Services zorunlu değil.
- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`; **arka plan konum izni istenmez**.
- Tazelik: 2 dakikadan yeni önbellek anında kullanılır; değilse GPS (yoksa NETWORK) üzerinden tek
  seferlik güncelleme istenir (12 sn sınır). 30 dakikadan eski önbellek asla kullanılmaz.
- Durumlar ayrı ayrı yönetilir: izin reddi, konum servisleri kapalı, güncel veri yok, sensör yok,
  doğruluk düşük. Konum servisleri kapalıysa doğrudan `ACTION_LOCATION_SOURCE_SETTINGS` açılır.
- Ekran her `ON_RESUME` olduğunda ve \"Konumu Yenile\" düğmesiyle konum tazelenir; kullanıcı taşınırsa
  açı yeniden hesaplanır.
- Konum yalnızca bellekte tutulur; dosyaya yazılmaz, Firebase/Cloudflare/Facebook'a gönderilmez.
- Kıble ekranından çıkıldığında sensörler bırakılır ve tek seferlik konum isteği sonlanır.

## Arayüz

`QiblaScreen`: dönen kadran, altın Kabe işareti, sabit üst çentik, kıble açısı, doğruluk etiketi,
kalibrasyon uyarısı, hizalama (±5°) ve titreşim. Teşhis kartı konum koordinatlarını, GPS
doğruluğunu (±m), pusula yönünü, sensör doğruluğunu ve sensör varlığını gösterir; \"Konumu Yenile\"
ile yeni ölçüm alınır. Alt bilgi, namaz vakitlerinin Brüksel'e bağlı kaldığını ve gerçek kıble
açısını yazar.

## Test kapsamı

`QiblaCalculatorTest` (13 test):

- 9 şehir için bağımsız referans karşılaştırması: Bakü 207.2°, İstanbul 151.6°, Brüksel 123.5°,
  Londra 119.0°, New York 58.5°, Tokyo 293.0°, Sidney 277.5°, Cape Town 23.4°, Mekke 318.5° (±1°),
- aynı konumun farklı şehirlerde tekrar etmediği,
- Kabe'nin kuzeyinden güneye bakış, 0–360 normalizasyonu, geçersiz koordinat/NaN/(0,0) reddi,
- 0° sınırında kısa dönüş ve ±5° hizalama,
- filtre: 359°→1° geçişinde tam tur yok, gürültü sönümlenirken gerçek dönüş izlenir, NaN girdi.

**DEVICE TEST REQUIRED:** gerçek pusula okuması, manyetik girişim, kalibrasyon figürü, yatay/dikey
dönüş ve GPS doğruluğu yalnızca fiziksel cihazda doğrulanabilir. Bu ortamda sensör donanımı yoktur;
bu nedenle matematik ve filtre testleri otomatik, fiziksel doğruluk manueldir.

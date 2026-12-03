# Kıble Doğrulama Raporu — V7.0

Bu rapor matematiksel testleri fiziksel cihaz testlerinden ayrı tutar.

## 1. Şehir koordinat testleri (otomatik, JVM)

Kâbe 21.4225 N / 39.8262 E, great-circle initial bearing, tolerans ±0.2°.
`app/src/test/java/com/balkancami/app/core/qibla/QiblaReferenceTest.kt` — **geçti**.

| Şehir | Enlem | Boylam | Beklenen | Hesaplanan |
|---|---:|---:|---:|---:|
| Bakü | 40.4093 | 49.8671 | 207.1783° | 207.1783° |
| Brüksel | 50.8503 | 4.3517 | 123.4807° | 123.4807° |
| İstanbul | 41.0082 | 28.9784 | 151.6206° | 151.6206° |
| New York | 40.7128 | −74.0060 | 58.4817° | 58.4817° |
| Tokyo | 35.6762 | 139.6503 | 292.9987° | 292.9987° |
| Sidney | −33.8688 | 151.2093 | 277.4996° | 277.4996° |
| Riyad | 24.7136 | 46.6753 | 243.7979° | 243.7979° |

Sapma: 0.0000° (yuvarlanmış gösterim). Sonuçların tamamı 0–360 aralığında.

Ek olarak doğrulananlar:
- Farklı konumlar farklı açı üretir (Brüksel ile Bakü arasında > 80° fark).
- Geçersiz koordinatlar, (0,0), NaN, Kâbe'nin kendisi ve antipod → `null`.
- Kâbe'nin kuzeyindeki bir nokta 180° döner.

## 2. Sensör matematiği testleri (otomatik)

| Test | Girdi | Beklenen | Sonuç |
|---|---|---|---|
| 1 | kıble 120°, yön 90° | +30° | ✅ |
| 2 | kıble 120°, yön 120° | 0° | ✅ |
| 3 | kıble 120°, yön 150° | −30° | ✅ |
| 4 | hedef 1°, yön 359° | +2° | ✅ |
| 5 | hedef 359°, yön 1° | −2° | ✅ |
| 6 | manyetik 100°, sapma +5° | 105° | ✅ |
| 7 | manyetik 100°, sapma −5° | 95° | ✅ |

Ek testler: ±3° tolerans (116°/120° hizasız, 123°/120° hizalı, 0.5°/359.5° hizalı), doğruluk
eşiği (0/1 güvenilmez, 2/3 güvenilir), normalizasyon (−10→350, 370→10, 720→0), 359.5°→0.5°
yumuşatmanın kısa yoldan gitmesi.

## 3. Mevcut regresyon testleri

`QiblaCalculatorTest` (13 test) korunarak geçti: 9 şehir (±1°), kuzey noktası, geçersiz
koordinatlar, normalizasyon, en kısa fark, 0° sınırı, yumuşatma yakınsaması, NaN girdi.

## 4. Gerçek cihaz testleri

**DEVICE TEST REQUIRED** — bu ortamda fiziksel cihaz/emülatör, manyetometre ve GPS yok. Aşağıdaki
maddeler çalıştırılmadı ve başarılı sayılmadı:

- Telefon 90°/180° döndürüldüğünde yön değişimi; saat yönü ve tersi.
- 359°–0° geçişi ve titreşimsiz animasyon.
- Portrait/landscape (döndürme düzeltmesi kod olarak eklendi, cihazda görülmedi).
- Manyetik sapma düzeltmesi ve pusula kalibrasyon uyarısı.
- İzin reddi, yalnızca yaklaşık konum, konum servisi kapalı, eski konum.
- Çevrimdışı GPS, uçak modu.
- Manyetik sensörü olmayan cihazda sayısal açı ve canlı olmayan pusula.
- Ekrandan çıkınca sensörlerin durması (kod: `DisposableEffect` → `stopSensors`;
  `unregisterListener`).
- PrayerTime.info web kıble dedektörü ile aynı noktada karşılaştırma.

## 5. Cihaz kaynaklı doğruluk sınırları

- Manyetometre doğruluğu kılıf, metal yüzey, hoparlör/mıknatıs ve kalibrasyona bağlıdır.
- `GeomagneticField` modeli bölgesel anomaliyi yaklaşık temsil eder; sabit açı eklenmez.
- Yaklaşık konum izni (coarse) 1–3 km hata verebilir; kıble açısı bu mesafede ~0.01° değişir,
  asıl belirsizlik sensördedir.
- Pusula 3° hassasiyet garantisi vermez; "hizalandınız" yalnızca ±3° matematiksel pencere ve en az
  orta doğruluk için gösterilir.
- Uygulama bu sınırları arayüzde açıkça yazar; kesin sonuç iddiası yoktur.

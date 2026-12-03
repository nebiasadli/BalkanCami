# Namaz Vakti Doğrulama Raporu — PrayerTime.info

## 1. Yöntem

- Kaynak: `https://prayertime.info/api/belgium/brussels.json` (HTTPS GET, anahtarsız).
- Referans kayıt: 3 Aralık 2026, geliştirici tarafından sağlanan gerçek JSON.
- Uygulama değerleri, `PrayerDataMapper` üzerinden aynı JSON ile deterministik birim testinde
  karşılaştırıldı (`PrayerTimeInfoMapperTest`, gerçek dosya `app/src/test/resources/prayertime_brussels.json`).
- Hedef: uygulama ile API arasında **0 dakika** fark.

## 2. Referans gün — 3 Aralık 2026

| Vakit | PrayerTime.info | Uygulama (test) | Fark |
|---|---|---|---|
| İmsak | 06:16 | 06:16 | 0 dk |
| Sabah | 06:26 | 06:26 | 0 dk |
| Güneş | 08:26 | 08:26 | 0 dk |
| Öğle | 12:33 | 12:33 | 0 dk |
| İkindi | 14:20 | 14:20 | 0 dk |
| Akşam | 16:39 | 16:39 | 0 dk |
| Yatsı | 18:32 | 18:32 | 0 dk |

MAWAQIT ekranındaki değerler (06:25 / 08:23 / 12:32 / 14:22 / 16:41 / 18:39) bilinçli olarak
**eşitlenmedi**; uygulama yalnızca PrayerTime.info değerlerini gösterir.

## 3. Test edilen günler

- 30 günün tamamı (2026-12-03 … 2027-01-01) ayrıştırıldı ve doğrulandı.
- Her gün için: tarih ISO, yedi saat geçerli `HH:mm`, kronoloji
  `imsak < fajr < sunrise < dhuhr < asr < maghrib < isha`.
- İmsak'ın Sabah'tan ayrı geldiği doğrulandı (06:16 vs 06:26, 10 dk).
- Tüm günlerde kaynak `PRAYER_TIME_INFO`, saat dilimi `Europe/Brussels`.
- Yaz saati: 2027-07-01 sentetik kaydı ile +02:00 ofseti doğrulandı; kışın +01:00.

## 4. Alarm ve geri sayım doğrulaması

- Alarmlar `PrayerTimes.times` üzerinden kurulur; ekran ile aynı `Instant` değerleri kullanılır.
- `NextPrayerResolverTest`: gece yarısı, Yatsı→Sabah, ilerleme oranı.
- `BrusselsTimeProviderTest`: yaz/kış saati ve gün dönümü dönüşümleri.
- Eski AlAdhan alarmları migration'da iptal edilir (`notification_schedules` temizlenir) ve
  açılışta yeni takvimden yeniden kurulur; geçmiş tetiklenmez.
- **Gerçek AlarmManager tetiklenmesi cihazda doğrulanmadı** (DEVICE TEST REQUIRED).

## 5. Hata senaryoları (birim testli)

| Senaryo | Davranış |
|---|---|
| Bozuk JSON | `SerializationException` → MALFORMED_RESPONSE; yerel veri korunur |
| Eksik zorunlu saat | Gün reddedilir; diğer günler yazılır |
| Geçersiz saat (25:00) | Gün reddedilir |
| Kronoloji ihlali | Gün reddedilir |
| Yinelenen tarih | Tek kayıt (son değer) |
| Yanlış slug / ülke / saat dilimi | Tüm yanıt reddedilir (INVALID_DATA) |
| Boş `days` | Tüm yanıt reddedilir |
| Bilinmeyen yeni alanlar | Yok sayılır, ayrıştırma sürer |
| HTTP 404/429/500, zaman aşımı | API_ERROR / API_UNREACHABLE; yerel veri korunur |
| 30 gün doldu | Pencere yenilenir; veri yoksa "vakit bilgisi henüz mevcut değil" |

## 6. Çevrimdışı

Room'da saklanan doğrulanmış günler okunur; ağ isteği yapılmaz. Yerel veri yoksa sahte saat
üretilmez, ana ekran "Namaz vakti verisi yok" durumunu gösterir.

## 7. Sınırlar

- **Gerçek uç noktaya canlı istek bu ortamda çalıştırılmadı** (ağ erişimi kısıtlı); şema ve
  değerler geliştiricinin sağladığı gerçek yanıt + OpenAPI belgesiyle doğrulandı. Uygulama ilk
  açılışta gerçek endpointten indirir.
- Cihazda gösterilen saatlerin ekran görüntüsü alınmadı (cihaz yok).
- Widget ve bildirim çıktısı cihazda test edilmedi.

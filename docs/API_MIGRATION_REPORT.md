# API Geçiş Raporu — AlAdhan → PrayerTime.info (1.3.1 / V7.0)

## 1. Neden

Gerçek cihaz karşılaştırmasında AlAdhan vakitleri Balkan Cami'nin yayınladığı vakitlerden
farklıydı. Geliştirici kararıyla AlAdhan tamamen kaldırıldı ve PrayerTime.info API'sine geçildi.
Yeni kaynak, caminin resmi takvimi değildir; uygulama bunu kaynak açıklamasında belirtir.

## 2. Kaldırılan AlAdhan bileşenleri

| Dosya / bileşen | İşlem |
|---|---|
| `core/network/AlAdhanApi.kt` | **Silindi** (timingsByCity, calendarByCity month/year, methods, coordinate endpoint) |
| `core/network/dto/AlAdhanDtos.kt` | **Silindi** (Timings/Month/Year/Meta/Hijri DTO'ları) |
| `core/network/NetworkModule.kt` | `api.aladhan.com` base URL ve `AlAdhanApi` sağlayıcısı kaldırıldı |
| `core/network/PrayerDataMapper.kt` | AlAdhan yanıt eşlemesi tamamen yeniden yazıldı |
| `data/repository/PrayerRepositoryImpl.kt` | Yıllık/aylık AlAdhan çağrıları, method/school/latitudeAdjustment parametreleri kaldırıldı |
| `domain/model/PrayerCalculationProfile.kt` | **Silindi** (Diyanet method 13 geçici profili, `calculation_profiles` tablosu ve DAO'su) |
| `domain/model/PrayerType.kt` | `PrayerDataSource.ALADHAN_API` → `PRAYER_TIME_INFO` |
| Hicri tarih | AlAdhan `date.hijri` alanı yerine cihaz üzerinde Umm al-Qura hesabı |

AlAdhan yedek kaynak olarak **kullanılmıyor**: hata durumunda yalnızca doğrulanmış yerel
PrayerTime.info verisi gösterilir, yoksa hiç vakit gösterilmez.

## 3. Yeni PrayerTime.info bileşenleri

| Bileşen | Görev |
|---|---|
| `core/network/PrayerApiConfig.kt` | Tek merkezi yapılandırma: `https://prayertime.info/`, `api/belgium/brussels.json`, slug'lar, saat dilimi, lisans, dokümantasyon URL'i |
| `core/network/PrayerTimeInfoApi.kt` | Retrofit arayüzü, tek GET, API anahtarı/header yok |
| `core/network/dto/PrayerTimeInfoDtos.kt` | Gerçek şemaya birebir DTO'lar; her alan varsayılanlı, bilinmeyen alanlar yok sayılır |
| `core/network/PrayerDataMapper.kt` | Metadata doğrulama, gün doğrulama, saat eşleme, Hicri hesap |
| `core/time/HijriCalendar.kt` | Çevrimdışı Hicri tarih |
| `data/repository/PrayerRepositoryImpl.kt` | 24 saatlik önbellek, tek uçuş (Mutex), atomik yazma, hata sınıflandırma |

`qibla_degrees_from_north` alanı DTO'da opsiyonel olarak okunur ama **hiçbir yerde kullanılmaz**;
kıble modülü bu dosyaya bağımlı değildir.

## 4. JSON şeması ve eşleme

```
city, slug, country, country_slug, latitude, longitude, timezone,
qibla_degrees_from_north, method, authority, madhab, generated,
license, source, fields[], days[{date, imsak, fajr, sunrise, dhuhr, asr, maghrib, isha}]
```

| API alanı | Uygulama |
|---|---|
| `imsak` | `PrayerTimes.imsak` (ayrı alan; Sabah'tan türetilmez) |
| `fajr` | `PrayerType.FAJR` — Sabah ezanı ve alarmı |
| `sunrise` | `PrayerType.SUNRISE` — tam ezan yasak |
| `dhuhr`, `asr`, `maghrib`, `isha` | İlgili `PrayerType` |
| `method` / `authority` / `license` | `sync_metadata` içinde saklanır, Ayarlar ekranında gösterilir |
| `slug` / `country_slug` / `timezone` | Doğrulama için; çevrilebilir metinlere göre kontrol yapılmaz |

Saatler `HH:mm` olarak Brussels duvar saati kabul edilir ve `Europe/Brussels` bölgesiyle mutlak
`Instant`'a çevrilir; yaz/kış saati geçişleri Java Time ile yönetilir. API saatlerine dakika
eklenmez/çıkarılmaz, MAWAQIT ile eşitleme yapılmaz.

## 5. Room migration (v2 → v3)

`AppDatabase.VERSION = 3`, `MIGRATION_2_3`:

- `prayer_days` + `apiMethod`, `apiGeneratedAtEpochMillis`
- `sync_metadata` + `methodLabel`, `authorityLabel`, `licenseLabel`, `generatedAtIso`
- `calculation_profiles` tablosu düşürüldü
- Gelecekteki (`dateIso >= date('now')`) `ALADHAN_API` satırları silindi; geçmiş satırlar tarih
  olarak korunur
- `notification_schedules` temizlendi (eski saatlere kurulu alarmlar); alarmlar yeni doğrulanmış
  takvimden yeniden kurulur

`fallbackToDestructiveMigration` **kullanılmadı**; yalnızca downgrade'de fallback var. Kullanıcı
tercihleri (DataStore: dil, tema, bildirim/ses/ön hatırlatma, titreşim) ve Facebook bildirim
geçmişi korunur.

## 6. Senkronizasyon ve önbellek

- Kaynak ~30 günlük hareketli takvim verir; yıllık veri **uydurulmaz**.
- `ensureCalendar`: veri bugünü kapsıyorsa ve son başarılı senkronizasyon 24 saatten yeniyse ağ
  isteği yapılmaz; pencere 3 günden az kaldıysa yenilenir.
- `refresh()`: tek eşzamanlı istek (Mutex), yanıt tamamen doğrulandıktan sonra tek `upsertAll`.
- Hatalı/eksik yanıt mevcut geçerli takvimi **silmez**; çevrimdışıyken yerel veri kullanılır.
- WorkManager günlük periyodik senkronizasyon; AlarmManager zamanlaması bundan bağımsız.
- Uygulama açılışında yalnızca bugün yoksa veya pencere bitiyorsa anlık senkron istenir.

## 7. 30 günlük sınır

Aylık/yıllık takvim ekranları korunur; yalnızca gerçekten veri bulunan tarihler gösterilir.
Veri olmayan günlerde `--:--` ve "Bu tarih için vakit bilgisi henüz mevcut değil" açıklaması
görünür. Günler ilerledikçe yeni kayıtlar eklenir, geçmiş kayıtlar silinmez.

## 8. Hicri tarih

PrayerTime.info Hicri alan sağlamaz. AlAdhan'a bağımlı eski alan kaldırıldı; tarih cihazda
`java.time.chrono.HijrahChronology` (Umm al-Qura) ile hesaplanır. Dini otoritelerin hilal
ilanına göre bir gün fark olabileceği mevcut `calendar_hijri_note` metniyle belirtilir.

## 9. Lisans ve kaynak belirtme (CC BY 4.0)

- Sağlayıcı: **PrayerTime.info**, `https://prayertime.info/api/belgium/brussels.json`
- Lisans: CC BY 4.0 — `https://creativecommons.org/licenses/by/4.0/`
- Hesaplama yöntemi API'nin `method` alanından okunur, sabit metin gösterilmez.
- Ayarlar → Namaz Vakitleri bölümünde kaynak, yöntem, lisans ve "caminin resmi takvimi değildir"
  notu gösterilir; Hakkında ve Gizlilik metinleri güncellendi, lisanslar listesine
  PrayerTime.info (CC BY 4.0) ve GeoNames (CC BY 4.0) eklendi.
- Koordinatlar için GeoNames atfı korunur.

## 10. Mevcut sisteme etkiler

- Ana ekran, sıradaki namaz, dairesel geri sayım, widget'lar, takvim, alarmlar ve ezan aynı
  doğrulanmış `PrayerTimes` modelini kullanır; ekran ile alarm arasında kaynak farkı yoktur.
- Kıble modülü PrayerTime.info'dan hiçbir koordinat veya açı okumaz (bkz. QIBLA_FIX_REPORT.md).
- Facebook/FCM/Cloudflare/D1 altyapısı değişmedi; backend'e dokunulmadı, yeni backend ZIP
  üretilmedi.
- Dil, tema, bildirim/ses tercihleri ve bildirim geçmişi korunur.

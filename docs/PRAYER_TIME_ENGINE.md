# Namaz Vakti Motoru

## Zaman kaynağı: `BrusselsTimeProvider`

Uygulamadaki tüm "şimdi" değerleri tek bir yerden gelir ve **her zaman** `Europe/Brussels` saat dilimindedir; cihaz başka bir saat diliminde olsa bile geri sayım, gösterilen saat ve alarm anları tutarlı kalır.

```kotlin
class BrusselsTimeProvider(private val clock: Clock = Clock.systemUTC()) {
    val zone: ZoneId = ZONE_ID                  // Europe/Brussels
    fun now(): ZonedDateTime                    // Brüksel duvar saati
    fun instant(): Instant                      // mutlak an
    fun today(): LocalDate
    fun toInstant(date, time): Instant          // duvar saati → mutlak an (DST doğru)
    fun dateOrNext(previous): LocalDate         // gece yarısı geçişi
    fun deviceZoneDiffers(): Boolean
}
```

`Clock` Hilt ile enjekte edilir; testler sabit saatle DST, ay/yıl geçişi ve 29 Şubat'ı deterministik doğrular. `PrayerZone.BRUSSELS` statik yardımcısı DI olmayan yerler (widget, test) içindir.

## Vakit modeli

`PrayerType`: `FAJR`, `SUNRISE`, `DHUHR`, `ASR`, `MAGHRIB`, `ISHA` — gösterim sırası `ordered`.

- `FAJR` ve **İmsak ayrıdır**. Ekranda geleneksel "İmsak / Sabah" kartı gösterilir; **sabah ezanı alarmı her zaman Fajr değerinden** kurulur. İmsak, PrayerTime.info yanıtındaki `imsak` alanından okunur; türetilmez.
- `SUNRISE` namaz değildir (`isFardPrayer = false`); **tam ezan asla çalmaz**, varsayılan olarak bildirimi kapalıdır.

`PrayerTimes`: tarih, `Map<PrayerType, Instant>`, `imsak`, hicri tarih, bölge, profil kimliği, kaynak (`PRAYER_TIME_INFO`, `CACHED`, `APPROVED_MOSQUE_CALENDAR`, `NONE`), güncelleme zamanı. `chronological()` yardımcısı vakitleri sırayla döndürür.

## Ayrıştırma (`PrayerTimeParser`)

Kabul edilen biçimler:

| Girdi | Davranış |
|---|---|
| `2026-11-29T06:20:00+01:00` | ISO ofseti aynen kullanılır (DST doğru) |
| `06:20` / `6:20` | Brüksel duvar saati kabul edilir |
| `06:20 (CET)` | Parantezli sonek temizlenir |
| `06:20:30` | Saniyeli biçim |

- ISO tespiti `^\d{4}-\d{2}-\d{2}T` ile yapılır; böylece `"06:20 (CET)"` içindeki **T** harfi yanlışlıkla ISO sanılmaz.
- Biçimlendiriciler `ResolverStyle.STRICT` kullanır: `24:00` ve `12:61` **reddedilir**, sessizce taşınmaz.
- Geçersiz değerler istisna fırlatmaz, `null` döner.

## Sıradaki vakit (`NextPrayerResolver`)

`resolve(now, bugün, yarın)`:

- Şu an Fajr'dan önceyse → bugünün Fajr'ı (`İmsak asla alarm zamanı olarak kullanılmaz`).
- Gün içinde sıradaki ilk vakit (Sunrise dahil, bir zaman girdisi olarak).
- İsha'dan sonra → **yarının Fajr'ı**; yarın verisi yoksa `null` döner (uydurma zaman üretilmez).
- Kalan süre asla negatif değildir; ilerleme 0..1 aralığına sıkıştırılır.

## Hesaplama profili

`PrayerCalculationProfile`:

```kotlin
PROVISIONAL = PrayerCalculationProfile(
    id = "diyanet-13-provisional",
    method = 13, school = 0, latitudeAdjustmentMethod = 3,
    timezone = "Europe/Brussels", lat = 50.8503, lon = 4.3517,
    approvedByMosque = false,
)
```

- **Bu profil cami tarafından onaylanmamıştır.** Uygulama bunu "geçici" olarak sunar; hiçbir yerde "onaylı" denmez.
- Cami onaylı yöntem + dakika ofsetleri geldiğinde `PrayerCalculationProfile.approved(...)` ile `mosque-approved-v{n}` profili kaydedilir (`saveApprovedProfile`); `currentProfile()` onaylı profili öncelikler.
- Profil değişikliği takvimin yeniden indirilmesini gerektirir (profil kimliği her gün kaydında saklanır).

## Alarm penceresi

`PrayerAlarmScheduler` yalnızca **4 günlük** yuvarlanan pencereyi AlarmManager'a verir (`WINDOW_DAYS = 4`). Pencere her alarm ateşlendiğinde, önyüklemede, saat/dilim değişiminde ve uygulama açılışında yeniden kurulur.

`requestCode = (epochDay % 100000) * 100 + prayer.ordinal * 10 + event.ordinal`

- Deterministik ve çakışmasız: aynı (tarih, vakit, olay) her zaman aynı kodu üretir; yeniden zamanlama kopya oluşturamaz, iptal tam olarak bir alarmı hedefler.
- `PRAYER_TIME` ve `PRE_REMINDER` farklı ofsetlerdedir; 10 yıllık kod döngüsü pratikte çakışmaz (birim testiyle doğrulanır).

Kesin alarm izni (`SCHEDULE_EXACT_ALARM`) varsa `setExactAndAllowWhileIdle`, yoksa `setAndAllowWhileIdle` kullanılır; `SecurityException` alınırsa kesin olmayan moda düşülür. `USE_EXACT_ALARM` **kullanılmaz** (Play politikası).

## Gecikmiş alarmlar

`PrayerAlarmReceiver`: planlanan andan itibaren **10 dakikadan** fazla gecikmiş alarm gösterilmez; `notification_history` tablosuna `SKIPPED`/`stale` olarak yazılır. Böylece cihaz kapalıyken biriken eski bildirimler toplu halde patlamaz.

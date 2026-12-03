# PrayerTime.info Entegrasyonu

## Uç nokta

```
GET https://prayertime.info/api/belgium/brussels.json
```

- HTTPS, JSON, API anahtarı yok, hesap yok, kimlik doğrulama yok.
- Sabit Brüksel takvimi; cihaz konumu, dili, SIM'i veya saat dilimi isteği değiştirmez.
- Sağlayıcı ~30 günlük hareketli takvim verir (`days[0]` genelde bugün).
- Lisans: CC BY 4.0. Kaynak ve yöntem arayüzde gösterilir.

Yapılandırma tek yerde: `core/network/PrayerApiConfig.kt`
(`BASE_URL`, `BRUSSELS_PATH`, slug'lar, `Europe/Brussels`, lisans/dokümantasyon URL'leri).

## İstemci

- `PrayerTimeInfoApi` — tek `@GET`, dönüş `PrayerTimeInfoResponse`.
- Ayrı `@PrayerClient` OkHttp: 15 sn bağlantı, 30 sn okuma, 45 sn çağrı, `retryOnConnectionFailure`.
- Log seviyesi BASIC; yanıt gövdesi loglanmaz, kişisel veri yok.
- Cloudflare Worker istemcisi (`@NotificationClient`) ayrıdır; biri diğerini etkilemez.

## Doğrulama (`PrayerDataMapper`)

1. `slug == brussels`, `country_slug == belgium`, `timezone == Europe/Brussels`, koordinatlar geçerli.
2. Her gün: ISO tarih + yedi zorunlu saat; `HH:mm` katı biçim.
3. Kronoloji: `imsak < fajr < sunrise < dhuhr < asr < maghrib < isha`.
4. Geçersiz gün atlanır; geçerli gün kalmazsa tüm yanıt reddedilir.
5. Yinelenen tarih tekilleştirilir (son kayıt geçerli).
6. Bilinmeyen JSON alanları yok sayılır (`ignoreUnknownKeys`).

`qibla_degrees_from_north`, `latitude`, `longitude` kıble modülüne **aktarılmaz**.

## İstek politikası

| Durum | Davranış |
|---|---|
| Son başarılı senkronizasyon < 24 saat ve bugün + 3 gün kapsanıyor | Ağ isteği yok |
| Veri bugünü kapsamıyor / pencere bitiyor / manuel yenile | Tek istek (Mutex ile tek uçuş) |
| Çevrimdışı | Yerel veri; bugün yoksa `OFFLINE` hatası |
| HTTP hatası / bozuk JSON / doğrulama hatası | Yerel veri korunur, hata sınıflandırılır |
| Başarılı | Tüm günler tek `upsertAll` ile yazılır, metadata güncellenir |

WorkManager günlük periyodik senkron + açılışta koşullu anlık senkron. AlarmManager zamanlaması
WorkManager'dan bağımsızdır.

## Hata sınıfları

`OFFLINE`, `API_UNREACHABLE`, `API_ERROR`, `MALFORMED_RESPONSE`, `INVALID_DATA`,
`CALENDAR_EXPIRED`, `NO_DATA`, `UNKNOWN`. Arayüzde kısa, yerelleştirilmiş mesaj gösterilir; sahte
vakit üretilmez.

## Test

- `PrayerTimeInfoMapperTest` — gerçek 30 günlük yanıt, referans gün, imsak/sabah ayrımı,
  bilinmeyen alanlar, bozuk/eksik/kronoloji hatası, yinelenen tarih, yanlış slug/saat dilimi,
  boş takvim, yaz saati.
- `HijriCalendarTest` — çevrimdışı Hicri tarih.

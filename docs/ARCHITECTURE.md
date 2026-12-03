# Mimari

## Genel bakış

Tek aktiviteli (`MainActivity`) native Android uygulaması. UI tamamen Jetpack Compose; navigasyon Navigation Compose; bağımlılık enjeksiyonu Hilt. Katmanlar birbirine tek yönlü bağlıdır:

```
presentation  ──▶ domain (model + repository arayüzleri)
      │                    ▲
      └──▶ core (zaman, ağ, bildirim, ses, kıble)
data ──────────────────────┘  (domain arayüzlerini uygular)
```

- `domain` Android'e bağımlı değildir; saf Kotlin modeller ve arayüzler içerir.
- `data` Room, DataStore, Retrofit ve WorkManager'ı `domain` arayüzlerinin arkasında saklar.
- `core` altyapı servisleri: zaman, ağ, bildirim, ses oynatma, kıble, teşhis, tasarım sistemi.
- `presentation` ekranlar + `ViewModel`'ler; hiçbir ekran doğrudan veritabanına veya ağa erişmez.

## Uygulama başlangıcı

`BalkanCamiApplication` (`@HiltAndroidApp`, `Configuration.Provider`):

1. Bildirim kanallarını oluşturur (`NotificationChannels.ensureCreated`). Kanallar bir kez oluşturulur, asla silinmez.
2. Kayıtlı dili `AppCompatDelegate.setApplicationLocales` ile uygular (per-app language).
3. Günlük periyodik senkronizasyonu kaydeder (`PrayerWorkScheduler.schedulePeriodicSync`).
4. Takvim bugünü kapsamıyorsa veya 60 gün içinde bitiyorsa tek seferlik senkron ister.
5. Yuvarlanan alarm penceresini yeniden kurar ve widget'ları tazeler (idempotent, ağ beklemez).

`MainActivity`: splash ekranı yapay olarak bekletilmez; yerel veri hemen çizilir. Bildirimden gelen `EXTRA_PRAYER_TYPE` ile ilgili vakit kartına odaklanılır (`onNewIntent` dahil).

## Navigasyon

`Routes`: `home`, `calendar`, `qibla`, `mosque`, `settings` alt sekmeleri; ayrıca `notifications/{focus}`, `notification-center`, `audio`, `health`, `about`, `privacy`, `licenses`, `donation` detay rotaları. Alt bar `TopLevelDestination` ile tanımlıdır (5 sekme).

## Bağımlılık enjeksiyonu

| Modül | Sağladığı |
|---|---|
| `CoreModule` | `Clock` (UTC), `BrusselsTimeProvider`, `DataStore<Preferences>` (`balkan_cami_settings`), `@ApplicationScope CoroutineScope` |
| `RepositoryModule` | `PrayerRepositoryImpl`, `SettingsRepositoryImpl` binding'leri |
| `DatabaseModule` | Room veritabanı ve DAO'lar |
| `NetworkModule` | Retrofit + `PrayerTimeInfoApi` (`prayertime.info`), OkHttp, JSON; ayrıca `@NotificationClient` ile `MosqueHistoryApi` (Cloudflare Worker, `BuildConfig.NOTIFICATIONS_BASE_URL`) |

Widget'lar Hilt grafiğine `WidgetEntryPoint` (`@EntryPoint`, `SingletonComponent`) üzerinden erişir; `PrayerAlarmReceiver` ve `AdhanPlaybackService` `@AndroidEntryPoint`'tir. WorkManager `HiltWorkerFactory` ile yapılandırılır.

## Veri katmanı

### Room (`AppDatabase`)

| Tablo | Amaç |
|---|---|
| `prayer_days` | Bir Brüksel günü; her vakit mutlak epoch millis, hicri tarih, profil kimliği, kaynak |
| `calculation_profiles` | Yürürlükteki hesap profili (yöntem, mezhep, sapma, ofsetler, onay durumu) |
| `sync_metadata` | Takvim kapsamı (`coveredFrom/To`), son senkron, durum, son hata |
| `notification_schedules` | AlarmManager'a verilen alarmların yerel aynası (teşhis için) |
| `notification_history` | Alarm ateşlendiğinde gerçekleşen sonuç (`SHOWN`, `PLAYING`, `SKIPPED`, `FAILED`) |
| `mosque_notifications` | Cami/Facebook bildirim merkezi kayıtları; `event_id` birincil anahtar (tekrar engeli), okundu durumu, tür (paylaşım/canlı) |

`prayer_days` tablosu bu yıl + gelecek yıl olmak üzere iki takvim yılını tutar; eski günler `prune` ile temizlenebilir.

### DataStore

Tüm kullanıcı ayarları `Preferences` anahtarlarıyla saklanır: tema, dil, saat biçimi, animasyon, kıble titreşimi, onboarding ve namaz başına bildirim tercihleri (`prayer_<TYPE>_enabled`, `_sound_mode`, `_vibration`, `_pre_enabled`, `_pre_minutes`, `_pre_sound`). Master anahtar: `master_enabled`. Toplu şablon: `bulk_enabled` / `bulk_sound_mode` / `bulk_vibration`.

`SettingsRepositoryImpl` yazma sırasında kuralları zorlar: tam ezan yalnızca beş vakit için açık kalabilir, ön hatırlatma 1–120 dakika aralığına sıkıştırılır.

Cami bildirim tercihleri aynı DataStore dosyasında `mosque_posts_enabled`, `mosque_live_enabled`, `mosque_sound_enabled`, `mosque_vibration_enabled` anahtarlarıyla tutulur. Namaz sesi 1.3.0'dan itibaren tek bir `prayer_<TYPE>_sound_mode` anahtarında (`PrayerSoundMode`) saklanır; eski `prayer_<TYPE>_sound` + `prayer_<TYPE>_full_adhan` çifti yalnızca ilk okumada `PrayerSoundMode.fromLegacy` ile taşınır. Kıble konumu ayarlarda saklanmaz; her açılışta cihazdan alınır.

## Bildirim ve ses akışı

```
AlarmManager ──▶ PrayerAlarmReceiver (goAsync, IO)
                   ├─ tercihleri yeniden okur
                   ├─ PrayerNotificationEngine ile görsel bildirim
                   └─ birleşik modda AdhanPlaybackService'i başlatır
                          └─ ExoPlayer kuyruğu: kısa ses → tam ezan
                   └─ sonra: alarm penceresini yeniden kurar + widget'ları tazeler
```

`PrayerAlarmReceiver` içinde ağ erişimi yoktur; gün verisi yoksa `getOrFetchDay` yalnızca gerektiğinde senkron dener, başarısız olursa alarm `FAILED` olarak kaydedilir.

## Cami/Facebook bildirim (push) akışı

```
Facebook Sayfası ──webhook──▶ Cloudflare Worker (balkan-cami-backend)
                                  ├─ X-Hub-Signature-256 doğrulama
                                  ├─ D1 `events` (event_id PK → tekrar yok)
                                  └─ FCM HTTP v1 data-only + topic
                                             │
                        topic: balkan_cami_facebook_posts / _live
                                             ▼
                     BalkanMessagingService (FirebaseMessagingService)
                        ├─ data-only gövde → 6 dilde yerelleştirme
                        ├─ kategori kapalıysa gösterilmez
                        ├─ aynı event_id tekrar gösterilmez
                        ├─ MosqueNotificationNotifier (kanal: ses/sessiz)
                        └─ Room `mosque_notifications` → bildirim merkezi
```

- İstemci tarafında `core/push` paketi: `BalkanMessagingService`, `MosqueNotificationNotifier`, `MosqueHistoryApi` (Retrofit), `NotificationTopics` (topic abonelikleri), `FacebookLinkValidator` (yalnızca `facebook.com`/`fb.watch` permalinkleri).
- `MosqueNotificationRepositoryImpl` Room'u tek doğruluk kaynağı olarak kullanır: `GET /notifications` sonucu `event_id` ile upsert edilir, ağ hatasında önbellek korunur.
- Backend ayrı bir TypeScript projesidir (`balkan-cami-backend/`): Cloudflare Workers + D1, Facebook Graph API, FCM HTTP v1, sıfır Blaze bağımlılığı. Ayrıntı ve kurulum: `balkan-cami-backend/README.md`.
- Sunucu sırları (Meta app secret, sayfa belirteci, FCM servis hesabı) yalnızca Cloudflare secret olarak durur; APK'da, kaynak ağacında ve bu depoda hiçbir sır yoktur.

## İş parçacıkları

- UI: Compose + `viewModelScope`.
- `PrayerAlarmReceiver`: `goAsync()` + `Dispatchers.IO`.
- `AdhanPlaybackService`: `Dispatchers.Main.immediate` servis kapsamı; ExoPlayer ana iş parçacığında.
- Uygulama geneli arka plan işleri: `@ApplicationScope` (`Dispatchers.Default`).
- Ağ/DB: Retrofit `suspend` + Room `suspend`/`Flow`, çağıran bağlamda.

## Çevrimdışı davranış

Uygulama internetsiz açılır ve son indirilen takvimi gösterir. Ağ yalnızca takvim eksik/bayat olduğunda kullanılır; ezan sesleri APK içindedir, ağ gerektirmez. Bağlantı yoksa `ensureCalendar` önbelleği korur ve `PrayerError.OFFLINE` döner.

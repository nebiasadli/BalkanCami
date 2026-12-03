# Bildirim Sistemi — 1.3.0

Tek giriş noktası: **Ayarlar → Bildirim Ayarları**. Ekran üç bölümden oluşur:

> Ana ekrandaki **Cami Bildirimleri** butonu bu ekranı değil, cami/Facebook bildirim merkezini
> açar; namaz bildirim ayarları yalnızca burada bulunur.

| Bölüm | İçerik |
|---|---|
| **A — Namaz bildirimleri** | Ana anahtar, "Tüm Vakitler" şablonu, vakit bazlı kartlar (bildirim, dört ses modu + önizleme, titreşim, `[−] 10 dk [+]` ön hatırlatma) |
| **B — Cami bildirimleri** | Facebook paylaşımları, canlı yayınlar, telefon sesi, titreşim, "Tümünü kapat" |
| **C — Bildirim kontrolü** | Bildirim izni, kesin alarm izni, kanal sağlığı, ses önizlemesi, test bildirimi |

## Ses modeli — tek ve dışlayan mod

`PrayerSoundMode` dört değerden oluşur ve her vakit için **yalnızca biri** saklanır:

| Mod | Çalınan ses | Yol |
|---|---|---|
| `SYSTEM_NOTIFICATION` | Telefonun varsayılan bildirim sesi | `prayer_system_sound` kanalı |
| `SHORT_ADHAN` | `azan1.ogg` (≈20 sn) | `prayer_short_adhan` kanalı |
| `FULL_ADHAN` | `azan2.ogg` (tam kayıt) | Sessiz kanal + `AdhanPlaybackService` |
| `SILENT` | Ses yok | `prayer_silent` kanalı |

- Aynı vakit için iki mod seçilemez; "Kısa Ezan + Tam Ezan" durumu ne API'de ne arayüzde vardır.
- `FULL_ADHAN` yalnızca beş fıkhi vakit için geçerlidir. Güneş vaktinde seçenek hiç gösterilmez ve
  depolamada `SHORT_ADHAN`'a zorlanır.
- Tam ezanda görsel bildirim sessiz kanaldan gider; `setSilent(true)` kullanılmaz ki titreşim
  tercihi çalışsın. Medya servisi tek kuyruk öğesi çalar: kısa ezan/telefon sesi **asla** önüne
  eklenmez.
- Bildirim etkinliği (`notificationEnabled`) ses modundan bağımsızdır.

**Varsayılanlar (yeni kurulum):** ana anahtar açık, altı vakit (Güneş dahil) açık, ses modu
`SHORT_ADHAN`, titreşim açık, ön hatırlatma kapalı ve 10 dakika.

### Veri migrasyonu

Eski model iki ayrı değerdi (`prayer_<TYPE>_sound` + `prayer_<TYPE>_full_adhan`). Yeni anahtar
(`prayer_<TYPE>_sound_mode`, `bulk_sound_mode`) yoksa değer `PrayerSoundMode.fromLegacy` ile türetilir:

- tam ezan açık idiyse → `FULL_ADHAN` (yalnızca fıkhi vakit),
- değilse kullanıcının seçtiği `SYSTEM_DEFAULT` / `SHORT_ADHAN` / `SILENT` korunur,
- hiç değer yoksa → `SHORT_ADHAN`.

Eski anahtarlar silinmez, yalnızca okunur; böylece migrasyon tek yönlü ve kayıpsızdır. Kullanıcının
bilinçli seçimi hiçbir koşulda sıfırlanmaz.

## Önizleme

Telefon Bildirim Sesi, Kısa Ezan ve Tam Ezan kartlarının sağında oynat/durdur düğmesi vardır
(Sessiz'de yoktur).

- Kart üzerindeki dokunuş modu **seçer**; oynat düğmesi yalnızca **dinletir**.
- Aynı anda tek önizleme: yeni bir önizleme öncekini durdurur (tek `ExoPlayer`, tek servis).
- Tam ezan önizlemesi kullanıcı durdurana kadar devam eder; süre çubuğu ve kalan süre gösterilir.
- Önizleme alarm kurmaz, FCM göndermez, bildirim üretmez ve kayıtlı tercihi değiştirmez.
- Ekrandan çıkıldığında (`DisposableEffect`) oynatma durur, ses odağı ve wake lock bırakılır.
- Gerçek namaz alarmı geldiğinde servis önizlemeyi durdurup gerçek ezanı başlatır.

## İzinler

| İzin | Ne zaman |
|---|---|
| `POST_NOTIFICATIONS` | Android 13+; ilk açılışta ve bildirim ekranında istenir |
| `SCHEDULE_EXACT_ALARM` | Android 12+; kullanıcı ayarlardan verir, uygulama `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` ile yönlendirir |
| `RECEIVE_BOOT_COMPLETED` | Önyükleme sonrası alarmları geri kurmak için |
| `VIBRATE` | Kanal titreşimi |
| `FOREGROUND_SERVICE(_MEDIA_PLAYBACK)` | Ezan oynatma servisi |
| `WAKE_LOCK` | Yalnızca ezan çalarken, en fazla 6 dakika |
| `INTERNET`, `ACCESS_NETWORK_STATE` | AlAdhan takvimi, cami bildirim geçmişi, FCM |

`USE_EXACT_ALARM` bilinçli olarak **kullanılmaz**. İzin durumu tahmin edilmez; `PermissionStatus`
gerçek sistem durumunu okur.

## Kanallar

Android bir kanalın sesini ve titreşimini ilk oluşturulduğunda sabitler. Bu yüzden her ses modu ayrı
kanaldır; titreşim kapalıyken `_no_vibration` varyantı kullanılır.

| Kanal kimliği | Önem | Ses |
|---|---|---|
| `prayer_system_sound` | HIGH | Telefonun varsayılan bildirim sesi |
| `prayer_short_adhan` | HIGH | `azan1.ogg` (≈20 sn) |
| `prayer_silent` | HIGH | Sessiz — `FULL_ADHAN` ve `SILENT` için |
| `prayer_reminder_system` | DEFAULT | Telefon varsayılanı |
| `prayer_reminder_short` | DEFAULT | `azan1.ogg` |
| `prayer_reminder_silent` | DEFAULT | Sessiz |
| `adhan_playback` | LOW | Ses yok (yalnızca "Ezan okunuyor" medya bildirimi) |
| `mosque_posts` / `mosque_live` | HIGH | Telefon varsayılanı (ezan **değil**) |
| `mosque_posts_silent` / `mosque_live_silent` | DEFAULT | Sessiz |

Kanallar bir kez oluşturulur ve **asla silinmez/yeniden oluşturulmaz**, böylece kullanıcının sistem
düzeyindeki seçimleri güncellemelerde korunur.

## "Tüm Vakitlere Uygula"

- Şablonun ses modu beş fıkhi vakte aynen yazılır.
- Güneş vaktine `FULL_ADHAN` yazılmaz; **o vaktin mevcut geçerli ses modu korunur**.
- Ön hatırlatma sesi tam ezandan türetilmez: `FULL_ADHAN → SILENT`, diğerleri eşlenir.
- Uygulama sonrası alarmlar yeniden planlanır ve widget'lar tazelenir.

## Ön hatırlatma

`[−] 10 dk [+]` seçicisi 1–120 dakika arasında 1 dakika adımla çalışır (5/10/15/20/30/45/60 ön
ayarları). Değer DataStore'da kalıcıdır (`prayer_<TYPE>_pre_minutes`, `bulk_pre_minutes`); değiştiğinde
o vaktin eski `PRE_REMINDER` alarmı iptal edilir ve yenisi planlanır. Hatırlatma modeli
(`NotificationSoundType`) tam ezan içermez; hatırlatma asla ezan zinciri başlatmaz.

## Akış

```
AlarmManager (RTC_WAKEUP)
   └─▶ PrayerAlarmReceiver (goAsync, Dispatchers.IO)
         ├─ tercihleri ATEŞ ANINDA yeniden okur   → kapatılan özellik anında etkili
         ├─ gün verisi yoksa getOrFetchDay
         ├─ 10 dk'dan eski → SKIPPED
         ├─ PRAYER_TIME → PrayerNotificationEngine.showPrayerTime()
         │     ├─ SYSTEM_NOTIFICATION → prayer_system_sound kanalı
         │     ├─ SHORT_ADHAN         → prayer_short_adhan kanalı (azan1)
         │     ├─ SILENT              → sessiz kanal, ses yok
         │     └─ FULL_ADHAN          → sessiz kanal + AdhanPlaybackService (azan2)
         ├─ PRE_REMINDER → showPreReminder()  (tam ezan YOK)
         ├─ notification_history'a sonuç yaz
         └─ alarm penceresini yeniden kur + widget'ları tazele
```

Aynı gün+vakit için `notification_history` içinde `PLAYING` kaydı varsa tercih `SILENT`'a çevrilir ve
yalnızca görsel bildirim gösterilir.

## Çift ezan koruması

- Servis, aynı `date:type` anahtarıyla ikinci `ACTION_PLAY_ADHAN` isteğini yok sayar.
- Tam ezan için servis başlatılamazsa **başka bir kayıt çalınmaz** (sözleşme: yalnızca `azan2.ogg`);
  görsel bildirim kalır ve durum teşhis kaydına yazılır.
- Ses odağı reddedilirse oynatma iptal edilir, görsel bildirim kalır.

## Durdurma ve temizlik

Medya bildiriminde **"Ezanı Durdur"** `ACTION_STOP` gönderir; servis oynatıcıyı serbest bırakır, ses
odağını ve wake lock'ı bırakır, `stopForeground(REMOVE)` + `stopSelf()` çağırır ve `PlaybackState.Idle`
yayınlar. Kuyruk bitince de aynı temizlik yapılır. Servis `START_NOT_STICKY`'dir.

## Cami / Facebook bildirimleri (FCM)

Tek yönlü, veri mesajı tabanlı akış. Uygulama **Firebase Spark** planında kalır; Cloud Functions,
Firestore, Auth ve Analytics kullanılmaz.

```
Facebook Sayfası ──(Webhook)──▶ Cloudflare Worker (balkan-cami-notifications)
                                     ├─ Meta imza doğrulama (X-Hub-Signature-256)
                                     ├─ D1: events (event_id PK → tekrar engeli)
                                     ├─ FCM HTTP v1: data-only mesaj + topic
                                     └─ teslim sonucu D1'de güncellenir
                                              │
                     topic: balkan_cami_facebook_posts / _live
                                              ▼
                              BalkanMessagingService (FirebaseMessagingService)
                                     ├─ yerelleştirme (6 dil, uygulama dili)
                                     ├─ kategori anahtarı kapalıysa gösterilmez
                                     ├─ aynı `event_id` ikinci kez gösterilmez
                                     ├─ kanal seçimi (telefon sesi / sessiz)
                                     └─ Room `mosque_notifications` + bildirim merkezi
```

- Cami kanalları **hiçbir zaman** `azan1.ogg` / `azan2.ogg` kullanmaz.
- Mesaj data-only'dir; başlık/gövde cihazda uygulama diline göre üretilir.
- Debug derlemesi ayrı topic'lere abone olur (`balkan_cami_debug_*`).
- Yalnızca doğrulanmış `facebook.com` / `fb.watch` bağlantıları açılır (`FacebookLinkValidator`).
- Bildirim merkezi `GET /notifications` ile son kayıtları çeker, Room'da saklar ve çevrimdışıyken
  önbellekten gösterir.

## Bilinen sınırlar

- Kesin alarm izni verilmezse alarmlar birkaç dakika gecikebilir (pil tasarrufu).
- Üretici yazılımları (Xiaomi, Huawei, Samsung) arka plan kısıtlamalarını ayrıca uygular.
- Kanalların sesi kullanıcı tarafından sistem ayarlarından değiştirilirse uygulama bunu geçersiz
  kılmaz (Android tasarımı gereği).
- FCM teslimi Google'a, Facebook webhook'u Meta'ya bağlıdır; iki taraf da yapılandırılmadan gerçek
  bildirim gelmez (bkz. `balkan-cami-backend/`).
- Ezan sesinin gerçek çıkışı, kanal davranışı ve titreşim yalnızca fiziksel cihazda doğrulanabilir
  (DEVICE TEST REQUIRED).

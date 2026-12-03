# Hata Düzeltme Raporu — 1.3.2 (MASTER PATCH PROMPT V7.1)

Tarih: 3 Aralık 2026 · `com.balkancami.app` · versionCode **7** / versionName **1.3.2**
Kapsam: V7.1 denetiminde listelenen maddeler; her satırda değişen dosya ve doğrulama yöntemi var.
"COMPLETED AND TESTED" yalnızca bu ortamda gerçekten çalıştırılan kontrolü anlatır; cihaz, Cloudflare
ve Meta gerektiren davranışlar ayrıca etiketlenmiştir.

## 1. Kıble ve konum

| # | Bulgu | Düzeltme | Dosya | Doğrulama |
|---|---|---|---|---|
| 1 | Ekran açıkken konum yalnızca bir kez alınıyordu | Sürekli sağlayıcı akışı + 15 sn'lik tazelik kontrolü; 3 dakikada bir yeni istek | `LocationProvider.kt`, `QiblaViewModel.kt` | Kod + 13 kıble kural testi; GPS donanımı yok → DEVICE TEST REQUIRED |
| 2 | Yalnızca GPS sağlayıcısı deneniyordu | GPS + NETWORK + FUSED birlikte; aynı istekte ilk geçerli düzeltme | `LocationProvider.kt` | Kod incelemesi; sağlayıcı kapatma cihazda test edilmedi |
| 3 | Yaklaşık/hassas izin ayrımı yoktu | `hasFinePermission`, `hasCoarseOnly`; arayüzde yaklaşık konum uyarısı | `LocationProvider.kt`, `QiblaScreen.kt` | 6 dilde yeni metin; cihazda izin akışı DEVICE TEST REQUIRED |
| 4 | Konum yaşı duvar saatinden hesaplanıyordu | `Location.elapsedRealtimeNanos` + monoton yaş; saat değişimi yaşı bozamaz | `QiblaAlignmentRules.kt` | `ageMillis` birim testleri |
| 5 | Eski konumla "hizalandınız" gösterilebiliyordu | 10 dk'dan eski veya 5 km'den kötü düzeltmede onay yok | `QiblaAlignmentRules.kt` | STALE/IMPRECISE testleri |
| 6 | GPS ve sensör doğruluğu ayrı değerlendiriliyordu | Tek kapı: sensör ≥ MEDIUM, konum doğruluğu ≤ 5 km, yaş ≤ 10 dk | `QiblaAlignmentRules.kt` | 10 kapı testi |
| 7 | Eğim ve manyetik parazit göz ardı ediliyordu | Eğim >12° ve alan 20–80 µT dışında onay/titreşim yok | `QiblaSensorEngine.kt`, `QiblaAlignmentRules.kt` | Birim testleri; gerçek mıknatıs testi DEVICE TEST REQUIRED |
| 8 | (0, 0) geçersiz sayılıyordu | Gine Körfezi koordinatı geçerli; NaN/aralık dışı reddedilir | `QiblaCalculator.kt` | 2 güncellenmiş + 2 yeni test |
| 9 | Kutuplar/antipod için özel davranış yoktu | Kutuplarda bearing hesaplanır, Kaaba ve antipodunda `null` | `QiblaCalculator.kt` | Test |
| 10 | Zaman aşımı tek denemeydi | 12 sn, 2 deneme, önbellek yalnızca 30 dk'dan gençse | `LocationProvider.kt` | Kod; ağ koşulları cihazda test edilmedi |
| 11 | Arka planda sensör kalabiliyordu | ON_PAUSE/ON_STOP ile sensör + konum işleri iptal; `start/stop` idempotent | `QiblaScreen.kt`, `QiblaViewModel.kt`, `QiblaSensorEngine.kt` | Kod |
| 12 | Sağlayıcı kapanınca listener kalıyordu | `onProviderDisabled` tümü kapalıysa akışı kapatır; `awaitClose` hepsini kaldırır | `LocationProvider.kt` | Kod |
| 13 | Ayarlar Intent'i application context'ten açılıyordu | `FLAG_ACTIVITY_NEW_TASK` eklendi | `LocationProvider.kt` | Kod |

Korunanlar: great-circle matematiği, Kâbe sabiti 21.4225/39.8262, ±3° tolerans, ±0.2° şehir
doğrulaması, tek gösterge, Brüksel bağlantısızlığı. Namaz vakitleri hâlâ sabit Brüksel; kıble
konumu hiçbir sunucuya gönderilmiyor.

## 2. PrayerTime.info senkronizasyonu

| # | Bulgu | Düzeltme | Dosya | Doğrulama |
|---|---|---|---|---|
| 14 | Kilit sonrası bekleyenler API'yi yeniden çağırıyordu | Kilit içinde 60 sn'lik birleştirme penceresi; taze veri varsa `fromCache` | `PrayerRepositoryImpl.kt` | Kod; eşzamanlılık testi cihazsız yapılmadı |
| 15 | ISO saat ile gün uyuşmazlığı kontrol edilmiyordu | ISO değerin kendi tarihi giriş tarihiyle karşılaştırılıyor | `PrayerDataMapper.kt` | Yeni birim testi |
| 16 | Çelişen yinelenen tarih sessizce son kaydı kazanıyordu | Çelişki `InvalidPrayerDataException`; birebir aynı kayıt tekilleşir | `PrayerDataMapper.kt` | 2 birim testi |
| 17 | Her gün tek tek raporlanmıyordu | `mapWithReport`: toplam/reddedilen gün; kısmi yük `PARTIAL` | `PrayerDataMapper.kt`, `PrayerRepositoryImpl.kt` | Kod |
| 18 | `apiMethod` sabit `PROFILE_ID` yazıyordu | API'nin gerçek yöntemi (ör. "Liga Dunia Islam") saklanıyor | `PrayerDataMapper.kt` | Güncellenmiş mapper testi |
| 19 | Migration UTC tarihi kullanıyordu | `date('now','-1 day')` / v3→v4'te `-2 day`; Brüksel UTC+1/+2 | `AppDatabase.kt` | Migration testi (instrumentation) |
| 20 | Eski AlAdhan satırı uygunluk penceresinde kalabiliyordu | v3→v4 temizliği + alarm aynasının sıfırlanması | `AppDatabase.kt` | Migration testi DEVICE TEST REQUIRED |
| 21 | Başarılı senkronizasyon sonrası alarmların eşleşmesi garanti değildi | Sync worker başarıdan sonra `rescheduleWindow()` çağırıyor (korundu ve test edildi) | `PrayerSyncWorker.kt`, `PrayerAlarmScheduler.kt` | Kod |

## 3. Alarm sistemi

| # | Bulgu | Düzeltme | Dosya | Doğrulama |
|---|---|---|---|---|
| 22 | Erken tetikleme kontrol edilmiyordu | 30 sn'den fazla erken alarm atlanır ve yeniden planlanır | `AlarmFirePolicy.kt`, `PrayerAlarmReceiver.kt` | 9 birim testi |
| 23 | Tetikte yalnızca gecikme kontrolü vardı | Master/namaz/ön hatırlatma, kaynak, hedef saat, tekrar işleme yeniden doğrulanır | `AlarmFirePolicy.kt` | Birim testleri |
| 24 | Eski sürümden kalan alarm ayırt edilemiyordu | PendingIntent planlanan tetik zamanını taşır; yoksa çalışmaz | `PrayerAlarmScheduler.kt`, `PrayerAlarmReceiver.kt` | Kod |
| 25 | İptal edilen alarmların Room kayıtları kalıyordu | `cancelWindow` → `deleteRange`; tetiklenen alarm satırı silinir | `PrayerAlarmScheduler.kt`, `PrayerAlarmReceiver.kt` | Kod |
| 26 | Inexact geri dönüş veritabanına yansımıyordu | `exact=false` olarak yazılıyor | `PrayerAlarmScheduler.kt` | Kod |
| 27 | Eşzamanlı yeniden planlama yarışı | `rescheduleMutex` | `PrayerAlarmScheduler.kt` | Kod |
| 28 | Kısa/tam ezan dışlaması | `PrayerSoundMode` tek alan olarak korundu | — | Değişmedi; regresyon riski yok |

## 4. Cloudflare backend

| # | Bulgu | Düzeltme | Dosya | Doğrulama |
|---|---|---|---|---|
| 29 | Cron trigger yoktu | `*/5 * * * *` (ücretsiz plan) | `wrangler.jsonc` | `wrangler deploy --dry-run` |
| 30 | `sending` takılan kayıtlar işlenmiyordu | `dueNotifications` 5 dk sonra yeniden seçer; `claimNotification` aynı pencereyi kullanır | `database.ts` | SQLite testi |
| 31 | Yarım webhook kaydı kayboluyordu | Satır `failed` kalır, cron idempotent yeniden işler | `webhook.ts`, `database.ts` | Test (tablo bozuldu senaryosu + replay) |
| 32 | Graph doğrulaması yoktu | Sayfa/ID/Public/tazelik kontrolü, Graph permalink | `facebook.ts`, `webhook.ts` | 3 test |
| 33 | Tahmini permalink | `permalink_url` kullanılıyor | `facebook.ts` | Test |
| 34 | Aynı yayın iki kez | `post_id`/video ID benzersiz indeksleri | `database.ts` | Test |
| 35 | Eski yayın duyurusu | 6 saatlik tazelik + `status=LIVE` | `facebook.ts` | 2 test |
| 36 | Android liveStatus güncellenmiyordu | `updateLiveStatus`, `isRead` korunur | `Daos.kt`, repository, FCM servisi | Kod; DAO testi cihaz ister |
| 37 | Retention düzenli çalışmıyordu | Cron her turda `prune` | `webhook.ts` | Kod |
| 38 | Ham gövde saklanıyordu | Yalnızca ayrıştırılmış olaylar (yorum/profil yok) | `webhook.ts` | Kod |
| 39 | Graph sürümü tutarsızlığı | v27.0 (4 Kasım 2026, resmî changelog) tüm dosyalarda | `config.ts`, `wrangler.jsonc`, `META_SETUP.md` | Web doğrulaması |
| 40 | Flag yarım yapılandırmada açılabiliyordu | Meta **ve** Firebase şart | `config.ts` | Kod |
| 41 | İmza metin üzerinden | Ham bayt + 512 KB sınır + şema doğrulaması | `security.ts`, `webhook.ts` | 401 testi |
| 42 | Üretim/debug topic | `NOTIFICATION_DEBUG_TOPICS` ile ayrım korunuyor | `config.ts`, `notifications.ts` | Mevcut test |
| 43 | FCM hata ayrımı zayıftı | 401/403 tek token yenileme; 408/429/5xx geçici; 400/404 kalıcı | `firebase.ts` | 3 test |

## 5. Bilinen sınırlar

- Fiziksel cihaz/emülatör yok: sensör, GPS, izin akışı, alarm tetikleme, ses, widget, FCM teslimi
  ve Room migration **DEVICE TEST REQUIRED**.
- Cloudflare oturumu yok: `wrangler deploy --dry-run` yapılabilir, gerçek deploy/D1
  **CONFIGURATION REQUIRED**.
- Meta yetkisi yok: webhook/FCM uçtan uca **META AUTHORIZATION PENDING**.
- Kıble ekranındaki yeni uyarı metinleri yalnızca derleme/lint ile doğrulandı; görsel inceleme
  yapılmadı.

> **v1.3.3:** Telefon bildirim sesi ve ön hatırlatma için hotfix kaynakları eklendi. 124 birim testi ve Debug derlemesi önceki geliştirici raporunda başarılı olarak bildirilmiştir; bu paket hazırlanırken yeniden çalıştırılmadı. Gerçek cihaz ve eski sürüm üzerine güncelleme testi gerekli. [Hotfix raporu](docs/HOTFIX_V7.2_REPORT.md). Aşağıdaki bölüm v1.3.2 geçmiş kaydıdır.

> **4 Aralık 2026 — Temizleme notu:** Aşağıdaki sonuçlar önceki kaynak teslimatının beyanıdır. Bu oturumda Gradle/npm bağımlılıkları indirilemedi; yeniden derleme/test başarısı doğrulanmadı. Güncel kapsam: [hazırlık raporu](docs/PREPARATION_REPORT.md).

# Uygulama Durumu (IMPLEMENTATION STATUS)

Son güncelleme: 3 Aralık 2026 · Sürüm **1.3.2** (versionCode 7) · MASTER PATCH V7.1

Etiketler: **COMPLETED AND TESTED** (kod + otomatik doğrulama), **COMPLETED — DEVICE TEST
REQUIRED** (kod hazır, cihazda çalıştırılmadı), **CONFIGURATION REQUIRED**, **META AUTHORIZATION
PENDING**, **INCOMPLETE**, **BLOCKED**.


## V7.1 — denetim düzeltmeleri (1.3.2)

| Konu | Durum | Kanıt / sınır |
|---|---|---|
| Kıble konumu canlı güncelleme + sağlayıcı yedeği | **COMPLETED — DEVICE TEST REQUIRED** | `LocationProvider` akışı; gerçek GPS yok |
| Monoton konum yaşı, yaş/doğruluk kapısı | **COMPLETED AND TESTED** | `QiblaAlignmentRulesTest` |
| Eğim ve manyetik parazit kapısı | **COMPLETED AND TESTED (birim)** | Sensör çıkışı cihazda ölçülmedi |
| 0,0 / kutup / antipod davranışı | **COMPLETED AND TESTED** | Calculator + reference testleri |
| Arka planda sensör/konum durdurma | **COMPLETED — DEVICE TEST REQUIRED** | Yaşam döngüsü kodu; cihazda izlenmedi |
| Senkronizasyon birleştirme (kilit içi tazelik) | **COMPLETED AND TESTED (kod/derleme)** | Eşzamanlılık cihazsız ölçülmedi |
| ISO gün uyuşmazlığı, çelişen yinelenen tarih | **COMPLETED AND TESTED** | 3 yeni mapper testi |
| `apiMethod` gerçek yöntem | **COMPLETED AND TESTED** | Güncellenmiş mapper testi |
| Migration UTC/Brüksel ve v3→v4 temizliği | **COMPLETED — DEVICE TEST REQUIRED** | Instrumentation migration testi yazıldı, çalıştırılmadı |
| Alarm erken/geç/kaynak/tekrar denetimi | **COMPLETED AND TESTED (birim)** | 10 policy testi; cihazda tetikleme yok |
| Alarm Room temizliği, inexact kaydı, Mutex | **COMPLETED (kod)** | Cihazda AlarmManager denetimi yok |
| Cron trigger, stale sending, replay, prune | **COMPLETED AND TESTED (yerel SQLite)** | Gerçek Cloudflare deploy'u yok |
| Graph doğrulaması ve doğrulanmış permalink | **COMPLETED AND TESTED (mock Graph)** | Gerçek Meta yetkisi yok |
| Feed/live çift bildirim, eski yayın | **COMPLETED AND TESTED** | SQLite + parse testleri |
| Android liveStatus güncellemesi (isRead korunur) | **COMPLETED — DEVICE TEST REQUIRED** | DAO kodu; cihaz testi yok |
| İmza ham bayt, boyut/şema sınırı | **COMPLETED AND TESTED** | 401/imza testi |
| Meta+Firebase birlikte etkinleştirme | **COMPLETED AND TESTED (kod)** | Gerçek kimlik bilgisi yok |
| FCM kalıcı/geçici hata ayrımı | **COMPLETED AND TESTED** | 3 sınıflandırma testi |
| GitHub gizli bilgi hijyeni | **COMPLETED** | `.gitignore`, ZIP dışlama, tarama |
| Bağımlılık denetimi (Retrofit/OkHttp/npm) | **COMPLETED AND TESTED** | Derleme + `npm audit` 0 |
| 1.3.2/7 sürüm ve teslim dosyaları | **COMPLETED** | APK/ZIP/backend ZIP + SHA-256 |

## A. Namaz vakitleri

| # | Kriter | Durum | Kanıt / sınır |
|---|---|---|---|
| 1 | AlAdhan namaz vakti altyapısı kaldırıldı | **COMPLETED AND TESTED** | API, DTO, mapper yolu ve profil tablosu silindi; `grep AlAdhan` yalnızca geçmiş changelog'da |
| 2 | PrayerTime.info entegre edildi | **COMPLETED AND TESTED** | `PrayerTimeInfoApi`, DTO'lar, mapper; derleme + 14 mapper testi |
| 3 | Gerçek Brüksel endpointi | **COMPLETED AND TESTED** | `PrayerApiConfig.BRUSSELS_PATH`, cihaz konumundan bağımsız |
| 4 | JSON şeması doğru ayrıştırılıyor | **COMPLETED AND TESTED** | Gerçek 30 günlük yanıt testi; bilinmeyen alan toleransı |
| 5 | Vakitler API ile 0 dk fark | **COMPLETED AND TESTED** | 3 Aralık 2026 yedi vakit birebir; bkz. PRAYER_TIMES_VALIDATION_REPORT |
| 6 | İmsak ile Sabah ayrı | **COMPLETED AND TESTED** | 06:16 / 06:26 ayrı test |
| 7 | Room doğru saklıyor | **COMPLETED AND TESTED** | v3 migration, `upsertAll`, mapper testleri |
| 8 | Çevrimdışı vakitler | **COMPLETED — DEVICE TEST REQUIRED** | Yerel okuma yolu derlendi; uçak modu cihazda denenmedi |
| 9 | Günlük senkronizasyon | **COMPLETED AND TESTED (mantık)** | 24 saat TTL + WorkManager; gerçek zamanlanmış çalışma cihazda doğrulanmadı |
| 10 | 30 günlük sınır | **COMPLETED AND TESTED** | Uydurma yıl yok; eksik gün metni eklendi |
| 11 | Eski AlAdhan alarmları iptal | **COMPLETED (migration)** | v2→v3 `notification_schedules` temizliği; cihazda alarm denetimi yapılmadı |
| 12 | Yeni alarmlar doğru zamanlanıyor | **COMPLETED — DEVICE TEST REQUIRED** | Yeni `PrayerTimes` kullanılıyor; AlarmManager tetiklemesi cihazda test edilmedi |
| 13 | Europe/Brussels saat dilimi | **COMPLETED AND TESTED** | Yaz (+02:00) / kış (+01:00) testleri |
| 14 | Hicri tarih korundu | **COMPLETED AND TESTED** | Umm al-Qura, çevrimdışı; 3 test |
| 15 | Dairesel geri sayım | **COMPLETED AND TESTED (birim)** | `NextPrayerResolverTest`; görsel cihazda bakılmadı |

## B. Kıble dedektörü

| # | Kriter | Durum | Kanıt / sınır |
|---|---|---|---|
| 16 | Gerçek kullanıcı GPS konumu | **COMPLETED — DEVICE TEST REQUIRED** | `LocationProvider`, Play Services'siz; GPS donanımı yok |
| 17 | Sabit Belçika bağımlılığı kaldırıldı | **COMPLETED AND TESTED** | Kıble kodunda sabit şehir/açı yok |
| 18 | Brüksel JSON kıble açısı kullanılmıyor | **COMPLETED AND TESTED** | Alan DTO'da okunur, hiçbir yere aktarılmaz |
| 19 | Great-circle doğru uygulandı | **COMPLETED AND TESTED** | 7 şehir ±0.2° birebir |
| 20 | Gerçek kuzey / manyetik kuzey ayrımı | **COMPLETED AND TESTED (formül)** | `trueHeading`, 2 test; sensör çıkışı cihazda ölçülmedi |
| 21 | Manyetik sapma doğru | **COMPLETED — DEVICE TEST REQUIRED** | GeomagneticField, tek uygulama, 10 dk önbellek |
| 22 | Sensör dönüşü doğru | **COMPLETED — DEVICE TEST REQUIRED** | Rotation vector önceliği; gerçek sensör yok |
| 23 | Ekran dönüşü yönetiliyor | **COMPLETED — DEVICE TEST REQUIRED** | Hata bulundu ve düzeltildi (ApplicationContext → ekran); landscape cihazda denenmedi |
| 24 | Fiziksel harekete doğru tepki | **COMPLETED — DEVICE TEST REQUIRED** | Filtre testli; cihaz hareketi yok |
| 25 | Konum değişince açı değişir | **COMPLETED AND TESTED (hesap)** | Farklı koordinatlar farklı açı; gerçek seyahat testi yok |
| 26 | Konum yoksa sahte yön yok | **COMPLETED AND TESTED** | `null` bearing, "--", açıklama |
| 27 | Doğruluk yetersizken sahte hizalama yok | **COMPLETED AND TESTED (kural)** | `accuracy >= MEDIUM` şartı; 2 test |
| 28 | Çevrimdışı kıble | **COMPLETED — DEVICE TEST REQUIRED** | Hesap tamamen yerel; uçak modu cihazda denenmedi |
| 29 | Şehir matematik testleri | **COMPLETED AND TESTED** | 7 şehir + 7 sensör testi + regresyon |
| 30 | Namaz vaktinden bağımsız | **COMPLETED AND TESTED** | Kıble kodunda PrayerApiConfig/PrayerTimes importu yok |

## C. Mevcut sistemler

| # | Kriter | Durum |
|---|---|---|
| 31 | Kısa Ezan korundu | **COMPLETED AND TESTED** |
| 32 | Tam Ezan bağımsız | **COMPLETED AND TESTED** |
| 33 | Ses önizlemeleri | **COMPLETED — DEVICE TEST REQUIRED** (ses çıkışı) |
| 34 | Ön hatırlatma | **COMPLETED AND TESTED** |
| 35 | Facebook bildirim altyapısı | **COMPLETED** (backend değişmedi) · gerçek teslim **META AUTHORIZATION PENDING** |
| 36 | Firebase yapılandırması | **COMPLETED** (google-services.json değişmedi) |
| 37 | Cloudflare backend | **COMPLETED** (dokunulmadı) · gerçek deploy **CONFIGURATION REQUIRED** |
| 38 | Kullanıcı verileri | **COMPLETED** (DataStore anahtarları ve migration korundu) |
| 39 | Altı dil | **COMPLETED AND TESTED** (403 anahtar × 6, eksik yok) |
| 40 | Genel arayüz değişmedi | **COMPLETED — DEVICE TEST REQUIRED** (görsel inceleme yapılmadı) |
| 41 | Yatay bar geri gelmedi | **COMPLETED AND TESTED** (kodda yok) |
| 42 | Kaynak/lisans koşulları | **COMPLETED AND TESTED** (Ayarlar, Hakkında, Gizlilik, lisanslar) |
| 43 | Bağımlılıklar güncel/kararlı | **COMPLETED** (V7.0'da değişiklik gerekmedi) |
| 44 | Güvenlik/gizlilik | **COMPLETED** (konum sunucuya gitmez, arka plan izni yok) |
| 45 | Derleme ve testler | **COMPLETED AND TESTED** (aşağıdaki sayılar) |
| 46 | APK + kaynak ZIP | **COMPLETED** (`dist/`, SHA-256 ile) |

## Doğrulanmış derleme çıktıları

| Çıktı | Sonuç |
|---|---|
| `testDebugUnitTest` | 96 test, 0 hata |
| `assembleDebug` | BUILD SUCCESSFUL |
| `lintDebug` | 0 hata |
| `assembleRelease` / `bundleRelease` | BUILD SUCCESSFUL (imzasız; keystore yok) |
| `aapt dump badging` | 1.3.1 / 6, minSdk 26, compileSdk 36 |

## Bekleyen dış adımlar

| Konu | Durum | Gerekli |
|---|---|---|
| Gerçek cihaz testleri (kıble, alarm, ezan, widget, FCM) | **DEVICE TEST REQUIRED** | Fiziksel cihaz |
| Worker deploy + D1 | **CONFIGURATION REQUIRED** | Cloudflare hesabı |
| Meta webhook/FCM | **META AUTHORIZATION PENDING** | Sayfa yöneticisi izni |
| İmzalı yayın | **BLOCKED** | Keystore |
| Ezan ses lisansı | **CONFIGURATION REQUIRED** | Cami yazılı izni |
| Canlı API isteği | **BLOCKED** (bu ortamda ağ kısıtlı) | Şema gerçek yanıtla doğrulandı |

## Bilinmeyenler / riskler

1. Kıble fiziksel doğruluğu manyetometre, kılıf ve kalibrasyona bağlıdır; yazılım garanti veremez.
2. 30 günlük pencere bittiğinde ve internet yoksa yeni tarihler için vakit gösterilmez (tasarım gereği).
3. PrayerTime.info vakitleri caminin resmi takvimi değildir; birkaç dakika fark olabilir.
4. AGP 9 / compileSdk 37 geçişi bu sürümde yapılmadı (SDK 37 kurulu değil).
5. FCM teslimi ve Meta webhook doğrulaması dış sistemlere bağlıdır.
6. Release R8 çıktısı cihazda çalıştırılmadı.

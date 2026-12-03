# Bağımlılık Raporu — 1.3.0 (V6.2)

Derleme tarihi: 2 Aralık 2026 · Doğrulama: `:app:assembleDebug`, `:app:testDebugUnitTest`,
`:app:lintDebug`, `:app:assembleRelease`, `:app:bundleRelease`; backend `tsc --noEmit`,
`vitest run`, `wrangler deploy --dry-run`.

Sürümler doğrudan resmi Maven/npm depolarından okundu (Google Maven, Maven Central, npm registry,
`services.gradle.org`), blog veya tahminlerden değil. Hiçbir dinamik sürüm (`+`, `latest`) yok.

## Android — sürüm kataloğu

| Bağımlılık | Eski | Yeni | Gerekçe / kaynak |
|---|---|---|---|
| Android Gradle Plugin | 8.9.3 | **8.13.2** | 8.x hattının son kararlı sürümü (Google Maven). En yeni kararlı AGP 9.5.3, Gradle 9.6 + SDK Build Tools 37 + compileSdk 37 ister; proje SDK 36 hattında kaldığı için uyumlu en yeni sürüm seçildi. |
| Gradle Wrapper | 8.11.1 | **8.14.3** | AGP 8.13 en az Gradle 8.13 ister; 8.x hattının son kararlı dağıtımı. |
| Kotlin (KGP) | 2.1.0 | **2.2.21** | AGP 8.13 ve KSP 2.2.x ile uyumlu son kararlı 2.2 hattı. |
| KSP | 2.1.0-1.0.29 | **2.2.21-2.0.5** | Kotlin 2.2.21 ile birebir eşleşen KSP2 sürümü. |
| Compose BOM | 2025.01.01 | **2025.12.01** | Compose 1.9.x hattı. BOM 2026.x, Compose 1.13'ü getirir ve AGP 9.1+/compileSdk 37 zorunluluğu doğurur; cihaz desteğini düşürmemek için en yeni uyumlu BOM seçildi. |
| androidx.core:core-ktx | 1.15.0 | **1.17.0** | 1.18+ AAR metadata'sı AGP 9.1/compileSdk 37 ister. |
| Lifecycle / ViewModel | 2.8.7 | **2.10.0** | compileSdk 36 ile uyumlu son kararlı hat. |
| Activity Compose | 1.10.0 | **1.12.2** | İzin/Compose API güncellemeleri. |
| Navigation Compose | 2.8.5 | **2.9.8** | Tip güvenli rota ve düzeltmeler. |
| Hilt | 2.55 | **2.57.2** | Hilt 2.58+ AGP 9 zorunlu kılar (eklenti uygulanırken hata verir); AGP 8.13 ile uyumlu son kararlı sürüm. |
| Room | 2.7.1 | **2.8.5** | KSP2 uyumu ve şema doğrulama düzeltmeleri. |
| DataStore Preferences | 1.1.2 | **1.2.1** | Hata düzeltmeleri, API uyumlu. |
| WorkManager | 2.10.0 | **2.11.2** | Hilt worker entegrasyonu korunur. |
| Media3 (ExoPlayer) | 1.5.1 | **1.9.4** | Ses odağı/ön plan servisi düzeltmeleri; API kullanımı uyumlu. |
| Retrofit | 2.11.0 | **2.12.0** | 2.x hattının son kararlı sürümü. |
| OkHttp / MockWebServer | 4.12.0 | **4.12.0 (korundu)** | OkHttp 5.5.1 `okhttp-android` AAR'ı compileSdk 37 ister; 4.12.0 güvenlik açısından güncel ve uyumlu. |
| kotlinx.serialization | 1.7.3 | **1.9.0** | Kotlin 2.2 ile uyumlu kararlı runtime. |
| kotlinx.coroutines | 1.9.0 | **1.10.2** | Akış/test düzeltmeleri. |
| Glance App Widget | 1.1.1 | **1.2.0** | Compose 1.9 hattı ile uyumlu. |
| AppCompat | 1.7.0 | **1.7.1** | Hata düzeltmeleri. |
| Firebase BOM | 33.7.0 | **35.2.0** | FCM istemcisi; `firebase-messaging` BOM'dan. |
| Google Services eklentisi | 4.4.2 | **4.4.4** | google-services.json işleme düzeltmeleri. |
| androidx.test.espresso | 3.6.1 | **3.7.0** | Test altyapısı. |
| JUnit / androidx.test / arch-testing | 4.13.2 / 1.2.1 / 2.2.0 | değişmedi | Zaten son kararlı. |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 | değişmedi | Minimum cihaz desteği korunur. |
| JDK / jvmTarget | 17 / 17 | değişmedi | AGP 8.13 ve Gradle 8.14 için önerilen. |

### AGP 9'a neden geçilmedi

AGP 9.5.3 en yeni kararlı sürüm (Google Maven, 27 Kasım 2026), ancak:

- Gradle **9.6.0**, SDK Build Tools **37.0.0** ve **compileSdk 37** ister,
- built-in Kotlin nedeniyle `org.jetbrains.kotlin.android` eklentisinin kaldırılmasını,
  `kotlinOptions`/`sourceSets` DSL'inin taşınmasını gerektirir,
- Projenin kullandığı en yeni Compose/Hilt/Core sürümleri ancak bu kombinasyonla derlenir.

Bu ortamda yalnızca android-36 platformu ve build-tools 35 kurulu; AGP 9'a geçmek SDK 37 kurulumu ve
tam DSL göçü gerektirir. V6.2 kapsamında cihaz desteği ve davranış düzeltmeleri önceliklendirildiği
için **en yeni uyumlu kararlı hat** (AGP 8.13.2 + Gradle 8.14.3 + Kotlin 2.2.21) seçildi. AGP 9
geçişi ayrı bir sürüm olarak planlanmalıdır.

## Backend

| Bağımlılık | Eski | Yeni | Gerekçe |
|---|---|---|---|
| wrangler | ^3.101.0 | **^4.170.0** | Workers/D1 CLI'nin güncel kararlı hattı (Node 24 uyumlu). |
| typescript | ^5.7.3 | **^7.0.2** | npm `latest`; `tsc --noEmit` ile doğrulandı. Sorun çıkarsa 6.0.3'e dönülecek notu aşağıda. |
| vitest | ^2.1.8 | **^5.1.2** | Güncel test koşucusu; mevcut testler API değişikliği gerektirmedi. |
| @cloudflare/workers-types | ^4.20250109.0 | **^5.20261201.1** | Güncel Workers runtime tipleri. |
| Meta Graph API | v21.0 | **v27.0** | v21.0 21 Ocak 2027'de kapanıyor; v27.0 4 Kasım 2026'da yayımlandı. Webhook imzası (`X-Hub-Signature-256`) ve `/{page-id}/feed`, `/{live-video-id}` alanları değişmedi. |
| Workers compatibility_date | 2026-01-01 | **2026-11-01** | Güncel çalışma zamanı davranışı. |
| nodejs_compat | açık | açık | Korundu. |

## Doğrulama notları

- Tüm bağımlılıklar sabit sürümlü; dinamik aralık yok.
- Kullanılmayan bağımlılık bulunmadı (Retrofit/OkHttp yalnızca AlAdhan istemcisinde, MockWebServer
  yalnızca testte).
- R8/ProGuard: `assembleRelease` minify + shrink ile başarılı; eksik kural bildirilmedi.
- Room şeması değişmedi (`app/schemas` aynı), DataStore anahtarları için geriye dönük okuma eklendi.
- Backend `npm install` sonrası `node_modules` kaynak ZIP'ine ve teslimata dahil edilmez.

## V7.0 (1.3.1) — bağımlılık değişikliği yok

PrayerTime.info geçişi ve kıble yeniden yazımı yeni bir kütüphane gerektirmedi: mevcut Retrofit,
OkHttp, kotlinx.serialization, Room, WorkManager ve Java Time (`HijrahChronology`, API 26+) yeterli.
Sürümler 1.3.0 ile aynıdır; Alpha/Beta/Canary veya dinamik sürüm kullanılmıyor. Yeni bir bağımlılık
eklenmedi, mevcut minimum SDK (26) yükseltilmedi.

## 1.3.2 (V7.1) — denetim ve güncellemeler

Kaynak: doğrudan Maven Central / Google Maven / npm registry metadata'sı ve
`services.gradle.org` SHA-256 dosyası; blog veya tahmin kullanılmadı.

| Bileşen | 1.3.1 | 1.3.2 | Gerekçe |
|---|---|---|---|
| Retrofit | 2.12.0 | **3.0.0** | 2.x serisinin devamı; `retrofit2.*` paket adı korunur. Maven Central'da `<release>3.0.0</release>` (Aralık 2026). |
| Kotlinx serialization dönüştürücüsü | `com.jakewharton:retrofit2-kotlinx-serialization-converter:1.0.0` | **`com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0`** | Eski topluluk dönüştürücüsü yerine Retrofit'in resmî dönüştürücüsü; aynı `asConverterFactory` API'si. |
| OkHttp / Logging | 4.12.0 | **5.4.0** | 5.5.x `okhttp-android` AAR'ı `minCompileSdk=37` ister; proje AGP 8.13.2 ile compileSdk 36'da. 5.4.0 `minCompileSdk=36` ile uyumlu en yeni kararlı sürüm. |
| Gradle Wrapper | SHA yok | **`distributionSha256Sum`** | `gradle-8.14.3-bin.zip` → `bd71102213493060956ec229d946beee57158dbd89d0e62b91bca0fa2c5f3531` (services.gradle.org). |
| Backend `ws` (dolaylı, `wrangler`→`miniflare`) | savunmasız | **düzeltildi** | `npm audit` 3 high → 0; üretim bağımlılığı yok, yalnızca geliştirme araçları. |

Değişmeyenler: AGP 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.5, Compose BOM 2025.12.01, Room 2.8.5,
Hilt 2.57.2, Media3 1.9.4, WorkManager 2.11.2, Firebase BOM 35.2.0. Hiçbiri dinamik sürüm değil.

Doğrulama: `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`,
`:app:assembleDebug`, `:app:assembleRelease`, `:app:bundleRelease`; backend `tsc --noEmit`,
`vitest run` (36 test), `npm audit` (0 açık), `wrangler deploy --dry-run`.

> **v1.3.3:** [Hotfix raporu](HOTFIX_V7.2_REPORT.md) 124/124 birim testi ve başarılı Debug derlemesi bildirir. Bunlar bağımsız olarak yeniden doğrulanmadı; cihaz testi, release ve AAB derlemesi bu hazırlıkta yapılmadı. Aşağıdaki rapor v1.3.2 tarihsel sonuçlarını içerir.

> **4 Aralık 2026 — Temizleme notu:** Aşağıdaki sonuçlar önceki kaynak teslimatının beyanıdır. Bu oturumda Gradle/npm bağımlılıkları indirilemedi; yeniden derleme/test başarısı doğrulanmadı. Güncel kapsam: [hazırlık raporu](PREPARATION_REPORT.md).

# Test Raporu — Balkan Cami 1.3.2 (MASTER PATCH V7.1)

Tarih: 3 Aralık 2026 · `com.balkancami.app` · versionCode **7** / versionName **1.3.2**
Bu rapordaki her sayı, bu çalışma ortamında gerçekten çalıştırılan komutların çıktısıdır. Eski
`test-log.txt` (55 test / 4 hata) **kullanılmadı**; o dosya geçmiş bir derlemeye aittir ve `.gitignore`
ile kaynak tesliminden çıkarılmıştır.

## 1. Android

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest` | ✅ **118/118 test**, 0 hata, 0 atlanan |
| `./gradlew :app:lintDebug` | ✅ **0 hata**, 144 uyarı |
| `./gradlew :app:assembleDebug` | ✅ BUILD SUCCESSFUL |
| `./gradlew :app:assembleRelease` (R8, imzasız) | ✅ BUILD SUCCESSFUL |
| `./gradlew :app:bundleRelease` | ✅ BUILD SUCCESSFUL |
| `:app:compileDebugAndroidTestKotlin` | ✅ derlendi (çalıştırma cihaz ister) |
| `aapt dump badging` (debug) | `com.balkancami.app.debug` **7** `1.3.2-debug`, minSdk 26, compileSdk 36 |
| `aapt dump badging` (release) | `com.balkancami.app` **7** `1.3.2`, minSdk 26, compileSdk 36 |
| `python3 tools/generate_strings.py` | ✅ 408 anahtar × 6 dil |

### Birim testleri (118)

| Sınıf | Test | Kapsam |
|---|---|---|
| `PrayerTimeInfoMapperTest` | 16 | Gerçek 30 günlük yanıt, 3 Aralık 2026 yedi vakit, imsak/Sabah, Hicri, ISO gün uyuşmazlığı, çelişen/aynı yinelenen tarih, `apiMethod`, DST, bozuk/eksik saat |
| `QiblaReferenceTest` | 15 | 7 şehir ±0.2°, sensör matematiği 1–7, ±3°, 0,0 geçerli, antipod |
| `QiblaAlignmentRulesTest` | 11 | Yaş/doğruluk/eğim/parazit/kalibrasyon kapıları, monoton yaş, kutup/antipod/0,0 |
| `QiblaCalculatorTest` | 13 | 9 şehir, kuzey noktası, geçersiz aralık, en kısa fark, yumuşatma, 0,0 |
| `AlarmFirePolicyTest` | 9 | Erken/geç/yok tetik, kaynak, ön hatırlatma, tekrar, küçük jitter |
| `NotificationPreferenceRulesTest` | 14 | Dört ses modu, migrasyon, Sunrise yasağı |
| `NextPrayerResolverTest` | 12 | Sıradaki vakit, gece yarısı, geçişler |
| `BrusselsTimeProviderTest` | 11 | Europe/Brussels, DST |
| `PrayerTimeParserTest` | 9 | Saat biçimleri, ISO ofset, geçersiz değer |
| `PrayerAlarmRequestCodeTest` | 5 | İstek kodu çakışması |
| `HijriCalendarTest` | 3 | Çevrimdışı Umm al-Qura |

### Instrumentation (yazıldı, çalıştırılmadı)

`app/src/androidTest/.../DatabaseMigrationTest.kt`: v2 → v4 migration'ı, geçmiş namaz kaydının
korunması ve `notification_schedules` temizliğini doğrular. **DEVICE TEST REQUIRED** (emülatör/cihaz
yok).

## 2. Cloudflare backend

| Komut | Sonuç |
|---|---|
| `npx tsc --noEmit` | ✅ 0 hata |
| `npx vitest run` | ✅ **36/36 test**, 6 dosya |
| `npm audit` | ✅ **0 açık** (düzeltme öncesi 3 high: `ws`/`miniflare`) |
| `npx wrangler deploy --dry-run` | ✅ 35.72 KiB / gzip 9.36 KiB; D1 + iki public var bağlı |
| `npx wrangler d1 migrations apply --local` | ❌ çalıştırılmadı; testler aynı SQL'i Node SQLite'ta uygular |

Testler gerçek SQLite üzerinde (`node:sqlite`) ve gerçek migration dosyalarıyla çalışır; elle yazılmış
nesne taklidi kullanılmaz. Kapsanan senaryolar:

1. Yarım kalan webhook → satır `failed`, replay idempotent.
2. Yinelenen webhook → tek bildirim.
3. Gönderilemeyen FCM → 400/404 kalıcı, 429/5xx/408 geçici, 401/403 tek token yenileme.
4. `sending` durumunda takılan kayıt → 5 dk sonra yeniden işlenir; taze kayıt çalınmaz.
5. Aynı canlı yayın `feed` + `live_videos` → tek bildirim.
6. Sona ermiş yayın → `live_status = ENDED`, yeni bildirim yok.
7. Cron yeniden denemesi → replay + dispatch + prune birlikte.
8. Retention/prune → eski bildirim ve webhook satırları silinir.
9. Yanlış imza → 401, hiçbir satır yazılmaz.
10. Yanlış Page ID → 0 bildirim; Graph doğrulaması sayfa uyuşmazlığını reddeder.

## 3. Yerel/ortam doğrulaması

- `unzip -t` kaynak ZIP: ✅ hata yok.
- `sha256sum -c SHA256SUMS_1.3.2.txt`: ✅ 5/5 OK.
- Kaynak ZIP'te `google-services.json`, `.dev.vars`, `node_modules`, `app/build`, `dist`, `.git`
  **yok** (liste kontrolü).

## 4. Teslim dosyaları

| Dosya | Boyut |
|---|---|
| `dist/BalkanCami_v1.3.2_Debug.apk` | 30.377.841 B |
| `dist/BalkanCami_v1.3.2_Release-Unsigned.apk` | 6.730.828 B |
| `dist/BalkanCami_v1.3.2_Release-Unsigned.aab` | 11.040.606 B |
| `dist/BalkanCami_v1.3.2_Source.zip` | ≈3,65 MB (320 dosya) |
| `dist/BalkanCami_v1.3.2_Backend.zip` | ≈68 KB (34 dosya) |

Sürümler `aapt` ile doğrulandı; release **imzasızdır** (keystore yok).

## 5. DEVICE TEST REQUIRED

Gerçek GPS ve manyetometre, eğim/parazit uyarıları, izin akışı (yaklaşık/hassas), arka plana geçişte
sensörün durması, alarmın doğru saniyede tetiklenmesi ve erken tetikte susması, Room v2→v4 migration,
ezan ses çıkışı, widget, FCM teslimi, altı dilde görsel taşma.

## 6. CONFIGURATION REQUIRED / META AUTHORIZATION PENDING

Cloudflare hesabı olmadığı için gerçek deploy, D1 üzerinde canlı retention ve Meta webhook aboneliği
doğrulanmadı; Graph doğrulaması yalnızca mock yanıtlarla test edildi.

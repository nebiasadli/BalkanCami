# Üçüncü Taraf Kütüphaneler

Uygulama aşağıdaki açık kaynak kütüphaneleri kullanır. Hepsi Apache License 2.0 altındadır (aksi belirtilmedikçe). Tam lisans metinleri bağımlılık artefaktlarında ve Android uygulamanın "Açık kaynak lisansları" ekranında yer alır.

## AndroidX / Google

| Kütüphane | Sürüm | Lisans |
|---|---|---|
| androidx.core:core-ktx | 1.15.0 | Apache 2.0 |
| androidx.appcompat:appcompat | 1.7.0 | Apache 2.0 |
| androidx.core:core-splashscreen | 1.0.1 | Apache 2.0 |
| androidx.lifecycle:{runtime-ktx, runtime-compose, viewmodel-compose, service} | 2.8.7 | Apache 2.0 |
| androidx.activity:activity-compose | 1.10.0 | Apache 2.0 |
| androidx.compose BOM (ui, material3, material-icons-extended, tooling) | 2025.01.01 | Apache 2.0 |
| androidx.navigation:navigation-compose | 2.8.5 | Apache 2.0 |
| androidx.hilt:hilt-navigation-compose, hilt-work | 1.2.0 | Apache 2.0 |
| androidx.room:{runtime, ktx, compiler, testing} | 2.7.1 | Apache 2.0 |
| androidx.datastore:datastore-preferences | 1.1.2 | Apache 2.0 |
| androidx.work:work-runtime-ktx | 2.10.0 | Apache 2.0 |
| androidx.media3:{exoplayer, common} | 1.5.1 | Apache 2.0 |
| androidx.glance:{glance, glance-appwidget, glance-material3} | 1.1.1 | Apache 2.0 |
| androidx.test:{core, runner, rules, junit}, espresso | 1.6.x / 3.6.1 | Apache 2.0 |
| androidx.arch.core:core-testing | 2.2.0 | Apache 2.0 |

## Kotlin / JetBrains

| Kütüphane | Sürüm | Lisans |
|---|---|---|
| Kotlin stdlib, kotlinx-coroutines | 2.1.0 / 1.9.0 | Apache 2.0 |
| kotlinx-serialization-json | 1.7.3 | Apache 2.0 |

## Üçüncü taraf

| Kütüphane | Sürüm | Lisans |
|---|---|---|
| Google Dagger / Hilt | 2.55 | Apache 2.0 |
| Square Retrofit | 2.11.0 | Apache 2.0 |
| Jake Wharton retrofit2-kotlinx-serialization-converter | 1.0.0 | Apache 2.0 |
| Square OkHttp (+ logging-interceptor, mockwebserver) | 4.12.0 | Apache 2.0 |
| JUnit 4 | 4.13.2 | Eclipse Public License 1.0 |

## Derleme araçları

Gradle 8.11.1 (Apache 2.0), Android Gradle Plugin 8.9.3 (Apache 2.0), Kotlin 2.1.0 (Apache 2.0), KSP 2.1.0-1.0.29 (Apache 2.0).

## Veri ve içerik

| Kaynak | Lisans / durum |
|---|---|
| AlAdhan API namaz vakitleri | Ücretsiz API; kullanım koşulları AlAdhan'a aittir. Vakitler hesaplanmış veridir, telifli eser değildir. |
| `azan1.ogg`, `azan2.ogg` | **Lisans doğrulanmadı** — bkz. [AUDIO_LICENSES.md](AUDIO_LICENSES.md) |
| Uygulama ikonu ve logosu | Balkan Cami'ye ait; kaynak görselden `tools/IconGenerator.java` ile üretildi |
| Kuran/ezan metinleri | Uygulama içinde Arapça dua metni gömülü değildir |

## Not

Bu liste `app/build.gradle.kts` ve `gradle/libs.versions.toml` ile eşleşir. Yeni bir bağımlılık eklendiğinde bu dosya ve uygulama içi lisans ekranı güncellenmelidir.

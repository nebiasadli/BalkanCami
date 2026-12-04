# Balkan Cami

<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Balkan Cami" width="112">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-1.3.3-176B50" alt="Version 1.3.3">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-blue.svg" alt="Apache 2.0"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2.21">
</p>

Balkan Cami, Brüksel'deki Balkan Camii için geliştirdiğim Android uygulamasıdır. Namaz vakitlerini takip etmek, vakit girdiğinde ezan veya bildirim almak, kıble yönünü bulmak ve camiyle ilgili bilgilere tek bir yerden ulaşmak için kullanılabilir.

Uygulama Kotlin ve Jetpack Compose ile geliştirildi. Reklam, abonelik veya kullanıcı hesabı gerektirmez. Daha önce indirilen namaz vakitleri internet bağlantısı olmadan da kullanılabilir.

## Özellikler

- **Namaz vakitleri:** Brüksel için günlük vakitler, sıradaki vakte kalan süre, dairesel geri sayım ve hicri tarih.
- **Takvim:** Aylık namaz vakitleri, günlük detaylar ve bugüne dönme seçeneği.
- **Ezan ve hatırlatmalar:** Her vakit için ayrı bildirim ayarı; kısa ezan, tam ezan, telefon bildirim sesi veya sessiz mod. Sesleri önceden dinleme, titreşim ve 1–120 dakika arasında ayarlanabilen hatırlatmalar.
- **Kıble pusulası:** Cihazın bulunduğu konuma göre kıble açısı, manyetik sapma düzeltmesi, sensör doğruluğu ve hizalanma bildirimi.
- **Cami bildirimleri:** Facebook paylaşımları ve canlı yayınlar için ayrı bir bildirim merkezi, okundu durumu ve yerel bildirim geçmişi. Otomatik gönderim için sunucu ve Facebook sayfası yetkilendirmesi gerekir.
- **Cami bilgileri:** Adres, telefon, harita, sosyal medya bağlantıları ve banka bilgilerinin kopyalanabildiği destek bölümü. Uygulama üzerinden ödeme alınmaz.
- **Ana ekran widget'ları:** 3×1, 4×2 ve 4×3 boyutlarında namaz vakti widget'ları.
- **Kişiselleştirme:** Yeşil-altın, açık, koyu ve sistem temaları; 12/24 saat biçimi ve bildirim ayarları.

Türkçe, İngilizce, Bulgarca, Fransızca, Felemenkçe ve Arapça desteklenir.

## Nasıl çalışır?

### Namaz vakitleri

Vakitler [PrayerTime.info](https://prayertime.info/api/belgium/brussels.json) üzerinden alınır. Yaklaşık 30 günlük takvim Room veritabanında saklanır ve WorkManager ile düzenli olarak yenilenir. İnternet bağlantısı olmadığında kayıtlı tarihler kullanılmaya devam eder.

Ana ekran, takvim, widget'lar ve ezan alarmları aynı yerel veriyi kullanır. Kullanıcı başka bir ülkede olsa bile namaz vakitleri Brüksel'e ve `Europe/Brussels` saat dilimine göre gösterilir.

PrayerTime.info bağımsız bir hesaplama kaynağıdır. Gösterilen vakitler caminin resmi MAWAQIT takviminden farklı olabilir.

### Ezan ve bildirimler

Namaz bildirimleri cihaz üzerinde AlarmManager ile planlanır. Yeni kurulumlarda varsayılan ses kısa ezandır. Ayarlar üzerinden her vakit ayrı ayrı düzenlenebilir veya ortak tercihler tüm vakitlere uygulanabilir.

Tam ezan seçildiğinde yalnızca tam ezan kaydı oynatılır; öncesinde kısa ezan ya da telefon sesi çalmaz. Güneş vakti için tam ezan kullanılmaz. Hatırlatma bildirimleri vakit bildirimlerinden ayrı planlanır.

Android'in bildirim ve kesin alarm izinleri, cihazın pil yönetimi ve sistem ayarları bildirimlerin zamanında ulaşmasını etkileyebilir.

### Kıble pusulası

Namaz vakitlerinden farklı olarak kıble hesabı sabit bir şehre bağlı değildir. Cihazın güncel enlem ve boylam bilgileri kullanılarak Kâbe yönü büyük daire (great-circle) yöntemiyle hesaplanır. Android sensörleri ve manyetik sapma düzeltmesi ile yön ekrana yansıtılır.

Hesaplama cihaz üzerinde yapılır. Uygun konum ve sensör verileri mevcutsa internet bağlantısı gerekmez. Pusulanın doğruluğu cihazın sensörlerine, konum hassasiyetine ve çevredeki manyetik parazite bağlıdır.

### Cami bildirimleri

Facebook bildirimleri için Android uygulamasından bağımsız bir Cloudflare Worker bulunur.

```text
Facebook Page → Meta Webhooks → Cloudflare Worker → D1 → FCM → Android
```

Worker, Meta'dan gelen olayları işler; Firebase Cloud Messaging bildirimleri cihazlara iletir. Cami bildirimleri Room üzerinde saklanır ve önceki kayıtlar çevrimdışı görüntülenebilir.

**Mevcut durum:** Backend'in yayınlanması ve Facebook sayfasının yetkilendirilmesi henüz tamamlanmamıştır. Bu işlemler yapılmadan gerçek paylaşım ve canlı yayın bildirimleri alınamaz. Namaz vakitleri, ezan ve kıble özellikleri bu entegrasyondan bağımsızdır.

Backend kurulumu için [sunucu dokümantasyonuna](balkan-cami-backend/README.md) bakılabilir.

## Kullanılan teknolojiler

| Alan | Teknoloji |
| --- | --- |
| Android | Kotlin 2.2.21, Jetpack Compose, Material 3 |
| Mimari | MVVM, presentation / domain / data / core, Hilt |
| Yerel veri | Room, DataStore |
| Ağ | Retrofit, OkHttp |
| Zamanlama | AlarmManager, WorkManager |
| Ses | Media3 |
| Widget | Jetpack Glance |
| Bildirimler | Firebase Cloud Messaging |
| Backend | TypeScript, Cloudflare Workers, D1 |

## Yerel kurulum ve derleme

### Gereksinimler

- Android Studio
- JDK 17
- Android SDK 36 ve uyumlu Build Tools
- Gradle Wrapper 8.14.3 (depoda mevcut)
- İlk bağımlılık indirmesi için internet bağlantısı

`settings.gradle.kts` dosyasının bulunduğu proje dizinini Android Studio ile açın. Gradle JDK olarak 17'yi seçin.

GitHub sürümünde yerel Firebase yapılandırması ve dağıtım hakkı henüz doğrulanmamış ezan kayıtları bulunmaz. Derlemeden önce kendi Firebase yapılandırmanızı ve kullanım hakkına sahip olduğunuz ses dosyalarını aşağıdaki konumlara ekleyin. Orijinal kaynak arşivindeki sesleri yalnızca kullanım hakkınız varsa yerel olarak ekleyin; Firebase istemci dosyasını Firebase Console üzerinden alın.

```text
app/google-services.json
app/src/main/res/raw/azan1.ogg
app/src/main/res/raw/azan2.ogg
```

Firebase yapılandırması `com.balkancami.app` ve `com.balkancami.app.debug` paket adlarıyla eşleşmelidir. Servis hesabı anahtarları, erişim tokenları ve imzalama parolaları depoya eklenmemelidir.

### Debug APK

Windows (PowerShell):

```powershell
.\gradlew.bat :app:assembleDebug
```

Linux / macOS:

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

### Testler

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

Windows'ta aynı komutu `./gradlew` yerine `.\gradlew.bat` ile çalıştırabilirsiniz. Fiziksel cihaz veya emülatör bağlıyken `:app:connectedDebugAndroidTest` görevi de çalıştırılabilir.

### Release

`keystore.properties.example` dosyasını temel alarak yerel `keystore.properties` yapılandırmasını oluşturun ve mevcut yayın imzanızı kullanın.

```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

İmzalama yapılandırması yoksa release APK imzasız üretilir. İmzasız APK'yı dağıtmayın. Ayrıntılı adımlar [derleme rehberinde](docs/BUILD_SETUP.md) yer almaktadır.

## Proje yapısı

```text
.
├── app/
│   ├── src/main/java/com/balkancami/app/
│   │   ├── core/          # Alarm, ses, kıble, ağ ve veritabanı
│   │   ├── data/          # Veri kaynakları ve repository katmanı
│   │   ├── domain/        # Modeller ve repository arayüzleri
│   │   ├── di/            # Hilt yapılandırması
│   │   ├── presentation/  # Compose ekranları
│   │   └── widget/        # Ana ekran widget'ları
│   ├── src/main/res/      # Görseller, çeviriler ve ses kaynakları
│   ├── src/test/         # Birim testleri
│   ├── src/androidTest/  # Android testleri
│   └── schemas/          # Room veritabanı şemaları
├── balkan-cami-backend/   # Cloudflare Worker, D1 migration ve testler
├── docs/                 # Teknik belgeler
├── gradle/               # Wrapper ve Version Catalog
└── tools/                # Geliştirme ve güvenlik kontrol araçları
```

## Sürüm bilgileri

| | |
| --- | --- |
| Sürüm | 1.3.3 (versionCode 8) |
| Application ID | `com.balkancami.app` |
| Debug Application ID | `com.balkancami.app.debug` |
| Minimum Android | Android 8.0 (API 26) |
| Target / Compile SDK | 36 / 36 |

Değişiklik geçmişi: [CHANGELOG](docs/CHANGELOG.md).

## Dokümantasyon

- [Derleme ve yerel kurulum](docs/BUILD_SETUP.md)
- [GitHub kurulumu](docs/GITHUB_SETUP.md)
- [Uygulama mimarisi](docs/ARCHITECTURE.md)
- [Namaz vakitleri API entegrasyonu](docs/API_INTEGRATION.md) ve [vakit motoru](docs/PRAYER_TIME_ENGINE.md)
- [Kıble hesaplama ve sensör sistemi](docs/QIBLA_ENGINE.md)
- [Bildirim sistemi](docs/NOTIFICATION_SYSTEM.md) ve [ezan oynatma](docs/AUDIO_PLAYBACK_SYSTEM.md)
- [Backend kurulumu](balkan-cami-backend/README.md)
- [Test raporu](docs/TEST_REPORT.md), [geliştirme durumu](IMPLEMENTATION_STATUS.md) ve [yayın kontrol listesi](docs/RELEASE_CHECKLIST.md)

v1.3.3 için kaynak teslimat raporu 124 birim testinin ve Debug derlemesinin başarılı olduğunu bildirir. GitHub paketinde bu testler yeniden çalıştırılmamıştır. Bildirim seslerinin gerçek cihazda, özellikle eski sürüm üzerine kurulumda doğrulanması gerekir. Bkz. [v1.3.3 düzeltme raporu](docs/HOTFIX_V7.2_REPORT.md).

## Gizlilik ve lisanslar

Kıble için konum erişimi kullanılır; kullanıcı konumu kıble hesabı amacıyla sunucuya gönderilmez. Firebase Cloud Messaging cami bildirimleri için kullanılır. Ayrıntılar: [Gizlilik politikası](docs/PRIVACY.md).

Namaz vakti verileri [PrayerTime.info](https://prayertime.info/) tarafından [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) lisansıyla sunulur. Bu lisans uygulamanın kaynak kodunu kapsamaz.

Üçüncü taraf bileşenlerin lisansları [THIRD_PARTY_LICENSES.md](docs/THIRD_PARTY_LICENSES.md) dosyasında yer alır. Ezan kayıtlarının dağıtım hakları henüz doğrulanmadığından bu kayıtlar GitHub paketine dahil edilmemiştir. Bkz. [Ses kayıtlarının lisans durumu](docs/AUDIO_LICENSES.md).

## Lisans

Projenin hakları geliştiriciye ait özgün kaynak kodu [Apache License 2.0](LICENSE) altında sunulur. Bkz. [NOTICE](NOTICE). Cami adı, logo, ses kayıtları ve üçüncü taraf verileri bu lisansla otomatik olarak lisanslanmaz.

## Geliştirici

**Nebi Asadli** — Android uygulama geliştirme

© 2026 Balkan Cami

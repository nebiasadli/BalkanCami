# Gizlilik Politikası — Balkan Cami

Son güncelleme: 3 Aralık 2026 · Sürüm 1.3.2

Bu politika, `com.balkancami.app` uygulamasının gerçekte ne yaptığını açıklar. Uygulama **hesap oluşturmaz, reklam göstermez, analitik/izleme SDK'sı içermez, veri satmaz**. 1.2.0 ile eklenen Firebase ve Cloudflare bileşenleri yalnızca camının Facebook paylaşımlarını bildirmek için çalışır.

## Toplanmayan veriler

- Ad, e-posta, telefon numarası, adres veya herhangi bir kimlik bilgisi **istenmez**.
- Kullanıcı hesabı, oturum, kullanıcıya ait bulut profili **yoktur**.
- Reklam kimliği, cihaz kimliği, konum geçmişi **toplanmaz**.
- Üçüncü taraf reklam, analitik veya çökme raporlama SDK'sı **yoktur**. Firebase'in yalnızca **Cloud Messaging** modülü kullanılır; Analytics, Firestore, Auth, Storage ve Crashlytics eklenmemiştir.

## Cihazda saklanan veriler

Aşağıdakiler yalnızca cihazda tutulur ve uygulama kaldırıldığında silinir:

| Veri | Yer | Amaç |
|---|---|---|
| Namaz vakitleri takvimi | Room (`prayer_days`) | Çevrimdışı gösterim |
| Hesap profili ve senkron durumu | Room | Yöntem/offset ve kapsam takibi |
| Alarm aynası ve bildirim geçmişi | Room | Bildirim sağlığı ekranı |
| Cami (Facebook) bildirim kayıtları | Room (`mosque_notifications`) | Bildirim merkezi, çevrimdışı gösterim, tekrar engeli |
| Ayarlar ve bildirim tercihleri | DataStore | Kullanıcı seçimleri |
| Kıble için son konum | Bellek (kalıcı değil) | O anki yön hesabı |

Android otomatik yedeklemesi açıktır; yedek yalnızca **veritabanı** ve ayar dosyalarını kapsar (`backup_rules.xml`, `data_extraction_rules.xml`). Ses dosyaları ve önbellek yedeğe dahil değildir. Yedek, kullanıcının kendi Google hesabında tutulur; uygulama bu yedeğe erişemez.

## Ağ iletişimi

| Servis | Amaç | Gönderilen | Gönderilmeyen |
|---|---|---|---|
| **PrayerTime.info** (`https://prayertime.info`) | Namaz vakitleri (CC BY 4.0) | Yalnızca herkese açık sabit Brüksel takvimi (`api/belgium/brussels.json`); kullanıcıya ait hiçbir parametre gönderilmez | Kullanıcı kimliği, cihaz kimliği, konum |
| **Cloudflare Worker** (`balkan-cami-notifications.sitekayd.workers.dev`) | Cami bildirim geçmişini okumak | Yalnızca HTTP isteği (parametresiz `GET /notifications`) | Kullanıcı kimliği, cihaz kimliği, konum, okuma geçmişi |
| **Firebase Cloud Messaging** | Cami/Facebook bildirimini almak | FCM kayıt belirteci ve konu aboneliği (`balkan_cami_facebook_posts`, `balkan_cami_facebook_live`) | Ad, e-posta, telefon, konum |

Tüm istekler HTTPS ile şifrelenir. FCM belirteci Google'ın kendi altyapısında tutulur ve yalnızca bildirim yönlendirmek için kullanılır; uygulama bu belirteci kendi sunucusunda kullanıcı hesabıyla eşleştirmez. IP adresi HTTP'nin doğal gereğidir ve uygulama tarafından saklanmaz.

## Konum izni

Konum izni (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`) **yalnızca** kıble yönünü hesaplamak için, gerçek cihaz konumuyla istenir. 1.2.0'da sabit Brüksel/Belçika seçeneği kaldırılmıştır; izin verilmezse uygulama uyarır ve yön göstermez. Konum sunucuya gönderilmez, dosyaya yazılmaz.

## Bildirimler

Namaz bildirimleri cihazda üretilir; içerikleri sunucuya gönderilmez. Cami/Facebook bildirimleri yalnızca **caminin kamuya açık Facebook paylaşımlarının** başlığı ve bağlantısıdır; kişiye özel veri içermez. Bildirim izni reddedilirse uygulama çalışmaya devam eder, yalnızca uyarı gösteremez.

## Çocuklar

Uygulama çocuklara yönelik değildir ancak hiçbir kişisel veri toplamadığı için çocuklar dahil herkes tarafından güvenle kullanılabilir.

## Haklarınız

Uygulama veri toplamadığı için silinecek sunucu tarafı kullanıcı verisi yoktur. Cihazdaki tüm verileri **Ayarlar → Android → Uygulamalar → Balkan Cami → Depolama → Verileri temizle** ile veya uygulamayı kaldırarak silebilirsiniz.

## İletişim

Balkan Cami — Av. de la Reine 164, 1000 Bruxelles, Belçika (adres ve ülke adı arayüzde seçilen dile göre gösterilir)
Telefon: +32 465 31 57 47

## Değişiklikler

Politika değişirse uygulama sürümüyle birlikte güncellenir ve bu sayfada yayımlanır. Uygulama içi gizlilik ekranı bu dosyanın özetidir.

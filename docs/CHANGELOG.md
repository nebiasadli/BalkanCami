# Değişiklik Günlüğü

Biçim: [Keep a Changelog](https://keepachangelog.com/tr/1.1.0/) · Sürümleme: SemVer.

## [1.3.3]

### Düzeltilen

- Telefon bildirim sesi ve ön hatırlatma kanallarında sistem ses URI çözümlemesi güncellendi.
- Eski bildirim kanalları için onarım mantığı ve altı birim testi eklendi.
- Sürüm kodu 8 oldu.

Kaynak teslimat raporuna göre 124 birim testi ve Debug APK derlemesi başarılı. Mevcut kanalların güncelleme sonrası davranışı ve sesin gerçek cihazda duyulması doğrulanmalıdır. [Teknik rapor](HOTFIX_V7.2_REPORT.md).

## [1.3.2] — 2026-12-03

MASTER PATCH PROMPT V7.1: kaynak kod denetiminde bulunan kıble konum, senkronizasyon, alarm,
Cloudflare güvenilirliği ve GitHub güvenliği sorunları düzeltildi. `com.balkancami.app`,
**versionCode 7**.

### Düzeltilen — kıble ve konum

- Kıble ekranı açıkken konum artık sağlayıcı güncellemeleriyle canlı tutuluyor; anlamlı hareket
  (≥1 km veya daha iyi doğruluk) dışında gereksiz yeniden hesaplama yapılmıyor.
- GPS kapalıysa ağ ve (varsa) fused sağlayıcı deneniyor; tüm sağlayıcılar tek istekte dinleniyor.
- Yaklaşık (coarse) konum izni ayrıca raporlanıyor ve arayüzde uyarı gösteriliyor.
- Konum yaşı duvar saati yerine **monoton `elapsedRealtimeNanos`** üzerinden ölçülüyor.
- 10 dakikadan eski veya 5 km'den kötü konumla "kıble yönündesiniz" iddiası gösterilmiyor.
- Eğim >12° veya ölçülen manyetik alan 20–80 µT dışında ise hizalama onayı ve titreşim yok.
- (0, 0) koordinatı artık geçerli kabul ediliyor; kutuplar hesaplanıyor, antipod noktasında yön
  tanımsız dönüyor.
- Ekran arka plana geçtiğinde sensör ve konum dinleyicileri bırakılıyor; sağlayıcı kapanırsa
  listener'lar temizleniyor. Konum ayarları Intent'i `FLAG_ACTIVITY_NEW_TASK` taşıyor.

### Düzeltilen — PrayerTime.info senkronizasyonu

- Mutex içinde güncellik yeniden kontrol ediliyor: bekleyen eş zamanlı çağrılar 60 saniye
  içinde tamamlanmış senkronizasyonu tekrar API'ye sormuyor.
- ISO değerlerin kendi tarihi giriş tarihiyle karşılaştırılıyor; gün kayması reddediliyor.
- Çelişen yinelenen tarih kaydı reddediliyor, birebir aynı kayıt tekilleştiriliyor.
- `apiMethod` artık sabit profil kimliği değil, API'nin bildirdiği gerçek yöntem.
- Kısmi geçerli yük `PARTIAL` olarak işaretleniyor; kaç günün atıldığı raporlanıyor.
- Migration'da UTC ile Europe/Brussels tarihi farkı hesaba katılıyor; v3→v4 güvenlik migration'ı
  eski AlAdhan satırlarını ve bayat alarm aynalarını temizliyor.

### Düzeltilen — alarm sistemi

- Alarm erken tetiklenirse ezan okunmuyor; doğru saat için yeniden planlanıyor.
- Tetikte namaz bildirimi, ön hatırlatma, güncel veri kaynağı, hedef saat ve daha önce işlenmiş
  olma durumu yeniden doğrulanıyor.
- PendingIntent, planlanan tetik zamanını taşıyor; eski sürümden kalan alarmlar sessizce atlanıyor.
- İptal edilen alarmların Room kayıtları da siliniyor; tetiklenen alarmın kaydı temizleniyor.
- Kesin alarm izni yokken inexact geri dönüşün sonucu `exact = false` olarak veritabanına yazılıyor.
- Eş zamanlı yeniden planlamalar Mutex ile sıraya alınıyor.

### Düzeltilen — Cloudflare backend

- `wrangler.jsonc` içine ücretsiz plana uygun 5 dakikalık Cron Trigger eklendi.
- `dueNotifications` takılı `sending` kayıtlarını 5 dakika sonra yeniden işliyor.
- Webhook satırı yalnızca ayrıştırılmış olayları saklıyor; yarım kalan işlem `failed` kalıyor ve
  cron tarafından idempotent şekilde yeniden işleniyor.
- Olaylar Graph API ile doğrulanıyor: aynı sayfa, herkese açık, yeni. Permalink Graph'tan geliyor.
- `feed`/`live_videos` aynı yayını iki kez bildirmiyor; eski/sona ermiş yayın yeni duyuru olmuyor.
- İmza ham baytlar üzerinden doğrulanıyor; 512 KB gövde sınırı ve şema doğrulaması eklendi.
- `FACEBOOK_NOTIFICATIONS_ENABLED` yalnızca Meta **ve** Firebase yapılandırması tamamsa etkin.
- FCM hataları kalıcı/geçici olarak ayrıldı; 401/403 için tek token yenileme denemesi var.
- Cron her çalışmada retention/prune yapıyor; üretim/debug topic ayrımı korunuyor.

### Android istemci

- Cami bildirimlerinde canlı yayın durumu (LIVE→ENDED) mevcut kayıtta güncelleniyor; `isRead`
  korunuyor.
- Room v4 migration testi eklendi (instrumentation; cihaz gerekir).

### Bağımlılıklar

- Retrofit 3.0.0 ve resmî `converter-kotlinx-serialization` 3.0.0.
- OkHttp 5.4.0 (5.5.x compileSdk 37 istediği için en yeni uyumlu sürüm).
- Gradle Wrapper dağıtımı SHA-256 ile sabitlendi.

## [1.3.1] — 2026-12-03

MASTER PROMPT V7.0: namaz vakitleri PrayerTime.info'ya taşındı, kıble dedektörü yeniden inşa
edildi. `com.balkancami.app`, **versionCode 6**.

### Değişen

- **Namaz vakitlerinin kaynağı PrayerTime.info oldu.** AlAdhan API'si, DTO'ları, yıllık/aylık
  takvim çağrıları ve geçici hesaplama profili tamamen kaldırıldı. Sabit Brüksel uç noktası
  `https://prayertime.info/api/belgium/brussels.json` kullanılıyor; sonuçlar API ile dakika
  düzeyinde aynı.
- **Çevrimdışı takvim:** yaklaşık 30 günlük veri Room'da saklanır, günde bir kez yenilenir, hatalı
  yanıt mevcut takvimi silmez. Veri olmayan tarihlerde "vakit bilgisi henüz mevcut değil" yazar.
- **Hicri tarih** artık cihazda Umm al-Qura takvimiyle hesaplanır (API'ye bağımlı değil).
- **Kaynak ve lisans bilgisi:** Ayarlar'da PrayerTime.info, hesaplama yöntemi (API'den), CC BY 4.0
  lisansı ve "caminin resmi takvimi değildir" notu gösterilir.
- **Kıble pusulası yeniden inşa edildi:** ekran dönüşü artık gerçekten uygulanıyor (yatay/dikey),
  tek kıble göstergesi, konuma bağlı manyetik sapma, ±3° hizalama, sensör doğruluğu düşükken onay
  yok, tanımsız yönde açık mesaj. Sabit Brüksel konumu/açısı kullanılmıyor.
- **Veritabanı v3:** sağlayıcı metadata sütunları eklendi, kullanılmayan profil tablosu düşürüldü,
  gelecekteki eski kaynaklı kayıtlar ve eski alarmlar temizlendi. Kullanıcı tercihleri korunur.

### Korunan

- Altı dil (403 anahtar × 6), yeşil-altın tasarım, dairesel geri sayım, dört ses modu ve
  önizlemeler, ön hatırlatma, cami/Facebook bildirimleri, FCM/Cloudflare/D1, banka bilgileri.
- Yatay akan bar geri getirilmedi.

## [1.3.0] — 2026-12-02

Gerçek cihaz testi sonrası V6.2 paketi: ana ekran sadeleştirmesi, konumdan bağımsız kıble motoru,
tek ses modelli bildirimler, önizleme sistemi ve bağımlılık modernizasyonu.
`com.balkancami.app`, **versionCode 5**.

### Kaldırılan

- **Saatin yanındaki yatay altın ilerleme çubuğu tamamen kaldırıldı.** `PrayerProgressBar`, akış
  efekti, gradyanı ve yalnızca bu bileşene ait animasyon durumu silindi; saat ve tarih eski sade
  düzenine döndü. Dairesel geri sayım halkası, altın ilerleme, sıradaki vakit, geri sayım ve vakit
  saati aynen korunuyor.
- **"Tam ezan oku" anahtarı kaldırıldı.** Tam ezan artık bağımsız bir seçenek değil, dört ses
  modundan biri.
- Kullanılmayan sabit Brüksel kıble modu (`QiblaLocationMode.BRUSSELS`), ilgili DataStore anahtarı
  ve eski 1.2.0 ses migrasyonu kaldırıldı.

### Düzeltilen

- **Kıble pusulası artık yalnızca cihazın gerçek konumuyla çalışıyor.** Sabit Brüksel/Belçika
  koordinatları, cami adresi ve sabit açı hiçbir kod yolunda kullanılmıyor; konum yoksa açı
  gösterilmiyor. Konum, izin ve sensör durumları ayrı ayrı ele alınıyor; konum servisleri kapalıysa
  doğrudan sistem ayarına gidilebiliyor, konum "Konumu Yenile" ile tazelenebiliyor.
- **Pusula kararlılığı:** 359°→0° geçişinde tam tur atmayan, en kısa açısal yolda çalışan alçak
  geçiren filtre eklendi; ekran döndürüldüğünde (yatay/dikey) sensör matrisi yeniden eşleniyor.
- **Manyetik sapma** artık gerçek enlem, boylam, rakım ve zaman üzerinden `GeomagneticField` ile
  hesaplanıyor.
- **Bildirim sesleri tek ve dışlayan modele geçti:** `SYSTEM_NOTIFICATION`, `SHORT_ADHAN`,
  `FULL_ADHAN`, `SILENT`. Aynı vakit için yalnızca bir mod saklanır; "Kısa Ezan + Tam Ezan" gibi
  birleşik bir durum ne seçilebilir ne gösterilir. Tam ezan seçiliyken yalnızca `azan2.ogg`, kısa
  ezanda yalnızca `azan1.ogg` çalar; Güneş vaktinde Tam Ezan seçeneği hiç sunulmaz ve "Tüm
  Vakitlere Uygula" Güneş'in mevcut geçerli sesini korur.
- **Kıble ekranındaki yanlış metin parametresi düzeltildi:** alt bilgi artık cami adı yerine gerçek
  kıble açısını gösteriyor.

### Eklenen

- **Ses önizleme sistemi:** Telefon Bildirim Sesi, Kısa Ezan ve Tam Ezan kartlarının sağında
  oynat/durdur düğmesi. Aynı anda tek önizleme çalar; başka bir önizleme başlatmak öncekini
  durdurur, ekrandan çıkıldığında ses ve ses odağı bırakılır. Önizleme alarm kurmaz, bildirim
  göndermez, tercihi değiştirmez.
- Tam Ezan kartına önizleme eklendi (`azan2.ogg`, kullanıcı durdurana kadar).
- Kıble teşhis kartına GPS doğruluğu ve "Konumu Yenile" eklendi.
- `sound_full_adhan`, `sound_full_adhan_body`, `qibla_location_services_off`, `qibla_open_settings`,
  `qibla_refresh_location`, `qibla_gps_accuracy_label` anahtarları 6 dilde (398 anahtar × 6).

### Değişen

- Varsayılan ses modu yeni kurulumlarda **SHORT_ADHAN**; eski `sound + fullAdhan` çifti ilk
  okumada güvenli biçimde yeni moda taşınır (`PrayerSoundMode.fromLegacy`): tam ezanı açık olan
  fıkhi vakitler `FULL_ADHAN`, diğerleri kullanıcının seçtiği sistem/kısa/sessiz modu korur.
- Ana ekrandaki vakit kartı altındaki gösterge artık gerçek modu yazar: Telefon Bildirim Sesi,
  Kısa Ezan, Tam Ezan veya Sessiz.
- **Bağımlılıklar** güncellendi (AGP 8.13.2, Gradle 8.14.3, Kotlin 2.2.21, Compose BOM 2025.12.01,
  Hilt 2.57.2, Room 2.8.5, Media3 1.9.4, Firebase BOM 35.2.0, Retrofit 2.12.0, coroutines 1.10.2
  ve diğerleri). Ayrıntı ve uyumluluk gerekçeleri: `docs/DEPENDENCY_REPORT.md`.
- Backend: Wrangler 4.170, TypeScript 7.0.2, Vitest 5.1.2, Workers Types 5.20261201.1,
  Meta Graph API **v27.0** (v21.0 21 Ocak 2027'de kapanıyor), uyumluluk tarihi 2026-11-01.
- Sürüm `1.2.1` (4) → **`1.3.0` (5)**.

### Korunan

- Tasarım kimliği (koyu yeşil/altın palet, kartlar, tipografi, dairesel sayaç, alt menü), 6 dil,
  Türkçe "Belçika", cami/Facebook bildirim merkezi, FCM + Cloudflare Worker + D1, Room geçmişi,
  çevrimdışı vakitler, banka bilgileri ve cami iletişim bilgileri.

## [1.2.1] — 2026-12-01

Gerçek cihaz testi sonrası arayüz ve ses düzeltmeleri. `com.balkancami.app`, versionCode 4.

### Düzeltilen

- **Ana ekranda akan ilerleme çubuğu geri geldi:** büyük saatin hemen yanında, mevcut vakit
  aralığının geçen süresini gösteren altın gradyanlı ince bar. Değer saniyede bir hesaplanır ve
  `animateFloatAsState` ile akıcılaştırılır; dairesel geri sayım aynen korunur, yön değişiminde
  düzen bozulmaz.
- **Ülke adı seçilen dile göre yerelleştirildi:** Türkçe **Belçika**, İngilizce Belgium,
  Fransızca Belgique, Felemenkçe België, Bulgarca Белгия, Arapça بلجيكا. Ana ekran üst bilgisi,
  cami kartı, cami detayı, Hakkında, Ayarlar, widget, adres paylaşımı ve kopyalama aynı string
  kaynağını (`home_city` / `mosque_city` / `mosque_address`) kullanır; hiçbir yerde sabit metin yok.
- **Tam ezan artık tek başına çalıyor:** "Tam ezan" + "Tüm vakitlere uygula" sonrasında önce kısa
  ezanın çalmasına yol açan zincir `AdhanPlaybackService`'ten kaldırıldı. Tam ezan açıkken yalnızca
  `azan2.ogg` çalar; kısa/telefon sesi ne çalar ne de seçili görünür. Bir ses seçmek tam ezanı,
  tam ezanı açmak ses seçimini kapatır. Güneş vaktinde tam ezan yasağı korunur.
- **Ana ekrandaki ikinci buton "Cami Bildirimleri" oldu:** artık genel bildirim ayarlarını değil,
  cami/Facebook bildirim merkezini açar. Altındaki bölüm başlığı, boş durum metni ve kartlar
  yalnızca cami bildirimlerine aittir; namaz bildirim ayarları yalnızca Ayarlar → Bildirim
  Ayarları'nda kalır.
- **Tüm vakitler varsayılan olarak açık:** ana bildirim anahtarı ve altı vaktin tamamı (Güneş
  dahil) ilk kurulumda açıktır; ses yine kısa ezan, tam ezan kapalıdır.

### Değişen

- Sürüm `1.2.0` (3) → **`1.2.1` (4)**; 392 string anahtarı × 6 dil.
- `PrayerNotificationPreference.effectiveSound`: tam ezan açıkken `SILENT` döner; tek ses kuralı
  böylece hem oynatmada hem arayüzde aynı yerden uygulanır.

## [1.2.0] — 2026-12-01

Merkezi bildirim ekranı, gerçek konumlu kıble, ayarlanabilir ön hatırlatma ve Facebook (cami)
bildirimleri. `com.balkancami.app`, versionCode 3.

### Eklenen

- **Tek merkezi Bildirim Ayarları ekranı** üç bölümlü yapıya taşındı: *Namaz bildirimleri*
  (ana anahtar, Tüm Vakitler şablonu, vakit bazlı ayarlar), *Cami bildirimleri* (Facebook
  paylaşımları, canlı yayınlar, ses, titreşim, tümünü kapat) ve *Bildirim kontrolü* (izin, kesin
  alarm, sağlık durumu, ses önizleme, test bildirimi). Ayarlar ana ekranındaki yinelenen
  bildirim/ses/izleme satırları kaldırıldı; tek giriş noktası kaldı.
- **Ayarlanabilir ön hatırlatma:** her vakit ve Tüm Vakitler için `[−] 10 dk [+]` seçicisi
  (1–120 dk, 1 dk adım). Süre DataStore'da saklanır, değişiklikte eski alarm iptal edilip yenisi
  planlanır; bildirim metni gerçek dakikayı gösterir.
- **Kısa ezan varsayılan ses** oldu: yeni kurulumlarda altı vaktin ve ön hatırlatmanın varsayılan
  sesi `SHORT_ADHAN` (azan1.ogg), tam ezan kapalı. 1.1.0'dan gelen kullanıcılar için tek seferlik
  ve yalnızca eski varsayılan değeri çeviren güvenli migration eklendi.
- **Facebook / cami bildirim sistemi:** Firebase Cloud Messaging istemcisi
  (`BalkanMessagingService`), paylaşım ve canlı yayın için ayrı `NotificationChannel`'lar
  (ezan çalmayan, telefon sesi veya sessiz), topic abonelikleri (production ve debug ayrı),
  `event_id` ile tekrar engelleme, Room tablosu `mosque_notifications`, Cloudflare geçmişiyle
  senkronizasyon ve çevrimdışı gösterim.
- **Vakitler ekranının altındaki Bildirimler bölümü** gerçek bildirim merkezi oldu: en yeni üç
  kayıt, okunmadı işareti, CANLI etiketi, "Tümünü Gör" ile tam geçmiş ekranı, "Tümünü okundu
  işaretle". Facebook uygulaması varsa doğrulanmış permalink orada, yoksa tarayıcıda açılır.
- **Cloudflare Worker backend projesi** (`balkan-cami-backend/`): TypeScript, D1 migration,
  Meta webhook imza doğrulaması, olay filtreleme, FCM HTTP v1 (RS256 OAuth + token cache), D1
  tabanlı kalıcı kuyruk ve yeniden deneme, `GET /health`, `GET|POST /webhook`,
  `GET /notifications`, `GET /notifications/{id}`.
- **Ülke adı her dilde `België`** (adres, ayarlar, cami, hakkında); AlAdhan sorgusundaki teknik
  `country=Belgium` değeri değişmedi.
- **Hesap türü çevirisi:** "İşletme/hayır kurumu" altı dilde çevriliyor; hesap sahibi, IBAN, BIC
  ve banka adı aynen korunuyor.
- **Geliştirici adı Nebi Asadli** olarak güncellendi (Hakkında, README, dokümantasyon).
- **Kıble pusulası yalnızca gerçek cihaz konumunu kullanıyor:** sabit Brüksel/Belçika seçeneği ve
  konum seçim menüsü kaldırıldı; izin yoksa veya konum alınamazsa sahte açı yerine kısa uyarı ve
  "Konumu Etkinleştir / Tekrar Dene" gösteriliyor.

### Değişen

- Sürüm `1.1.0` (2) → **`1.2.0` (3)**; 389 string anahtarı × 6 dil.
- Room şeması v2: `mosque_notifications` tablosu ve `MIGRATION_1_2` (mevcut vakit verisi korunur).
- google-services.json iki paket için de (`com.balkancami.app`, `com.balkancami.app.debug`) yapılandırıldı.
- `MosqueInfo.DEVELOPER = "Nebi Asadli"`, `MosqueInfo.COUNTRY = "België"`.

### Bilinen sınırlar

- Meta sayfa yetkilendirmesi tamamlanmadı: webhook aboneliği ve gerçek Facebook paylaşım/canlı yayın
  testi yapılamaz. Backend bu bilgiler eklenince yeniden derleme gerektirmeden devreye alınacak şekilde
  hazırlandı.
- Fiziksel cihaz/emülatör yok; FCM teslimatı, bildirim sesi, kıble sensörü ve dil geçişi cihazda
  doğrulanmadı.
- Cloudflare hesabına erişim yok; Worker bu ortamda yayınlanmadı (yalnızca `--dry-run` doğrulandı).

## [1.1.0] — 2026-11-30

Gerçek cihaz geri bildirimlerine göre hata düzeltmeleri, sadeleştirme ve maddi destek özelliği.
`com.balkancami.app`, versionCode 2.

### Düzeltilen

- **Dil değiştirme artık uygulanıyor:** `MainActivity` `AppCompatActivity` tabanlı yapıldı; `AppCompatDelegate.setApplicationLocales` etkin activity'yi yeniden oluşturuyor. `autoStoreLocales` ile seçim süreç ölümünden sonra da korunuyor; sistem dili desteklenmiyorsa Türkçe varsayılan kaynaklar kullanılıyor. Tarih/saat biçimlendirme seçili dili izliyor.
- **Üst başlıktaki yinelenen Ayarlar simgesi kaldırıldı;** alt navigasyondaki Ayarlar sekmesi korundu, başlık hizalaması sadeleştirildi.
- **Logo kenarları temizlendi:** tüm launcher, round, adaptive foreground ve splash kaynaklarındaki siyah arka plan/çerçeve şeffaflaştırıldı, kenarlara anti-aliasing uygulandı.
- **İletişim kişisi** "Samed Hoca" → **Samed Ali** olarak güncellendi.
- **MAWAQIT** bağlantısı, kartı ve tüm açıklamaları kullanıcı arayüzünden ve gizlilik metninden kaldırıldı.
- **Ayrı Ezan/Ses Lisansları ekranı** ve menü girişleri kaldırıldı; yasal kayıtlar dokümantasyonda korundu.
- Gereksiz teknik tanılama satırları (saat dilimi, yöntem, profil durumu, kapsam) ve ses dosyası teknik ayrıntıları arayüzden çıkarıldı.

### Eklenen

- **"Tüm Vakitler" toplu ayar kartı:** bildirim, ses, tam ezan, titreşim ve 10 dakika ön hatırlatma; seçimler DataStore'a kaydedilir ve "Tüm vakitlere uygula" ile altı vakte kopyalanıp alarmlar yeniden planlanır. Güneş vakti tam ezandan daima hariçtir.
- **10 dakika önceden bildirim** her vakit için tek anahtarla; ayrı alarm kimliği, ayrı PendingIntent ve bağımsız iptal.
- **Camiye Destek Ol** ekranı: sabit banka bilgileri, IBAN MOD-97 doğrulaması, alan bazlı kopyalama, tümünü kopyalama ve native paylaşım. Arapça RTL'de değerler LTR gösterilir.
- Ayarlar > Bildirim ve ezan bölümüne "Tüm vakitlere uygula" kısayolu.

### Değişen

- Sürüm: `1.0.0` (versionCode 1) → `1.1.0` (versionCode 2).
- Ses seçenekleri sadeleştirildi: Telefon Bildirim Sesi, Kısa Ezan, Tam Ezan, Sessiz.
- Yerelleştirme 335 anahtar × 6 dil.

### Bilinen sınırlar

- Fiziksel cihaz/emülatör bu ortamda yok; dil değişimi, bildirimler, ezan, sensör ve widget davranışları cihazda doğrulanmalıdır.
- Ezan seslerinin lisansı ve cami onaylı hesaplama profili hâlâ dış kaynak gerektirir.

## [1.0.0] — 2026-11-29

İlk sürüm. `com.balkancami.app`, versionCode 1.

### Eklenen

- **Namaz vakitleri**: AlAdhan (`Europe/Brussels`, geçici yöntem 13) ile bu yıl + gelecek yıl takvimi; Room önbelleği; aylık/yıllık indirme, aylık tamamlama, kapsam takibi; çevrimdışı çalışma.
- **Ana ekran**: altın geri sayım halkası, sıradaki vakit, altı vakit kartı, hicri tarih, çevrimdışı uyarısı, bildirimden gelen vakte odaklanma.
- **Bildirimler**: namaz başına aç/kapat, üç ses modu (telefon varsayılanı / kısa ezan / sessiz), bağımsız titreşim, 1–120 dk ön hatırlatma, 13 sistem kanalı, kanal bazlı ses/titreşim.
- **Tam ezan**: bağımsız anahtar (yalnızca beş vakit); birleşik modda kısa ses + tam ezan tek ExoPlayer kuyruğunda gerçek bitiş olaylarıyla sıralanır; çift ezan koruması (servis anahtarı + bildirim geçmişi); "Ezanı Durdur"; bitince servis/bildirim temizliği; ses odağı ve wake lock yönetimi; başlatma reddinde sesli bildirime geri dönüş.
- **Alarm altyapısı**: 4 günlük yuvarlanan pencere, deterministik request code, kesin/kesin olmayan mod, önyükleme ve saat değişiminde yeniden kurma, 10 dakikadan eski alarmı atlama, alarm aynası ve geçmiş tabloları.
- **Takvim ekranı**: aylık görünüm, hicri tarih, gün detayı, paylaşım.
- **Kıble**: büyük daire yönü, `TYPE_ROTATION_VECTOR` (+ yedek), `GeomagneticField` sapma düzeltmesi, doğruluk/kalibrasyon göstergesi, ±5° hizalama ve titreşim, Brüksel sabit veya cihaz konumu.
- **Cami ekranı**: adres, telefon, harita, Facebook/TikTok/Mawaqit, bilgi paylaşımı ve adres kopyalama.
- **Widget'lar**: 3×1, 4×2, 4×3 Glance widget'ları; sıradaki vakit, geri sayım, günün vakitleri; vakit/ayar değişiminde tazelenir.
- **Ayarlar**: tema (kurumsal/koyu/açık/sistem), dil (6 dil), 12/24 saat, animasyon, kıble modu ve titreşimi; bildirim, ses ve teşhis alt ekranları.
- **Bildirim sağlığı**: izin/kanal/kesin alarm/pil durumu, son alarm ve oynatma kayıtları, test bildirimi ve ezan önizlemesi.
- **Yerelleştirme**: 332 anahtar × 6 dil (tr, en, bg, fr, nl, ar); per-app language; bildirim ve widget'lar seçilen dilde.
- **Tasarım**: koyu zümrüt + altın kurumsal tema, özel ikon/adaptive icon/splash, `tools/IconGenerator.java`.
- **Dokümantasyon**: mimari, API, vakit motoru, bildirim, ses, kıble, gizlilik, lisanslar, test raporu, yayın listesi.
- **Testler**: 55 birim testi (zaman/DST, sıradaki vakit, ayrıştırma, request code, kıble, bildirim kuralları).

### Düzeltilen

- Room sorgularında bağ değişkeni/parametre adı uyuşmazlığı (`:dateIso` → `:prayerDateIso`).
- `AdhanPlaybackService` eksik `Service` importu, `PlaybackState` alan adları, Media3 `AudioAttributes` tipi.
- `PrayerDataMapper` vakit anahtarı (`type` → `type.apiKey`).
- `PrayerTimeParser`: `(CET)` sonekinin ISO sanılması, `24:00` kabulü, geçersiz değerde istisna.
- Altı dilde eksik `%2$s` (bildirim saati) ve yer tutucusuz `mosque_contact_person`.
- `Glance` `defaultWeight` importu, `QiblaScreen` tip hataları, `NotificationSettingsScreen` ternary hatası.
- Geçersiz `backup_rules.xml` `<exclude>` kuralı.

### Bilinen sınırlar

- Ezan seslerinin lisansı doğrulanmadı (EXTERNAL RESOURCE REQUIRED).
- Hesaplama profili cami onaylı değil (Method 13 geçici).
- Fiziksel cihaz testi yapılmadı.
- Fiziksel yayın imzası yok (keystore tanımlanmadı).
- `USE_EXACT_ALARM` kullanılmıyor; izin yoksa alarmlar birkaç dakika gecikebilir.

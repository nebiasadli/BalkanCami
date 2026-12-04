# Kaynak kod hazırlık raporu — 4 Aralık 2026

Sürüm: 1.3.2 / versionCode 7. Orijinal arşiv CRC kontrolü başarılı. Uygulama Kotlin kaynakları, arayüz, Android manifest, orijinal ses ve görsel içerik, D1 migration, backend TypeScript kaynakları ve bağımlılık sürümleri değiştirilmedi. Android build dosyasına Room migration testleri için şema assets yolu eklendi. Örnek Meta API sürümü mevcut v27.0 ile eşitlendi (resmi https://developers.facebook.com/docs/graph-api/). Üretim bildirim anahtarı false bırakıldı.

## Temizlik
- Geçersiz worktree `.git` işaretçisi ve dört eski build/lint/release logu çıkarıldı.
- Git ignore kuralları yeniden düzenlendi, yerel Firebase/keystore/secret dosyaları ve geçici çıktılar engellendi. EOL ayarları ve yerel ön kontrol/commit kontrol araçları eklendi.
- LocalBuild paketinde orijinal sesler ve önceki v1.3.1 arşivindeki Firebase istemci yapılandırması korunur; balkan-cami projesi ve iki Android paket adı doğrulandı. Bu dosyanın sunucu tarafında hâlen etkin olup olmadığı doğrulanmadı.
- GitHub paketinden istemci Firebase dosyası ve izinleri doğrulanmamış iki ses çıkarıldı. Yerel kopyalarla derleme yapılır; hiçbir sahte medya veya sahte Firebase kimliği üretilmedi.
- Önceki test raporları beyan olarak işaretlendi; eski README Gradle sürümü ve yayın kontrol listesi güncellendi.
- Kaynak kodun telif/lisans statüsü değiştirilmedi. Yeni açık kaynak lisansı eklenmedi. Logo ve ses hakları ayrıca doğrulanmalıdır.

## Doğrulama ve sınırlamalar
- Gradle dağıtım SHA-256 resmi 8.14.3 değeriyle eşleşiyor. Wrapper JAR hash'i resmi eski wrapper ile eşleşiyor (8.11–8.12.1); JAR sürümü değiştirilmedi. https://gradle.org/release-checksums/
- Gradle denemesi: `./gradlew --version` → UnknownHostException: services.gradle.org. Android SDK bu ortamda bulunamadı. APK/AAB üretilemedi; Android derleme, Lint ve testler yeniden çalıştırılamadı.
- Backend denemesi: `npm ci --offline --ignore-scripts --no-audit --no-fund` → ENOTCACHED (youch-core). registry.npmjs.org DNS erişimi yok. Backend typecheck/test/dry-run ve güvenlik denetimi yeniden yürütülemedi.
- Bağımlılıklar körlemesine güncellenmedi. Güncel güvenlik açığı yoktur veya derleme kesin başarılıdır iddiası yoktur.
- Cloudflare/Meta/Firebase hesaplarına işlem yapılmadı, herhangi bir depo yüklenmedi. Meta yetkilendirme ve gerçek push testleri ayrı gerekliliklerdir.
- GitHub paketinin staged dosya kontrolü, arşiv CRC, JSON/XML/TOML sözdizimi ve SQL migration kontrolü yerel olarak gerçekleştirilir; sonuçlar teslimat özetinde belirtilir.

## Gerçek yerel kontrol sonuçları
- Git staging: 230 dosya, 0 desen tabanlı gizli bilgi bulgusu.
- JSON: 8, XML: 22, TOML: 1 dosya başarıyla ayrıştırıldı.
- D1: 0001 ve 0002 migration SQLite bellekte uygulandı; integrity_check = ok. Bu bir gerçek Cloudflare D1 entegrasyon testi değildir.
- Orijinal arşivdeki 170 Kotlin/TypeScript/XML/PNG/OGG/SQL ve npm lockfile dosyası byte düzeyinde değişmedi (yerel paket).
- Firebase yerel ön kontrolü: balkan-cami, Release ve Debug kayıtları mevcut; iki OGG başlığı geçerli.
- İki arşiv ayrı amaç içindir. GitHub paketini derlemek için yerel paketteki üç dışlanan dosyayı geri kopyalayın.

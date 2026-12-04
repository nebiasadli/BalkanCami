# GitHub kaynak paketi — v1.3.3

Orijinal v1.3.3 arşivi CRC kontrolünden geçti. v1.3.2 orijinal arşiviyle karşılaştırıldığında dört değişen ve iki yeni dosya bulundu; tamamı aktarıldı. Önceki temiz GitHub paketindeki Room test assets yolu, güvenlik araçları ve yapılandırmalar korundu. Üç hotfix Kotlin kaynağı ve yeni test dosyası byte düzeyinde orijinal v1.3.3 ile aynıdır. Backend kodu, uygulama arayüzü, bağımlılıklar ve kaynak verileri değişmedi. README, kurulum belgeleri, sürüm kaydı, Apache-2.0 LICENSE ve NOTICE düzenlendi.

Eski `.git` worktree işaretçisi, dört eski derleme logu ve dağıtım hakkı doğrulanmamış iki OGG kaydı dahil edilmedi. Firebase istemci yapılandırması orijinal v1.3.3 arşivinde zaten yoktu. Servis hesabı anahtarı veya imzalama bilgileri eklenmedi. Logo ve ikonlar korunmuştur; herkese açık yayın için hakları doğrulanmalıdır. [Yerel kurulum](BUILD_SETUP.md).

Bu paket bir APK değildir. Gradle/npm derlemesi, gerçek cihaz testi, canlı Meta/Firebase/Cloudflare testi ve uzaktaki Git geçmişi denetimi yapılmadı. Önceki geliştiricinin 124 test iddiası bağımsız olarak doğrulanmadı. Mevcut kanal migration davranışı cihazda kontrol edilmelidir.

## Yerel doğrulama

- 234 dosya Git staging ve desen tabanlı gizli bilgi taramasından geçti (0 bulgu; kapsamlı güvenlik denetimi değildir).
- JSON: 8, XML: 22, TOML: 1 dosya ayrıştırıldı.
- İki SQL migration yerel SQLite üzerinde uygulandı; integrity_check = ok. Gerçek D1 testi değildir.
- README yerel bağlantıları ve hassas dosya ignore kuralları doğrulandı.

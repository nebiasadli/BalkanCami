# GitHub — mevcut deponun güncellenmesi

Bu paket v1.3.3 için hazırlanmıştır. Mevcut GitHub deposunun geçmişini koruyun. Yeni depo açmayın, `git init` veya force-push kullanmayın.

1. Android Studio → Get from Version Control ile mevcut BalkanCami deponuzu klonlayın (veya mevcut temiz klonu kullanın).
2. Git → Pull ile güncel değişiklikleri alın. Kaydedilmemiş değişiklikleri önceden yedekleyin.
3. ZIP dosyasını ayrı klasöre açın. İçeriğini klonun köküne aktarın. Klondaki `.git` klasörünü silmeyin. GitHub üzerinde ayrıca değiştirdiğiniz README/LICENSE/NOTICE gibi dosyaları karşılaştırarak koruyun.
4. Android Studio Commit ekranında değişiklikleri inceleyin. Beklenen hotfix kaynak değişiklikleri üç Kotlin dosyası, bir yeni test dosyası ve app/build.gradle.kts sürüm değişikliğidir. Belgeler ve lisans dosyaları da güncellenmiştir.

PowerShell ile isteğe bağlı kontrol:

```powershell
git status --short
git diff
git add .
py -3 tools/check_git_staged.py
git diff --cached --name-only
git commit -m "fix: notification and reminder sounds (v1.3.3)"
git push
```

Kontrol aracı gizli bilgi bulursa commit etmeyin. Dosya adları ve yaygın desenler kontrol edilir; tüm sırların tespiti garanti değildir.

## Yerelde tutulan dosyalar

Firebase istemci yapılandırması, gerçek servis hesabı JSON, `.env`, `.dev.vars`, imzalama anahtarları ve parolaları, yerel SDK dosyaları, derleme çıktıları ve dağıtım hakları doğrulanmamış ezan kayıtları depoya dahil değildir. [Yerel derleme](BUILD_SETUP.md).

Kaynak kod Apache-2.0 lisansına tabidir; logo ve diğer üçüncü taraf varlıkların izinlerini herkese açık yayın öncesinde doğrulayın. Git geçmişinde daha önce paylaşılmış sırlar varsa anahtarları iptal edin ve geçmişi ayrıca temizleyin. `.gitignore` mevcut takip edilen dosyaları veya eski commitleri temizlemez.

# GitHub — güvenli ilk yükleme

GitHub paketini ayrı klasöre açın; LocalBuild paketini doğrudan yüklemeyin. Private repository önerilir. Mevcut kaynakta ezan kayıtlarının dağıtım izni doğrulanmadığından GitHub paketinde yoktur. Yerel derlemede nasıl geri ekleneceği [BUILD_SETUP.md](BUILD_SETUP.md) dosyasında anlatılır. Cami logosu ve diğer materyallerin haklarını da doğrulayın; özel depo hak ihlalini kendiliğinden ortadan kaldırmaz. Kaynak kod lisansı sizin açık tercihiniz olmadan eklenmedi.

1. https://github.com/new adresinde `BalkanCami` adlı **Private** depo oluşturun. README, license ve gitignore seçeneklerini boş bırakın.
2. Git for Windows kurun (https://git-scm.com/download/win). GitHub hesabında 2FA etkinleştirin.
3. GitHub ZIP'inin açıldığı proje kökünde PowerShell açın.

```powershell
git init -b main
git config user.name "Nebi Asadli"
git config user.email "GITHUB_NOREPLY_ADRESINIZ"
git add --dry-run .
git add .
git status --short
py -3 tools/check_git_staged.py
git diff --cached --name-only
```
Kontrol scripti olası bir sır bildirirse commit etmeyin. Yalnızca dosya adlarını ve risk türlerini gösterir; tüm gizli bilgi türlerini yakalama garantisi yoktur.

```powershell
git commit -m "Initial clean source - Balkan Cami v1.3.2"
git remote add origin https://github.com/KULLANICI_ADINIZ/BalkanCami.git
git remote -v
git push -u origin main
```
Git Credential Manager üzerinden tarayıcıda giriş yapın. Tokenı URL içine koymayın. Önceden mevcut bir depo varsa yeni depo oluşturmak yerine geçmişi ve remote'u kontrol edin; force-push yapmayın.

## Yerelde kalması gerekenler
- `app/google-services.json` (istemci yapılandırması; özel servis hesabı anahtarı değildir, ancak proje tercihiyle Git dışıdır).
- İki ezan kaydı (haklar doğrulanana kadar), local.properties, keystore ve keystore.properties.
- Gerçek `.dev.vars`, `.env`, servis hesabı JSON, Meta App Secret, Page Access Token, Verify Token, Cloudflare erişim anahtarı.
- Üretim sırları Cloudflare Variables and Secrets bölümünde kalır. Firebase/Meta özel anahtarları CI'a gerekmez.

GitHub Actions için ileride istemci yapılandırması kullanılacaksa GitHub Secrets değerini doğrudan shell koduna eklemek yerine bir ortam değişkenine bağlayın. Bu paket otomatik dağıtım veya gizli anahtar gerektiren bir CI kurmaz. GitHub güvenlik kılavuzu: https://docs.github.com/en/actions/reference/security/secure-use

## Sonraki commitler
`git status`, `git diff`, `git add .`, `py -3 tools/check_git_staged.py`, `git diff --cached --name-only`, `git commit`, `git push`.
Bir sır daha önce gönderildiyse `.gitignore` yeterli değildir: önce anahtarı iptal edip yenileyin, sonra Git geçmişini güvenli biçimde temizleyin. GitHub hesabındaki Dependabot ve mevcut plana uygun güvenlik özelliklerini etkinleştirin.

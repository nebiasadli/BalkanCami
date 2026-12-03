# Güvenlik Denetimi — 1.3.2 (3 Aralık 2026)

Kapsam: Android uygulaması, Cloudflare Worker, D1 şeması, depo/depolama yapılandırması.
Bu rapor yalnızca bu ortamda gerçekten yapılan kontrolleri yazar; yapılamayanlar açıkça belirtilir.

## 1. Özet

| Alan | Durum |
|---|---|
| Kaynakta gömülü gizli anahtar | **Temiz** (aşağıdaki istisna istemci anahtarı, depoya/arşive girmiyor) |
| `.gitignore` kapsamı | Genişletildi: Firebase/Meta/Cloudflare anahtarları, keystore, `local.properties`, `.dev.vars`, derleme çıktıları, referans fotoğraflar |
| Webhook imzası | Ham istek baytları üzerinden HMAC-SHA256, sabit zamanlı karşılaştırma |
| Gövde sınırı | 512 KB, JSON şema doğrulaması, entry/change sayısı sınırı |
| Graph API sürümü | **v27.0** — resmî changelog'da 4 Kasım 2026 itibarıyla güncel sürüm |
| FCM kimlik doğrulama | Servis hesabı JWT (RS256), token önbelleği, 401/403'te tek yenileme |
| Backend npm denetimi | `npm audit`: **0 açık** (düzeltme öncesi `ws`/`miniflare` üzerinden 3 high) |
| HTTPS doğrulaması | Hiçbir yerde devre dışı bırakılmadı; özel `TrustManager` yok |
| Release log seviyesi | R8 ile `Log.v/d/i` çağrıları kaldırılıyor |
| Gradle Wrapper bütünlüğü | `distributionSha256Sum` sabitlendi |

## 2. Gizli bilgi taraması

Kaynakta aranan desenler: Meta token (`EAA…`), Google API anahtarı (`AIza…`), PEM özel anahtar,
GitHub token (`ghp_…`), `sk-…`.

| Bulgu | Konum | Değerlendirme | İşlem |
|---|---|---|---|
| Firebase **istemci** API anahtarı | `app/google-services.json` | Android uygulamasında bulunması normaldir; sunucu sırrı değildir, ancak proje yapılandırmasıdır | `.gitignore`'a eklendi, kaynak ZIP'ine alınmıyor |
| `-----BEGIN PRIVATE KEY-----` metinleri | `config.ts`, `firebase.ts`, testler, `FIREBASE_SETUP.md` | Yalnızca PEM başlığını doğrulayan/örnekleyen kod ve sahte test verisi; gerçek anahtar yok | Değişiklik gerekmedi |
| `.dev.vars` | backend | Yalnızca `.dev.vars.example` var; gerçek dosya yok ve ignore edildi | — |

`docs`/kaynak içinde gerçek Meta App Secret, Page Access Token, Verify Token, Firebase servis
hesabı JSON'u veya Cloudflare token'ı **yoktur**. Cloudflare değerleri dashboard secret'ı olarak
kalmalıdır; `wrangler.jsonc` yalnızca herkese açık `FACEBOOK_NOTIFICATIONS_ENABLED` ve
`META_GRAPH_API_VERSION` değişkenlerini taşır.

## 3. Webhook sertleştirmesi

- `X-Hub-Signature-256`, `request.arrayBuffer()` ile alınan **ham baytlar** üzerinden doğrulanır;
  yeniden serileştirme yok.
- App Secret yoksa istek 503 ile reddedilir (imzasız kabul yolu yok).
- 512 KB üstü gövde 413 ile reddedilir; JSON ve `{object:"page", entry:[…]}` şeması doğrulanır;
  entry ≤ 50, change ≤ 50.
- Sayfa kimliği eşleşmeyen olaylar yok sayılır.
- Olay başına Graph API doğrulaması: nesne kimliği, `from.id`, `is_published`, canlı durumu ve
  6 saatlik tazelik. Permalink yalnızca Graph'ın `permalink_url` alanından alınır.
- Ham gövde saklanmaz; yalnızca ayrıştırılmış olaylar (başlık, kısa mesaj, doğrulanmış link)
  saklanır. Yorum, tepki, kullanıcı profili hiç yazılmaz.
- Tekrarlanan teslimat `webhook_events.id` (gövde SHA-256) ile tekilleşir; bildirim ekleme
  `INSERT OR IGNORE` + benzersiz indekslerle idempotenttir.

## 4. FCM ve Firebase

- Servis hesabı yalnızca `firebase.messaging` kapsamını kullanır; başka yetki istenmez.
- Özel anahtar yalnızca environment secret'ından okunur, loglanmaz; `sanitizeError` token ve PEM
  kalıplarını maskeler.
- 401/403'te token önbelleği temizlenip **bir kez** yeniden denenir; 408/429/5xx geri çekilmeli
  (backoff) denenir; 400/404 kalıcıdır ve tekrar denenmez.
- Topic adları üretim ve debug için ayrıdır; `NOTIFICATION_DEBUG_TOPICS=true` yalnızca topic'i
  değiştirir, kimlik bilgisi veya yük şekli değişmez.

## 5. Android

- Release'te `isMinifyEnabled`/`isShrinkResources` açık; `Log.v/d/i` R8 ile kaldırılıyor.
- Ağ: HTTPS sabit uç noktalar; sertifika doğrulamasını devre dışı bırakan kod yok.
- Konum yalnızca cihazda işlenir; kıble koordinatları hiçbir API'ye gönderilmez.
- `android:allowBackup`/exported bileşenler bu sürümde değiştirilmedi.
- Release imzası: keystore yok → **imzasız** APK/AAB; imzalı release iddia edilmiyor.

## 6. Depo ve teslim

- `.gitignore`: `google-services.json`, `local.properties`, `keystore.properties`, `*.jks`,
  `*.keystore`, `*.p12`, `*.pem`, servis hesabı JSON'ları, `.env*`, `.dev.vars*`, `.wrangler/`,
  `reference/`, `dist/`, `*.apk`, `*.aab`, `*.zip`, log/pid dosyaları.
- `.dev.vars.example` korunur ve yalnızca boş/sahte değerler içerir.
- Gradle Wrapper (`gradle-wrapper.jar` + properties) ve Room şemaları (`app/schemas/1..4.json`)
  kaynak tesliminde korunur; `package-lock.json` korunur.
- Kök dizindeki yinelenen `azan1.ogg`/`azan2.ogg` (res/raw ile birebir aynı SHA-256) ve kullanılmayan
  AlAdhan belgeleri (`api-1.json`, `api-1.yaml`) teslimden çıkarıldı.
- `.git` worktree bağlantı dosyası arşive alınmıyor.
- Kaynak ZIP'i `unzip -t` ile doğrulanır; `google-services.json`, `.dev.vars`, `node_modules`,
  `app/build` ve `dist` arşive girmez.

## 7. Doğrulanamayanlar

- Gerçek Cloudflare deploy'u ve D1 üzerinde imza/retention testi: oturum yok.
- Meta webhook uçtan uca akışı: yetkilendirme yok.
- Cihazda logcat'te release log seviyesi ve APK imza doğrulaması: cihaz/keystore yok.
- Ezan ses dosyalarının lisans durumu **doğrulanmadı**; kaynakta lisans belgesi yok. Bu dosyalar
  uygulamanın mevcut `res/raw` kaynaklarıdır ve değiştirilmedi.

# Cloudflare Kurulum Rehberi

Mevcut Worker ve D1 veritabanı **yeniden oluşturulmaz**; bu rehber yalnızca kodu mevcut kaynaklara
yayınlar.

## 0. Gereksinimler

- Node.js 18 veya üzeri
- Cloudflare hesabı (Free plan) ve `balkan-cami-notifications` Worker'ı
- `balkan-cami-db` D1 veritabanı (`68103ca1-11e5-4d38-b655-a4178dad74f2`)

## 1. Node.js ve Wrangler

Windows PowerShell:

```powershell
node --version
npm install
npx wrangler --version
npx wrangler login
```

`wrangler login` tarayıcı açar; Cloudflare hesabınıza giriş yapın.

## 2. Projeyi hazırlayın

```powershell
cd balkan-cami-backend
npm ci
```

`wrangler.jsonc` içinde mevcut Worker adı, D1 binding (`DB`) ve database id hazırdır.
`keep_vars: true` sayesinde dashboard'da tanımlı değişkenler deploy sırasında silinmez.

## 3. D1 migration

```powershell
npx wrangler d1 migrations apply balkan-cami-db --remote
```

Tablolar: `webhook_events`, `notifications`, `delivery_attempts` (+ indeksler).
Komut mevcut veritabanına ekleme yapar; **veritabanını silmez**.

## 4. Sırlar (Secrets)

Firebase değerleri dashboard'da zaten tanımlıdır. Meta değerleri yetkilendirme sonrası eklenecek:

```powershell
npx wrangler secret put FIREBASE_PROJECT_ID
npx wrangler secret put FIREBASE_CLIENT_EMAIL
npx wrangler secret put FIREBASE_PRIVATE_KEY
npx wrangler secret put META_APP_ID
npx wrangler secret put META_APP_SECRET
npx wrangler secret put META_PAGE_ID
npx wrangler secret put META_PAGE_ACCESS_TOKEN
npx wrangler secret put META_VERIFY_TOKEN
```

Notlar:

- `FIREBASE_PRIVATE_KEY` gerçek satır sonlarıyla **veya** `\n` dizileriyle girilebilir; kod ikisini de
  normalize eder.
- Değerleri sohbet, README veya ZIP içine yazmayın.
- Mevcut secret'ları silmeyin; yalnızca eksik olanları ekleyin.

## 5. Deploy

```powershell
npx wrangler deploy
```

Deploy sonrası:

```powershell
curl https://balkan-cami-notifications.sitekayd.workers.dev/health
```

`status: ok` ve `database: ok` beklenir. `metaConfigured: false` normaldir (yetkilendirme bekleniyor).

## 6. Bildirimleri açma

Meta değişkenleri eklendikten sonra:

```powershell
npx wrangler secret put FACEBOOK_NOTIFICATIONS_ENABLED   # true
```

veya `wrangler.jsonc` içindeki `vars.FACEBOOK_NOTIFICATIONS_ENABLED` değerini `"true"` yapıp yeniden
deploy edin. Meta yapılandırması eksikse bayrak `true` olsa bile gönderim yapılmaz.

## 7. Doğrulama

| Kontrol | Beklenen |
|---|---|
| `GET /health` | `status: ok`, `database: ok` |
| `GET /webhook?hub.mode=subscribe&hub.verify_token=…&hub.challenge=123` | `123`, HTTP 200 |
| Aynı istek yanlış token ile | HTTP 403 |
| `POST /webhook` imzasız | HTTP 401 |
| `GET /notifications` | `{"items":[],"next":null,"limit":50}` |

## 8. Sorun giderme

- **401 invalid_signature:** `META_APP_SECRET` yanlış veya gövde değiştirilmiş.
- **503 meta_not_configured:** App Secret eksik.
- **health degraded:** D1 binding/adı hatalı; `wrangler.jsonc` ve dashboard binding'ini karşılaştırın.
- **Bildirim gitmiyor:** `metaConfigured`, `firebaseConfigured` ve `facebookNotificationsEnabled`
  alanlarını `/health` üzerinden kontrol edin; D1'de `delivery_status` ve `last_error` sütunlarına bakın.

## 9. Geri alma

Worker kodu için Cloudflare dashboard → Workers → Deployments → önceki sürümü seçin.
`wrangler rollback` da kullanılabilir. D1 verisi korunur.

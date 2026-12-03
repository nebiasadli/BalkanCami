> **4 Aralık 2026 — Temizleme notu:** Aşağıdaki sonuçlar önceki kaynak teslimatının beyanıdır. Bu oturumda Gradle/npm bağımlılıkları indirilemedi; yeniden derleme/test başarısı doğrulanmadı. Güncel kapsam: [hazırlık raporu](../docs/PREPARATION_REPORT.md).

# Backend Test Raporu — 1.3.2

Tarih: 3 Aralık 2026 · Node.js 24, TypeScript 7, Wrangler 4.171, Vitest 5 · Cloudflare Workers Free

## Özet

| Kontrol | Komut | Sonuç |
|---|---|---|
| TypeScript typecheck | `npx tsc --noEmit` | ✅ 0 hata |
| Birim/entegrasyon testleri | `npx vitest run` | ✅ **36/36** (6 dosya) |
| Bağımlılık denetimi | `npm audit` | ✅ 0 açık (önce 3 high: `ws`/`miniflare`) |
| Worker paketleme | `npx wrangler deploy --dry-run` | ✅ 35.72 KiB / gzip 9.36 KiB |
| D1 migration (local) | `wrangler d1 migrations apply --local` | ⚠️ Çalıştırılmadı; testler migration SQL'ini Node SQLite'ta uygular |
| D1 migration (remote) | `wrangler d1 migrations apply --remote` | ❌ Cloudflare oturumu yok |
| Deploy / Cron gözlemi | `wrangler deploy` | ❌ Yapılmadı (hesap yok) |
| Gerçek Meta webhook | — | ❌ Sayfa yetkilendirmesi bekleniyor |
| Gerçek FCM gönderimi | — | ❌ Servis hesabı anahtarı bu ortamda yok |

## Test dosyaları

| Dosya | Test | Kapsam |
|---|---|---|
| `tests/database.test.ts` | 6 | Tekilleştirme, feed/live çakışması, stale `sending`, taze `sending`, ENDED, prune |
| `tests/webhook.test.ts` | 8 | Doğrulanmış permalink, yanlış imza, yinelenen teslimat, yabancı sayfa, eski içerik, sona ermiş yayın, yarım kalan işlemin replay'i, bekleyen satırın replay'i |
| `tests/facebook.test.ts` | 10 | Yorum/beğeni filtresi, sayfa filtresi, canlı yayın durumları, feed+live tekilleştirme, tazelik, Graph doğrulaması |
| `tests/security.test.ts` | 7 | İmza, sabit zamanlı karşılaştırma, PEM normalizasyonu, log maskeleme |
| `tests/firebase.test.ts` | 3 | FCM kalıcı/geçici hata sınıflandırması |
| `tests/dispatch.test.ts` | 3 | Topic ayrımı ve backoff |

Testler gerçek migration dosyalarını (`migrations/0001`, `0002`) Node 24'ün yerleşik SQLite'ında
çalıştırır; böylece benzersiz indeksler, `INSERT OR IGNORE` ve tarih karşılaştırmaları gerçek SQL
ile doğrulanır. Graph API ve FCM yanıtları enjekte edilen `fetch` ile taklit edilir.

## Sınırlar

Gerçek D1, gerçek Meta webhook'u ve gerçek FCM teslimi bu ortamda doğrulanmadı. Cron ifadesi
`wrangler.jsonc` içinde tanımlıdır; tetiklenmesi Cloudflare hesabında gözlenmelidir.

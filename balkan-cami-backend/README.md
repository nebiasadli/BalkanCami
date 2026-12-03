# Balkan Cami — Cloudflare Worker Backend

Balkan Cami Facebook sayfasındaki **yeni paylaşımları** ve **gerçek canlı yayın başlangıçlarını**
Firebase Cloud Messaging ile Android uygulamasına bildiren Cloudflare Worker.

```
Facebook Page → Meta Webhooks → Cloudflare Worker → D1 → FCM HTTP v1 → Android
```

Namaz vakitleri, kıble, takvim ve ezan bildirimleri bu backend'den **bağımsızdır**; backend kapalıyken
de çalışır.

## Kimlik

| | |
|---|---|
| Worker | `balkan-cami-notifications` |
| Production URL | `https://balkan-cami-notifications.sitekayd.workers.dev` |
| Plan | Cloudflare Workers Free |
| D1 | `balkan-cami-db` (`68103ca1-11e5-4d38-b655-a4178dad74f2`), binding `DB` |
| Firebase | `balkan-cami` (Spark) |
| Runtime | Workers, TypeScript, module syntax |

## Endpointler

| Metot | Yol | Açıklama |
|---|---|---|
| GET | `/health` | Durum + yapılandırma özeti (sır yok) |
| GET | `/webhook` | Meta doğrulama (`hub.mode`, `hub.verify_token`, `hub.challenge`) |
| POST | `/webhook` | `X-Hub-Signature-256` doğrulamalı olay alımı |
| GET | `/notifications?limit=50&before=…` | Sayfalı bildirim geçmişi |
| GET | `/notifications/{id}` | Tek bildirim |

Örnek sağlık yanıtı:

```json
{
  "status": "ok",
  "database": "ok",
  "firebaseConfigured": true,
  "metaConfigured": false,
  "facebookNotificationsEnabled": false
}
```

## Klasör yapısı

```
balkan-cami-backend/
├── src/
│   ├── index.ts          # router + scheduled handler
│   ├── config.ts         # env okuma, private key normalizasyonu, limitler
│   ├── security.ts       # HMAC imza, sabit zamanlı karşılaştırma, log temizleme
│   ├── facebook.ts       # webhook ayrıştırma + olay filtreleme
│   ├── firebase.ts       # FCM HTTP v1, RS256 OAuth, token cache
│   ├── database.ts       # D1 sorguları, kuyruk sahiplenme, retention
│   ├── notifications.ts  # gönderim hattı, topic yönlendirme
│   ├── retry.ts          # exponential backoff
│   └── webhook.ts        # GET/POST /webhook
├── migrations/0001_initial.sql
├── tests/                # vitest (16 test)
├── wrangler.jsonc
├── CLOUDFLARE_SETUP.md
├── META_SETUP.md
├── FIREBASE_SETUP.md
└── TEST_REPORT.md
```

## Komutlar

```bash
npm install            # veya npm ci
npm run typecheck      # tsc --noEmit
npm test               # vitest run (16 test)
npm run dry-run        # wrangler deploy --dry-run
npm run migrate:remote # D1 migration (Cloudflare hesabı gerekir)
npm run deploy         # wrangler deploy
```

Kurulum adımları: [CLOUDFLARE_SETUP.md](CLOUDFLARE_SETUP.md), [FIREBASE_SETUP.md](FIREBASE_SETUP.md),
[META_SETUP.md](META_SETUP.md).

## Güvenlik

- Meta imzası ham gövde üzerinde HMAC-SHA256 ile doğrulanır; imzasız istek 401 alır.
- `META_PAGE_ID` dışındaki sayfalardan gelen olaylar işlenmez.
- Gizli değerler yalnızca Cloudflare Secrets'ta tutulur; repoda, `wrangler.jsonc` içinde veya
  yanıtlarda bulunmaz.
- `FACEBOOK_NOTIFICATIONS_ENABLED=false` iken (veya Meta eksikken) hiçbir bildirim gönderilmez.
- Public manuel gönderim endpointi yoktur.

## Bilinen sınır

Meta sayfa yetkilendirmesi henüz tamamlanmadığı için gerçek Facebook paylaşımı/canlı yayın testi
yapılmamıştır. Mock testler altyapıyı doğrular; üretim entegrasyonu testi olarak raporlanmaz.

# Meta (Facebook) Kurulum Rehberi

Bu rehber, Facebook sayfasının yöneticisi yetkilendirmeyi tamamladıktan sonra izlenecek adımları
içerir. Kod tarafında değişiklik gerekmez; yalnızca Cloudflare Secrets ve sayfa aboneliği eklenir.

## 1. Gerekli erişim

- Balkan Cami Facebook sayfasında **yönetici** yetkisi.
- Meta Developer uygulaması: **Balkan Cami Bildirimleri** (use case: *Manage Pages*).
- Sayfa erişimi verildiğinde gerekli izinler:
  - `pages_show_list`
  - `pages_read_engagement`
  - `pages_manage_metadata` (webhook aboneliği için)
  - `pages_read_user_content` (yalnızca sayfanın kendi gönderileri için gerekirse)

## 2. Sayfa kimliğini doğrulama

Paylaşılan URL'deki `100088432262080` bir görünen kimliktir; **gerçek Page ID olduğu varsayılmaz**.
Yetkilendirmeden sonra doğrulayın:

```bash
curl "https://graph.facebook.com/v27.0/me/accounts?access_token=<PAGE_TOKEN>"
```

Yanıttaki `id` değerini `META_PAGE_ID` olarak kullanın.

## 3. App Secret ve Verify Token

- **App Secret:** Meta Developer → App settings → Basic → App secret.
- **Verify Token:** kendiniz üretin (en az 24 karakter, rastgele). Örn.
  `openssl rand -hex 24` çıktısı. Bu değer hem Cloudflare'de hem Meta webhook ekranında aynı olmalı.

## 4. Cloudflare Secrets

```powershell
npx wrangler secret put META_APP_ID
npx wrangler secret put META_APP_SECRET
npx wrangler secret put META_PAGE_ID
npx wrangler secret put META_PAGE_ACCESS_TOKEN
npx wrangler secret put META_VERIFY_TOKEN
npx wrangler secret put FACEBOOK_NOTIFICATIONS_ENABLED   # true
```

## 5. Webhook callback

Meta Developer → Webhooks → Page:

| Alan | Değer |
|---|---|
| Callback URL | `https://balkan-cami-notifications.sitekayd.workers.dev/webhook` |
| Verify Token | Cloudflare'e girdiğiniz değer |
| Abonelik alanları | `feed`, `live_videos` |

"Doğrula ve kaydet" adımında Worker `hub.challenge` değerini 200 ile döndürür.

## 6. Sayfayı uygulamaya abone etme

```bash
curl -X POST "https://graph.facebook.com/v27.0/<PAGE_ID>/subscribed_apps" \
  -d "subscribed_fields=feed,live_videos" \
  -d "access_token=<PAGE_TOKEN>"
```

Kontrol:

```bash
curl "https://graph.facebook.com/v27.0/<PAGE_ID>/subscribed_apps?access_token=<PAGE_TOKEN>"
```

## 7. Page Access Token

- Uzun ömürlü token üretin (kısa ömürlü kullanıcı token'ı sayfa token'ına çevrilir).
- Token yenilenmezse webhook olayları gelmez; süresi dolduğunda yeni token girip yeniden deploy edin.
- Token'ı repoya, README'ye veya APK'ya **yazmayın**.

## 8. Test

1. Facebook uygulamasından sayfada bir **metin gönderisi** paylaşın.
2. Worker loglarında olayın işlendiğini görün.
3. D1'de kontrol:

```bash
npx wrangler d1 execute balkan-cami-db --remote \
  --command "SELECT id, notification_type, delivery_status, last_error FROM notifications ORDER BY published_at DESC LIMIT 5;"
```

4. Sayfada **canlı yayın** başlatın; ayrı bir `live` bildirimi oluşmalı, yayın bitince `live_status`
   `ENDED` olmalı ve yeni bildirim oluşmamalı.

## 9. Kabul edilmeyen olaylar

Yorum, beğeni, tepki, ziyaretçi gönderisi, düzenleme, silme, planlanmış yayın, bitmiş yayın ve eski
içerikler bildirim üretmez. Aynı gönderi `feed` ve `live_videos` üzerinden iki kez gelirse tek
bildirim oluşur (`facebook_post_id` / `facebook_live_video_id` benzersiz indeksleri).

## 10. App Review / işletme doğrulaması

Sayfa yöneticisi kendi sayfası için çalıştığından çoğu durumda ek App Review gerekmez; Meta,
`pages_manage_metadata` gibi izinler için işletme doğrulaması isteyebilir. Reddedilirse webhook
aboneliği kurulamaz ve `metaConfigured` false kalır; uygulama bu durumda sorunsuz çalışmaya devam eder.

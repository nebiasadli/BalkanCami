# Firebase Kurulum Rehberi (Spark planı)

## 1. Mevcut kaynaklar

| | |
|---|---|
| Proje | `balkan-cami` |
| Servis hesabı | `balkan-cami-notifications@balkan-cami.iam.gserviceaccount.com` |
| Plan | Spark (ücretsiz) |
| Kullanılan ürün | Firebase Cloud Messaging (HTTP v1) |

Cloud Functions, Firestore, Authentication, Analytics ve Storage **kullanılmaz**.

## 2. Servis hesabı

1. Google Cloud Console → IAM & Admin → Service Accounts → ilgili hesap.
2. Keys → Add key → JSON → indirin (bu dosya **asla** repoya/ZIP'e eklenmez).
3. Firestore/Datastore, Storage veya Owner/Editor rolü **gerekmez**; FCM gönderimi için yeterli olan
   Firebase Cloud Messaging API erişimidir.
4. Cloudflare secrets:

```powershell
npx wrangler secret put FIREBASE_PROJECT_ID      # balkan-cami
npx wrangler secret put FIREBASE_CLIENT_EMAIL    # balkan-cami-notifications@...
npx wrangler secret put FIREBASE_PRIVATE_KEY     # JSON içindeki private_key
```

`private_key` alanı `-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----\n` biçimindedir;
gerçek satır sonları veya `\n` dizileri kabul edilir ve kod tarafından normalize edilir.

## 3. Android kayıtları

`app/google-services.json` iki istemci içerir:

| Paket | Kullanım |
|---|---|
| `com.balkancami.app` | Release |
| `com.balkancami.app.debug` | Debug |

Dosya `app/google-services.json` konumundadır ve Google Services Gradle Plugin + Firebase BOM ile
kullanılır. Paket adı eşleşmezse yeni sahte istemci oluşturulmaz; Firebase kaydı eksikse Android
tarafında FCM yapılandırma hatası olarak raporlanır.

## 4. Topic'ler

| Kategori | Production | Debug |
|---|---|---|
| Facebook paylaşımları | `balkan_cami_facebook_posts` | `balkan_cami_debug_posts` |
| Facebook canlı yayınları | `balkan_cami_facebook_live` | `balkan_cami_debug_live` |

- Uygulama, kullanıcı tercihine göre ilgili topic'e abone olur/çıkar (`NotificationTopics`).
- Debug derlemesi **yalnızca** debug topic'lerine abone olur; test bildirimi gerçek kullanıcılara gitmez.
- Topic aboneliği bir yetkilendirme mekanizması değildir; tüm içerik herkese açık sayfa içeriğidir.

## 5. Gerçek cihaz testi

1. Debug APK'yı cihaza kurun, bildirim iznini verin.
2. Ayarlar → Bildirim Ayarları → Cami bildirimleri: paylaşım ve canlı yayın açık olsun.
3. Firebase Console → Messaging → test mesajı: **topic** `balkan_cami_debug_posts`,
   data alanları:

```json
{
  "event_id": "test-1",
  "notification_type": "post",
  "title": "Balkan Cami",
  "message": "Test bildirimi",
  "verified_url": "https://www.facebook.com/100088432262080",
  "created_at": "2026-12-01T12:00:00.000Z"
}
```

4. Bildirim gelmeli, uygulama içi Bildirimler bölümünde görünmeli ve aynı `event_id` ikinci kez
   gönderildiğinde **tekrar gösterilmemelidir**.
5. Production topic'lerine test göndermeyin.

## 6. Sınırlar

- FCM teslimatı garanti değildir; uygulama açılışta `GET /notifications` ile geçmişi senkronize eder.
- Play Services bulunmayan cihazlarda push alınamaz; namaz bildirimleri etkilenmez.
- Cloudflare Free planında istek/günlük kota sınırları vardır; backend yalnızca olay başına birkaç
  istek yapar.

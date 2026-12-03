# Ses Oynatma Sistemi

## Dosyalar

| Kaynak | Dosya | Boyut | Süre | Kullanım |
|---|---|---|---|---|
| Kısa ezan | `app/src/main/res/raw/azan1.ogg` | 492.079 B | ≈20,20 sn | Bildirim sesi kanalı + birleşik modun ilk parçası |
| Tam ezan | `app/src/main/res/raw/azan2.ogg` | 2.018.966 B | ≈179,36 sn | Yalnızca tam ezan |

Dosyalar APK'ya **olduğu gibi** gömülür; dönüştürülmez, kırpılmaz, yeniden kodlanmaz, ağdan indirilmez. Kaynak dosyalar proje kökünde de (`azan1.ogg`, `azan2.ogg`) aynen durur.

`AdhanResources` erişim noktasıdır: `shortAdhanUri`, `fullAdhanUri`, `systemNotificationUri`, `durationMillis`, `isAvailable`. URI biçimi `android.resource://<paket>/<id>`.

## Tek oynatıcı ilkesi

Uygulamada **tek** bir oynatma sahibi vardır: `AdhanPlaybackService` içindeki tek `ExoPlayer`. Bildirim kanalı sesi ile tam ezan asla iki ayrı oynatıcıda çalmaz; birleşik modda ikisi de aynı kuyruktadır.

## Servis yaşam döngüsü

- `START_NOT_STICKY`, `foregroundServiceType="mediaPlayback"`.
- Yalnızca çalarken vardır: bir ezan veya kullanıcı önizlemesi için başlar, kuyruk bitince ya da "Ezanı Durdur" ile kendini kapatır.
- `onCreate`: kanalları garanti eder, durumu `Idle` yapar.
- `onStartCommand`: `ACTION_PLAY_ADHAN`, `ACTION_PLAY_PREVIEW`, `ACTION_STOP`; bilinmeyen aksiyonda güvenli kapanış.

## Kuyruk kuralları

**Namaz ezanı (`ACTION_PLAY_ADHAN`)**

| Tercih | Kuyruk |
|---|---|
| Tam ezan kapalı, ses SYSTEM_DEFAULT | [telefon bildirim sesi] |
| Tam ezan kapalı, ses SHORT_ADHAN | [azan1] |
| Tam ezan kapalı, ses SILENT | boş → ses çalınmaz (yalnızca görsel bildirim) |
| Tam ezan açık, SYSTEM_DEFAULT | [telefon sesi] → [azan2] |
| Tam ezan açık, SHORT_ADHAN | [azan1] → [azan2] |
| Tam ezan açık, SILENT | [azan2] |

**Önizleme (`ACTION_PLAY_PREVIEW`)**: `PREVIEW_SYSTEM`, `PREVIEW_SHORT`, `PREVIEW_FULL` — tek öğe; önizleme sırasında yeni namaz ezanı isteği gelirse önizleme durdurulur.

Sıralama gerçek `Player.STATE_ENDED` olayıyla ilerler. Sabit `delay` yoktur; bu yüzden kısa ses ile tam ezan çakışamaz ve kısa ses iki kez çalmaz.

## Çift ezan koruması

`prayerKey = "$dateIso:${type.name}"`. Aynı anahtar için servis çalıyor veya kuyruk doluysa yeni istek yok sayılır ve günlüğe yazılır. Ayrıca `PrayerAlarmReceiver` geçmişte `PLAYING` kaydı varsa tam ezanı kapatır — iki bağımsız katman.

## Ses odağı

`AUDIOFOCUS_GAIN_TRANSIENT`, `USAGE_MEDIA` / `CONTENT_TYPE_SPEECH`:

- `LOSS_TRANSIENT` / `CAN_DUCK` → duraklat, `resumeAfterFocusGain = true`.
- `GAIN` → devam et.
- `LOSS` → kalıcı kayıp, oynatmayı durdur ve temizle.

Odak reddedilirse oynatma iptal edilir ve görsel bildirim kalır (kullanıcıya karşı ses çalınmaz).

## Arka plan dayanıklılığı

- `PARTIAL_WAKE_LOCK` (etiket `BalkanCami:adhan`, en fazla 6 dakika) yalnızca oynatma süresince tutulur ve her yolda bırakılır.
- `setHandleAudioBecomingNoisy(true)`: kulaklık çıkarılınca durur.
- Hata (`PlaybackException`) alınırsa kuyruktaki sonraki öğeye geçilir; tam ezan okunamazsa bile süreç kilitlenmez.

## Bildirim

`adhan_playback` kanalı, `IMPORTANCE_LOW`, ses yok. İçerik: "Ezan okunuyor" / önizleme başlığı, alt metin (vakit adı), `ic_stop` aksiyonu ile **Ezanı Durdur**, dokununca uygulamayı açar. `ongoing`, `onlyAlertOnce`, `setSilent(true)`, `FOREGROUND_SERVICE_IMMEDIATE`.

## Arayüz durumu

`AdhanPlaybackStateHolder` üzerinden `PlaybackState`: `Idle`, `Preparing(label)`, `Playing(label, positionMs, durationMs, isFullAdhan)`, `Paused(label, positionMs)`, `Stopping`, `Completed(label)`, `Error(message)`. İlerleme 500 ms'de bir güncellenir; ses ayarları ekranındaki önizleme ilerlemesi buradan beslenir.

## Temizlik garantileri

`stopPlaybackInternal()`: ilerleme işini iptal eder, kuyruğu boşaltır, oynatıcıyı `stop()` + `release()` eder, ses odağını ve wake lock'ı bırakır. `stopAndCleanup()`: `stopForeground(STOP_FOREGROUND_REMOVE)` + `stopSelf()`, sonuç teşhis kaydına yazılır (`COMPLETED` / `STOPPED`). `onDestroy` tekrar temizliği güvenli kılar (`cleanedUp` bayrağı).

## Test edilmeyenler

Gerçek cihazda ses çıkışı, Bluetooth/Auto geçişi, Doze sırasında ezan, kulaklık çıkarma ve üretici arka plan kısıtlamaları **test edilmedi** — `DEVICE TEST REQUIRED`. Birim testleri yalnızca kuyruk/tercih kurallarını (saf mantık) kapsar; medya çalma Android çalışma zamanına bağlıdır.

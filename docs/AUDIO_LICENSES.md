# Ezan Sesleri — Lisans Durumu

> **Durum: EXTERNAL RESOURCE REQUIRED / DOĞRULANMADI**
> Bu dosyadaki lisans bilgisi **uydurulmamıştır**. İki ses dosyası için de yazılı izin veya lisans belgesi bu projede **yoktur**. Yayına almadan önce cami yönetiminden yazılı onay alınmalı ve bu belge gerçek belgeyle güncellenmelidir.

## Dosyalar

| Dosya | Boyut | Süre (yaklaşık) | Biçim (doğrulandı) | Rol |
|---|---|---|---|---|
| `azan1.ogg` | 492.079 B | 20,20 sn | OGG Vorbis, 44,1 kHz stereo, ~192 kbps | Kısa ezan bildirim sesi |
| `azan2.ogg` | 2.018.966 B | 179,36 sn (2:59) | OGG Vorbis, 44,1 kHz stereo, ~96 kbps | Tam ezan |

Biçim bilgisi dosyaların Vorbis tanımlama başlığından okunarak doğrulandı (codec, örnekleme hızı, kanal sayısı). Süreler `AdhanPlaybackService` içindeki beklenen sürelerle uyumludur.

Dosyalar kullanıcı tarafından sağlanmıştır ve **orijinal hâliyle**, yeniden kodlanmadan `app/src/main/res/raw/` altına yerleştirilmiştir. Kök dizinde kopya tutulmaz. GitHub paketinden bu iki dosya hakları doğrulanana kadar çıkarılmıştır; yerel derleme paketinde orijinal sesler korunur.

## Bilinenler

- Kaynak: kullanıcı tarafından teslim edildi (cami ile ilişkili olduğu beyan edildi).
- Sanatçı, kayıt yeri, kayıt tarihi ve hak sahibi bilgisi **bilinmiyor**.
- Dosyalarda gömülü metadata (telif alanı) doğrulanmadı.
- Ticari müzik kütüphanesi, internet kaynağı veya üçüncü taraf telifli yayın olup olmadığı **doğrulanmadı**.

## Yayın öncesi zorunlu adımlar

1. Cami yönetiminden (Samed Ali / yetkili kurul) şu kapsamı içeren **yazılı izin** alın:
   - kaydın uygulamada ve APK içinde dağıtılması,
   - Google Play dahil dijital mağazalarda ücretsiz dağıtım,
   - ticari olmayan kullanım.
2. İzin belgesini `docs/licenses/` altına ekle (veya belge numarasını bu dosyaya yaz) ve bu dosyayı güncelle.
3. Kaydın başka bir yerde telifli olmadığını teyit et; gerekirse kaydı camiye ait özgün bir kayıtla değiştir.
4. Onay alınana kadar mağaza yayını **yapılmamalıdır**.

## Uygulama içi gösterim

Sürüm 1.1.0 ile ayrı ses lisansı ekranı ve menü girişi kullanıcı arayüzünden kaldırıldı. Bu belge, zorunlu telif/lisans kaydı olarak dağıtım belgeleriyle birlikte korunur; uygulama hiçbir yerde doğrulanmamış bir lisans iddia etmez.

## Teknik not

Ses dosyaları hiçbir ağ isteğiyle indirilmez, dönüştürülmez veya dışa aktarılmaz; yalnızca APK içinden okunur. Kullanıcıya ait herhangi bir ses dosyası yüklenmez.

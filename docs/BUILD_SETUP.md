# Yerel derleme — Balkan Cami v1.3.3

## Gereksinimler
- Android Studio, Gradle JDK 17, Android SDK Platform 36 ve uyumlu SDK Build Tools.
- Gradle Wrapper 8.14.3 ve ilk bağımlılık indirmesi için internet bağlantısı.
- Python 3 (isteğe bağlı ön kontrol) ve backend için Node.js 22.13+ veya 24 LTS / npm.

## Yerel kaynaklar
GitHub paketinde Firebase istemci yapılandırması ve dağıtım hakkı doğrulanmamış iki ses yoktur. Firebase Console üzerinden her iki Android paketini içeren `google-services.json` dosyasını indirin; orijinal ses kayıtlarını kullanım hakkınız varsa yerel olarak ekleyin. Dosyalar `.gitignore` ile Git dışında kalır. Sahte yapılandırma veya sahte ses dosyası kullanılmaz.

Yerel gerekli yollar:
```
app/google-services.json
app/src/main/res/raw/azan1.ogg
app/src/main/res/raw/azan2.ogg
```

Android Studio → Open ile `settings.gradle.kts` bulunan proje kökünü açın. SDK yolunu IDE'nin üretmesine izin verin. Gradle JDK olarak 17 seçin. Ardından Sync Project with Gradle Files.

Windows PowerShell (proje kökünde):
```powershell
py -3 tools/check_local_build.py
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```
Her komutun başarılı çıkış durumunu doğrulayın. APK: `app/build/outputs/apk/debug/app-debug.apk`.
Emülatör/cihaz bağlıysa: `.\gradlew.bat :app:connectedDebugAndroidTest`.
Release için mevcut imzalama anahtarınızı kullanın; örnek dosyadan yerel `keystore.properties` oluşturun. Mevcut yayın imzasını değiştirmeyin. İmza yoksa unsigned release dağıtmayın.

Linux/macOS: `chmod +x gradlew`, `python3 tools/check_local_build.py`, `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

Backend (ayrı terminal):
```powershell
cd balkan-cami-backend
npm ci
npm run typecheck
npm test
npm run dry-run
npm audit
```
Bu komutlar sunucuya yayın yapmaz; `npm run deploy` ve uzak migration yalnızca yetkili geliştirici tarafından ayrıca çalıştırılmalıdır. Üretim sırlarını terminal komutuna veya Git'e yazmayın. Mevcut Worker/D1 korunur.

Gradle Wrapper JAR önceki resmi 8.11–8.12.1 sürümlerinde kullanılan SHA-256 ile eşleşiyor; dağıtım URL'si ve checksum 8.14.3 için doğru. İlk güvenilir Gradle çalışmasından sonra istenirse `gradlew wrapper --gradle-version 8.14.3` komutunu iki kez çalıştırarak wrapper bileşenleri güncellenebilir. Yeni hash değerini resmi listeden kontrol edin: https://gradle.org/release-checksums/.

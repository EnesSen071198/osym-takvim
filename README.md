# ÖSYM Takvim

ÖSYM sınavlarının sınav, başvuru (normal ve geç) ve sonuç tarihlerini gösteren Android uygulaması. Ana ekran widget'ı ve bildirimler içerir.

## Özellikler
- **Liste:** Yaklaşan / Başvurusu açık / Takip ettiklerim / Tümü filtreleri. Her kartta durum (ör. "Başvuru açık") ve sıradaki olaya kalan gün.
- **Takip (★):** İlk açılışta KPSS ve YDS/e-YDS sınavları otomatik takibe alınır.
- **Widget:** Takip edilen sınavlardan sıradaki olayı en yakın 3 tanesi ve kalan gün.
- **Bildirim (her sabah ~09:00):** Başvuru başladı, başvuruya 2 gün kaldı, başvuru son gün, geç başvuru son gün, sınav yarın, sonuç günü.

## Veri
`app/src/main/assets/osym-takvim.json` (2027 takvimi). Haber sitelerinden derlendi; resmi ÖSYM PDF'i ile karşılaştırılmalı. Yeni yıl için bu dosyayı güncelleyip yeni sürüm çıkarmak yeterli. `core` testleri dosyanın tutarlılığını (başvuru < sınav < sonuç) kontrol eder.

## Telefona kurulum
1. GitHub'da **Actions** sekmesinde son başarılı "Android" çalışmasını aç.
2. **Artifacts** altından `osym-takvim-debug-apk` dosyasını indir, zip'ten çıkar.
3. APK'yı telefona at, "Bilinmeyen kaynaklardan yükleme" iznini ver ve kur.
4. Ana ekrana uzun bas → Widget'lar → **ÖSYM Takvim / Sınav sayacı**.

## Geliştirme
- Kotlin, Jetpack Compose (Material 3), Glance (widget), WorkManager.
- `core`: Android'den bağımsız veri modeli ve tarih mantığı (`./gradlew :core:test`).
- `app`: arayüz, widget ve bildirimler (`./gradlew :app:assembleDebug`).

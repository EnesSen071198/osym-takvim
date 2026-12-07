# Odak: Sınav Takvimi & Koç

Merkezi sınavların (KPSS, YKS, ALES, YDS vb.) sınav, başvuru (normal ve geç) ve sonuç tarihlerini gösteren Android uygulaması. Ana ekran widget'ı ve bildirimler içerir.

## Özellikler
- **Ana ekran:** Takip ettiğin en yakın olay için büyük geri sayım kartı, arama, filtreler (Yaklaşan / Başvurusu açık / Takip ettiklerim / Tümü), ay başlıklarıyla gruplu liste.
- **Sınav kartı:** Tarih rozeti, renkli durum etiketi, Başvuru → Sınav → Sonuç çizelgesi. Dokununca açılır: tüm tarihler, **Başvuru sayfası**, **Resmi sayfa** ve **Takvime ekle** butonları.
- **Takip (★):** İlk açılışta KPSS ve YDS/e-YDS sınavları otomatik takibe alınır.
- **Widget'lar (3 çeşit, boyutlandırılabilir):** Yaklaşan sınavlar, Sınav geri sayımı (büyük sayaç), Başvurusu açık sınavlar.
- **Widget'ta sınav seçimi:** Widget eklerken hangi sınav(lar)ın gösterileceği seçilir (geri sayımda tek, listede çoklu). Android 12+ cihazlarda widget'a uzun basıp "Ayarla" ile sonradan değiştirilebilir. "Otomatik" seçilirse ★ takip edilenler gösterilir.
- **Hedef sekmesi:** Tek bir hedef sınav seç; büyük geri sayım, çalışma sayacı (başlat/durdur, +15/30/60 dk), haftalık hedef ve ilerleme çubuğu, son 7 gün grafiği, seri (🔥) sayacı.
- **Kilit ekranı:** İsteğe bağlı, sessiz ve sabit "X gün kaldı" bildirimi (hedef sınav ya da en yakın takip edilen).
- **Puan sekmesi:** YDS/e-YDS/YÖKDİL puanı (kesin, doğru × 1,25) ve seviye; KPSS P3 için netten yaklaşık puan aralığı.
- **Sınav günü listesi:** Kimlik, giriş belgesi, bina bilgisi vb. işaretlenebilir liste (sınav başına kaydedilir).
- **Geçmiş yıllar:** Bazı sınavlarda önceki yılların başvuru/katılım sayıları.
- **Bildirim (her sabah ~09:00):** Başvuru başladı, başvuruya 2 gün kaldı, başvuru son gün, geç başvuru son gün, sınav yarın, sonuç günü.

## Veri
`app/src/main/assets/sinav-takvimi.json` (2027 takvimi). Haber sitelerinden derlendi; resmi sınav takvimi PDF'i ile karşılaştırılmalı. Yeni yıl için bu dosyayı güncelleyip yeni sürüm çıkarmak yeterli. `core` testleri dosyanın tutarlılığını (başvuru < sınav < sonuç) kontrol eder.

## Telefona kurulum
1. GitHub'da **Actions** sekmesinde son başarılı "Android" çalışmasını aç.
2. **Artifacts** altından `sinav-takip-debug-apk` dosyasını indir, zip'ten çıkar.
3. APK'yı telefona at, "Bilinmeyen kaynaklardan yükleme" iznini ver ve kur.
4. Ana ekrana uzun bas → Widget'lar → **Odak** altından istediğin widget'ı seç.

## Geliştirme
- Kotlin, Jetpack Compose (Material 3), Glance (widget), WorkManager.
- `core`: Android'den bağımsız veri modeli ve tarih mantığı (`./gradlew :core:test`).
- `app`: arayüz, widget ve bildirimler (`./gradlew :app:assembleDebug`).

> Bu uygulama bağımsızdır; hiçbir kamu kurumunun resmi uygulaması değildir.

# Sınav Takip: Google Play'e yükleme rehberi

Bu rehber, uygulamayı **kişisel geliştirici hesabıyla** Google Play'e yüklemek için gereken her şeyi sırasıyla anlatır. Kurallar Aralık 2026 itibarıyla doğrulandı.

---

## 0. Hazırlanacaklar (kontrol listesi)

| # | Ne | Durum | Nerede |
|---|---|---|---|
| 1 | İmzalı uygulama paketi (`.aab`) | Hazır | `sinav-takip-1.0.0.aab` (proje dosyalarında) |
| 2 | Uygulama ikonu 512×512, 32-bit PNG | Hazır | `store/icon-512.png` |
| 3 | Öne çıkan görsel 1024×500 | Hazır | `store/feature-graphic-1024x500.png` |
| 4 | Telefon ekran görüntüleri (en az 2, en fazla 8) | **Senden** | Listesi `store/magaza-metinleri.md` içinde |
| 5 | Uygulama adı, kısa ve tam açıklama | Hazır | `store/magaza-metinleri.md` |
| 6 | Gizlilik politikası **web adresi** | Metin hazır, **yayınlamak senden** | `docs/gizlilik-politikasi.html` (bkz. Bölüm 2) |
| 7 | Herkese açık destek e-postası | **Senden** | Ayrı bir Gmail açman önerilir |
| 8 | En az **12 test kullanıcısının** Gmail adresi | **Senden** | Bölüm 6 |
| 9 | Yükleme anahtarı (`upload.jks`) ve şifreleri | Güvenli yerde sakla | Asla repoya koyma |

> İpucu: Ekran görüntülerini uygulamaya örnek veriler girmiş hâldeyken al: birkaç sınavı ★ ile takip et, bir hedef seç, sayaçla birkaç dakika kaydet.

---

## 1. Geliştirici hesabı
1. https://play.google.com/console adresine git, **Kişisel (Personal)** hesap türünü seç.
2. 25 USD tek seferlik kayıt ücretini öde.
3. Kimlik doğrulaması yap (T.C. kimlik kartı veya pasaport) ve telefon numaranı doğrula.
4. Google bir Android cihaz doğrulaması da isteyebilir: telefonuna **Play Console** uygulamasını kurup aynı hesapla giriş yap.

⚠️ Hesaptaki geliştirici adı mağazada görünür. Resmi bir kurumu çağrıştıran bir ad kullanma.

---

## 2. Gizlilik politikasını yayınla (zorunlu)
Play, uygulamanın gizlilik politikasının **herkese açık bir web adresinde** olmasını ister. Repo özel olduğu için GitHub Pages ücretsiz planda çalışmaz. En kolay yol:

1. https://sites.google.com > **Boş site** oluştur.
2. Başlık: `Sınav Takip – Gizlilik Politikası`.
3. `docs/gizlilik-politikasi.html` içindeki metni kopyala ve yapıştır. `ILETISIM_EPOSTASI` yazan yere destek e-postanı yaz.
4. Sağ üstten **Yayınla**'ya bas, adres seç (ör. `sites.google.com/view/sinavtakip-gizlilik`).
5. Bu adresi bir kenara yaz, Bölüm 4'te gerekecek.

---

## 3. Uygulamayı oluştur
Play Console > **Uygulama oluştur (Create app)**:
- Uygulama adı: `Sınav Takip - Sınav Takvimi`
- Varsayılan dil: **Türkçe – tr-TR**
- Uygulama mı oyun mu: **Uygulama**
- Ücretsiz mi ücretli mi: **Ücretsiz**. Bu seçim sonradan ücretliye çevrilemez.
- Beyanları onayla.

---

## 4. "Uygulamanızı ayarlayın" görevleri (Dashboard > App content)

| Bölüm | Cevap |
|---|---|
| **Gizlilik politikası** | Bölüm 2'deki web adresi |
| **Uygulama erişimi** | Tüm işlevler özel erişim olmadan kullanılabilir |
| **Reklamlar** | Hayır, uygulama reklam içermiyor |
| **İçerik derecelendirmesi** | Anketi doldur. Kategori: **Diğer tüm uygulama türleri**. Şiddet, cinsellik, kumar, kullanıcı etkileşimi ve konum paylaşımı sorularının hepsine **Hayır**. Beklenen sonuç: 3+ / Herkes |
| **Hedef kitle** | **18 yaş ve üzeri** (önerilen). "Uygulama çocuklara hitap ediyor mu?" sorusuna **Hayır** |
| **Haber uygulaması** | Hayır |
| **Veri güvenliği** | "Uygulamanız gerekli kullanıcı veri türlerini topluyor veya paylaşıyor mu?" > **Hayır**. Uygulama internet izni istemiyor, veriler yalnızca cihazda kalıyor |
| **Reklam kimliği (Advertising ID)** | Hayır, kullanılmıyor |
| **Devlet uygulamaları** | **Hayır**. Bu resmi bir devlet uygulaması değil |
| **Finansal özellikler / Sağlık** | Hiçbiri |

⚠️ **Resmi kurum bilgisi kuralı:** Google, bir devlet kurumunun bilgisini sunan ama o kurumla bağlantısı olmayan uygulamalardan iki şey istiyor. Kaynak bilgisi açıklamada kolayca görünmeli. Ayrıca açıklamada uygulamanın o kurumu temsil etmediği açıkça yazmalı. `magaza-metinleri.md` içindeki tam açıklamanın sonundaki **BİLGİLENDİRME** bölümü bu iki şartı karşılıyor, **o kısmı silme**. Uygulama adında, ikonunda ve görsellerde kurum adı veya logosu yok. Böyle kalması gerekiyor, yoksa uygulama "taklit" gerekçesiyle reddedilebilir.

---

## 5. Mağaza girişi (Grow > Store presence > Main store listing)
1. `store/magaza-metinleri.md` içindeki adı, kısa açıklamayı ve tam açıklamayı yapıştır.
2. Uygulama simgesi: `store/icon-512.png`
3. Öne çıkan görsel: `store/feature-graphic-1024x500.png`
4. Telefon ekran görüntüleri: en az 2 tane (4–6 önerilir).
5. Tablet görselleri zorunlu değil.
6. Store settings: kategori **Eğitim**, iletişim e-postası.

---

## 6. Kapalı test (yeni kişisel hesaplarda zorunlu)
13 Kasım 2023'ten sonra açılan kişisel hesaplarda, uygulamayı mağazada herkese açmadan önce şunlar gerekiyor: **en az 12 test kullanıcısı, 14 gün kesintisiz** kapalı testte kalmalı ve uygulamayı gerçekten kullanmalı.

1. **Test > Kapalı test (Closed testing)** > bir parça (track) oluştur (ör. "Alfa").
2. **Test kullanıcıları:** E-posta listesi oluştur ve en az 12 Gmail adresi ekle. İşi sağlama almak için 15–20 kişi ekle.
3. **Yeni sürüm oluştur:**
   - İlk yüklemede **Play Uygulama İmzalama (Play App Signing)** teklifini kabul et. Google uygulamanın son imzasını kendi saklar, sen yalnızca yükleme anahtarını kullanırsın.
   - `app-release.aab` dosyasını yükle.
   - Sürüm notu: `İlk sürüm: Sınav ve başvuru tarihleri, widget'lar, hatırlatmalar.`
4. **İncelemeye gönder.** İlk inceleme birkaç gün sürebilir.
5. Onaylanınca **katılım bağlantısını (opt-in link)** test kullanıcılarına gönder. Her biri bağlantıdan "Test kullanıcısı ol" diyip uygulamayı Play'den indirmeli.
6. 14 gün boyunca test kullanıcıları uygulamayı arada bir açsın. Kapalı test parçasını **duraklatma**, duraklatırsan 14 günlük süre sıfırlanır.

> İpucu: Kendin hemen denemek istersen önce **Dahili test (Internal testing)** parçasına yükle. İnceleme beklemez, 100 kişiye kadar ekleyebilirsin. Ancak 14 günlük şarta **sayılmaz**.

---

## 7. Üretime (herkese açık) geçiş
1. 14 gün dolunca Dashboard'da **Üretime erişim başvurusu (Apply for production)** açılır.
2. Testin nasıl geçtiği, kimlerin test ettiği ve geri bildirimlere göre ne değiştirdiğin hakkında kısa sorular soruluyor. Dürüst ve somut cevap ver (ör. "12 arkadaşım 14 gün kullandı, widget seçimi geri bildirimle eklendi").
3. Onay gelince **Üretim (Production)** > yeni sürüm > aynı AAB'yi (ya da daha yenisini) yükle > Türkiye veya tüm ülkeler > incelemeye gönder.

---

## 8. Yeni sürüm çıkarmak (ileride)
1. Kodu güncelle ve main dalına birleştir.
2. İlk seferde `ANAHTAR-BILGILERI.txt` içindeki 4 değeri GitHub'da **Settings > Secrets and variables > Actions** altına ekle.
3. GitHub > **Actions > Android > Run workflow**. `versionCode` her çalıştırmada otomatik artar.
4. `sinav-takip-release-aab` dosyasını indir, Play Console'da yeni sürüm olarak yükle.

---

## Teknik bilgiler (Play Console sorarsa)
- Paket adı (applicationId): `io.github.enessen071198.sinavtakip`. İlk yüklemeden sonra **değiştirilemez**.
- Hedef API: 36 (Android 16), en düşük: 26 (Android 8.0)
- İzinler: yalnızca `POST_NOTIFICATIONS` (bildirim). İnternet, konum, kamera veya rehber izni yok.
- Arka plan işi: WorkManager ile günde bir kontrol. Ön plan servisi ve tam zamanlı alarm yok.

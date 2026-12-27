# Gizlilik Politikası — GlossMark

**Yürürlük Tarihi:** 27 Aralık 2026  
**Geliştirici / Veri Sorumlusu:** Northfield Software LTD (Maani Singh)  
**Adres:** 89 Queens Head Road, Birmingham, Birleşik Krallık  
**Destek ve Gizlilik İletişimi:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**Barındırılan Politika URL\'si:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Yerel Öncelikli Garaj Mimarisi
GlossMark, detaylandırma kabinleri ve mobil minibüsler içinde %100 çevrimdışı çalışacak şekilde tasarlanmıştır. Araç turları, 16 bölgeli boya kalınlığı mikrometre okumaları, kusur iğne günlükleri, atölye saatlik ücretleri, seramik kaplama SKU marjları ve müşteri imza çizgileri, cihazınızda şifrelenmiş bir Android uygulama özel SQLite veritabanında (Room) ve Jetpack DataStore tercihlerinde yerel olarak saklanır. Hesap kaydı gerektirmiyoruz, reklam SDK\'ları gömüyoruz ve davranışsal izleme çalıştırmıyoruz.

## 2. İsteğe bağlı Bulut Senkronizasyonu ve Kimlik Doğrulama
Stüdyo Ayarları ekranında Google Credential Manager aracılığıyla oturum açmayı isteğe bağlı olarak seçerseniz:
- Kimlik doğrulama, Google Kimlik Hizmetleri ve kiracı izoleli Firebase Kimlik Doğrulaması (`gloss-mark-83way`) aracılığıyla işlenir.
- Araç turlarınız ve stüdyo ücreti ayarlarınız, katı bir şekilde kiracı kilitli Firestore Güvenlik Kuralları ile korunan, adlı Cloud Firestore veritabanımızda (`gloss-mark`) kimliği doğrulanmış kullanıcı ad alanınız (`/users/{uid}/...`) altında kesinlikle senkronize edilir.
- Tam çevrimdışı yerel işlevselliği korurken istediğiniz zaman oturumu kapatabilir veya senkronizasyonu hemen durdurabilirsiniz.

## 3. Fotoğraflar, Kamera ve Yapay Zeka Kusur Analizi
- **CameraX Girdap Bulucu El Feneri:** Kamera izni, uygulama özel önbellek depolama alanı (`FileProvider`) içinde bir tur fotoğrafı çekmek için isteğe bağlı el feneri inceleme kamerasını açarsanız yalnızca istenir.
- **Sistem Fotoğraf Seçici:** Mevcut tur fotoğraflarını seçerken GlossMark, gizliliği koruyan Android Fotoğraf Seçici\'yi (`PickMultipleVisualMedia`) kullanır ve hiçbir zaman geniş galeri depolama izinleri (`READ_MEDIA_IMAGES`) istemez.
- **Gemini 2.5 Flash Kusur Analizörü:** Yalnızca **Paneli Analiz Et ve Aşamayı Tahmin Et** düğmesine bastığınızda açıkça gönderdiğiniz en fazla 4 panel fotoğrafı, yapılandırılmış JSON kusur etiketleri, düzeltme aşaması tahminleri ve müşteri bakım notları oluşturmak için Firebase AI Logic\'e (`gemini-2.5-flash`) güvenli bir şekilde iletilir. Çevrimdışıyken GlossMark, cihaz üzerindeki deterministik tahmincisini kullanır.

## 4. Ödemeler ve Google Play Faturalandırma
İsteğe bağlı Pro abonelikleri (`glossmark_pro_monthly`, `glossmark_pro_yearly`) ve ömür boyu kilitsizler (`glossmark_pro_lifetime`) yalnızca Google Play Billing Library v8 tarafından işlenir. Northfield Software LTD, kredi kartı veya ödeme aracı detaylarınızı asla almaz veya saklamaz.

## 5. Dışa Aktarımlar ve Veri Kontrolü
CSV inceleme raporları, düz metin teklifleri, JSON yedeklemeleri ve markalı PDF sertifikaları cihazınızda yerel olarak oluşturulur ve yalnızca Android\'in sistem paylaşım sayfasını veya Depolama Erişim Çerçevesi\'ni (`CreateDocument`) başlattığınızda paylaşılır. CSV çıktıları, e-tabloları korumak için RFC-4180 formül enjeksiyon kaçışını (`=`, `+`, `-`, `@`) uygular.

## 6. Çocukların Gizliliği ve İletişim
GlossMark, 13 yaşın altındaki çocukları hedef almayan ticari bir B2B otomotiv detaylandırma aracıdır. Veri silme talepleri veya gizlilik soruları için `maanindersinghsidhu@gmail.com` adresine e-posta gönderin.

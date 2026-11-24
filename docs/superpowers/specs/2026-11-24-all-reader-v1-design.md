# All Reader 1.0: her dosyayı açan, tam özellikli, çevrimdışı okuyucu

Tarih: 2026-11-24. Durum: yazar (Erol Çelik) yönteme karar verme yetkisini devretti; yaklaşım ve
kapsam aşağıdaki gibi seçildi. Bu belge birkaç bağımsız alt sistemi kapsar; her aşama kendi planıyla
ve kendi commit'leriyle ilerler.

## Amaç ve neden

Telefona bir dosya indirdiğinde, onu açıp üzerinde işlem yapmak için başka bir uygulamaya gitmen
gerekmesin. Piyasadaki "tüm belgeleri okuyan" uygulamaların (ReadEra, Librera, Moon+ Reader, Xodo,
Google Play Kitaplar) yaptığı her şeyi, ücretsiz, reklamsız ve gizli (ağ izni yok) yapan bir
uygulama. Şu an v0.1.0: 5.500 satır, 3 commit, PDF/CBZ/görsel/TXT/MD/DOCX/XLSX/PPTX okuyor ve
düzenli bir mimarisi var, ama özellikleri rakiplerin gerisinde ve "e-kitap" diyip EPUB açmıyor.

Başarı: yaygın bir dosyayı indirip "Birlikte aç" dediğinde açılır; okurken seçip kopyalayabilir,
vurgulayabilir, not alabilir, içindekiler listesine gidebilir, sesli dinleyebilir; PDF'e not çizebilir,
form doldurabilir, imzalayabilir, birleştirip bölebilir; kütüphanede etiketle, filtrele, ilerlemeni gör.
Hepsi internet izni olmadan.

## Hedef ve hedef olmayanlar

Hedefler
- Biçim kapsamı: PDF, EPUB, MOBI/AZW, FB2, XPS, CBZ, görseller, SVG, TXT, MD, HTML, RTF, CSV/TSV,
  DOCX/XLSX/PPTX, ODT/ODS/ODP.
- "Birlikte aç", "Paylaş" (SEND), indirilenler ve herhangi bir `content://` kaynağından doğrudan açma.
- Okuma derinliği: metin seçme/kopyalama/paylaşma, içindekiler, vurgu ve not, sesli okuma,
  okuma ayarları (yazı tipi, boyut, aralık, kenar boşluğu, tema, parlaklık), sayfa çevirme biçimleri.
- PDF araçları: anotasyon, form doldurma, imza, sayfa birleştirme/bölme/döndürme/silme/sıralama,
  görselden PDF, PDF'den görsel, yazdırma, parola ekleme/kaldırma.
- Kütüphane: favori, etiket/koleksiyon, okuma durumu ve ilerleme, sıralama, çoklu seçim, yedekleme.
- İngilizce ve Türkçe arayüz, erişilebilirlik, tablet düzeni, sağlam hata mesajları.

Hedef olmayanlar
- Bulut senkronu, hesap, çevrimiçi sözlük, reklam, istatistik gönderimi: hiçbiri. `INTERNET` izni olmayacak.
- DjVu, RAR tabanlı CBR, eski ikili `.doc/.xls/.ppt` ve OCR: ilk sürümde yok. Her biri için ayrı karar
  gerekir (APK boyutu, lisans, kalite); sonradan değerlendirilir.
- Mağaza yayını ve para kazanma.

Anti-hedefler (çalışsa bile başarısızlık sayılır)
- Ağ erişimi, geniş depolama izni (`MANAGE_EXTERNAL_STORAGE`) ya da izleme eklenmesi.
- Kullanıcının dosyasını sessizce değiştirmek. Her yazma (anotasyon, form, düzenleme) kullanıcı
  eylemidir, öncesinde yedek alınır.
- APK'nın onlarca MB şişmesi. Hedef: 30 MB altı (arm64).

## Kısıtlar (değişmez)

`CLAUDE.md`'deki değişmez kısıtlar geçerli: `INTERNET` izni yok (manifest'te silinir), WebView'de
JS ve ağ kapalı, dosya erişimi yalnızca Storage Access Framework, yalnızca `arm64-v8a`, MuPDF AGPL
(kaynak açık kalır), bağımlılık sürümleri yalnızca `libs.versions.toml`, Hilt yok, MuPDF tek iş
parçacığında (`mupdfDispatcher`). Gradle ilk derlemesi yavaş, `~/.gradle` önbelleğine dokunulmaz.

## Yaklaşımlar

1. **Mevcut iki motoru genişlet (seçilen).** MuPDF 1.28 EPUB, MOBI, FB2, XPS, SVG'yi zaten açar;
   anotasyon, form, metin seçimi, içindekiler ve sayfa işlemleri MuPDF'in kendi API'sinde var.
   Office ve diğer biçimler mevcut `HtmlConverter` yapısına yeni dönüştürücü olarak eklenir.
   Artı: küçük APK, ağsız, mevcut testler korunur. Eksi: eski ikili Office ve DjVu yok.
2. Hazır motorlar (Readium, PDFium, Apache POI). Artı: geniş kapsam. Eksi: APK çok büyür, üç
   motor ve lisans karışır, POI Android'de ağır. Reddedildi.
3. Sıfırdan yazım. Mevcut işi atar, kazancı yok. Reddedildi.

## Aşamalar (sırayla; her biri kendi planı)

1. **Biçimler ve dosya açma akışı.** MuPDF ile EPUB/MOBI/FB2/XPS/SVG (yeniden akışlı, yazı boyutu ve
   kenar boşluğuyla), HTML/RTF/CSV/ODT/ODS/ODP dönüştürücüleri, tüm biçimler için VIEW ve SEND
   süzgeçleri, bilinmeyen MIME'da içerik koklama, kütüphanesiz doğrudan açma ve son açılanlar.
2. **Okuma derinliği.** Metin seçme/kopyalama/paylaşma, içindekiler, sayfa-numarası atlama, vurgu ve
   not (sayfa motorunda MuPDF anotasyonları, akış motorunda sidecar kaydı), sesli okuma (sistem TTS,
   bildirimli denetim), okuma ayarları, çevirme biçimleri, parlaklık, ekranı açık tut.
3. **PDF araçları.** Anotasyon çizimi (kalem, işaretleyici, metin, şekil), form doldurma, imza,
   sayfa birleştirme/bölme/döndürme/silme/sıralama, görselden PDF, PDF'den görsel, yazdırma, parola.
4. **Kütüphane.** Favori, etiket, koleksiyon, okuma durumu, ilerleme, sıralama/filtre, çoklu seçim,
   içerikte arama (indeksli), yedekle/geri yükle (SAF üzerinden JSON).
5. **Cilalama.** İngilizce arayüz (string kaynakları), erişilebilirlik, tablet/katlanabilir düzen,
   büyük dosya performansı, çökme güvenliği, uygulama simgesi ve adı, README ve ekran görüntüleri.

## Ne zaman "bitti"

- Her aşama: birim testleri, `lintDebug` ve gerçek cihazda (Samsung A24) örnek dosyalarla elle doğrulama
  yeşil; manifest'te `INTERNET` olmadığı `aapt2 dump permissions` ile doğrulanır; APK ≤ 30 MB.
- Kişisel veri: test ve ekran görüntüsü için yalnızca üretilmiş örnek belgeler kullanılır.

## Builder'a bırakılanlar

- Her biçimin kesin MuPDF desteği ilk aşamanın başında küçük bir deneyle doğrulanır (gerçek örnek
  dosyalarla). Desteklenmeyen çıkarsa o biçim dönüştürücüye ya da kapsam dışına kaydırılır.
- Anotasyonların PDF'e yazılma şekli (yerinde kaydet / kopya kaydet) MuPDF API'sine göre seçilir;
  kural: önce yedek, sonra yazma, sonra doğrulama.
- Akış motorundaki (HTML) vurgu ve not saklaması için konum modeli (karakter aralığı ya da ilerleme
  oranı) 2. aşamada belirlenir.
- Ekran düzeni ve simgeler mevcut Material 3 diline uyar.

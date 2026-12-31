# Create: Copperlogic — Neler Yaptık?

Sürüm **1.0.4-B** · Minecraft 1.21.1 · NeoForge 21.1 · Create 6

Bu dosya modda bugün ne olduğunu, hangi sürümde neyin geldiğini ve **ekrana nasıl yazı (ASCII) yazdırılacağını** anlatır.
Üretimin ayrıntısı [PRODUCTION_CHAIN.md](PRODUCTION_CHAIN.md), sürümlerin tam listesi [CHANGELOG.md](../CHANGELOG.md) dosyasında.

---

## Bu mod neden var, kim yaptı?

Bu mod önce **kendimi eğitmek ve derslerimden geçmek için** yaptığım bir araç: mantık kapıları, bellek, işlemci, assembly ve elektrik konularını oyunun içinde kurarak öğreniyorum.

**Yapay zekâ ile yapıldı.** Kodun ve metinlerin büyük kısmı ile makine sesleri Claude ile üretildi. Eşya ikonlarının ve modellerin bir kısmını kendim yeniden çizdim; logo, blok ve pencere dokularının çoğu ve 1.0.2 ile gelen görsellerin büyük kısmı yapay zekâ destekli sürümlerden geliyor. 2.1.0 ve 2.2.0'da Gemini de çalıştı. Fikir, kararlar ve oyunda deneme bana ait. Ayrıntısı [README](../README.md) dosyasında.

## 1. Kısaca mod

Oyuncu Mühendis Masası'nda bir devre çizer, çalıştırıp dener, Create makineleriyle gerçek bir karta dönüştürür ve fabrikasına takar.
Dört zorluk basamağı var, hepsi aynı devre motorunda çalışır:

| Basamak | Ne yaparsın | Kime göre |
|---|---|---|
| 1. Kural kartı | Kelimelere tıklayıp cümle kurarsın: "depo %20'nin altına düşerse redstone ver" | Yeni başlayan |
| 2. Devre | Hazır parçaları kabloyla bağlarsın | Orta |
| 3. Wrench | İşlemciye kısa program yazarsın | Orta / ileri |
| 4. Kapılar | İşlemciyi NAND ve benzeri kapılardan kendin kurarsın | Uzman |

## 2. Modda neler var

### Devre motoru ve Mühendis Masası
- 1, 4 ve 8 bitlik sinyaller, iki bakır katmanı, canlı çalıştırma, adım adım ilerletme.
- Kapılar, bellek, sayaç, toplayıcı, zamanlayıcı, gösterge, redstone, sensör, ekran, klavye ve işlemci parçaları.
- Çizdiğin devreyi tek bir **çip** yapıp başka devrelerde kullanabilirsin.
- **Volt parçaları**: pil, toprak, direnç, potansiyometre, kondansatör, diyot, LED, NPN ve PNP transistör, ayrıca volt ile sayı arasında iki çevirici. Kapılarla aynı bakırı kullanırlar; üstüne gelince volt ve miliamper görünür.
- 41 hazır kart ve 8 hazır kural.

### Dünyadaki bloklar
| Blok | İşi |
|---|---|
| Devre Kartı | Duvara, yere veya tavana takılır; altı yüzünden redstone alır ve verir |
| Kart Kasası | 8 kartı aynı enerji ve kablo ağında çalıştırır |
| Şerit Kablo | Kart, kasa, ekran, klavye ve modülleri birbirine bağlar |
| Arayüz Modülü | Uzaktaki sandığı, tankı veya makineyi okur; redstone ve hız verir |
| Ekran | Yazı (32×12 harf) veya çizim (64×64 nokta) gösterir, 8×8 bloğa kadar birleşir |
| Klavye | Bastığın tuşları devreye gönderir |
| Atölye Dinamosu | Create dönüşünü FE enerjisine çevirir |

### Kart yapımı
Transfer Kağıdı'na bas → Hazne + Mekanik Pres ile bakıra geçir → Hazne + Mekanik Mikser ve asitle aşındır → del → Parça Seti tak → lehimle.
Create malzemesi kullanan tarifler yalnızca makineyle yapılır. Yere dökülen asit oyuncuya zarar verir ve blokları aşındırır; kullanılmış asit blokları daha hızlı aşındırır.

### Elektrik
- **Bakır Tel** ve **Elektrik Kordonu** blokların + ve − uçları arasına asılır. Volt, amper ve direnç gerçekten hesaplanır.
- Atölye Jeneratörü, Elektrik Motoru, Elektromıknatıs, Atölye Bataryası, Kontaktör, Elektrik Prizi, Atölye Ampulü ve Tel Bağlantı Ucu var.
- **Çıplak teller çarpar:** Bakır Tel ve Yüksek Gerilim Hattı 24 V'tan sonra dokunanı saniyede iki kez çarpar (48 V'ta yarım kalp, 4000 V'ta dört kalpten fazla). Tele bakıp **Kurutulmuş Su Yosunu** ile sağ tıklayınca tel kaplanır, biraz kalınlaşır ve güvenli olur; sonra boyayla renklendirilir. Kordon baştan güvenlidir. Sunucu ayarı: `bareWiresHurt`.
- **Kablo Makası**: tıklayınca bir teli, eğilerek tıklayınca bloktaki bütün telleri söker, Şerit Kabloyu da keser.
- Üç jeneratör var:

  | Jeneratör | Rotor | Çevresi | 128 RPM'de | Watt başına | Boşta (128 RPM) |
  |---|---|---|---|---|---|
  | Atölye | 1 blok | en fazla 4 Elektromıknatıs, isteğe bağlı | 32 - 126 V | 144 SU | 768 SU |
  | Endüstriyel | 1 blok | **8** Jeneratör Gövdesi, köşeler dahil | 256 V | 96 SU | 8.192 SU |
  | Santral | 3x3 blok | **16** Jeneratör Gövdesi, köşeler dahil | 1024 V | 72 SU | 32.768 SU |

- Büyük jeneratörlerde tek gövde bloğu eksikse elektrik üretilmez. Teller gövdeye bağlanır.
- **AC ve DC:** jeneratörlerin üçü de alternatif akım (AC) verir. Frekans hıza bağlıdır: Hz = RPM × 24 / 60, yani 125 RPM 50 Hz eder. Gözlük ve Multimetre "56.0 V AC, 51 Hz" ya da "48.0 V DC" yazar.

  | Yalnızca AC | Yalnızca DC | İkisi de |
  |---|---|---|
  | Transformatör | Atölye Bataryası, Elektrik Motoru | Ampul, Direnç, Elektromıknatıs, Elektrik Prizi, anahtarlar, Sigorta Kutusu |

- Sıra şudur: **jeneratör (AC) → Transformatör → Doğrultucu → batarya (DC)**. Atölye Jeneratörü'nün voltajı düşük olduğu için Transformatör'e gerek kalmaz.
- **Doğrultucu** dört diyot ve bir kondansatördür. Dalganın tepe voltajını verir: 40 V AC, 55 V DC olur. Girişte 1000 V AC'ye ve 19 A'ya kadar çalışır, daha yüksek voltajda yanar. Voltajı düşürmez, FE vermez.
- **Elektrik Prizi** AC'den de DC'den de FE yapar: en fazla 10 A, yani 300 V'ta tick başına 3.000 FE.
- **Gerçekten daha basit olan:** dalga tek tek hesaplanmaz, etkin değerler kullanılır; bütün jeneratörler aynı anda salınır; üç faz yoktur.
- **Transformatör** voltajı sarım sayılarının oranında düşürür veya yükseltir. Tıklayınca açılan pencerede her tarafa tekerlekle ya da kolu sürükleyerek 1-20 sarım verirsin (16:4, 20:3 gibi), iki tarafın voltajı ve akımı canlı görünür. Yalnızca AC ile çalışır; DC geçmez.
- **Yüksek Gerilim Hattı** ve **İzolatörü** 4000 V, 40 A ve tek seferde 64 blok taşır. Bakır Tel ve Kordon 300 V, 20 A ve 24 blokta kalır.
- **Direnç** bloğunun değeri gerçek renk şeritleriyle seçilir (1 Ω - 9,9 MΩ) ve üstünde yazar. 500 W ısıya dayanır.
- **Diyot** akımı tek yöne geçirir, **Zener Diyot** ters yönde seçilen voltajı (3 - 240 V) tutar. Dört diyot köprü olur, AC'yi DC yapar.
- **Kapasitör** (1 - 100 mF) dolar ve boşalır; şarjı dünya ile kaydedilir. 450 V'a dayanır. Diyotların arkasında dalganın tepe voltajına dolar; dört diyot ve bir kapasitör Doğrultucu ile aynı voltajı verir.
- **Reosta** sürgülü dirençtir (100 Ω, 1 kΩ, 10 kΩ). Elle, Arayüz Modülü'nün Reosta Çıkışı ile (0-255) veya yanındaki işlemcinin `pact` komutuyla ayarlanır.
- **Multimetre** iki uca dokununca voltajı, telin akımını ve kaybını, elektrik yokken direnci gösterir; bağlantı varsa öter.
- **Elektrik Anahtarı** elle, **Kontaktör** elle ve redstone ile açılıp kapanır. İkisi de korumaz.
- **Sigorta Kutusu** korur: eğilip tıklayınca voltaj ve akım sınırı seçilir; sınıra ulaşıldığı anda devreyi keser ve elle açılana kadar öyle kalır (başlangıçta 16 A, voltaj sınırı yok).
- **Aşırı voltaj:** batarya, motor, mıknatıs, priz, tel ve kordon 300 V'a dayanır. Üstünde kıvılcım, duman, sonra yangın; 900 V'tan sonra patlama. Sunucu ayarı `overvoltage` ile `NONE`, `FIRE` veya `EXPLOSION` seçilir.
- Elektrik üretmek ağır iştir: Dinamo da RPM başına **36 SU** ister.

- **Büyüyen bataryalar:** Atölye Bataryası (48 V, blok başına 250.000 FE) 1×1, 2×2 ve 2×2×2 olur. Endüstriyel Batarya (240 V, blok başına 1.000.000 FE) 3×3'e ve 8 kata kadar büyür. Tek sütun birleşmez. Kutuplar en üstte bir çift kalır.
- **Voltmetre ve Ampermetre:** Create'in göstergeleri gibi ibreli. Voltmetre paralel, Ampermetre seri bağlanır. Karşılaştırıcı ve Ekran Bağlantısı okur.
- **Elektrikli makineler:** şaft istemez, 40 V ve üstüyle (AC ya da DC) tam hızda çalışır, hız üstünden ayarlanır.

  | Makine | Aynı hızda | Stres (RPM başına) | 256 RPM'de |
  |---|---|---|---|
  | Elektrikli Mikser | 3 kat | 4³ = 64 sb | 512 W |
  | Elektrikli Testere | 3 kat | 4³ = 64 sb | 512 W |
  | Hidrolik Pres | tek basışta 10 eşya | 10 × 8 = 80 sb | 640 W |
  | Elektrikli Konuşlandırıcı | aynı | 4 sb | 32 W |

- **Sıvı Reçine:** ısıtılan Hazne'de 4 Reçine karıştırınca 1000 mB çıkar. Hidrolik Pres'in tarifinde kullanılır.

### Wrench ve işlemci
- 8 bitlik işlemci: 8 yazmaç, 256 bayt RAM, 2.048 komutluk yer.
- **Wrench**, modun kendi dili. Komutları her zaman İngilizcedir. Assembly sayfası, programın işlemcide neye dönüştüğünü gösterir.
- **Büyük programlar için:** `list` (değişen değerler), `table` (değişmeyen değerler, RAM harcamaz), `for i = 1 to 10`, `break`, değer alan ve `return` ile sonuç veren komutlar. Listeler ve değişkenler aynı 256 baytı paylaşır.
- **Dene sayfası:** programı devre kurmadan satır satır çalıştırır; değişkenleri, çıkışları ve ekranı gösterir.
- Program penceresinde seçme, kesme, geri alma (Ctrl+Z) ve yineleme (Ctrl+Y) var. Editördeki arama kutusu hazır kartları da bulur.

### Öğretme
- **Mühendis El Kitabı**: 22 bölüm, tıklanabilen canlı devreler, her parçayı ve her hazır kartı anlatan katalog. 87 parçanın her birinin yanında "Dene" adımı ve küçük bir canlı devre var.
- Eşyanın üstünde **W** ile kısa animasyonlar, editörde **F1** ile parçanın kitap sayfası.
- Mühendis Gözlüğü, bir kartın neden çalıştığını veya durduğunu söyler.
- Bütün metinler İngilizce ve Türkçe.

### Diğer modlar
FE kullanan modlarla (TFMG, Power Grid, New Age, Crafts & Additions, Mekanism...) enerji alışverişi, Create'in Redstone Bağlantısı ve Dönüş Hızı Denetleyicisi, isteğe bağlı CC: Tweaked desteği.

## 3. Sürüm sürüm

2.0.0 ile 2.15.0 arası geliştirme sürümleridir, hiçbiri yayınlanmadı. 1.0.0 onların hepsini içerir. Herkese açılan ilk sürüm 1.0.1.

| Sürüm | Gelenler |
|---|---|
| 2.0.0 | Mod baştan yazıldı: devre motoru, masa, çipler, işlemci, dünya blokları, kitap, Create ile üretim, asit, yeni ad (Logicworks) |
| 2.1.0 | Kural kartları, hazır kurallar, W animasyonları, kitabın sonundaki katalog |
| 2.2.0 | İlk elektrik ağı, işlemcinin güç komutları, kendi işlemcini kurmak için parçalar |
| 2.2.1 | Elektrik ağı ve editör hataları düzeltildi |
| 2.3.0 | Elektrik baştan yapıldı: asılı teller, + ve − uçlar, jeneratör, motor, elektromıknatıs, kontaktör, priz |
| 2.4.0 | Makinelerin yeni 3D modelleri, 32×32 çizimler; Başlangıç Kartı kaldırıldı |
| 2.5.0 | Wrench dili, program penceresi, Tank Programı ve Refleks Oyunu kartları |
| 2.5.1 | Türkçe baştan yazıldı, blok dokuları 16×16 oldu |
| 2.5.2 | Elektrik üretimi 3 kat ağırlaştı, Kablo Makası geldi |
| 2.5.3 | Kadranlar kart penceresinde azaltılabiliyor, sayıları okunuyor |
| 2.6.0 | 76 parçanın her biri için ders: kitapta canlı devre, örnek dünyada ders duvarı; kod temizliği, yapay zekâ açıklaması |
| 2.7.0 | Endüstriyel Jeneratör, Santral Jeneratörü, Jeneratör Gövdesi, Voltaj Düşürücü; aşırı voltajda yanma ve patlama |
| 2.8.0 | Multimetre, Direnç, Transformatör, Yüksek Gerilim Hattı ve İzolatörü, Elektrik Anahtarı; Kontaktör'de voltaj ve akım sınırı menüsü |
| 2.8.1 | Transformatör penceresi, tellerin çizimi düzeltildi |
| 2.9.0 | Kartlarda volt parçaları: pil, direnç, kondansatör, diyot, LED, transistör; terminaldeki yazı editörde okunuyor; yeni ad (Copperlogic) |
| 2.10.0 | Çıplak teller çarpar, Kurutulmuş Su Yosunu ile kaplanır ve boyanır; izolatörün havada duran uçları düzeldi |
| 2.11.0 | Wrench büyüdü: liste, tablo, `for`, `break`, `return`; satır satır deneme sayfası, geri alma, Şifreli Kapı kartı |
| 2.12.0 | Sigorta Kutusu; akım ve voltaj koruması Kontaktör'den ona taşındı |
| 2.13.0 | AC ve DC: jeneratörler AC verir, Transformatör yalnızca AC ile çalışır, Voltaj Düşürücü Doğrultucu oldu |
| 2.14.0 | Transformatör sarım sarım ayarlanır: her tarafa 1-20 sarım |
| 2.15.0 | Büyüyen bataryalar ve Endüstriyel Batarya, Voltmetre, Ampermetre, Elektrikli Mikser, Testere ve Konuşlandırıcı, Hidrolik Pres, Sıvı Reçine |
| **1.0.0** | İlk yayın sürümü (geliştirmedeki numarası 2.15.1). Batarya, gösterge ve elektrikli makinelerin modelleri Blockbench ile sıfırdan yapıldı; birleşen batarya tek makine gibi görünür. Motor, jeneratör ve elektrikli makinelere özel üretilmiş sesler; presin her vuruşunda çarpma sesi; elde tutulan, ibreli Multimetre ve eğilerek değişen modu; Arayüz Modülü sıfırdan; çiplerin bacakları ve yanları; bütün eşya çizimleri 32×32 ayrıntıyla yeniden; Ammeter adı Ampermeter oldu; eğitim dünyası tamamen İngilizce |
| **1.0.1** | Herkese açılan ilk sürüm. Oyunda 1.0.0 ile aynı; yeni başlık resmi, baştan yazılan README, ayrı Türkçe sayfa ve lisans dosyası geldi |
| **1.0.1.2** | Sekiz hata düzeltmesi; asılı kablolar yaklaşık 3 kat, büyük elektrik ağları yaklaşık 2 kat hızlı. |
| **1.0.1.3** | Ampul, direnç ve klavye duvara ve tavana takılıyor; bloklar Create'in Ayarlı Anahtar'ı ile dönüyor, Ctrl ile baktığın yöne konuyor. |
| **1.0.1.4** | El matkabı, havya ve düz ütü 3D; eşya ikonları 16x16; mod yalnızca Minecraft 1.21.1'i kabul ediyor. |
| **1.0.1.5** | Mod açıklaması ve README'deki katkı bilgisi değişti. |
| **1.0.1.6** | Katkı bilgisi düzeltildi: hangi görsellerin yapay zekâ destekli sürümlerden geldiği yazıyor. |
| **1.0.1.7** | Diyot, Zener Diyot, Kapasitör ve Reosta; reosta bilgisayardan kontrol edilir. Devre editöründe tasarım kaybettiren hatalar düzeltildi. |
| **1.0.1.8** | Yaratıcı Batarya ve yapı blokları; el kitabı gerçek bir kitap gibi, sonunda editörün bütün parçalarını anlatan Gelişmiş konusu var; devre editörü sadeleşti; Kablo Makası sağ tıkta açılıp kapanıyor; yeni ikonlar. |
| **1.0.2** | Şerit kabloyla konuşan kartlar, Wrench'te `go x, y, z`; kartlar tren ve zeplinlerde çalışıyor. 11 ham madde, Elektrikli Isıtıcı ve Öğütücü, iki yeni ampul, her ağaç için atölye ahşabı, yeni kaplamalar ve iki kapı. |
| **1.0.3-B** | Devre editöründe 130 canlı ders, sonunda Wrench dili; kablosuz parçalarda yazarak eşya arama; Gösterge, Hoparlör ve Tek Tuşlu Kumanda; Aeronautics için Araçlar sayfası ve algılayıcılar; yapı blokları ve kapı tarifleri; tasarımı dosyaya kaydetme; kitap resimleri düzeldi. |
| **1.0.3** | Yaratıcı Mühendis Masası; kartın kodunu ve ayarlarını yerinde değiştirme, Ekran'dan kod yazma; Hazır kartlarda Pong; klavyeye tıklayınca görüş ekranın karşısına geçer; çalışan kartın parçalarını ve kodunu tıklayarak okuma; Gösterge Paneli; Elektrik Motorunda hız ve yön ayarı; Tek Tuşlu Kumandada ayar menüsü; yeni ekran ve motor modelleri; derslerde adım adım ileri ve geri; yan yana birleşen kaplamalar. |
| **1.0.4-B** | Wrench'te `big` ile 65535'e kadar sayılar; `import` ve kendi kütüphanelerin; `rpm` ile GitHub'dan kütüphane indirme; kitapta kütüphane sayfası; Ctrl ile yönlü yerleştirme düzeldi. |

2.1.0 ile 2.2.0'ın bir bölümünü Gemini yazdı; sonra gözden geçirildi, 2.2.1 ve 2.3.0'da düzeltildi.

### Pencereler
Bütün pencereler aynı görünümü paylaşır: bakır başlık, dokulu gövde, altta onay düğmesi olan taş şerit ve yanda bloğun 3D hâli. Resimleri `design/aseprite/gui` klasöründeki Aseprite dosyalarıdır (PNG hâlleri `textures/gui/sprites` içindedir), pencere kodu `ValueScreen` ve `UiTheme` sınıflarındadır. Değerlerin üstünde fare tekerleği çalışır.

---

## 4. ASCII: ekrana nasıl yazı yazdırılır?

### ASCII nedir?
Devrede harf diye bir şey yoktur, yalnızca sayılar vardır. ASCII, hangi sayının hangi harf olduğunu söyleyen listedir. **65 = A**, 66 = B, 67 = C.

ASCII'yi mod kapılardan üretmez. Harflerin şekli **Yazı Ekranı** parçasının içinde hazırdır. Senin işin doğru sayıyı ekrana ulaştırmaktır:

```
sayıyı üret  ->  8 bitlik hatta koy  ->  ekranın D girişi
                                         WR girişini aç  ->  harf yazılır
```

| Kod | Harf | Kod | İşi |
|---|---|---|---|
| 48-57 | 0-9 | 8 | Son harfi siler |
| 65-90 | A-Z | 10 veya 13 | Alt satıra geçer |
| 97-122 | a-z | 12 | Ekranı temizler |
| 32 | boşluk | 0 | Hiçbir şey yazmaz |

Kolay hesap: küçük harf = büyük harf + 32. Rakamın kodu = rakam + 48.

### 8 bit nasıl harf olur?
Her bit bir sayıdır, açık olanları toplarsın:

| Bit | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|---|
| Değeri | 128 | 64 | 32 | 16 | 8 | 4 | 2 | 1 |
| **A** = 65 | 0 | **1** | 0 | 0 | 0 | 0 | 0 | **1** |
| **B** = 66 | 0 | **1** | 0 | 0 | 0 | 0 | **1** | 0 |
| **a** = 97 | 0 | **1** | **1** | 0 | 0 | 0 | 0 | **1** |

### Yol 1: Anahtarlarla tek harf (en temel)
Parçalar: 2 **Anahtar**, 1 **8 Bit Birleştirici**, 1 **Düğme**, 1 **Yazı Ekranı**.

1. Birinci anahtarı birleştiricinin `0`, ikincisini `6` girişine bağla.
2. Birleştiricinin `D` çıkışını ekranın `D` girişine bağla.
3. Düğmeyi ekranın `WR` girişine bağla.
4. İki anahtarı da aç (64 + 1 = 65) ve düğmeye bas. Ekranda **A** çıkar.

Sekiz girişe sekiz anahtar bağlarsan istediğin her harfi yazabilirsin.

### Yol 2: Klavyeyle (en kolay)
Klavye tuşun ASCII kodunu kendisi verir. Hazır kart: **Daktilo**.

| Klavye Girişi | Yazı Ekranı |
|---|---|
| `K` (tuşun kodu) | `D` |
| `STB` (tuşa basıldı) | `WR` |

`K` çıkışına bir **Hex Gösterge** de bağlarsan her tuşun kodunu görürsün. Gösterge onaltılık yazar: A için `41` görünür, bu 65 demektir.

### Yol 3: Bellekten kelime, işlemci olmadan
Parçalar: **Saat Üreteci**, **NOT Kapısı**, **8 Bit Sayaç**, **4 KB ROM**, **Yazı Ekranı**.

1. ROM'u seç, **ROM Düzenle...** düğmesine bas ve şunu yaz: `"HELLO" 0A`
2. Bağlantılar:

| Nereden | Nereye |
|---|---|
| Saat `CLK` | Ekran `WR` |
| Saat `CLK` | NOT `A` |
| NOT `Y` | Sayaç `CLK` |
| Sayaç `Q` | ROM `A` |
| ROM `Q` | Ekran `D` |

Saat açılınca harf yazılır, kapanınca sayaç sıradaki harfe geçer. NOT kapısı bu ikisinin aynı anda olmasını önler. Sayaç 255'ten sonra başa döndüğü için yazı bir süre sonra yeniden yazılır.

### Yol 4: Wrench ile
İşlemcinin `OUT2` çıkışını ekranın `D`, `STB` çıkışını `WR` girişine bağla. Hazır kart: **Merhaba Dünya**.

```
print "HELLO", line     # yazı, sonra alt satır
print 65                # sayı olarak: 65
print letter 65         # harf olarak: A
```

Bütün alfabe:

```
code = 65
while code <= 90
  print letter code
  code = code + 1
end
```

Bastığın tuşu ekrana yazmak için klavyenin `K` çıkışını `IN0`, `STB` çıkışını **8 Bit Birleştirici**'nin `0` girişinden geçirip `IN1` girişine bağla:

```
forever
  k = key
  if k > 0
    print letter k
    wait 1 tick
  end
end
```

`wait 1 tick` şart: tuş 1 tick boyunca açık kalır, işlemci bu sürede döngüyü birçok kez döner. Beklemezse aynı harfi defalarca yazar.

### Yol 5: Kendi işlemcinle
Kapılardan kurduğun işlemcide de kural aynıdır: kodu 8 bitlik hatta koy, ekranın `D` girişine ver, sonra `WR` girişini bir kez aç. Örnek için **8 Bitlik Bilgisayar** kartını masada aç; sonuçlarını Yazı Ekranı parçasına yazar.

### Editörde görmek için
Devreyi çalıştır ve fareyi **Yazı Ekranı** parçasının üstüne getir: yazdıkları okunur çıkar.

### Dünyada görmek için
1. Tasarımı bas, kartı yap ve tak. **Yazı Ekranı** devrenin içindeki parçadır, görüntü dünyadaki **Ekran** bloğunda çıkar.
2. Ekran bloğunu karta bitişik koy ya da Şerit Kablo ile bağla. Klavye bloğu da aynı ağda olmalı.
3. Klavye'ye sağ tıkla ve yaz.
4. Toplam maliyeti 64'e kadar olan kartlar kendi piliyle çalışır (Yol 1 ve Yol 2). ROM'lu ve işlemcili kartlar FE ister, örneğin Atölye Dinamosu'ndan.

### Takılırsan
| Sorun | Neden |
|---|---|
| Hiçbir şey yazılmıyor | `WR` açılmıyor. Harf yalnızca `WR` kapalıdan açığa geçtiği anda yazılır |
| Harf yerine sayı çıkıyor | Wrench'te `print` yerine `print letter` kullan |
| Aynı harf defalarca çıkıyor | Wrench programında harften sonra `wait 1 tick` yok |
| Yanlış harf çıkıyor | Bitlerin sırası ters. `0` numaralı giriş 1 değerindedir |
| ş, ğ, ı yazılmıyor | Bu harfler ASCII'de yok; klavye yalnızca 32-126 arası kodları gönderir |

İlk dört yol `AsciiTest` testinde simülatörde çalıştırılarak denendi.

---

## 5. Kadranı ayarlamak

Kadran 0-255 arası bir sayı tutar. Uçlarda durur, başa dönmez.

| Nerede | Artır | Azalt |
|---|---|---|
| Karta tıklayınca açılan pencere | Sol tık +1 | Sağ tık −1 |
| Aynı pencere, Shift basılı | Sol tık +16 | Sağ tık −16 |
| Aynı pencere, fare kadranın üstünde | Tekerlek yukarı | Tekerlek aşağı |
| Duvardaki kartın kendisi | Sağ tık +16 | Ellerin **boşken** eğilip sağ tık −16 |

Fare kadranın üstünde değilse tekerlek görüntüyü yakınlaştırır, sağ tık kaydırır.

## 6. Örnek dünya

Uzun bir atölye duvarında, her biri çalışan 12 istasyon var. Üstlerinde ne yapılacağı yazıyor (yazılar Türkçe).

| # | İstasyon | Ne gösterir |
|---|---|---|
| 1 | İki kollu kapı | Tek AND kapılı ilk devre |
| 2 | Kural kartı | Fıçı dolunca sönen lamba |
| 3 | ASCII: klavyeden ekrana | Daktilo kartı |
| 4 | ASCII: anahtarlarla bir harf | 64 + 1 = A |
| 5 | ASCII: bellekten yazı | İşlemci olmadan ROM'dan yazı |
| 6 | Wrench: refleks oyunu | İşlemcide çalışan program |
| 7 | Bilgisayar | ROM, RAM, ALU ve yazmaçlardan kurulu, Fibonacci yazar |
| 8 | Kart üretimi | Pres, asit ve el aletleri |
| 9 | Elektrik | Jeneratör, batarya, kontaktör, motor |
| 10 | Şifreli kapı | Kadranlar 48 ve 112 olunca açılır |
| 11 | Büyük jeneratörler | Gövde halkası, voltaj düşürücü ve 512 V verilen bir bataryanın yanması |
| 12 | Ölçüm, direnç, transformatör | Multimetre, anahtar, 100 Ω ile kısılan ampul, 48 → 192 → 48 V hattı |

### Ders duvarı
Girişte arkanı dönünce, atölyenin karşısında iki yüzlü uzun bir duvar var. Her parçanın bir bölmesi var: üstte adı ve grubu, altında ne işe yaradığı ve ne deneyeceğin, en altta çalışan ders kartı.
Karta sağ tıkla, pirinç kenarlı parçalara bas ve ne değiştiğine bak. Kol, lamba, fıçı, ekran, klavye veya çark isteyen parçaların yanında onlar da duruyor.

- Yeniysen baştan başla ve sola doğru yürü: mantık kapıları → kablolama ve çipler → bellek. Duvarın ucundan dönünce ya da ortadaki kapıdan geçince arka yüz: aritmetik, zamanlayıcılar, ön panel, volt parçaları, dünya giriş/çıkışı ve bilgisayar parçaları.
- Buradaki yazılar oyunun diline göre Türkçe veya İngilizce çıkar.

### Sıfırlama ve kurulum
- **Sıfırlama:** En sondaki düğme veya `/function copperlogic:reset` atölyeyi ve ders duvarını ilk haline döndürür: bloklar, kartlar, sandıklar, teller, yazılar. Atölye alanına konan her şey ve masada kayıtlı tasarımların listesi silinir.
- **Kurmak:** `sh tools/world.sh demo` dünyayı oyunda kurar, dener ve `build/Copperlogic-Tutorial-World.zip` olarak paketler. Zip'i `saves` klasörüne aç.
- **Denemek:** `sh tools/shots.sh demo_open` paketlenmiş dünyayı açar, atölyeyi yıkar, düğmeyle geri getirir ve blok blok karşılaştırır.

### Tanıtım videosu için sahne
- `sh tools/world.sh showcase` "Copperlogic Showcase" dünyasını kurar ve `build/Copperlogic-Showcase.zip` olarak paketler; `sh tools/shots.sh showcase_open` paketi açıp dener.
- Konusu devre kartı tasarlamak: masada çiz, presle bakıra bas, asitle aşındır, del, parça tak, lehimle, iki kolun arasına as. Aynı duvarın sağında bilgisayar, tepki oyunu ve beş küçük kart çalışır. Arkadaki duvarda sıfırlama ve eşya düğmeleri var.

## 7. Testler ve durum

- 158 birim testi ve 95 oyun içi test var.
- "Test Profile For Custom Create Mode" profilinde 1.0.0 kurulu.

Olabilecekler: lambadan küçük işlemciye giden görevler, sinyal kaydedici, doğruluk tablosundan devre üretme, Create stok ağı bağlantısı, daha iyi bir Ekran modeli.

<p align="center">
  <img src="docs/images/title.png" alt="Create: Copperlogic" width="760">
</p>

<p align="center">
  <b>Devre kartını tasarla, Create makineleriyle üret, fabrikanı ona yönettir.</b><br>
  Minecraft 1.21.1 · NeoForge · Create 6
</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/create-copperlogic">CurseForge</a> ·
  <a href="../../releases/latest">İndir</a> ·
  <a href="CHANGELOG.md">Değişiklikler (İngilizce)</a> ·
  <a href="README.md">English</a>
</p>

![Kartlar, kasa, ekran, klavye ve Mühendis Masası](docs/images/computer.jpg)

Copperlogic, Create'e gerçek devre kartları ekler. Kartını Mühendis Masası'nda çizersin, çizerken çalıştığını görürsün. Sonra bakıra basar, asitte aşındırır, deler, parçalarını takar, lehimler ve duvara asarsın. İlk kartın tek bir cümle olabilir, sonuncusu kapılardan kurduğun 8 bitlik bir bilgisayar.

## Kurulum

1. Minecraft `1.21.1` için [NeoForge](https://neoforged.net/) `21.1.x` kur.
2. [Create](https://modrinth.com/mod/create) `6.0.9` veya daha yenisini `mods` klasörüne koy.
3. `create_circuit` jar dosyasını [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-copperlogic) sayfasından veya [son sürümden](../../releases/latest) indirip ekle.

Sunucuda ve oyuncularda aynı sürüm olmalı.

## İlk kartın

1. **Mühendis Masası** ile **Mühendis El Kitabı**'nı yap.
2. Masayı aç; iki redstone girişini, bir AND kapısını ve bir redstone çıkışını birbirine bağla. Denemek ücretsizdir.
3. Envanterinde Transfer Kağıdı varken **Bas**'a tıkla.
4. Kartı aşağıdaki gibi Create ile üret.
5. İki şalterin arasına as. Hemen çalışır, küçük kartlar enerji istemez.

![Devre editöründe iki giriş, bir AND kapısı ve bir çıkış](docs/images/editor.jpg)

Bir eşyanın üstünde **W**'ye basılı tutunca kısa bir animasyon açılır. Editörde bir parçanın üstünde **F1**, kitaptaki sayfasını gösterir.

## Çizimden karta

| Adım | Gerekenler |
|---|---|
| **Bas** | Mekanik Pres'in altındaki Hazne'de bakır kaplı plaka ve basılı tasarım. Tasarım sende kalır. |
| **Aşındır** | Mekanik Mikser'in altındaki Hazne'de plaka ve 200 mB aşındırma asidi |
| **Del** | El matkabı ya da matkap ucu |
| **Parçaları tak** | Tasarımın istediği Parça Seti |
| **Lehimle** | Havya ya da lehim |

Son üç adım elle de Dağıtıcı ile de olur, yani bütün hattı otomatik yapabilirsin. Aside dikkat et: dökülürse oyuncuya hasar verir, blokları aşındırır.

## Seviyeni seç

Hepsi aynı kartlarda çalışır. İstediğin yerden başla, merak ettikçe derine in.

- **Cümleyle anlat:** Kelimelere tıklayarak bir **Kural Kartı** kurarsın. Arkasında gerçek bir devre vardır, tek tıkla açılır.
- **Çiz:** Kapı, bellek, zamanlayıcı, sensör, ekran ve işlemci dahil 91 parça ile biri Pong olan 41 hazır kart var. Çizimini kendi çipine dönüştürebilirsin.
- **Voltla çalış:** Pil, direnç, kondansatör, diyot, LED ve transistör, kapılarla aynı bakırı kullanır. Dirençsiz LED yanar.
- **Yaz:** İşlemci, bu mod için yapılmış küçük **Wrench** dilini çalıştırır. Programı satır satır deneyebilir, dönüştüğü assembly'yi görebilirsin.
- **İşlemciyi kendin kur:** Hazır kartlardan biri, Fibonacci sayılarını yazdıran 8 bitlik bir bilgisayardır.

<img src="docs/images/rule_card.jpg" alt="Birkaç kuralı olan bir Kural Kartı" width="560">

## Elektrik

![Tellerle bağlı jeneratörler, transformatör, bataryalar ve ampul](docs/images/generators.jpg)

- **Teller** + ve − uçları arasına asılır. Gerilim, akım ve direnç bütün ağ için hesaplanır.
- Üç boy **jeneratör** AC üretir. Batarya ve motor DC ister, araya **Doğrultucu** girer.
- **Direnç, diyot, kapasitör ve reosta** akımı ayarlar. Reostanın sürgüsünü bilgisayar da oynatabilir.
- **Transformatör** sarım sarım ayarlanır, **Sigorta Kutusu** seçtiğin sınırda akımı keser.
- **Bataryalar** Akışkan Tankı gibi birleşip büyür.
- **Elektrikli makineler** mil istemez. Elektrikli Mikser, Testere ve Öğütücü 3 kat hızlıdır, Hidrolik Pres bir seferde 10 eşya basar, karşılığında çok güç harcar. **Elektrikli Isıtıcı** Hazne'yi alevsiz ısıtır.
- **Voltmetre**, **Ampermetre** ve elde tutulan **Multimetre** olan biteni gösterir.
- **Gösterge** hızı, sıvıyı, eşyayı ya da uzaktaki bir değeri ibreyle gösterir, **Hoparlör** kartın yolladığı notaları çalar, **Tek Tuşlu Kumanda** tek bir Redstone Bağlantısı frekansı yollar. Yassı **Gösterge Paneli** dört ibrelidir, duvara ya da tanka takılır.

Çıplak teller çarpar, Kurutulmuş Su Yosunu onları yalıtır. Fazla gerilim telleri eritir, makineleri patlatabilir; sunucu ayarından kapatılır.

![Transformatör ve bataryaların önünde ölçü aletleri, şalter, kontaktör, sigorta kutusu ve direnç](docs/images/electric.jpg)

![Telle çalışan öğütücü, ısıtıcı, mikser, pres, konuşlandırıcı ve testere](docs/images/machines.jpg)

## Hareket halinde

Kartlar trenlerde ve Create: Aeronautics zeplin, araba ve uçaklarında da çalışır. Program `go x, y, z` ile bir yere gidebilir; uçağı yine sen kaldırıp indirirsin. Aynı şerit kabloya bağlı kartlar birbirine mesaj ve program yollar.

## Yapı blokları

![Kaplamalar, paneller, tuğla, kapılar ve atölye ahşabı](docs/images/blocks.jpg)

Kaplamalar, paneller, karolar, iki kapı ve her ağaç türü için atölye ahşabı var. Atölye ahşabını istediğin ağacın tahtasını testereyle keserek yaparsın; kalanı için metal levha, taş kesici ya da testere ve birkaç pirinç parçası yeter.

## Kurarak öğren

| ![El kitabının konuları](docs/images/handbook.jpg) | ![Hareketli resimli bir sayfa](docs/images/handbook_page.jpg) |
|---|---|

Devre editörü kendini öğretir: 130 küçük canlı ders ilk lambadan başlar, bütün parçalardan geçer ve Wrench diliyle biter. ? düğmesi açar.

El kitabında tıklanabilen devrelerle dolu 22 bölüm var. Her parçanın kendi küçük deneme devresi bulunur. Mühendis gözlüğü, bir kuralın neden açık ya da kapalı olduğunu söyler.

Diğer modlarla uyum, sunucu ayarları ve derleme komutları [İngilizce sayfada](README.md#works-with). Sürüm sürüm Türkçe anlatım: [docs/YAPILANLAR.md](docs/YAPILANLAR.md).

## Neden ve nasıl yaptım?

Bu modu önce **kendimi eğitmek ve derslerimden geçmek için** yaptım. Mantık kapılarını, belleği, işlemciyi ve elektrik devrelerini, sevdiğim bir oyunda kurup bozarak daha kolay öğreniyorum. Senin de işine yararsa ne güzel.

**Yapay zekâ ile yapıldı ve bunu saklamıyorum.** Kodun ve metinlerin çoğu, bu sayfanın büyük kısmı da dahil, ve makine seslerinin tamamı Claude'dan (Anthropic) geldi. Eşya ikonlarının ve modellerin bir kısmını kendim yeniden çizdim; logo, blok ve pencere dokularının çoğu ve 1.0.2 ile gelen görsellerin büyük kısmı yapay zekâ destekli sürümlerden geliyor. İki eski sürümde Gemini (Google) de çalıştı, birkaç eski commit CommandCodeBot imzalı. Fikir ve kararlar benim. Oyunda deneyip beğenmediğimi geri çeviren de benim.

Kod otomatik testlerden geçiyor ama hata kalmış olabilir. Bozuk ya da yanlış anlatılmış bir şey görürsen lütfen [bildir](../../issues). Derste kullanacaksan kendi kaynağınla karşılaştır.

## Lisans

[MIT](LICENSE). Create kendi yapımcılarına aittir, bu resmî olmayan bir eklentidir.

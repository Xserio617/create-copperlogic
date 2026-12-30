"""The handbook itself: its menu, the short words about each chapter and the sentences under the moving pictures."""
B = "guide.create_circuit."
TEXT = {
    B + "book.subtitle": ("Create: Copperlogic", "Create: Copperlogic"),
    B + "book.topics": ("Topics", "Konular"),
    B + "book.continue": ("Continue reading", "Kaldığın yerden devam et"),
    B + "book.first": ("New here? Start here", "Yeni misin? Buradan başla"),
    B + "book.found": ("Found", "Bulunanlar"),
    B + "book.nothing": ("Nothing found. Try another word.", "Bir şey bulunamadı. Başka bir kelime dene."),
    B + "book.menu": ("Main menu", "Ana menü"),
    B + "book.chapters": ("%s chapters", "%s bölüm"),
    B + "book.part": ("Part", "Parça"),
    B + "book.example": ("Ready board", "Hazır kart"),
    B + "book.details": ("Details", "Ayrıntı"),
    B + "book.details.d": ("All numbers, tables and tips", "Bütün sayılar, tablolar ve ipuçları"),
    B + "scene.again": ("Again", "Baştan"),
}


def subject(id, name, text):
    TEXT[B + "subject." + id] = name
    TEXT[B + "subject." + id + ".d"] = text


subject("start", ("First Steps", "Başlangıç"), ("Make your first board and fix it when it fails", "İlk kartını yap, çalışmazsa düzelt"))
subject("electric", ("Electricity", "Elektrik"), ("Generators, wires, motors and measuring", "Jeneratör, tel, motor ve ölçüm"))
subject("automation", ("Automation", "Otomasyon"), ("Let boards run your Create machines", "Create makinelerini kartlara yönettir"))
subject("circuits", ("Circuits", "Devreler"), ("Gates, memory, your own chips, every part", "Kapılar, bellek, kendi çiplerin, tüm parçalar"))
subject("computer", ("Computers", "Bilgisayar"), ("Screens, programs and your own processor", "Ekran, program ve kendi işlemcin"))

for id, text in {
    "start": ("From a drawing to a working lamp", "Çizimden yanan lambaya"),
    "fabrication": ("Press, etch, drill, solder", "Bas, aşındır, del, lehimle"),
    "troubleshooting": ("What a message means and what to do", "Hangi uyarı ne demek, ne yapmalı"),
    "power": ("Which board needs energy and where it comes from", "Hangi kart enerji ister, nereden gelir"),
    "wiring": ("Plus, minus, AC, DC and turning things", "Artı, eksi, AC, DC ve dönen şeyler"),
    "measure": ("Multimeter, resistor, diode, transformer", "Multimetre, direnç, diyot, transformatör"),
    "volts": ("Real components on the board", "Kartın üstünde gerçek devre elemanları"),
    "redstone": ("Signals into the board and out of it", "Karta giren ve karttan çıkan sinyal"),
    "sensors": ("Read a tank, set a speed", "Tankı oku, hızı ayarla"),
    "links": ("Signals without a cable", "Kablosuz sinyal"),
    "automation": ("Boards made by machines alone", "Kartları makineler kendisi yapsın"),
    "vehicles": ("Boards that steer airships, cars and planes", "Zeplini, arabayı, uçağı süren kartlar"),
    "compat": ("What works together with Copperlogic", "Copperlogic ile birlikte çalışanlar"),
    "gates": ("AND, OR, NOT and XOR", "AND, OR, NOT ve XOR"),
    "memory": ("Keep a value, count, wait", "Değeri sakla, say, bekle"),
    "chips": ("A whole circuit as one part", "Koca devre tek parça olsun"),
    "part_catalog": ("Every part, sorted by kind", "Türüne göre bütün parçalar"),
    "example_catalog": ("Try them or open them on the table", "Dene ya da masada aç"),
    "buses": ("Join boards, screens and modules", "Kartları, ekranları, modülleri bağla"),
    "screens": ("Write, draw and type", "Yaz, çiz, tuşlara bas"),
    "wrench": ("An easy language, line by line", "Satır satır kolay bir dil"),
    "processor": ("How the processor works inside", "İşlemcinin içi nasıl çalışır"),
    "computer": ("Build your own from single gates", "Tek tek kapılardan kendin kur"),
}.items():
    TEXT[B + "ch." + id + ".d"] = text


def scene(id, *steps):
    for i, step in enumerate(steps):
        TEXT[f"{B}scene.{id}.{i + 1}"] = step


scene("first",
      ("Place the Engineer's Table and click it. This is where you draw circuits.", "Mühendis Masası'nı koy ve tıkla. Devreleri burada çizersin."),
      ("Put down a switch and a lamp, then drag a wire from one to the other.", "Bir anahtar ve bir lamba koy, sonra birinden öbürüne kablo sürükle."),
      ("Click Print. Your drawing goes onto Transfer Paper.", "Bas'a tıkla. Çizimin Transfer Kağıdı'na geçer."),
      ("Turn the printed design into a board. The next chapter shows how.", "Basılı tasarımdan bir kart yap. Nasıl yapıldığı sonraki bölümde."),
      ("Put the board on a block. It works at once; small boards have their own battery.", "Kartı bir bloğa tak. Hemen çalışır, küçük kartların kendi pili vardır."))
scene("make",
      ("Printed design and Copper Clad Plate into a Basin, a Press above it: the pattern is on the copper.", "Hazne'ye Basılı Tasarım ve Bakır Kaplı Plaka koy, üstünde Pres çalışsın: desen bakıra geçer."),
      ("A Mixer and Etching Acid remove the copper that is not needed.", "Mikser ve Aşındırma Asidi fazla bakırı söker."),
      ("Board in one hand, Hand Drill in the other: right-click to drill the holes.", "Kart bir elinde, El Matkabı öbür elinde: sağ tıkla, delikler açılsın."),
      ("Right-click with the Parts Kit that the design asks for. The parts go in.", "Tasarımın istediği Parça Seti ile sağ tıkla. Parçalar yerine oturur."),
      ("Solder them with the Soldering Iron. The board is ready.", "Havya ile lehimle. Kart hazır."))
scene("trouble",
      ("Look at the board through Engineer's Goggles. They tell you why it stands still.", "Karta Mühendis Gözlüğü ile bak. Neden durduğunu yazar."),
      ("A red wire is a short: two outputs want different things on the same wire. Separate them.", "Kırmızı kablo kısa devredir: iki çıkış aynı kabloya farklı değer yazıyor. Onları ayır."),
      ("In the editor click the button with the number of problems. It takes you to the place.", "Editörde sorun sayısını gösteren düğmeye tıkla. Seni sorunun yerine götürür."))
scene("dynamo",
      ("Small boards, up to cost 64, run on their own battery for free.", "Maliyeti 64'e kadar olan küçük kartlar kendi piliyle bedava çalışır."),
      ("Bigger boards need energy. A Workshop Dynamo makes it from a turning shaft.", "Büyük kartlar enerji ister. Atölye Dinamosu bunu dönen şafttan üretir."),
      ("Twice as fast gives twice as much energy, and also takes twice the stress.", "İki kat hız iki kat enerji verir, iki kat da kinetik gerilim harcar."),
      ("Without energy outputs go off and RAM is empty. The program in the ROM stays.", "Enerji kesilince çıkışlar söner, RAM boşalır. ROM'daki program kalır."))
scene("loop",
      ("One wire is not enough. Current has to be able to come back.", "Tek tel yetmez. Akımın geri dönebilmesi gerekir."),
      ("Out from the plus, back into the minus: the loop is closed and the bulb is lit.", "Artıdan çıkar, eksiden döner: halka kapandı, ampul yandı."),
      ("Cut it anywhere and everything stops.", "Halkayı neresinden kesersen kes, her şey durur."),
      ("A Power Cord joins both ends in one go and is safe. Bare Copper Wire gives shocks.", "Elektrik Kordonu iki ucu birden bağlar ve güvenlidir. Çıplak Bakır Tel çarpar."))
scene("generator",
      ("A shaft turns the generator between up to four Electromagnets. Faster means more volts.", "Şaft, jeneratörü en fazla dört Elektromıknatıs arasında döndürür. Hız arttıkça volt artar."),
      ("Its current swings to and fro. That is AC, alternating current.", "Akımı gidip gelir. Buna AC, yani alternatif akım denir."),
      ("A Rectifier sends every swing the same way and smooths it: DC, direct current.", "Doğrultucu her salınımı aynı yöne çevirir ve düzler: DC, yani doğru akım."),
      ("Batteries and motors want DC. So: generator, rectifier, battery.", "Batarya ve motor DC ister. Yani sıra şöyle: jeneratör, doğrultucu, batarya."),
      ("Most blocks stand 300 V. Above that they spark, smoke and burn.", "Çoğu blok 300 V'a dayanır. Üstünde önce kıvılcım ve duman çıkar, sonra yanar."))
scene("motor",
      ("Give an Electric Motor DC and it turns a shaft. Set the speed on its panel, up to 128 RPM.", "Elektrik Motoru'na DC ver, şaftı döndürsün. Hızını panelinden ayarla, en fazla 128 RPM."),
      ("Swap plus and minus and it turns the other way.", "Artı ile eksiyi değiştirirsen ters döner."),
      ("A Contactor is a switch for redstone. A small signal starts a big machine.", "Kontaktör redstone ile çalışan bir şalterdir. Küçük sinyal koca makineyi çalıştırır."),
      ("A Fuse Box cuts the line at 16 A, before a wire melts. Click it to switch it on again.", "Sigorta Kutusu 16 A'de, tel erimeden hattı keser. Yeniden açmak için tıkla."))
scene("meter",
      ("Touch one end with the Multimeter, then the other: it shows the volts between them.", "Multimetre ile önce bir uca, sonra öbürüne dokun: aradaki voltu gösterir."),
      ("A Resistor holds the current back. Ten times the ohms, a tenth of the amps.", "Direnç akımı kısar. On kat ohm, onda bir amper."),
      ("A Diode lets current through one way only, towards its ring.", "Diyot akımı yalnızca bir yöne, halkasına doğru geçirir."),
      ("A Capacitor fills up and gives it back when the power fails for a moment.", "Kapasitör dolar, elektrik kısa süre kesilince geri verir."),
      ("A Rheostat is a resistor with a slider. A computer can move it too.", "Reosta sürgülü dirençtir. Sürgüyü bilgisayar da oynatabilir."))
scene("line",
      ("At low voltage much current flows, and long wires turn it into heat.", "Düşük voltajda çok akım akar, uzun tel bunu ısıya çevirir."),
      ("A Transformer trades amps for volts. It works with AC only.", "Transformatör amperi volta çevirir. Yalnızca AC ile çalışır."),
      ("High volts, little current: carry it far on High Voltage Insulators.", "Volt yüksek, akım az: Yüksek Gerilim İzolatörleri ile uzağa taşı."))
scene("led",
      ("The battery pushes, the resistor holds back, the LED shines.", "Pil iter, direnç kısar, LED yanar."),
      ("With too small a resistor too much current flows. Above 50 mA the LED burns out.", "Direnç çok küçükse fazla akım geçer. LED 50 mA'in üstünde yanıp bozulur."),
      ("A capacitor fills slowly through a resistor. That is how you make time.", "Kondansatör dirençle yavaş dolar. Zamanı böyle elde edersin."))
scene("redstone",
      ("rs_in takes a redstone signal into the board, rs_out sends one out.", "rs_in redstone sinyalini karta alır, rs_out dışarı gönderir."),
      ("Each part has a side. Sides count as you see the board from the front.", "Her parçanın bir yüzü vardır. Yönler, karta önden baktığın haline göredir."),
      ("rs_ain and rs_aout also know how strong the signal is, from 0 to 15.", "rs_ain ve rs_aout sinyalin gücünü de bilir: 0'dan 15'e kadar."))
scene("sensor",
      ("A sensor looks at the block beside it and turns what it sees into a number.", "Sensör yanındaki bloğa bakar, gördüğünü sayıya çevirir."),
      ("The circuit compares the number and decides.", "Devre bu sayıyı karşılaştırır ve karar verir."),
      ("speed_out sets a Rotation Speed Controller: the number becomes the speed.", "speed_out, Dönüş Hızı Denetleyici'yi ayarlar: sayı hıza dönüşür."))
scene("air",
      ("link_out sends, link_in receives. No cable is needed.", "link_out gönderir, link_in alır. Kablo gerekmez."),
      ("They only hear each other when both items of the frequency are the same.", "Birbirlerini ancak frekansın iki eşyası da aynıysa duyarlar."))
scene("belt",
      ("Two Basins do the copper work: a Press prints, a Mixer etches.", "Bakır işini iki Hazne yapar: Pres basar, Mikser aşındırır."),
      ("A Belt carries the boards under three Deployers: drill, parts, solder.", "Kayış kartları üç Konuşlandırıcı'nın altından geçirir: del, tak, lehimle."),
      ("Finished boards arrive as long as you supply plates.", "Plaka verdiğin sürece bitmiş kartlar gelir."))
scene("vehicles",
      ("Hang the board on the front wall of the cabin. Ahead is where you look when you read it.", "Kartı kabinin ön duvarına as. Ön, kartı okurken baktığın yöndür."),
      ("go sets the place. distance tells how many blocks are left.", "go gidilecek yeri belirler. distance kaç blok kaldığını söyler."),
      ("left and right tell how far to turn, above and below how far to climb or sink.", "left ve right ne kadar döneceğini, above ve below ne kadar çıkıp ineceğini söyler."),
      ("speed, nose and lean tell how the vehicle moves right now.", "speed, nose ve lean aracın o an nasıl gittiğini söyler."))
scene("friends",
      ("Cables of other mods that carry FE feed boards and racks directly.", "FE taşıyan başka modların kabloları kartları ve kasaları doğrudan besler."),
      ("Everything on Create's Redstone Links can talk with your boards.", "Create'in Redstone Bağlantısı'nı kullanan her şey kartlarınla konuşabilir."))
scene("gates",
      ("NOT turns it round: 0 becomes 1, 1 becomes 0.", "NOT tersine çevirir: 0 ise 1, 1 ise 0."),
      ("AND gives 1 only when both are 1.", "AND yalnızca ikisi de 1 ise 1 verir."),
      ("OR gives 1 when at least one is 1.", "OR en az biri 1 ise 1 verir."),
      ("XOR gives 1 when the two are different.", "XOR ikisi farklıysa 1 verir."))
scene("memory",
      ("Press S once. The lamp stays lit after you let go: the latch remembers.", "S'ye bir kez bas. Bıraksan da lamba yanık kalır: mandal aklında tutar."),
      ("Press R and it forgets.", "R'ye basınca unutur."),
      ("A clock goes up and down by itself. At every step up the counter adds one.", "Saat kendi kendine inip çıkar. Her çıkışta sayaç bir artar."))
scene("chip",
      ("A circuit with pin_in and pin_out can be packed into one chip.", "İçinde pin_in ve pin_out olan devre tek bir çipe sığar."),
      ("Use the chip as often as you like. Four of them add four bits.", "Çipi istediğin kadar kullan. Dört tanesi dört bit toplar."),
      ("Export makes a short text of it. Your friend opens it with Import.", "Dışa Aktar onu kısa bir metne çevirir. Arkadaşın İçe Aktar ile açar."))
scene("cable",
      ("A Card Rack takes 8 finished boards. They share energy and channels.", "Kart Kasası 8 bitmiş kart alır. Enerjiyi ve kanalları paylaşırlar."),
      ("Ribbon Cable has 16 channels. bus_out writes a number, bus_in reads it.", "Şerit Kablo'da 16 kanal var. bus_out sayıyı yazar, bus_in okur."),
      ("An Interface Module on a distant machine reads it or controls it.", "Uzaktaki makineye taktığın Arayüz Modülü onu okur ya da yönetir."))
scene("screen",
      ("Keyboard and terminal: what you type appears on the screen.", "Klavye ve terminal: yazdığın ekrana gelir."),
      ("pixels draws dot by dot, 64 by 64 of them.", "pixels nokta nokta çizer, 64'e 64 nokta."),
      ("Screens side by side become one large screen.", "Yan yana duran ekranlar tek büyük ekran olur."))
scene("program",
      ("The processor does one line after the other, from top to bottom.", "İşlemci satırları yukarıdan aşağıya sırayla yapar."),
      ("forever … end: what stands between them is repeated without an end.", "forever … end: arasındakiler durmadan tekrarlanır."),
      ("if … end: only when the question is answered with yes.", "if … end: yalnızca koşul doğruysa yapılır."),
      ("A name like x keeps a number. You can count with it and print it.", "x gibi bir ad bir sayı tutar. Onunla sayar, ekrana yazarsın."))
scene("processor",
      ("First the processor fetches the next command from the ROM.", "İşlemci önce ROM'dan sıradaki komutu alır."),
      ("Then it does it. Its numbers are in the registers r0 to r7.", "Sonra komutu yapar. Sayılarını r0-r7 yazmaçlarında tutar."),
      ("out sends a number to the pins, for example to a display.", "out bir sayıyı bacaklara gönderir, örneğin bir göstergeye."),
      ("jmp jumps back and the round begins anew.", "jmp geri atlar, tur yeniden başlar."))
scene("ladder",
      ("It begins small: five NAND gates keep one bit.", "Küçük başlar: beş NAND kapısı bir bit saklar."),
      ("Build adder, ALU, register and program counter and pack each into a chip.", "Toplayıcı, ALU, yazmaç ve program sayacını kur, her birini çipe koy."),
      ("Join the chips: a processor made only of gates, and your own computer.", "Çipleri birleştir: yalnızca kapılardan bir işlemci ve kendi bilgisayarın."))

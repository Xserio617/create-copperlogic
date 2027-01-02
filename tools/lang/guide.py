# key: (English, Turkish)
TEXT = {
    # UI Chrome
    "guide.create_circuit.search": ("Search chapters...", "Bölüm ara..."),
    "guide.create_circuit.prev": ("Prev", "Önceki"),
    "guide.create_circuit.next": ("Next", "Sonraki"),
    "guide.create_circuit.demo.hint": ("Click the brass-edged parts", "Pirinç kenarlı parçalara tıkla"),
    "guide.create_circuit.demo.reset": ("Reset", "Sıfırla"),

    # Volts and amps
    "guide.create_circuit.ch.volts": ("Volts & Amps", "Volt ve Amper"),
    "guide.create_circuit.volts.h1": ("The first LED", "İlk LED"),
    "guide.create_circuit.volts.intro": ("In the Engineer's Table, All > Volts and Amps holds real components. They have no inputs and outputs: current flows through them in either direction, wherever the voltage pushes it. Bright traces are near 5 V, dark ones near 0 V.", "Mühendis Masası'nda Hepsi > Volt ve Amper listesinde gerçek devre elemanları bulunur. Bunların girişi çıkışı yoktur, akım gerilimin ittiği yöne akar. Parlak izler 5 V'a, koyu izler 0 V'a yakındır."),
    "guide.create_circuit.volts.demo1": ("A battery, a resistor and an LED", "Pil, direnç ve LED"),
    "guide.create_circuit.volts.ohm": ("Ohm's law tells how much current flows: volts divided by ohms. The LED keeps about 1.9 V for itself, the resistor gets the rest. Point at any part in the editor to read its volts and milliamperes.", "Ne kadar akım geçeceğini Ohm yasası söyler: volt bölü ohm. LED'in üzerinde yaklaşık 1,9 V kalır, gerisi dirence düşer. Editörde bir parçanın üzerine gelirsen voltunu ve miliamperini okursun."),
    "guide.create_circuit.volts.burn": ("Above 50 mA an LED burns out. Give it a larger resistor and restart the circuit to repair it.", "LED 50 mA'in üstünde yanar. Daha büyük bir direnç koy; devreyi yeniden başlatınca düzelir."),
    "guide.create_circuit.volts.h2": ("The parts", "Parçalar"),
    "guide.create_circuit.volts.battery": ("Voltage, 1 to 24 V", "Gerilim, 1-24 V"),
    "guide.create_circuit.volts.ground": ("Counts as 0 V, all are joined", "0 V sayılır, hepsi birbirine bağlıdır"),
    "guide.create_circuit.volts.resistor": ("Limits the current", "Akımı sınırlar"),
    "guide.create_circuit.volts.pot": ("Divides a voltage with a slider", "Gerilimi sürgüyle böler"),
    "guide.create_circuit.volts.capacitor": ("Fills and empties slowly", "Yavaş dolar, yavaş boşalır"),
    "guide.create_circuit.volts.diode": ("One-way street from A to K", "A'dan K'ye tek yön"),
    "guide.create_circuit.volts.npn": ("Conducts while B is high", "B yüksekken iletir"),
    "guide.create_circuit.volts.pnp": ("Conducts while B is low", "B düşükken iletir"),
    "guide.create_circuit.volts.h3": ("Together with gates", "Kapılarla birlikte"),
    "guide.create_circuit.volts.mixed": ("Analog parts and gates share the same copper. A gate gives 5 V for 1 and 0 V for 0. An input reads 1 from 3 V up and 0 from 2 V down; in between it keeps what it had. Volts to Number and Number to Volts translate whole numbers.", "Analog parçalarla kapılar aynı bakırı kullanır. Kapı 1 için 5 V, 0 için 0 V verir. Giriş 3 V ve üstünü 1, 2 V ve altını 0 okur, arada kalınca eski değerini korur. Sayıları Volttan Sayıya ve Sayıdan Volta parçaları çevirir."),
    "guide.create_circuit.volts.demo2": ("This is what a NAND gate is made of", "NAND kapısının içinde bu var"),
    "guide.create_circuit.volts.h4": ("Time from a capacitor", "Kondansatörle zaman"),
    "guide.create_circuit.volts.time": ("A capacitor charges through a resistor. Ohms times farads gives the time in seconds: 10 kΩ with 100 µF makes one second. Here the gate empties the capacitor as soon as it is full, so the lamp blinks.", "Kondansatör direnç üzerinden dolar. Ohm çarpı farad süreyi saniye olarak verir: 10 kΩ ile 100 µF bir saniyedir. Buradaki kapı, kondansatör dolunca onu boşaltır; lamba da böyle yanıp söner."),
    "guide.create_circuit.volts.demo3": ("Blinks without a clock", "Saat olmadan yanıp söner"),
    "guide.create_circuit.volts.limits": ("The game works in steps of a twentieth of a second, so nothing here is faster than that. Up to 48 joined points are worked out together.", "Oyun saniyede yirmi adım atar, daha hızlı olan şeyler burada görünmez. Birbirine bağlı en fazla 48 nokta birlikte hesaplanır."),

    # Common table headers
    "guide.create_circuit.tbl.rpm": ("Speed", "Hız"),
    "guide.create_circuit.tbl.stress": ("Stress", "Kinetik gerilim"),
    "guide.create_circuit.tbl.output": ("Output", "Üretim"),
    "guide.create_circuit.tbl.side": ("Side", "Yüz"),
    "guide.create_circuit.tbl.meaning": ("Direction", "Yön"),
    "guide.create_circuit.tbl.mode": ("Mode", "Mod"),
    "guide.create_circuit.tbl.range": ("Range", "Aralık"),
    "guide.create_circuit.tbl.reads": ("Reads", "Neyi okur"),
    "guide.create_circuit.tbl.part": ("Part", "Parça"),
    "guide.create_circuit.tbl.io": ("Pins", "Pinler"),
    "guide.create_circuit.tbl.role": ("Function", "Ne işe yarar"),
    "guide.create_circuit.tbl.tool": (
        "Station",
        "İstasyon",
    ),
    "guide.create_circuit.tbl.note": ("Result", "Sonuç"),
    "guide.create_circuit.tbl.inst": ("Instruction", "Komut"),
    "guide.create_circuit.tbl.effect": ("Effect", "Ne yapar"),
    "guide.create_circuit.tbl.stage": ("Stage", "Aşama"),
    "guide.create_circuit.tbl.example": ("Example", "Örnek"),
    "guide.create_circuit.tbl.goal": ("Milestone", "Hedef"),
    "guide.create_circuit.tbl.mod": ("Mod / Feature", "Mod / Özellik"),
    "guide.create_circuit.tbl.bridge": ("How it connects", "Nasıl bağlanır"),
    "guide.create_circuit.tbl.status": ("Status", "Durum"),
    "guide.create_circuit.tbl.issue": ("Issue", "Sorun"),
    "guide.create_circuit.tbl.config": ("Config", "Ayar"),
    "guide.create_circuit.tbl.cause": ("Meaning & Fix", "Anlamı ve çözümü"),

    # Chapter titles
    "guide.create_circuit.ch.start": ("Start Here", "Buradan Başla"),
    "guide.create_circuit.ch.fabrication": ("Making a Board", "Kart Yapımı"),
    "guide.create_circuit.ch.power": ("Powering Boards", "Kartlara Enerji"),
    "guide.create_circuit.ch.wiring": ("Wires & Motors", "Teller ve Motorlar"),
    "guide.create_circuit.ch.measure": ("Meters & High Voltage", "Ölçüm ve Yüksek Gerilim"),
    "guide.create_circuit.ch.redstone": ("Redstone & Sides", "Redstone ve Yüzler"),
    "guide.create_circuit.ch.sensors": ("Sensors & Machines", "Sensörler ve Makineler"),
    "guide.create_circuit.ch.links": ("Redstone Links", "Kablosuz Redstone"),
    "guide.create_circuit.ch.automation": (
        "Production Line",
        "Üretim Hattı",
    ),
    "guide.create_circuit.ch.gates": ("Logic Gates", "Mantık Kapıları"),
    "guide.create_circuit.ch.memory": ("Memory & Clocks", "Bellek ve Saatler"),
    "guide.create_circuit.ch.chips": ("Custom Chips", "Özel Çipler"),
    "guide.create_circuit.ch.buses": ("Buses & Racks", "Kablolar ve Kasalar"),
    "guide.create_circuit.ch.screens": ("Screens & Keyboard", "Ekran ve Klavye"),
    "guide.create_circuit.ch.processor": ("Processor & Assembly", "İşlemci ve Assembly"),
    "guide.create_circuit.ch.computer": ("From Gates to CPU", "Kapılardan Bilgisayara"),
    "guide.create_circuit.ch.vehicles": ("Vehicles", "Araçlar"),
    "guide.create_circuit.veh.h1": ("Create: Aeronautics", "Create: Aeronautics"),
    "guide.create_circuit.veh.intro": ("A board also works on a vehicle. It needs energy and a processor with a Wrench program. Replace the numbers after go with the place you want: x, y, z.",
        "Kart, aracın üstünde de çalışır. Enerjisi ve Wrench programı olan bir işlemcisi olmalı. go'dan sonraki sayılara gitmek istediğin yeri yaz: x, y, z."),
    "guide.create_circuit.veh.word": ("Word", "Kelime"),
    "guide.create_circuit.veh.distance": ("blocks to the place", "hedefe kalan blok"),
    "guide.create_circuit.veh.turn": ("degrees to turn to that side", "o yana dönülecek derece"),
    "guide.create_circuit.veh.climb": ("blocks to climb or sink", "çıkılacak veya inilecek blok"),
    "guide.create_circuit.veh.speed": ("blocks in a second", "saniyede kaç blok"),
    "guide.create_circuit.veh.nose": ("degrees the nose points up or down", "burun kaç derece yukarıda veya aşağıda"),
    "guide.create_circuit.veh.lean": ("degrees it leans to that side", "o yana kaç derece yatmış"),
    "guide.create_circuit.veh.wires": ("On the board, lead OUT0 and OUT1 each through a Threshold set to 1 into a Redstone Output (rs_out). For the burner lead OUT2 through Byte to Nibbles (LO) into rs_aout. From there redstone goes to the Clutches.",
        "Kartta OUT0 ve OUT1'i, sınırı 1 olan birer Eşik'ten geçirip rs_out'a bağla. Brülör için OUT2'yi Baytı İkiye Böl'ün LO ucundan rs_aout'a bağla. Oradan redstone kavramalara gider."),
    "guide.create_circuit.veh.h.airship": ("Airship", "Zeplin"),
    "guide.create_circuit.veh.airship": ("Put a Clutch between each engine and its propeller. Output 0 goes to the left Clutch, output 1 to the right one: a side that stands still turns the ship there. Output 2 is the signal strength for the burner. A burner acts slowly, so aim looks six seconds ahead and the ship does not shoot past its height. If the ship climbs or sinks by itself, change the 2 after lift.",
        "Her motor ile pervanesi arasına bir Kavrama koy. Çıkış 0 sol kavramaya, çıkış 1 sağ kavramaya gider: duran taraf gemiyi o yana döndürür. Çıkış 2 brülöre giden sinyalin gücüdür. Brülör yavaş tepki verir; aim altı saniye sonrasına bakar, gemi yüksekliğini aşıp geçmez. Gemi kendi kendine yükseliyor veya alçalıyorsa lift'in yanındaki 2'yi değiştir."),
    "guide.create_circuit.veh.h.car": ("Car", "Araba"),
    "guide.create_circuit.veh.car": ("Drive the wheels of each side through Clutches. Output 0 stops the left wheels, output 1 the right ones. Shortly before the place the car slows down, then it stops.",
        "Her yandaki tekerlekleri Kavrama üzerinden döndür. Çıkış 0 sol tekerlekleri, çıkış 1 sağ tekerlekleri durdurur. Araba hedefe yaklaşınca yavaşlar, varınca durur."),
    "guide.create_circuit.veh.h.plane": ("Plane", "Uçak"),
    "guide.create_circuit.veh.plane": ("One propeller on each side, each behind a Clutch: output 0 for the left one, output 1 for the right one. The program turns a flying plane to the place and keeps it from tipping over.",
        "Her yanda bir pervane, her birinin önünde bir Kavrama: çıkış 0 sol, çıkış 1 sağ pervane için. Program, havadaki uçağı gideceği yere çevirir ve devrilmesini önler."),
    "guide.create_circuit.veh.plane.note": ("You take off and land yourself. Choose a place that lies ahead: turning right round is too much for this program, and it does not stop at the place.",
        "Kalkış ve iniş sende. Önünde kalan bir yer seç: bu program geri dönmeyi beceremez, varınca da durmaz."),
    "guide.create_circuit.veh.wrong": ("The board does not see mountains or walls. Choose a way that is free.", "Kart dağları ve duvarları görmez. Önü açık bir yol seç."),
    "guide.create_circuit.ch.compat": ("Other Mods", "Diğer Modlar"),
    "guide.create_circuit.ch.troubleshooting": ("Troubleshooting", "Sorun Giderme"),

    # 1. Start here
    "guide.create_circuit.start.h1": ("Welcome to Copperlogic", "Copperlogic'e Hoş Geldin"),
    "guide.create_circuit.start.p1": (
        "Automate Create machines in minutes with plain-language Rule Cards, or open the real circuit behind any rule and build all the way to an 8-bit computer. Hold W on any Copperlogic item for a short Ponder animation.",
        "Kural Kartları ile Create makinelerini dakikalar içinde otomatikleştirebilirsin: cümleyi kur, kartı tak, bitti. Merak edersen her kuralın arkasındaki gerçek devreyi açar, 8 bitlik bilgisayara kadar ilerlersin. Bir Copperlogic eşyasının üstünde W'ye basılı tutarsan kısa bir animasyon onu anlatır.",
    ),
    "guide.create_circuit.start.h2": ("Easy Start: a Rule", "Kolay Başlangıç: İlk Kuralın"),
    "guide.create_circuit.start.steps": (
        "1. Open the Engineer's Table and pick Build a Rule, or a ready template like Store keeper.\n2. Click the words of the sentence until it says what you want.\n3. Print it on Transfer Paper and make a board of it. The next chapter shows how, by hand or with Create machines.\n4. Mount the board on the store or machine it should watch. Look at it through Engineer's Goggles to read why it is on or off.\n5. Show circuit opens the real circuit behind the rule whenever you want to go deeper.",
        "1. Mühendis Masası'nı aç, Kural kur'u ya da Depo bekçisi gibi hazır bir kuralı seç.\n2. Cümledeki kelimelere tıklayarak istediğin hale getir.\n3. Transfer Kağıdı'na bas, sonra ondan kart yap. Nasıl yapıldığı sonraki bölümde.\n4. Kartı, takip edeceği deponun veya makinenin üstüne tak. Neden çalıştığını veya durduğunu Mühendis Gözlüğü ile görürsün.\n5. İşin içini merak edersen Devreyi göster'e bas, kuralın gerçek devresi açılır.",
    ),
    "guide.create_circuit.start.demo": ("Live Demo: First Lamp (click the switch!)", "Canlı dene: İlk Lamba (anahtara tıkla)"),
    "guide.create_circuit.start.tip": (
        "Tip: Small circuits (cost up to 64) run on their built-in coin cell with zero energy. In the editor, hover any part and press F1 to open its Part Catalog card!",
        "İpucu: Maliyeti 64'e kadar olan küçük devreler kendi piliyle çalışır, enerji istemez. Editörde bir parçanın üstüne gelip F1'e basarsan o parçanın sayfası açılır.",
    ),

    # 2. Fabrication
    "guide.create_circuit.fab.h1": (
        "Finishing by Hand",
        "Kartı Elle Bitirmek",
    ),
    "guide.create_circuit.fab.intro": (
        "Hold the workpiece in one hand and the tool in the other (or drop the workpiece on the ground and right-click with the tool). Every step carries the design forward.",
        "Kartı bir eline, aleti öbür eline al ve sağ tıkla. İstersen kartı yere atıp aletle de tıklayabilirsin. Tasarımın hiçbir adımda kaybolmaz.",
    ),
    "guide.create_circuit.fab.s1": (
        "Press: Printed Design + Copper Clad Plate -> Patterned Plate. The design stays in the Basin; keep adding plates.",
        "Pres: Basılı Tasarım + Bakır Kaplı Plaka -> Desenli Plaka. Tasarım Hazne'de kalır, plaka eklemeye devam edebilirsin.",
    ),
    "guide.create_circuit.fab.s2": (
        "Mixer: Patterned Plate + 200 mB Etching Acid -> Etched Board + 200 mB Spent Acid.",
        "Mikser: Desenli Plaka + 200 mB Aşındırma Asidi -> Aşındırılmış Kart + 200 mB Kullanılmış Asit.",
    ),
    "guide.create_circuit.fab.s3": (
        "Drill: Use Hand Drill (or consume 1 Drill Bit) -> Circuit Board.",
        "Delme: El Matkabı ile (ya da 1 Matkap Ucu harcayarak) -> Devre Kartı.",
    ),
    "guide.create_circuit.fab.s4": (
        "Fit: Apply matching Component Kit (Basic, Logic or Advanced) to populate parts.",
        "Parça takma: tasarımın istediği Parça Seti'ni kullan (Temel, Mantık veya Gelişmiş).",
    ),
    "guide.create_circuit.fab.s5": (
        "Solder: Use Soldering Iron (or consume 1 Solder) -> ready to place and run!",
        "Lehimleme: Havya ile (ya da 1 Lehim harcayarak) -> kart hazır, takıp çalıştırabilirsin.",
    ),
    "guide.create_circuit.fab.h2": ("Cleaning & Refilling Tools", "Hata Düzeltme ve Alet Doldurma"),
    "guide.create_circuit.fab.clean": (
        "Mistake? Use Flat Iron on a Patterned Plate to strip it back to a Copper Clad Plate.",
        "Yanlış tasarımı mı bastın? Desenli Plaka'ya Ütü bas, yeniden Bakır Kaplı Plaka olsun.",
    ),
    "guide.create_circuit.fab.refill": (
        "Right-click Hand Drill with Drill Bits (+32 uses) and Soldering Iron with Solder (+16 uses).",
        "El Matkabı'nı Matkap Ucu ile (+32 kullanım), Havya'yı Lehim ile (+16 kullanım) sağ tıklayarak doldurursun.",
    ),

    "guide.create_circuit.tbl.machine": (
        "Machine",
        "Makine",
    ),
    "guide.create_circuit.tbl.makes": (
        "Makes",
        "Ne yapılır",
    ),
    "guide.create_circuit.fab.h0": (
        "Printing & Etching in a Basin",
        "Hazne'de Baskı ve Aşındırma",
    ),
    "guide.create_circuit.fab.basin": (
        "Copper work is done by Create machines: a Mechanical Press or Mechanical Mixer above a Basin. The design travels with the board through every step.",
        "Bakır işini Create makineleri yapar: Hazne'nin üstüne bir Mekanik Pres veya Mekanik Mikser koy. Tasarımın her adımda kartla birlikte gider.",
    ),
    "guide.create_circuit.fab.waste": (
        "One bucket of acid etches 5 boards. When the Basin is full of Spent Acid it stops: pump it out, or mix a full bucket with 1 Neutralizer to win back salt and copper. Spilled acid burns you and wears down stone!",
        "Bir kova asit 5 kart aşındırır. Hazne Kullanılmış Asit ile dolunca iş durur. Asidi pompayla çek ya da dolu bir kovayı 1 Nötrleştirici ile karıştırıp tuzu ve bakırı geri kazan. Dikkat: yere dökülen asit canını yakar, taşları da aşındırır.",
    ),
    "guide.create_circuit.fab.h3": (
        "What Is Made Where",
        "Ne Nerede Yapılır",
    ),
    "guide.create_circuit.fab.m1": (
        "Basin + Press",
        "Hazne + Pres",
    ),
    "guide.create_circuit.fab.m2": (
        "Basin + Mixer",
        "Hazne + Mikser",
    ),
    "guide.create_circuit.fab.m3": (
        "Heated Basin",
        "Isıtılmış Hazne",
    ),
    "guide.create_circuit.fab.m4": (
        "Mechanical Crafters",
        "Mekanik İmalatçı",
    ),
    "guide.create_circuit.fab.m1.d": (
        "Copper Clad Plate, Hand Drill, drill bits, solder, batteries, cores, windings, brushes, Gauge Panel",
        "Bakır Kaplı Plaka, El Matkabı, matkap ucu, lehim, bataryalar, çekirdek, bobin sargısı, fırça, Gösterge Paneli",
    ),
    "guide.create_circuit.fab.m2.d": (
        "Etching, acid recycling",
        "Aşındırma, asidi geri dönüştürme",
    ),
    "guide.create_circuit.fab.m3.d": (
        "Etching Acid (salt, gunpowder, 1 bucket of water), silicon, bakelite, steel, more solder at once",
        "Aşındırma Asidi (tuz, barut, 1 kova su), silisyum, bakalit, çelik, tek seferde daha çok lehim",
    ),
    "guide.create_circuit.fab.m4.d": (
        "Logic and Advanced Component Kits, Circuit Rack, Screen, Tone Screen, Keyboard, Printer, Multimeter, generators, electric machines",
        "Mantık ve Gelişmiş Parça Seti, Kart Kasası, Ekran, Tonlu Ekran, Klavye, Yazıcı, Multimetre, jeneratörler, elektrikli makineler",
    ),
    "guide.create_circuit.fab.m0": (
        "Crafting Table",
        "Çalışma Masası",
    ),
    "guide.create_circuit.fab.m0.d": (
        "Engineer's Table, Basic Component Kit, Ribbon Cable, Interface Module, Dynamo, Gauge, Speaker, motor, switches, sockets, resistors, diodes, capacitors, meters, Flat Iron, Soldering Iron",
        "Mühendis Masası, Temel Parça Seti, Şerit Kablo, Arayüz Modülü, Dinamo, Gösterge, Hoparlör, motor, anahtar, priz, direnç, diyot, kapasitör, ölçü aletleri, Ütü, Havya",
    ),
    "guide.create_circuit.auto.t1": (
        "Basin + Press",
        "Hazne + Pres",
    ),
    "guide.create_circuit.auto.t2": (
        "Basin + Mixer",
        "Hazne + Mikser",
    ),
    "guide.create_circuit.auto.t3": (
        "Deployer: drill",
        "El Matkabı",
    ),
    "guide.create_circuit.auto.t4": (
        "Deployer: kit",
        "Parça Seti",
    ),
    "guide.create_circuit.auto.t5": (
        "Deployer: iron",
        "Havya",
    ),
    # 3. Powering boards
    "guide.create_circuit.power.h1": ("Energy & Free Small Boards", "Hangi Kart Enerji İster?"),
    "guide.create_circuit.power.free": (
        "Simple circuits up to part cost 64 run free on a coin cell. Larger circuits draw ceil(cost / 32) FE/t. A Circuit Rack shares one 200,000 FE buffer across all 8 card slots.",
        "Parça maliyeti 64'e kadar olan devreler kendi piliyle bedava çalışır. Daha büyükler, maliyetin 32'ye bölümü kadar FE/t harcar (yukarı yuvarlanır). Kart Kasası'ndaki 8 kart, 200.000 FE'lik ortak depoyu kullanır.",
    ),
    "guide.create_circuit.power.h2": ("Workshop Dynamo", "Atölye Dinamosu"),
    "guide.create_circuit.power.dynamo": (
        "Turns Create rotation into FE (36 SU per RPM, output = RPM / 4 FE/t) and pushes power out of all four non-shaft sides.",
        "Create'in dönme gücünü FE'ye çevirir. Her RPM için 36 sb harcar, RPM'in dörtte biri kadar FE/t üretir. Enerjiyi şaft bağlanmayan dört yüzünden verir.",
    ),
    "guide.create_circuit.power.h3": ("Compatible Energy Mods", "Enerji Veren Diğer Modlar"),
    "guide.create_circuit.power.mods": (
        "Boards and Racks accept standard NeoForge FE from any cable or generator: Create: TFMG, Create: Power Grid, Create: New Age, Create: Crafts & Additions, Mekanism and more.",
        "Kartlar ve kasalar, NeoForge'un standart FE enerjisiyle çalışır. Create: TFMG, Create: Power Grid, Create: New Age, Create: Crafts & Additions, Mekanism ve benzeri modların kablolarını doğrudan bağlayabilirsin.",
    ),
    "guide.create_circuit.power.outage": (
        "Power loss clears volatile RAM and flip-flop state, and outputs drop to 0. ROM programs and your circuit design are never lost.",
        "Enerji kesilirse RAM ve flip-floplar sıfırlanır, çıkışlar 0 olur. ROM'daki programın ve tasarımın silinmez.",
    ),

    # Wires, generator, motor
    "guide.create_circuit.measure.h1": ("Multimeter", "Multimetre"),
    "guide.create_circuit.measure.meter": (
        "Touch one terminal with the Multimeter, then another. It shows the voltage between the two; a minus sign means you touched the lower one first. On both ends of one wire it shows the current in the wire and the volts lost in it. On both terminals of one block it shows volts, amps and watts. Sneak and right-click to turn its dial to volts, amps or ohms only. The needle shows the same: the text beside it says what the full scale is, and the green ohm scale runs from right to left.",
        "Multimetre ile önce bir uca, sonra öbürüne dokun. Aralarındaki voltajı gösterir. Sonuç eksiyse ilk dokunduğun uç daha düşüktür. Bir telin iki ucuna dokunursan telden geçen akımı ve telde kaybolan voltajı görürsün. Bir bloğun iki ucunda ise volt, amper ve watt birlikte çıkar. Yalnızca voltaj, akım ya da direnç ölçmek için eğilip sağ tıklayarak kadranı çevir. İbre de aynısını gösterir: yanındaki yazı tam ölçeği söyler, yeşil ohm ölçeği sağdan sola artar.",
    ),
    "guide.create_circuit.measure.dead": (
        "Resistance can only be measured without voltage, as in reality: open the switch first. Then the Multimeter shows the ohms, and beeps when two points are joined. That is how you find a broken line.",
        "Direnç, gerçekte olduğu gibi yalnızca elektrik yokken ölçülür: önce anahtarı kapat. O zaman multimetre ohm değerini gösterir, iki nokta birbirine bağlıysa öter. Kopuk hattı da böyle bulursun.",
    ),
    "guide.create_circuit.measure.h2": ("Resistor and Ohm's law", "Direnç ve Ohm Kanunu"),
    "guide.create_circuit.measure.ohm": (
        "A Resistor holds the current back: amps = volts / ohms. 48 V on 470 Ω gives 0.1 A. Hang it into one of the two wires, it does not matter which way round. What it holds back becomes heat: watts = volts × amps. It stands 500 W, after that it burns.",
        "Direnç akımı kısar: amper = volt / ohm. 48 V, 470 Ω üzerinden 0,1 A geçirir. İki telden birinin arasına bağla, yönü fark etmez. Kıstığı güç ısıya döner: watt = volt × amper. 500 W'a kadar dayanır, fazlasında yanar.",
    ),
    "guide.create_circuit.measure.rings": (
        "The rings tell the value, read from the left: two digits, then what to multiply them by. Yellow, violet, brown is 4, 7, ×10: 470 Ω. The last ring is gold and stands for ±5%. Click the block to choose the rings; the value is also written below them.",
        "Değeri şeritler söyler, soldan okunur: iki rakam, sonra çarpan. Sarı, mor, kahverengi 4, 7, ×10 demektir: 470 Ω. Son şerit altındır ve ±%5 anlamına gelir. Şeritleri seçmek için bloğa tıkla. Değer altlarında da yazar.",
    ),
    "guide.create_circuit.measure.parts.h": ("Diodes, Capacitor and Rheostat", "Diyotlar, Kapasitör ve Reosta"),
    "guide.create_circuit.measure.diode": (
        "A Diode lets current through one way only: towards its ring. The arrow on its foot shows it. Of AC it lets through one half; four of them in a ring make DC out of all of it. It keeps 0.7 V for itself and burns above about 25 A.",
        "Diyot akımı yalnızca bir yöne geçirir: halkasına doğru. Altındaki ok yönü gösterir. AC'nin yalnızca yarısını geçirir; dört diyotla köprü kurarsan tamamı DC olur. Kendine 0,7 V ayırır, yaklaşık 25 A'in üstünde yanar.",
    ),
    "guide.create_circuit.measure.zener": (
        "A Zener Diode is put in the wrong way round on purpose: the ring towards plus. It blocks up to its voltage and lets everything above it through, so the voltage across it stays the same. Always put a Resistor before it, or it burns. Click it to choose the voltage.",
        "Zener Diyot bilerek ters bağlanır: halkası artıya bakar. Kendi voltajına kadar akımı tutar, fazlasını geçirir; böylece uçlarındaki voltaj sabit kalır. Önüne mutlaka bir Direnç koy, yoksa yanar. Voltajını seçmek için tıkla.",
    ),
    "guide.create_circuit.measure.capacitor": (
        "A Capacitor charges until it has the voltage it hangs on, and gives it back when that goes away. Hang it beside a load to bridge short gaps. Behind diodes it holds the peak of the wave: four diodes make 46 V DC of 48 V AC, with a Capacitor beside the load 66 V, like a Rectifier. Click it to choose its size. It stands 450 V.",
        "Kapasitör bağlı olduğu voltaja kadar dolar, elektrik kesilince geri verir. Yükün yanına bağlarsan kısa kesintileri kapatır. Diyotların arkasında dalganın tepesini tutar: dört diyot 48 V AC'den 46 V DC yapar, yükün yanına Kapasitör koyunca Doğrultucu gibi 66 V olur. Kapasitesini seçmek için tıkla. 450 V'a dayanır.",
    ),
    "guide.create_circuit.measure.rheostat": (
        "A Rheostat is a Resistor with a slider. Click it to move the slider and to choose its largest value: 100 Ω, 1 kΩ or 10 kΩ. At 0 it holds back the most, at 255 almost nothing. Like the Resistor it stands 500 W.",
        "Reosta sürgülü bir Dirençtir. Sürgüyü oynatmak ve en büyük değerini seçmek için tıkla: 100 Ω, 1 kΩ veya 10 kΩ. 0'da akımı en çok kısar, 255'te neredeyse hiç kısmaz. Direnç gibi 500 W'a dayanır.",
    ),
    "guide.create_circuit.measure.rheostat.computer": (
        "A computer can move the slider: point an Interface Module at the Rheostat, choose Rheostat Out and a channel, and send 0 to 255 on it with bus_out. A processor right beside it can do it without a module, with the command pact.",
        "Sürgüyü bilgisayar da oynatabilir: Arayüz Modülü'nü Reostaya bakacak şekilde koy, Reosta Çıkışı'nı ve bir kanal seç, devreden bus_out ile 0-255 arası sayı gönder. Reostanın hemen yanındaki işlemci modülsüz de yapar: pact komutu.",
    ),
    "guide.create_circuit.measure.c.color": ("Color", "Renk"),
    "guide.create_circuit.measure.c.digit": ("Digit", "Rakam"),
    "guide.create_circuit.measure.c.times": ("Third ring", "3. şerit"),
    "guide.create_circuit.measure.h3": ("High voltage", "Yüksek Gerilim"),
    "guide.create_circuit.measure.why": (
        "Power is volts × amps. With ten times the voltage the same power needs a tenth of the current, and a wire loses only a hundredth. That is why power travels far at high voltage.",
        "Güç, volt × amperdir. Voltaj on katına çıkınca aynı güç için onda bir akım yeter, telde kaybolan güç yüzde bire iner. Elektriğin uzağa yüksek gerilimle taşınmasının nedeni budur.",
    ),
    "guide.create_circuit.measure.w.kind": ("Wire", "Tel"),
    "guide.create_circuit.measure.w.volts": ("Stands", "Dayanır"),
    "guide.create_circuit.measure.w.reach": ("Reaches", "Uzunluk"),
    "guide.create_circuit.measure.w.thin": ("Copper Wire, Cord", "Bakır Tel, Kordon"),
    "guide.create_circuit.measure.w.line": ("High-Voltage Line", "Yüksek Gerilim Hattı"),
    "guide.create_circuit.measure.w.b24": ("24 blocks", "24 blok"),
    "guide.create_circuit.measure.w.b64": ("64 blocks", "64 blok"),
    "guide.create_circuit.measure.line": (
        "Above their voltage wires throw sparks and melt. An Industrial Generator passes 300 V at 150 RPM, a Utility Generator already at 38. Put High-Voltage Insulators on masts of any block and hang the line from one to the next. A Wire Connector does not stand such voltage.",
        "Teller dayandığı voltajın üstünde kıvılcım çıkarır ve erir. Endüstriyel Jeneratör 300 V'u 150 RPM'de, Santral Jeneratörü daha 38 RPM'de geçer. İstediğin bloklardan direk yap, üstüne Yüksek Gerilim İzolatörü koy ve hattı birinden öbürüne çek. Tel Bağlantı Ucu bu voltaja dayanmaz.",
    ),
    "guide.create_circuit.measure.h4": ("Transformer", "Transformatör"),
    "guide.create_circuit.measure.trafo": (
        "Two windings on one iron core, and the voltage follows their turns: 16 on the high side and 4 on the low side make 4 : 1, so 192 V become 48. From the low side it goes up instead. The current goes the other way round, so the power stays the same. Click it and scroll over a side to give it 1 to 20 turns. 20 to 3 works too: 6.67 : 1. For a battery let about 45 V AC come out; behind the Rectifier that is 62 V DC.",
        "Tek demir çekirdekte iki sargı vardır ve voltaj sarım sayısına uyar: yüksek tarafta 16, alçak tarafta 4 sarım 4 : 1 eder, 192 V 48 V olur. Alçak uçlarından verirsen tersine yükseltir. Akım tam tersine değişir, yani güç aynı kalır. Tıkla, bir tarafın üstünde tekerleği çevirerek ona 1 ile 20 arasında sarım ver. 20'ye 3 de olur: 6,67 : 1. Batarya için 45 V AC civarında bir voltaj çıkar; Doğrultucu bunu 62 V DC yapar.",
    ),
    "guide.create_circuit.measure.honest": (
        "Only alternating current gets through: the changing current in one winding makes a changing magnetic field, and that makes the voltage in the other. The field of direct current stands still, so nothing arrives.",
        "Transformatörden yalnızca alternatif akım geçer: bir sargıda değişen akım, değişen bir manyetik alan oluşturur, o alan da öbür sargıda voltaj üretir. Doğru akımın alanı değişmez, bu yüzden karşıya hiçbir şey geçmez.",
    ),
    "guide.create_circuit.measure.h5": ("Switch, Contactor and Fuse Box", "Anahtar, Kontaktör ve Sigorta Kutusu"),
    "guide.create_circuit.measure.switch": (
        "The Power Switch joins and parts both wires by hand. The Contactor does the same by redstone too. Neither protects anything; that is the work of the Fuse Box. Sneak and click it with empty hands to set a voltage and a current. As soon as one is reached it cuts the circuit. Look at it with goggles to see why, remove the cause, then click to switch it on again.",
        "Elektrik Anahtarı iki teli elle açıp kapatır. Kontaktör aynı işi redstone ile de yapar. İkisi de hiçbir şeyi korumaz, o iş Sigorta Kutusu'nundur. Ellerin boşken ona eğilip tıkla, voltaj ve akım sınırını seç. Birine ulaşıldığı anda devreyi keser. Nedenini gözlükle görürsün. Sorunu giderince yeniden açmak için tıkla.",
    ),
    "guide.create_circuit.measure.tip": (
        "Behind a Utility Generator hang a Fuse Box and set its voltage limit to 300 V before you connect anything small.",
        "Santral Jeneratörü'nün arkasına küçük bir şey bağlamadan önce araya Sigorta Kutusu koy ve voltaj sınırını 300 V yap.",
    ),
    "guide.create_circuit.measure.c.black": ("Black", "Siyah"),
    "guide.create_circuit.measure.c.brown": ("Brown", "Kahverengi"),
    "guide.create_circuit.measure.c.red": ("Red", "Kırmızı"),
    "guide.create_circuit.measure.c.orange": ("Orange", "Turuncu"),
    "guide.create_circuit.measure.c.yellow": ("Yellow", "Sarı"),
    "guide.create_circuit.measure.c.green": ("Green", "Yeşil"),
    "guide.create_circuit.measure.c.blue": ("Blue", "Mavi"),
    "guide.create_circuit.measure.c.violet": ("Violet", "Mor"),
    "guide.create_circuit.measure.c.grey": ("Grey", "Gri"),
    "guide.create_circuit.measure.c.white": ("White", "Beyaz"),
    "guide.create_circuit.measure.c.gold": ("Gold", "Altın"),
    "guide.create_circuit.wiring.h1": ("Hanging wires", "Tel Çekmek"),
    "guide.create_circuit.wiring.loop": (
        "Everything electric has a red + and a blue − terminal. Current leaves at + and must come back at −, so a machine works only when both are connected.",
        "Elektrikli her bloğun kırmızı bir + ve mavi bir − ucu vardır. Akım +'dan çıkar, −'den geri döner. Bu yüzden makine ancak iki ucu da bağlıysa çalışır.",
    ),
    "guide.create_circuit.wiring.wire": (
        "Click one block, then the other. The Power Cord joins + to + and − to − at once; Copper Wire joins just the two terminals you point at. A wire reaches 24 blocks, stands 300 V and costs one piece for every four blocks. Wire Connectors lead it around corners, Cable Scissors take it off.",
        "Önce bir bloğa, sonra öbürüne tıkla. Elektrik Kordonu iki ucu birden bağlar, Bakır Tel yalnızca baktığın iki ucu. Bir tel en fazla 24 blok gider, 300 V taşır ve her dört blokta bir tane harcar. Köşeleri Tel Bağlantı Ucu ile dönersin, telleri Kablo Makası ile sökersin.",
    ),
    "guide.create_circuit.wiring.bare": (
        "Copper Wire and High-Voltage Lines are bare. From 24 V up they hurt whoever touches them: half a heart at 48 V, more than four hearts at 4000 V, twice a second. Point at a wire and use Dried Kelp: one piece wraps all of it and makes it safe. A wrapped wire takes any dye. The Power Cord is safe from the start.",
        "Bakır Tel ve Yüksek Gerilim Hattı çıplaktır. 24 V'tan sonra dokunanı çarpar: 48 V'ta yarım kalp, 4000 V'ta dört kalpten fazla, hem de saniyede iki kez. Tele bakıp Kurutulmuş Su Yosunu ile sağ tıkla: bir tanesi telin tamamını kaplar ve güvenli yapar. Kaplı teli istediğin renge boyayabilirsin. Elektrik Kordonu baştan güvenlidir.",
    ),
    "guide.create_circuit.wiring.turn": (
        "Blocks stand on floors, walls and ceilings. Hold Ctrl while placing and the block points where you look, with Shift as well the other way. Create's Wrench turns a block around the side you click, and its wires stay on; sneak and use the Wrench to pick it up. A Utility Generator, and a rotor inside its housing, do not turn.",
        "Bloklar yere, duvara ve tavana takılır. Koyarken Ctrl'ye basılı tutarsan blok baktığın yöne döner, Shift'e de basarsan ters yöne. Create'in Ayarlı Anahtar'ı ile bir yüzüne sağ tıklarsan blok o yüzün çevresinde döner, telleri yerinde kalır. Eğilip sağ tıklarsan bloğu sökersin. Santral Jeneratörü ve gövdesine takılı rotorlar dönmez.",
    ),
    "guide.create_circuit.wiring.first": (
        "First try: a Generator on a shaft with 128 RPM, one Electromagnet against it, a Power Cord to the tall terminals of a Rectifier, one from its low terminals to a Workshop Battery and another to a bulb.",
        "İlk denemen için: 128 RPM ile dönen bir şafta Jeneratör koy, yanına bir Elektromıknatıs yerleştir. Bir Elektrik Kordonu ile Doğrultucu'nun yüksek uçlarına, alçak uçlarından Atölye Bataryası'na, oradan da bir ampule bağla.",
    ),
    "guide.create_circuit.wiring.h2": ("Making power", "Elektrik Üretmek"),
    "guide.create_circuit.wiring.generator": (
        "The Workshop Generator gives volts by speed and magnets. Put up to four Electromagnets around its shaft with the pole against it. The table shows the voltage without load. It takes 144 SU for each watt; 1 W is 1 FE per tick.",
        "Atölye Jeneratörü ne kadar hızlı döner ve çevresinde ne kadar çok mıknatıs olursa voltaj o kadar yükselir. Şaftının çevresine, ucu ona bakacak şekilde en fazla dört Elektromıknatıs koyabilirsin. Tablodaki değerler hiçbir şey bağlı değilken geçerlidir. Her watt için 144 sb harcar; 1 W, tick başına 1 FE eder.",
    ),
    "guide.create_circuit.wiring.m0": ("No magnet", "Mıknatıssız"),
    "guide.create_circuit.wiring.m2": ("2 magnets", "2 mıknatıs"),
    "guide.create_circuit.wiring.m4": ("4 magnets", "4 mıknatıs"),
    "guide.create_circuit.wiring.battery": (
        "A Workshop Battery stores 250,000 FE and holds the line between 44 and 52 volts DC. It charges only through a Rectifier that gets more than about 40 V AC, and until it is full it protects bulbs from too much voltage.",
        "Atölye Bataryası 250.000 FE saklar ve hattın voltajını 44 ile 52 V DC arasında tutar. Dolması için araya Doğrultucu bağlaman ve ona yaklaşık 40 V AC'den fazlasını vermen gerekir. Dolana kadar ampulleri de fazla voltajdan korur.",
    ),
    "guide.create_circuit.machines.h1": ("Batteries that grow", "Büyüyen Bataryalar"),
    "guide.create_circuit.machines.grow": (
        "Set batteries of one kind side by side and they become one, like Create's Fluid Tanks. A Workshop Battery grows to 2×2 blocks and two layers. An Industrial Battery grows to 3×3 blocks and eight layers. A single column does not join: height needs at least a 2×2 base. Charge and power add up, the voltage stays the same. The two posts stand on top, in one corner; click any block of the battery with a wire and it finds them.",
        "Aynı tür bataryaları yan yana koyunca Create'in Akışkan Tankları gibi birleşip tek batarya olurlar. Atölye Bataryası en fazla 2×2 ve iki kat, Endüstriyel Batarya en fazla 3×3 ve sekiz kat olur. Tek sütun birleşmez: üst üste büyümek için taban en az 2×2 olmalı. Kapasite ve güç toplanır, voltaj aynı kalır. İki kutup en üstte, bir köşede durur; tel ile bataryanın hangi bloğuna tıklarsan tıkla onları bulur.",
    ),
    "guide.create_circuit.machines.kind": ("Battery", "Batarya"),
    "guide.create_circuit.machines.volts": ("Volts DC", "Volt DC"),
    "guide.create_circuit.machines.stands": ("Stands", "Dayanır"),
    "guide.create_circuit.machines.workshop": ("Workshop", "Atölye"),
    "guide.create_circuit.machines.industrial": ("Industrial", "Endüstriyel"),
    "guide.create_circuit.machines.charge": (
        "Each block of an Industrial Battery stores 1,000,000 FE, 72 million at full size. It needs more than 260 V DC to fill up. A Rectifier gives that from about 190 V AC: the 256 V of an Industrial Generator are right. Bulbs and motors for 48 V do not belong on it.",
        "Endüstriyel Batarya'nın her bloğu 1.000.000 FE saklar, en büyüğü 72 milyon eder. Dolması için 260 V DC'den fazlası gerekir. Doğrultucu bunu yaklaşık 190 V AC'den verir; Endüstriyel Jeneratör'ün 256 V'u tam uygundur. 48 V'luk ampul ve motorları buna bağlama.",
    ),
    "guide.create_circuit.machines.h2": ("Electric machines", "Elektrikli Makineler"),
    "guide.create_circuit.machines.how": (
        "These are Create's machines without a shaft. Give them 40 V or more, AC or DC, and set the speed on the machine itself. Below 40 V they slow down, at 20 V they stop, above 300 V they burn. They need full power only while they work. The table compares them with Create's machines at the same speed and shows the power at 256 RPM.",
        "Bunlar Create makinelerinin şaftsız halidir. 40 V ya da fazlasını ver, AC de DC de olur; hızı makinenin üstünden ayarla. 40 V'un altında yavaşlar, 20 V'ta durur, 300 V'un üstünde yanarlar. Yalnızca iş yaparken tam güç çekerler. Tablo, aynı hızdaki Create makinesine göre ürünü ve 256 RPM'deki gücü gösterir.",
    ),
    "guide.create_circuit.machines.name": ("Machine", "Makine"),
    "guide.create_circuit.machines.does": ("Output", "Ürün"),
    "guide.create_circuit.machines.power": ("Power", "Güç"),
    "guide.create_circuit.machines.mixer": ("Mixer", "Mikser"),
    "guide.create_circuit.machines.mixer.d": ("× 3", "× 3"),
    "guide.create_circuit.machines.saw": ("Saw", "Testere"),
    "guide.create_circuit.machines.saw.d": ("× 3", "× 3"),
    "guide.create_circuit.machines.press": ("Hydraulic Press", "Hidrolik Pres"),
    "guide.create_circuit.machines.press.d": ("× 10", "× 10"),
    "guide.create_circuit.machines.deployer": ("Deployer", "Konuşlandırıcı"),
    "guide.create_circuit.machines.deployer.d": ("× 3", "× 3"),
    "guide.create_circuit.machines.cube": (
        "More work has its price. Mixer and Saw take the cube of the stress: 4 SU for each RPM become 4 × 4 × 4 = 64, and so does the Grinder. The Press takes ten times as much, 80 instead of 8. 32 SU are one watt.",
        "Fazla işin bir bedeli var. Mikser, Testere ve Öğütücü, stresin küpünü harcar: RPM başına 4 sb yerine 4 × 4 × 4 = 64. Pres on katını ister, 8 yerine 80. 32 sb bir watt eder.",
    ),
    "guide.create_circuit.machines.grinder": ("Grinder", "Öğütücü"),
    "guide.create_circuit.machines.grinder.d": ("× 3", "× 3"),
    "guide.create_circuit.machines.heater": (
        "The Electric Heater goes under a Basin in place of a Blaze Burner. Click it to choose: off, heated with 200 W or superheated with 800 W. It needs three seconds to get hot. One Workshop Battery is not enough for long, so put it on a generator.",
        "Elektrikli Isıtıcı, Alev Brülörü yerine Hazne'nin altına konur. Tıklayarak seç: kapalı, 200 W ile ısıtılmış ya da 800 W ile süper ısıtılmış. Isınması üç saniye sürer. Tek Atölye Bataryası uzun süre yetmez, onu bir jeneratöre bağla.",
    ),
    "guide.create_circuit.machines.h3": ("Raw materials", "Ham Maddeler"),
    "guide.create_circuit.machines.raw": (
        "Motors, windings and chips are made step by step. The big machines are then built in Create's Mechanical Crafters, on 5 by 4 or 5 by 5 of them.",
        "Motor, bobin ve çipler adım adım yapılır. Büyük makineler sonunda Create'in Mekanik İmalatçılarında, 5'e 4 veya 5'e 5 dizilişle birleştirilir.",
    ),
    "guide.create_circuit.machines.item": ("Material", "Malzeme"),
    "guide.create_circuit.machines.made": ("How it is made", "Nasıl yapılır"),
    "guide.create_circuit.machines.raw.silica": ("Millstone or Electric Grinder: nether quartz", "Değirmen Taşı veya Elektrikli Öğütücü: nether kuvarsı"),
    "guide.create_circuit.machines.raw.silicon": ("Heated Mixer: 4 silica powder, 1 coal", "Isıtılmış Mikser: 4 silika tozu, 1 kömür"),
    "guide.create_circuit.machines.raw.wafer": ("Saw: silicon, 4 at once", "Testere: silisyum, bir seferde 4 tane"),
    "guide.create_circuit.machines.raw.chip": ("On a wafer, twice: etching acid, gold nugget, enameled wire, press", "Silisyum plakaya iki tur: aşındırma asidi, altın parçacığı, emaye tel, pres"),
    "guide.create_circuit.machines.raw.bakelite": ("Heated Mixer: 250 mB molten rosin, coal, planks", "Isıtılmış Mikser: 250 mB sıvı reçine, kömür, tahta"),
    "guide.create_circuit.machines.raw.steel": ("Heated Mixer: 3 iron ingots, 2 coal", "Isıtılmış Mikser: 3 demir külçe, 2 kömür"),
    "guide.create_circuit.machines.raw.wire": ("Spout: copper wire, 50 mB molten rosin", "Musluk: bakır tel, 50 mB sıvı reçine"),
    "guide.create_circuit.machines.raw.core": ("Press: 4 iron sheets, 1 bakelite", "Pres: 4 demir levha, 1 bakalit"),
    "guide.create_circuit.machines.raw.winding": ("Press: 1 laminated core, 4 enameled wires", "Pres: 1 sac paket çekirdek, 4 emaye tel"),
    "guide.create_circuit.machines.raw.brush": ("Press: 2 coal, 2 copper nuggets", "Pres: 2 kömür, 2 bakır parçacığı"),
    "guide.create_circuit.machines.raw.phosphor": ("Heated Mixer: zinc ingot, gunpowder, 2 silica powder, glowstone dust. Makes 4", "Isıtılmış Mikser: çinko külçe, barut, 2 silika tozu, ışıktaşı tozu. 4 tane çıkar"),
    "guide.create_circuit.machines.raw.tube": ("On a glass block: phosphor powder, electron tube, enameled wire, press", "Cam bloğa: fosfor tozu, elektron tüpü, emaye tel, pres"),
    "guide.create_circuit.machines.raw.tone": ("Mechanical Crafters, 3 by 3: picture tube, microchip, 2 logic component kits, 4 iron sheets, glass pane. Makes 2", "Mekanik İmalatçı, 3'e 3: resim tüpü, mikroçip, 2 mantık parça seti, 4 demir levha, cam panel. 2 tane çıkar"),
    "guide.create_circuit.machines.rosin": (
        "The Hydraulic Press runs on oil, and here that is Molten Rosin: stir 4 Rosin Flux in a heated Basin for one bucket.",
        "Hidrolik Pres yağ ile çalışır, burada yağın yerini Sıvı Reçine tutar: ısıtılan bir Hazne'de 4 Reçine karıştırınca bir kova çıkar.",
    ),
    "guide.create_circuit.measure.gauges.h": ("Voltmeter and Ampermeter", "Voltmetre ve Ampermetre"),
    "guide.create_circuit.measure.gauges": (
        "Two gauges that stay where you put them. The Voltmeter goes across: one wire to +, one to −, it lets almost nothing through. The Ampermeter goes into the line: cut one wire and put it in between. Goggles show the exact number, a comparator reads the needle from 0 to 15, and a Display Link writes the value on a board. The scale is not even, so that small values can be read too: 0 to 4000 V and 0 to 40 A.",
        "Koyduğun yerde kalan iki gösterge. Voltmetre paralel bağlanır: bir tel + ucuna, bir tel − ucuna gider, içinden neredeyse hiç akım geçmez. Ampermetre seri bağlanır: tellerden birinin arasına girer. Gözlük tam sayıyı gösterir, karşılaştırıcı ibreyi 0 ile 15 arasında okur, Ekran Bağlantısı değeri panoya yazar. Küçük değerler de okunsun diye skala eşit aralıklı değildir: 0-4000 V ve 0-40 A.",
    ),
    "guide.create_circuit.wiring.ac.h": ("AC and DC", "AC ve DC"),
    "guide.create_circuit.wiring.ac": (
        "Direct current (DC) always flows the same way; batteries give it. In every generator the magnets pass the windings, first with one pole, then with the other, so the current swings back and forth: alternating current (AC). One swing in a second is one hertz. Our generators have 24 pairs of poles: Hz = RPM × 24 / 60, so 125 RPM make 50 Hz as in the socket at home.",
        "Doğru akım (DC) hep aynı yöne akar; bataryalar bunu verir. Her jeneratörde mıknatısların önce bir kutbu, sonra öbürü sargının önünden geçer, bu yüzden akım gidip gelir: alternatif akım (AC). Saniyede bir gidip gelme bir hertzdir. Bizim jeneratörlerde 24 kutup çifti var: Hz = RPM × 24 / 60. Yani 125 RPM, evdeki priz gibi 50 Hz verir.",
    ),
    "guide.create_circuit.wiring.ac.wave": ("Generator", "Jeneratör"),
    "guide.create_circuit.wiring.ac.diodes": ("Four diodes", "Dört diyot"),
    "guide.create_circuit.wiring.ac.flat": ("+ capacitor", "+ kondansatör"),
    "guide.create_circuit.wiring.ac.rectifier": (
        "The Rectifier turns AC into DC. Of its four diodes two pass the current in one half of the wave and two in the other, so it always leaves at +. A capacitor fills the gaps. AC in at the tall terminals, DC out at the low ones.",
        "Doğrultucu AC'yi DC'ye çevirir. Dört diyodundan ikisi dalganın bir yarısını, ikisi öbür yarısını geçirir; akım hep + ucundan çıkar. Aradaki boşlukları kondansatör doldurur. AC yüksek uçlardan girer, DC alçak uçlardan çıkar.",
    ),
    "guide.create_circuit.wiring.ac.peak": (
        "A meter shows the effective voltage of AC, the peak of the wave is 1.41 times higher. The capacitor holds the peak, less 1.4 V for two diodes: 40 V AC become 55 V DC.",
        "Ölçü aleti AC'nin etkin voltajını gösterir, dalganın tepesi bunun 1,41 katıdır. Kondansatör tepe voltajını tutar, iki diyotta da 1,4 V kaybolur: 40 V AC, 55 V DC olur.",
    ),
    "guide.create_circuit.wiring.ac.who": ("Current", "Akım"),
    "guide.create_circuit.wiring.ac.blocks": ("Works with it", "Çalışan bloklar"),
    "guide.create_circuit.wiring.ac.only_ac": ("AC only", "Yalnızca AC"),
    "guide.create_circuit.wiring.ac.only_dc": ("DC only", "Yalnızca DC"),
    "guide.create_circuit.wiring.ac.both": ("Both", "İkisi de"),
    "guide.create_circuit.wiring.ac.list_ac": ("Transformer", "Transformatör"),
    "guide.create_circuit.wiring.ac.list_dc": ("Both batteries, Electric Motor", "İki batarya da, Elektrik Motoru"),
    "guide.create_circuit.wiring.ac.list_both": ("Bulb, Resistor, Electromagnet, Power Socket, switches, meters, electric machines", "Ampul, Direnç, Elektromıknatıs, Elektrik Prizi, anahtarlar, ölçü aletleri, elektrikli makineler"),
    "guide.create_circuit.wiring.ac.honest": (
        "Simpler than in reality: all generators run in step, so you may join them, and there is only one phase, not three. Real power stations need both.",
        "Gerçekten daha basit: bütün jeneratörler aynı anda salınır, yani onları doğrudan birleştirebilirsin. Üç faz yerine de tek faz var. Gerçek santraller ikisiyle de uğraşır.",
    ),
    "guide.create_circuit.wiring.big.h": ("Large generators", "Büyük Jeneratörler"),
    "guide.create_circuit.wiring.big": (
        "The Industrial and the Utility Generator need no Electromagnets but a closed ring of Generator Housing around the shaft, corners included: 8 blocks for the Industrial, 16 for the Utility one. With one block missing they make nothing. Hang the wires on the housing; goggles tell how many blocks are missing. They need a strong shaft: at 128 RPM they take 8,192 and 32,768 SU before they give a single watt.",
        "Endüstriyel Jeneratör ile Santral Jeneratörü'nün çevresine Elektromıknatıs değil, Jeneratör Gövdesi konur. Halka, köşeler dahil tamamen kapanmalıdır: Endüstriyel için 8, Santral için 16 blok. Tek blok eksikse hiç elektrik üretmezler. Telleri gövdeye bağla. Kaç blok eksik olduğunu gözlükle görebilirsin. Güçlü bir şaft isterler: 128 RPM'de daha hiç elektrik vermeden 8.192 ve 32.768 sb harcarlar.",
    ),
    "guide.create_circuit.wiring.big.name": ("Generator", "Jeneratör"),
    "guide.create_circuit.wiring.big.n1": ("Workshop", "Atölye"),
    "guide.create_circuit.wiring.big.n2": ("Industrial", "Endüstriyel"),
    "guide.create_circuit.wiring.big.n3": ("Utility", "Santral"),
    "guide.create_circuit.wiring.big.volts": ("At 128 RPM", "128 RPM'de"),
    "guide.create_circuit.wiring.big.su": ("SU / W", "sb / W"),
    "guide.create_circuit.wiring.big.converter": (
        "Such voltages kill batteries and motors. Hang a Transformer first: 18 turns to 3 turn 256 V AC into 43 V. For a battery put a Rectifier behind it, which stands 1000 V AC and gives up to 13 A. For FE a Power Socket is enough: it takes AC and DC, and up to 3,000 FE per tick at 300 V. Above 300 V hang a High-Voltage Line instead of a cord, or the cord melts.",
        "Bu kadar voltaj bataryaları ve motorları bozar. Önce Transformatör bağla: 18'e 3 sarım 256 V AC'yi 43 V'a indirir. Batarya için arkasına Doğrultucu koy; 1000 V AC'ye kadar dayanır, en fazla 13 A verir. FE için Elektrik Prizi yeter: AC de DC de alır, 300 V'ta tick başına 3.000 FE'ye kadar verir. 300 V'un üstünde kordon yerine Yüksek Gerilim Hattı çek, yoksa kordon erir.",
    ),
    "guide.create_circuit.wiring.big.danger": (
        "Batteries, motors, magnets, sockets, cords and wires stand 300 V. Above that they spark and smoke, then burn; from 900 V on they explode. At twice the voltage you have eight seconds. A Workshop Generator never gets that far.",
        "Batarya, motor, mıknatıs, priz, kordon ve tel 300 V'a dayanır. Üstüne çıkarsan önce kıvılcım ve duman çıkarır, sonra yanar; 900 V'tan sonra patlar. İki kat voltajda sekiz saniyen vardır. Atölye Jeneratörü bu voltajlara hiç çıkamaz.",
    ),
    "guide.create_circuit.wiring.h3": ("Motors and magnets", "Motorlar ve Mıknatıslar"),
    "guide.create_circuit.wiring.motor": (
        "The Electric Motor needs DC. Hold right-click on its panel to set speed and direction, up to 128 RPM. It needs 40 V for full speed, one battery is enough; with less it turns slower. Swap + and − and it turns the other way. Each Electromagnet adds its first strength once more. It uses current only for the work it does.",
        "Elektrik Motoru DC ister. Panelinde sağ tıka basılı tutup hızını ve yönünü ayarla, en fazla 128 RPM. Tam hız için 40 V gerekir, bir batarya yeter; voltaj düşerse yavaşlar. + ile − tellerini değiştirirsen ters döner. Her Elektromıknatıs, motora başlangıç gücü kadar güç ekler. Motor yalnızca yaptığı iş kadar elektrik harcar.",
    ),
    "guide.create_circuit.wiring.magnet": (
        "Without wires an Electromagnet runs on the machine it touches. Give it wires of its own and a circuit can control the strength. Standing alone it pulls dropped items to its pole, up to 6 blocks.",
        "Tel bağlamazsan Elektromıknatıs, değdiği makineden beslenir. Kendi tellerini bağlarsan gücünü bir devreyle ayarlayabilirsin. Tek başına duran bir mıknatıs, 6 bloğa kadar yerdeki eşyaları ucuna çeker.",
    ),
    "guide.create_circuit.wiring.h4": ("Switching and connecting", "Açıp Kapatmak ve Bağlamak"),
    "guide.create_circuit.wiring.contactor": (
        "The Contactor is a switch for both wires that redstone can work: click it, or give it a signal from a circuit board. So a small signal switches a big machine, as in a real factory.",
        "Kontaktör, redstone ile de çalışan bir şalterdir ve iki teli birden açıp kapatır. Üstüne tıkla ya da devre kartından sinyal ver. Böylece küçük bir sinyal büyük bir makineyi yönetir, gerçek fabrikalarda da böyledir.",
    ),
    "guide.create_circuit.wiring.fuse": (
        "The Fuse Box protects. At 16 A it cuts both wires before one melts; sneak and click to choose another current, and a voltage too. It stays off until you click it.",
        "Sigorta Kutusu korur. Akım 16 A'ya ulaşınca, tel erimeden iki teli birden keser. Eğilip tıklarsan bu sınırı değiştirebilir, voltaj sınırı da koyabilirsin. Sen tıklayana kadar kapalı kalır.",
    ),
    "guide.create_circuit.wiring.socket": (
        "The Power Socket joins wires and FE. On a rack, board or machine of another mod it feeds that block, from AC or DC; on a Dynamo or another mod's generator it feeds the wires with 60 V DC.",
        "Elektrik Prizi, teller ile FE arasında köprüdür. Kasaya, karta veya başka bir modun makinesine takarsan onu besler; AC de DC de olur. Dinamoya veya başka bir modun jeneratörüne takarsan telleri 60 V DC ile besler.",
    ),
    "guide.create_circuit.wiring.h5": ("When it does not work", "Çalışmıyorsa"),
    "guide.create_circuit.wiring.t1": ("0 V", "0 V"),
    "guide.create_circuit.wiring.t1.d": ("One of the two wires is missing, or a Contactor or Fuse Box is open.", "İki telden biri eksik ya da Kontaktör veya Sigorta Kutusu kapalı."),
    "guide.create_circuit.wiring.t2": ("Battery not charging", "Batarya dolmuyor"),
    "guide.create_circuit.wiring.t2.d": (
        "It needs DC: put a Rectifier behind the Generator. If there is one, the voltage is too low: turn faster or add a magnet. Each magnet also takes about 700 SU.",
        "DC ister: jeneratörün arkasına Doğrultucu bağla. Varsa voltaj düşüktür; hızlandır ya da mıknatıs ekle. Her mıknatıs yaklaşık 700 sb harcar.",
    ),
    "guide.create_circuit.wiring.t3": ("Wire smokes", "Tel tütüyor"),
    "guide.create_circuit.wiring.t3.d": ("More than 20 A. Hang a second wire next to it, or look for + touching −.", "20 A'dan fazla geçiyor. Yanına ikinci bir tel çek ya da + ile −'nin birbirine değdiği yeri bul."),
    "guide.create_circuit.wiring.t5": ("Sparks and hissing", "Kıvılcım ve cızırtı"),
    "guide.create_circuit.wiring.t5.d": (
        "More than 300 V on a wire or on something small. Switch off at once; use a High-Voltage Line and a Transformer.",
        "Tele ya da küçük bir bloğa 300 V'tan fazla geliyor. Hemen kapat; Yüksek Gerilim Hattı ve Transformatör kullan.",
    ),
    "guide.create_circuit.wiring.t4": ("Bulb burnt out", "Ampul yandı"),
    "guide.create_circuit.wiring.t4.d": ("More than 80 V. A full Workshop Battery does not hold the voltage down: take a magnet away or turn slower. Repair the bulb with a copper nugget.", "80 V'tan fazla geldi. Dolu batarya voltajı tutmaz: bir mıknatısı çıkar ya da yavaşlat. Ampulü Bakır Parçası ile tamir et."),

    # 4. Redstone
    "guide.create_circuit.rs.h1": ("Redstone & Board Sides", "Redstone ve Kart Yüzleri"),
    "guide.create_circuit.rs.intro": (
        "Every redstone part picks a side relative to looking straight at the front of the mounted board, so the same circuit works on walls, floors and ceilings.",
        "Yönler, karta önden baktığın hale göredir. Bu yüzden aynı devre duvarda da yerde de tavanda da aynı şekilde çalışır.",
    ),
    "guide.create_circuit.rs.any": ("Auto: reads strongest neighbour / drives all sides", "Girişte en güçlü sinyali okur, çıkışta her yöne verir"),
    "guide.create_circuit.rs.back": ("The block the board is mounted on", "Kartın takılı olduğu blok"),
    "guide.create_circuit.rs.lr": ("Left or right edge when facing the board", "Karta bakarken solda veya sağda kalan kenar"),
    "guide.create_circuit.rs.tb": ("Upper or lower edge of the board", "Kartın üst veya alt kenarı"),
    "guide.create_circuit.rs.front": ("The space directly in front of the board", "Kartın hemen önündeki blok"),
    "guide.create_circuit.rs.analog": (
        "Use rs_in / rs_out for 1-bit on/off signals, or rs_ain / rs_aout for 4-bit analog redstone strength (0-15).",
        "Yalnızca var/yok bilgisi için rs_in ve rs_out, sinyalin gücü (0-15) önemliyse rs_ain ve rs_aout kullan.",
    ),
    "guide.create_circuit.rs.demo": ("Live Demo: Two-Key Door (click both inputs!)", "Canlı dene: Çift Anahtarlı Kapı (iki girişe de tıkla)"),

    # 5. Sensors
    "guide.create_circuit.sens.h1": ("10 Sensor Modes", "Sensörün 10 Modu"),
    "guide.create_circuit.sens.intro": (
        "A Sensor part reads a neighbouring block (or the mounted block on ANY) every 4 ticks as a number: percentages go from 0 to 100, everything else from 0 to 255. Works with Create and any NeoForge capability mod.",
        "Sensör, yanındaki bloğu saniyede beş kez okur ve bir sayı verir: yüzdeler 0-100, ötekiler 0-255 arasıdır. Yüz seçmezsen önce kartın takılı olduğu bloğa bakar. Create ile ve eşya, sıvı ya da enerji depolayan hemen her modla çalışır.",
    ),
    "guide.create_circuit.sens.items": ("Inventory fill percentage", "Deponun yüzde kaçı dolu"),
    "guide.create_circuit.sens.fluid": ("Fluid tank fill percentage", "Tankın yüzde kaçı dolu"),
    "guide.create_circuit.sens.energy": ("FE energy buffer percentage", "Enerjinin yüzde kaçı dolu"),
    "guide.create_circuit.sens.speed": ("Create shaft speed (abs RPM)", "Şaftın hızı (yönü fark etmez)"),
    "guide.create_circuit.sens.stress": ("Stress Gauge load percentage", "Gerilimölçer'deki yük yüzdesi"),
    "guide.create_circuit.sens.comp": ("Vanilla comparator signal", "Karşılaştırıcının vereceği sinyal"),
    "guide.create_circuit.sens.rev": ("1 if Create shaft spins reversed", "Şaft ters dönüyorsa 1"),
    "guide.create_circuit.sens.count": ("Total item count (capped at 255)", "Kaç eşya var (en fazla 255)"),
    "guide.create_circuit.sens.light": ("Local block light level", "Kartın bulunduğu yerdeki ışık"),
    "guide.create_circuit.sens.volt": ("Voltage from TFMG / Power Grid", "Copperlogic, TFMG ve Power Grid voltajı"),
    "guide.create_circuit.sens.h2": ("Controlling Machine Speed", "Makinelerin Hızını Ayarlamak"),
    "guide.create_circuit.sens.speedout": (
        "Mount a board next to a Create Rotation Speed Controller and wire a speed_out part: RPM sets target speed (0-255) and REV flips direction.",
        "Kartı bir Dönüş Hızı Denetleyici'nin yanına tak ve speed_out parçasını kullan. RPM girişi hızı (0-255), REV girişi yönü belirler.",
    ),
    "guide.create_circuit.sens.demo": ("Live Demo: Speed Dial (click or scroll the dial)", "Canlı dene: Hız Kadranı (tıkla veya tekerleği çevir)"),

    # 6. Links
    "guide.create_circuit.links.h1": ("Wireless Redstone Links", "Kablosuz Redstone Bağlantıları"),
    "guide.create_circuit.links.intro": (
        "Link parts join Create's native Redstone Link network directly, so a board can talk wirelessly to Create Redstone Links, Link Controllers and other boards.",
        "Kablosuz parçalar doğrudan Create'in Redstone Bağlantısı ağına katılır. Böylece kartın, uzaktaki Redstone Bağlantılarıyla, Kumandalarla ve diğer kartlarla kablo çekmeden haberleşir.",
    ),
    "guide.create_circuit.links.in": ("Receives wireless signal (Y=on/off, S=0-15)", "Kablosuz sinyali alır (Y=var/yok, S=0-15)"),
    "guide.create_circuit.links.out": ("Transmits full strength (15) when A is high", "A 1 iken tam güçte (15) sinyal gönderir"),
    "guide.create_circuit.links.aout": ("Transmits 4-bit analog strength (0-15)", "0-15 arası güçte sinyal gönderir"),
    "guide.create_circuit.links.h2": ("Choosing a Frequency", "Frekans Nasıl Seçilir"),
    "guide.create_circuit.links.freq": (
        "A frequency is two items, as in the two slots of a Create Redstone Link. Select the part, click a slot and type the first letters of an item, then choose it from the list. X empties a slot.",
        "Create'teki gibi frekans iki eşyadan oluşur. Parçayı seç, bir yuvaya tıkla, eşyanın ilk harflerini yaz ve listeden seç. X yuvayı boşaltır.",
    ),
    "guide.create_circuit.links.tip": (
        "Tip: Any mod that connects to Create's Redstone Link network (including Create: Better Computer wireless modules) can exchange signals with your circuits.",
        "İpucu: Create'in Redstone Bağlantısı ağını kullanan her mod devrelerinle haberleşebilir. Create: Better Computer'ın kablosuz modülleri de buna dahil.",
    ),

    # 7. Automation
    "guide.create_circuit.auto.h1": (
        "A Full Production Line",
        "Eksiksiz Bir Üretim Hattı",
    ),
    "guide.create_circuit.auto.intro": (
        "Two Basins print and etch, then a Belt carries the boards under three Deployers. Leave the design in the first Basin and feed plates to mass-produce identical boards:",
        "İki Hazne baskıyı ve aşındırmayı yapar, sonra bir Kayış kartları üç Konuşlandırıcı'nın altından geçirir. Tasarımı ilk Hazne'de bırak; plaka verdiğin sürece aynı karttan üretilir:",
    ),
    "guide.create_circuit.auto.d1": ("Stamps pattern; Printed Design is kept!", "Deseni basar, Basılı Tasarım harcanmaz"),
    "guide.create_circuit.auto.d2": (
        "Pipe acid in, pump Spent Acid out",
        "Asit boruyla gelsin, atığı pompayla çek",
    ),
    "guide.create_circuit.auto.d3": ("Drills holes; Hand Drill takes 1 damage", "Delikleri açar, El Matkabı 1 kullanım harcar"),
    "guide.create_circuit.auto.d4": ("Fits parts matching the board's tier", "Kartın istediği Parça Seti'ni takar"),
    "guide.create_circuit.auto.d5": ("Solders board; ready to mount or rack", "Lehimler, kart kullanıma hazır olur"),
    "guide.create_circuit.auto.h2": ("Component Kit Tiers", "Hangi Parça Seti?"),
    "guide.create_circuit.auto.kits": (
        "The tooltip on a Printed Design shows which kit it needs: Basic (simple switches/gates), Logic (medium circuits & memory) or Advanced (large boards & processors).",
        "Gereken seti Basılı Tasarım'ın açıklamasında görürsün: Temel (basit anahtar ve kapılar), Mantık (orta boy devreler ve bellek) veya Gelişmiş (büyük kartlar ve işlemciler).",
    ),

    # 8. Logic gates
    "guide.create_circuit.gates.h1": ("Logic Gates & Truth Tables", "Mantık Kapıları"),
    "guide.create_circuit.gates.intro": (
        "Digital signals are 0 (low) or 1 (high). Active traces glow bright amber and draw thicker so state never relies on colour alone.",
        "Bir telde ya 0 (yok) ya da 1 (var) bulunur. 1 taşıyan izler parlak turuncu yanar ve daha kalın çizilir, böylece renkleri ayırt edemesen de farkı görürsün.",
    ),
    "guide.create_circuit.gates.wide": (
        "For 8-bit buses, use not8, and8, or8, xor8, mux8 and tri-state buffers (tri / tri8) to let multiple drivers share one bus without shorting.",
        "8 bitlik hatlar için not8, and8, or8, xor8 ve mux8 var. Aynı hatta birden fazla parça yazacaksa, kısa devre olmaması için üç durumlu tampon (tri / tri8) kullan.",
    ),
    "guide.create_circuit.gates.demo1": ("Live Demo: Switch Lock (try 1-0-1!)", "Canlı dene: Anahtarlı Kilit (şifre 1-0-1)"),
    "guide.create_circuit.gates.demo2": ("Live Demo: 1-Bit NAND Register (data + write)", "Canlı dene: NAND'den 1 Bitlik Yazmaç (veri + yaz)"),

    # 9. Memory
    "guide.create_circuit.mem.h1": ("Memory, Flip-Flops & Clocks", "Bellek, Flip-Flop ve Saat"),
    "guide.create_circuit.mem.intro": (
        "Sequential parts remember state across ticks. Edge-triggered parts (dff, reg8, counter8, ram) update cleanly on the rising edge of CLK without racing.",
        "Bu parçalar değeri aklında tutar. dff, reg8, counter8 ve ram yalnızca CLK 0'dan 1'e geçtiği anda değişir. Bu sayede hepsi aynı anda, birbirine karışmadan güncellenir.",
    ),
    "guide.create_circuit.mem.latch": ("1-bit SR latch / T flip-flop (toggles on T)", "SR mandalı / her T'de yer değiştiren flip-flop"),
    "guide.create_circuit.mem.dff": ("D flip-flop: captures D on rising CLK", "CLK 0'dan 1'e geçince D'yi saklar"),
    "guide.create_circuit.mem.reg": ("8-bit register & 8-bit loadable counter", "8 bitlik yazmaç ve 8 bitlik sayaç"),
    "guide.create_circuit.mem.ram": ("4 KB ROM & RAM (8-bit A + 4-bit page PG)", "4 KB ROM ve RAM (8 bit A + 4 bit sayfa PG)"),
    "guide.create_circuit.mem.time": ("Periodic clock, signal delay and one-shot pulse", "Saat, gecikme ve tek darbe"),
    "guide.create_circuit.mem.fastclock": (
        "Fast Clocks: Positive clock parameters count game ticks per half-period. Negative values (-1 to -64) run up to 64 full clock cycles per game tick for CPUs!",
        "Hızlı saatler: Artı değer, saatin kaç tick'te bir yer değiştireceğini söyler. Eksi değerler (-1 ile -64) işlemciler içindir ve bir tick'e 64 tura kadar sığdırır.",
    ),
    "guide.create_circuit.mem.demo": ("Live Demo: Blinker (enable the clock!)", "Canlı dene: Flaşör (saati aç)"),

    # 10. Custom chips
    "guide.create_circuit.chips.h1": ("Custom Chips & Hierarchy", "Kendi Çiplerin"),
    "guide.create_circuit.chips.intro": (
        "Any saved design with pin parts can be packaged and placed inside another circuit as a single reusable chip. That is how a 1-bit full adder becomes a 4-bit or 8-bit adder.",
        "İçinde çip girişi ve çıkışı olan her tasarımı çip yapıp başka devrelerde tek parça olarak kullanabilirsin. 1 bitlik toplayıcıdan 4 ve 8 bitlik toplayıcılar böyle kurulur.",
    ),
    "guide.create_circuit.chips.pins": (
        "Place pin_in / pin_in4 / pin_in8 for inputs and pin_out / pin_out4 / pin_out8 for outputs, and give each pin a clear label. Pins appear on the chip package ordered top-to-bottom, then left-to-right.",
        "Girişler için pin_in, pin_in4, pin_in8, çıkışlar için pin_out, pin_out4, pin_out8 koy ve hepsine anlaşılır bir ad ver. Çipin üstünde yukarıdan aşağıya, sonra soldan sağa dizilirler.",
    ),
    "guide.create_circuit.chips.limits": (
        "Designs are stored once by content hash so copies never bloat your save file. Self-referential chips are blocked; maximum nesting depth is 12 and maximum expanded parts is 24,000.",
        "Aynı tasarımdan yüzlerce kart olsa da dünyada bir kez saklanır, kayıt dosyan şişmez. Bir çip kendini içeremez. En fazla 12 kat iç içe çip ve toplam 24.000 parça kullanabilirsin.",
    ),
    "guide.create_circuit.chips.h2": ("Sharing Designs", "Tasarımlarını Paylaş"),
    "guide.create_circuit.chips.share": (
        "Use Export / Import in the Engineer's Table to copy designs as compact CC3:... text strings and share them with friends or between worlds. Save File and Open File do the same with a .txt file.",
        "Mühendis Masası'ndaki Dışa Aktar, tasarımını CC3:... diye başlayan kısa bir metin olarak kopyalar. Bunu arkadaşına gönder ya da başka bir dünyada İçe Aktar ile aç. Dosya Yaz ve Dosya Aç aynısını bir .txt dosyasıyla yapar.",
    ),

    # 11. Buses & Racks
    "guide.create_circuit.bus.h1": ("Buses, Racks & Ribbon Cable", "Kasalar ve Şerit Kablo"),
    "guide.create_circuit.bus.rack": (
        "Circuit Rack holds up to 8 soldered boards sharing one 200,000 FE energy buffer and one bus. Right-click a slot with a finished board to insert it, right-click empty-handed to inspect, or Shift+right-click to remove.",
        "Kart Kasası 8 bitmiş kart alır. Kartlar 200.000 FE'lik ortak depoyu ve aynı veri kanallarını kullanır. Takmak için kartla, incelemek için boş elle, çıkarmak için Shift basılıyken sağ tıkla.",
    ),
    "guide.create_circuit.bus.cable": (
        "Ribbon Cable links Racks, Boards, Screens, Keyboards and Interface Modules into a single network (up to 1,024 blocks) carrying 16 channels of 8-bit data (bus_in / bus_out, channels 0-15).",
        "Şerit Kablo kasaları, kartları, ekranları, klavyeleri ve Arayüz Modüllerini birbirine bağlar (en fazla 1.024 blok). İçinden 16 kanal geçer, her kanal 0-255 arası bir sayı taşır. Kartta bus_in okur, bus_out yazar.",
    ),
    "guide.create_circuit.bus.h2": ("Interface Modules", "Arayüz Modülleri"),
    "guide.create_circuit.bus.module": (
        "Place an Interface Module pointing at a distant chest, tank, motor or speed controller, right-click to choose a mode (all 11 sensor modes plus Redstone In/Out and Speed Out) and a bus channel.",
        "Arayüz Modülü'nü uzaktaki bir sandığa, tanka, motora veya hız denetleyicisine tak. Sağ tıklayıp ne yapacağını (11 sensör modu, redstone giriş/çıkış, hız çıkışı) ve hangi kanalı kullanacağını seç.",
    ),
    "guide.create_circuit.bus.h3": ("Gauge, Speaker and Remote", "Gösterge, Hoparlör ve Kumanda"),
    "guide.create_circuit.bus.gauge": (
        "Fix a Gauge to a tank, a shaft, a battery or a sensor of Create: Aeronautics and choose what it shows. For a tank far away, put an Interface Module on the tank and let the Gauge show the same channel of the Ribbon Cable. It can also show the strength on a Redstone Link frequency. A comparator reads the needle.",
        "Gösterge'yi bir tanka, mile, bataryaya ya da Create: Aeronautics sensörüne tak ve neyi göstereceğini seç. Tank uzaktaysa tanka bir Arayüz Modülü koy, Gösterge'de de Şerit Kablo'nun aynı kanalını seç. Kablosuz bir frekanstaki sinyal gücünü de gösterebilir. Karşılaştırıcı ibreyi okur.",
    ),
    "guide.create_circuit.bus.gauge_panel": (
        "The Gauge Panel has three dials and is flat, so it fits on a wall, the floor or directly on a tank. The large dial has a red and a black needle, each small one a red needle. Right-click a dial to choose what its needle shows. On a tank the red needle in the middle shows the tank at once. A board can move all four needles through one Ribbon Cable, each on a channel of its own. A comparator reads the red needle in the middle.",
        "Gösterge Paneli'nde üç kadran var ve panel incedir: duvara, yere ya da doğrudan bir tankın üstüne takılır. Büyük kadranda kırmızı ve siyah iki ibre, küçüklerde birer kırmızı ibre bulunur. İbrenin neyi göstereceğini seçmek için kadrana sağ tıkla. Tanka takınca ortadaki kırmızı ibre hemen tankı gösterir. Bir kart tek Şerit Kablo ile dört ibreyi de oynatabilir, her biri ayrı kanalda olur. Karşılaştırıcı ortadaki kırmızı ibreyi okur.",
    ),
    "guide.create_circuit.bus.speaker": (
        "The Speaker plays the sounds of note blocks. Both inputs are on its back: Ribbon Cable at the bottom, and above it the two wires for its power, 12 V or more, AC or DC. A board sends the note with bus_out: 1 to 25 from low to high, 0 is silence. To play the same note twice, send 0 in between. Right-click it for the instrument, the channel and how far it is heard. With Next Channel the board chooses the instrument too, 0 to 15 on the channel after it.",
        "Hoparlör nota bloklarının seslerini çalar. İki girişi de arkasındadır: altta Şerit Kablo, üstünde elektrik için iki tel. En az 12 V ister, AC de olur DC de. Kart notayı bus_out ile gönderir: 1 ile 25 arası, kalından inceye. 0 sessizliktir. Aynı notayı iki kez çalmak için araya 0 koy. Sağ tıklayıp çalgıyı, kanalı ve ne kadar uzaktan duyulacağını seç. Sonraki Kanal'ı seçersen çalgıyı da kart belirler, bir sonraki kanalda 0 ile 15 arası.",
    ),
    "guide.create_circuit.bus.remote": (
        "The One-Button Remote is a cheap Linked Controller with a single button. Click a Redstone Link with it to take over its frequency, then hold right click to send. Sneak and right-click to choose the frequency yourself, or to make the button switch on and off. A click on a Gauge gives the Gauge that frequency.",
        "Tek Tuşlu Kumanda, Create'in Kumanda'sının ucuz ve tek tuşlu halidir. Frekansını almak için bir Redstone Bağlantısı'na tıkla, sinyal göndermek için sağ tıkı basılı tut. Eğilip sağ tıklarsan frekansı kendin seçer, düğmeyi aç/kapat haline getirebilirsin. Bir Gösterge'ye tıklarsan o frekansı Gösterge'ye verir.",
    ),
    "guide.create_circuit.bus.tip": (
        "Bus channels update with a clean 1-tick pipeline so block tick order never causes glitches. Multiple writers on the same channel are combined with bitwise OR.",
        "Kanala yazılan değer bir tick sonra okunur, blokları hangi sırayla koyduğun fark etmez. Aynı kanala birkaç kart yazarsa değerler bit bit OR ile birleşir.",
    ),

    # 12. Screens & Keyboard
    "guide.create_circuit.scr.h1": ("Screens & Keyboard", "Ekranlar ve Klavye"),
    "guide.create_circuit.scr.multi": (
        "Place Screen blocks touching in any rectangle up to 8x8 to form one large display, connected to a Board or Rack by Ribbon Cable (or touching directly).",
        "Ekran bloklarını dikdörtgen olacak şekilde yan yana koy (en fazla 8x8), tek büyük ekran olsunlar. Karta veya kasaya bitişik koy ya da Şerit Kablo ile bağla.",
    ),
    "guide.create_circuit.scr.term": ("ASCII text; supports \\n newline, \\b backspace, \\f clear", "Yazı ekranı; \\n alt satıra geçer, \\b siler, \\f temizler"),
    "guide.create_circuit.scr.pix": ("Monochrome bitmap; write pixel at (X, Y) with ON & WR", "Çizim ekranı; (X, Y) noktasını ON ve WR ile yazar"),
    "guide.create_circuit.scr.kb": ("Right-click Keyboard block to type; pulses STB per key", "Yazmak için Klavye'ye sağ tıkla; her tuşta STB bir kez açılır"),
    "guide.create_circuit.scr.switch": (
        "Multiple screens on one network? Right-click any Screen block with an empty hand to cycle which terminal or pixel part it displays.",
        "Aynı ağda birkaç kart ekrana yazıyorsa, Ekran'a boş elle sağ tıklayarak hangisinin görüneceğini seçersin.",
    ),

    "guide.create_circuit.scr.program": (
        "Sneak and right-click a Screen with an empty hand to write the program of the board behind the picture. Code, frequencies and other settings can also be changed on the board itself or in a Rack: open the card and click a part. The board then starts again. The design on your table stays as it was.",
        "Ekrana eğilip boş elle sağ tıklarsan görüntüyü çizen kartın programını yazarsın. Kodu, frekansı ve diğer ayarları kartın üstünde ya da Kasa'da da değiştirebilirsin: kartı aç, parçaya tıkla. Kaydedince kart baştan başlar. Masandaki tasarım değişmez.",
    ),

    # 13. Processor & Assembly
    "guide.create_circuit.cpu.h1": ("The 8-Bit Processor (MCU)", "8 Bitlik İşlemci (MCU)"),
    "guide.create_circuit.cpu.arch": (
        "8 registers (r0-r7), 256 bytes RAM, up to 2,048 16-bit instructions (4 KB ROM), 16-deep call stack, Zero (Z) and Carry (C) flags, and a 256-byte .data page at 0xF00.",
        "8 yazmaç (r0-r7), 256 bayt RAM ve 2.048 komutluk yer (4 KB ROM) var. Alt programlar 16 kat iç içe çağrılabilir. Sıfır (Z) ve Elde (C) bayrakları bulunur. Sabit veriler, 0xF00 adresindeki 256 baytlık .data sayfasında durur.",
    ),
    "guide.create_circuit.cpu.ports": (
        "Ports: IN0, IN1 (8-bit inputs), RUN (enable), RST (reset) -> OUT0, OUT1, OUT2 (8-bit outputs) and STB (automatically pulses high on every write to OUT2 for terminals/pixels).",
        "Girişler: IN0, IN1 (8 bit), RUN (çalıştır), RST (baştan başlat). Çıkışlar: OUT0, OUT1, OUT2 (8 bit) ve STB. OUT2'ye her yazdığında STB kendiliğinden bir kez açılır; ekranlar bunu bekler.",
    ),
    "guide.create_circuit.cpu.h2": ("Complete Instruction Set", "Bütün Komutlar"),
    "guide.create_circuit.asm.mov": ("Copy register or immediate (0-255) into r", "Bir yazmacı veya sayıyı (0-255) r'ye koyar"),
    "guide.create_circuit.asm.add": ("Add, add with carry, subtract (sets Z, C)", "Toplama, eldeli toplama, çıkarma (Z ve C değişir)"),
    "guide.create_circuit.asm.bit": ("Bitwise AND, OR, XOR (imm/reg) and NOT r", "Bit bit AND, OR, XOR ve NOT r"),
    "guide.create_circuit.asm.mul": ("Unsigned multiply, divide, modulo (reg only)", "Çarpma, bölme, kalan (yalnızca yazmaçlarla)"),
    "guide.create_circuit.asm.shift": ("+1, -1, shift left / shift right by 1", "1 artır, 1 azalt, bitleri 1 sola / sağa kaydır"),
    "guide.create_circuit.asm.cmp": ("Compare r with v/r (updates Z and C only)", "r'yi v/r ile karşılaştırır (yalnızca Z ve C değişir)"),
    "guide.create_circuit.asm.mem": ("Load / store RAM at [addr] or [reg]", "RAM'den [adres] veya [yazmaç] ile okur / yazar"),
    "guide.create_circuit.asm.lpm": ("Load byte from .data page at [reg]", ".data sayfasındaki [yazmaç] sıradaki baytı okur"),
    "guide.create_circuit.asm.io": ("in r, 0..1 / out 0..2, r (out 2 pulses STB)", "in r, 0..1 / out 0..2, r (out 2, STB'yi de açar)"),
    "guide.create_circuit.asm.jmp": ("Jump always / Z=1(je) / Z=0(jne) / C=1(jb) / C=0(jae)", "Atla: her zaman / Z=1(je) / Z=0(jne) / C=1(jb) / C=0(jae)"),
    "guide.create_circuit.asm.call": ("Call subroutine / return from subroutine", "Alt programa git / geri dön"),
    "guide.create_circuit.asm.sys": ("Sleep N ticks / random byte / no-op / halt", "N tick bekle / rastgele sayı / hiçbir şey yapma / dur"),
    "guide.create_circuit.cpu.directives": (
        "Directives: .const NAME val, label: .data \"TEXT\", 10, 0, hex (0xFF), binary (0b1010), char ('A'), and ; comments.",
        "Yazım: .const AD değer, etiket: .data \"YAZI\", 10, 0. Sayılar hex (0xFF), ikili (0b1010) veya harf ('A') olabilir. ; işaretinden sonrası nottur.",
    ),

    # 14. Building a computer from gates
    "guide.create_circuit.comp.h1": ("From NAND Gates to an 8-Bit CPU", "NAND Kapısından İşlemciye"),
    "guide.create_circuit.comp.intro": (
        "You never have to use the ready-made MCU. Every building block of a real computer can be wired from logic gates and packaged into chips, step by step:",
        "Hazır işlemciyi kullanmak zorunda değilsin. Gerçek bir bilgisayarın bütün parçalarını kapılardan kendin kurabilir, adım adım çipe dönüştürebilirsin:",
    ),
    "guide.create_circuit.comp.s1": ("Store 1 bit using 5 NAND gates", "5 NAND kapısıyla 1 bit sakla"),
    "guide.create_circuit.comp.s2": ("Add 1 bit with carry, then chain 4 into adder4", "1 biti eldeyle topla, dördünü bağla: adder4"),
    "guide.create_circuit.comp.s3": ("Add, subtract, AND or OR one bit; eight make gate_alu", "Bir bitle topla, çıkar, AND veya OR yap; sekizi gate_alu olur"),
    "guide.create_circuit.comp.s4": ("Memory that changes only on the clock edge; eight make register8", "Yalnızca saat açılınca değişen bellek; sekizi register8 olur"),
    "guide.create_circuit.comp.s5": ("Count through the program and jump", "Programda ilerle ve istediğin yere atla"),
    "guide.create_circuit.comp.s6": ("Put the chips together: a processor made of gates", "Çipleri birleştir: tamamen kapılardan bir işlemci"),
    "guide.create_circuit.comp.s7": ("The same idea with ready registers, ROM and RAM", "Aynısının hazır yazmaç, ROM ve RAM ile yapılmışı"),
    "guide.create_circuit.comp.tip": (
        "Load the Processor from Gates example: its registers, ALU, program counter and decoder are chips you can open down to single gates. Its program is eight constants, so change them to write your own!",
        "Kapılardan İşlemci örneğini aç. Yazmaçları, ALU'su, program sayacı ve kod çözücüsü, içini tek tek kapılara kadar açabildiğin çiplerdir. Programı sekiz sabit sayıdan oluşur. Onları değiştirip kendi programını yaz!",
    ),

    # 15. Other mods
    "guide.create_circuit.compat.h1": ("Working with Other Mods", "Diğer Modlarla Birlikte"),
    "guide.create_circuit.compat.intro": (
        "Create: Copperlogic only requires Create, and automatically integrates with other mods when installed:",
        "Copperlogic'in çalışması için yalnızca Create gerekir. Aşağıdaki modlar da kuruluysa kendiliğinden onlarla birlikte çalışır:",
    ),
    "guide.create_circuit.compat.bc": ("Wireless exchange via Create Redstone Links (link_in / link_out)", "Create'in Redstone Bağlantısı üzerinden kablosuz haberleşir (link_in / link_out)"),
    "guide.create_circuit.compat.cc": ("Lua: read and write the bus, set data_in channels and front panel parts", "Lua ile kanalları okuyup yazar, data_in'e ve karttaki düğmelere değer verirsin"),
    "guide.create_circuit.compat.dl": ("Show terminal text on Create Display Boards, or send any display source to a Circuit Screen", "Ekran yazılarını Tabela Ekran'a, Create'in ekran kaynaklarını da Ekran bloğuna aktarırsın"),
    "guide.create_circuit.compat.elec": ("FE power input + live VOLTAGE sensor mode (0-255 V)", "Kartlara FE verir, voltajı sensörle okunur (0-255 V)"),
    "guide.create_circuit.compat.cap": ("Any NeoForge ItemHandler, FluidHandler or EnergyStorage mod", "Eşya, sıvı veya enerji depolayan bütün NeoForge modları"),

    # 16. Troubleshooting
    "guide.create_circuit.trb.h1": ("Board Status Messages", "Kart Ne Diyor?"),
    "guide.create_circuit.trb.ok": ("Board is powered and simulating normally.", "Her şey yolunda, kart çalışıyor."),
    "guide.create_circuit.trb.nopower": ("Needs FE! Connect a Workshop Dynamo or FE cable.", "FE gerekiyor. Atölye Dinamosu veya FE kablosu bağla."),
    "guide.create_circuit.trb.missing": ("Design ID not found in world library; re-save on Table.", "Tasarım bu dünyada kayıtlı değil. Masada yeniden kaydet."),
    "guide.create_circuit.trb.broken": ("Design has compile errors; inspect in Engineer's Table.", "Tasarımda hata var. Mühendis Masası'nda açıp düzelt."),
    "guide.create_circuit.trb.overload": ("Exceeded per-tick evaluation limit; slow down fast clocks.", "Bir tick'e sığmayacak kadar iş var. Hızlı saatleri yavaşlat."),
    "guide.create_circuit.trb.osc": ("Unclocked feedback loop toggling endlessly; add a DFF.", "Bir çıkış kendi girişine dönüp durmadan değişiyor. Araya DFF koy."),
    "guide.create_circuit.trb.unsold": ("Fit a Component Kit and solder before placing/running.", "Takmadan önce Parça Seti ekle ve lehimle."),

    "guide.create_circuit.trb.h2": ("Design Rule Errors (Netlist Issues)", "Tasarım Hataları"),
    "guide.create_circuit.iss.short": ("Two non-tristate outputs drive the same net; split or use tri.", "Aynı hatta iki çıkış bağlı. Ayır ya da tri/tri8 kullan."),
    "guide.create_circuit.iss.width": ("Mixed wire widths (1/4/8-bit); use split/merge/nibbles.", "1, 4 ve 8 bitlik hatlar karışmış. Araya split/merge koy."),
    "guide.create_circuit.iss.mchip": ("Referenced custom chip is missing from the library.", "Kullandığın çip bu dünyada kayıtlı değil."),
    "guide.create_circuit.iss.minner": ("A chip inside another chip is missing.", "Bir çipin içinde kullanılan çip kayıtlı değil."),
    "guide.create_circuit.iss.big": ("Exceeded 12 nesting levels or 24,000 expanded parts.", "12 kat iç içe çip veya 24.000 parça sınırı aşıldı."),
    "guide.create_circuit.iss.open": ("Warning: an input pin has no driver (reads 0).", "Uyarı: bir girişe hiçbir şey bağlı değil, 0 sayılıyor."),

    "guide.create_circuit.trb.h3": ("Server Configuration (Config)", "Sunucu Ayarları"),
    "guide.create_circuit.cfg.power": ("Toggle whether large circuits require FE (default: true).", "Büyük devreler FE istesin mi (varsayılan: true)"),
    "guide.create_circuit.cfg.free": ("Max part cost that runs free on coin cell (default: 64).", "Enerjisiz çalışabilen en yüksek maliyet (varsayılan: 64)"),
    "guide.create_circuit.cfg.rate": ("Part cost per 1 FE/t (default: 32).", "Her 1 FE/t'ye karşılık gelen maliyet (varsayılan: 32)"),
    "guide.create_circuit.cfg.budget": ("Total server tick budget for all circuits in µs (default: 2000).", "Bütün devrelerin bir tick'te kullanabileceği süre, µs (2000)"),
    "guide.create_circuit.cfg.gates": ("Purist mode: disables memory, math & MCU parts (default: false).", "Yalnızca kapılar: bellek, hesap ve işlemci kapanır (false)"),
}

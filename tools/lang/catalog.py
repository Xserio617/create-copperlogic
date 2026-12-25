# key: (English, Turkish)
# Auto-checked by CatalogLangTest: every part in Parts.all() and every example in Examples.ids() must be present here.
TEXT = {
    # Catalog chapter titles & UI
    "guide.create_circuit.ch.part_catalog": ("Part Catalog", "Parça Kataloğu"),
    "guide.create_circuit.ch.example_catalog": ("Ready Boards", "Hazır Kartlar"),
    "guide.create_circuit.cat.part_intro": (
        "Every built-in part in Copperlogic, listed automatically. Hover any part in the editor and press F1 to jump straight to its card.",
        "Copperlogic'teki bütün parçalar burada. Editörde bir parçanın üstüne gelip F1'e basarsan doğrudan onun sayfası açılır.",
    ),
    "guide.create_circuit.cat.ex_intro": (
        "Every ready-made board from a first lamp to an 8-bit computer. Test them live right here, or open a copy on your Engineer's Table.",
        "İlk lambadan 8 bitlik bilgisayara kadar bütün hazır kartlar. İstersen burada dene, istersen bir kopyasını Mühendis Masası'nda aç.",
    ),
    "guide.create_circuit.cat.pins": ("Pins: %s", "Uçlar: %s"),
    "guide.create_circuit.cat.inputs": ("In: %s", "Giriş: %s"),
    "guide.create_circuit.cat.outputs": ("Out: %s", "Çıkış: %s"),
    "guide.create_circuit.cat.none": ("none", "yok"),
    "guide.create_circuit.cat.cost": ("Cost %s", "Maliyet %s"),
    "guide.create_circuit.cat.battery": ("Own battery", "Kendi pili yeter"),
    "guide.create_circuit.cat.powered": ("Needs power", "Enerji gerekir"),
    "guide.create_circuit.cat.open_table": ("Open on Table", "Masada Aç"),
    "guide.create_circuit.cat.copied": (
        "Copied to clipboard — open Engineer's Table and use Import.",
        "Panoya kopyalandı. Mühendis Masası'nda İçe Aktar'a bas.",
    ),
    "guide.create_circuit.cat.f1_hint": ("F1: Handbook", "F1: El Kitabı"),

    # What each part is for
    # Logic
    "catalog.create_circuit.part.battery.use": ("Powers analog parts. Without a Ground, the minus side of the first battery counts as 0 V.", "Analog parçaları besler. Devrede Toprak yoksa ilk pilin eksi ucu 0 V sayılır."),
    "catalog.create_circuit.part.ground.use": ("Every voltage is measured against it. All Grounds on a board are joined, which saves traces.", "Bütün gerilimler buna göre ölçülür. Karttaki Toprakların hepsi birbirine bağlıdır, böylece iz çekmekten kurtulursun."),
    "catalog.create_circuit.part.resistor.use": ("Goes in front of every LED and every transistor base. The rings show its value in the usual colour code.", "Her LED'in ve her transistör bazının önüne konur. Üstündeki halkalar değerini renk koduyla gösterir."),
    "catalog.create_circuit.part.pot.use": ("Divides a voltage: W moves from A to B. Click to turn it, also on the finished board.", "Gerilimi böler: W, A ile B arasında gezer. Tıklayarak çevrilir, bitmiş kartta da çalışır."),
    "catalog.create_circuit.part.capacitor.use": ("Makes delays. Ohms times farads gives the seconds: 10 kΩ and 100 µF make one second.", "Gecikme yapmaya yarar. Ohm çarpı farad saniyeyi verir: 10 kΩ ile 100 µF bir saniye eder."),
    "catalog.create_circuit.part.diode.use": ("Keeps two sources from disturbing each other. It takes about 0.7 V for itself.", "İki kaynağın birbirini bozmasını önler. Üzerinde yaklaşık 0,7 V kalır."),
    "catalog.create_circuit.part.diode_led.use": ("Always give it a resistor: 330 Ω at 5 V. A burnt one works again after a restart of the board.", "Önüne mutlaka direnç koy: 5 V'ta 330 Ω. Yanan LED, kart yeniden başlatılınca düzelir."),
    "catalog.create_circuit.part.npn.use": ("A switch without moving parts, about 100 times stronger than its base current. Put 10 kΩ in front of B.", "Hareketli parçası olmayan anahtar. Baz akımının yaklaşık 100 katını taşır. B'nin önüne 10 kΩ koy."),
    "catalog.create_circuit.part.pnp.use": ("Sits on the plus side: E to plus, the load at C. It switches on when B is pulled down.", "Artı tarafta durur: E artıya, yük C'ye bağlanır. B aşağı çekilince açılır."),
    "catalog.create_circuit.part.adc8.use": ("Brings a voltage into counters, comparators and processors.", "Gerilimi sayaçlara, karşılaştırıcılara ve işlemciye taşır."),
    "catalog.create_circuit.part.dac8.use": ("Lets a processor dim an LED or play with voltages.", "İşlemcinin LED'i kısmasını ya da gerilim üretmesini sağlar."),
    "catalog.create_circuit.ex.first_led.setup": ("Point at the resistor to read volts and milliamperes. Then set it to 10 Ω and watch the LED burn out.", "Dirence gelip volt ve miliamperi oku. Sonra 10 Ω yap ve LED'in yanışını izle."),
    "catalog.create_circuit.ex.rc_blinker.setup": ("Change the resistor or the capacitor: twice as large blinks half as fast.", "Direnci ya da kondansatörü değiştir: iki katı, yarı hız demek."),
    "catalog.create_circuit.ex.transistor_nand.setup": ("Click A and B. Only when both conduct is the lamp's line pulled down to 0 V.", "A ve B'ye tıkla. Lambanın hattı ancak ikisi de iletince 0 V'a iner."),
    "catalog.create_circuit.ex.transistor_blinker.setup": ("Each capacitor keeps the other transistor off for a while. A larger one makes its side slower.", "Her kondansatör karşıdaki transistörü bir süre kapalı tutar. Büyüğünü takarsan o taraf yavaşlar."),
    "catalog.create_circuit.part.not.use": (
        "Use to invert a sensor or redstone signal so a machine runs when a tank is empty.",
        "Sinyali tersine çevirir. Örneğin tank boşaldığında bir makinenin çalışmasını istiyorsan işine yarar.",
    ),
    "catalog.create_circuit.part.and.use": (
        "Use for safety interlocks: open a door or start a press only when two conditions are both true.",
        "İki şart birden sağlanmadan çıkış vermez. Güvenlik için birebir: kapı yalnızca iki şalter de açıkken açılsın.",
    ),
    "catalog.create_circuit.part.or.use": (
        "Combine two buttons, levers, or alarms so either one triggers the same output.",
        "İki düğmeyi, şalteri veya alarmı aynı çıkışa bağlar. Hangisi çalışırsa çalışsın sonuç aynıdır.",
    ),
    "catalog.create_circuit.part.nand.use": (
        "Universal gate: any other gate or 1-bit memory latch can be built from NAND gates alone.",
        "Her şeyin yapı taşı: diğer bütün kapıları ve 1 bitlik belleği yalnızca NAND kullanarak kurabilirsin.",
    ),
    "catalog.create_circuit.part.nor.use": (
        "Outputs high only when both inputs are off; useful for 'all quiet' checks or SR latches.",
        "İki giriş de kapalıyken çıkış verir. \"Her şey durdu mu?\" kontrolünde ve SR mandalında kullanılır.",
    ),
    "catalog.create_circuit.part.xor.use": (
        "Detects when two inputs differ — the core of binary addition and two-way hallway switches.",
        "İki giriş farklıysa çıkış verir. İkili toplamanın ve iki yerden yanan koridor lambasının temelidir.",
    ),
    "catalog.create_circuit.part.xnor.use": (
        "Outputs high when two bits match; great for checking passcodes or equality.",
        "İki giriş aynıysa çıkış verir. Şifre kontrolünde ve karşılaştırmada kullanılır.",
    ),
    "catalog.create_circuit.part.tri.use": (
        "Disconnects its output when EN is 0 so multiple sources can share one wire without shorting.",
        "EN 0 olunca çıkışını hattan ayırır. Böylece birkaç parça aynı hattı kısa devre yapmadan sırayla kullanabilir.",
    ),
    "catalog.create_circuit.part.mux.use": (
        "Picks between two 1-bit signals using select pin S, e.g. manual vs. automatic mode.",
        "İki sinyalden birini S ile seçer. Örneğin makineyi elle ya da otomatik çalıştırmak arasında geçiş yaparsın.",
    ),
    "catalog.create_circuit.part.not8.use": (
        "Inverts all 8 bits of a byte at once — handy for two's complement subtraction.",
        "8 bitin hepsini birden tersine çevirir. Çıkarma işlemi kurarken lazım olur.",
    ),
    "catalog.create_circuit.part.and8.use": (
        "Masks specific bits of an 8-bit value, such as keeping only the lower nibble.",
        "8 bitlik bir sayının yalnızca istediğin bitlerini bırakır, örneğin son 4 bitini.",
    ),
    "catalog.create_circuit.part.or8.use": (
        "Combines bit flags from two 8-bit bytes into a single status byte.",
        "İki bayttaki açık bitleri tek baytta toplar.",
    ),
    "catalog.create_circuit.part.xor8.use": (
        "Flips selected bits or compares two bytes for differences.",
        "Seçtiğin bitleri tersine çevirir ya da iki baytın nerede farklı olduğunu gösterir.",
    ),
    "catalog.create_circuit.part.tri8.use": (
        "Lets several registers or memory blocks share a single 8-bit data bus.",
        "Birkaç yazmacın veya belleğin aynı 8 bitlik hattı sırayla kullanmasını sağlar.",
    ),
    "catalog.create_circuit.part.mux8.use": (
        "Chooses between two 8-bit numbers, e.g. switching a speed controller between slow and fast RPM.",
        "İki sayıdan birini seçer. Örneğin makinenin hızını yavaş ve hızlı arasında değiştirirsin.",
    ),

    # Wiring
    "catalog.create_circuit.part.tag.use": (
        "Connects distant 1-bit points with the same label wirelessly on the board to keep wiring tidy.",
        "Aynı adı taşıyan etiketler, aralarında iz olmasa da bağlıdır. Uzak noktaları bağlarken kart karışmaz.",
    ),
    "catalog.create_circuit.part.tag4.use": (
        "Links 4-bit nibbles across a crowded board by matching label names.",
        "Kalabalık bir kartta aynı adlı 4 bitlik hatları iz çizmeden bağlar.",
    ),
    "catalog.create_circuit.part.tag8.use": (
        "Routes an 8-bit data bus cleanly across a large CPU board using matching labels.",
        "8 bitlik hatları iz çizmeden bağlar. Büyük işlemci kartlarını derli toplu tutar.",
    ),
    "catalog.create_circuit.part.split8.use": (
        "Breaks an 8-bit value into 8 individual wires so you can inspect or gate single bits.",
        "8 bitlik bir sayıyı 8 ayrı tele böler. Böylece bitlere tek tek bakabilir, onları kapılara bağlayabilirsin.",
    ),
    "catalog.create_circuit.part.merge8.use": (
        "Packs 8 single-bit wires into one 8-bit bus for registers, displays, or speed controllers.",
        "8 ayrı teli tek bir 8 bitlik hatta toplar. Yazmaca, göstergeye veya hız denetleyicisine giderken kullanılır.",
    ),
    "catalog.create_circuit.part.split4.use": (
        "Splits a 4-bit signal (like analog redstone 0-15) into four separate bit wires.",
        "4 bitlik bir sinyali, örneğin 0-15 redstone gücünü, dört ayrı tele böler.",
    ),
    "catalog.create_circuit.part.merge4.use": (
        "Combines 4 bits into a 0-15 nibble for decoders, analog redstone, or memory pages.",
        "4 ayrı teli 0-15 arası bir sayıda toplar. Kod çözücüye veya redstone çıkışına bağlayabilirsin.",
    ),
    "catalog.create_circuit.part.nibbles.use": (
        "Splits an 8-bit instruction or byte into low (0-3) and high (4-7) 4-bit halves.",
        "Bir baytı ikiye böler: alt 4 bit (0-3) ve üst 4 bit (4-7).",
    ),
    "catalog.create_circuit.part.byte.use": (
        "Joins two 4-bit nibbles (LO and HI) into a full 8-bit byte.",
        "İki 4 bitlik yarıyı (LO ve HI) bir bayt yapar.",
    ),
    "catalog.create_circuit.part.pin_in.use": (
        "Marks a 1-bit input when packaging your design as a reusable custom chip.",
        "Tasarımını çip yaptığında 1 bitlik giriş ucu olur.",
    ),
    "catalog.create_circuit.part.pin_in4.use": (
        "Marks a 4-bit input pin on a custom chip.",
        "Tasarımını çip yaptığında 4 bitlik giriş ucu olur.",
    ),
    "catalog.create_circuit.part.pin_in8.use": (
        "Marks an 8-bit input bus pin on a custom chip.",
        "Tasarımını çip yaptığında 8 bitlik giriş ucu olur.",
    ),
    "catalog.create_circuit.part.pin_out.use": (
        "Marks a 1-bit output pin on a custom chip.",
        "Tasarımını çip yaptığında 1 bitlik çıkış ucu olur.",
    ),
    "catalog.create_circuit.part.pin_out4.use": (
        "Marks a 4-bit output pin on a custom chip.",
        "Tasarımını çip yaptığında 4 bitlik çıkış ucu olur.",
    ),
    "catalog.create_circuit.part.pin_out8.use": (
        "Marks an 8-bit output bus pin on a custom chip.",
        "Tasarımını çip yaptığında 8 bitlik çıkış ucu olur.",
    ),

    # Memory
    "catalog.create_circuit.part.latch.use": (
        "Remembers a call or alarm: pulse S to turn Q on, pulse R to clear it.",
        "Bir çağrıyı veya alarmı aklında tutar: S açar, R kapatır.",
    ),
    "catalog.create_circuit.part.dff.use": (
        "Captures D on each rising clock edge — the building block of counters and shift registers.",
        "CLK her 0'dan 1'e geçtiğinde D'deki değeri saklar. Sayaçlar ve yazmaçlar bununla kurulur.",
    ),
    "catalog.create_circuit.part.toggle.use": (
        "Turns a momentary button press into an on/off toggle switch.",
        "Basıp bıraktığın bir düğmeyi aç/kapa anahtarına dönüştürür: bir basış açar, sonraki kapatır.",
    ),
    "catalog.create_circuit.part.reg8.use": (
        "Holds an 8-bit value across clock cycles when EN is high; reset clears it to 0.",
        "8 bitlik bir sayıyı aklında tutar. Yeni değeri EN 1 iken alır, RST ile sıfırlanır.",
    ),
    "catalog.create_circuit.part.counter8.use": (
        "Counts clock ticks or items up to 255, or acts as a program counter with LD for jumps.",
        "Darbeleri veya geçen eşyaları 255'e kadar sayar. LD ile istediğin sayıya atlar; işlemcide program sayacı olur.",
    ),
    "catalog.create_circuit.part.rom.use": (
        "Stores fixed bytes or lookup tables (edit in hex); keeps its contents even without power.",
        "Değişmeyen verileri ve tabloları saklar, içini hex olarak yazarsın. Enerji kesilse de silinmez.",
    ),
    "catalog.create_circuit.part.ram.use": (
        "Read/write working memory for CPUs and data loggers; clears when power is lost.",
        "Yazıp okuyabildiğin çalışma belleği. Enerji kesilince içindekiler silinir.",
    ),

    # Math
    "catalog.create_circuit.part.add8.use": (
        "Adds two 8-bit numbers with carry-in and carry-out for arithmetic or chaining wider adders.",
        "İki 8 bitlik sayıyı toplar. Elde giriş ve çıkışı sayesinde birkaçını bağlayıp daha büyük sayılar da toplayabilirsin.",
    ),
    "catalog.create_circuit.part.alu8.use": (
        "Performs 16 operations (add, sub, logic, shifts) chosen by OP, outputting result plus C and Z flags.",
        "16 işlemden birini OP ile seçersin: toplama, çıkarma, mantık, kaydırma. Sonucun yanında C ve Z bayraklarını da verir.",
    ),
    "catalog.create_circuit.part.cmp8.use": (
        "Compares two 8-bit numbers and lights <, =, or > for sorting or set-point control.",
        "İki sayıyı karşılaştırır; küçükse <, eşitse =, büyükse > çıkışı yanar.",
    ),
    "catalog.create_circuit.part.dec4.use": (
        "Activates one of 16 output lines from a 4-bit number — ideal for instruction decoding or floor selection.",
        "0-15 arası bir sayı alır ve 16 çıkıştan yalnızca o sıradakini açar. Kat seçmek veya komut çözmek için idealdir.",
    ),
    "catalog.create_circuit.part.threshold.use": (
        "Fires when an 8-bit sensor reading reaches or exceeds a fixed level.",
        "Sensörden gelen sayı belirlediğin sınıra ulaşınca çıkış verir.",
    ),
    "catalog.create_circuit.part.hysteresis.use": (
        "Prevents rapid flickering: turns on at the high limit and stays on until the value falls to the low one.",
        "Çıkışın sınırda sürekli açılıp kapanmasını önler: üst sınırda açılır, alt sınıra inene kadar açık kalır.",
    ),

    # Time
    "catalog.create_circuit.part.clock.use": (
        "Generates steady pulses when EN is high; set period in ticks to drive blinkers, farms, or CPUs.",
        "EN 1 olduğu sürece düzenli aralıklarla sinyal verir. Yanıp sönen lambalar, tarlalar ve işlemciler bununla çalışır.",
    ),
    "catalog.create_circuit.part.delay.use": (
        "Holds a signal back by a chosen number of ticks to stagger machines or keep a door open.",
        "Sinyali belirlediğin süre kadar geciktirir. Makineleri sırayla başlatır, kapıyı bir süre açık tutar.",
    ),
    "catalog.create_circuit.part.pulse.use": (
        "Outputs a single clean pulse of fixed length on every rising edge.",
        "Girişi her açıldığında, süresini senin seçtiğin tek bir darbe verir.",
    ),

    # Front Panel
    "catalog.create_circuit.part.const1.use": (
        "Supplies a constant 0 or 1 to tie unused enable or carry pins.",
        "Hep 0 ya da hep 1 verir. Boşta kalan girişleri bağlamak için kullanılır.",
    ),
    "catalog.create_circuit.part.const8.use": (
        "Supplies a fixed 0-255 byte, such as a target RPM or comparison threshold.",
        "Hep aynı sayıyı (0-255) verir, örneğin hedef hızı veya bir sınır değerini.",
    ),
    "catalog.create_circuit.part.switch.use": (
        "Clickable latching toggle right on the board face or in the editor.",
        "Kartın üstünde ya da editörde tıklayarak açıp kapattığın anahtar.",
    ),
    "catalog.create_circuit.part.button.use": (
        "Momentary push-button that stays high for its configured tick duration.",
        "Bastığında belirlediğin süre boyunca 1 veren düğme.",
    ),
    "catalog.create_circuit.part.dial.use": (
        "Adjustable 0-255 knob on the board face — great for tuning RPM or thresholds by hand. In the window: left click +1, right click -1, with Shift 16. On the board itself a click adds 16; sneaking with empty hands takes 16 away.",
        "Kartın üstünden 0-255 arası çevirdiğin kadran. Hızı veya bir sınırı elle ayarlamak için çok rahattır. Pencerede sol tık 1 artırır, sağ tık 1 azaltır, Shift ile 16. Kartın üstünde her tık 16 ekler; ellerin boşken eğilip tıklarsan 16 azalır.",
    ),
    "catalog.create_circuit.part.led.use": (
        "Glowing status lamp on the board face; pick from 6 workshop colours.",
        "Kartın üstünde yanan lamba. 6 renkten birini seçebilirsin.",
    ),
    "catalog.create_circuit.part.hex.use": (
        "Two-digit hexadecimal readout (00-FF) visible right on the board in the world.",
        "Sayıyı kartın üstünde iki haneli hex (00-FF) olarak gösterir.",
    ),
    "catalog.create_circuit.part.probe.use": (
        "Compact live numeric readout of an 8-bit bus, for finding mistakes.",
        "8 bitlik bir hattaki değeri anlık gösterir. Devrede hata ararken en çok bunu kullanırsın.",
    ),
    "catalog.create_circuit.part.buzzer.use": (
        "Beeps again and again while its input is on; set the pitch in its properties.",
        "Girişi açık kaldıkça bip bip öter. Alarmın tonunu özelliklerinden seçersin.",
    ),

    # World
    "catalog.create_circuit.part.rs_in.use": (
        "Reads on/off redstone from the chosen board side (Back, Left, Right, Top, Bottom, Front, or Any).",
        "Kartın seçtiğin yüzünden redstone gelip gelmediğini okur.",
    ),
    "catalog.create_circuit.part.rs_out.use": (
        "Sends full-strength redstone out the chosen board side to power lamps, clutches, or pistons.",
        "Kartın seçtiğin yüzünden tam güçte redstone verir. Lamba, debriyaj veya piston çalıştırır.",
    ),
    "catalog.create_circuit.part.rs_ain.use": (
        "Reads 0-15 analog redstone strength as a 4-bit number from comparators or redstone dust.",
        "Gelen redstone'un gücünü 0-15 arası bir sayı olarak okur. Karşılaştırıcıyla iyi çalışır.",
    ),
    "catalog.create_circuit.part.rs_aout.use": (
        "Outputs an exact 0-15 redstone signal strength on the chosen board side.",
        "Kartın seçtiğin yüzünden tam istediğin güçte (0-15) redstone verir.",
    ),
    "catalog.create_circuit.part.link_in.use": (
        "Receives Create Redstone Link wireless signals on a 2-item frequency (works with Better Computer too).",
        "İki eşyadan oluşan frekanstaki Redstone Bağlantısı sinyalini alır. Better Computer ile de çalışır.",
    ),
    "catalog.create_circuit.part.link_out.use": (
        "Transmits an on/off Create Redstone Link wireless signal to distant machines.",
        "Uzaktaki makinelere Redstone Bağlantısı ile aç/kapa sinyali gönderir.",
    ),
    "catalog.create_circuit.part.link_aout.use": (
        "Transmits a 0-15 analog Create Redstone Link signal strength.",
        "Redstone Bağlantısı ile 0-15 arası güçte sinyal gönderir.",
    ),
    "catalog.create_circuit.part.sensor.use": (
        "Reads an adjacent chest, tank, battery, kinetic shaft, comparator, light, or voltage (10 modes).",
        "Yanındaki sandığı, tankı, bataryayı, dönen şaftı, ışığı veya voltajı okur. 10 ayrı modu var.",
    ),
    "catalog.create_circuit.part.speed_out.use": (
        "Sets the target RPM and direction of an adjacent Create Rotation Speed Controller.",
        "Yanındaki Dönüş Hızı Denetleyici'nin hızını ve yönünü belirler.",
    ),
    "catalog.create_circuit.part.bus_in.use": (
        "Reads an 8-bit channel (0-15) from connected Ribbon Cables, Racks, or Interface Modules.",
        "Şerit Kablo, Kart Kasası veya Arayüz Modülü'nden gelen 16 kanaldan (0-15) birini okur.",
    ),
    "catalog.create_circuit.part.bus_out.use": (
        "Writes an 8-bit channel (0-15) onto the shared Ribbon Cable / Rack bus.",
        "Şerit Kablo veya Kart Kasası'ndaki 16 kanaldan (0-15) birine sayı yazar.",
    ),
    "catalog.create_circuit.part.msg_out.use": (
        "Sends commands and numbers to other boards. They wait in line until they are read.",
        "Öteki kartlara komut ve sayı yollar. Okunana kadar sırada beklerler.",
    ),
    "catalog.create_circuit.part.msg_in.use": (
        "Receives what other boards send, one message at a time.",
        "Öteki kartların yolladıklarını tek tek alır.",
    ),
    "catalog.create_circuit.part.code_out.use": (
        "Updates many boards at once: change one program and send it to all.",
        "Birçok kartı tek seferde günceller: bir programı değiştir, hepsine yolla.",
    ),
    "catalog.create_circuit.part.code_in.use": (
        "Lets another board change the program of this one.",
        "Başka bir kartın bu karttaki programı değiştirmesini sağlar.",
    ),
    "catalog.create_circuit.part.data_in.use": (
        "Exposes an external 8-bit input channel set by a computer of CC: Tweaked.",
        "CC: Tweaked modunun bilgisayarı karta buradan sayı gönderir.",
    ),

    # Computer
    "catalog.create_circuit.part.mcu.use": (
        "Write what your factory should do in Wrench, the mod's own simple language, or in assembly. See the chapter Programming in Wrench.",
        "Fabrikanın ne yapacağını modun kendi basit dili Wrench ile ya da assembly ile yazarsın. Nasıl yapıldığı Wrench ile Programlama bölümünde.",
    ),
    "catalog.create_circuit.part.terminal.use": (
        "32x12 character display buffer; streams text to linked Screen blocks and Create Display Links.",
        "32x12 karakterlik yazı ekranı. Yazdıkların bağlı Ekran bloklarında ve Create'in tabelalarında görünür.",
    ),
    "catalog.create_circuit.part.pixels.use": (
        "64x64 monochrome pixel buffer for drawing graphs, gauges, or games on Screen blocks.",
        "64x64 piksellik tek renk ekran. Ekran bloklarına grafik, gösterge ya da oyun çizersin.",
    ),
    "catalog.create_circuit.part.keyboard.use": (
        "Receives ASCII keystrokes from a connected Keyboard block on the same bus.",
        "Aynı ağdaki Klavye bloğunda basılan tuşları alır.",
    ),
    "catalog.create_circuit.part.alu8_pro.use": (
        "Core of a real 8-bit CPU: supports ADD/ADC/SUB/SBC/shifts/CMP and outputs Zero, Carry, Negative, and Signed Overflow flags.",
        "Gerçek bir 8 bitlik işlemcinin kalbi. Toplama, çıkarma, kaydırma ve karşılaştırma yapar; Sıfır, Elde, Negatif ve Taşma bayraklarını verir.",
    ),
    "catalog.create_circuit.part.flag_reg.use": (
        "Connect directly between ALU+ (Z, C, N, V) and Control Unit (F) so conditional jumps (JZ/JC/JN/JV) see the previous instruction's flags.",
        "ALU+ (Z, C, N, V) ile Kontrol Birimi (F) arasına bağlanır. Böylece JZ, JC, JN ve JV atlamaları bir önceki işlemin sonucuna bakabilir.",
    ),
    "catalog.create_circuit.part.reg_file.use": (
        "Replaces four separate registers with one dual-read CPU register bank (R0-R3) feeding ALU A and B simultaneously.",
        "Dört yazmacı (R0-R3) tek parçada toplar. İkisini aynı anda okuyup ALU'nun A ve B girişlerine verebilir.",
    ),
    "catalog.create_circuit.part.stack8.use": (
        "Stores return addresses or temporary bytes in LIFO order for building subroutines and expression evaluators.",
        "En son koyduğunu ilk geri verir. Alt programların dönüş adresleri ve geçici sayılar burada durur.",
    ),
    "catalog.create_circuit.part.control_unit.use": (
        "Decodes ROM opcodes (0x1x ALU imm, 0x2x ALU reg, 0x3x store, 0x4x-0x8x jumps, 0x9x out, 0xFx halt) to orchestrate a complete CPU.",
        "ROM'daki komutu okuyup işlemcinin geri kalanına ne yapacağını söyler: 0x1x ve 0x2x ALU, 0x3x kayıt, 0x4x-0x8x atlama, 0x9x çıkış, 0xFx dur.",
    ),

    # Example Catalog setup notes (31 examples)
    "catalog.create_circuit.ex.lamp.setup": (
        "Mount on any wall, floor, or ceiling. Click the switch on the board face to toggle both the LED and redstone output.",
        "Duvara, yere veya tavana tak. Kartın üstündeki anahtara tıklayınca LED ve redstone çıkışı birlikte açılıp kapanır.",
    ),
    "catalog.create_circuit.ex.two_keys.setup": (
        "Place redstone inputs (levers or buttons) on the left and right sides; connect a door or lamp to the top.",
        "Sol ve sağ kenara birer şalter ya da düğme, üst kenara da kapı veya lamba koy.",
    ),
    "catalog.create_circuit.ex.switch_lock.setup": (
        "Mount beside a machine clutch or vault door. Flip the three switches to the right code to unlock the output.",
        "Bir debriyajın veya kasa kapısının yanına tak. Üç anahtarı doğru şifreye getirince çıkış açılır.",
    ),
    "catalog.create_circuit.ex.door_timer.setup": (
        "Put a button on the input side and a door on the output side; the door stays open for the delay period.",
        "Giriş tarafına düğme, çıkış tarafına kapı koy. Kapı, ayarladığın süre boyunca açık kalır.",
    ),
    "catalog.create_circuit.ex.blinker.setup": (
        "Mount anywhere and click the switch to start pulsing redstone; adjust the Clock period in the editor.",
        "İstediğin yere tak ve anahtarı aç; redstone yanıp sönmeye başlar. Hızını editörde Saat parçasından değiştirirsin.",
    ),
    "catalog.create_circuit.ex.traffic_light.setup": (
        "Mount where visible (train crossing or factory lane) and flip the switch to cycle green, amber, and red.",
        "Tren geçidi gibi herkesin göreceği bir yere tak ve anahtarı aç. Yeşil, sarı ve kırmızı sırayla yanar.",
    ),
    "catalog.create_circuit.ex.remote_toggle.setup": (
        "Pair a Create Redstone Link set to Redstone + Lever; each pulse toggles the board output and lantern link.",
        "Bir Redstone Bağlantısı'nın frekansını Redstone + Şalter yap. Her sinyalde çıkış ve fener bağlantısı açılıp kapanır.",
    ),
    "catalog.create_circuit.ex.combination_lock.setup": (
        "Mount next to a door. Toggle the front-panel switches to match the secret pattern (A=1, B=0, C=1) to unlock.",
        "Bir kapının yanına tak. Öndeki anahtarları gizli şifreye (A=1, B=0, C=1) getirince kilit açılır.",
    ),
    "catalog.create_circuit.ex.running_light.setup": (
        "Mount on a wall as a status beacon or showcase; needs no external wiring once switched on.",
        "Süs ya da durum göstergesi olarak duvara tak. Anahtarı açman yeter, kablo istemez.",
    ),
    "catalog.create_circuit.ex.farm_timer.setup": (
        "Connect the output to a Create Clutch or gantry shaft; pulses periodically to trigger harvests.",
        "Çıkışını bir debriyaja bağla. Düzenli aralıklarla sinyal verip hasadı başlatır.",
    ),
    "catalog.create_circuit.ex.tank_keeper.setup": (
        "Mount directly against a Fluid Tank. Outputs redstone below the low limit and shuts off above the high limit.",
        "Doğrudan bir Akışkan Tankı'na tak. Seviye alt sınıra inince redstone verir, üst sınıra çıkınca keser.",
    ),
    "catalog.create_circuit.ex.stock_alarm.setup": (
        "Mount against a chest or barrel. Rings the buzzer and drives redstone when stock falls below the threshold.",
        "Bir sandığa veya fıçıya tak. Stok azalınca alarm çalar ve redstone verir.",
    ),
    "catalog.create_circuit.ex.speed_dial.setup": (
        "Mount directly against a Create Rotation Speed Controller; turn the dial on the board face to set RPM.",
        "Bir Dönüş Hızı Denetleyici'ye tak. Kartın üstündeki kadranı çevirerek hızı ayarla.",
    ),
    "catalog.create_circuit.ex.elevator_call.setup": (
        "Wire floor call buttons to the inputs and an arrival reset sensor to R; latches which floor called.",
        "Katlardaki çağrı düğmelerini girişlere, asansörün geldiğini bildiren sensörü R'ye bağla. Hangi kattan çağrıldığını aklında tutar.",
    ),
    "catalog.create_circuit.ex.factory_brain.setup": (
        "Connect via Ribbon Cable to Interface Modules and a Rotation Speed Controller; supply FE power.",
        "Şerit Kablo ile Arayüz Modüllerine ve bir Dönüş Hızı Denetleyici'ye bağla, sonra FE ver.",
    ),
    "catalog.create_circuit.ex.hello.setup": (
        "Connect to Screen blocks with Ribbon Cable (or place adjacent) and supply FE; click the board to greet.",
        "Ekran bloklarının yanına koy ya da Şerit Kablo ile bağla ve FE ver. Selam yazısı ekrana gelir.",
    ),
    "catalog.create_circuit.ex.typewriter.setup": (
        "Link a Keyboard and Screen blocks on the same Ribbon Cable bus and supply FE; right-click the keyboard to type.",
        "Bir Klavye ile Ekran bloklarını Şerit Kablo ile bağla ve FE ver. Yazmak için klavyeye sağ tıkla.",
    ),
    "catalog.create_circuit.ex.power_terminal.setup": (
        "Mount next to a Workshop Bulb that is wired to a Workshop Battery; connect a Keyboard and Screen. Type P (power), O (bulb on), F (bulb off), or H (help).",
        "Bataryadan beslenen bir Atölye Ampulü'nün yanına tak, Klavye ve Ekran bağla. P gücü gösterir, O ampulü yakar, F söndürür, H yardımı açar.",
    ),
    "catalog.create_circuit.ex.bouncing_dot.setup": (
        "Link to a 2x2 (or larger) Screen block wall and supply FE; draws a live bouncing pixel animation.",
        "En az 2x2'lik bir Ekran duvarına bağla ve FE ver. Ekranda sağa sola seken bir nokta görürsün.",
    ),
    "catalog.create_circuit.ex.nand_latch.setup": (
        "Educational circuit: click S and R switches right on the board to see how two NAND gates store 1 bit.",
        "Öğrenmek için: S ve R anahtarlarına tıkla, iki NAND kapısının 1 biti nasıl aklında tuttuğunu gör.",
    ),
    "catalog.create_circuit.ex.nand_reg1.setup": (
        "Educational circuit: set D, then pulse CLK to latch the bit using only NAND gates.",
        "Öğrenmek için: D'yi ayarla, sonra CLK'ye bas. Değer yalnızca NAND kapılarıyla saklanır.",
    ),
    "catalog.create_circuit.ex.counter4.setup": (
        "Click the clock switch or wire a redstone pulse to count 0-F on the built-in hex display.",
        "Saat anahtarına tıkla ya da redstone darbesi ver. Kart göstergede 0'dan F'ye kadar sayar.",
    ),
    "catalog.create_circuit.ex.full_adder.setup": (
        "Built-in chip template: adds A + B + Carry-In into Sum and Carry-Out; package or drop into larger adders.",
        "Hazır çip: A, B ve gelen eldeyi toplar; sonucu ve yeni eldeyi verir. Daha büyük toplayıcıları bununla kurarsın.",
    ),
    "catalog.create_circuit.ex.adder4.setup": (
        "Set two 4-bit numbers with the switches and read their sum immediately on the hex display.",
        "Anahtarlarla 4 bitlik iki sayı gir, toplamı göstergede oku.",
    ),
    "catalog.create_circuit.ex.bit_register.setup": (
        "Built-in chip template: 1-bit clocked register with write-enable, used to build the 8-bit register.",
        "Hazır çip: yazma izni olan 1 bitlik yazmaç. 8 bitlik yazmaç bundan yapılır.",
    ),
    "catalog.create_circuit.ex.register8.setup": (
        "Built-in chip template: 8-bit register built purely from 1-bit register chips.",
        "Hazır çip: sekiz tane 1 bitlik yazmaçtan yapılmış 8 bitlik yazmaç.",
    ),
    "catalog.create_circuit.ex.alu_slice.setup": (
        "Educational 1-bit ALU slice: choose logic or arithmetic operation with select switches and inspect the result.",
        "Öğrenmek için: ALU'nun tek bitlik parçası. Anahtarlarla işlemi seç ve sonucu izle.",
    ),
    "catalog.create_circuit.ex.gate_alu.setup": (
        "Built-in 4-bit ALU made from gates and chips; test add, subtract, and logic operations right on the board.",
        "Kapılardan ve çiplerden yapılmış ALU. Toplama, çıkarma ve mantık işlemlerini kartın üstünde dene.",
    ),
    "catalog.create_circuit.ex.decoder3.setup": (
        "Built-in 3-to-8 decoder chip: set 3 address bits to light exactly one of 8 output lines.",
        "Hazır çip: 3 biti ayarla, 8 çıkıştan yalnızca o sıradaki yansın.",
    ),
    "catalog.create_circuit.ex.gate_counter.setup": (
        "4-bit binary counter built from flip-flops; watch it count automatically or step it by hand.",
        "Flip-floplardan yapılmış 4 bitlik sayaç. Kendi saymasını izle ya da elle ilerlet.",
    ),
    "catalog.create_circuit.ex.gate_cpu.setup": (
        "Gate-level CPU data path built from custom chips — needs FE power (Workshop Dynamo); watch its registers step.",
        "Kapılardan yapılmış çiplerle kurulu işlemci. Bir Atölye Dinamosu ile FE ver ve yazmaçların adım adım değişmesini izle.",
    ),
    "catalog.create_circuit.ex.computer.setup": (
        "Complete 8-bit Fibonacci computer! Supply FE (Workshop Dynamo), connect a Screen block, and watch it compute and toggle redstone.",
        "Fibonacci hesaplayan eksiksiz 8 bitlik bilgisayar. Atölye Dinamosu ile FE ver, bir Ekran bağla ve çalışmasını izle.",
    ),
    "catalog.create_circuit.ex.modular_cpu.setup": (
        "Real modular CPU built from Control Unit, 4x8 Register File, Enhanced ALU (Z/C/N/V), and Flag Register. Supply FE and watch it compute 5 + 10 = 15 (0F) and halt.",
        "Kontrol Birimi, Yazmaç Dosyası, gelişmiş ALU ve Bayrak Yazmacı'ndan kurulu gerçek bir işlemci. FE ver; 5 + 10 = 15 (0F) hesaplayıp durur.",
    ),
}

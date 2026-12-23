# key: (English, Turkish)
TEXT = {
    "example.create_circuit.first_led": ("Battery and LED", "Pil ve LED"),
    "example.create_circuit.first_led.desc": ("The smallest real circuit: battery, resistor, LED.", "En küçük gerçek devre: pil, direnç, LED."),
    "example.create_circuit.rc_blinker": ("Capacitor Blinker", "Kondansatörlü Flaşör"),
    "example.create_circuit.rc_blinker.desc": ("One NOT gate, a resistor and a capacitor blink without a clock.", "Bir NOT kapısı, direnç ve kondansatör, saat olmadan yanıp söner."),
    "example.create_circuit.transistor_nand": ("NAND from Transistors", "Transistörden NAND"),
    "example.create_circuit.transistor_nand.desc": ("What is inside a NAND gate: two transistors in a row.", "NAND kapısının içi: art arda iki transistör."),
    "example.create_circuit.transistor_blinker": ("Two-Transistor Flasher", "İki Transistörlü Flaşör"),
    "example.create_circuit.transistor_blinker.desc": ("The classic flasher without any chip: two LEDs take turns.", "Çipsiz klasik flaşör: iki LED sırayla yanar."),
    "example.create_circuit.lamp": ("Lamp", "Lamba"),
    "example.create_circuit.lamp.desc": (
        "A single switch wired to an LED and a redstone output.",
        "Tek bir anahtar, bir LED'i ve redstone çıkışını açıp kapatır.",
    ),
    "example.create_circuit.blinker": ("Blinker", "Flaşör"),
    "example.create_circuit.blinker.desc": (
        "A switch enables a clock that flashes an LED and pulses redstone.",
        "Anahtarı açınca LED yanıp söner, redstone da onunla birlikte açılıp kapanır.",
    ),
    "example.create_circuit.two_keys": ("Two-Key Door", "Çift Anahtarlı Kapı"),
    "example.create_circuit.two_keys.desc": (
        "Opens only when both the left and right redstone inputs are powered.",
        "Soldan ve sağdan aynı anda redstone gelmeden açılmaz.",
    ),
    "example.create_circuit.remote_toggle": ("Remote Toggle", "Uzaktan Aç/Kapa"),
    "example.create_circuit.remote_toggle.desc": (
        "Receives a Create Redstone Link pulse and toggles a wireless output.",
        "Redstone Bağlantısı'ndan gelen her sinyalde kablosuz çıkışı açar ya da kapatır.",
    ),
    "example.create_circuit.tank_keeper": ("Tank Keeper", "Tank Bekçisi"),
    "example.create_circuit.tank_keeper.desc": (
        "Turns a pump on below 30% fluid and off above 90% using hysteresis.",
        "Sıvı yüzde 30'un altına inince pompayı açar, yüzde 90'ı geçince kapatır.",
    ),
    "example.create_circuit.speed_dial": ("Speed Dial", "Hız Kadranı"),
    "example.create_circuit.speed_dial.desc": (
        "Sets a Rotation Speed Controller's RPM and direction from the board.",
        "Dönüş Hızı Denetleyici'nin hızını ve yönünü kartın üstünden ayarlarsın.",
    ),
    "example.create_circuit.running_light": ("Running Light", "Kayan Işık"),
    "example.create_circuit.running_light.desc": (
        "Steps a lit LED across eight lamps in a continuous loop.",
        "Işık, sekiz lambanın üstünde sırayla dolaşır.",
    ),
    "example.create_circuit.nand_latch": ("NAND Latch", "NAND Mandalı"),
    "example.create_circuit.nand_latch.desc": (
        "An SR latch built from cross-coupled NAND gates that remembers one bit.",
        "Birbirine bağlı iki NAND kapısı 1 biti aklında tutar.",
    ),
    "example.create_circuit.nand_reg1": ("1-Bit NAND Register", "NAND'den 1 Bitlik Yazmaç"),
    "example.create_circuit.nand_reg1.desc": (
        "A gated 1-bit D-latch built purely from five NAND gates.",
        "Yalnızca beş NAND kapısından yapılmış 1 bitlik bellek.",
    ),
    "example.create_circuit.full_adder": ("Full Adder", "Tam Toplayıcı"),
    "example.create_circuit.full_adder.desc": (
        "A 1-bit full adder made from nine NAND gates, packaged as a reusable chip.",
        "Dokuz NAND kapısından yapılmış 1 bitlik toplayıcı. Çip olarak başka devrelerde de kullanılır.",
    ),
    "example.create_circuit.adder4": ("4-Bit Adder", "4 Bitlik Toplayıcı"),
    "example.create_circuit.adder4.desc": (
        "Adds two 4-bit dials by chaining four Full Adder chips together.",
        "Dört Tam Toplayıcı çipini art arda bağlayıp iki sayıyı toplar.",
    ),
    "example.create_circuit.hello": ("Hello World", "Merhaba Dünya"),
    "example.create_circuit.hello.desc": (
        "Processor example that prints a greeting to a terminal and counts seconds.",
        "Ekrana selam yazıp saniyeleri sayan işlemci programı.",
    ),
    "example.create_circuit.typewriter": ("Typewriter", "Daktilo"),
    "example.create_circuit.typewriter.desc": (
        "Connects a keyboard directly to a terminal screen and hex display.",
        "Klavyede ne yazarsan ekranda görünür, tuşun kodu da göstergede.",
    ),
    "example.create_circuit.power_terminal": ("Power OS Terminal", "Güç Terminali"),
    "example.create_circuit.power_terminal.desc": (
        "Interactive MCU command shell that reads live voltage/battery/watts (PWRV/PWRL/PWRO) and switches bulbs (PACT).",
        "Voltajı, bataryayı ve harcanan gücü gösteren, ampulü yakıp söndüren komut ekranı.",
    ),
    "example.create_circuit.bouncing_dot": ("Bouncing Dot", "Seken Nokta"),
    "example.create_circuit.bouncing_dot.desc": (
        "Processor program that animates a bouncing pixel on a 64x64 screen.",
        "Bir noktayı 64x64 ekranda kenardan kenara sektiren program.",
    ),
    "example.create_circuit.factory_brain": ("Factory Brain", "Fabrikanın Beyni"),
    "example.create_circuit.factory_brain.desc": (
        "Processor that monitors storage fill, controls machine speed and logs status.",
        "Depo doluluğunu izler, makinenin hızını ona göre ayarlar ve durumu ekrana yazar.",
    ),
    "example.create_circuit.computer": ("8-Bit Computer", "8 Bitlik Bilgisayar"),
    "example.create_circuit.computer.desc": (
        "A complete 8-bit computer built from ROM, RAM, ALU and registers; prints Fibonacci.",
        "ROM, RAM, ALU ve yazmaçlardan kurulu eksiksiz bir bilgisayar. Fibonacci sayılarını yazar.",
    ),
    "example.create_circuit.modular_cpu": ("Modular 8-Bit CPU", "Modüler 8 Bit İşlemci"),
    "example.create_circuit.modular_cpu.desc": (
        "Real CPU datapath built from Control Unit, Register File, Enhanced ALU (Z/C/N/V) and Flag Register.",
        "Kontrol Birimi, Yazmaç Dosyası, gelişmiş ALU ve Bayrak Yazmacı'ndan kurulu gerçek bir işlemci.",
    ),
    "example.create_circuit.door_timer": ('Door Timer', "Kapı Zamanlayıcısı"),
    "example.create_circuit.door_timer.desc": (
        'A button on the left opens the door on the right for 5 seconds.',
        "Soldaki düğmeye basınca sağdaki kapı 5 saniye açık kalır.",
    ),
    "example.create_circuit.stock_alarm": ('Stock Alarm', 'Stok Alarmı'),
    "example.create_circuit.stock_alarm.desc": (
        'Asks for a refill and sounds the alarm while the store is less than a tenth full.',
        "Deponun onda birinden azı kalınca alarm çalar ve takviye ister.",
    ),
    "example.create_circuit.combination_lock": ('Combination Lock', 'Şifreli Kilit'),
    "example.create_circuit.combination_lock.desc": (
        'Dial two numbers and press open. Wrong numbers buzz; change the constants to set your own code.',
        "Kadranlarla iki sayı seç ve aç düğmesine bas. Yanlışsa öter. Kendi şifren için sabit sayıları değiştir.",
    ),
    "example.create_circuit.switch_lock": ('Switch Lock', 'Anahtarlı Kilit'),
    "example.create_circuit.switch_lock.desc": (
        'Unlocks only when the three switches stand at 1-0-1.',
        "Üç anahtar 1-0-1 olunca açılır.",
    ),
    "example.create_circuit.traffic_light": ('Traffic Light', 'Trafik Lambası'),
    "example.create_circuit.traffic_light.desc": (
        'A crossing of two roads: a counter gives right of way to one road at a time.',
        "İki yolun kavşağı: sayaç yolu sırayla birine, sonra öbürüne açar.",
    ),
    "example.create_circuit.farm_timer": ('Farm Timer', "Tarla Zamanlayıcısı"),
    "example.create_circuit.farm_timer.desc": (
        'Starts the harvest once a minute, or right away with the button.',
        "Hasadı dakikada bir başlatır. Beklemek istemezsen düğmeye bas.",
    ),
    "example.create_circuit.elevator_call": ('Elevator Calls', 'Asansör Çağrıları'),
    "example.create_circuit.elevator_call.desc": (
        'Remembers calls from three floors over Redstone Links until the lift has been there.',
        "Üç kattan kablosuz gelen çağrıları, asansör o kata uğrayana kadar aklında tutar.",
    ),
    "example.create_circuit.counter4": ('4-Bit Counter', '4 Bitlik Sayaç'),
    "example.create_circuit.counter4.desc": (
        'Counts from 0 to 15 with four chained flip-flops.',
        "Art arda bağlı dört flip-flop ile 0'dan 15'e kadar sayar.",
    ),
    "example.create_circuit.bit_register": ('1-Bit Register', '1 Bitlik Yazmaç'),
    "example.create_circuit.bit_register.desc": (
        'Chip: one bit of memory made of NAND gates that changes only on the rising clock edge.',
        "Çip: NAND kapılarından yapılmış 1 bitlik bellek. Yalnızca saat açıldığı anda değişir.",
    ),
    "example.create_circuit.register8": ('8-Bit Register', '8 Bitlik Yazmaç'),
    "example.create_circuit.register8.desc": (
        'Chip: eight 1-Bit Registers that keep one byte.',
        "Çip: bir baytı saklayan sekiz adet 1 Bitlik Yazmaç.",
    ),
    "example.create_circuit.alu_slice": ('ALU Slice', 'ALU Dilimi'),
    "example.create_circuit.alu_slice.desc": (
        'Chip: adds, subtracts, ANDs or ORs one bit.',
        "Çip: tek bir bitle toplama, çıkarma, AND veya OR yapar.",
    ),
    "example.create_circuit.gate_alu": ('8-Bit ALU', '8 Bitlik ALU'),
    "example.create_circuit.gate_alu.desc": (
        'Chip: eight ALU Slices that calculate with whole bytes.',
        "Çip: sekiz ALU Dilimi birlikte bütün bir baytla hesap yapar.",
    ),
    "example.create_circuit.decoder3": ('3-Bit Decoder', '3 Bitlik Kod Çözücü'),
    "example.create_circuit.decoder3.desc": (
        'Chip: turns a number from 0 to 7 into one active line.',
        "Çip: 0-7 arası bir sayı alır, yalnızca o sıradaki çıkışı açar.",
    ),
    "example.create_circuit.gate_counter": ('Program Counter', 'Program Sayacı'),
    "example.create_circuit.gate_counter.desc": (
        'Chip: counts through a program, can jump and be reset.',
        "Çip: programda adım adım ilerler, istenen yere atlar veya başa döner.",
    ),
    "example.create_circuit.gate_cpu": ('Processor from Gates', 'Kapılardan İşlemci'),
    "example.create_circuit.gate_cpu.desc": (
        'A working processor with registers, ALU and counter made of gates; its program counts Fibonacci numbers.',
        "Yazmaçları, ALU'su ve sayacı kapılardan yapılmış, gerçekten çalışan bir işlemci. Fibonacci sayılarını hesaplar.",
    ),
}

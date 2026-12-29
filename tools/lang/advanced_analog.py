"""Handbook, last topic: the parts with volts and amps."""
A = "guide.create_circuit.adv."
TEXT = {}


def part(id, texts):
    for name, text in texts.items():
        TEXT[f"{A}{id}.{name}"] = text


# what an LED looks like at some current, for the tables
LIGHT = {
    "r.off": ("dark", "yanmaz"),
    "r.faint": ("very faint", "çok sönük"),
    "r.dim": ("dim", "sönük"),
    "r.half": ("half bright", "yarı parlak"),
    "r.good": ("bright", "parlak"),
    "r.full": ("full light", "en parlak"),
    "r.edge": ("full, near the limit", "en parlak, sınıra yakın"),
    "r.burns": ("burns out", "yanıp bozulur"),
}


def light(*names):
    return {"r." + n: LIGHT["r." + n] for n in names} | {"t.led": ("LED", "LED")}


part("volts", {
    "title": ("Volts, Amps and Ohms", "Volt, Amper ve Ohm"),
    "scene.1": ("Volts are like the height of water: the higher, the stronger the push.", "Volt suyun yüksekliği gibidir: ne kadar yüksekse o kadar güçlü iter."),
    "scene.2": ("Amps tell how much flows through in a second.", "Amper, bir saniyede ne kadar aktığını söyler."),
    "scene.3": ("Ohms are a narrow place: the narrower, the less gets through.", "Ohm dar bir geçittir: ne kadar darsa o kadar az akar."),
    "scene.4": ("5 volts push through 1000 ohms: 5 milliamperes flow.", "5 volt, 1000 ohm'dan iter: 5 miliamper akar."),
    "scene.5": ("Ten times the ohms, a tenth of the current.", "On kat ohm, onda bir akım."),
    "what": (
        "Gates know only 1 and 0. The parts of this chapter are real components: on their traces there is a voltage, and through them flows a current. Think of water in pipes. With three words you can work out everything here.",
        "Kapılar yalnızca 1 ile 0'ı bilir. Bu bölümdeki parçalar ise gerçek devre elemanlarıdır: izlerinde gerilim olur, içlerinden akım geçer. Borulardaki suyu düşün. Üç kelimeyle buradaki her şeyi hesaplayabilirsin."),
    "t.word": ("Word", "Kelime"),
    "t.unit": ("Unit", "Birim"),
    "t.water": ("With water", "Suda karşılığı"),
    "w.volt": ("Voltage", "Gerilim"),
    "w.volt.is": ("how high the water stands, so how hard it pushes", "suyun yüksekliği, yani ne kadar güçlü ittiği"),
    "w.amp": ("Current", "Akım"),
    "w.amp.is": ("how much water flows by in a second", "saniyede ne kadar su aktığı"),
    "w.ohm": ("Resistance", "Direnç"),
    "w.ohm.is": ("how narrow the pipe is", "borunun ne kadar dar olduğu"),
    "small": (
        "Small amounts have short names. 1 A is 1000 mA (milliampere), and 1 mA is 1000 µA (microampere). 1 kΩ (kilo-ohm) is 1000 Ω. On a board you nearly always deal with mA and kΩ.",
        "Küçük miktarların kısa adları vardır. 1 A, 1000 mA (miliamper) eder; 1 mA da 1000 µA (mikroamper). 1 kΩ (kiloohm) ise 1000 Ω'dur. Kartta neredeyse hep mA ve kΩ görürsün."),
    "ring": ("Current needs a ring", "Akım halka ister"),
    "ring.text": (
        "Current starts at plus, runs through the parts and must find a way back to 0 V. If the ring is cut anywhere, nothing flows at all. The current is the same everywhere in a simple ring. Nothing is used up on the way; only the volts get fewer.",
        "Akım artıdan çıkar, parçalardan geçer ve 0 V'a geri dönecek bir yol bulmak zorundadır. Halka herhangi bir yerden kopuksa hiç akım geçmez. Tek yollu bir halkada akım her yerde aynıdır. Yolda akım harcanmaz, yalnızca volt azalır."),
    "law": ("Ohm's law", "Ohm yasası"),
    "law.text": (
        "current = volts / ohms\nvolts = current x ohms\nohms = volts / current\n\nAn example: a battery with 5 V, a resistor with 1000 Ω. 5 / 1000 = 0.005 A, so 5 mA.",
        "akım = volt / ohm\nvolt = akım x ohm\nohm = volt / akım\n\nBir örnek: 5 V'luk pil ve 1000 Ω'luk direnç. 5 / 1000 = 0,005 A, yani 5 mA."),
    "t.calc": ("The sum", "Hesabı"),
    "law.trick": (
        "A shortcut: volts divided by kΩ gives mA at once. 12 V and 4 kΩ: 12 / 4 = 3 mA.",
        "Kısa yol: voltu kΩ'a bölersen sonuç doğrudan mA çıkar. 12 V ile 4 kΩ: 12 / 4 = 3 mA."),
    "gate": ("Volts and gates together", "Volt ile kapılar bir arada"),
    "level.1": ("An output gives 5 V for 1 and 0 V for 0.", "Çıkış, 1 için 5 V, 0 için 0 V verir."),
    "level.2": ("Volts rise: an input reads 1 only from 3 V up.", "Volt yükseliyor: giriş ancak 3 V'tan sonra 1 okur."),
    "level.3": ("Volts fall: it stays 1 until 2 V are reached.", "Volt düşüyor: 2 V'a inene kadar 1 kalır."),
    "gate.text": (
        "Gates and real components share the same copper. A switch or a gate that says 1 pushes the trace to 5 V, one that says 0 pulls it to 0 V.\nThe other way round, an input reads the voltage:\n3 V or more is 1,\n2 V or less is 0.\nIn the table the slider W makes the voltage. Y shows it as a number: 51 is 1 V, 255 is 5 V. L is what the lamp reads. At 153 it is a hair below 3 V, because the battery loses a little itself.",
        "Kapılar ile gerçek elemanlar aynı bakırı kullanır. 1 diyen anahtar ya da kapı izi 5 V'a iter, 0 diyen 0 V'a çeker.\nTersine, bir giriş de gerilimi okur:\n3 V ve üstü 1,\n2 V ve altı 0.\nTabloda gerilimi W sürgüsü yapar. Y onu sayı olarak gösterir: 51, 1 V; 255, 5 V demektir. L, lambanın okuduğudur. 153'te gerilim 3 V'un kıl payı altındadır, çünkü pilin kendisi de azıcık kaybettirir."),
    "gate.keep": (
        "Between 2 and 3 V the input keeps what it had. So a voltage that trembles does not make a gate flicker. Look: 128 is 2.5 V both times. Coming from below it is still 0, coming from above still 1.",
        "2 ile 3 V arasında giriş eski değerini korur. Böylece titreyen bir gerilim kapıyı titretmez. Bak: 128 iki satırda da 2,5 V'tur. Aşağıdan gelince hâlâ 0, yukarıdan gelince hâlâ 1 okunur."),
    "b.levels": ("Turn W and watch when the lamp changes", "W'yi çevir, lambanın ne zaman değiştiğine bak"),
    "measure": ("Measure in the editor", "Editörde ölçmek"),
    "measure.text": (
        "You need no meter. Point at a trace: it shows its volts and what gates read there. Point at a part: it shows the volts across it and the current through it. Traces are plain copper at 0 V and get brighter and thicker towards 5 V. Below 0 V they turn blue. You find the parts under All > Volts and Amps.",
        "Ölçü aletine gerek yok. Bir izin üzerine gel: voltunu ve kapıların orada ne okuduğunu gösterir. Bir parçanın üzerine gel: iki ucu arasındaki voltu ve içinden geçen akımı gösterir. İzler 0 V'ta düz bakır rengindedir, 5 V'a yaklaştıkça parlar ve kalınlaşır. 0 V'un altında maviye döner. Parçalar Hepsi > Volt ve Amper listesindedir."),
    "limits": ("What the game can do", "Oyunun sınırları"),
    "limits.text": (
        "Voltages are worked out at once when something changes. Only capacitors need time; the game counts it in ticks, 20 in a second. Up to 48 points that are joined through real components can be worked out together, Ground not counted. With more the editor reports a problem. If you turn parts of the board into separate groups that are joined by gates only, each group has its own 48.",
        "Bir şey değişince gerilimler anında hesaplanır. Yalnızca kondansatörlere zaman gerekir; oyun bunu tick ile sayar, 20 tick bir saniyedir. Gerçek elemanlarla birbirine bağlı en fazla 48 nokta birlikte hesaplanabilir, Toprak sayılmaz. Daha fazlasında editör sorun gösterir. Devreyi, aralarında yalnızca kapı olan gruplara ayırırsan her grubun kendi 48 noktası olur."),
    "wrong": (
        "Volts do not flow, current does. \"There are 5 V on the trace, but nothing happens\" nearly always means that the way back to 0 V is missing.",
        "Volt akmaz, akım akar. \"İzde 5 V var ama hiçbir şey olmuyor\" diyorsan çoğunlukla 0 V'a dönüş yolu eksiktir."),
})

part("battery", {
    "scene.1": ("The ring is cut below. Nothing flows, the lamp stays dark.", "Halka altta kopuk. Akım geçmez, lamba yanmaz."),
    "scene.2": ("Close it, and the current runs from + round to -.", "Halkayı kapat: akım + ucundan çıkar, dolaşıp - ucuna döner."),
    "scene.3": ("More volts push harder: more current, more light.", "Daha çok volt daha güçlü iter: akım da ışık da artar."),
    "scene.4": ("Turned round, it pushes the wrong way. The LED blocks.", "Ters çevrilirse ters yöne iter. LED akımı geçirmez."),
    "what": (
        "The battery is a pump for current. It keeps its + end a fixed number of volts above its - end, whatever hangs on it. It never runs empty.",
        "Pil, akım için bir pompadır. Ucuna ne bağlarsan bağla, + ucunu - ucundan belli bir volt yukarıda tutar. Hiç bitmez."),
    "pin.+": ("plus: the current comes out here", "artı: akım buradan çıkar"),
    "pin.-": ("minus: the current comes back here", "eksi: akım buraya döner"),
    "how": (
        "The volts count from - to +. If there is no Ground part in the circuit, the - end of its first battery counts as 0 V, so + is at 5 V with a 5 V battery.\nHow much current flows is not up to the battery. What hangs on it decides: volts divided by ohms.",
        "Volt, - ucundan + ucuna doğru sayılır. Devrede Toprak parçası yoksa ilk pilin - ucu 0 V sayılır; yani 5 V'luk pilde + ucu 5 V'tadır.\nNe kadar akım geçeceğine pil karar vermez. Ona bağladıkların karar verir: volt bölü ohm."),
    "how.inner": (
        "Inside the battery there is half an ohm. You notice it only at large currents: with 10 Ω from + to - about 476 mA flow and 5 V become 4.76 V. The battery itself is never harmed by this. An LED is.",
        "Pilin içinde yarım ohm vardır. Bunu yalnızca büyük akımlarda fark edersin: + ile - arasına 10 Ω koyunca yaklaşık 476 mA akar, 5 V da 4,76 V'a iner. Pil bundan zarar görmez, LED görür."),
    "table.text": ("A red LED behind 330 Ω, with different batteries:", "330 Ω'luk direncin arkasında kırmızı LED, farklı pillerle:"),
    "setting": (
        "Voltage: 1 to 24 V, 5 V at the start. Click the battery and use the buttons: - and + change it by 1 V, -- and ++ by 5 V. Gates want 3 to 5 V; take 9, 12 or 24 V only for circuits without gates or with a transistor in between.",
        "Gerilim: 1 ile 24 V arası, başta 5 V. Pile tıkla ve düğmeleri kullan: - ve + 1 V, -- ve ++ 5 V değiştirir. Kapılara 3-5 V yeter; 9, 12 ya da 24 V'u kapısız devrelerde veya araya transistör koyduğunda kullan."),
    "two": ("Two batteries", "İki pil"),
    "two.text": (
        "In a row the volts add up: join - of the first to + of the second. 5 V and 5 V make 10 V between the outer ends. With 1 kΩ and a green LED 7.9 mA flow.\nDo not join the + ends of two batteries with different volts. The stronger one then pushes a huge current into the weaker one, and the voltage lands in between.",
        "Arka arkaya bağlanınca voltlar toplanır: birincinin - ucunu ikincinin + ucuna bağla. 5 V ile 5 V, dıştaki uçlar arasında 10 V eder. 1 kΩ ve yeşil LED ile 7,9 mA geçer.\nVoltu farklı iki pilin + uçlarını birbirine bağlama. Güçlü olan zayıfa çok büyük akım basar, gerilim de ikisinin arasında bir yerde kalır."),
    "b.two": ("5 V + 5 V = 10 V, point at the traces", "5 V + 5 V = 10 V, izlerin üzerine gel"),
    "use": (
        "Everything that should work by itself, without a switch in front: a pilot light, the supply of a transistor, the voltage for a slider.\n1. Put down a battery, a 330 Ω resistor and an LED.\n2. + to the resistor, resistor to A of the LED.\n3. K of the LED back to -.\nThe part only feeds what hangs on its ends. It does not replace the power that a large board needs in the world.",
        "Önünde anahtar olmadan kendi kendine çalışacak her şey için: güç ışığı, transistörün beslemesi, sürgünün gerilimi.\n1. Bir pil, 330 Ω'luk direnç ve LED koy.\n2. + ucunu dirence, direnci LED'in A ucuna bağla.\n3. LED'in K ucunu - ucuna geri bağla.\nBu parça yalnızca uçlarına bağlı olanı besler. Büyük bir kartın dünyada istediği enerjinin yerini tutmaz."),
    "wrong": (
        "Only + is wired. Without a way back to - (or to Ground, if - is joined to Ground too) nothing flows. The second most common: an LED straight on the battery, without a resistor. It burns out in a quarter of a second.",
        "Yalnızca + ucu bağlanır. - ucuna dönüş yoksa (ya da - ucu da Toprağa bağlıysa Toprağa) akım geçmez. İkinci sık hata: LED'i dirençsiz, doğrudan pile bağlamak. Çeyrek saniyede yanıp bozulur."),
} | light("off", "dim", "good", "full", "burns"))

part("ground", {
    "scene.1": ("Ground is the floor: 0 V. All heights are measured from it.", "Toprak zemindir: 0 V. Bütün yükseklikler ondan ölçülür."),
    "scene.2": ("All Grounds are one point, even without a trace.", "Bütün Topraklar tek noktadır, aralarında iz olmasa bile."),
    "scene.3": ("The switch gives 5 V, and the current goes home through Ground.", "Anahtar 5 V verir, akım Toprak üzerinden döner."),
    "scene.4": ("Without Ground there is no way back: it stays dark.", "Toprak olmazsa dönüş yolu yoktur: lamba yanmaz."),
    "what": (
        "Ground is the point that counts as 0 V. It is like sea level on a map: only with it does \"5 V\" mean something. And it is the way home for the current.",
        "Toprak, 0 V sayılan noktadır. Haritadaki deniz seviyesi gibidir: \"5 V\" demek ancak onunla anlam kazanır. Akımın eve dönüş yolu da odur."),
    "pin.0V": ("always exactly 0 V", "her zaman tam 0 V"),
    "how": (
        "- All Grounds on a board are joined, as if a trace ran between them. That saves you long traces.\n- A trace on Ground stays at 0 V, whatever pushes it. Even a switch that is on cannot lift it; gates read 0 there.\n- Ground swallows any current.",
        "- Karttaki bütün Topraklar, aralarında iz varmış gibi birbirine bağlıdır. Böylece uzun iz çekmezsin.\n- Toprağa bağlı iz, onu ne iterse itsin 0 V'ta kalır. Açık bir anahtar bile onu yükseltemez, kapılar orada 0 okur.\n- Toprak ne kadar akım gelirse gelsin yutar."),
    "without": (
        "Do you always need it? With a battery you can do without: the - end of the first battery of the circuit then counts as 0 V. If the voltage comes from a switch or a gate, you need Ground. A gate output that is 0 also pulls to 0 V and can take the current back.",
        "Her zaman gerekli mi? Pil varsa onsuz da olur: o zaman devredeki ilk pilin - ucu 0 V sayılır. Gerilim bir anahtardan ya da kapıdan geliyorsa Toprak gerekir. 0 veren bir kapı çıkışı da 0 V'a çeker ve akımı geri alabilir."),
    "use": (
        "Put a Ground beside every part that needs 0 V instead of drawing one long trace round the board: under each LED, at E of each NPN, at the lower end of each capacitor. If there is a battery too, join its - end to a Ground, or it has no part in the circuit.",
        "Kartın çevresine tek bir uzun iz çekmek yerine 0 V isteyen her parçanın yanına bir Toprak koy: her LED'in altına, her NPN'in E ucuna, her kondansatörün alt ucuna. Devrede pil de varsa - ucunu bir Toprağa bağla, yoksa pil devreye katılamaz."),
    "b.two": ("Two Grounds, no trace between them", "İki Toprak, aralarında iz yok"),
    "wrong": (
        "The battery is not joined to Ground. If the LED ends at Ground but - of the battery hangs free, the ring is open and nothing flows.",
        "Pil Toprağa bağlanmamış. LED Toprakta bitiyor ama pilin - ucu boştaysa halka açıktır, akım geçmez."),
})

part("resistor", {
    "scene.1": ("330 Ω lets 9.4 mA through. The LED is bright.", "330 Ω, 9,4 mA geçirir. LED parlak yanar."),
    "scene.2": ("2.2 kΩ is much narrower: 1.5 mA, dim light.", "2,2 kΩ çok daha dardır: 1,5 mA geçer, ışık sönük."),
    "scene.3": ("10 kΩ: only 0.3 mA are left, a faint glow.", "10 kΩ: geriye 0,3 mA kalır, LED zor seçilir."),
    "what": (
        "A resistor holds the current back. It is the narrow place in the pipe, and the most important protection for LEDs and transistors.",
        "Direnç akımı kısar. Borudaki dar yerdir ve LED ile transistörü koruyan en önemli parçadır."),
    "pin.A": ("one end", "bir ucu"),
    "pin.B": ("the other end, A and B are alike", "öbür ucu, A ile B aynıdır"),
    "how": (
        "current = volts across it / ohms\nThe volts across it are the difference between its two ends. If both ends have the same voltage, nothing flows. It works alike in both directions, answers at once and never burns.",
        "akım = üzerindeki volt / ohm\nÜzerindeki volt, iki ucu arasındaki farktır. İki uç aynı gerilimdeyse akım geçmez. İki yönde de aynı çalışır, anında tepki verir ve hiç yanmaz."),
    "calc": ("Which one for my LED?", "LED'ime hangisi?"),
    "calc.1": ("The battery gives 5 V to share out.", "Pil, paylaştırılacak 5 V verir."),
    "calc.2": ("A red LED takes about 1.9 V for itself. 3.1 V are left.", "Kırmızı LED kendine 1,9 V kadar alır. Geriye 3,1 V kalır."),
    "calc.3": ("The resistor gets the rest and sets the current.", "Kalan dirence düşer, akımı da o belirler."),
    "calc.text": (
        "ohms = (volts - LED volts) / current\nAn LED is bright at about 10 mA, which is 0.01 A. With 5 V: (5 - 1.9) / 0.01 = 310 Ω. That value is not sold; the next one is 330 Ω. It gives 3.1 / 330 = 9.4 mA. When in doubt take the larger one.",
        "ohm = (volt - LED'in voltu) / akım\nLED yaklaşık 10 mA'de, yani 0,01 A'de parlak yanar. 5 V için: (5 - 1,9) / 0,01 = 310 Ω. Bu değer satılmaz, bir üstü 330 Ω'dur. Onunla 3,1 / 330 = 9,4 mA geçer. Kararsız kalırsan büyüğünü seç."),
    "calc.nine": (
        "And at 9 V: (9 - 1.9) / 0.01 = 710 Ω, so 680 Ω. For the usual batteries:",
        "9 V'ta: (9 - 1,9) / 0,01 = 710 Ω, yani 680 Ω. Sık kullanılan piller için:"),
    "table.text": ("Battery 5 V, red LED, and only the resistor changes:", "5 V'luk pil, kırmızı LED; yalnızca direnç değişiyor:"),
    "setting": (
        "10 Ω to 1 MΩ (a million ohms), 330 Ω at the start. Click the resistor: - and + go to the next value that is sold, -- and ++ make it ten times smaller or larger. The steps are 10, 15, 22, 33, 47, 68, then 100, 150, 220 and so on.",
        "10 Ω ile 1 MΩ (bir milyon ohm) arası, başta 330 Ω. Dirence tıkla: - ve + satılan bir sonraki değere geçer, -- ve ++ on kat küçültür ya da büyütür. Basamaklar 10, 15, 22, 33, 47, 68, sonra 100, 150, 220 diye gider."),
    "code": ("The coloured rings", "Renkli halkalar"),
    "code.1": ("Orange 3, orange 3, brown: one zero. 330 Ω.", "Turuncu 3, turuncu 3, kahverengi: bir sıfır. 330 Ω."),
    "code.2": ("Yellow 4, violet 7, red: two zeros. 4700 Ω, or 4.7 kΩ.", "Sarı 4, mor 7, kırmızı: iki sıfır. 4700 Ω, yani 4,7 kΩ."),
    "code.3": ("Brown 1, black 0, orange: three zeros. 10 000 Ω.", "Kahverengi 1, siyah 0, turuncu: üç sıfır. 10 000 Ω."),
    "code.text": (
        "The rings on the part show its value, as on real ones. The first two are digits, the third says how many zeros follow. The gold ring at the end is always the same here; start reading at the other side.",
        "Parçanın üstündeki halkalar, gerçeğinde olduğu gibi değerini gösterir. İlk ikisi rakamdır, üçüncüsü kaç sıfır geleceğini söyler. Sondaki altın halka burada hep aynıdır; okumaya öbür taraftan başla."),
    "t.colour": ("Colour", "Renk"),
    "c.0": ("black", "siyah"), "c.1": ("brown", "kahverengi"), "c.2": ("red", "kırmızı"), "c.3": ("orange", "turuncu"), "c.4": ("yellow", "sarı"),
    "c.5": ("green", "yeşil"), "c.6": ("blue", "mavi"), "c.7": ("violet", "mor"), "c.8": ("grey", "gri"), "c.9": ("white", "beyaz"),
    "several": ("Several together", "Birkaçı bir arada"),
    "several.text": (
        "One after the other: the ohms add up. 330 Ω and 330 Ω make 660 Ω; from 5 V that is 7.6 mA.\nSide by side: the current has two ways, so more gets through. Two of 330 Ω act like 165 Ω and take 30 mA from 5 V.\nThat is how you make values that are not in the list.",
        "Arka arkaya: ohm'lar toplanır. 330 Ω ile 330 Ω, 660 Ω eder; 5 V'ta 7,6 mA geçer.\nYan yana: akımın iki yolu olur, daha çok geçer. İki tane 330 Ω, 165 Ω gibi davranır ve 5 V'tan 30 mA çeker.\nListede olmayan değerleri böyle yaparsın."),
    "use": (
        "- 330 Ω in front of an LED at 5 V.\n- 10 kΩ in front of the base B of a transistor.\n- 1 kΩ from + to C of a transistor, so that the trace goes up to 5 V when the transistor is closed.\n- With a capacitor: it sets how long the capacitor takes to fill.\n- Two in a row divide a voltage, see the potentiometer.",
        "- 5 V'ta LED'in önüne 330 Ω.\n- Transistörün B (baz) ucunun önüne 10 kΩ.\n- + ile transistörün C ucu arasına 1 kΩ: transistör kapalıyken iz 5 V'a çıkar.\n- Kondansatörle birlikte: dolma süresini belirler.\n- Arka arkaya iki tanesi gerilimi böler, potansiyometreye bak."),
    "wrong": (
        "Too few zeros. 33 Ω instead of 330 Ω, and the LED gets 89 mA and burns out. Look at the third ring: brown is right, black is too little.",
        "Sıfırı eksik koymak. 330 Ω yerine 33 Ω seçersen LED'den 89 mA geçer ve LED yanıp bozulur. Üçüncü halkaya bak: kahverengiyse doğru, siyahsa az."),
} | light("off", "faint", "dim", "good", "full", "edge", "burns"))

part("pot", {
    "scene.1": ("Slider down at B: W has the voltage of B, 0 V.", "Sürgü aşağıda, B'de: W'de B'nin gerilimi vardır, 0 V."),
    "scene.2": ("Slider up at A: W has the voltage of A, 5 V.", "Sürgü yukarıda, A'da: W'de A'nın gerilimi vardır, 5 V."),
    "scene.3": ("In between W takes any voltage you like.", "Arada W istediğin her gerilimi alır."),
    "what": (
        "A potentiometer is a resistor with a slider. The slider W touches the track somewhere between A and B and picks up the voltage there. A volume knob works like this.",
        "Potansiyometre, sürgülü dirençtir. W sürgüsü, A ile B arasındaki yola bir yerinden değer ve oradaki gerilimi alır. Ses düğmesi de böyle çalışır."),
    "pin.A": ("upper end of the track, usually at +", "yolun üst ucu, genelde + ucuna"),
    "pin.B": ("lower end of the track, usually at 0 V", "yolun alt ucu, genelde 0 V'a"),
    "pin.W": ("the slider: here the voltage comes out", "sürgü: gerilim buradan çıkar"),
    "how": (
        "The slider has positions from 0 (at B) to 255 (at A). It divides the track into two resistors that share the voltage:\nW = volts x position / 255\nAt 5 V position 128 gives 5 x 128 / 255 = 2.5 V. Each side keeps at least 1 Ω, even at the very end.",
        "Sürgünün 0 (B'de) ile 255 (A'da) arası konumları vardır. Yolu, gerilimi paylaşan iki dirence böler:\nW = volt x konum / 255\n5 V'ta 128 konumu 5 x 128 / 255 = 2,5 V verir. En uçta bile her tarafta en az 1 Ω kalır."),
    "table.text": ("On the practice board the converter turns the volts at W into a number, 51 for each volt. With 5 V it is simply the position:", "Deneme kartında dönüştürücü, W'deki voltu sayıya çevirir: her volt için 51. 5 V'ta bu, doğrudan sürgünün konumudur:"),
    "divider": ("Two resistors do the same", "İki direnç de aynısını yapar"),
    "divider.1": ("Two equal resistors: in the middle there is half of it.", "İki eşit direnç: ortada gerilimin yarısı olur."),
    "divider.2": ("10 kΩ above, 6.8 kΩ below: 12 V become 4.9 V.", "Üstte 10 kΩ, altta 6,8 kΩ: 12 V, 4,9 V olur."),
    "divider.3": ("Whatever draws current in the middle pulls the voltage down.", "Ortadan akım çeken şey gerilimi aşağı çeker."),
    "divider.text": (
        "This is called a voltage divider:\nvolts in the middle = volts x lower / (upper + lower)\nWith 12 V, 10 kΩ and 6.8 kΩ: 12 x 6.8 / 16.8 = 4.86 V. So 12 V fit an input that wants 5 V at most.",
        "Buna gerilim bölücü denir:\nortadaki volt = volt x alt / (üst + alt)\n12 V, 10 kΩ ve 6,8 kΩ ile: 12 x 6,8 / 16,8 = 4,86 V. Böylece 12 V, en çok 5 V isteyen bir girişe sığar."),
    "divider.load": (
        "The sum is right only if almost no current leaves W. Gate inputs and the converter take none. For anything else the load should have at least ten times the ohms of the divider. A 10 kΩ potentiometer in the middle, with something hanging from W to 0 V:",
        "Hesap, W'den neredeyse hiç akım çekilmezse doğru çıkar. Kapı girişleri ve dönüştürücü hiç çekmez. Başka bir şey bağlıyorsan onun ohm'u, bölücününkinin en az on katı olmalı. Ortada duran 10 kΩ'luk potansiyometre ve W ile 0 V arasına bağlanan yük:"),
    "t.load": ("Load", "Yük"),
    "l.none": ("nothing on it: correct", "yük yok: doğru"),
    "l.little": ("hardly changes", "neredeyse aynı"),
    "l.some": ("clearly too low", "belirgin düşük"),
    "l.much": ("the voltage collapses", "gerilim çöker"),
    "setting": (
        "Size of the whole track: 10 Ω to 1 MΩ, 10 kΩ at the start. Click it to select it: - and + go to the next value, -- and ++ to ten times. The size does not change the volts at W, only how much current runs through the track: 0.5 mA with 5 V and 10 kΩ.",
        "Bütün yolun değeri: 10 Ω ile 1 MΩ arası, başta 10 kΩ. Seçmek için parçaya tıkla; - ve + sonraki değere, -- ve ++ on katına geçer. Bu değer W'deki voltu değiştirmez, yalnızca yoldan ne kadar akım geçtiğini belirler: 5 V ve 10 kΩ ile 0,5 mA."),
    "turn": (
        "Moving the slider: point at it and turn the mouse wheel, one step at a time, with Shift 16. In the running editor a left click adds 8 and a right click takes 1 away. On the finished board in the world a right-click adds 16, and sneaking with empty hands takes 16 away. In this book a click is 16. When the circuit restarts, the slider stands in the middle, at 128.",
        "Sürgüyü oynatmak: üzerine gel ve fare tekerleğini çevir, her adım 1'dir, Shift ile 16. Çalışan editörde sol tık 8 artırır, sağ tık 1 azaltır. Dünyadaki bitmiş kartta sağ tık 16 artırır, ellerin boşken eğilip tıklamak 16 azaltır. Bu kitapta bir tık 16'dır. Devre yeniden başlayınca sürgü ortada, 128'de durur."),
    "use": (
        "A knob for a machine: A to +, B to 0 V, W into Volts to Number, and from there into a comparison or a Speed Controller Out.\nOr a dimmer: W through 330 Ω to an LED. Take a small potentiometer, 1 kΩ, because the LED draws current. The LED stays dark for the first part of the way, since it needs about 1.8 V to begin.",
        "Bir makineye ayar düğmesi: A'yı + ucuna, B'yi 0 V'a, W'yi Volttan Sayıya parçasına bağla; oradan da karşılaştırmaya ya da Makine Hızı Çıkışı'na git.\nYa da ışık kısıcı: W'yi 330 Ω üzerinden LED'e bağla. LED akım çektiği için küçük bir potansiyometre seç, 1 kΩ. LED yolun başında yanmaz, çünkü yanmaya başlaması için yaklaşık 1,8 V gerekir."),
    "b.dimmer": ("Click W to dim the LED", "LED'i kısmak için W'ye tıkla"),
    "wrong": (
        "An LED straight on W, without a resistor. It looks fine in the middle, but with the slider at A only 1 Ω is left and the LED burns out. Always put 330 Ω behind W.",
        "LED'i dirençsiz, doğrudan W'ye bağlamak. Ortadayken sorun çıkmaz, ama sürgü A'ya gelince arada yalnızca 1 Ω kalır ve LED yanıp bozulur. W'nin arkasına hep 330 Ω koy."),
} | light("off", "dim", "half", "good"))

part("capacitor", {
    "scene.1": ("Current flows in and it fills: fast at first, then slower.", "Akım girer, kondansatör dolar: önce hızlı, sonra yavaş."),
    "scene.2": ("Cut it off, and it keeps its voltage.", "Bağlantıyı kes: gerilimini korur."),
    "scene.3": ("Now it feeds the lamp itself, until it is empty.", "Şimdi lambayı kendisi besler, boşalana kadar."),
    "what": (
        "A capacitor is a small tank for current. It fills when more voltage is outside than inside, and gives everything back when there is less outside. That takes time, and time is what you use it for.",
        "Kondansatör, akım için küçük bir depodur. Dışarıdaki gerilim içindekinden yüksekse dolar, düşükse aldığını geri verir. Bu zaman alır; zaten onu zaman elde etmek için kullanırsın."),
    "pin.A": ("one plate, usually the filling side", "bir plaka, genelde dolan taraf"),
    "pin.B": ("the other plate, usually at 0 V; both ends are alike", "öbür plaka, genelde 0 V'ta; iki uç aynıdır"),
    "inside": ("What happens inside", "İçinde ne olur"),
    "inside.1": ("Charge gathers on both plates. It cannot cross the gap.", "Yük iki plakada toplanır. Aradaki boşluğu geçemez."),
    "inside.2": ("Full: the plates push back, nothing more gets in.", "Doldu: plakalar geri iter, artık yük giremez."),
    "inside.3": ("Give the charge a way out and it runs back.", "Yüke çıkış yolu ver, geri akar."),
    "inside.text": (
        "Inside there are two metal plates that do not touch. Current pushes charge onto one plate and pulls the same amount off the other. So for a moment it looks as if current ran through, although nothing crosses the gap. The more charge there is, the more volts between the plates, and the harder they push back. When they push as hard as the battery, the current stops.\nSo: a steady voltage is blocked, a change gets through for a moment.",
        "İçinde birbirine değmeyen iki metal plaka vardır. Akım bir plakaya yük iter, öbüründen de aynı kadarını çeker. Bu yüzden boşluğu hiçbir şey geçmediği hâlde bir an akım geçiyormuş gibi görünür. Yük arttıkça plakalar arasındaki volt artar, plakalar daha güçlü geri iter. Pil kadar güçlü ittiklerinde akım durur.\nYani sabit gerilimi durdurur, değişimi bir an geçirir."),
    "time": ("Resistor and capacitor make time", "Direnç ile kondansatör zaman yapar"),
    "time.1": ("10 kΩ and 100 µF: after 1 second it is almost two thirds full.", "10 kΩ ve 100 µF: 1 saniye sonra neredeyse üçte ikisi dolar."),
    "time.2": ("At 3 V a gate or lamp behind it reads 1: after 0.9 s.", "3 V'ta arkasındaki kapı ya da lamba 1 okur: 0,9 saniye sonra."),
    "time.3": ("A larger capacitor needs longer for the same way.", "Büyük kondansatör aynı yolu daha uzun sürede alır."),
    "time.text": (
        "Multiply: ohms x farads = seconds. This time is called RC.\n10 kΩ x 100 µF = 10 000 x 0.0001 = 1 second.\nShortcut: kΩ x µF gives thousandths of a second, 10 x 100 = 1000.\nAfter one RC it is 63 out of 100 full, after five RC practically full. Emptying takes just as long. With RC = 1 second and 5 V:",
        "Çarp: ohm x farad = saniye. Bu süreye RC denir.\n10 kΩ x 100 µF = 10 000 x 0,0001 = 1 saniye.\nKısa yol: kΩ x µF, saniyenin binde birini verir, 10 x 100 = 1000.\nBir RC sonra yüzde 63'ü, beş RC sonra neredeyse tamamı dolar. Boşalması da aynı süreyi alır. RC = 1 saniye ve 5 V ile:"),
    "t.second": ("Seconds", "Saniye"),
    "t.full": ("Full", "Doluluk"),
    "p.40": ("39 of 100", "100'de 39"), "p.63": ("63 of 100", "100'de 63"), "p.86": ("86 of 100", "100'de 86"), "p.95": ("95 of 100", "100'de 95"), "p.99": ("99 of 100", "100'de 99"),
    "time.lamp": (
        "When does a gate behind it notice? At 3 V, that is after about 0.9 x RC. On the way down it is 2 V, again after 0.9 x RC. Counted by the simulator from the click on the switch:",
        "Arkasındaki kapı bunu ne zaman fark eder? 3 V'ta, yani yaklaşık 0,9 x RC sonra. İnerken sınır 2 V'tur, o da 0,9 x RC sürer. Simülatörün anahtara basıldıktan sonra saydığı süreler:"),
    "t.lamp": ("Lamp on after", "Lamba yanana dek"),
    "d.2": ("2 ticks", "2 tick"),
    "d.19": ("19 ticks, 0.95 s", "19 tick, 0,95 s"),
    "d.184": ("184 ticks, 9.2 s", "184 tick, 9,2 s"),
    "how": (
        "- It does not matter which way round you put it in, and no voltage harms it.\n- Without a resistor it fills through whatever hangs before it. On a switch that is on, 100 µF are full after one tick.\n- Several side by side add up: 100 µF and 100 µF make 200 µF.\n- A restart of the circuit empties it.\n- Times shorter than a tick (a twentieth of a second) cannot be seen.",
        "- Hangi yönde taktığın fark etmez, hiçbir gerilim ona zarar vermez.\n- Direnç yoksa önünde ne varsa onun üzerinden dolar. Açık bir anahtara bağlı 100 µF, bir tick'te dolar.\n- Yan yana olanlar toplanır: 100 µF ile 100 µF, 200 µF eder.\n- Devre yeniden başlayınca boşalır.\n- Bir tick'ten (saniyenin yirmide biri) kısa süreler görülmez."),
    "setting": (
        "1 µF to 10 000 µF, 100 µF at the start. µF means microfarad, a millionth of a farad. Click the part: - and + go through 1, 2, 5, 10, 22, 47, 100, 220, 470, 1000, 2200, 4700, 10 000. -- and ++ jump three steps, about ten times.",
        "1 µF ile 10 000 µF arası, başta 100 µF. µF mikrofarad demektir, faradın milyonda biri. Parçaya tıkla: - ve + şu değerler arasında gezer: 1, 2, 5, 10, 22, 47, 100, 220, 470, 1000, 2200, 4700, 10 000. -- ve ++ üç basamak atlar, yaklaşık on kat."),
    "fade": (
        "Here 1000 µF feed an LED through 1 kΩ, so RC is 1 second. In the table T! means press the button, ~30 means wait 30 ticks. The LED goes out after 64 ticks, about 3 seconds; the first half second of that the button itself is still on.",
        "Burada 1000 µF, LED'i 1 kΩ üzerinden besler; RC 1 saniyedir. Tabloda T! düğmeye bas, ~30 ise 30 tick bekle demektir. LED 64 tick, yani yaklaşık 3 saniye sonra söner; bunun ilk yarım saniyesinde düğme hâlâ basılıdır."),
    "use": (
        "A delay without a clock: a door that opens a little late, a lamp that stays on a while, or an input that ignores very short pulses.\n1. Switch or gate into a 10 kΩ resistor.\n2. Behind it the A end of a 100 µF capacitor, its B end to Ground.\n3. From the same point into the gate or lamp.",
        "Saat parçası olmadan gecikme: biraz geç açılan kapı, bir süre daha yanan lamba ya da çok kısa sinyalleri önemsemeyen giriş.\n1. Anahtarı ya da kapıyı 10 kΩ'luk dirence bağla.\n2. Arkasına 100 µF'lık kondansatörün A ucunu bağla, B ucu Toprağa.\n3. Aynı noktadan kapıya ya da lambaya git."),
    "b.slow": ("Turn on A and wait a moment", "A'yı aç ve biraz bekle"),
    "slow.text": (
        "On after 19 ticks, and after a long time on (~99) it also takes 19 ticks to go out:",
        "19 tick sonra yanar. Uzun süre açık kaldıktan (~99) sonra sönmesi de 19 tick sürer:"),
    "blink": (
        "If a NOT gate fills and empties its own capacitor, it runs back and forth between 2 and 3 V for ever: a blinker. With 10 kΩ and 100 µF one round takes about 17 ticks, 0.8 seconds.",
        "Bir NOT kapısı kendi kondansatörünü doldurup boşaltırsa gerilim durmadan 2 ile 3 V arasında gidip gelir: işte flaşör. 10 kΩ ve 100 µF ile bir tur yaklaşık 17 tick, 0,8 saniye sürer."),
    "wrong": (
        "No resistor in the way. Then it fills within a tick, and there is no delay. And the other way round: a full capacitor needs a way to empty itself, or it keeps its voltage and the lamp stays on.",
        "Yolda direnç yok. O zaman bir tick'te dolar, gecikme olmaz. Tersi de var: dolu kondansatörün boşalacak bir yolu olmalı, yoksa gerilimini korur ve lamba sönmez."),
})

part("diode", {
    "scene.1": ("From A to K the current gets through.", "Akım A'dan K'ye geçer."),
    "scene.2": ("Turned round it is shut. Nothing gets through.", "Ters çevrilince kapalıdır. Hiçbir şey geçmez."),
    "scene.3": ("Two switches, one lamp: each can light it, none disturbs the other.", "İki anahtar, bir lamba: ikisi de yakabilir, birbirini bozmaz."),
    "scene.4": ("Without diodes the current runs back into the switch that is off.", "Diyot olmazsa akım kapalı anahtara geri kaçar."),
    "what": (
        "A diode is a one-way street, a door that opens to one side only. On the drawing the triangle points the way and the bar at K is the wall.",
        "Diyot tek yönlü yoldur, yalnızca bir yana açılan kapıdır. Çizimde üçgen yönü gösterir, K tarafındaki çubuk da duvardır."),
    "pin.A": ("anode: the current goes in here", "anot: akım buradan girer"),
    "pin.K": ("cathode, the end with the ring: it comes out here", "katot, halkalı uç: akım buradan çıkar"),
    "how": (
        "It conducts as soon as A is about 0.6 V higher than K. If A is lower, it blocks completely, at any voltage. It has no settings and does not burn here, so take care of what stands behind it.",
        "A, K'den yaklaşık 0,6 V yüksek olur olmaz iletir. A daha düşükse gerilim ne olursa olsun tamamen kapalıdır. Ayarı yoktur ve burada yanmaz; sen yine de arkasındaki parçaya dikkat et."),
    "drop.1": ("The door costs a toll: of 5 V about 4.3 V arrive.", "Kapının bir ücreti var: 5 V'un yaklaşık 4,3 V'u ulaşır."),
    "drop.2": ("Two in a row cost twice as much.", "Arka arkaya iki tanesi iki kat alır."),
    "drop.text": (
        "What is missing is called the forward voltage. It hardly changes, even if a thousand times as much current flows. For your sums take 0.7 V. The resistor behind it then gets 5 - 0.7 = 4.3 V. A gate still reads 1 there, since it wants 3 V.",
        "Eksilen volta ileri yön gerilimi denir. Bin kat akım geçse bile pek değişmez. Hesapta 0,7 V al. Arkasındaki dirence 5 - 0,7 = 4,3 V kalır. Kapı burada yine 1 okur, çünkü ona 3 V yeter."),
    "t.drop": ("Stays on the diode", "Diyotta kalan"),
    "without": (
        "Try the same without diodes: the editor reports a short circuit, because two outputs pull at one trace, one to 5 V and one to 0 V. The diodes let each switch push but not pull.",
        "Aynısını diyotsuz dene: editör kısa devre gösterir, çünkü iki çıkış aynı izi çeker, biri 5 V'a, biri 0 V'a. Diyotlar her anahtarın itmesine izin verir, çekmesine vermez."),
    "use": (
        "- OR without a gate: any number of switches or gates, a diode behind each, all K ends joined. One that is on is enough. Put a 10 kΩ resistor from there to Ground if a gate should read it, so that it falls back to 0.\n- Fill a capacitor fast through the diode and let it empty slowly through a resistor. The practice board of the capacitor does that.",
        "- Kapısız OR: istediğin kadar anahtar ya da kapı koy, her birinin arkasına bir diyot, bütün K uçlarını birleştir. Birinin açık olması yeter. Bunu bir kapı okuyacaksa oradan Toprağa 10 kΩ koy ki 0'a geri dönsün.\n- Kondansatörü diyottan hızlı doldur, dirençten yavaş boşalt. Kondansatörün deneme kartı bunu yapar."),
    "wrong": (
        "The diode is the wrong way round. Nothing flows, and nothing breaks either. Turn it: the ring K must look towards 0 V. Select it and press R twice, then wire it again.",
        "Diyot ters takılmış. Akım geçmez, bir şey de bozulmaz. Çevir: halkalı K ucu 0 V tarafına bakmalı. Parçayı seç, iki kez R'ye bas ve yeniden bağla."),
})

part("diode_led", {
    "scene.1": ("Current goes in at A, out at K, and it shines.", "Akım A'dan girer, K'den çıkar ve LED yanar."),
    "scene.2": ("Turned round it blocks like any diode.", "Ters çevrilirse her diyot gibi kapalıdır."),
    "scene.3": ("Without a resistor far too much flows. It burns out.", "Dirençsiz çok fazla akım geçer. LED yanıp bozulur."),
    "scene.4": ("More current, more light. At 20 mA it is as bright as it gets.", "Akım arttıkça ışık artar. 20 mA'de en parlak hâlindedir."),
    "what": (
        "A light-emitting diode, LED for short, is a diode that shines when current flows through it. The LED lamp from the panel list is something else: it reads only 1 or 0 and needs no resistor. This one is real: it can be dimmed, and it can burn out.",
        "Işık yayan diyot, kısaca LED, içinden akım geçince yanan bir diyottur. Panel listesindeki LED Lamba başkadır: yalnızca 1 ya da 0 okur ve direnç istemez. Bu ise gerçektir: kısılabilir, yanıp bozulabilir."),
    "pin.A": ("anode, the plus side", "anot, artı tarafı"),
    "pin.K": ("cathode, towards 0 V", "katot, 0 V tarafı"),
    "how": (
        "It keeps a nearly fixed voltage for itself, about 1.9 V if it is red. If it gets less, it stays dark. If it gets more, the current shoots up. It cannot hold the current back itself, that is why a resistor must do it.",
        "Üzerinde neredeyse sabit bir gerilim tutar, kırmızıda yaklaşık 1,9 V. Daha azını verirsen yanmaz. Daha fazlasını verirsen akım birden fırlar. Akımı kendisi kısamaz, bunu direncin yapması bu yüzden gerekir."),
    "light": (
        "It begins to glow at 0.2 mA and is at its brightest from 20 mA. With 5 mA it is already half as bright, so you save nothing by going to the limit.",
        "0,2 mA'de yanmaya başlar, 20 mA'den sonra en parlak hâlindedir. 5 mA'de bile yarı parlaklığa ulaşır, yani sınıra dayanmanın bir faydası yok."),
    "colours": ("Colours and their volts", "Renkler ve voltları"),
    "colours.text": (
        "Each colour needs its own voltage. Blue, white and violet need 3 V and more, so with a 3 V battery they only glow faintly. The table shows the volts and the current at 5 V with 330 Ω:",
        "Her rengin kendi gerilimi vardır. Mavi, beyaz ve mor 3 V ya da biraz fazlasını ister, bu yüzden 3 V'luk pille çok sönük yanarlar. Tablo, 5 V ve 330 Ω ile voltu ve akımı gösterir:"),
    "t.colour": ("Colour", "Renk"),
    "k.0": ("Red", "Kırmızı"), "k.1": ("Amber", "Sarı"), "k.2": ("Green", "Yeşil"), "k.3": ("Blue", "Mavi"), "k.4": ("White", "Beyaz"), "k.5": ("Violet", "Mor"),
    "size": ("The right resistor", "Doğru direnç"),
    "size.text": (
        "ohms = (volts - LED volts) / 0.01 A\nRed at 5 V: (5 - 1.9) / 0.01 = 310, so 330 Ω.\nBlue at 5 V: (5 - 3) / 0.01 = 200, so 220 Ω.\nFor a red one:",
        "ohm = (volt - LED'in voltu) / 0,01 A\n5 V'ta kırmızı: (5 - 1,9) / 0,01 = 310, yani 330 Ω.\n5 V'ta mavi: (5 - 3) / 0,01 = 200, yani 220 Ω.\nKırmızı için:"),
    "burn": ("Burning out", "Yanıp bozulma"),
    "burn.text": (
        "More than 50 mA for 5 ticks, a quarter of a second, and it is broken. If the current drops below 50 mA before that, it cools down at once. Here the resistor has only 10 Ω and 85 mA flow. A=1 turns the switch on, ~5 waits 5 ticks:",
        "5 tick, yani çeyrek saniye boyunca 50 mA'den fazla akım geçerse bozulur. Akım bundan önce 50 mA'in altına inerse hemen soğur. Burada direnç yalnızca 10 Ω, akım 85 mA. A=1 anahtarı açar, ~5 ise 5 tick bekler:"),
    "b.burn": ("Turn on A and it burns out. The restart button repairs it", "A'yı açınca bozulur. Yeniden başlatınca düzelir"),
    "repair": (
        "A burnt LED lets nothing through and is crossed out in the editor. Put in a larger resistor: with every change the editor starts the circuit anew, and the LED is whole again. The Reset button does it too; you see it when Advanced is on. On a board in the world it comes back when the board restarts.",
        "Yanıp bozulan LED akım geçirmez, editörde üstü çizili görünür. Daha büyük bir direnç koy: editör her değişiklikte devreyi baştan başlatır, LED de düzelir. Sıfırla düğmesi de aynı işi görür; onu Gelişmiş açıkken görürsün. Dünyadaki kartta ise kart yeniden başlayınca düzelir."),
    "setting": (
        "Colour: red, amber, green, blue, white or violet; red at the start. Click the LED and choose one of the six squares. Remember that the colour changes the voltage too.",
        "Renk: kırmızı, sarı, yeşil, mavi, beyaz ya da mor; başta kırmızı. LED'e tıkla ve altı kareden birini seç. Rengin gerilimi de değiştirdiğini unutma."),
    "row": ("Several LEDs", "Birkaç LED"),
    "row.text": (
        "In a row their volts add up. Two red ones need 3.8 V and work at 5 V: with 100 Ω 11.8 mA flow. Three need 5.7 V and stay dark at 5 V; take 9 V for them.\nSide by side give each its own resistor.",
        "Arka arkaya bağlanınca voltları toplanır. İki kırmızı LED 3,8 V ister ve 5 V'ta çalışır: 100 Ω ile 11,8 mA geçer. Üçü 5,7 V ister ve 5 V'ta yanmaz; onlar için 9 V kullan.\nYan yana bağlarsan her birine kendi direncini ver."),
    "use": (
        "Lights whose brightness tells something: how fast a shaft turns, how full a capacitor is, whether a transistor lets current through. Feed it from Number to Volts through 330 Ω, or put it in the line you want to watch. For a plain on and off the LED Lamp is easier.",
        "Parlaklığıyla bir şey anlatan ışıklar: şaftın hızı, kondansatörün doluluğu, transistörün iletip iletmediği. Onu Sayıdan Volta parçasından 330 Ω ile besle ya da izlemek istediğin hatta koy. Yalnızca yanıp sönsün istiyorsan LED Lamba daha kolaydır."),
    "wrong": (
        "No resistor, or one that is too small. The second mistake is A and K swapped: the LED stays dark but is not broken. Turn it round.",
        "Direnç yok ya da çok küçük. İkinci hata A ile K'nin yer değiştirmesidir: LED yanmaz ama bozulmaz da. Ters çevir, yeter."),
})

part("npn", {
    "scene.1": ("A is off: no current into B, the way from C to E is shut.", "A kapalı: B'ye akım girmez, C'den E'ye yol kapalı."),
    "scene.2": ("A tiny current into B opens the way for the large one.", "B'ye giren azıcık akım, büyük akıma yol açar."),
    "scene.3": ("So a small signal switches a strong lamp on and off.", "Böylece küçük bir sinyal güçlü bir lambayı açıp kapatır."),
    "what": (
        "A transistor is a switch that no hand moves but a small current. It is the part of which all gates and processors are made. NPN is the kind that opens when B goes up.",
        "Transistör, elle değil küçük bir akımla çalışan bir anahtardır. Bütün kapılar ve işlemciler ondan yapılır. NPN, B yükselince açılan türüdür."),
    "pin.B": ("base: a small current in here opens it", "baz: buraya giren küçük akım onu açar"),
    "pin.C": ("collector: the large current goes in here", "kolektör: büyük akım buradan girer"),
    "pin.E": ("emitter: both currents come out here, usually to 0 V", "emiter: iki akım da buradan çıkar, genelde 0 V'a"),
    "inside": ("What happens inside", "İçinde ne olur"),
    "inside.1": ("The large stream waits at C. The gate is shut.", "Büyük akım C'de bekler. Kapak kapalı."),
    "inside.2": ("Up to about 0.5 V at B nothing happens yet.", "B'de yaklaşık 0,5 V'a kadar bir şey olmaz."),
    "inside.3": ("From 0.6 V a little flows into B and pushes the gate open.", "0,6 V'tan sonra B'ye biraz akım girer ve kapağı iter."),
    "inside.4": ("More into B, wider open. Now only the load holds back.", "B'ye daha çok girince iyice açılır. Artık akımı yalnızca yük kısar."),
    "inside.text": (
        "Think of a sluice gate. The wide channel runs from C down to E, a thin pipe leads from B to the gate. Water in the thin pipe pushes the gate aside. For each part that goes in at B, about 100 parts may pass from C to E. This number is called gain.\nBetween B and E there is something like a diode. That is why B needs about 0.7 V, and never gets much more: whatever is above that must stay on the resistor in front of it.",
        "Bir su kapağı düşün. Geniş kanal C'den aşağıya, E'ye iner; ince bir boru B'den kapağa gelir. İnce borudaki su kapağı yana iter. B'ye giren her 1 birim için C'den E'ye yaklaşık 100 birim geçebilir. Bu sayıya kazanç denir.\nB ile E arasında diyot gibi bir şey vardır. Bu yüzden B yaklaşık 0,7 V ister ve bunun çok üstüne çıkmaz: fazlası önündeki dirençte kalmak zorundadır."),
    "states": (
        "So it has three states. The volts from C to E tell you which one it is in; you see them when you point at the transistor in the editor. For 5 V and a load:",
        "Yani üç hâli vardır. Hangisinde olduğunu C ile E arasındaki volt söyler; editörde transistörün üzerine gelince görürsün. 5 V ve bir yük ile:"),
    "t.state": ("State", "Hâli"),
    "s.off": ("shut", "kapalı"),
    "s.begin": ("just begins", "yeni başlıyor"),
    "s.half": ("half open: an amplifier", "yarı açık: yükselteç"),
    "s.on": ("fully open: a switch", "tam açık: anahtar"),
    "base": ("The resistor at the base", "Bazdaki direnç"),
    "base.why": (
        "It protects nothing from burning here, transistors do not burn. But without it the output in front would be pulled down to about 0.8 V, a lot of current would be wasted, and other gates on the same trace would read 0. The usual value is 10 kΩ.",
        "Burada transistör yanmaz, yani direnç onu yanmaktan korumaz. Ama direnç olmazsa öndeki çıkış yaklaşık 0,8 V'a kadar çekilir, boşuna çok akım harcanır ve aynı izdeki öbür kapılar 0 okur. Alışılmış değer 10 kΩ'dur."),
    "base.text": (
        "current into B = (5 - 0.7) / 10 000 = 0.43 mA\ntimes 100: up to 43 mA may flow from C to E.\nAn LED wants 10 mA, so it is fully open. With 100 kΩ only 4 mA would get through. Take a base resistor that allows two or three times what you need.",
        "B'ye giren akım = (5 - 0,7) / 10 000 = 0,43 mA\nçarpı 100: C'den E'ye en çok 43 mA geçebilir.\nLED 10 mA ister, yani transistör tam açılır. 100 kΩ olsa yalnızca 4 mA geçerdi. İhtiyacının iki üç katına izin veren bir direnç seç."),
    "t.most": ("Most through C", "C'den en çok"),
    "how": (
        "- The current from C to E never exceeds what the load allows: volts divided by ohms. The transistor opens the way, it does not push.\n- Fully open, less than a tenth of a volt stays between C and E at 10 mA.\n- If B hangs free, it is shut.\n- The load belongs between + and C, and E to 0 V. If the load is at E, E rises along with B, and the load gets 0.7 V less than B.\n- The gain is 100 to 106; each transistor on a board is a little different, so that flashers can start.",
        "- C'den E'ye geçen akım, yükün izin verdiğini aşamaz: volt bölü ohm. Transistör yolu açar, akımı itmez.\n- Tam açıkken 10 mA'de C ile E arasında 0,1 V'tan az kalır.\n- B boşta kalırsa kapalıdır.\n- Yük, + ile C arasına konur, E de 0 V'a bağlanır. Yük E'de olursa E, B ile birlikte yükselir ve yüke B'den 0,7 V az düşer.\n- Kazanç 100 ile 106 arasındadır; flaşörler başlayabilsin diye karttaki her transistör biraz farklıdır."),
    "numbers": (
        "On this board 0.43 mA go into B and 9.2 mA through the LED: the small current moves one about twenty times as large.",
        "Bu kartta B'ye 0,43 mA girer, LED'den 9,2 mA geçer: küçük akım, kendisinin yaklaşık yirmi katını yönetir."),
    "not": ("A NOT gate from one transistor", "Tek transistörle NOT kapısı"),
    "not.1": ("Shut: the resistor pulls C up to 5 V. That reads as 1.", "Kapalı: direnç C'yi 5 V'a çeker. Bu 1 okunur."),
    "not.2": ("Open: C is joined to 0 V. That reads as 0.", "Açık: C, 0 V'a bağlanır. Bu 0 okunur."),
    "not.text": (
        "Do not put the load at C but a 1 kΩ resistor from + to C, and read the voltage at C. If A is 0, C is 5 V. If A is 1, the transistor pulls C down to almost 0 V. The output is always the opposite of the input. Two transistors one above the other make a NAND.",
        "C'ye yük yerine + ucundan gelen 1 kΩ'luk bir direnç bağla ve C'deki gerilimi oku. A 0 ise C 5 V'tur. A 1 ise transistör C'yi neredeyse 0 V'a çeker. Çıkış hep girişin tersidir. Üst üste iki transistör NAND yapar."),
    "b.not": ("The lamp shows the opposite of A", "Lamba A'nın tersini gösterir"),
    "use": (
        "- Let a gate switch something with its own battery, 12 V for example. A gate gives only 5 V.\n1. - of the battery and E to Ground.\n2. + to the load, the load to C.\n3. The gate through 10 kΩ to B.\n- Make weak signals strong: a voltage behind a large resistor can hardly light an LED, but it can open a transistor.",
        "- Kapıyla, kendi pili olan bir şeyi aç kapat, örneğin 12 V'luk bir hattı. Kapı yalnızca 5 V verir.\n1. Pilin - ucu ile E'yi Toprağa bağla.\n2. + ucunu yüke, yükü C'ye bağla.\n3. Kapıyı 10 kΩ üzerinden B'ye bağla.\n- Zayıf sinyali güçlendir: büyük bir direncin arkasındaki gerilim LED'i zor yakar ama transistörü açabilir."),
    "wrong": (
        "E is not joined to 0 V, or the battery and the gate have no common Ground. Then the current into B has no way back and nothing opens. Second mistake: C and E swapped. It still works a little, but only very weakly.",
        "E, 0 V'a bağlı değil ya da pil ile kapının ortak Toprağı yok. O zaman B'ye giren akım geri dönemez, transistör açılmaz. İkinci hata: C ile E'nin yer değiştirmesi. Yine biraz çalışır ama çok zayıf."),
})

part("pnp", {
    "scene.1": ("A is 0: B is pulled down, the way from E to C is open.", "A 0: B aşağı çekilir, E'den C'ye yol açık."),
    "scene.2": ("A is 1: B is as high as E, and it shuts.", "A 1: B, E kadar yüksek olur ve yol kapanır."),
    "scene.3": ("The other way round from an NPN: low is on, high is off.", "NPN'in tersi: düşükken açık, yüksekken kapalı."),
    "what": (
        "The PNP is the mirror image of the NPN. It sits on the plus side and opens when B is pulled down. It is a tap in the line that comes from plus.",
        "PNP, NPN'in aynadaki hâlidir. Artı tarafta durur ve B aşağı çekilince açılır. Artıdan gelen hattın musluğudur."),
    "pin.B": ("base: a small current out of here opens it", "baz: buradan çıkan küçük akım onu açar"),
    "pin.C": ("collector: the large current comes out here, to the load", "kolektör: büyük akım buradan yüke çıkar"),
    "pin.E": ("emitter: goes to plus, the current comes in here", "emiter: artıya bağlanır, akım buradan girer"),
    "inside": ("What happens inside", "İçinde ne olur"),
    "inside.1": ("B is as high as E: no difference, the gate stays shut.", "B, E kadar yüksek: fark yok, kapak kapalı."),
    "inside.2": ("B is 0.7 V lower: a little runs out of B and opens it.", "B 0,7 V aşağıda: B'den biraz akım çıkar ve kapağı açar."),
    "inside.3": ("The more is drawn out of B, the wider it opens.", "B'den ne kadar çok çekilirse o kadar açılır."),
    "inside.4": ("Only the difference counts: with 12 V at E, 11.3 V is enough.", "Yalnızca fark önemlidir: E'de 12 V varken 11,3 V açmaya yeter."),
    "inside.text": (
        "With the NPN a small current went in at B. Here it comes out: from E through B into whatever pulls B down. For each part that leaves through B, about 100 parts may go from E to C.\nWhat counts is how far B is below E, not how far it is above 0 V. That is the point people stumble over:",
        "NPN'de B'ye küçük bir akım giriyordu. Burada çıkar: E'den gelir, B'den geçip B'yi aşağı çeken şeye gider. B'den çıkan her 1 birim için E'den C'ye yaklaşık 100 birim geçebilir.\nÖnemli olan B'nin E'den ne kadar aşağıda olduğudur, 0 V'tan ne kadar yukarıda olduğu değil. İnsanların takıldığı yer burasıdır:"),
    "t.state": ("State", "Hâli"),
    "s.off": ("shut", "kapalı"),
    "s.on": ("open", "açık"),
    "compare": ("NPN or PNP?", "NPN mi, PNP mi?"),
    "compare.text": (
        "Use an NPN if you can. Take a PNP if one end of the load has to stay at 0 V and the plus side must be switched, or if something should be on while the signal is 0.",
        "Olabiliyorsa NPN kullan. Yükün bir ucu 0 V'ta kalacaksa ve artı tarafın kesilmesi gerekiyorsa ya da sinyal 0 iken bir şey açık olsun istiyorsan PNP seç."),
    "m.opens": ("Opens at", "Açılması"),
    "m.e": ("E goes to", "E nereye"),
    "m.load": ("Load", "Yük"),
    "numbers": (
        "The base resistor is worked out as with the NPN: (5 - 0.7) / 10 000 = 0.43 mA out of B, enough for 43 mA. Here 9.2 mA flow through the LED. If B hangs free, the PNP is shut.",
        "Baz direncinin hesabı NPN'deki gibidir: (5 - 0,7) / 10 000 = 0,43 mA, B'den çıkar ve 43 mA'e yeter. Burada LED'den 9,2 mA geçer. B boşta kalırsa PNP kapalıdır."),
    "twelve": ("More than 5 V", "5 V'tan fazlası"),
    "twelve.1": ("At 12 V even 5 V at the base is low. It never shuts.", "12 V'ta bazdaki 5 V bile düşüktür. Hiç kapanmaz."),
    "twelve.2": ("The answer: an NPN in between. Signal 0, both are shut.", "Çözüm: araya bir NPN. Sinyal 0 iken ikisi de kapalı."),
    "twelve.3": ("Signal 1: the NPN pulls the base down, the PNP opens.", "Sinyal 1: NPN bazı aşağı çeker, PNP açılır."),
    "twelve.text": (
        "To shut a PNP with 12 V at E, B has to go up to 12 V. A gate gives only 5 V, so the PNP stays open for ever: with the switch off 10 mA flow, with the switch on still 10 mA. The board below solves it:\n1. 10 kΩ from + to B keeps the PNP shut.\n2. B goes through another 10 kΩ to C of an NPN.\n3. The gate drives the NPN through 10 kΩ.\nNow 1 means on, too.",
        "E'de 12 V varken PNP'yi kapatmak için B'nin 12 V'a çıkması gerekir. Kapı yalnızca 5 V verir, bu yüzden PNP hep açık kalır: anahtar kapalıyken 10 mA, açıkken yine 10 mA geçer. Aşağıdaki kart bunu çözer:\n1. + ile B arasındaki 10 kΩ, PNP'yi kapalı tutar.\n2. B, bir 10 kΩ daha üzerinden NPN'in C ucuna gider.\n3. Kapı, NPN'i 10 kΩ üzerinden sürer.\nArtık 1 de açık demektir."),
    "b.high": ("5 V at A switch 12 V", "A'daki 5 V, 12 V'u açar"),
    "use": (
        "- A light that is on while a machine stands still: the signal \"machine runs\" goes through 10 kΩ to B, E to 5 V, C to the LED with its resistor.\n- The main switch for a whole group of parts: E to +, C feeds all of them. If the PNP shuts, the group has no voltage.",
        "- Makine dururken yanan ışık: \"makine çalışıyor\" sinyali 10 kΩ üzerinden B'ye, E 5 V'a, C direnciyle birlikte LED'e.\n- Bir grup parçanın ana anahtarı: E'yi + ucuna bağla, C hepsini beslesin. PNP kapanınca grubun gerilimi kesilir."),
    "wrong": (
        "E and C swapped, as if it were an NPN. On the PNP E is at the top and belongs to plus; the little arrow on E points into the transistor. On the NPN E is at the bottom and its arrow points out.",
        "NPN'miş gibi E ile C'yi karıştırmak. PNP'de E üsttedir ve artıya bağlanır; E'deki küçük ok transistörün içine bakar. NPN'de E alttadır, oku dışarı bakar."),
})

part("adc8", {
    "scene.1": ("The voltage goes up and down, and the number follows.", "Gerilim inip çıkar, sayı da onu izler."),
    "scene.2": ("Each volt counts 51. The number travels on 8 bits.", "Her volt 51 sayılır. Sayı 8 bitle taşınır."),
    "scene.3": ("At 5 V it is full. More volts do not make a larger number.", "5 V'ta sınıra ulaşır. Daha çok volt sayıyı büyütmez."),
    "what": (
        "It measures a voltage and says it as a number, like a thermometer with digits. So counters, comparisons and processors can work with volts. Such a part is called an analog-to-digital converter, ADC.",
        "Gerilimi ölçer ve sayı olarak söyler, rakamlı bir termometre gibi. Böylece sayaçlar, karşılaştırmalar ve işlemciler voltla çalışabilir. Böyle bir parçaya analog-dijital dönüştürücü, kısaca ADC denir."),
    "pin.A": ("the voltage to be measured, 0 to 5 V", "ölçülecek gerilim, 0-5 V"),
    "pin.D": ("the number, 0 to 255", "sayı, 0-255"),
    "how": (
        "number = volts / 5 x 255, or shorter: volts x 51\nThe result is rounded. One step is about 0.02 V. Below 0 V it is 0, above 5 V it is 255. The input A draws no current at all, so measuring changes nothing. The other end is always 0 V.",
        "sayı = volt / 5 x 255, kısaca: volt x 51\nSonuç yuvarlanır. Bir basamak yaklaşık 0,02 V'tur. 0 V'un altında 0, 5 V'un üstünde 255 verir. A girişi hiç akım çekmez, yani ölçmek devreyi değiştirmez. Ölçümün öbür ucu hep 0 V'tur."),
    "how.when": (
        "There is no clock pin. The number changes as soon as the voltage changes. While a capacitor is filling, it is measured four times in every tick. If nothing is connected to A, it reads 0.",
        "Saat ucu yoktur. Gerilim değişir değişmez sayı da değişir. Kondansatör dolarken her tick'te dört kez ölçülür. A'ya bir şey bağlı değilse 0 okur."),
    "t.calc": ("The sum", "Hesabı"),
    "t.most": ("the most it can say", "söyleyebildiği en büyük sayı"),
    "back": (
        "Back from the number to volts: divide by 51. 180 is 180 / 51 = 3.5 V.",
        "Sayıdan volta dönmek için 51'e böl. 180, 180 / 51 = 3,5 V demektir."),
    "more": ("More than 5 V", "5 V'tan fazlasını ölçmek"),
    "more.text": (
        "Make the voltage smaller first, with two resistors. For 12 V take 10 kΩ from + to A and 6.8 kΩ from A to 0 V. 12 V then arrive as 4.86 V and read 248. For every volt before the divider the number is now about 20.6.",
        "Gerilimi önce iki dirençle küçült. 12 V için + ile A arasına 10 kΩ, A ile 0 V arasına 6,8 kΩ koy. 12 V, 4,86 V olarak gelir ve 248 okunur. Bölücüden önceki her volt artık yaklaşık 20,6 sayılır."),
    "use": (
        "An alarm at a voltage you choose. Behind the converter stands a Threshold set to 180, that is 3.5 V. The slider W makes the voltage here; it could also be a capacitor that is filling.",
        "Seçtiğin gerilimde çalan alarm. Dönüştürücünün arkasında 180'e ayarlı bir Eşik var, bu 3,5 V eder. Burada gerilimi W sürgüsü yapar; dolan bir kondansatör de olabilirdi."),
    "b.alarm": ("The lamp lights from 180 up", "Lamba 180'den sonra yanar"),
    "speed": (
        "A knob for the speed of a machine: battery, potentiometer, Volts to Number, and D into RPM of a Speed Controller Out. Put the board against Create's Rotation Speed Controller. The slider then sets 0 to 255 RPM.",
        "Makine hızı için düğme: pil, potansiyometre, Volttan Sayıya; D ucunu Makine Hızı Çıkışı'nın RPM ucuna bağla. Kartı Create'in Dönüş Hızı Denetleyici'sine tak. Sürgü artık hızı 0-255 RPM arasında ayarlar."),
    "wrong": (
        "The number stays at 255. Then more than 5 V are at A: put a divider in front of it. If it stays at 0, the - end of the battery is probably not joined to the Ground of the rest.",
        "Sayı hep 255'te kalıyor. O zaman A'da 5 V'tan fazlası var: önüne bölücü koy. Hep 0'da kalıyorsa pilin - ucu büyük ihtimalle devrenin Toprağına bağlı değildir."),
})

part("dac8", {
    "scene.1": ("The number goes up and down, and the voltage follows.", "Sayı inip çıkar, gerilim de onu izler."),
    "scene.2": ("The number divided by 51 gives the volts.", "Sayıyı 51'e bölünce volt çıkar."),
    "scene.3": ("With a resistor and an LED: a number makes light.", "Direnç ve LED ile: sayı ışığa dönüşür."),
    "what": (
        "It turns a number into a voltage, the opposite of Volts to Number. A gate can only say 0 V or 5 V; this part can do everything in between, in 256 steps. It is called a digital-to-analog converter, DAC.",
        "Sayıyı gerilime çevirir, yani Volttan Sayıya parçasının tersidir. Kapı yalnızca 0 V ya da 5 V verebilir; bu parça aradaki her şeyi 256 basamakla verir. Adı dijital-analog dönüştürücü, kısaca DAC'tır."),
    "pin.D": ("the number, 0 to 255", "sayı, 0-255"),
    "pin.A": ("the voltage that comes out, 0 to 5 V", "çıkan gerilim, 0-5 V"),
    "how": (
        "volts = number / 255 x 5, or shorter: number / 51\nThe voltage changes at once with the number, without a clock. If nothing is connected to D, it is 0 and A gives 0 V. The other end is 0 V: the current comes back through Ground.",
        "volt = sayı / 255 x 5, kısaca: sayı / 51\nGerilim sayıyla birlikte anında değişir, saat gerekmez. D'ye bir şey bağlı değilse 0'dır ve A 0 V verir. Öbür uç 0 V'tur: akım Toprak üzerinden döner."),
    "load": (
        "Its output is as strong as that of a gate: it acts as if 25 Ω stood inside. If much current flows, the voltage drops a little. With 330 Ω and a red LED 255 gives 4.8 V instead of 5 V. For large currents let it drive a transistor.",
        "Çıkışı bir kapınınki kadar güçlüdür: içinde 25 Ω varmış gibi davranır. Çok akım çekilince gerilim biraz düşer. 330 Ω ve kırmızı LED ile 255, 5 V yerine 4,8 V verir. Büyük akımlar için arkasına transistör koy."),
    "t.calc": ("The sum", "Hesabı"),
    "glow": (
        "A red LED needs its volts first. Up to 90 it stays dark, from 91 on it begins to glow, and only then does the light grow. Y is 1 as soon as there is any light:",
        "Kırmızı LED önce kendi voltunu ister. 90'a kadar yanmaz, 91'de yanmaya başlar, ışık ancak ondan sonra artar. Az da olsa ışık varsa Y 1'dir:"),
    "round": ("There and back", "Gidiş ve dönüş"),
    "round.text": (
        "Here a number becomes volts, and Volts to Number turns them into a number again. Nothing is lost on the way. The lamp L hangs on the same trace and reads it as 1 or 0: 1 only from 3 V, that is from 154 on, since 153 ends a hair below.",
        "Burada sayı volta, Volttan Sayıya parçasıyla yeniden sayıya çevrilir. Yolda hiçbir şey kaybolmaz. L lambası aynı ize bağlıdır ve onu 1 ya da 0 olarak okur: ancak 3 V'ta, yani 154'ten sonra 1 olur, çünkü 153 kıl payı altta kalır."),
    "b.round": ("Turn D: the same number arrives at Y", "D'yi çevir: Y'ye aynı sayı gelir"),
    "use": (
        "A speed light: a Machine Sensor in the mode Speed gives the RPM as a number up to 255. Wire it to D, A through 330 Ω to an LED, K to Ground. The faster the shaft turns, the brighter the LED. Below about 90 RPM it stays dark.\nOr let a processor write to D: then your program can fade a light in and out.",
        "Hız ışığı: Hız modundaki Makine Sensörü, RPM'i 255'e kadar sayı olarak verir. Onu D'ye bağla, A'yı 330 Ω üzerinden LED'e, K'yi Toprağa. Şaft hızlandıkça LED parlar. Yaklaşık 90 RPM'in altında yanmaz.\nYa da D'ye işlemci yazsın: programın ışığı yavaşça açıp kısabilir."),
    "wrong": (
        "Several outputs on one trace. Another gate or a second converter on A pulls against it, and the voltage lands somewhere in between. Give each its own trace.",
        "Bir ize birden fazla çıkış bağlamak. A'daki başka bir kapı ya da ikinci dönüştürücü ona karşı çeker, gerilim ikisinin arasında bir yerde kalır. Her birine kendi izini ver."),
} | light("faint", "dim", "half", "good"))

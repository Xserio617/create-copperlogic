"""Handbook, last topic: adder, both ALUs, comparator, decoder and the two kinds of limits."""
A = "guide.create_circuit.adv."
TEXT = {}


def part(id, texts):
    for name, text in texts.items():
        TEXT[f"{A}{id}.{name}"] = text


part("add8", {
    "scene.1": ("Each click makes A larger, and the sum S follows at once.", "Her tıklama A'yı büyütür, S'deki toplam hemen değişir."),
    "scene.2": ("S ends at 255. Past that it starts again at 0, and CO lights.", "S en çok 255 olur. Aşınca 0'dan yeniden başlar ve CO yanar."),
    "scene.3": ("Nothing is lost: CO stands for 256, S holds the rest.", "Hiçbir şey kaybolmaz: CO 256 demektir, kalanı S'de durur."),
    "scene.4": ("Switch on CI and the sum grows by 1.", "CI'yi açınca toplam 1 artar."),
    "what": (
        "It adds two numbers from 0 to 255. Think of the counter of a machine with room for only so many digits: when it is full it jumps back to 0, and a small lamp tells you that it went round once.",
        "0 ile 255 arasındaki iki sayıyı toplar. Hane sayısı sınırlı bir sayaç düşün: dolunca 0'a döner, küçük bir lamba da bir tur attığını haber verir."),
    "pin.A": ("First number, 0 to 255", "Birinci sayı, 0-255"),
    "pin.B": ("Second number, 0 to 255", "İkinci sayı, 0-255"),
    "pin.CI": ("Carry in: adds 1 more. May stay open, then it is 0", "Gelen elde: 1 fazla ekler. Boş kalabilir, o zaman 0'dır"),
    "pin.S": ("The sum, 0 to 255", "Toplam, 0-255"),
    "pin.CO": ("Carry out: 1 if the sum is 256 or more", "Giden elde: toplam 256 veya fazlaysa 1"),
    "how": (
        "The adder has no clock and no memory. Whenever A, B or CI changes, S and CO change in the same tick.\n8 bits can only write numbers up to 255. If the sum is larger, 256 is taken away from it and CO becomes 1. So the true sum is always CO x 256 + S.\nLook at 200 + 56: S shows 0, but CO says that this 0 means 256.",
        "Toplayıcının saati ve belleği yoktur. A, B veya CI değişince S ile CO aynı tick içinde değişir.\n8 bitle en çok 255 yazılabilir. Toplam daha büyükse içinden 256 çıkarılır ve CO 1 olur. Yani gerçek toplam her zaman CO x 256 + S'dir.\n200 + 56'ya bak: S 0 gösterir, ama CO bu 0'ın aslında 256 olduğunu söyler."),
    "carry": ("What a carry is", "Elde nedir?"),
    "carry.1": ("7 + 8 = 15: write the 5 and carry the 1 to the next column.", "7 + 8 = 15: 5'i yaz, eldeki 1'i yandaki sütuna taşı."),
    "carry.2": ("The part does the same with 0 and 1. Here 1 + 1 already gives a carry.", "Parça aynısını 0 ve 1 ile yapar. Burada 1 + 1 bile elde verir."),
    "carry.text": (
        "You know the carry from adding on paper. A column has room for one digit; what does not fit goes to the column on its left.\nIn the binary system 1 + 1 is 2, which is written 10: a 0 stays and a 1 is carried. The part has eight such columns. CO is the carry that falls out of the last one, CI the one that comes into the first.",
        "Eldeyi kağıtta toplama yaparken görmüştün. Bir sütuna tek rakam sığar, sığmayan soldaki sütuna geçer.\nİkilik sistemde 1 + 1, 2 eder ve 10 diye yazılır: 0 yerinde kalır, 1 elde olur. Parçada böyle sekiz sütun var. CO son sütundan taşan eldedir, CI ise ilk sütuna gelen elde."),
    "wide": ("Two adders for big numbers", "Büyük sayılar için iki toplayıcı"),
    "wide.1": ("The lower adder overflows. Its CO runs to CI of the upper one.", "Alt sayıları toplayan taşar. CO'su ikincinin CI'sine gider."),
    "wide.2": ("5 x 256 + 44 = 1324. Together they reach up to 65535.", "5 x 256 + 44 = 1324. İkisi birlikte 65535'e kadar sayar."),
    "wide.text": (
        "One adder ends at 255, two reach 65535. That is called 16 bits. A big number is cut into two bytes: the high byte H counts in 256s, the low byte L is the rest. 968 is 3 x 256 + 200, so H = 3 and L = 200.\n1. The first adder gets both L bytes.\n2. The second gets both H bytes.\n3. Draw a trace from CO of the first to CI of the second.\n4. CO of the second lights if even 65535 is not enough.",
        "Bir toplayıcı 255'te biter, ikisi 65535'e kadar gider. Buna 16 bit denir. Büyük sayı iki bayta bölünür: yüksek bayt H 256'şar sayar, düşük bayt L kalandır. 968 = 3 x 256 + 200, yani H = 3 ve L = 200.\n1. İki L baytını birinci toplayıcıya bağla.\n2. İki H baytını ikinciye bağla.\n3. Birincinin CO'sundan ikincinin CI'sine iz çek.\n4. 65535 de yetmezse ikincinin CO'su yanar."),
    "wide.board": ("Try it: AL and BL are the low bytes, AH and BH the high ones", "Dene: AL ile BL düşük, AH ile BH yüksek baytlar"),
    "wide.read": (
        "How to read the rows: 200 + 100 gives SH = 1 and SL = 44, which is 300. 1000 + 500 gives 5 x 256 + 220 = 1500. In the last row 65535 + 1 starts again at 0, and CO lights.",
        "Satırlar şöyle okunur: 200 + 100 için SH = 1, SL = 44, yani 300. 1000 + 500 için 5 x 256 + 220 = 1500. Son satırda 65535 + 1 baştan, 0'dan başlar ve CO yanar."),
    "minus": ("Taking away with an adder", "Toplayıcıyla çıkarma"),
    "minus.text": (
        "A minus B is possible too. Send B through an 8-bit NOT, which turns it into 255 - B, and give CI a fixed 1. The part then adds A + 255 - B + 1, which is A - B + 256. The 256 goes into CO, and S is the difference.\nCO is 1 as long as B fits into A. At 48 - 80 it goes out, and S shows 224: that is -32, counted down past 0. Negative numbers are explained at the Enhanced ALU.",
        "A eksi B de yapılabilir. B'yi 8 Bit NOT'tan geçir, 255 - B olur. CI'ye de sabit 1 ver. Parça A + 255 - B + 1 toplar, bu da A - B + 256 eder. 256 CO'ya gider, S'de fark kalır.\nB, A'dan çıkabildiği sürece CO 1'dir. 48 - 80'de söner ve S 224 gösterir: bu, 0'ın altına inmiş -32'dir. Eksi sayıları Gelişmiş ALU sayfalarında anlattık."),
    "minus.board": ("S = A - B, CO lights while A is at least B", "S = A - B. A, B'den küçük değilse CO yanar"),
    "use": (
        "Example: how many items are in two chests together?\n1. Place two Machine Sensors and set both to Item Count.\n2. Wire one to A and the other to B.\n3. Wire S to a Value Probe.\n4. Wire CO to a lamp, so that you know when the number is no longer true.\nYou can also add a fixed number: put an 8-bit Constant at B. The two boards below show how an adder is made of gates.",
        "Örnek: iki sandıkta toplam kaç eşya var?\n1. İki Makine Sensörü koy, ikisini de Eşya Sayısı'na ayarla.\n2. Birini A'ya, öbürünü B'ye bağla.\n3. S'yi Değer Göstergesi'ne bağla.\n4. CO'yu bir lambaya bağla ki sayının artık doğru olmadığını göresin.\nSabit bir sayı da ekleyebilirsin: B'ye Sabit Sayı koy. Aşağıdaki iki kart, toplayıcının kapılardan nasıl yapıldığını gösterir."),
    "wrong": (
        "Mistake: looking only at S. 200 + 100 shows 44, which looks like a small number. If your sum can pass 255, always use CO as well.",
        "Hata: yalnızca S'ye bakmak. 200 + 100 için 44 görünür ve küçük bir sayı sanırsın. Toplam 255'i geçebiliyorsa CO'yu da mutlaka kullan."),
})

part("alu8", {
    "scene.1": ("OP is 0, so the ALU adds. Turn A and Y follows.", "OP 0, yani ALU topluyor. A'yı çevir, Y değişir."),
    "scene.2": ("The numbers stay the same. Each click on OP chooses another operation.", "Sayılar aynı. OP'ye her tıklama başka bir işlem seçer."),
    "scene.3": ("Past 255 the result does not fit any more: C lights.", "255'i geçince sonuç sığmaz: C yanar."),
    "scene.4": ("OP 1 takes away. When B is as large as A, 0 is left: Z lights.", "OP 1 çıkarır. B, A'ya eşitlenince 0 kalır: Z yanar."),
    "what": (
        "ALU stands for arithmetic logic unit. It is a pocket calculator in one part: A and B are the numbers, OP is the key you press, Y is the display. It knows 16 operations. Every processor has something like it inside.",
        "ALU, aritmetik ve mantık birimi demektir. Tek parçalık bir hesap makinesi gibidir: A ile B sayılar, OP bastığın tuş, Y de ekrandır. 16 işlem bilir. Her işlemcinin içinde böyle bir şey vardır."),
    "pin.A": ("First number", "Birinci sayı"),
    "pin.B": ("Second number", "İkinci sayı"),
    "pin.OP": ("Number of the operation, 0 to 15", "İşlemin numarası, 0-15"),
    "pin.Y": ("The result, 0 to 255", "Sonuç, 0-255"),
    "pin.C": ("1 if something did not fit into Y", "Y'ye sığmayan bir şey varsa 1"),
    "pin.Z": ("1 if Y is 0", "Y 0 ise 1"),
    "how": (
        "The ALU has no clock. It works out Y, C and Z anew in the same tick whenever an input changes. It remembers nothing; if you want to keep the result, put an 8-bit Register behind it.\nC and Z are flags: small signals that tell something about the result. An open input reads 0. If OP stays open, the ALU therefore always adds.",
        "ALU'nun saati yoktur. Bir giriş değişince Y, C ve Z'yi aynı tick içinde yeniden hesaplar. Hiçbir şeyi aklında tutmaz. Sonucu saklamak istersen arkasına 8 Bit Yazmaç koy.\nC ile Z birer bayraktır: sonuç hakkında bilgi veren küçük sinyaller. Boş giriş 0 okunur. OP boş kalırsa ALU bu yüzden hep toplar."),
    "ops": ("All 16 operations", "16 işlemin hepsi"),
    "op.0": ("Add", "Topla"),
    "op.1": ("Take B away from A", "A'dan B'yi çıkar"),
    "op.2": ("Bits that both have", "İkisinde de olan bitler"),
    "op.3": ("Bits that at least one has", "En az birinde olan bitler"),
    "op.4": ("Bits in which they differ", "Farklı olan bitler"),
    "op.5": ("Turn all bits of A round", "A'nın bütün bitlerini çevir"),
    "op.6": ("Shift the bits one place left", "Bitleri bir basamak sola kaydır"),
    "op.7": ("Shift the bits one place right", "Bitleri bir basamak sağa kaydır"),
    "op.8": ("Let B through", "B'yi olduğu gibi geçir"),
    "op.9": ("Let A through", "A'yı olduğu gibi geçir"),
    "op.10": ("Multiply", "Çarp"),
    "op.11": ("Divide, without the remainder", "Böl, kalanı atar"),
    "op.12": ("Remainder of the division", "Bölmeden kalan"),
    "op.13": ("One more than A", "A'nın bir fazlası"),
    "op.14": ("One less than A", "A'nın bir eksiği"),
    "op.15": ("Always 0", "Her zaman 0"),
    "arith": ("Adding and taking away", "Toplama ve çıkarma"),
    "arith.text": (
        "OP 0 adds, OP 1 takes away. OP 13 and 14 count up and down by one and do not look at B.\nBelow 0 it goes on at 255: 32 - 48 should be -16, and the ALU shows 256 - 16 = 240. C lights and says that something had to be borrowed. That is how you recognize that B was larger than A.",
        "OP 0 toplar, OP 1 çıkarır. OP 13 bir artırır, OP 14 bir azaltır; ikisi de B'ye bakmaz.\n0'ın altında 255'ten devam edilir: 32 - 48 aslında -16'dır, ALU 256 - 16 = 240 gösterir. C yanar, yani dışarıdan ödünç alınmıştır. B'nin A'dan büyük olduğunu böyle anlarsın."),
    "times": ("Times, divided by, remainder", "Çarpma, bölme, kalan"),
    "times.text": (
        "OP 10 multiplies. 20 x 20 is 400; that does not fit, 400 - 256 = 144 is left and C lights. If the product is even larger, Y shows what is left after taking away 256 as often as possible.\nOP 11 divides: 47 / 10 is 4. OP 12 gives what remains: 7. Together they take a number apart into its digits.\nDividing by 0 is impossible. The ALU then shows 255 and lights C. The remainder is then A itself, without C.",
        "OP 10 çarpar. 20 x 20 = 400 sığmaz, 400 - 256 = 144 kalır ve C yanar. Çarpım daha da büyükse Y, 256'lar çıkarıldıktan sonra kalanı gösterir.\nOP 11 böler: 47 / 10 = 4. OP 12 kalanı verir: 7. İkisiyle bir sayıyı rakamlarına ayırabilirsin.\n0'a bölünmez. ALU o zaman 255 gösterir ve C'yi yakar. Kalan ise A'nın kendisi olur, C yanmaz."),
    "bitwise": ("Bit by bit", "Bit bit"),
    "bitwise.1": ("AND, OP 2: a 1 stays only where both have a 1.", "AND, OP 2: yalnızca ikisinde de 1 olan yerde 1 kalır."),
    "bitwise.2": ("OR, OP 3: a 1 wherever at least one has a 1.", "OR, OP 3: en az birinde 1 olan her yerde 1 olur."),
    "bitwise.3": ("XOR, OP 4: a 1 only where the two differ.", "XOR, OP 4: yalnızca ikisi farklıysa 1 olur."),
    "bitwise.text": (
        "Here the ALU does not see a number but eight separate lamps, and compares each lamp of A with the one of B at the same place. Nothing is carried, so C stays 0.\nOP 5 is NOT. It turns every bit of A round, and Y is always 255 - A.\nAND is good for picking out one bit: A AND 1 is 1 if A is odd.",
        "Burada ALU bir sayı değil, sekiz ayrı lamba görür. A'nın her lambasını B'nin aynı yerdeki lambasıyla karşılaştırır. Elde olmaz, bu yüzden C 0 kalır.\nOP 5 NOT'tur. A'nın her bitini çevirir, Y her zaman 255 - A olur.\nAND tek bir biti seçmeye yarar: A tekse A AND 1, 1 verir."),
    "shift": ("Shifting", "Kaydırma"),
    "shift.1": ("OP 6: every bit moves left and is worth twice as much.", "OP 6: her bit sola gider ve değeri iki katına çıkar."),
    "shift.2": ("The bit worth 128 has no place left and falls into C.", "128 değerindeki bite yer kalmaz, C'ye düşer."),
    "shift.3": ("OP 7: to the right everything is halved; the 1 falls into C.", "OP 7: sağa gidince yarıya iner, 1 değerindeki bit C'ye düşer."),
    "shift.text": (
        "Shifting left doubles, shifting right halves. The free place is filled with a 0. With 35 the half would be 17.5: Y shows 17, and C lights because of the lost half. So after OP 7, C tells you whether A was odd.",
        "Sola kaydırmak iki katına çıkarır, sağa kaydırmak yarıya indirir. Boşalan yere 0 gelir. 35'in yarısı 17,5'tir: Y 17 gösterir, kaybolan yarım yüzünden C yanar. Yani OP 7'den sonra C, A'nın tek olup olmadığını söyler."),
    "pass": ("Letting through", "Olduğu gibi geçirme"),
    "pass.text": (
        "OP 8 and 9 do not calculate. A processor uses them to bring a number to the output without changing it. OP 15 gives 0 whatever A and B are, so Z always lights.",
        "OP 8 ve 9 hesap yapmaz. İşlemci bunlarla bir sayıyı değiştirmeden çıkışa taşır. OP 15, A ile B ne olursa olsun 0 verir, bu yüzden Z hep yanar."),
    "flagC": ("When C lights", "C ne zaman yanar?"),
    "c.when": ("C is 1 if...", "C 1 olur, eğer..."),
    "c.add": ("the sum is more than 255", "toplam 255'ten büyükse"),
    "c.sub": ("the result would be below 0", "sonuç 0'ın altına inecekse"),
    "c.shl": ("A was 128 or more", "A 128 veya fazlaysa"),
    "c.shr": ("A was odd", "A tekse"),
    "c.mul": ("the product is more than 255", "çarpım 255'ten büyükse"),
    "c.div": ("B is 0", "B 0 ise"),
    "c.never": ("never", "hiçbir zaman"),
    "flagZ": ("When Z lights", "Z ne zaman yanar?"),
    "flagZ.text": (
        "Z only looks at the eight bits of Y. It lights at 48 - 48, but also at 255 + 1, because Y is 0 there too. Then C is lit as well. If you take B away from A, Z tells you that both are equal.",
        "Z yalnızca Y'nin sekiz bitine bakar. 48 - 48'de yanar, ama 255 + 1'de de yanar, çünkü orada da Y 0'dır. O zaman C de yanıktır. A'dan B'yi çıkarırsan Z ikisinin eşit olduğunu söyler."),
    "use": (
        "One switch, two operations: this board adds or takes away.\n1. Wire a dial to A and one to B.\n2. OP is a 4-bit input, and a switch gives only 1 bit. So put a 4-bit Merger between them: switch to pin 0, D to OP.\n3. Off is OP 0, plus. On is OP 1, minus.\n4. Wire Y to a Value Probe.",
        "Tek anahtar, iki işlem: bu kart toplar ya da çıkarır.\n1. Bir kadranı A'ya, birini B'ye bağla.\n2. OP 4 bitlik bir giriş, anahtar ise 1 bit verir. Araya 4 Bit Birleştirici koy: anahtar 0 ucuna, D ucu OP'ye.\n3. Kapalıyken OP 0, yani artı. Açıkken OP 1, yani eksi.\n4. Y'yi Değer Göstergesi'ne bağla."),
    "board": ("Switch off: A + B. Switch on: A - B", "Anahtar kapalı: A + B. Açık: A - B"),
    "choose": (
        "If the operation never changes, use an 8-bit Constant: Constant to Byte to Nibbles, its LO to OP. For OP 10, set the constant to 10.\nIn the 8-bit computer below, the program itself chooses the operation. The second one is an ALU made of gates.",
        "İşlem hiç değişmeyecekse Sabit Sayı kullan: Sabit Sayı'yı Baytı İkiye Böl parçasına, onun LO ucunu OP'ye bağla. OP 10 için sabiti 10 yap.\nAşağıdaki bilgisayarda işlemi programın kendisi seçer. İkincisi, kapılardan yapılmış bir ALU'dur."),
    "wrong": (
        "Mistake: wiring a dial or constant straight to OP. That is 8 bits on a 4-bit input, and the editor reports an error about the number of bits. Put Byte to Nibbles in between.",
        "Hata: kadranı veya sabit sayıyı doğrudan OP'ye bağlamak. 8 bitlik hat 4 bitlik girişe uymaz, editör bit sayısı farklı diye hata verir. Araya Baytı İkiye Böl koy."),
})

part("alu8_pro", {
    "scene.1": ("OP 0 adds. Next to Y, four flags report on the result.", "OP 0 toplar. Y'nin yanında dört bayrak sonucu anlatır."),
    "scene.2": ("OP 2 takes away. Equal: Z lights. B larger: C and N light.", "OP 2 çıkarır. Eşitse Z, B daha büyükse C ve N yanar."),
    "scene.3": ("At 128 N lights, and V warns: too large for a signed number.", "128'de N yanar. V uyarır: işaretli sayı için fazla büyük."),
    "scene.4": ("OP 1 also adds CI. That is how it takes over a carry.", "OP 1, CI'yi de ekler. Önceki eldeyi böyle hesaba katar."),
    "what": (
        "The big sister of the 8-bit ALU, made for processors you build yourself. It has an input for the carry, more ways of shifting, and four flags instead of two. In return it cannot multiply or divide. It also understands negative numbers.",
        "8 Bit ALU'nun ablası, kendi işlemcini kurman için. Elde girişi, daha çok kaydırma çeşidi ve iki yerine dört bayrağı var. Buna karşılık çarpma ve bölme bilmez. Eksi sayılardan da anlar."),
    "pin.A": ("First number", "Birinci sayı"),
    "pin.B": ("Second number", "İkinci sayı"),
    "pin.OP": ("Number of the operation, 0 to 15", "İşlemin numarası, 0-15"),
    "pin.CI": ("Carry in; only OP 1, 3 and 11 look at it", "Gelen elde; yalnızca OP 1, 3 ve 11 bakar"),
    "pin.Y": ("The result, 0 to 255", "Sonuç, 0-255"),
    "pin.Z": ("Zero: Y is 0", "Sıfır: Y 0'dır"),
    "pin.C": ("Carry: did not fit, or a bit fell out", "Elde: sonuç sığmadı ya da bir bit dışarı düştü"),
    "pin.N": ("Negative: the bit worth 128 is lit", "Negatif: 128 değerindeki bit yanıyor"),
    "pin.V": ("Overflow: the sign is wrong", "Taşma: işaret yanlış çıktı"),
    "how": (
        "No clock, no memory: every change at an input gives a new result in the same tick. The flags also belong only to this moment. If the next step of your processor needs them, keep them in a 4-bit Flag Register.\nOpen inputs read 0. CI may stay open.\nCareful: the numbers of the operations are not the same as on the 8-bit ALU. OP 1 takes away there, but adds with carry here.",
        "Saati ve belleği yoktur: girişteki her değişiklik aynı tick içinde yeni sonuç verir. Bayraklar da yalnızca o an için geçerlidir. İşlemcinin sonraki adımında gerekiyorsa onları 4 Bit Bayrak Yazmacı'nda sakla.\nBoş girişler 0 okunur. CI boş kalabilir.\nDikkat: işlem numaraları 8 Bit ALU'dakiyle aynı değil. OP 1 orada çıkarır, burada eldeyle toplar."),
    "ops": ("All 16 operations", "16 işlemin hepsi"),
    "op.0": ("ADD: add", "ADD: topla"),
    "op.1": ("ADC: add, and the carry too", "ADC: eldeyle birlikte topla"),
    "op.2": ("SUB: take away", "SUB: çıkar"),
    "op.3": ("SBC: take away, and the borrowed 1 too", "SBC: ödünç alınan 1'i de çıkar"),
    "op.4": ("Bits that both have", "İkisinde de olan bitler"),
    "op.5": ("Bits that at least one has", "En az birinde olan bitler"),
    "op.6": ("Bits in which they differ", "Farklı olan bitler"),
    "op.7": ("Turn all bits of A round", "A'nın bütün bitlerini çevir"),
    "op.8": ("SHL: left, a 0 comes in", "SHL: sola, boşa 0 gelir"),
    "op.9": ("SHR: right, a 0 comes in", "SHR: sağa, boşa 0 gelir"),
    "op.10": ("SAR: right, the sign stays", "SAR: sağa, işaret kalır"),
    "op.11": ("ROL: left, CI comes in", "ROL: sola, boşa CI gelir"),
    "op.12": ("INC: one more", "INC: bir artır"),
    "op.13": ("DEC: one less", "DEC: bir azalt"),
    "op.14": ("Let B through", "B'yi olduğu gibi geçir"),
    "op.15": ("CMP: compare, same as SUB", "CMP: karşılaştır, SUB ile aynı"),
    "signed": ("Negative numbers", "Eksi sayılar"),
    "signed.1": ("Counting down, 255 follows after 0. We can also call it -1.", "Geriye sayarken 0'dan sonra 255 gelir. Ona -1 de diyebiliriz."),
    "signed.2": ("The trick: the first lamp counts as -128 instead of 128.", "İşin sırrı: ilk lamba 128 yerine -128 sayılır."),
    "signed.3": ("To get -6: turn all bits of 6 round, then add 1.", "-6 bulmak için 6'nın bütün bitlerini çevir, sonra 1 ekle."),
    "signed.text": (
        "Eight bits have no place for a minus sign. So people agreed on a rule: 0 to 127 stay as they are, 128 to 255 stand for -128 to -1. To read such a number, take 256 away from it: 250 - 256 = -6.\nThe bits do not know which of the two you mean. 250 is 250 or -6, as you like. The nice thing is that adding works for both: 250 + 10 leaves 4 in Y, and -6 + 10 is 4.",
        "Sekiz bitte eksi işaretine yer yoktur. Bu yüzden bir kural konmuş: 0-127 olduğu gibi kalır, 128-255 ise -128 ile -1 arasını gösterir. Böyle bir sayıyı okumak için 256 çıkar: 250 - 256 = -6.\nBitler hangisini kastettiğini bilmez. 250 istersen 250'dir, istersen -6. Güzel yanı, toplama ikisi için de doğru çıkar: 250 + 10'da Y'de 4 kalır, -6 + 10 da 4 eder."),
    "flags": ("The four flags", "Dört bayrak"),
    "flag.when": ("Lights when...", "Ne zaman yanar?"),
    "flag.Z": ("Y is exactly 0", "Y tam 0 olunca"),
    "flag.C": ("a sum passes 255, a difference falls below 0, or a bit is shifted out", "toplam 255'i geçince, fark 0'ın altına inince ya da kaydırmada bir bit dışarı düşünce"),
    "flag.N": ("Y is 128 or more, so negative if you read it with a sign", "Y 128 veya fazlaysa, yani işaretli okuyunca eksiyse"),
    "flag.V": ("the true result does not lie between -128 and 127", "işaretli hesabın gerçek sonucu -128 ile 127 arasına sığmayınca"),
    "flags.text": (
        "Z and N look at Y after every operation. C and V depend on the operation: with AND, OR, XOR, NOT and B (OP 4 to 7 and 14) both stay 0, with the shifts V stays 0.\nWhich one should you watch? If your numbers run from 0 to 255, C tells you about an overflow. If they run from -128 to 127, V does.",
        "Z ve N her işlemden sonra Y'ye bakar. C ve V işleme bağlıdır: AND, OR, XOR, NOT ve B'de (OP 4-7 ve 14) ikisi de 0 kalır, kaydırmalarda V 0 kalır.\nHangisine bakmalısın? Sayıların 0-255 arasındaysa taşmayı C söyler. -128 ile 127 arasındaysa V söyler."),
    "arith": ("ADD and SUB: OP 0 and 2", "ADD ve SUB: OP 0 ve 2"),
    "arith.text": (
        "Four rows are worth a closer look:\n100 + 50 = 150 fits into a byte, so C is 0. Read with a sign, 150 is -106. Two positive numbers cannot give that, so V lights.\n200 + 200 lights C. With a sign it is -56 + -56 = -112, which is right, so V stays off.\n32 - 48 = 240 is -16: N lights, and C because of the borrowing.\n128 - 1 means -128 - 1. -129 does not exist, 127 comes out: V.",
        "Dört satıra yakından bak:\n100 + 50 = 150 bir bayta sığar, C 0'dır. İşaretli okununca 150, -106 olur. İki artı sayıdan bu çıkamaz, V yanar.\n200 + 200'de C yanar. İşaretli okununca -56 + -56 = -112 eder, doğrudur, V yanmaz.\n32 - 48 = 240, yani -16: N yanar, ödünç alındığı için C de yanar.\n128 - 1, işaretli okununca -128 - 1'dir. -129'a yer yoktur, 127 çıkar: V yanar."),
    "ci": ("ADC and SBC: OP 1 and 3", "ADC ve SBC: OP 1 ve 3"),
    "ci.text": (
        "These two take CI into account. ADC adds it, SBC takes it away. You need them for numbers of more than one byte.\nFirst calculate the low bytes with ADD or SUB. Then calculate the high bytes with ADC or SBC and give them the C of the first step at CI. One ALU can do both, one after the other, if a Flag Register keeps the C in between.",
        "Bu ikisi CI'yi hesaba katar. ADC onu ekler, SBC çıkarır. Bir bayttan büyük sayılar için gerekirler.\nÖnce düşük baytları ADD veya SUB ile hesapla. Sonra yüksek baytları ADC veya SBC ile hesapla ve CI'ye ilk adımın C'sini ver. Aradaki C'yi bir Bayrak Yazmacı saklarsa tek ALU ikisini sırayla yapabilir."),
    "logic": ("AND, OR, XOR, NOT: OP 4 to 7", "AND, OR, XOR, NOT: OP 4-7"),
    "logic.text": (
        "They work bit by bit, as in the moving picture of the 8-bit ALU. C and V stay 0. N lights if the first bit of the result is lit; for lamps instead of numbers you can simply ignore it. In the last row A and B have no bit in common, so 0 is left and Z lights.",
        "8 Bit ALU'nun hareketli resmindeki gibi bit bit çalışırlar. C ve V 0 kalır. Sonucun ilk biti yanıyorsa N yanar; bitleri sayı olarak kullanmıyorsan ona aldırma. Son satırda A ile B'nin ortak biti yok, 0 kalır ve Z yanar."),
    "shift": ("Four ways to shift: OP 8 to 11", "Dört çeşit kaydırma: OP 8-11"),
    "shift.1": ("SHL, OP 8: all to the left. The bit worth 128 falls into C.", "SHL, OP 8: hepsi sola gider. 128 değerindeki bit C'ye düşer."),
    "shift.2": ("SHR, OP 9: all to the right. A 0 comes in on the left.", "SHR, OP 9: hepsi sağa gider. Soldan 0 girer."),
    "shift.3": ("SAR, OP 10: the first bit also stays. Half of -12 is -6.", "SAR, OP 10: ilk bit yerinde de kalır. -12'nin yarısı -6 olur."),
    "shift.4": ("ROL, OP 11: like SHL, but CI (green) comes in on the right.", "ROL, OP 11: SHL gibi, ama sağdan CI (yeşil) girer."),
    "shift.text": (
        "Use SHR to halve numbers from 0 to 255 and SAR to halve numbers with a sign. 244 is -12: SHR makes 122 out of it, SAR makes 250, which is -6.\nWith ROL you can shift numbers of two bytes: SHL for the low byte, then ROL for the high one with the C of the first step at CI.",
        "0-255 arası sayıyı yarıya indirmek için SHR, işaretli sayı için SAR kullan. 244, -12 demektir: SHR ondan 122 yapar, SAR 250 yapar, yani -6.\nROL ile iki baytlık sayılar da kayar: düşük bayta SHL, sonra yüksek bayta ROL uygula ve CI'ye ilk adımın C'sini ver."),
    "rest": ("INC, DEC, B, CMP: OP 12 to 15", "INC, DEC, B, CMP: OP 12-15"),
    "rest.text": (
        "INC and DEC count by one and do not look at B. At 255 + 1 and 0 - 1 C lights, at 127 + 1 and -128 - 1 V does.\nOP 14 lets B through. N and Z still tell you something about it.\nCMP calculates exactly like SUB, and Y shows the difference too. The other name only says what it is for: you want the flags and do not store Y.",
        "INC ve DEC birer birer sayar, B'ye bakmaz. 255 + 1 ve 0 - 1'de C, 127 + 1 ve -128 - 1'de V yanar.\nOP 14, B'yi geçirir. N ve Z yine onun hakkında bilgi verir.\nCMP tam SUB gibi hesaplar, fark Y'de de görünür. Ayrı adı ne için olduğunu söyler: sana bayraklar gerekir, Y'yi saklamazsın."),
    "compare": ("Comparing with flags", "Bayraklarla karşılaştırma"),
    "compare.text": (
        "Set OP to 15 and read the flags. For numbers from 0 to 255, Z and C are enough. For numbers with a sign, N alone is not enough: if V is lit, the sign is wrong and has to be turned round. An XOR of N and V does just that.",
        "OP'yi 15 yap ve bayrakları oku. 0-255 arası sayılarda Z ve C yeter. İşaretli sayılarda N tek başına yetmez: V yanıyorsa işaret yanlıştır, tersine çevirmek gerekir. N ile V'yi XOR'a bağlamak tam bunu yapar."),
    "rule": ("Is it so?", "Soru"),
    "rule.plain": ("0..255", "0..255"),
    "rule.signed": ("With a sign", "İşaretli"),
    "rule.eq": ("Z = 1", "Z = 1"),
    "rule.lt": ("N and V differ", "N ile V farklı"),
    "rule.ge": ("N and V are the same", "N ile V aynı"),
    "compare.board": ("LESS lights if A < B, read with a sign. It starts with -6 and 5", "İşaretli okununca A < B ise LESS yanar. Başta -6 ve 5 var"),
    "use": (
        "It is the heart of a processor you build yourself:\n1. A and B come from the Register File.\n2. OP comes from the Control Unit, pin ALU.\n3. Y goes back to pin D of the Register File.\n4. Z, C, N and V go to the Flag Register, and its F to the Control Unit. That is how a jump can depend on the last result.\nThe board below is wired like this. For a simple calculation without a processor the 8-bit ALU is enough.",
        "Kendi kurduğun işlemcinin kalbidir:\n1. A ve B, Yazmaç Dosyası'ndan gelir.\n2. OP, Kontrol Birimi'nin ALU ucundan gelir.\n3. Y, Yazmaç Dosyası'nın D ucuna geri döner.\n4. Z, C, N ve V Bayrak Yazmacı'na, onun F ucu da Kontrol Birimi'ne gider. Böylece atlama komutu son sonuca bakabilir.\nAşağıdaki kart böyle bağlı. İşlemcisiz, basit bir hesap için 8 Bit ALU yeter."),
    "wrong": (
        "Mistake: using the OP numbers of the 8-bit ALU. If you get one more than you expected, look at CI: with OP 1 it is added. If a difference comes out as 240, it is not broken: that is -16.",
        "Hata: 8 Bit ALU'nun OP numaralarını kullanmak. Sonuç beklediğinden bir fazlaysa CI'ye bak: OP 1 onu ekler. Farkın 240 çıkması da bozuk demek değildir: o sayı -16'dır."),
})

part("cmp8", {
    "scene.1": ("A is smaller than B: < is lit, however far apart they are.", "A, B'den küçük: aradaki fark ne olursa olsun < yanar."),
    "scene.2": ("One more click and both are equal: now only = is lit.", "Bir tık daha, ikisi eşit: şimdi yalnızca = yanar."),
    "scene.3": ("A passes B: = goes out and > lights.", "A, B'yi geçer: = söner, > yanar."),
    "scene.4": ("With an OR behind = and > the lamp means: at least 64.", "= ile > OR'a girince lamba şunu der: en az 64."),
    "what": (
        "A pair of scales for numbers. You put A on one side and B on the other, and one of three lamps tells you which is heavier or that both weigh the same.",
        "Sayılar için bir terazi. Bir kefeye A'yı, öbürüne B'yi koyarsın. Üç çıkıştan biri hangisinin ağır olduğunu ya da eşit olduklarını söyler."),
    "pin.A": ("The number you ask about", "Merak ettiğin sayı"),
    "pin.B": ("The number it is compared with", "Karşılaştırıldığı sayı"),
    "pin.<": ("1 if A is smaller than B", "A, B'den küçükse 1"),
    "pin.=": ("1 if both are equal", "İkisi eşitse 1"),
    "pin.>": ("1 if A is larger than B", "A, B'den büyükse 1"),
    "how": (
        "Exactly one of the three outputs is 1 at any time. If A or B changes, the answer changes in the same tick; there is no clock and no memory.\nAn open input reads 0. If both are open, = is therefore lit.\nThe comparator only knows numbers from 0 to 255. 250 is larger than 5 here, even if you mean -6 by it. For numbers with a sign take the Enhanced ALU.",
        "Üç çıkıştan her an tam biri 1'dir. A veya B değişince cevap aynı tick içinde değişir; saat de bellek de yoktur.\nBoş giriş 0 okunur. İkisi de boşsa bu yüzden = yanar.\nKarşılaştırıcı yalnızca 0-255 arası sayıları bilir. 250'yi -6 anlamında kullansan bile burada 5'ten büyüktür. İşaretli sayılar için Gelişmiş ALU'yu kullan."),
    "six": ("Six questions from three outputs", "Üç çıkıştan altı soru"),
    "six.text": (
        "Three questions are answered directly. The other three you get with one gate. The board shows two of them: GE means \"at least\", NE means \"not equal\".",
        "Üç sorunun cevabı doğrudan çıkar. Öbür üçü için bir kapı yeter. Karttakiler bunlardan ikisi: GE \"en az\", NE \"eşit değil\" demek."),
    "six.ask": ("Question", "Soru"),
    "six.how": ("Take", "Kullan"),
    "six.lt": ("output <", "< çıkışı"),
    "six.eq": ("output =", "= çıkışı"),
    "six.gt": ("output >", "> çıkışı"),
    "six.le": ("< and = into an OR, or > into a NOT", "< ile = OR'a, ya da > NOT'a"),
    "six.ge": ("> and = into an OR, or < into a NOT", "> ile = OR'a, ya da < NOT'a"),
    "six.ne": ("= into a NOT", "= NOT'a"),
    "six.board": ("GE lights from B on, NE whenever A is not B", "A, B'ye ulaşınca GE; A, B değilken NE yanar"),
    "use": (
        "Example: a lamp that lights when a shaft turns faster than you allow.\n1. Set a Machine Sensor to Speed (RPM) and wire it to A.\n2. Wire a dial to B. With it you choose the limit on the board, without opening the editor.\n3. Wire > to a Redstone Output.\nThe combination lock below uses two comparators: only if both say = does the door open.",
        "Örnek: bir mil izin verdiğinden hızlı dönünce yanan lamba.\n1. Makine Sensörü'nü Hız (RPM) yap ve A'ya bağla.\n2. B'ye bir kadran bağla. Sınırı onunla, editörü açmadan kartın üstünden seçersin.\n3. > ucunu Redstone Çıkışı'na bağla.\nAşağıdaki şifreli kilit iki karşılaştırıcı kullanır: kapı ancak ikisi de = deyince açılır."),
    "limit": (
        "If the limit never changes, a Threshold is smaller and cheaper: it needs no second number. If the output flickers near the limit, use Hysteresis.",
        "Sınır hiç değişmeyecekse Eşik daha küçük ve ucuzdur, ikinci bir sayı istemez. Çıkış sınırın yakınında titriyorsa Çift Sınır kullan."),
    "wrong": (
        "Mistake: waiting for = with a number that changes in jumps. A speed can go from 60 to 70 without ever being 64. Ask with > or \"at least\" instead.",
        "Hata: atlayarak değişen bir sayıda = beklemek. Hız 60'tan 70'e hiç 64 olmadan geçebilir. Onun yerine > ya da \"en az\" ile sor."),
})

part("dec4", {
    "scene.1": ("A counts up and one single light moves along 16 places.", "A artar, tek bir ışık 16 yer boyunca ilerler."),
    "scene.2": ("EN is the main switch: when it is off, all 16 are dark.", "EN ana anahtardır: kapalıyken 16'sı da söner."),
    "scene.3": ("As a number the light doubles each time: 1, 2, 4, 8, 16...", "Sayı olarak bakınca her adımda iki katı olur: 1, 2, 4, 8, 16..."),
    "what": (
        "You give it a number from 0 to 15, and it switches on exactly the line with this number. It is like a lift: you say \"floor 5\", and only door 5 opens.",
        "Ona 0 ile 15 arasında bir sayı verirsin, yalnızca o numaralı hattı açar. Asansör gibidir: \"5. kat\" dersin, yalnızca 5. katın kapısı açılır."),
    "pin.A": ("Which line, 0 to 15", "Kaçıncı hat, 0-15"),
    "pin.EN": ("On or off. Open counts as on", "Açık mı? Boş kalırsa açık sayılır"),
    "pin.LO": ("Lines 0 to 7, one bit each", "0-7 arası hatlar, her biri bir bit"),
    "pin.HI": ("Lines 8 to 15, one bit each", "8-15 arası hatlar, her biri bir bit"),
    "how": (
        "Sixteen outputs would need a lot of room, so they come bundled in two 8-bit traces. In LO bit 0 is line 0 and bit 7 is line 7. In HI bit 0 is line 8 and bit 7 is line 15.\nThe number you see there is therefore not A, but the worth of the lit bit. Line 3 is bit 3, and that is worth 8.\nThere is no clock: LO and HI follow A and EN in the same tick.",
        "On altı ayrı çıkış çok yer kaplardı, bu yüzden 8 bitlik iki izde toplanmıştır. LO'da 0. bit 0. hat, 7. bit 7. hattır. HI'da 0. bit 8. hat, 7. bit 15. hattır.\nOrada gördüğün sayı bu yüzden A değil, yanan bitin değeridir. 3. hat 3. bittir, onun değeri 8'dir.\nSaati yoktur: LO ve HI, A ile EN'i aynı tick içinde izler."),
    "hi": (
        "One of the two outputs is always 0. From 8 on, LO is dark and it starts again at 1 in HI. In the last row EN is off, and both are 0.",
        "İki çıkıştan biri her zaman 0'dır. 8'den itibaren LO söner, HI'da 1'den yeniden başlar. Son satırda EN kapalı, ikisi de 0."),
    "lamps": ("Getting at single lines", "Hatları tek tek almak"),
    "lamps.text": (
        "To use the lines one by one, put an 8-bit Splitter behind LO and, if you need more than eight, another one behind HI. Its pin 5 is then line 5.\nA is a 4-bit input. If your number comes on an 8-bit trace, put Byte to Nibbles in front and use LO, for numbers from 0 to 15. The dial on this board uses HI instead, because one click turns it by 16.",
        "Hatları tek tek kullanmak için LO'nun arkasına 8 Bit Ayırıcı koy, sekizden fazlası gerekirse HI'nın arkasına da bir tane. Ayırıcının 5 ucu artık 5. hattır.\nA 4 bitlik bir giriştir. Sayın 8 bitlik izle geliyorsa önüne Baytı İkiye Böl koy ve 0-15 arası sayılar için LO'sunu kullan. Bu karttaki kadran ise HI'yı kullanır, çünkü bir tıklama onu 16 çevirir."),
    "lamps.board": ("Click the dial: the light moves on by one. From 8 on it is in HI", "Kadrana tıkla: ışık bir ilerler. 8'den sonra HI'dadır"),
    "use": (
        "Example: a sorter with eight doors, of which one is open.\n1. Bring the number of the door to A.\n2. Wire LO to an 8-bit Splitter.\n3. Wire each of its pins to the control of one door, for example with a Wireless Link Out.\n4. Wire a switch to EN to close all of them at once.\nIn the running light a counter gives A. In the computer the decoder finds out which kind of command it is.",
        "Örnek: sekiz kapısından yalnızca biri açık olan bir ayıklayıcı.\n1. Kapının numarasını A'ya getir.\n2. LO'yu 8 Bit Ayırıcı'ya bağla.\n3. Ayırıcının her ucunu bir kapının kontrolüne bağla, örneğin Kablosuz Çıkış ile.\n4. EN'e bir anahtar bağla, hepsini birden kapatırsın.\nKayan Işık'ta A'yı bir sayaç verir. Bilgisayarda kod çözücü, komutun hangi türden olduğunu bulur."),
    "wrong": (
        "Mistake: thinking that 0 switches everything off. 0 is a line like the others: LO shows 1. If everything has to be dark, switch off EN.",
        "Hata: 0'ın her şeyi kapattığını sanmak. 0 da öbürleri gibi bir hattır: LO 1 gösterir. Hepsi sönsün istiyorsan EN'i kapat."),
})

part("threshold", {
    "scene.1": ("The tank fills. At exactly 50 the lamp lights.", "Tank doluyor. Tam 50'de lamba yanar."),
    "scene.2": ("It empties again. At 49 the lamp goes out.", "Yeniden boşalıyor. 49'da lamba söner."),
    "scene.3": ("The level stays, but you raise the limit above it: the lamp goes out.", "Seviye aynı, ama sınırı üstüne çıkarıyorsun: lamba söner."),
    "scene.4": ("Waves right at the limit: 49, 50, 49, 50... the lamp flickers.", "Tam sınırda dalgalanma: 49, 50, 49, 50... lamba titrer."),
    "what": (
        "It turns \"how much?\" into \"yes or no\". You set a limit, and it says 1 as soon as the number reaches it. Like the line on a door frame: whoever reaches it may ride the roller coaster.",
        "\"Ne kadar?\" sorusunu \"evet mi, hayır mı?\" yapar. Bir sınır seçersin, sayı ona ulaşınca 1 verir. Lunaparktaki boy çizgisi gibi: çizgiye yetişen trene biner."),
    "pin.A": ("The number that is watched, 0 to 255", "İzlenen sayı, 0-255"),
    "pin.>=": ("1 if A has reached the limit or passed it", "A sınıra ulaştıysa veya geçtiyse 1"),
    "how": (
        ">= means \"larger or equal\". The limit itself counts as reached: with 50, 49 is still no and 50 is already yes.\nThe part remembers nothing. It does not matter whether the number came from above or below, only what it is now. The answer changes in the same tick. If A is open, it reads 0.",
        ">= \"büyük veya eşit\" demektir. Sınırın kendisi de sayılır: sınır 50 ise 49 hâlâ hayır, 50 artık evettir.\nParça hiçbir şeyi aklında tutmaz. Sayının yukarıdan mı aşağıdan mı geldiği önemli değildir, yalnızca şimdiki değere bakar. Cevap aynı tick içinde değişir. A boşsa 0 okunur."),
    "setting": (
        "It has one setting, the limit. A new part has 50.\n1. Take the Select tool and click the part.\n2. \"Threshold: 50\" appears.\n3. - and + change it by 1, -- and ++ by 10. It goes from 0 to 255.\nThe limit is also written on the part, for example >=50.",
        "Tek ayarı vardır: sınır. Yeni parçada 50'dir.\n1. Seç aracını al ve parçaya tıkla.\n2. \"Eşik: 50\" yazısı çıkar.\n3. - ve + birer, -- ve ++ onar değiştirir. 0 ile 255 arasında olabilir.\nSınır parçanın üstünde de yazar, örneğin >=50."),
    "limit": ("Limit", "Sınır"),
    "limit.0": ("Always 1, every number reaches it", "Hep 1, her sayı ulaşır"),
    "limit.1": ("1 if there is anything at all", "Azıcık bir şey varsa bile 1"),
    "limit.50": ("Half full, if the sensor counts in percent", "Sensör yüzde veriyorsa: yarısı dolu"),
    "limit.255": ("1 only at the largest number", "Yalnızca en büyük sayıda 1"),
    "flicker": ("When it flickers", "Titrerse"),
    "flicker.text": (
        "Few things in the world stand quite still. If a tank swings between 49 and 50, the output goes on and off again and again. A lamp then flickers; a pump would start and stop all the time.\nIt gets worse if the output changes the number itself: the pump switches on, the level rises by one, the pump switches off, the level falls by one... For such cases there is Hysteresis, with two limits instead of one.",
        "Dünyada pek az şey yerinde durur. Tank 49 ile 50 arasında gidip gelirse çıkış durmadan açılıp kapanır. Lamba titrer, pompa ise sürekli çalışıp durur.\nÇıkış, sayının kendisini de değiştiriyorsa daha kötüdür: pompa açılır, seviye bir artar, pompa kapanır, seviye bir azalır... Böyle durumlar için bir yerine iki sınırı olan Çift Sınır parçası var."),
    "below": ("A warning when there is too little", "Azalınca uyarı"),
    "below.text": (
        "The part only knows \"reached\". For \"too little\" put a NOT behind it. With a limit of 25 the lamp then lights at 24 and below, and at 25 it is out.",
        "Parça yalnızca \"ulaştı\" demeyi bilir. \"Çok az\" için arkasına NOT koy. Sınır 25 ise lamba 24 ve altında yanar, 25'te söner."),
    "below.board": ("LOW lights while A is below 25", "A 25'in altındayken LOW yanar"),
    "use": (
        "Example: a full chest stops the farm.\n1. Place the board next to the chest and set a Machine Sensor to Items (%%).\n2. Wire it to A.\n3. Set the limit to 90.\n4. Wire >= to a Redstone Output that stops the machine.\nThe sensor counts in percent here, from 0 to 100. A limit above 100 would never be reached.\nThe ready board reports a chest that runs empty.",
        "Örnek: sandık dolunca çiftlik dursun.\n1. Kartı sandığın yanına koy, Makine Sensörü'nü Eşya Doluluğu (%%) yap.\n2. Sensörü A'ya bağla.\n3. Sınırı 90 yap.\n4. >= ucunu makineyi durduran bir Redstone Çıkışı'na bağla.\nSensör burada yüzde verir, yani 0-100. 100'ün üstündeki bir sınıra hiç ulaşılmaz.\nHazır kart, boşalan sandığı haber verir."),
    "wrong": (
        "Mistake: a limit that does not fit the sensor. Tanks and chests give 0 to 100, a comparator only 0 to 15. Put a Value Probe on the trace first and look at the real numbers.",
        "Hata: sensöre uymayan sınır. Tank ve sandık 0-100, karşılaştırıcı sinyali yalnızca 0-15 verir. Önce ize bir Değer Göstergesi bağla ve gerçek sayılara bak."),
})

part("hysteresis", {
    "scene.1": ("The tank fills. Nothing at 20; only at the upper limit, 80, it lights.", "Tank doluyor. 20'de bir şey olmaz, ancak üst sınır 80'de yanar."),
    "scene.2": ("The level falls to 50. The lamp stays lit.", "Seviye 50'ye iniyor. Lamba yanık kalır."),
    "scene.3": ("Only at the lower limit, 20, does it go out.", "Ancak alt sınır 20'ye inince söner."),
    "scene.4": ("50 again, but dark this time: it depends on where you come from.", "Yine 50, ama bu kez sönük: nereden geldiğine bağlı."),
    "what": (
        "A threshold with two limits and a memory. It switches on at the upper one and off at the lower one. In between it simply stays as it is.\nA fridge does the same: it cools until it is really cold and then waits until it has become too warm, instead of starting every second.",
        "İki sınırı ve belleği olan bir eşik. Üst sınırda açılır, alt sınırda kapanır. İkisinin arasında nasılsa öyle kalır.\nBuzdolabı da böyledir: iyice soğuyana kadar çalışır, sonra ısınana kadar bekler. Her saniye açılıp kapanmaz."),
    "pin.A": ("The number that is watched, 0 to 255", "İzlenen sayı, 0-255"),
    "pin.Y": ("On from the upper limit until the lower one", "Üst sınırda 1 olur, alt sınıra kadar 1 kalır"),
    "how": (
        "Three rules, checked at every change of A:\n1. A is at the upper limit or above: Y becomes 1.\n2. A is at the lower limit or below: Y becomes 0.\n3. A is in between: Y keeps what it was.\nBoth limits count as reached themselves. In the table 80 switches on, 21 still keeps it on, and 20 switches off.",
        "A her değiştiğinde üç kurala bakılır:\n1. A üst sınırda veya üstündeyse Y 1 olur.\n2. A alt sınırda veya altındaysa Y 0 olur.\n3. A arada kalıyorsa Y değişmez.\nSınırların kendisi de sayılır. Tabloda 80 açar, 21'de hâlâ açıktır, 20 kapatır."),
    "memory": (
        "Look at the rows with 50: the same number gives 0 one time and 1 the other. That is the memory.\nWhen the board is switched on anew it begins with 0. If A is between the limits at that moment, Y stays 0 until the upper limit is reached.",
        "50 ile biten satırlara bak: aynı sayı bir kez 0, bir kez 1 verir. Bellek işte bu.\nKarta yeniden enerji gelince 0'dan başlar. A o anda iki sınırın arasındaysa Y, üst sınıra ulaşılana kadar 0 kalır."),
    "setting": (
        "Take the Select tool and click the part. There are two numbers:\nLow off: the lower limit, 20 on a new part.\nHigh on: the upper limit, 80 on a new part.\n- and + change them by 1, -- and ++ by 10, each from 0 to 255.\nThe upper one must be larger. The editor does not check that: if it is not, the memory is gone, and the part works like a Threshold with the upper number.\nThe further the two are apart, the less often it switches.",
        "Seç aracını al ve parçaya tıkla. İki sayı vardır:\nAlt sınır: yeni parçada 20.\nÜst sınır: yeni parçada 80.\n- ve + birer, -- ve ++ onar değiştirir, ikisi de 0-255 arasında olabilir.\nÜst sınır daha büyük olmalı. Editör bunu denetlemez. Büyük değilse bellek kalmaz, parça üst sayıya ayarlı bir Eşik gibi çalışır.\nİki sınır birbirinden ne kadar uzaksa o kadar seyrek açılıp kapanır."),
    "flicker": ("One limit against two", "Tek sınır, çift sınır"),
    "flicker.1": ("The level sways. At a single limit the output jumps several times.", "Seviye dalgalı. Tek sınırda çıkış birkaç kez zıplar."),
    "flicker.2": ("With two limits the same level switches only once each way.", "Çift sınırda aynı seviye yalnızca bir kez açar, bir kez kapatır."),
    "flicker.text": (
        "A small wave is enough to cross a single limit several times. To get from one limit to the other it would have to be as high as the distance between the two. So everything smaller is ignored.\nThe board shows both side by side: T has the limit 50, H has 40 and 60. Turn A back and forth between 48 and 64. T follows every time; H lights at 64 and stays lit.",
        "Küçük bir dalga tek sınırı birkaç kez aşmaya yeter. Bir sınırdan öbürüne geçmek içinse aradaki mesafe kadar yüksek olması gerekir. Daha küçük olan her dalga görmezden gelinir.\nKart ikisini yan yana gösterir: T'nin sınırı 50, H'ninkiler 40 ve 60. A'yı 48 ile 64 arasında getirip götür. T her seferinde değişir, H 64'te yanar ve yanık kalır."),
    "flicker.board": ("T: Threshold 50. H: Hysteresis 40 and 60", "T: Eşik 50. H: Çift Sınır 40 ve 60"),
    "pump.1": ("At 30 the pump starts. It runs without a break up to 90.", "30'da pompa çalışmaya başlar, 90'a kadar hiç durmaz."),
    "pump.2": ("Full: the pump rests until the level has fallen to 30.", "Dolu: seviye 30'a inene kadar pompa dinlenir."),
    "use": (
        "A tank that refills itself:\n1. Set a Machine Sensor to Fluid (%%) and place it at the tank.\n2. Wire it to A. Set the lower limit to 30 and the upper one to 90.\n3. Y now means \"full enough\". The pump has to run when it is not, so put a NOT behind it.\n4. Wire the NOT to a Redstone Output that switches the pump.\nThe ready board is built just like this.",
        "Kendi kendine dolan tank:\n1. Makine Sensörü'nü Sıvı Doluluğu (%%) yap ve tankın yanına koy.\n2. A'ya bağla. Alt sınırı 30, üst sınırı 90 yap.\n3. Y artık \"yeterince dolu\" demek. Pompa dolu değilken çalışmalı, bu yüzden arkasına NOT koy.\n4. NOT'u, pompayı açıp kapatan Redstone Çıkışı'na bağla.\nHazır kart tam böyle kurulu."),
    "choose": (
        "Which one do you need? If a lamp only shows whether something is full, take a Threshold. If a machine is switched, and above all if this machine changes the number itself, take Hysteresis.",
        "Hangisi gerekli? Lamba yalnızca dolu mu diye gösterecekse Eşik yeter. Bir makine açılıp kapanacaksa, hele o makine sayıyı kendisi değiştiriyorsa Çift Sınır kullan."),
    "wrong": (
        "Mistake: wiring the pump straight to Y. Then it starts when the tank is full and stops when it is empty. Straight to Y belongs whatever empties the tank, behind a NOT whatever fills it.",
        "Hata: pompayı doğrudan Y'ye bağlamak. O zaman tank doluyken çalışır, boşken durur. Tankı boşaltan şey doğrudan Y'ye, dolduran şey NOT'un arkasına bağlanır."),
})

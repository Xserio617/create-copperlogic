"""The last topic of the handbook: names of its chapters and words that all of its pages share."""
B = "guide.create_circuit."
TEXT = {
    B + "subject.advanced": ("Advanced", "Gelişmiş"),
    B + "subject.advanced.d": ("Everything in the editor, one by one, with examples", "Editördeki her şey tek tek, örnekleriyle"),
    B + "adv.h.index": ("Choose what you want to know more about.", "Neyi ayrıntılı öğrenmek istediğini seç."),
    B + "adv.h.pin": ("Pin", "Uç"),
    B + "adv.h.way": ("Way", "Yön"),
    B + "adv.h.in": ("in", "giriş"),
    B + "adv.h.out": ("out", "çıkış"),
    B + "adv.h.does": ("What it does", "Ne yapar"),
    B + "adv.h.steps": ("What you do", "Yaptığın"),
    B + "adv.h.try": ("Try it here", "Burada dene"),
    B + "adv.h.pins": ("Its pins", "Uçları"),
    B + "adv.h.how": ("How it works", "Nasıl çalışır"),
    B + "adv.h.table": ("What comes out", "Ne çıkar"),
    B + "adv.h.use": ("What it is good for", "Ne işe yarar"),
    B + "adv.h.setting": ("Settings", "Ayarları"),
    B + "adv.h.wrong": ("Common mistakes", "Sık yapılan hatalar"),
    B + "adv.h.example": ("Example", "Örnek"),
    B + "adv.h.boards": ("Ready boards that use it", "Bunu kullanan hazır kartlar"),
    B + "adv.h.see": ("See also", "Buna da bak"),
    B + "adv.h.value": ("Value", "Değer"),
    B + "adv.h.meaning": ("Meaning", "Anlamı"),
}
for id, name, below in (
    ("board", ("Board and Copper", "Kart ve Bakır"), ("Traces, layers, vias, widths, short circuits", "İzler, katmanlar, via, genişlik, kısa devre")),
    ("wiring", ("Joining and Splitting", "Birleştir ve Ayır"), ("Tags, 4 and 8 bit traces, pins of a chip", "Etiketler, 4 ve 8 bitlik izler, çip uçları")),
    ("logic", ("Logic Gates", "Mantık Kapıları"), ("Every gate with its table", "Her kapı, tablosuyla")),
    ("memory", ("Memory Parts", "Bellek Parçaları"), ("Latches, registers, counters, RAM and ROM", "Mandal, yazmaç, sayaç, RAM ve ROM")),
    ("math", ("Arithmetic Parts", "Hesap Parçaları"), ("Add, compare, decode, watch a level", "Topla, karşılaştır, çöz, eşik izle")),
    ("sixteen", ("16-bit Parts", "16 Bit Parçalar"), ("Numbers up to 65535, and the way from 8 bits", "65535'e kadar sayılar ve 8 bitten geçiş")),
    ("panel", ("Time and Panel", "Zaman ve Panel"), ("Clocks, switches, lamps and numbers", "Saat, anahtar, lamba ve sayılar")),
    ("analog", ("Real Components", "Gerçek Elemanlar"), ("Volts, current, transistors, converters", "Volt, akım, transistör, dönüştürücü")),
    ("world", ("World Parts", "Dünya Parçaları"), ("Redstone, links, sensors, speed, cables", "Redstone, bağlantı, sensör, hız, kablo")),
    ("computer", ("Computer Parts", "Bilgisayar Parçaları"), ("Processor, screens, keyboard, control unit", "İşlemci, ekranlar, klavye, kontrol birimi")),
):
    TEXT[B + "ch.adv_" + id] = name
    TEXT[B + "ch.adv_" + id + ".d"] = below

# Devre Kartı Üretim Zinciri (`Fabrication`)

Bu belge gerçek üretim zincirini anlatır. **Baskı ve aşındırma** yalnızca Create'in Basin'inde yapılır (`compat/BoardRecipe`, tarifler `print.json` ve `etch.json`).
**Delme, parça takma ve lehim** hem elle hem Deployer ile yapılır (`item/Fabrication.java`).

---

## 1. Adım Adım Üretim Zinciri

Tasarım referansı (`create_circuit:circuit` data component) her adımda bir sonraki iş parçasına otomatik aktarılır.

| # | Adım (`id`) | İş Parçası (Girdi) | Uygulanan Alet / Malzeme | Alet Etkisi (`Use`) | Çıktı | Yan Ürün |
|---|---|---|---|---|---|---|
| 0 | **Tasarla** | Mühendis Masası (`engineers_table`) | `1× transfer_paper` | Tüketilir | `pcb_design` (Basılı Tasarım) | — |
| 1 | **Baskı** | `copper_clad_plate` | Basin + Mechanical Press, içinde `pcb_design` | **Korunur**, Basin'de kalır | `patterned_plate` (Desenli Plaka) | — |
| 1b | **Temizle** (`clean`) | `patterned_plate` | `iron_tool` (Ütü) | 1 aşınır (`DAMAGE`) | `copper_clad_plate` | — |
| 2 | **Aşındır** | `patterned_plate` | Basin + Mechanical Mixer, 200 mB `etching_acid` | Tüketilir | `blank_pcb` (Aşındırılmış Kart) | 200 mB `spent_acid` |
| 3 | **Del** (`drill`) | `blank_pcb` | `hand_drill` *(dolu)* **veya** `drill_bit` | `DAMAGE` / `CONSUME` | `drilled_pcb` (Devre Kartı) | — |
| 4 | **Parça Diz** (`fit`) | `drilled_pcb` *(dizilmemiş)* | Tasarım sınıfına uygun **Parça Seti** | Tüketilir (`CONSUME`) | `drilled_pcb` (`fitted = true`) | — |
| 5 | **Lehimle** (`solder`) | `drilled_pcb` (`fitted = true`) | `soldering_iron` *(dolu)* **veya** `solder` | `DAMAGE` / `CONSUME` | `drilled_pcb` (`soldered = true`) | — |

> **Sonuç:** `soldered = true` olan `drilled_pcb` doğrudan duvara, zemine, tavana veya bir **Kart Kasası** (`circuit_rack`) yuvasına takılıp çalıştırılabilir.

---

## 2. Parça Seti Sınıfları (`Fabrication.kit`)

Her tasarımın karmaşıklığına göre belirlenen bir sınıfı (`CircuitRef.tier()`) vardır. İpucu satırında (`Next: ...`) hangi setin gerektiği yazar:

| Sınıf (`tier`) | Eşya ID | Türkçe / İngilizce Ad | Kullanım |
|---|---|---|---|
| `0` | `parts_basic` | Temel Parça Seti / Basic Component Kit | Küçük ve temel devreler |
| `1` | `parts_logic` | Mantık Parça Seti / Logic Component Kit | Orta boy mantık ve bellek devreleri |
| `2+` | `parts_advanced` | Gelişmiş Parça Seti / Advanced Component Kit | Büyük kartlar, karmaşık sistemler ve işlemciler |

---

## 3. Doldurulabilir Aletler ve Kimya Döngüsü

| Alet / Malzeme | Dayanıklılık | Dolum Eşyası | Dolum Miktarı | Not |
|---|---|---|---|---|
| **El Matkabı** (`hand_drill`) | 64 | `drill_bit` (Matkap Ucu) | +32 kullanım | Sağ tıkla doldurulur; sıfıra inince kırılmaz, tekrar doldurulur |
| **Havya** (`soldering_iron`) | 64 | `solder` (Lehim) | +16 kullanım | Sağ tıkla doldurulur; sıfıra inince kırılmaz, tekrar doldurulur |
| **Ütü** (`iron_tool`) | 128 | — | — | Hatalı `patterned_plate` üzerindeki deseni silip plakayı geri kazanır |

### Asit döngüsü

| Adım | Makine | Giren | Çıkan |
|---|---|---|---|
| Asit yap | Isıtılmış Basin + Mixer | 1 tuz kristali + 1 barut + 1000 mB su | 1000 mB `etching_acid` (5 kart) |
| Aşındır | Basin + Mixer | Desenli plaka + 200 mB asit | Kart + 200 mB `spent_acid` |
| Geri kazan | Basin + Mixer | 1000 mB `spent_acid` + 1 nötrleştirici | 1 tuz kristali + 5 bakır parçacığı |

Atık çekilmezse Basin 1000 mB'de dolar ve aşındırma durur. Eski sürümden kalan asit şişeleri Item Drain ile boşaltılır (200 mB).

### Ne nerede yapılır

| Makine | Ürünler |
|---|---|
| Çalışma masası | Mühendis Masası, Temel Parça Seti, Şerit Kablo, Arayüz Modülü, Gösterge, Hoparlör, Tek Tuşlu Kumanda, Atölye Dinamosu, Jeneratör Gövdesi, Doğrultucu, Trafo, Elektrik Motoru, Elektromıknatıs, izolatör, bağlantı, priz, anahtar, kontaktör, sigorta kutusu, direnç, reosta, diyotlar, kapasitör, voltmetre, ampermetre, Ütü, Havya |
| Basin + Press | Bakır Kaplı Plaka, El Matkabı, Matkap Ucu, Lehim, bataryalar, Gösterge Paneli, Kablo Makası |
| Isıtılmış Basin + Mixer | Lehim (6'lı) |
| Mechanical Crafter | Mantık ve Gelişmiş Parça Seti, Yazıcı (4x3), Multimetre (3x5), Atölye, Endüstriyel ve Şebeke Jeneratörü, Kart Kasası, Ekran, Tonlu Ekran, Klavye, Elektrikli Mikser, Testere, Konuşlandırıcı, Hidrolik Pres, Elektrikli Öğütücü, Elektrikli Isıtıcı |

### Ham maddeler

| Ürün | Makine | Giren |
|---|---|---|
| 2 Silika Tozu | Değirmen Taşı / Elektrikli Öğütücü | 1 nether kuvarsı |
| Silisyum | Isıtılmış Basin + Mixer | 4 silika tozu + 1 kömür |
| 4 Silisyum Plaka | Testere | 1 silisyum |
| Mikroçip | Sıralı montaj, 2 tur | Silisyum plaka; her turda 50 mB asit, altın parçacığı, emaye tel, pres |
| 4 Bakalit | Isıtılmış Basin + Mixer | 250 mB sıvı reçine + 1 kömür + 1 tahta |
| 3 Çelik Külçe | Isıtılmış Basin + Mixer | 3 demir külçe + 2 kömür |
| Çelik Plaka | Pres | 1 çelik külçe |
| Emaye Tel | Musluk (Spout) | 1 bakır tel + 50 mB sıvı reçine |
| Sac Paket Çekirdek | Basin + Press | 4 demir levha + 1 bakalit |
| Bobin Sargısı | Basin + Press | 1 çekirdek + 4 emaye tel |
| 2 Kömür Fırça | Basin + Press | 2 kömür + 2 bakır parçacığı |

---

## 4. Tam Otomasyon

1. **Basin + Press:** İçinde `pcb_design` durur; `copper_clad_plate` beslendikçe basar.
2. **Basin + Mixer:** Boruyla asit alır, pompa `spent_acid`'i çeker.
3. **Deployer 1:** `hand_drill` (veya beslemeli `drill_bit`) ile deler.
4. **Deployer 2:** Uygun **Parça Seti** ile parçaları takar.
5. **Deployer 3:** `soldering_iron` (veya beslemeli `solder`) ile lehimler.

---

## 5. Enerji Gereksinimi

- Parça maliyeti `freeCost` (**64**) ve altındaki kartlar üzerindeki düğme piliyle **0 FE/t** harcayarak çalışır.
- Daha büyük kartlar `ceil(cost / costPerFe)` FE/t tüketir (varsayılan `costPerFe = 32`).
- Enerji **Atölye Dinamosu** (`circuit_dynamo`, `RPM / 4` FE/t) veya standart NeoForge FE sağlayan herhangi bir moddan (Create: TFMG, Power Grid, New Age, Crafts & Additions, Mekanism vb.) beslenebilir.

# Rencana Pengembangan Aplikasi Kamus Offline ID–EN (Kaikki + WordNet Bahasa + FreeDict)

Dengan kombinasi tiga korpus besar ini, pusat gravitasi proyekmu bergeser: **aplikasi Android-nya bukan lagi bagian tersulitnya—*Data ETL Pipeline* dan kurasi datanya yang sekarang jadi penentu hidup-mati performa serta ukuran bundle.**

Jika tiga dataset ini digabung mentah-mentah tanpa kurasi ketat, ukuran database bisa tembus >300 MB, penuh duplikasi definisi, dan melumpuhkan perangkat *low-end*.

---

## 1. Reality Check & Pembagian Peran Dataset (*Source of Truth*)

Jangan biarkan ketiga dataset saling menimpa secara acak. Tetapkan hierarki peran yang tegas sejak tahap ETL:

| Dataset | Peran Utama (Source of Truth) | Jebakan yang Wajib Diwaspadai |
| :--- | :--- | :--- |
| **Kaikki.org** (Wiktionary JSONL) | **Backbone utama:** definisi terstruktur, contoh kalimat, tabel infleksi & verb forms (`V1/V2/V3/V-ing`), IPA/pengucapan, sinonim/antonim EN. | Ukuran mentah bergiga-giga; penuh kata arkais, istilah kimia, nama kota, dan entri *stub*. **Wajib *frequency cutoff* & kurasi.** |
| **FreeDict** (`eng-ind`, `ind-eng`) | **Backbone `short_gloss` 1-baris** untuk hasil autocomplete Tier 1 + pemetaan terjemahan langsung ID↔EN. | Cakupan lebih kecil dan format TEI XML agak tua; pakai untuk memperkaya terjemahan ringkas, bukan untuk detail panjang. |
| **WordNet Bahasa** (`wn-msa`) | **Pengaya semantik ID:** sinonim, antonim, dan *cross-link* konsep (synset) ID↔EN. | Berbasis *synset* (bukan *headword*). Filter "tanpa Melayu" berarti **ambil tag `I` (Indonesian) dan `B` (Both), buang `M` (Malay-only)**—**PLUS wajib filter kolom kualitas/akurasi** (ambil hanya *good/verified*, buang *auto-translated* berkualitas rendah agar tidak merusak kredibilitas kamus). |

### Peringatan Kritis: Lisensi & Audio Pengucapan
1. **Lisensi Data:** Kaikki/Wiktionary menggunakan **CC BY-SA 4.0** (wajib atribusi + data turunan tetap CC BY-SA), WordNet Bahasa menggunakan **MIT**, sedangkan pasangan FreeDict umumnya **GPL / CC BY-SA**. Pisahkan file database (`dict_readonly.db`) sebagai aset data terpisah dari kode sumber aplikasi, dan sediakan halaman atribusi + tautan sumber data di menu *About*.
2. **Jangan Bundle Audio MP3/OGG:** File audio pengucapan dari Wikimedia/Kaikki akan menghancurkan target *bundle size*. Untuk pengucapan (*pronunciation*), simpan **teks IPA + respelling** di DB, lalu gunakan **`TextToSpeech` (TTS) bawaan Android** untuk audio offline (0 KB tambahan di APK).

---

## 2. Penyesuaian Skema Database (Untuk V1/V2/V3, Sinonim, Antonim, IPA)

Tetap pertahankan arsitektur **2 Database terpisah** (`dict_readonly.db` & `user_data.db`), dengan 4 tabel yang diperkaya secara hemat byte:

1. **`entries_index` (Super Tipis — untuk Tier 1 Autocomplete < 3 ms)**
   - Kolom: `id`, `norm_word`, `headword`, `lang` (`0=ID, 1=EN`), `pos`, `short_gloss`, `freq_rank`.
   - *Aturan keras:* Jangan masukkan V1/V2/V3, IPA, sinonim, atau contoh kalimat ke tabel ini agar B-Tree tetap muat di *page cache* RAM.
2. **`inflection_map` (Mesin V1/V2/V3 & Imbuhan ID)**
   - Kolom: `surface_norm` (PK), `root_entry_id`, `form_tag` (`V2`, `V3`, `V-ing`, `plural`, `me-kan`, dll), `display_note`.
   - *Sumber:* Di-ekstrak otomatis dari array `forms` di Kaikki.org (contoh: user mengetik `went` atau `gone` → langsung memunculkan kartu *"V2 / Past tense dari **go**"* di posisi teratas).
3. **`entries_detail` (Payload Biner Terkompresi Zstd per Baris)**
   - Kolom: `entry_id` (PK), `payload_zstd BLOB`.
   - *Format sebelum kompresi:* Jangan simpan JSON dengan key panjang berulang (`"example_translation"`). Encode ke format biner ringkas (**CBOR / MessagePack / Protobuf** atau format *length-prefixed* custom) berisi:
     - `ipa` & `phonetic_respelling`
     - `verb_forms`: objek ringkas `[v1, v2, v3, v_ing, v_s]` (hanya ada jika `pos == verb`)
     - `senses`: maksimal 5–8 makna teratas + maksimal 2 contoh kalimat terbaik per makna (potong *bloat* Wiktionary yang kadang punya 30 contoh)
     - `synonym_ids` & `antonym_ids`: simpan sebagai **integer `entry_id`** (bukan string mentah) supaya tap langsung membuka detail secara instan dan nol *broken link*.
   - Latih **Zstd Custom Dictionary** (32–64 KB) dari sampel payload kamusmu untuk memampatkan baris pendek secara ekstrem.
4. **`entries_fts` (FTS5 Selektif — Tier 2 Fallback)**
   - Indeks hanya `headword`, `short_gloss`, dan *top glosses*. Jangan indeks semua contoh kalimat penuh jika ingin menjaga total ukuran DB tetap ramping.

---

## 3. Roadmap Pengembangan Bertahap

### Fase 0: Offline Data ETL Pipeline (Python / Rust) — *Minggu 1–2*
*Jangan tulis kode aplikasi produksi sebelum file `dict_readonly.db.zst` hasil ETL lolos uji ukuran dan kualitas.*

- [ ] **Ingest & Filter:** Parse dump Kaikki (EN & ID), FreeDict (`eng-ind`, `ind-eng`), dan WordNet Bahasa (`lang IN ('I', 'B')` + filter kualitas).
- [ ] **Frequency Curation:** Gunakan daftar frekuensi kata (misal *wordfreq* / korpus subtitle/Wikipedia) untuk menetapkan `freq_rank` dan memangkas ekor panjang yang tidak relevan. Target sehat untuk kamus *low-end* yang terasa lengkap: **~60.000–80.000 lema EN + ~35.000–50.000 lema ID**.
- [ ] **Entity Resolution & Merging:** Gabungkan `short_gloss` FreeDict + detail Kaikki + sinonim/antonim WordNet Bahasa berdasarkan `(norm_word, lang, pos)`.
- [ ] **Extraksi Forms & Relasi:** Populate `inflection_map` (V2/V3/plural/imbuhan ID) dan resolusi semua sinonim/antonim ke `entry_id` yang valid (buang referensi mati).
- [ ] **Build & Compress DB:**
  - Set `PRAGMA page_size = 4096; PRAGMA journal_mode = OFF;`
  - Insert semua data, bangun index, jalankan `ANALYZE;` lalu `VACUUM;`
  - Latih Zstd dictionary & pack `dict_readonly.db.zst` + buat file manifest versi (`db_version`, `sha256`, `entry_count`).
- [ ] **Output Sampel Prototipe:** Ekspor otomatis subset kecil **200 kata nyata** (termasuk homograf, kata kerja irregular V1/V2/V3, kata berimbuhan ID, dan kata dengan sinonim/antonim lengkap) untuk dipakai di Fase 1.

---

### Fase 1: Validasi App Shell & UX di Google AI Studio — *Minggu 2–3 (3–5 Hari)*
*Fokus memvalidasi alur interaksi dan kepadatan informasi (information hierarchy) di layar kecil.*

- [ ] Gunakan blueprint prompt App Shell yang sudah disiapkan, tambahkan 3 blok UI di layar `WordDetailScreen`:
  1. **Pronunciation Bar:** Teks IPA + tombol speaker (Android `TextToSpeech` dengan indikator *loading/playing* ringan).
  2. **Verb Forms Strip (khusus `v`):** Kartu horizontal ringkas `V1 (Base) · V2 (Past) · V3 (Past Participle)` yang bisa di-copy/tap.
  3. **Semantic Chips:** Bagian terpisah **Sinonim** (aksen lembut) dan **Antonim** (aksen kontras halus) yang bisa diketuk untuk navigasi berantai (*backstack*).
- [ ] Masukkan subset 200 kata nyata dari Fase 0 agar UX teruji pada data riil (teks panjang, banyak makna, contoh kalimat bilingual, kata tanpa antonim).
- [ ] Install ke HP Android fisik via USB ADB dan uji *feel* animasi, keyboard *insets*, serta navigasi *backstack*.
- [ ] **Ekspor proyek ke Android Studio** (ZIP / GitHub) begitu desain dan alur UX terkunci.

---

### Fase 2: Integrasi Engine Produksi di Android Studio — *Minggu 3–4*
*Mengganti prototipe seed data menjadi mesin offline sungguhan.*

- [ ] **First-Launch Unpacker:** Saat aplikasi pertama kali dibuka (atau saat `db_version` naik), ekstrak `dict_readonly.db.zst` dari `assets/` ke `context.getDatabasePath()` di *background thread* dengan verifikasi checksum atomik (tulis ke `.tmp` lalu `renameTo` agar tidak korup jika aplikasi ditutup paksa di tengah jalan).
- [ ] **Integrasi Zstd Dekompresi:** Tambah library native Zstd ringan (konfigurasi ABI split di AAB agar tiap HP hanya mengunduh 1 arsitektur `.so`), muat Zstd custom dictionary sekali di memori saat `DictionaryReadStore` diinisialisasi.
- [ ] **Decoder Payload Biner:** Implementasikan parser *zero-reflection* (manual byte/CBOR/Protobuf-lite) untuk membaca `entries_detail` langsung ke `@Immutable EntryDetailUi`.
- [ ] **Offline TTS Manager:** Bungkus Android `TextToSpeech` sebagai *lazy singleton* (jangan inisialisasi saat cold start—baru di-init saat layar Detail dibuka atau tombol speaker diketuk) + fallback ramah jika paket suara EN/ID belum terpasang di HP user.

---

### Fase 3: Edge Cases Linguistik & Polish — *Minggu 5*
- [ ] **Smart Inflection Redirect:** Ketika user mengetik `ate`, `driven`, atau `mempertanggungjawabkan`, tampilkan kartu khusus di posisi paling atas: `ate → V2 dari eat (makan)` sehingga user langsung paham artinya tanpa wajib mengetuk dulu, dan bisa tap untuk melihat tabel lengkap V1/V2/V3.
- [ ] **Homograph Disambiguation:** Pastikan kata seperti `air`, `bank`, `jam`, `cat`, `bus` menampilkan badge `ID` dan `EN` dengan hierarki visual tegas.
- [ ] **Typo Tolerance Ringan (Opsional):** Jika Tier 1 & Tier 2 sama-sama kosong, jalankan *edit-distance* (Levenshtein jarak 1–2) hanya pada kandidat yang huruf awalnya sama dari `entries_index` (dibatasi < 500 kandidat) agar tetap instan di CPU murah tanpa indeks trigram raksasa.

---

### Fase 4: Low-End Hardening & Profiling — *Minggu 6*
*Tidak ada optimasi berdasarkan tebakan; semua diukur di HP murah nyata.*

- [ ] Aktifkan `android.enableR8.fullMode=true`, `isMinifyEnabled = true`, `isShrinkResources = true`, dan batasi `resourceConfigurations += listOf("id", "en")`.
- [ ] Buat modul **Baseline Profile** yang merekam: *cold start*, *typing 10 huruf*, *scrolling results*, *opening detail*, dan *tapping synonym*.
- [ ] **Benchmark di HP fisik RAM 2–3 GB (storage eMMC >= 75% penuh):**
  - Profil alokasi memori & *frame drops* via **Perfetto**.
  - Pantau RAM via `adb shell dumpsys meminfo`.
  - Cek ukuran APK/AAB per ABI via **APK Analyzer**.
- [ ] **Gate Keputusan UI:** Jika *scrolling* `LazyColumn` di Compose + Strong Skipping masih menunjukkan *jank* (>2% *janky frames*) di perangkat uji murah, ganti khusus komponen list hasil dengan `RecyclerView` via `AndroidView` (atau XML screen tipis) sambil mempertahankan layar lainnya.

---

### Fase 5: Rilis, Lisensi & Strategi Update DB — *Minggu 7*
- [ ] Tambah layar **Atribusi & Lisensi Data** (Wiktionary/Kaikki CC BY-SA 4.0, WordNet Bahasa MIT, FreeDict).
- [ ] Siapkan **automated data regression test** di CI ETL (cek 100 query emas: homograf, V1/V2/V3, imbuhan ID, sinonim/antonim) sehingga setiap kali dataset diperbarui, kualitas pencarian tidak mundur.
- [ ] Uji skenario **Upgrade Aplikasi** (v1 → v2): pastikan `dict_readonly.db` terganti mulus dengan versi baru sementara `user_data.db` (bookmark & history user) 100% utuh.

---

## 4. Target Angka (*Hard Budget*) untuk Dataset Gabungan Ini

| Metrik | Target Ketat | Cara Mencapai |
| :--- | :--- | :--- |
| **Ukuran Download AAB (per ABI)** | **15 – 25 MB** | Kurasi frekuensi + payload biner + Zstd custom dictionary + tanpa audio MP3. |
| **Ukuran Terpasang di Storage** | **45 – 75 MB** | `entries_detail` tetap terkompresi Zstd di dalam SQLite (tidak diekstrak jadi teks mentah). |
| **First-Launch DB Extract** | **< 1.0 detik** | Dekompresi streaming Zstd sekali pakai + atomic rename. |
| **Cold Start → Siap Ketik** | **< 400 ms** | Manual DI, lazy TTS init, Baseline Profile, R8 Full Mode. |
| **Latensi Search Tier 1** | **< 5 ms** | B-Tree range scan pada `entries_index` yang tipis + `CancellationSignal`. |
| **Peak RAM (PSS)** | **< 75 MB** | Zero reflection, *thin cursor mapping*, tanpa cache gambar/audio besar. |

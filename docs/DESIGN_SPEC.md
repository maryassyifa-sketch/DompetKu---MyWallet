# DESIGN_SPEC — Dompetku (Android Jetpack Compose)

Dokumen spesifikasi visual hasil pengukuran piksel langsung dari screenshot referensi (`aset/Dompet.jpeg`, `aset/Transaksi.jpeg`, `aset/Kartu.jpeg`, `aset/Navigasi.jpeg`, dan susunan `aset/Beranda.jpeg`). Menjadi acuan tunggal untuk `Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`, dan komponen UI di `core/ui/`.

---

## 1. Perangkat Uji, Densitas, & Konversi `px → dp`

### 1.1 Sumber Pengukuran
| File Referensi | Resolusi Asli | Rasio | Peran |
|---|---|---|---|
| `aset/Dompet.jpeg` | `720 × 1600 px` | 9:20 | Acuan utama warna, gaya, header, grid 2 kolom, banner |
| `aset/Transaksi.jpeg` | `720 × 1600 px` | 9:20 | Acuan utama grid 4×2, tombol pil, kartu debit, underline aksen |
| `aset/Kartu.jpeg` | `720 × 1600 px` | 9:20 | Acuan utama kartu vertikal, tombol pil header, `?` & `+` |
| `aset/Navigasi.jpeg` | `1280 × 367 px` | crop | Acuan detail bottom bar 5 tab (`Beranda · Dompet · Transaksi · Kartu · Profile`) |
| `aset/Beranda.jpeg` | `1344 × 2986 px` | 9:20 | **Hanya acuan susunan Beranda** (diskalakan proporsional ke basis `720 × 1600 px`); warna mengikuti 3 layar utama |

### 1.2 Rumus Konversi & Kalibrasi Lebar Terkecil (`sw_dp`)
Pada prompt awal, nilai `<model HP>` dan `<angka dp>` masih berupa placeholder. Analisis elemen sistem pada screenshot `720 × 1600 px` (status bar MIUI/HyperOS, gesture bar hitam tinggi `29 px`, pill tinggi `7 px`, sidebar tepi kiri) menunjukkan dua kandidat lebar terkecil paling umum pada perangkat Xiaomi/Redmi `720 × 1600 px`:

- **Kandidat A (Paling cocok secara kelipatan Android — default MIUI/HyperOS 720p): `sw = 392 dp`** (`density = 720 / 392 = 1.8367`, ~294 dpi).
  - Bukti kecocokan: gesture bar `29 px = 15.8 dp ≈ 16 dp`, pil Tagih Uang `132 px = 71.9 dp ≈ 72 dp`, chip filter `66 px = 35.9 dp ≈ 36 dp`, tombol Cek Promo `55 px = 29.9 dp ≈ 30 dp`, ikon nav `55 px = 30 dp`, tinggi kartu Dompet `279 px = 151.9 dp ≈ 152 dp` (sesuai `ARSITEKTUR.md` ±150 dp), judul layar `~33 sp` (sesuai `ARSITEKTUR.md` ±34 sp).
- **Kandidat B (Standar xhdpi 320 dpi): `sw = 360 dp`** (`density = 720 / 360 = 2.000`).
  - Bukti kecocokan: margin samping `31 px ≈ 16 dp`, gap grid Dompet `32 px = 16 dp`, kartu Aset Saya `113 px ≈ 56 dp`, tinggi bottom bar `122 px ≈ 61 dp`.

**Rumus konversi universal** jika angka `sw_dp` perangkat fisik sudah dikonfirmasi:
$$\text{dp} = \text{px} \times \frac{\text{sw\_dp}}{720}$$

Di seluruh tabel di bawah, setiap ukuran dicatat dalam **piksel asli (`px`)**, diikuti konversi **`@392dp` (acuan kerja sementara)** dan **`@360dp`** agar penyesuaian akhir hanya butuh memperbarui konstanta bila diperlukan.

### 1.3 Aturan Responsif (320–420 dp & Skala Font ≤ 1,3×)
- **Orientasi dikunci ke portrait** (`android:screenOrientation="portrait"` pada `MainActivity`).
- **Dilarang memakai lebar tetap (`width`) untuk kontainer pengisi layar**: gunakan `fillMaxWidth()`, `Modifier.weight(1f)`, dan padding horizontal konsisten (`16.dp`).
- **Grid Dompet**: tetap **2 kolom** (`GridCells.Fixed(2)`), tinggi menggunakan `heightIn(min = 148.dp)` agar tidak terpotong pada `fontScale = 1.3f`.
- **Grid Transaksi & Shortcut Beranda**: tetap **4 kolom** (`Row` dengan `weight(1f)` per tile), teks `maxLines = 2`, `overflow = TextOverflow.Ellipsis`, tinggi minimal `heightIn(min = 80.dp)` dan `IntrinsicSize.Max` per baris agar keempat kartu sejajar rapi.
- **Kartu Vertikal (`VirtualCard`)**: lebar `fillMaxWidth(0.54f).widthIn(min = 180.dp, max = 224.dp)` dengan `aspectRatio(0.629f)` (`383 / 609`), sehingga proporsi identik di `320 dp`, `360 dp`, dan `412 dp`.
- **Setiap layar wajib memiliki 3 `@Preview`**: `widthDp = 320`, `widthDp = 360`, dan `widthDp = 412` (+ uji `fontScale = 1.3f` pada layar padat).

---

## 2. Palet Warna Aktual (Sampled dari Piksel Screenshot)

Semua nilai hex diambil langsung dari piksel `Dompet.jpeg`, `Transaksi.jpeg`, `Kartu.jpeg`, dan `Navigasi.jpeg`.

| Token (`Color.kt`) | Hex Aktual | Perkiraan Awal (`ARSITEKTUR.md`) | Sumber Piksel & Pemakaian |
|---|---|---|---|
| `Primary` | `#FDAE27` | `#FFAA00` | Pil `"Panduan"` (`#FDAE27`), tombol `"Selengkapnya"` (`#FDAF27`), lingkaran `?` (`#FDAE29`), lingkaran `i` (`#FDAE27`), garis bawah `"Lihat Semua"` |
| `PrimaryVibrant` | `#FFAA00` | `#FFAA00` | Wordmark vertikal pada kartu, aksen aktif ikon bottom bar (`#F4A118`–`#FFAA00`), fokus input |
| `PrimaryGlow` | `#FD980A` | `#FFD54F` | Titik pusat gradien pojok kanan-atas (`y=0, x=716` → `#FD980A`) |
| `PrimaryGlowMid` | `#FCD989` | — | Mid-stop gradien header atas tengah (`y=0..60, x=360`) |
| `PrimaryGlowSoft` | `#FADBB8` | — | Transisi halus menuju latar sebelum memudar ke `#F9F9F9` (`y≈150..210`) |
| `OnPrimaryDark` | `#231302` | — | Teks kontras tinggi di atas tombol/pil kuning `#FDAE27` (rasio kontras ~9.8:1 WCAG AAA) |
| `Background` | `#F9F9F9` | `#FAFAFA` | Latar utama seluruh layar & latar `AppBottomBar` (piksel konstan `249,249,249`) |
| `Surface` | `#FFFFFF` | `#FFFFFF` | Kartu Aset Saya, kartu provider, tile Transaksi, pil Tagih/QRIS, kartu ringkasan |
| `SurfaceCream` | `#F7F7ED` | `#F7F1E8` | Kartu **Dompet Utama** di grid Dompet (ivory hangat sedikit kehijauan) |
| `CardCream` | `#F7F0E6` | `#F7F1E8` | Permukaan **Kartu Virtual** tema `cream` di layar Kartu & mini-card di Transaksi |
| `CardCreamBorder` | `#ECE6DC` | — | Garis tepi halus `1.dp` kartu virtual tema `cream` |
| `SurfaceInput` | `#EFEFEF` | — | Kolom pencarian `"Cari Dompet"`, chip filter aktif `"Semua"`, pil saldo di dalam kartu Transaksi |
| `Promo` | `#A605AD` | `#A30BAE` | Banner promosi bawah di layar Dompet (`#A605AD`) & aksen ungu-magenta kecil pada ikon fitur (`#AA1FAE`) |
| `TextPrimary` | `#151515` | `#111111` | Judul besar (`#000000`), nominal saldo, judul seksi, label tile (`#151515`–`#1D1D1D`) |
| `TextHeading` | `#000000` | `#111111` | Judul layar besar (`Dompet`, `Transaksi`, `Kartu`) & saldo penting |
| `TextSecondary` | `#8C8C8C` | `#8A8A8A` | Tab filter tidak aktif (`#8C8C8C`), nama pemilik di atas kartu (`#979797`), label dompet di bawah kartu |
| `TextMuted` | `#5E5E5E` | — | Nama dompet di dalam `PocketTile` (`#5C5C55` / `#5E5E5E`), hint kolom cari (`#727272`), 4 digit terakhir (`#616161`) |
| `IconStroke` | `#000000` | — | Garis tepi hitam tebal semua ikon vektor custom |
| `IconInactiveFill` | `#C9C9C9` | — | Isian abu-abu datar pada ikon bottom bar tidak aktif (sampled dari `Navigasi.jpeg`) |
| `IconActiveFill` | `#F4A118` | — | Isian kuning-amber hangat pada ikon bottom bar aktif (gradien halus `#FFC24F` → `#DD8000`) |
| `Divider` | `#ECECEC` | — | Garis pemisah halus antar baris transaksi / form |
| `Income` | `#1E9E5A` | `#1E9E5A` | Nominal pemasukan (`+Rp...`), status sukses |
| `IncomeContainer` | `#E8F7EE` | — | Latar lembut ikon/chip pemasukan |
| `Expense` | `#D93025` | `#D93025` | Nominal pengeluaran (`-Rp...`), pesan error, validasi PIN salah |
| `ExpenseContainer` | `#FDECEC` | — | Latar lembut ikon/chip pengeluaran & banner error |
| `CardDark` | `#1E1D1B` | — | Tema `dark` opsional untuk `VirtualCard` (`ARSITEKTUR.md` §3.4) |

### 2.1 Spesifikasi Header Amber Glow (Temuan Penting dari Piksel)
Sampling kisi 2D (`y = 0..250`, `x = 0..716`) pada `Dompet.jpeg`, `Transaksi.jpeg`, dan `Kartu.jpeg` menunjukkan bahwa gradien header **identik 100% di ketiga layar**, dan bentuknya adalah **radial glow dari pojok kanan-atas** (bukan gradien vertikal rata):
- Sudut kiri-atas (`x=0, y=2`): `#F9F2E8` → memudar ke `#F9F9F9` di `y ≈ 95 px` (`~52 dp`).
- Tengah-atas (`x=360, y=2`): `#FCDF83` → `#FBDD95` (`y=60`) → `#FCE1B1` (`y=100`) → `#F9F9F7` (`y=200`).
- Sudut kanan-atas (`x=716, y=2`): `#FD980A` → `#FDAF4B` (`y=60`) → `#FBBF76` (`y=100`) → `#F9D7B2` (`y=150`) → `#F8EEE4` (`y=200`) → `#F9F9F9` (`y=235`).
- **Implementasi Compose**: `Box` latar belakang tinggi `~130–140 dp` (termasuk `statusBarsPadding()`) menggunakan `Brush.radialGradient` dengan pusat di `Offset(width * 1.05f, -height * 0.15f)` dan radius `width * 1.05f`, stops:
  - `0.00f` → `Color(0xFFFD980A)`
  - `0.35f` → `Color(0xFFFCD989)`
  - `0.68f` → `Color(0xFFFAEBD5)`
  - `1.00f` → `Color(0x00F9F9F9)` (transparan di atas `#F9F9F9`).
- `enableEdgeToEdge()` dengan ikon status bar gelap (`isAppearanceLightStatusBars = true`), sehingga gradien menembus mulus ke belakang status bar.

---

## 3. Tipografi & Pemilihan Font Gratis

### 3.1 Perbandingan Kandidat Font Gratis (Uji IoU Piksel + Inspeksi Anatomi)
Kami menguji 9 font open-source (Google Fonts, lisensi SIL OFL) terhadap 9 sampel teks aktual dari `Dompet.jpeg`, `Transaksi.jpeg`, dan `Kartu.jpeg` menggunakan pencocokan bentuk piksel (IoU) dan inspeksi visual berdampingan (`Kantong`, `Transaksi`, `Kartu`, `Aset Saya`, `Rp3.000`, `Kantong Utama`, `Hubungkan GoPay`, `Internet & TV`):

| Font (OFL) | Skor IoU Judul (`Kantong` / `Kartu`) | Skor IoU Angka (`Rp3.000`) | Skor IoU Body (`Kantong Utama`) | Kecocokan Anatomi Huruf |
|---|---|---|---|---|
| **Plus Jakarta Sans** *(Terpilih)* | **0.845** / 0.808 | 0.626 | 0.571–0.752 | `a` double-storey, `g` single-storey terbuka, **puncak `t` datar horizontal** (sama persis dengan screenshot), diagonal `K` & `R` tegas, tinggi x-height geometris, sudah terdaftar resmi di `ARSITEKTUR.md` (§2, §6, §7 PDF). |
| Figtree | 0.794 / 0.806 | 0.792 | **0.759–0.797** | Sangat mirip di ukuran body/medium, puncak `t` datar, namun sedikit lebih sempit pada display tebal (`widthRatio 0.95`). |
| DM Sans | 0.709 / **0.829** | **0.845** | 0.559–0.770 | Angka `0` bulat paling mirip, namun puncak `t` miring (berbeda dari screenshot) dan `a` sedikit lebih melengkung. |
| Onest | 0.715 / 0.728 | 0.629 | 0.594–0.672 | Bagus pada `Transaksi` (0.847), tetapi proporsi karakter lebih lebar pada subjudul. |
| Manrope | 0.704 / 0.781 | 0.558 | 0.538–0.721 | Sudut huruf sedikit lebih kotak/teknikal dibanding nuansa ramah pada screenshot. |

### 3.2 Keputusan Font: **Plus Jakarta Sans**
Dipilih **Plus Jakarta Sans** (Google Fonts, gratis komersial / SIL OFL 1.1) karena:
1. **Kemiripan anatomi display tertinggi** (`0.845 IoU` pada judul `Kantong` bobot `800`, puncak `t` datar, `a` double-storey, `g` single-storey, siluet ramah-modern yang identik dengan nuansa aplikasi finansial pada referensi).
2. **Keterbacaan angka & teks Indonesia unggul** hingga `fontScale = 1.3×`, mendukung `fontFeatureSettings = "tnum"` untuk angka saldo yang rapi saat animasi menghitung naik.
3. **100% selaras dengan `ARSITEKTUR.md`**: nama file di `res/font/` dan pemakaian `ResourcesCompat.getFont` pada `ReportPdfBuilder.kt` tetap konsisten tanpa konflik.
4. **Penambahan bobot `ExtraBold (800)`**: pengukuran piksel membuktikan judul halaman (`Dompet`, `Transaksi`, `Kartu`) menggunakan bobot ~800; oleh karena itu `res/font/` akan memuat 5 berkas:
   - `plus_jakarta_sans_regular.ttf` (400)
   - `plus_jakarta_sans_medium.ttf` (500)
   - `plus_jakarta_sans_semibold.ttf` (600)
   - `plus_jakarta_sans_bold.ttf` (700)
   - `plus_jakarta_sans_extrabold.ttf` (800)

### 3.3 Skala Tipografi (`Type.kt`)
Konversi `sp` dihitung dari tinggi piksel aktual huruf kapital/tinggi-x pada screenshot (`720×1600`):

| Token / Peran | Contoh di Referensi | Tinggi Ink (px) | `@392dp` (sp) | `@360dp` (sp) | Bobot | Line Height | Letter Spacing | Warna |
|---|---|---|---|---|---|---|---|---|
| `screenTitle` (`displaySmall`) | `Dompet`, `Transaksi`, `Kartu` | 45–55 px | **32 sp** | 30 sp | ExtraBold (800) | 38 sp | -0.5 sp | `#000000` |
| `heroBalance` | `Rp12.665.045,00` (Beranda) | 38 px | **26 sp** | 24 sp | ExtraBold (800) | 32 sp | -0.3 sp | `#1A1200` |
| `sectionTitle` (`titleMedium`) | `Transfer & Bayar`, `Kartu Dompetku` | 28–30 px | **17 sp** | 16 sp | Bold (700) | 22 sp | -0.2 sp | `#151515` |
| `cardHeader` (`titleSmall`) | `Aset Saya`, `Rp3.000`, `Muhammad…` | 28–29 px | **16 sp** | 15 sp | Bold (700) | 21 sp | 0 sp | `#151515` |
| `pocketTitle` | `Dompet Utama`, `GoPay` | 27 px | **15 sp** | 14.5 sp | SemiBold (600) | 20 sp | 0 sp | `#5E5E5E` |
| `actionLink` | `Lihat Semua`, `Panduan` | 21 px | **14.5 sp** | 14 sp | Bold (700) | 18 sp | 0 sp | `#151515` / `#231302` |
| `inputBody` (`bodyLarge`) | `Cari Dompet`, `Semua`, `Kantong saya` | 19–27 px | **14.5 sp** | 14 sp | Medium (500) / Bold (700 aktif) | 20 sp | 0 sp | `#727272` / `#000000` |
| `pocketBalance` | `Rp3.000`, `Hubungkan GoPay` | 23 px | **13.5 sp** | 12.5 sp | Bold (700) | 18 sp | 0 sp | `#000000` |
| `pillLabel` | `Tagih Uang`, `Scan QRIS`, banner | 22–24 px | **13 sp** | 12.5 sp | Bold (700) | 17 sp | 0 sp | `#151515` / `#FFFFFF` |
| `navLabelActive` | Label tab aktif bottom bar | 17–21 px | **12.5 sp** | 11.5 sp | SemiBold (600) | 15 sp | 0 sp | `#151515` |
| `pocketSubtitle` (`bodySmall`) | Sub-label dompet, `1697` | 19 px | **11.5 sp** | 10.5 sp | Regular (400) | 15 sp | 0 sp | `#151515` / `#616161` |
| `tileLabel` (`labelSmall`) | `Transfer Antar Dompet`, `PLN`, `Internet & TV` | 14 px (cap) | **11 sp** | 10 sp | Bold (700) | 14 sp | -0.1 sp | `#1A1A1A` |
| `navLabelInactive` | Label tab tidak aktif bottom bar | 14–16 px | **10.5 sp** | 9.5 sp | Medium (500) | 13 sp | 0 sp | `#282828` |
| `badgeMicro` | Badge `"Segera hadir"` pada tile | — | **8.5 sp** | 8 sp | SemiBold (600) | 10 sp | 0 sp | `#8A5600` |

---

## 4. Radius Sudut, Bayangan, & Jarak Standar (`Shape.kt`)

### 4.1 Radius Sudut (Hasil Scan Kurva Pojok Piksel)
> **Catatan Kalibrasi**: `ARSITEKTUR.md` §6 memperkirakan radius kartu `±24 dp`. Pengukuran langsung pada piksel pojok screenshot membuktikan radius aktual lebih tegas dan modern (`10–14 dp`), kecuali tombol pil yang berbentuk kapsul penuh (`50%`).

| Komponen | Radius Piksel | `@392dp` | `@360dp` | Token (`Shape.kt`) |
|---|---|---|---|---|
| Kolom Pencarian (`Cari Dompet`) | 15 px | `8 dp` | `8 dp` | `RoundedCornerShape(10.dp)` |
| Kartu Aset Saya (`Dompet`) | 17 px | `10 dp` | `9 dp` | `RoundedCornerShape(12.dp)` |
| Kartu Grid Dompet (`PocketTile`) | 18 px | `10 dp` | `9 dp` | `RoundedCornerShape(12.dp)` |
| Tile Grid Transaksi (`FeatureTile`) | 18 px | `10 dp` | `9 dp` | `RoundedCornerShape(10.dp)` |
| Banner Promosi Ungu (`Dompet`) | 16–18 px | `10 dp` | `9 dp` | `RoundedCornerShape(12.dp)` |
| Kartu Ringkasan Kartu (`Transaksi`) | 25 px | `14 dp` | `13 dp` | `RoundedCornerShape(14.dp)` |
| Kartu Virtual Vertikal (`VirtualCard`) | 20 px | `11 dp` | `10 dp` | `RoundedCornerShape(12.dp)` |
| Hero Card & Kartu Seksi (`Beranda`) | ~28 px | `16 dp` | `14 dp` | `RoundedCornerShape(16.dp)` |
| Chip Filter, Pil Panduan, Tagih/QRIS, Inner Pill, PrimaryButton | 50% tinggi | `CircleShape` | `CircleShape` | `CircleShape` |

### 4.2 Profil Bayangan (Hasil Scan Luminans Piksel)
Profil luminans di bawah kartu pada `Dompet.jpeg` dan `Transaksi.jpeg` memperlihatkan bayangan sangat lembut dan menyebar (bukan abu-abu gelap/pekat):
- **Kartu Mengambang (`Aset Saya`, `PocketTile`, `FeatureTile`, Pil `Tagih Uang`/`Scan QRIS`)**:
  - Luminans latar `249` turun paling gelap ke `222–234` (alpha efektif `~0.07–0.11`), menyebar `18–26 px` (`10–14 dp`) ke bawah dan `8–12 px` (`5–7 dp`) ke samping, offset vertikal `+2 dp`.
  - Spesifikasi Compose: `Modifier.shadow(elevation = 8.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.14f))` (atau `softCardShadow` custom via `drawBehind` blur ringan agar hasil di API 26–37 konsisten tanpa garis keras).
- **Kartu Datar/Halus (`Kartu Dompetku` di Transaksi, `VirtualCard` di Kartu)**:
  - Luminans hampir rata (`249 → 245`), dipisahkan terutama oleh kontras permukaan `#FFFFFF` / `#F7F0E6` di atas `#F9F9F9` + border tipis `1.dp` (`#ECE6DC`) pada `VirtualCard`.
  - Spesifikasi Compose: `elevation = 2.dp`, `spotColor = Color.Black.copy(alpha = 0.06f)`.

### 4.3 Grid Spasi Utama
| Elemen Spasi | Piksel (`720×1600`) | `@392dp` | `@360dp` |
|---|---|---|---|
| Margin horizontal layar (`screenPaddingH`) | `31 px` | `16–17 dp` | `16 dp` |
| Gap horizontal grid Dompet (2 kolom) | `32 px` | `17 dp` | `16 dp` |
| Gap vertikal grid Dompet | `38 px` | `20 dp` | `19 dp` |
| Gap horizontal & vertikal grid Transaksi (4×2) | `18 px` | `10 dp` | `9 dp` |
| Gap horizontal pil Tagih Uang & Scan QRIS | `17 px` | `10 dp` | `9 dp` |
| Jarak header judul ke elemen pertama | `36–46 px` | `20–24 dp` | `18–22 dp` |
| Jarak antar seksi (`sectionGap`) | `44–50 px` | `24–26 dp` | `22–24 dp` |

---

## 5. Pengukuran Detail 4 Layar Referensi & Bottom Bar

### 5.1 `AppBottomBar` (Sumber: `Dompet.jpeg`, `Transaksi.jpeg`, `Kartu.jpeg`, `Navigasi.jpeg`)
- **Urutan 5 Tab (tetap)**: `Beranda` · `Dompet` · `Transaksi` · `Kartu` · `Profile`.
- **Dimensi**:
  - Tinggi konten bar: `120–122 px` (`65 dp @392` / `61 dp @360`) + `navigationBarsPadding()` (area gesture bar sistem `29 px` = `16 dp`).
  - Latar: `#F9F9F9` murni (menyatu dengan latar layar, tanpa garis pemisah tebal dan **tanpa indikator pil Material3**).
  - Pembagian: `Row(Modifier.fillMaxWidth())` dengan 5 item `Modifier.weight(1f)`.
- **Geometri Ikon & Label**:
  - Ikon vektor custom (`28–30 dp` tinggi kotak bounding, outline hitam `1.8–2.0 dp`):
    - Tidak aktif: isian datar abu-abu `#C9C9C9`, outline `#000000`, label `10.5 sp` Medium `#282828`, jarak ikon–label `~5 dp`.
    - Aktif: isian amber `#F4A118` (dengan aksen highlight `#FFC24F`), outline `#000000`, **label lebih besar & tegas** (`12.5 sp` SemiBold `#151515`), sedikit terangkat (`2 dp`) seperti terlihat jelas pada tab `Beranda` di `Navigasi.jpeg` dan `Kantong` di `Dompet.jpeg`.

### 5.2 Layar Dompet (`PocketsScreen` ← `Dompet.jpeg`)
| Elemen | Bbox Piksel (`720×1600`) | Ukuran (`px`) | `@392dp` | `@360dp` | Catatan Pemetaan Dompetku |
|---|---|---|---|---|---|
| Header Title `"Dompet"` | `x=33..265, y=118..172` | `h=55` | `32 sp` | `30 sp` | Rata kiri di atas gradien amber |
| Header Action `•••` | `x=537..580, y=137..147` | `w=44` | `24 dp` | `22 dp` | Touch target `44.dp`, menu aksi dompet |
| Header Action Dokumen | `x=622..670, y=121..166` | `49×46` | `26 dp` | `24 dp` | Membuka `reports` (`ARSITEKTUR.md` §5) |
| Kolom Cari `"Cari Dompet"` | `x=30..689, y=208..284` | `660×77` | `h=42 dp` | `h=39 dp` | `#EFEFEF`, `r=10dp`, ikon kaca pembesar `18dp` |
| Baris Filter Chip + `+` | `y=317..382` | `h=66` | `h=36 dp` | `h=33 dp` | Chip: `Semua` (pil `#EFEFEF`), `Dompet saya`, `Provider`; kanan sticky `+` (`14dp` glyph dalam `36dp` target) |
| Kartu `"Aset Saya"` | `x=27..692, y=421..533` | `666×113` | `h=62 dp` | `h=57 dp` | Putih, `r=12dp`, shadow lembut; `i` lingkaran `#FDAE27` (`21dp`); kanan saldo + ikon mata tercoret beraksen amber (`22dp`) |
| Grid 2 Kolom `PocketTile` | kiri `x=30..342`, kanan `x=377..689`, `y=589..867` | `313×279` | `minH=152 dp` | `minH=140 dp` | `Dompet Utama`: latar `#F7F7ED`; lainnya & saran `"Hubungkan GoPay"`: latar `#FFFFFF`. Padding dalam `14–16 dp`. |
| Ikon dalam `PocketTile` | `x=72..155, y=621..714` / lingkaran `113×112` | `~94–113` | `52–60 dp` | `48–56 dp` | Rata kiri atas; jarak ke nama dompet `14–16 dp` |
| Banner Promo Bawah | `x=31..688, y=1324..1432` | `658×109` | `h=60 dp` | `h=55 dp` | Melayang di atas bottom bar (`marginBottom 8dp`), latar `#A605AD`, `r=12dp`, teks Dompetku 2 baris putih + tombol pil `#FDAF27` (`h=34dp`) `"Selengkapnya"` |

### 5.3 Layar Transaksi (`TransactionsScreen` ← `Transaksi.jpeg`)
| Elemen | Bbox Piksel (`720×1600`) | Ukuran (`px`) | `@392dp` | `@360dp` | Catatan Pemetaan Dompetku |
|---|---|---|---|---|---|
| Header Title `"Transaksi"` | `x=30..293, y=116..161` | `h=46` | `32 sp` | `30 sp` | Kanan: ikon dokumen (`26dp`) menuju `transactions/history` |
| Subjudul `"Transfer & Bayar"` | `x=31..263, y=224..251` | `h=28` | `17 sp` | `16 sp` | Margin atas `~24 dp`, bawah `14 dp` |
| Grid 4×2 `FeatureTile` | `w=151, h=153`, gap `18 px` | `151×153` | `minH=84 dp` | `minH=77 dp` | Putih, `r=10dp`, shadow lembut. Ikon `28–30 dp` rata kiri-atas, label 1–2 baris rata kiri-bawah. Baris 1 aktif (`Transfer Antar Dompet`, `Catat Pemasukan`, `Catat Pengeluaran`, `Laporan`); Baris 2 bertanda `"Segera hadir"` (`Topup Pulsa & Data`, `PLN`, `Internet & TV`, `Fitur Lainnya`). |
| 2 Tombol Pil Besar | `x=31..351` & `x=368..688`, `y=656..787` | `321×132` | `h=72 dp` | `h=66 dp` | `CircleShape`, putih, shadow lembut. Ikon `34–38 dp` di kiri + teks `"Tagih Uang"` / `"Scan QRIS"` + sub-badge kecil `"Segera hadir"` |
| Header `"Kartu Dompetku"` + `"Lihat Semua"` | `y=840..875` | `h=30` | `17 sp` / `14.5 sp` | `16 sp` / `14 sp` | `"Lihat Semua"` memiliki garis bawah tebal `2.dp` berwarna `#FDAE27` (`y=873..875`, jarak `4dp` di bawah teks) |
| Kartu Ringkasan Kartu | `x=31..688, y=919..1333` | `658×415` | `minH=216 dp` | `minH=200 dp` | Putih, `r=14dp`, padding dalam `16 dp`. Kiri atas: mini-card `#F7F0E6` (`70×85 dp`, `r=8dp`); kanan: nama pemilik + lingkaran badge Dompetku (`32dp`) + `•••• 1697`; bawah: pil `#EFEFEF` (`h=50 dp`, `CircleShape`) berisi ikon dompet + nama dompet + saldo + ikon mata |

### 5.4 Layar Kartu (`CardsScreen` ← `Kartu.jpeg`)
| Elemen | Bbox Piksel (`720×1600`) | Ukuran (`px`) | `@392dp` | `@360dp` | Catatan Pemetaan Dompetku |
|---|---|---|---|---|---|
| Header Title `"Kartu"` | `x=33..180, y=118..161` | `h=44` | `32 sp` | `30 sp` | Rata kiri di atas gradien amber |
| Pil `"Panduan"` | `x=333..530, y=115..169` | `198×55` | `h=30 dp` | `h=28 dp` | `#FDAE27`, `CircleShape`, padding horizontal `16 dp`, teks `#231302` Bold (`14sp`) |
| Tombol `?` | `x=548..590, y=121..163` | `43×43` | `24 dp` | `22 dp` | Lingkaran `#FDAE27` (dalam touch target `40 dp`), membuka bottom sheet bantuan |
| Tombol `+` | `x=629..663, y=125..159` | `35×35` | `20 dp` | `18 dp` | Stroke `#000000` (touch target `40 dp`), membuka `cards/add` |
| Nama Pemilik (atas kartu) | `x=189..467, y=405..429` | `h=25` | `14 sp` | `13.5 sp` | Sejajar tepi kiri kartu, `#979797` Medium, jarak ke kartu `18–20 dp` |
| Kartu Vertikal (`VirtualCard`) | `x=172..554, y=467..1075` | `383×609` | `208×332 dp` | `192×305 dp` | Rasio `1 : 1.59`, `r=12dp`, latar `#F7F0E6`, border `1dp #ECE6DC`. Kiri: wordmark vertikal `"Dompetku"` `#FFAA00`; kanan-tengah: nama pemilik 2 baris (`11sp` ExtraBold `#1A1712`); kanan-bawah: `"DOMPETKU"` / `"Virtual"` `#8C8C8C` (tanpa logo Visa/Jago). |
| Baris Dompet Terkait (bawah) | `x=181..445, y=1104..1133` | `h=30` | `14 sp` | `13.5 sp` | Jarak `16 dp` di bawah kartu, rata kiri kartu: ikon tautan (`16dp`) + nama dompet (`#979797`, ellipsis) + saldo tebal (`#000000`, `HideBalanceText`) |

### 5.5 Layar Beranda (`HomeScreen` ← Susunan `Beranda.jpeg`, Warna/Gaya `Dompet`/`Transaksi`/`Kartu`)
Semua koordinat di bawah adalah skala proporsional `Beranda.jpeg` ke basis `720×1600`:
1. **Header Bar** (`y=108..168`, `h≈44–48 dp`): di atas latar **amber glow pojok kanan-atas** (bukan ungu). Kiri: logo vektor custom Dompetku (`28 dp`) + teks `"Dompetku"` (`22 sp` ExtraBold `#000000`). Kanan: avatar inisial bulat (`36 dp`, latar `#FFF0D1`, teks `#151515` Bold) + chevron kecil → menuju `profile`.
2. **Kartu Saldo + 5 Aksi Cepat** (kartu gabungan putih `r=16dp`, shadow lembut, margin horizontal `16 dp`):
   - **Bagian Atas (`BalanceHeroCard`, `h≈148–154 dp`, `r=16dp`)**: gradien **amber-emas hangat** (`#FFB72B` → `#F28C00`), watermark geometris Dompetku transparan di kanan (`Color.White.copy(alpha = 0.14f)`). Isi (teks `#1A1200` kontras tinggi AAA):
     - Baris 1: `"Saldo Total"` (`13sp` Medium) + ikon mata sembunyikan saldo.
     - Baris 2: Nominal besar `Rp12.665.045` (`26sp` ExtraBold, `tnum`, animasi hitung naik).
     - Baris 3: Pil translucent `"Dompet Utama ›"` (`Color.White.copy(alpha = 0.42f)`, `CircleShape`).
     - Pemisah tipis + baris bawah `"Lihat Semua Dompet ›"` (klik menuju tab `Dompet`).
   - **Bagian Bawah (5 Aksi Cepat, `paddingV=16dp`)**: 5 kolom `weight(1f)` — `Transfer`, `Dompet`, `Catat`, `Laporan`, `Lainnya`. Masing-masing kotak ikon `48×48 dp` (`r=14dp`, tint pastel hangat serasi: `#FFF3D6`, `#F7F0E6`, `#E8F7EE`, `#F5E6F7`, `#EFEFEF`) berisi ikon vektor custom garis hitam + label `11.5 sp` SemiBold.
3. **Banner Informasi Dompetku** (`h≈104 dp`, `r=14dp`, latar `#F7F0E6`, margin atas `14 dp`): kiri judul `"Atur Semua Dompetmu"` (`14.5sp` Bold) + deskripsi singkat + tautan `"Kelola Dompet ›"` (`#C77400` Bold); kanan ilustrasi vektor flat-stroke dompet & koin emas asli buatan sendiri.
4. **Kartu Shortcut 4×2** (putih `r=14dp`, shadow lembut, padding `16 dp`): header `"Shortcut"` + `"Lihat Semua"`; 2 baris × 4 kolom (kotak ikon `44×44 dp`, `r=12dp` + label `11 sp` Medium):
   - Aktif MVP: `Catat Masuk`, `Catat Keluar`, `Hubungkan`, `Laporan`.
   - Bertanda `"Segera hadir"`: `Tagihan`, `Pulsa & Data`, `QRIS`, `Target`.
5. **Kartu Aktivitas Terbaru** (putih `r=14dp`, shadow lembut, padding `16 dp`): header `"Aktivitas Terbaru"` + `"Lihat Semua"` (garis bawah `#FDAE27` menuju `transactions/history`), menampilkan hingga **5 `TransactionRow`** terbaru (lingkaran ikon `38 dp`, judul/kategori + sub-dompet, kanan nominal berwarna `Income`/`Expense` + waktu relatif `"Hari ini, 10:34"`).

---

## 6. Panduan Gaya Ikon Vektor Custom

Seluruh ikon di `res/drawable/` dibuat sebagai **Android VectorDrawable XML** (atau Compose `ImageVector`), **bukan** ikon Material default mentah dan **tidak menyalin** aset Jago maupun Visa:
- **Gaya garis**: `strokeColor = #000000`, `strokeWidth = 1.8–2.0 dp` (pada viewport `24×24` atau `32×32`), `strokeLineCap = round`, `strokeLineJoin = round`.
- **Gaya isian**: warna datar (*flat fill*) dengan blok highlight/aksen terbatas: kuning amber `#FDAE27` / `#FFCE38` sebagai warna dominan, ditemani aksen sekunder ungu-magenta `#A605AD`, hijau `#1E9E5A`, biru-teal `#01AED5`, dan abu-abu `#C9C9C9` (khusus state tidak aktif bottom bar).
- **Logo Provider (`ProvidersCatalog`)**: badge vektor bulat bersih dengan warna khas provider (`colorHex`) + monogram/ikon dompet-bank generik yang tajam di segala DPI (tidak memakai logo berhak cipta mentah beresolusi rendah).

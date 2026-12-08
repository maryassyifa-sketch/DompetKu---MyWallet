# USULAN_UI — Dompetku (Layar Non-Referensi & Rancangan Animasi)

Dokumen ini merancang pengalaman antarmuka untuk semua layar yang tidak memiliki screenshot referensi serta blueprint animasi Jetpack Compose bawaan. Seluruh usulan **menjaga 100% tampilan diam 4 layar referensi (`Beranda`, `Dompet`, `Transaksi`, `Kartu`) agar tidak berubah**, sekaligus menghadirkan bahasa desain yang kohesif, hangat, dan setara produk finansial profesional.

---

## 1. Bahasa Desain Bersama untuk Layar Non-Referensi

Semua layar berikut mewarisi fondasi dari `DESIGN_SPEC.md`:
- Latar `#F9F9F9` dengan **gradien radial amber pojok kanan-atas** (`#FD980A` → `#FCD989` → transparan) pada layar utama/auth.
- Kartu putih `#FFFFFF` (`r=12–16 dp`) dengan bayangan lembut (`elevation 6–8 dp`, alpha rendah), atau kartu krem hangat `#F7F0E6` untuk sorotan.
- Tombol utama (`PrimaryButton`): pil penuh (`CircleShape`, `height = 52.dp`), latar `#FDAE27`, teks `#231302` Bold (`15 sp`), status disabled `#EFEFEF` / `#9E9E9E`.
- Input modern: latar `#EFEFEF` (`r=12 dp`, `height = 52.dp`), border `1.5.dp #FDAE27` saat fokus, `1.5.dp #D93025` saat error — bersih dan mudah dibaca hingga `fontScale = 1.3×`.
- Setiap layar menyediakan **3 state wajib**: Memuat (shimmer lembut `#EFEFEF`→`#F8F8F8`), Kosong (`EmptyState` dengan ilustrasi vektor flat-stroke + CTA), dan Error (kartu/banner merah lembut `#FDECEC` + tombol `"Coba Lagi"`).

---

## 2. Rancangan Layar Tanpa Referensi

### 2.1 Login (`LoginScreen` — route `login`)
- **Nuansa**: Ringan, tepercaya, tidak penuh teks.
- **Susunan**:
  1. **Header Amber Glow**: logo vektor custom Dompetku (kotak `56 dp` `#FFF0D1` berbingkai hitam tipis + ikon dompet koin emas) + judul `"Selamat datang di Dompetku"` (`26 sp` ExtraBold) + subjudul 1 baris `"Catat semua dompet dan transaksi di satu tempat."` (`14 sp` `#5E5E5E`).
  2. **Kartu Masuk Nomor HP** (putih `r=16 dp`, padding `20 dp`, shadow lembut):
     - Label `"Nomor HP"`.
     - Input terpadu: pil prefiks bendera/kode `+62` (`#EFEFEF`, Bold) + field nomor yang otomatis memformat `812-3456-7890` saat diketik (`PhoneUtils`), keyboard numerik.
     - Validasi inline real-time (minimal 9 digit setelah `+62`).
     - `PrimaryButton` full-width: `"Masuk dengan OTP SMS"` (dengan indikator loading linear/circular halus di dalam tombol saat mengirim OTP).
  3. **Pemisah `"atau"`** (garis tipis `#ECECEC` kiri-kanan).
  4. **Tombol Google**: pil putih berbingkai tipis (`1.dp #E2E2E2`, `height = 52.dp`), ikon huruf `G` vektor berwarna + `"Lanjutkan dengan Google"` (`15 sp` SemiBold `#151515`).
  5. **Catatan Keamanan Bawah**: ikon gembok flat-stroke kecil + `"Dilindungi PIN 6 digit yang terenkripsi di perangkatmu."` (`12 sp` `#8C8C8C`).

### 2.2 Verifikasi OTP (`OtpScreen` — route `login/otp`)
- **Susunan**:
  1. Top bar bersih dengan tombol kembali (`←` dalam lingkaran putih `40 dp`).
  2. Judul `"Masukkan Kode OTP"` (`26 sp` ExtraBold) + subjudul `"Kode 6 digit dikirim ke +62 812-••••-7890"` + tautan kecil `"Ubah nomor"`.
  3. **6 Kotak Digit OTP**: baris 6 kotak sejajar (`Modifier.weight(1f)`, `aspectRatio(0.9f)`, `r=12 dp`). Kotak kosong `#EFEFEF`, kotak aktif `#FFFFFF` + border `2.dp #FDAE27` + kursor berkedip halus, kotak terisi menampilkan angka `22 sp` ExtraBold. Mendukung paste 6 digit sekaligus dan auto-verifikasi begitu digit ke-6 masuk.
  4. **Timer Kirim Ulang**: pil status kecil `"Kirim ulang dalam 00:45"` (`#8C8C8C`), berubah menjadi tombol teks bergaris bawah `#FDAE27` `"Kirim Ulang Kode"` ketika timer mencapai 0.
  5. **Banner Error**: muncul halus di bawah kotak OTP jika kode salah atau kedaluwarsa, disertai animasi getar pada 6 kotak.

### 2.3 Buat PIN, Masuk PIN, & Ganti PIN (`CreatePinScreen`, `EnterPinScreen`, `ChangePinScreen`)
- **Susunan**:
  1. Latar `#F9F9F9` dengan gradien amber lembut di pojok kanan-atas.
  2. **Header Keamanan**:
     - Pada `CreatePinScreen` / `ChangePinScreen`: indikator langkah pil (`Langkah 1 dari 2` / `Langkah 2 dari 2` — atau 3 langkah pada ganti PIN: PIN Lama → PIN Baru → Konfirmasi).
     - Ikon perisai/gembok flat-stroke (`40 dp`, aksen `#FDAE27`).
     - Judul (`22 sp` ExtraBold): `"Buat PIN Keamanan"` / `"Konfirmasi PIN"` / `"Masukkan PIN Dompetku"`.
     - Subjudul dinamis: pada `EnterPinScreen`, menampilkan sisa percobaan jika salah (`"PIN salah. Sisa 2 percobaan lagi."`) atau **kartu hitung mundur 30 detik** setelah 3× salah (dengan progress bar amber tipis, keypad dinonaktifkan sementara). Pada kesalahan ke-4 tampil peringatan tegas bahwa kesalahan ke-5 akan mengeluarkan sesi.
  3. **6 Titik Indikator PIN**: 6 lingkaran `14 dp`, jarak `16 dp`. Kosong: outline `1.5 dp #C9C9C9`; terisi: solid `#FDAE27` dengan border tipis `#151515` (gaya senada ikon referensi); salah: berubah merah `#D93025` dan bergetar horizontal.
  4. **`PinPad` Custom (3×4)**:
     - Menempati bagian bawah layar secara proporsional (responsif di tinggi layar kecil maupun besar).
     - Angka `0–9` ukuran `26 sp` SemiBold `#151515`, area sentuh besar (`min 60×56 dp`), ripple lingkaran hangat `#FFF3D6`.
     - Sudut kiri bawah: pada `EnterPinScreen` tombol teks `"Lupa PIN?"` (membuka dialog konfirmasi bahwa lupa PIN mengharuskan keluar & masuk ulang dengan OTP/Google); pada `CreatePinScreen` kosong.
     - Sudut kanan bawah: tombol hapus (ikon backspace flat-stroke).

### 2.4 Catat Pemasukan / Pengeluaran (`AddTransactionScreen` — `transactions/add/{type}`)
- **Prinsip**: Cepat dicatat dalam < 5 detik, minim pindah halaman.
- **Susunan**:
  1. Top bar + **Segmented Switch Pil** di atas (`Pengeluaran` | `Pemasukan`) dengan indikator geser lembut; warna aksen angka berubah semantik (`#D93025` untuk pengeluaran, `#1E9E5A` untuk pemasukan).
  2. **Hero Input Nominal**:
     - Kartu putih `r=16 dp` berisi prefix `"Rp"` (`20 sp` Bold `#8C8C8C`) dan angka besar (`34 sp` ExtraBold, `tnum`, format pemisah ribuan otomatis saat diketik).
     - **Chip Nominal Cepat** (scrollable horizontal): `+10rb`, `+25rb`, `+50rb`, `+100rb`, `+500rb` (`#EFEFEF`, `CircleShape`) untuk mempercepat input satu jempol.
  3. **Pemilih Dompet**: kartu putih `r=14 dp` menampilkan ikon dompet terpilih, nama, dan saldo saat ini (`Rp3.000`). Tap membuka Modal Bottom Sheet daftar dompet aktif. Di bawahnya tampil **pratinjau saldo akhir** (`"Saldo setelah transaksi: Rp..."`) — langsung berubah merah jika pengeluaran melebihi saldo!
  4. **Grid Kategori**: judul `"Kategori"`, grid chip 4 kolom (atau `FlowRow` responsif) dari `Categories.kt` dengan ikon vektor flat-stroke kecil (`24 dp`). Kategori aktif berlatar `#FFF3D6` dengan border `1.5 dp #FDAE27`.
  5. **Detail Tambahan** (kartu putih `r=14 dp`):
     - Baris Tanggal & Waktu (default `"Hari ini, HH:mm"`, tap membuka DatePicker + TimePicker Material3 bertema Dompetku).
     - Field Catatan opsional (`max 100 karakter` dengan penghitung `0/100`).
  6. **Tombol Simpan Sticky di Bawah**: `PrimaryButton` `"Simpan Pengeluaran"` / `"Simpan Pemasukan"` (aktif hanya jika nominal > 0, dompet dipilih, dan saldo mencukupi).

### 2.5 Transfer Antar Dompet (`TransferScreen` — `transactions/transfer`)
- **Susunan**:
  1. Top bar `"Transfer Antar Dompet"`.
  2. **Kartu Pasangan Dompet (Dari → Ke)** dengan **Tombol Tukar (`⇅`)** mengambang di garis tengah:
     - Bagian atas: `"Dari Dompet"` (ikon + nama + saldo tersedia).
     - Di pertemuan tengah: tombol bulat `40 dp` `#FDAE27` berikon panah tukar hitam — satu ketuk langsung menukar dompet asal dan tujuan (disertai animasi rotasi 180°).
     - Bagian bawah: `"Ke Dompet"` (ikon + nama + saldo saat ini). Dompet yang sama otomatis dicegah dengan pesan halus.
  3. **Kartu Nominal Transfer**: sama dengan Hero Input Nominal + tombol kecil `"Semua Saldo"` untuk memindahkan seluruh isi dompet asal dengan 1 ketuk.
  4. **Pratinjau Dampak Saldo**: kartu krem tipis `#F7F0E6` menampilkan 2 baris ringkas: saldo asal sesudah transfer & saldo tujuan sesudah transfer (membantu pengguna yakin sebelum menekan Transfer).
  5. Field catatan opsional + tombol sticky `"Transfer Sekarang"`.

### 2.6 Detail Dompet, Form Dompet, Hubungkan Provider, & Riwayat Transaksi
- **`PocketDetailScreen` (`pockets/{id}`)**:
  - Kartu hero krem/putih: ikon besar `56 dp`, nama dompet, label akun (`•••• 1234`), badge kecil `"Manual"` (`#EFEFEF`), nominal saldo besar dengan `HideBalanceText`.
  - 3 tombol aksi cepat sejajar (pil putih berbayangan): `Pemasukan`, `Pengeluaran`, `Transfer`.
  - Daftar transaksi khusus dompet tersebut dikelompokkan per tanggal (`Hari ini`, `Kemarin`, dst.), plus menu titik tiga di kanan atas (`Ubah Dompet`, `Arsipkan Dompet` dengan dialog konfirmasi — dinonaktifkan untuk Dompet Utama).
- **`LinkProviderScreen` (`pockets/link`)**:
  - Pencarian `"Cari e-wallet atau bank"` + filter tab `Semua` / `E-Wallet` / `Bank`.
  - Grid 2 kolom kartu provider dari `ProvidersCatalog` (GoPay, DANA, OVO, ShopeePay, LinkAja, Jago, BCA, BRI, BNI, Mandiri, BSI, SeaBank, blu) — provider yang sudah dihubungkan menampilkan tag kecil `"Terhubung"` (namun tetap bisa ditambah akun kedua).
  - Mengetuk provider membuka form (atau halaman `PocketFormScreen` pre-filled) untuk mengisi Nama Akun, Nomor Tersamar (opsional, mis. `•••• 8821`), dan Saldo Awal, dengan catatan transparan: `"Mode manual: saldo diperbarui dari transaksi yang kamu catat."`
- **`PocketFormScreen` (`pockets/new`)**:
  - Pemilih tipe (`Dompet Harian`, `Tabungan`, `Tunai`), pemilih ikon vektor custom (6–8 pilihan), nama dompet, saldo awal (`Long`), tombol simpan.
- **`TransactionHistoryScreen` (`transactions/history`)**:
  - Kolom cari catatan/kategori + baris chip filter (`Semua`, `Pemasukan`, `Pengeluaran`, `Transfer`, + chip filter Dompet).
  - Strip ringkasan bulan berjalan (`Masuk` hijau | `Keluar` merah).
  - Daftar `TransactionRow` dengan header tanggal lengket (*sticky header*) dan state kosong/error yang informatif.

### 2.7 Tambah Kartu (`AddCardScreen` — `cards/add`)
- **Sorotan Desain**: **Pratinjau Langsung `VirtualCard`** di bagian atas layar (ukuran proporsional lebih ringkas `~140×222 dp`) yang langsung berubah real-time saat pengguna mengetik nama pemegang, memilih 4 digit tampilan, atau mengganti tema!
- **Pemilih Tema Kartu**: 3 bulatan swatch warna sejajar dengan cincin seleksi `#151515`:
  - `Krem` (`#F7F0E6` — default, identik dengan `Kartu.jpeg`)
  - `Amber` (`#FDAE27`)
  - `Gelap` (`#1E1D1B` dengan aksen teks emas `#FDAE27`)
- **Form di Bawah**: Nama di Kartu (default `displayName`), Pilih Dompet Terhubung, 4 Digit Label (opsional, 4 angka), dan `PrimaryButton` `"Buat Kartu"`.

### 2.8 Laporan Keuangan PDF (`ReportScreen` — `reports`)
- **Susunan**:
  1. Top bar `"Laporan Keuangan"` di atas gradien amber ringan.
  2. **Kartu Filter**: chip periode (`Bulan ini`, `Bulan lalu`, `Pilih tanggal` → DateRangePicker) + dropdown pil pemilih dompet (`Semua Dompet` atau satu dompet tertentu).
  3. **Kartu Ringkasan Eksekutif** (putih `r=16 dp`, shadow lembut):
     - Baris atas: 2 kolom sejajar `Total Pemasukan` (hijau `#1E9E5A`) dan `Total Pengeluaran` (merah `#D93025`).
     - Pemisah tipis + baris `Selisih Bersih` (Bold, warna adaptif) + jumlah total transaksi (`"24 transaksi dalam periode ini"`).
  4. **Kartu Rincian Kategori Pengeluaran**: daftar terurut dari terbesar ke terkecil, masing-masing menampilkan ikon kategori, nama, nominal, persentase, dan **batang proporsi horizontal tipis** (`height = 6.dp`, `CircleShape`, warna `#FDAE27` pada latar `#EFEFEF`) — ringan memakai Compose `Box` biasa tanpa library grafik eksternal, dan sejalan dengan rincian di PDF.
  5. **Kartu Pratinjau Dokumen PDF**: menunjukkan nama file yang akan dihasilkan (`laporan-dompetku-2026-12.pdf`) dan cakupan isi (Ringkasan + Kategori + Tabel Transaksi).
  6. **Aksi Ganda Sticky Bawah**: `PrimaryButton` `"Simpan PDF"` (ke folder Downloads via `MediaStore`) + tombol sekunder pil putih `"Bagikan"` (via `FileProvider` + `Intent.ACTION_SEND`).

### 2.9 Profil, Edit Profil, & Keamanan (`ProfileScreen`, `EditProfileScreen`)
- **`ProfileScreen` (`profile` — Tab 5)**:
  - Mengikuti gaya header 4 tab lain: gradien amber pojok kanan-atas + judul besar `"Profile"` (`32 sp` ExtraBold).
  - **Kartu Identitas Pengguna** (putih `r=16 dp`, shadow lembut): avatar `56 dp` (foto Google via Coil atau lingkaran inisial `#FFF0D1` `#151515`), nama tampil Bold, nomor HP / email sekunder, chip kecil metode login (`"Akun Google"` / `"Nomor HP"`), dan tombol pil kecil `"Ubah"` → `profile/edit`.
  - **Kartu Menu Pengaturan** (putih `r=14 dp`, dibagi 2 grup rapi dengan ikon vektor flat-stroke):
    - Grup *Akun & Keamanan*: `Edit Profil`, `Ganti PIN 6 Digit`, info statis `Kunci Otomatis` (`"Aktif · 60 detik di latar belakang"`).
    - Grup *Keuangan*: `Laporan Keuangan PDF`, `Dompet Diarsipkan` (melihat/memulihkan dompet yang pernah diarsipkan).
  - **Tombol Keluar**: kartu pil merah lembut (`#FDECEC`, teks `#D93025` Bold, ikon keluar) → dialog konfirmasi sebelum `signOut()` + hapus PIN lokal.
  - Footer versi aplikasi (`Dompetku v1.0`).
- **`EditProfileScreen` (`profile/edit`)**:
  - Avatar di tengah, input `Nama Tampil` (dengan catatan: *"Nama ini juga tampil pada kartu virtualmu"*), info baca-saja nomor HP / email akun, dan `PrimaryButton` `"Simpan Perubahan"`.

---

## 3. Rancangan Animasi Halus (API Compose Bawaan)

Seluruh animasi menggunakan `androidx.compose.animation.*` bawaan (tanpa library pihak ketiga) dan **tidak mengubah posisi/gaya diam 4 layar referensi**:

| Bagian | Efek Animasi | API Compose Bawaan | Durasi & Kurva |
|---|---|---|---|
| **1. Pindah Tab (`AppBottomBar` + Konten)** | Konten tab melakukan crossfade halus; ikon tab aktif berganti warna dari abu `#C9C9C9` ke amber `#F4A118`, memantul ringan (`scale 1.0 → 1.08 → 1.0`), dan terangkat `2.dp`. | `AnimatedContent` (`fadeIn`/`fadeOut`), `animateColorAsState`, `animateDpAsState`, `animateFloatAsState` | Konten `180ms`; ikon `spring(dampingRatio = 0.65f, stiffness = 450f)` |
| **2. Saldo Menghitung Naik & Toggle Mata** | Saat layar dibuka atau saldo berubah setelah transaksi, nominal menghitung mulus dari nilai sebelumnya ke nilai baru (memakai `tnum` agar angka tidak bergoyang). Saat tombol mata ditekan, transisi `Rp12.665.045` ↔ `••••••••` meluncur vertikal + fade, sementara garis coret mata tergambar halus. | `Animatable` / `animateFloatAsState` (interpolasi `Long`), `AnimatedContent` (`slideInVertically` + `fadeIn`) | Hitung naik `600ms` (`FastOutSlowInEasing`); toggle mata `200ms` |
| **3. Titik & Keypad PIN (`PinPad`)** | Setiap digit memicu efek pop pegas pada titik PIN terkait (`0.6f → 1.2f → 1.0f`). Tombol angka mengecil lembut (`0.93f`) saat ditekan. Saat PIN salah, seluruh 6 titik bergetar horizontal (3 siklus teredam) sambil berkedip `#D93025` dan bergetar haptik ringan (`LocalHapticFeedback`). | `animateFloatAsState` (`Spring.DampingRatioMediumBouncy`), `Animatable` offset X, `MutableInteractionSource` | Pop `220ms`; shake `360ms` |
| **4. Kartu Virtual (`VirtualCard`)** | Pada tampilan diam identik dengan `Kartu.jpeg`. Saat menggeser antar kartu di `HorizontalPager`, kartu memberi efek perspektif 3D halus (`rotationY` ±6° dan skala `0.94f → 1.0f`). Saat diketuk, cahaya *sheen* diagonal tipis melintas permukaan kartu (atau membalik menampilkan detail dompet terkait). Pergantian tema di `AddCardScreen` memudarkan warna secara halus. | `graphicsLayer { rotationY; scaleX; scaleY; cameraDistance }`, `Animatable` untuk sheen linear, `animateColorAsState` | Sheen `550ms`; ganti tema `300ms` |
| **5. Sukses Transaksi / Transfer** | Setelah `db.runTransaction` selesai, muncul bottom sheet / overlay konfirmasi dengan lingkaran hijau/amber membesar pegas, garis centang tergambar progresif (`PathMeasure` di `Canvas`), diikuti ringkasan nominal & dompet yang muncul berurutan (*staggered fade-up*). | `Canvas` + `Animatable` (`0f → 1f`), `AnimatedVisibility`, `spring` | Lingkaran `280ms`, centang `380ms`, ringkasan `220ms` |
| **6. Mikro-interaksi Tambahan** | Efek tekan halus (`scale 0.97f`) pada `PocketTile` & `FeatureTile`, rotasi `180°` pada tombol tukar dompet di `TransferScreen`, dan efek shimmer hangat pada skeleton loading. | `animateFloatAsState`, `rememberInfiniteTransition` | Tekan `100ms`; rotasi `260ms`; shimmer `1100ms` |

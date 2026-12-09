# PETA_NAVIGASI — Dompetku

Daftar seluruh elemen yang dapat diketuk di setiap layar, tujuan (route atau aksi nyata), animasi transisi, serta status implementasinya. Tidak boleh ada tombol yang diam.

> **Keterangan Transisi Standar (mengikuti pengaturan sistem "Hapus animasi"):**
> - **Tab Crossfade**: `fadeIn(180ms)` / `fadeOut(160ms)` + pantulan ikon `AppBottomBar`.
> - **Slide Horizontal (Push)**: masuk dari kanan (`slideInHorizontally { it / 3 } + fadeIn(240ms)`), kembali ke kanan (`slideOutHorizontally { it / 3 } + fadeOut(200ms)`).
> - **Modal Vertikal**: naik dari bawah (`slideInVertically { it / 4 } + fadeIn(260ms)`), kembali turun (`slideOutVertically { it / 4 } + fadeOut(200ms)`).
> - **Bottom Sheet**: `ModalBottomSheet` naik dengan pegas + latar meredup (*scrim*).
> - **Efek Tekan**: semua kartu & tombol memakai `pressScaleClickable` (`scale 0.97f → 1.0f`).

---

## 1. Alur Auth & PIN (M0–M2)

| Layar Asal | Elemen | Tujuan (Route / Aksi) | Animasi Transisi | Status |
|---|---|---|---|---|
| `AppBottomBar` (5 tab) | Tab `Beranda` / `Dompet` / `Transaksi` / `Kartu` / `Profile` | `home` / `pockets` / `transactions` / `cards` / `profile` | Tab Crossfade + ikon naik 2dp & pantul pegas | Selesai (M0) |
| `LoginScreen` | Tombol `Masuk dengan OTP SMS` | Kirim OTP → `login/otp` | Slide Horizontal (Push) + loading di tombol | Selesai (M1) |
| `LoginScreen` | Tombol `Lanjutkan dengan Google` | Credential Manager → `pin/create` / `pin/enter` | Crossfade + loading di tombol | Selesai (M1) |
| `LoginScreen` | Tombol `Coba Lagi` (saat setup profil gagal) | `retryProfileSetup()` | Press scale + loading skeleton | Selesai (M1) |
| `OtpScreen` | Tombol `←` / `Ubah nomor` | `popBackStack()` → `login` | Slide Horizontal (Pop) | Selesai (M1) |
| `OtpScreen` | Tombol `Verifikasi Kode` / otomatis digit ke-6 | Verifikasi OTP → `pin/create` / `pin/enter` | Shake jika salah; Crossfade jika berhasil | Selesai (M1) |
| `OtpScreen` | Tombol `Kirim Ulang Kode` | `resendOtp()` + reset timer 60 dtk | Fade teks | Selesai (M1) |
| `OtpScreen` | Tombol `Coba Lagi` (saat setup profil gagal) | `retryProfileSetup()` | Press scale | Selesai (M1) |
| `CreatePinScreen` | Keypad `0–9` & `⌫` | Input 6 digit (Langkah 1 → 2 → `home`) | Pop titik PIN, fade langkah, shake jika beda | Selesai (M2) |
| `CreatePinScreen` | Tombol `←` / `Ulangi dari awal` (Langkah 2) | Kembali ke Langkah 1 | Fade header | Selesai (M2) |
| `EnterPinScreen` | Keypad `0–9` & `⌫` | Verifikasi PIN → `popBackStack()` / `home` (5× salah → `login`) | Pop titik PIN, shake jika salah, kartu hitung mundur 30 dtk | Selesai (M2) |
| `EnterPinScreen` | Tombol `Lupa PIN?` | Dialog konfirmasi → `signOut()` + `clearPin()` → `login` | Dialog fade + Crossfade ke `login` | Selesai (M2) |

---

## 2. Tab Dompet & Pengelolaan Dompet (M3)

| Layar Asal | Elemen | Tujuan (Route / Aksi) | Animasi Transisi | Status |
|---|---|---|---|---|
| `PocketsScreen` | Ikon `•••` (kanan atas) | Bottom Sheet Menu Dompet (`Buat Dompet Baru`, `Hubungkan Provider`, `Lihat Dompet Diarsipkan`) | Bottom Sheet naik pegas + scrim | Selesai (M3) |
| `PocketsScreen` | Ikon Dokumen / Struk (kanan atas) | Bottom Sheet info Laporan PDF (tautan ke `transactions/history` saat M4+; penuh ke `reports` di M8) | Bottom Sheet naik pegas + scrim | Selesai (M3 → penuh M8) |
| `PocketsScreen` | Kolom `Cari Dompet` + tombol hapus `×` | Filter real-time daftar dompet berdasarkan nama/provider | `animateItem()` pada grid | Selesai (M3) |
| `PocketsScreen` | Chip filter `Semua` / `Dompet saya` / `Provider` | Ubah filter aktif dompet | `animateColorAsState` + `animateItem()` pada grid | Selesai (M3) |
| `PocketsScreen` | Tombol `+` (ujung kanan baris chip) | `pockets/new` (`CreatePocketPickerScreen`) | Modal Vertikal (naik dari bawah) | Selesai (M3) |
| `PocketsScreen` | Ikon `i` pada kartu `Aset Saya` | Bottom Sheet penjelasan perhitungan "Aset Saya" | Bottom Sheet naik pegas + scrim | Selesai (M3) |
| `PocketsScreen` | Ikon Mata pada kartu `Aset Saya` | Toggle sembunyikan/tampilkan seluruh saldo | Slide vertikal + fade teks saldo | Selesai (M3) |
| `PocketsScreen` | Kartu `PocketTile` (Dompet Utama / dompet lain) | `pockets/{id}` (`PocketDetailScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `PocketsScreen` | Kartu saran `GoPay · Hubungkan GoPay` | `pockets/link/gopay` (`LinkProviderFormScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `PocketsScreen` | Banner ungu bawah (`Selengkapnya`) | Bottom Sheet info keunggulan Dompetku + tombol `Buat Dompet Baru` / `Hubungkan Provider` | Press scale + Bottom Sheet naik pegas | Selesai (M3) |
| `PocketsScreen` | Tombol `Coba Lagi` (state error) / `Buat Dompet` (state kosong) | Muat ulang stream / `pockets/new` | Press scale | Selesai (M3) |
| `PocketsScreen` | Snackbar `Urungkan` setelah arsipkan dompet | Pulihkan `archived = false` di Firestore | `animateItem()` muncul kembali di grid | Selesai (M3) |
| `CreatePocketPickerScreen` (`pockets/new`) | Tombol `←` (kiri atas) | `popBackStack()` → `pockets` | Modal Vertikal (turun) | Selesai (M3) |
| `CreatePocketPickerScreen` | Tombol `?` (kanan atas) | Bottom Sheet panduan jenis dompet | Bottom Sheet naik pegas + scrim | Selesai (M3) |
| `CreatePocketPickerScreen` | Chip `Pribadi` / `Bisnis` | `Pribadi`: tampilkan 8 kartu jenis dompet; `Bisnis`: tampilkan info "Dompet Bisnis Segera Hadir" | Crossfade konten | Selesai (M3) |
| `CreatePocketPickerScreen` | Kartu `Bayar` (Dompet Biasa — MVP) | `pockets/form/regular` (`PocketFormScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `CreatePocketPickerScreen` | Kartu `Nabung` (Tabungan — MVP) | `pockets/form/savings` (`PocketFormScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `CreatePocketPickerScreen` | Kartu `Tunai` (Tunai — MVP) | `pockets/form/cash` (`PocketFormScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `CreatePocketPickerScreen` | Kartu `Hubungkan Provider` (MVP) | `pockets/link` (`LinkProviderScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `CreatePocketPickerScreen` | Kartu `Deposito` / `Dompet Terkunci` / `Dana Darurat` / `Dompet Anak` | Bottom Sheet `"Segera hadir"` dengan deskripsi & tombol `Mengerti` | Press scale + Bottom Sheet naik pegas | Selesai (M3) |
| `PocketFormScreen` (`pockets/form/{type}` & `pockets/edit/{id}`) | Tombol `←` | `popBackStack()` | Slide Horizontal (Pop) | Selesai (M3) |
| `PocketFormScreen` | Pemilih ikon dompet (6 vektor custom) | Ubah `iconKey` dompet | Press scale + border amber | Selesai (M3) |
| `PocketFormScreen` | Input Nama Dompet & Saldo Awal (mode buat) | Validasi real-time + format Rupiah live | Shake field jika invalid | Selesai (M3) |
| `PocketFormScreen` | Tombol `Simpan Dompet` / `Simpan Perubahan` | Simpan ke Firestore → animasi centang sukses → kembali ke `pockets` / detail | Tombol loading → centang + Sheet sukses | Selesai (M3) |
| `LinkProviderScreen` (`pockets/link`) | Tombol `←` | `popBackStack()` | Slide Horizontal (Pop) | Selesai (M3) |
| `LinkProviderScreen` | Kolom cari & chip `Semua` / `E-Wallet` / `Bank` | Filter `ProvidersCatalog` | `animateItem()` pada grid | Selesai (M3) |
| `LinkProviderScreen` | Kartu provider (GoPay, DANA, OVO, Jago, BCA, dst.) | `pockets/link/{providerId}` (`LinkProviderFormScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M3) |
| `LinkProviderFormScreen` (`pockets/link/{providerId}`) | Tombol `←` | `popBackStack()` | Slide Horizontal (Pop) | Selesai (M3) |
| `LinkProviderFormScreen` | Input Nama Akun, Nomor Tersamar, Saldo Awal + tombol `Hubungkan Dompet` | Buat dompet `type = provider`, `syncMode = manual` di Firestore → centang sukses → `pockets` | Tombol loading → centang + Sheet sukses | Selesai (M3) |
| `PocketDetailScreen` (`pockets/{id}`) | Tombol `←` | `popBackStack()` | Slide Horizontal (Pop) | Selesai (M3) |
| `PocketDetailScreen` | Ikon `•••` (kanan atas) | Bottom Sheet aksi: `Ubah Dompet` (`pockets/edit/{id}`) & `Arsipkan Dompet` (non-primary) | Bottom Sheet naik pegas + dialog konfirmasi | Selesai (M3) |
| `PocketDetailScreen` | Ikon Mata pada saldo | Toggle tampil/sembunyi saldo | Slide vertikal + fade | Selesai (M3) |
| `PocketDetailScreen` | Pil `Pemasukan` | `transactions/add/income?pocketId={id}` | Press scale + Modal Vertikal | Selesai (M4) |
| `PocketDetailScreen` | Pil `Pengeluaran` | `transactions/add/expense?pocketId={id}` | Press scale + Modal Vertikal | Selesai (M4) |
| `PocketDetailScreen` | Pil `Transfer` | `transactions/transfer?fromPocketId={id}` | Press scale + Modal Vertikal | Selesai (M5) |
| `PocketDetailScreen` | Baris `TransactionRow` | Bottom Sheet detail transaksi | Press scale + Bottom Sheet naik pegas | Selesai (M4) |
| `PocketDetailScreen` | Tautan `Lihat Semua` (riwayat) | `transactions/history?pocketId={id}` | Slide Horizontal (Push) | Selesai (M4) |

---

## 3. Transaksi: Beranda, Tab Transaksi Penuh, Catat, Riwayat, & Transfer (M4–M6)

| Layar Asal | Elemen | Tujuan (Route / Aksi) | Animasi Transisi | Status |
|---|---|---|---|---|
| `HomeScreen` | Avatar inisial / foto pengguna (kanan atas) | Pindah ke tab `profile` | Press scale + Tab Crossfade | Selesai (M6) |
| `HomeScreen` | Ikon Mata pada `BalanceHeroCard` | Toggle tampil/sembunyi saldo (tersinkron lintas tab Beranda, Dompet, Transaksi, & Kartu) | Crossfade & skala ikon mata + slide vertikal teks saldo | Selesai (M6) |
| `HomeScreen` | Chip `Dompet Utama ›` pada `BalanceHeroCard` | `pockets/{primaryId}` (atau tab `pockets`) | Press scale + Slide Horizontal (Push) | Selesai (M6) |
| `HomeScreen` | Baris `Lihat Semua Dompet ›` pada `BalanceHeroCard` | Pindah ke tab `pockets` | Press scale + Tab Crossfade | Selesai (M6) |
| `HomeScreen` | Aksi cepat `Transfer` | `transactions/transfer` | Press scale + Modal Vertikal | Selesai (M6) |
| `HomeScreen` | Aksi cepat `Dompet` | Pindah ke tab `pockets` | Press scale + Tab Crossfade | Selesai (M6) |
| `HomeScreen` | Aksi cepat `Catat` | Bottom Sheet pilih `Catat Pengeluaran` (`transactions/add/expense`) / `Catat Pemasukan` (`transactions/add/income`) | Press scale + Bottom Sheet naik pegas | Selesai (M6) |
| `HomeScreen` | Aksi cepat & Shortcut `Laporan` | Sementara bertanda `"Segera hadir"` hingga M8 (`reports`), membuka Bottom Sheet info Laporan PDF + pintasan `transactions/history` | Press scale + Bottom Sheet naik pegas | Selesai sementara (M6 → penuh M8) |
| `HomeScreen` | Aksi cepat `Lainnya` & `Shortcut → Lihat Semua` | Bottom Sheet `Fitur Lainnya` (aksi aktif MVP + `Kurs` & layanan mendatang) | Press scale + Bottom Sheet naik pegas | Selesai (M6) |
| `HomeScreen` | Banner `Atur Semua Dompetmu` | Pindah ke tab `pockets` | Press scale + Tab Crossfade | Selesai (M6) |
| `HomeScreen` | Shortcut `Catat Masuk` / `Catat Keluar` / `Hubungkan` | `transactions/add/income` / `transactions/add/expense` / `pockets/link` | Press scale + Modal Vertikal / Slide Horizontal | Selesai (M6) |
| `HomeScreen` | Shortcut `Kurs` (titik masuk M10) | Bottom Sheet `"Segera hadir"` Kurs Mata Uang (diaktifkan di M10) | Press scale + Bottom Sheet naik pegas | Selesai placeholder (M6 → aktif M10) |
| `HomeScreen` | Shortcut `Tagihan` / `Pulsa & Data` / `QRIS` | Bottom Sheet `"Segera hadir"` konsisten | Press scale + Bottom Sheet naik pegas | Selesai (M6) |
| `HomeScreen` | `Aktivitas Terbaru → Lihat Semua` | `transactions/history` | Slide Horizontal (Push) | Selesai (M6) |
| `HomeScreen` | Baris transaksi (5 terbaru Firestore) | Bottom Sheet `Rincian Transaksi` bergaya struk | Press scale + Bottom Sheet naik pegas | Selesai (M6) |
| `HomeScreen` | Tombol `Catat Transaksi` (kosong) / `Coba Lagi` (error) | Bottom Sheet Catat / muat ulang stream | Press scale | Selesai (M6) |
| `TransactionsScreen` | Ikon Dokumen / Struk (kanan atas) | `transactions/history` | Press scale + Slide Horizontal (Push) | Selesai (M6) |
| `TransactionsScreen` | Tile `Transfer Antar Dompet` | `transactions/transfer` | Press scale + Modal Vertikal | Selesai (M6) |
| `TransactionsScreen` | Tile `Catat Pemasukan` | `transactions/add/income` | Press scale + Modal Vertikal | Selesai (M6) |
| `TransactionsScreen` | Tile `Catat Pengeluaran` | `transactions/add/expense` | Press scale + Modal Vertikal | Selesai (M6) |
| `TransactionsScreen` | Tile `Laporan` | Sementara bertanda `"Segera hadir"` hingga M8 (`reports`), membuka Bottom Sheet info Laporan PDF + pintasan `transactions/history` | Press scale + Bottom Sheet naik pegas | Selesai sementara (M6 → penuh M8) |
| `TransactionsScreen` | Tile `Topup Pulsa & Data` / `PLN` / `Internet & TV` | Bottom Sheet `"Segera hadir"` konsisten | Press scale + Bottom Sheet naik pegas | Selesai (M6) |
| `TransactionsScreen` | Tile `Fitur Lainnya` | Bottom Sheet `Fitur Lainnya` berkategori dengan tombol ganti tampilan Kisi/Daftar (aksi aktif MVP + `Kurs` & layanan `"Segera hadir"`) | Press scale + Bottom Sheet naik pegas + crossfade kisi/daftar | Selesai (M6) |
| `TransactionsScreen` | Pil `Tagih Uang` & `Scan QRIS` | Bottom Sheet `"Segera hadir"` konsisten | Press scale + Bottom Sheet naik pegas | Selesai (M6) |
| `TransactionsScreen` | `Kartu Dompetku → Lihat Semua` & kartu mini | Tab `cards` (atau `cards/add` saat belum ada kartu) | Press scale + Tab Crossfade / Modal Vertikal | Selesai (M6–M7) |
| `TransactionsScreen` | Pil dompet & ikon mata di bawah `Kartu Dompetku` | `pockets/{id}` / toggle sembunyi saldo dengan crossfade mata | Press scale + Crossfade mata | Selesai (M6–M7) |
| `TransactionsScreen` | Tile `Kurs Mata Uang` (`Layanan Lainnya`) | Bottom Sheet `"Segera hadir"` Kurs Mata Uang (diaktifkan di M10) | Press scale + Bottom Sheet naik pegas | Selesai placeholder (M6 → aktif M10) |
| `AddTransactionScreen` (`transactions/add/{type}`) | Tombol `←` | `popBackStack()` | Modal Vertikal (turun) | Selesai (M4) |
| `AddTransactionScreen` | Switch `Pengeluaran` / `Pemasukan` | Ubah jenis transaksi & daftar kategori | `animateColorAsState` + crossfade kategori | Selesai (M4) |
| `AddTransactionScreen` | Input Nominal + Chip cepat `+10rb` / `+50rb` / `+100rb` / `+500rb` | Tambah & format Rupiah otomatis + pratinjau saldo akhir | Press scale + hitung saldo pratinjau | Selesai (M4) |
| `AddTransactionScreen` | Kartu Pemilih Dompet | Bottom Sheet daftar dompet aktif | Bottom Sheet naik pegas + scrim | Selesai (M4) |
| `AddTransactionScreen` | Chip Kategori (8 keluar / 4 masuk) | Pilih `categoryKey` | Press scale + border amber | Selesai (M4) |
| `AddTransactionScreen` | Baris Tanggal & Waktu | Material3 `DatePickerDialog` | Dialog fade | Selesai (M4) |
| `AddTransactionScreen` | Tombol `Simpan Pengeluaran` / `Simpan Pemasukan` | `db.runTransaction` → Bottom Sheet centang sukses (`Selesai` / `Catat Lagi`) | Loading → centang tombol + Canvas centang sukses; shake jika saldo kurang/invalid | Selesai (M4) |
| `TransactionHistoryScreen` (`transactions/history`) | Tombol `←` | `popBackStack()` | Slide Horizontal (Pop) | Selesai (M4) |
| `TransactionHistoryScreen` | Kolom cari, chip tipe (`Semua`/`Pemasukan`/`Pengeluaran`/`Transfer`), chip Dompet | Filter daftar transaksi secara real-time | `animateItem()` pada daftar | Selesai (M4) |
| `TransactionHistoryScreen` | Baris `TransactionRow` | Bottom Sheet `Rincian Transaksi` bergaya struk (nominal, ID, dompet, kategori, waktu, biaya, catatan) | Press scale + Bottom Sheet naik pegas | Selesai (M4 → struk M6) |
| `TransferScreen` (`transactions/transfer`) | Tombol `←` | `popBackStack()` | Modal Vertikal (turun) | Selesai (M5) |
| `TransferScreen` | Kartu `Dari Dompet` / `Ke Dompet` | Bottom Sheet pilih dompet (mencegah dompet sama) | Bottom Sheet naik pegas + scrim | Selesai (M5) |
| `TransferScreen` | Tombol Tukar (`⇅`) | Tukar dompet asal & tujuan | Rotasi 180° + press scale | Selesai (M5) |
| `TransferScreen` | Input Nominal + chip `Semua Saldo` / `+50rb` / `+100rb` / `+500rb` | Isi nominal + pratinjau saldo kedua dompet | Press scale + hitung angka | Selesai (M5) |
| `TransferScreen` | Tombol `Lanjutkan Transfer` | Validasi → Bottom Sheet Konfirmasi Transfer | Shake jika invalid; Bottom Sheet naik pegas | Selesai (M5) |
| Konfirmasi Sheet (`TransferScreen`) | Tombol `Konfirmasi & Transfer` / `Batal` | `db.runTransaction` atomik (2 baca lalu 3 tulis) → Sheet Centang Sukses | Loading → centang tombol + Canvas centang sukses | Selesai (M5) |

---

## 4. Tab Kartu & Tambah Kartu (M7)

| Layar Asal | Elemen | Tujuan (Route / Aksi) | Animasi Transisi | Status |
|---|---|---|---|---|
| `CardsScreen` | Pil `Panduan` (kanan atas) | Bottom Sheet Panduan Kartu Dompetku (dengan pintasan `Tambah Kartu Baru`) | Press scale + Bottom Sheet naik pegas | Selesai (M7) |
| `CardsScreen` | Tombol `?` (kanan atas) | Bottom Sheet Bantuan Kartu Virtual (FAQ) | Press scale + Bottom Sheet naik pegas | Selesai (M7) |
| `CardsScreen` | Tombol `+` / CTA `Buat Kartu Pertama` (kosong) | `cards/add` (`AddCardScreen`) | Press scale + Modal Vertikal (naik dari bawah) | Selesai (M7) |
| `CardsScreen` | Kartu `VirtualCard` (geser) | Miring ringan 3D mengikuti geser + pantulan kilau, kembali dengan pegas (`HorizontalPager` jika > 1 kartu) | 3D rotationX/Y + spring return + perspektif pager | Selesai (M7) |
| `CardsScreen` | Kartu `VirtualCard` (ketuk) | Sapuan kilau diagonal + Bottom Sheet Detail Kartu (`Buka Dompet Terkait` / `Hapus Kartu` dengan konfirmasi & snackbar umpan balik) | Sheen sweep + Bottom Sheet naik pegas | Selesai (M7) |
| `CardsScreen` | Baris dompet terhubung di bawah kartu | `pockets/{pocketId}` (`PocketDetailScreen`) | Press scale + Slide Horizontal (Push) | Selesai (M7) |
| `CardsScreen` | Ikon mata di baris saldo kartu | Toggle sembunyi/tampil saldo kartu | Crossfade & skala ikon mata + slide vertikal saldo | Selesai (M7) |
| `CardsScreen` | Tombol `Coba Lagi` (error) | `cardsViewModel.startObserving()` | Press scale | Selesai (M7) |
| `AddCardScreen` (`cards/add`) | Tombol `←` | `popBackStack()` → `cards` | Modal Vertikal (turun) | Selesai (M7) |
| `AddCardScreen` | Pratinjau `VirtualCard` | Update real-time nama, 4 digit, tema + bisa dimiringkan 3D | Crossfade warna tema + pantul skala pegas | Selesai (M7) |
| `AddCardScreen` | Swatch Tema (`Krem` / `Kuning` / `Gelap`) | Ubah `theme` kartu | Press scale + cincin seleksi + crossfade pratinjau | Selesai (M7) |
| `AddCardScreen` | Pemilih `Dompet Terhubung` | Bottom Sheet daftar dompet aktif | Bottom Sheet naik pegas + scrim | Selesai (M7) |
| `AddCardScreen` | Tombol `Buat Kartu` | Validasi → simpan ke Firestore `users/{uid}/cards/{id}` → Sheet Centang Sukses → `popBackStack()` | Shake jika invalid; loading → centang + Sheet sukses | Selesai (M7) |

---

## 5. Layar Tahap Berikutnya (M8–M10)

| Layar Asal | Elemen | Tujuan | Status |
|---|---|---|---|
| `ReportScreen` | Filter periode/dompet, `Simpan PDF`, `Bagikan` | `reports` + PDF Downloads/Share | Belum (M8) |
| `ProfileScreen`, `EditProfileScreen`, `ChangePinScreen` | Ubah nama, ganti PIN, keluar, arsip | `profile/edit`, `profile/pin` | Belum (M9) |
| Kurs Mata Uang (F11) | Konversi & daftar kurs Frankfurter (titik masuk sudah ada di Beranda & Transaksi) | Layar Kurs (M10) | Placeholder (M6 → aktif M10) |

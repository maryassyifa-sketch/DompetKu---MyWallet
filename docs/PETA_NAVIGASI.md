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
| `PocketDetailScreen` | Pil `Pemasukan` | `transactions/add/income?pocketId={id}` | Press scale + Modal Vertikal | Direncanakan (M4) |
| `PocketDetailScreen` | Pil `Pengeluaran` | `transactions/add/expense?pocketId={id}` | Press scale + Modal Vertikal | Direncanakan (M4) |
| `PocketDetailScreen` | Pil `Transfer` | `transactions/transfer?fromPocketId={id}` | Press scale + Modal Vertikal | Direncanakan (M5) |
| `PocketDetailScreen` | Baris `TransactionRow` | Bottom Sheet detail transaksi | Press scale + Bottom Sheet naik pegas | Direncanakan (M4) |
| `PocketDetailScreen` | Tautan `Lihat Semua` (riwayat) | `transactions/history?pocketId={id}` | Slide Horizontal (Push) | Direncanakan (M4) |

---

## 3. Transaksi: Catat, Riwayat, & Transfer (M4–M5)

| Layar Asal | Elemen | Tujuan (Route / Aksi) | Animasi Transisi | Status |
|---|---|---|---|---|
| `TransactionsScreen` (sementara Sesi 2; tampilan referensi penuh di M6) | Tombol `Catat Pemasukan` | `transactions/add/income` | Press scale + Modal Vertikal | Direncanakan (M4) |
| `TransactionsScreen` | Tombol `Catat Pengeluaran` | `transactions/add/expense` | Press scale + Modal Vertikal | Direncanakan (M4) |
| `TransactionsScreen` | Tombol `Transfer Antar Dompet` | `transactions/transfer` | Press scale + Modal Vertikal | Direncanakan (M5) |
| `TransactionsScreen` | Tombol `Riwayat Transaksi` | `transactions/history` | Press scale + Slide Horizontal (Push) | Direncanakan (M4) |
| `AddTransactionScreen` (`transactions/add/{type}`) | Tombol `←` | `popBackStack()` | Modal Vertikal (turun) | Direncanakan (M4) |
| `AddTransactionScreen` | Switch `Pengeluaran` / `Pemasukan` | Ubah jenis transaksi & daftar kategori | `animateColorAsState` + crossfade kategori | Direncanakan (M4) |
| `AddTransactionScreen` | Input Nominal + Chip cepat `+10rb` / `+50rb` / `+100rb` / `+500rb` | Tambah & format Rupiah otomatis + pratinjau saldo akhir | Press scale + hitung saldo pratinjau | Direncanakan (M4) |
| `AddTransactionScreen` | Kartu Pemilih Dompet | Bottom Sheet daftar dompet aktif | Bottom Sheet naik pegas + scrim | Direncanakan (M4) |
| `AddTransactionScreen` | Chip Kategori (8 keluar / 4 masuk) | Pilih `categoryKey` | Press scale + border amber | Direncanakan (M4) |
| `AddTransactionScreen` | Baris Tanggal & Waktu | Material3 `DatePickerDialog` | Dialog fade | Direncanakan (M4) |
| `AddTransactionScreen` | Tombol `Simpan Pengeluaran` / `Simpan Pemasukan` | `db.runTransaction` → Bottom Sheet centang sukses (`Selesai` / `Catat Lagi`) | Loading → centang tombol + Canvas centang sukses; shake jika saldo kurang/invalid | Direncanakan (M4) |
| `TransactionHistoryScreen` (`transactions/history`) | Tombol `←` | `popBackStack()` | Slide Horizontal (Pop) | Direncanakan (M4) |
| `TransactionHistoryScreen` | Kolom cari, chip tipe (`Semua`/`Pemasukan`/`Pengeluaran`/`Transfer`), chip Dompet | Filter daftar transaksi secara real-time | `animateItem()` pada daftar | Direncanakan (M4) |
| `TransactionHistoryScreen` | Baris `TransactionRow` | Bottom Sheet detail transaksi (nominal, dompet, kategori, waktu, catatan) | Press scale + Bottom Sheet naik pegas | Direncanakan (M4) |
| `TransferScreen` (`transactions/transfer`) | Tombol `←` | `popBackStack()` | Modal Vertikal (turun) | Direncanakan (M5) |
| `TransferScreen` | Kartu `Dari Dompet` / `Ke Dompet` | Bottom Sheet pilih dompet (mencegah dompet sama) | Bottom Sheet naik pegas + scrim | Direncanakan (M5) |
| `TransferScreen` | Tombol Tukar (`⇅`) | Tukar dompet asal & tujuan | Rotasi 180° + press scale | Direncanakan (M5) |
| `TransferScreen` | Input Nominal + chip `Semua Saldo` / `+50rb` / `+100rb` / `+500rb` | Isi nominal + pratinjau saldo kedua dompet | Press scale + hitung angka | Direncanakan (M5) |
| `TransferScreen` | Tombol `Lanjutkan Transfer` | Validasi → Bottom Sheet Konfirmasi Transfer | Shake jika invalid; Bottom Sheet naik pegas | Direncanakan (M5) |
| Konfirmasi Sheet (`TransferScreen`) | Tombol `Konfirmasi & Transfer` / `Batal` | `db.runTransaction` atomik (2 baca lalu 3 tulis) → Sheet Centang Sukses | Loading → centang tombol + Canvas centang sukses | Direncanakan (M5) |

---

## 4. Layar di Luar Sesi 2 (Sesi 3: M6–M9)

| Layar Asal | Elemen | Tujuan | Status |
|---|---|---|---|
| `HomeScreen` | Hero saldo, 5 aksi cepat, banner, shortcut 4×2, aktivitas terbaru | Tab & fitur terkait | Belum (M6) |
| `TransactionsScreen` | Grid 4×2 referensi, pil Tagih Uang & Scan QRIS, ringkasan Kartu Dompetku | Fitur transaksi & `cards` | Belum (M6) |
| `CardsScreen` & `AddCardScreen` | Panduan, `?`, `+`, `VirtualCard`, pilih tema & dompet | `cards/add` & sheet panduan | Belum (M7) |
| `ReportScreen` | Filter periode/dompet, `Simpan PDF`, `Bagikan` | `reports` + PDF Downloads/Share | Belum (M8) |
| `ProfileScreen`, `EditProfileScreen`, `ChangePinScreen` | Ubah nama, ganti PIN, keluar, arsip | `profile/edit`, `profile/pin` | Belum (M9) |

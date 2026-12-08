# KEPUTUSAN — Dompetku (Risiko, Hal Ambigu, & Keputusan Teknis)

Catatan risiko, ketidaksesuaian yang ditemukan di repositori saat ini, hal ambigu, serta keputusan desain/teknis sebelum memasuki Sesi 1 (`M0–M2`).

---

## 1. Hal Ambigu & Pemblokir yang Perlu Konfirmasi

| ID | Status | Temuan | Dampak | Usulan Keputusan |
|---|---|---|---|---|
| **A1** | **Perlu info sebelum Sesi 1** | Pada prompt tertulis placeholder literal: `HP fisik <model HP>, 720x1600 px, lebar terkecil <angka dp> dp`. | Konversi akhir `px → dp` perlu satu angka pasti agar target kemiripan ≥ 90% presisi tanpa menebak. | Sementara `DESIGN_SPEC.md` menyimpan angka `px` asli + dua kolom konversi (`392 dp` default MIUI/HyperOS 720p & `360 dp` standar xhdpi). Minta pengguna mengisi `<angka dp>` dari *Opsi Pengembang → Lebar terkecil* sebelum Sesi 1. |
| **A2** | **Kritis (Build Firebase)** | Ketidakcocokan `applicationId` / `namespace`: file proyek saat ini (`app/build.gradle.kts` & `app/google-services.json` proyek `dompetku-aa707`) memakai **`id.dompetku.dompetku`**, sedangkan `ARSITEKTUR.md` (§2, §8) menuliskan **`id.dompetku.app`**. | Jika `applicationId` diubah ke `id.dompetku.app` tanpa mengganti `google-services.json`, plugin Google Services akan gagal build (`No matching client found`). | **Opsi disarankan**: pertahankan `applicationId = "id.dompetku.dompetku"` (cocok dengan `google-services.json` yang sudah ada) dan perbarui catatan di `ARSITEKTUR.md` §2/§8; atau pengguna mendaftarkan `id.dompetku.app` di Firebase Console dan mengganti `google-services.json`. Perlu konfirmasi pengguna. |
| **A3** | **Kritis (Google Sign-In F01)** | Di `app/google-services.json` saat ini, array `"oauth_client": []` dan `"other_platform_oauth_client": []` masih **kosong**. | `default_web_client_id` belum tersedia, sehingga Login Google (`Credential Manager` + `GetGoogleIdOption`) di M1 tidak bisa menukar ID token sampai Google Sign-In & SHA-1/SHA-256 diaktifkan di Firebase Console lalu `google-services.json` diunduh ulang. | Di M1 kode Google Sign-In tetap dibangun lengkap membaca `R.string.default_web_client_id` secara aman (dengan guard pesan error jelas bila belum terkonfigurasi), sambil mengingatkan pengguna mengaktifkan Google provider + mendaftarkan SHA-1 debug & mengunduh ulang `google-services.json`. |

---

## 2. Risiko Teknis & Mitigasi

| ID | Risiko | Tingkat | Mitigasi |
|---|---|---|---|
| **R1** | **Kompatibilitas Toolchain Baru (`AGP 9.5.3` + `Gradle 9.6.0` + `Kotlin 2.2.10` + `compileSdk 37`)** dengan Hilt, KSP 2, dan Google Services Plugin. | Tinggi | Di AGP 9.x, *built-in Kotlin* aktif secara default dan sebagian plugin Hilt/KSP lama belum kompatibel. Pada M0: pakai versi terbaru `ksp`, `hilt` (2.57+/2.59+ sesuai matriks AGP 9), `google-services`, dan gunakan artefak Firebase BoM terbaru (`firebase-auth`, `firebase-firestore` — catatan: sufiks `-ktx` sudah digabung ke artefak utama pada Firebase BoM 34+). Verifikasi penuh dengan `./gradlew assembleDebug` dan `./gradlew test` sebelum lanjut ke M1. |
| **R2** | **Kuota SMS OTP & Play Integrity pada HP Fisik**. Verifikasi nomor HP nyata mensyaratkan SHA-1 & SHA-256 terdaftar di Firebase Console, Google Play Services aktif, dan aturan kuota SMS Firebase. | Sedang | Daftarkan nomor uji di Firebase Console (`+62 812-0000-0000` → kode `123456`) sesuai `ARSITEKTUR.md` §8 untuk pengembangan dan verifikasi M1 tanpa terkena limit SMS. |
| **R3** | **Kepadatan Grid 4 Kolom Transaksi pada Lebar `320 dp` & `fontScale = 1.3×`**. Pada `320 dp`, lebar tiap tile di grid 4 kolom hanya `~64 dp`, sehingga teks 2 baris + badge `"Segera hadir"` rawan terpotong. | Sedang | Gunakan `heightIn(min = 80.dp)` + `IntrinsicSize.Max` per baris, label `10–11 sp` dengan `maxLines = 2`, dan badge `"Segera hadir"` berupa pil mikro kompak di bawah/atas tile (`8.5 sp`, `maxLines = 1`, `softWrap = false`, auto-skala aman) serta dibantu `@Preview(widthDp = 320, fontScale = 1.3f)`. |
| **R4** | **Konsistensi Saldo vs Transaksi di Firestore (Client-Side Transaction)**. Security Rules di MVP tidak bisa memverifikasi delta saldo terhadap nominal transaksi secara kriptografis. | Sedang | Seluruh operasi `income`, `expense`, dan `transfer` wajib dijalankan dalam satu `FirebaseFirestore.runTransaction { ... }` dengan seluruh `transaction.get(...)` dilakukan sebelum `set`/`update` pertama, serta validasi saldo ≥ 0 di ViewModel, Repository, dan `firestore.rules`. |
| **R5** | **Repositori Belum Memiliki `.git` & Lokasi File Referensi**. Saat ini `d:\Dompet_ku` belum diinisialisasi git, `docs/ARSITEKTUR.md` & `docs/referensi/` belum ada (screenshot berada di `aset/`). | Rendah | Pastikan `.gitignore` memuat `app/google-services.json` sebelum pengguna menginisialisasi git. Simpan seluruh dokumen spesifikasi di `docs/` tanpa memindahkan `aset/` agar proyek tetap bersih. |
| **R6** | **Enkripsi PIN Keystore di API 26–37**. `KeyStore` dapat mengalami invalidasi kunci pada kondisi reset layar kunci atau backup otomatis Android (`allowBackup="true"` di `AndroidManifest.xml` saat ini!). | Sedang | Set pengecualian DataStore PIN di `backup_rules.xml` & `data_extraction_rules.xml` agar file hash PIN terenkripsi tidak ikut terbawa ke perangkat lain (di mana kunci Android Keystore-nya berbeda dan akan gagal dekripsi). Tangani `AEADBadTagException` / `KeyPermanentlyInvalidatedException` secara aman dengan mereset PIN lokal dan mengarahkan ke `pin/create`. |

---

## 3. Keputusan Desain & Implementasi yang Diambil

| # | Keputusan | Alasan |
|---|---|---|
| **D1** | **Font terpilih: `Plus Jakarta Sans` (5 bobot: 400, 500, 600, 700, 800).** | Konsisten penuh dengan `ARSITEKTUR.md` (§2, §6, §7 PDF), lisensi gratis (SIL OFL), anatomi geometris paling cocok pada judul tebal (`0.845 IoU` pada bobot 800, puncak `t` datar, `a` double-storey, `g` single-storey). Bobot `800 (ExtraBold)` ditambahkan karena judul layar pada referensi jelas lebih tebal dari 700. |
| **D2** | **Header memakai radial glow pojok kanan-atas (`#FD980A` → `#FCD989` → `#F9F9F9`), bukan gradien vertikal rata.** | Terbukti dari sampling kisi piksel 2D pada `Dompet.jpeg`, `Transaksi.jpeg`, dan `Kartu.jpeg` yang identik di ketiga layar. |
| **D3** | **Kalibrasi radius sudut kartu menjadi `10–14 dp` (tile/kartu) dan `CircleShape` (pil), bukan `±24 dp`.** | Hasil ukur kurva pojok piksel aktual menunjukkan radius `16–25 px` (`~10–14 dp`). Penyesuaian ini membuat tampilan jauh lebih tajam dan mendekati 90%+ kemiripan. |
| **D4** | **Adaptasi warna `BalanceHeroCard` di Beranda ke gradien amber-emas (`#FFB72B` → `#F28C00`) dengan teks gelap `#1A1200`.** | Mematuhi K9 (`Beranda.jpeg` ungu hanya untuk susunan; warna mengikuti 3 layar utama). Teks `#1A1200` di atas amber memberikan rasio kontras ~10:1 (WCAG AAA) dan konsisten dengan semua tombol kuning di referensi (`Cek Promo`, `Selengkapnya`). |
| **D5** | **Dua nuansa krem terpisah: `SurfaceCream` (`#F7F7ED`) untuk kartu Dompet Utama, `CardCream` (`#F7F0E6`) untuk Kartu Virtual.** | Terukur langsung dari piksel `Dompet.jpeg` vs `Kartu.jpeg` agar nuansa hangat masing-masing layar akurat. |
| **D6** | **Label tab ke-5 bottom bar tetap `"Profile"` (mengikuti `Navigasi.jpeg` & `ARSITEKTUR.md` §4), sedangkan teks di dalam layar memakai bahasa Indonesia (`"Profil"`, `"Edit Profil"`).** | Menjaga konsistensi persis dengan `Navigasi.jpeg` dan `ARSITEKTUR.md`, semua tetap disimpan di `strings.xml`. |
| **D7** | **Pembagian kerja mengikuti rencana 3 sesi pengguna (`Sesi 1: M0–M2`, `Sesi 2: M3–M5`, `Sesi 3: M6–M9`).** | Menyelaraskan instruksi pengguna dengan urutan milestone vertikal `ARSITEKTUR.md` §9; tiap sesi ditutup dengan `./gradlew test` dan `./gradlew assembleDebug` sukses. |
| **D8** | **Ikon dokumen kanan-atas pada tab `Dompet` membuka `reports`; pada tab `Transaksi` membuka `transactions/history`.** | Memenuhi `ARSITEKTUR.md` §5 untuk `Dompet` dan memberi akses 1-ketuk yang intuitif ke riwayat penuh dari layar `Transaksi`. |
| **D9** | **Pembuatan `firestore.rules` pada fase implementasi didelegasikan ke subagent spesialis `firestore-rules-author`.** | Mematuhi standar keamanan lingkungan sekaligus menjaga kesesuaian skema `ARSITEKTUR.md` §3.5. |

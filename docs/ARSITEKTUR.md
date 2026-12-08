# ARSITEKTUR — Dompetku (MVP, Kotlin Android)

Dokumen ini adalah sumber kebenaran teknis. Semua nama file, koleksi, route, dan komponen yang dipakai agent harus identik dengan yang tertulis di sini. Jika agent perlu nama baru, perbarui dokumen ini lebih dulu.

---

## 0. Keputusan & Asumsi (baca dulu)

| # | Keputusan | Alasan |
|---|-----------|--------|
| K1 | **Android native: Kotlin + Jetpack Compose.** Hanya Android. | Sesuai permintaan. Compose memberi kontrol penuh atas piksel, jadi target tampilan 99% mirip realistis. |
| K2 | **Backend: Firebase saja** (Auth + Firestore). Tidak ada server sendiri, tidak ada Neon/Postgres. | Sesuai permintaan. Satu database saja. |
| K3 | **Login: nomor HP (OTP SMS) dan Google.** Setelah login, buat **PIN 6 digit**. | Sesuai permintaan. |
| K4 | **PIN disimpan lokal per perangkat sebagai hash PBKDF2, dienkripsi dengan kunci Android Keystore. Tidak pernah masuk Firestore.** | Hash PIN 6 digit yang bisa dibaca dari klien mudah ditebak offline. Di perangkat baru, pengguna login ulang lalu membuat PIN baru. |
| K5 | **Hubungkan DANA, GoPay, OVO, Jago, dan bank = mode `manual` di MVP.** Pengguna memilih provider, mengisi nama akun dan saldo awal, lalu mencatat transaksi sendiri. | API resmi DANA, GoPay, OVO, dan open banking (SNAP BI) butuh kemitraan, kontrak, dan izin merchant. Tidak bisa dipakai pengembang individu. Antarmuka `BalanceProvider` disiapkan agar sinkronisasi asli bisa dicolok nanti tanpa mengubah UI. |
| K6 | **Semua uang disimpan sebagai `Long` rupiah** (tanpa desimal). ",00" hanya format tampilan. Mata uang tetap IDR. | Menghindari kesalahan floating point. Kantong "Dolar AS" di luar MVP. |
| K7 | **Tombol Transaksi yang butuh pihak ketiga** (Topup Pulsa, PLN, Internet & TV, Kartu Kredit, Jago Amal, Scan QRIS, Tagih Uang) **tampil sama persis tapi bertanda "Segera hadir".** Yang aktif: Transfer Antar Dompet, Catat Pemasukan, Catat Pengeluaran, Laporan. | Tampilan tetap mirip, fitur tidak melebar. |
| K8 | **Merek:** layout, proporsi, dan gaya mengikuti screenshot. Logo, ilustrasi, dan nama Jago/Visa tidak dipakai. Ganti dengan logo dan ikon Dompetku sendiri. | Logo dan aset itu milik pihak lain dan berisiko jika dipublikasikan. |
| K9 | **Gambar 1 (ungu) berbeda gaya dari gambar 2–4 (kuning).** Gambar 1 hanya acuan susunan Beranda. Warna dan gaya mengikuti gambar 2–4. | Gambar 1 tampak seperti mockup, bukan layar app asli. |
| K10 | **Pola: MVVM + Repository.** State dengan `StateFlow`, DI dengan Hilt, navigasi dengan Navigation Compose, satu `MainActivity`. | Standar Android modern, mudah diuji. |
| K11 | **Laporan PDF dibuat di perangkat dengan `android.graphics.pdf.PdfDocument`** (tanpa library tambahan). | Tidak menambah dependensi, tidak butuh server. |
| K12 | **minSdk 26, bahasa UI Indonesia, mode terang saja.** | Cakupan perangkat luas dan sesuai referensi. |

---

## 1. Arsitektur Ringkas

```mermaid
flowchart LR
  subgraph App["Android App (Kotlin, Compose)"]
    UI["feature/* Screen (Compose)"] --> VM["ViewModel (StateFlow, Hilt)"]
    VM --> REPO["data/repository/*"]
    VM --> SEC["core/security/PinManager"]
    VM --> PDF["feature/reports/ReportPdfBuilder"]
  end
  REPO --> FA["Firebase Auth\n(Phone OTP, Google)"]
  REPO --> FS["Cloud Firestore\nusers/{uid}/..."]
  SEC --> KS["DataStore + Android Keystore\n(hash PIN, perangkat saja)"]
  PDF --> FILE["PDF → Downloads / Share"]
```

Alur masuk:

```
Buka app → ada sesi Firebase?
   ├─ tidak → login → (OTP / Google) → belum ada PIN di perangkat? → pin/create → home
   └─ ya    → ada PIN di perangkat?
                ├─ ya    → pin/enter → home
                └─ tidak → pin/create → home
App di background > 60 detik → kunci → pin/enter
```

---

## 2. Struktur Folder Final

Package utama: `id.dompetku.dompetku` (diselaraskan dengan `app/google-services.json`, lihat `docs/KEPUTUSAN.md` A2).

```
dompetku/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml          # version catalog (semua versi di sini)
├── firebase.json
├── firestore.rules                    # Security Rules (bagian 3.5)
├── firestore.indexes.json             # Indeks komposit (bagian 3.5)
├── .gitignore                         # termasuk google-services.json
└── app/
    ├── build.gradle.kts
    ├── google-services.json           # TIDAK di-commit
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   │   ├── font/              # plus_jakarta_sans_regular/medium/semibold/bold/extrabold.ttf
        │   │   ├── drawable/          # ikon fitur (vector), nama = iconKey
        │   │   ├── values/strings.xml # semua teks UI, bahasa Indonesia
        │   │   └── xml/file_paths.xml # FileProvider untuk berbagi PDF
        │   └── java/id/dompetku/dompetku/
        │       ├── DompetkuApp.kt     # @HiltAndroidApp
        │       ├── MainActivity.kt    # setContent { DompetkuTheme { AppNavGraph() } }
        │       ├── di/
        │       │   ├── FirebaseModule.kt   # FirebaseAuth, FirebaseFirestore
        │       │   └── SecurityModule.kt   # PinManager, KeystoreCrypto, DataStore
        │       ├── core/
        │       │   ├── theme/
        │       │   │   ├── Color.kt        # token warna (bagian 6)
        │       │   │   ├── Type.kt         # tipografi Plus Jakarta Sans
        │       │   │   ├── Shape.kt        # radius, bayangan, animasi
        │       │   │   └── Theme.kt        # DompetkuTheme
        │       │   ├── navigation/
        │       │   │   ├── Routes.kt       # konstanta route (bagian 4)
        │       │   │   └── AppNavGraph.kt  # NavHost + logika redirect
        │       │   ├── util/
        │       │   │   ├── RupiahFormat.kt # 12665045 → "Rp12.665.045"
        │       │   │   ├── DateFormat.kt   # "Hari ini, 10:34", rentang bulan
        │       │   │   └── PhoneUtils.kt   # 0812… → +62812…
        │       │   ├── security/
        │       │   │   ├── PinManager.kt       # hash, verifikasi, lockout
        │       │   │   ├── KeystoreCrypto.kt   # enkripsi AES-GCM dengan Keystore
        │       │   │   └── AppLockObserver.kt  # kunci setelah 60 detik di background
        │       │   └── ui/
        │       │       ├── MainScaffold.kt     # Scaffold + bottom bar 5 tab
        │       │       ├── AppBottomBar.kt
        │       │       ├── PrimaryButton.kt
        │       │       ├── PinPad.kt
        │       │       ├── SectionHeader.kt    # judul + aksi "Lihat Semua"
        │       │       ├── HideBalanceText.kt  # saldo + ikon mata
        │       │       ├── PocketTile.kt       # kartu dompet di grid
        │       │       ├── FeatureTile.kt      # ikon fitur + label (+ badge "Segera hadir")
        │       │       ├── TransactionRow.kt
        │       │       └── EmptyState.kt
        │       ├── data/
        │       │   ├── ProvidersCatalog.kt     # daftar provider statis (bagian 3.6)
        │       │   ├── Categories.kt           # daftar kategori statis (bagian 3.7)
        │       │   ├── BalanceProvider.kt      # interface + ManualBalanceProvider
        │       │   ├── model/
        │       │   │   ├── AppUser.kt
        │       │   │   ├── Pocket.kt
        │       │   │   ├── TransactionEntry.kt
        │       │   │   ├── CardItem.kt
        │       │   │   └── ProviderInfo.kt
        │       │   └── repository/
        │       │       ├── AuthRepository.kt
        │       │       ├── UserRepository.kt
        │       │       ├── PocketRepository.kt
        │       │       ├── TransactionRepository.kt
        │       │       └── CardRepository.kt
        │       └── feature/
        │           ├── auth/        LoginScreen.kt, OtpScreen.kt, AuthViewModel.kt
        │           ├── pin/         CreatePinScreen.kt, EnterPinScreen.kt, PinViewModel.kt
        │           ├── home/        HomeScreen.kt, HomeViewModel.kt
        │           ├── pockets/     PocketsScreen.kt, PocketDetailScreen.kt,
        │           │                LinkProviderScreen.kt, PocketFormScreen.kt, PocketsViewModel.kt
        │           ├── transactions/ TransactionsScreen.kt, AddTransactionScreen.kt,
        │           │                TransferScreen.kt, TransactionHistoryScreen.kt,
        │           │                TransactionsViewModel.kt
        │           ├── cards/       CardsScreen.kt, AddCardScreen.kt, CardsViewModel.kt
        │           ├── reports/     ReportScreen.kt, ReportPdfBuilder.kt,
        │           │                ReportExporter.kt, ReportViewModel.kt
        │           └── profile/     ProfileScreen.kt, EditProfileScreen.kt,
        │                            ChangePinScreen.kt, ProfileViewModel.kt
        ├── test/java/id/dompetku/dompetku/
        │   ├── RupiahFormatTest.kt
        │   ├── PinManagerTest.kt
        │   └── TransactionRulesTest.kt
        └── androidTest/java/id/dompetku/dompetku/
            └── PinFlowTest.kt
```

---

## 3. Model Data (Firestore)

Semua data milik pengguna berada di bawah `users/{uid}`. Tidak ada koleksi global.

### 3.1 `users/{uid}`
`displayName`, `phone`, `email`, `photoUrl`, `authMethod` (`phone`|`google`), `currency` (`IDR`), `createdAt`, `updatedAt`.

### 3.2 `users/{uid}/pockets/{pocketId}`
`name`, `type` (`main`|`provider`|`savings`|`cash`), `providerId`, `accountLabel`, `balance` (`Long >= 0`), `syncMode` (`manual`|`api`), `iconKey`, `primary` (`Boolean`), `archived` (`Boolean`), `createdAt`, `updatedAt`.

### 3.3 `users/{uid}/transactions/{txId}`
`type` (`income`|`expense`|`transfer`), `amount` (`Long > 0`), `pocketId`, `toPocketId`, `categoryKey`, `note` (maks 100 karakter), `occurredAt`, `createdAt`.

### 3.4 `users/{uid}/cards/{cardId}`
`holderName`, `pocketId`, `last4`, `theme` (`cream`|`yellow`|`dark`), `createdAt`.

### 3.5 Indeks dan Security Rules
`firestore.indexes.json` komposit:
- `transactions`: `pocketId` asc, `occurredAt` desc
- `transactions`: `type` asc, `occurredAt` desc

### 3.6 Katalog Provider (statis)
- `ewallet`: `gopay`, `dana`, `ovo`, `shopeepay`, `linkaja`
- `bank`: `jago`, `bca`, `bri`, `bni`, `mandiri`, `bsi`, `seabank`, `blu`

### 3.7 Kategori (statis)
- Pengeluaran: `makan`, `transportasi`, `belanja`, `tagihan`, `hiburan`, `kesehatan`, `pendidikan`, `lainnya_keluar`
- Pemasukan: `gaji`, `bonus`, `hadiah`, `lainnya_masuk`

---

## 4. Halaman / Route

Tab bawah (5 item, urutan tetap): **Beranda · Dompet · Transaksi · Kartu · Profile**.

Route didefinisikan sebagai konstanta di `core/navigation/Routes.kt`.

| Route | Layar | Data | Fitur |
|-------|-------|------|-------|
| `login` | `LoginScreen` | Firebase Auth | F01 |
| `login/otp` | `OtpScreen` | Firebase Auth | F01 |
| `pin/create` | `CreatePinScreen` | DataStore | F02 |
| `pin/enter` | `EnterPinScreen` | DataStore | F02 |
| `home` | `HomeScreen` (tab 1) | `pockets`, 5 `transactions` terbaru | F03 |
| `pockets` | `PocketsScreen` (tab 2) | `pockets` | F04 |
| `pockets/new` | `CreatePocketPickerScreen` (di `PocketFormScreen.kt`) | pilihan jenis dompet (referensi "Buat Dompet Baru") | F04, F05 |
| `pockets/form/{type}` | `PocketFormScreen` (`regular`, `savings`, `cash`) | `pockets` | F04 |
| `pockets/edit/{id}` | `PocketFormScreen` (mode ubah dompet) | `pockets/{id}` | F04 |
| `pockets/link` | `LinkProviderScreen` | `ProvidersCatalog`, `pockets` | F05 |
| `pockets/link/{providerId}` | `LinkProviderFormScreen` (di `LinkProviderScreen.kt`) | `ProvidersCatalog`, `pockets` | F05 |
| `pockets/{id}` | `PocketDetailScreen` | `pockets/{id}`, `transactions` per dompet | F04 |
| `transactions` | `TransactionsScreen` (tab 3) | grid fitur + 1 kartu | F06, F07 |
| `transactions/add/{type}?pocketId={pocketId}` | `AddTransactionScreen` (`income` atau `expense`, `pocketId` opsional) | `pockets`, `transactions` | F06 |
| `transactions/transfer?fromPocketId={fromPocketId}` | `TransferScreen` (`fromPocketId` opsional) | `pockets`, `transactions` | F07 |
| `transactions/history?pocketId={pocketId}` | `TransactionHistoryScreen` (`pocketId` opsional) | `transactions`, `pockets` | F06 |
| `cards` | `CardsScreen` (tab 4) | `cards`, `pockets` | F08 |
| `cards/add` | `AddCardScreen` | `cards` | F08 |
| `reports` | `ReportScreen` | `transactions`, `pockets` | F09 |
| `profile` | `ProfileScreen` (tab 5) | `users/{uid}` | F10 |
| `profile/edit` | `EditProfileScreen` | `users/{uid}` | F10 |
| `profile/pin` | `ChangePinScreen` | DataStore | F10 |

Aturan redirect di `AppNavGraph.kt`:
1. Belum login → `login`.
2. Sudah login, belum ada PIN di perangkat → `pin/create`.
3. Sudah login, ada PIN, sesi terkunci → `pin/enter`.
4. Selainnya boleh masuk ke tab.

---

## 5–10. Ringkasan Referensi
- Komponen UI, pemetaan referensi, token visual aktual, alur data F01–F10, dan urutan milestone M0–M9 merujuk penuh pada dokumen `ARSITEKTUR.md` asli, `docs/DESIGN_SPEC.md`, `docs/USULAN_UI.md`, `docs/PETA_NAVIGASI.md`, dan `docs/KEPUTUSAN.md`.
- Milestone M0–M9:
  - M0: Kerangka proyek + 5 tab kosong
  - M1: Login HP & Google + dokumen user & Dompet Utama
  - M2: PIN 6 digit & kunci otomatis 60 detik
  - M3: Tab Dompet (daftar, buat, ubah, arsipkan, detail, hubungkan provider)
  - M4: Catat pemasukan & pengeluaran + riwayat
  - M5: Transfer antar dompet atomik
  - M6: Beranda & tab Transaksi penuh
  - M7: Tab Kartu
  - M8: Laporan PDF
  - M9: Profile, penyempurnaan visual, deploy Security Rules

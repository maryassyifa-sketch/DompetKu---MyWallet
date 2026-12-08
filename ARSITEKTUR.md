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

Catatan tentang "Neon": saya menganggapnya salah satu agent pengerja di Antigravity, bukan database. Arsitektur ini tidak bergantung pada agent tertentu.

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

Aplikasi adalah klien Android yang berbicara langsung ke Firebase. Auth mengurus identitas (OTP atau Google). Firestore menyimpan dompet, transaksi, dan kartu per pengguna, dikunci Security Rules agar hanya pemilik yang bisa membaca dan menulis. Data dibaca sebagai `Flow` dari snapshot listener, sehingga layar ter-update otomatis. Persistensi offline Firestore bawaan Android dibiarkan aktif. PIN hanya menjadi kunci layar di perangkat. Laporan PDF dibuat di perangkat dari data Firestore, jadi tidak perlu Cloud Functions.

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

Package utama: `id.dompetku.app`.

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
        │   │   ├── font/              # plus_jakarta_sans_regular/medium/semibold/bold.ttf
        │   │   ├── drawable/          # ikon fitur (vector), nama = iconKey
        │   │   ├── drawable-nodpi/    # logo provider (dana, gopay, ovo, ...)
        │   │   ├── values/strings.xml # semua teks UI, bahasa Indonesia
        │   │   └── xml/file_paths.xml # FileProvider untuk berbagi PDF
        │   └── java/id/dompetku/app/
        │       ├── DompetkuApp.kt     # @HiltAndroidApp
        │       ├── MainActivity.kt    # setContent { DompetkuTheme { AppNavGraph() } }
        │       ├── di/
        │       │   ├── FirebaseModule.kt   # FirebaseAuth, FirebaseFirestore
        │       │   └── SecurityModule.kt   # PinManager, KeystoreCrypto, DataStore
        │       ├── core/
        │       │   ├── theme/
        │       │   │   ├── Color.kt        # token warna (bagian 6)
        │       │   │   ├── Type.kt         # tipografi Plus Jakarta Sans
        │       │   │   ├── Shape.kt        # radius, bayangan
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
        ├── test/java/id/dompetku/app/
        │   ├── RupiahFormatTest.kt
        │   ├── PinManagerTest.kt
        │   └── TransactionRulesTest.kt
        └── androidTest/java/id/dompetku/app/
            └── PinFlowTest.kt
```

### Dependensi (`libs.versions.toml`)

Agent memakai versi stabil terbaru saat setup dan mencatatnya di file ini.

| Dependensi | Fungsi |
|------------|--------|
| Compose BOM, `material3`, `ui-tooling-preview` | UI |
| `androidx.navigation:navigation-compose` | Navigasi |
| `androidx.lifecycle:lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | ViewModel dan `collectAsStateWithLifecycle` |
| Hilt (`hilt-android`, `hilt-compiler`, `hilt-navigation-compose`) dengan KSP | DI |
| Firebase BoM: `firebase-auth-ktx`, `firebase-firestore-ktx` | Backend |
| `androidx.credentials`, `credentials-play-services-auth`, `googleid` | Login Google (Credential Manager) |
| `androidx.datastore:datastore-preferences` | Simpan hash PIN terenkripsi |
| `kotlinx-coroutines-android`, `kotlinx-coroutines-play-services` | Coroutine dan `await()` untuk Task Firebase |
| `coil-compose` | Memuat foto profil Google |
| Plugin `com.google.gms.google-services` | Membaca `google-services.json` |
| Uji: `junit`, `mockk`, `kotlinx-coroutines-test` | Unit test |

---

## 3. Model Data (Firestore)

Semua data milik pengguna berada di bawah `users/{uid}`. Tidak ada koleksi global.

### 3.1 `users/{uid}`

| Field | Tipe | Wajib | Keterangan |
|-------|------|-------|------------|
| `displayName` | string | ya | Nama tampil, juga nama di kartu |
| `phone` | string | tidak | Format `+62…` |
| `email` | string | tidak | Dari Google |
| `photoUrl` | string | tidak | |
| `authMethod` | string | ya | `phone` atau `google` |
| `currency` | string | ya | Selalu `IDR` |
| `createdAt` | timestamp | ya | |
| `updatedAt` | timestamp | ya | |

### 3.2 `users/{uid}/pockets/{pocketId}`

| Field | Tipe | Wajib | Keterangan |
|-------|------|-------|------------|
| `name` | string | ya | "Dompet Utama", "GoPay", dll. |
| `type` | string | ya | `main`, `provider`, `savings`, `cash` |
| `providerId` | string | tidak | Kunci di `ProvidersCatalog`, wajib jika `type = provider` |
| `accountLabel` | string | tidak | Nama akun atau nomor tersamar, mis. `•••• 1234` |
| `balance` | number (long) | ya | Rupiah, tidak boleh negatif |
| `syncMode` | string | ya | `manual` (MVP) atau `api` (masa depan) |
| `iconKey` | string | ya | Nama drawable ikon |
| `primary` | boolean | ya | Tepat satu dompet per pengguna bernilai true |
| `archived` | boolean | ya | Default false |
| `createdAt`, `updatedAt` | timestamp | ya | |

Penamaan `primary` disengaja. Di Firestore Kotlin, properti bernama `isMain` ikut aturan JavaBean dan tersimpan sebagai field `main`, sehingga data tidak cocok dengan skema. Semua field boolean memakai nama tanpa awalan `is`.

"Dompet Utama" (`type = main`, `primary = true`) dibuat otomatis saat pertama login.

Contoh model (pola yang sama untuk semua model; semua properti punya nilai default karena Firestore butuh konstruktor kosong):

```kotlin
data class Pocket(
    @DocumentId val id: String = "",
    val name: String = "",
    val type: String = "provider",
    val providerId: String? = null,
    val accountLabel: String? = null,
    val balance: Long = 0L,
    val syncMode: String = "manual",
    val iconKey: String = "",
    val primary: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now(),
)
```

### 3.3 `users/{uid}/transactions/{txId}`

| Field | Tipe | Wajib | Keterangan |
|-------|------|-------|------------|
| `type` | string | ya | `income`, `expense`, `transfer` |
| `amount` | number (long) | ya | Lebih dari 0 |
| `pocketId` | string | ya | Dompet sumber (atau tujuan untuk `income`) |
| `toPocketId` | string | tidak | Wajib hanya untuk `transfer` |
| `categoryKey` | string | tidak | Kunci di `Categories`, kosong untuk `transfer` |
| `note` | string | tidak | Maks 100 karakter |
| `occurredAt` | timestamp | ya | Waktu kejadian (bisa diubah pengguna) |
| `createdAt` | timestamp | ya | |

Aturan saldo: `income` menambah `pocketId`; `expense` mengurangi `pocketId`; `transfer` mengurangi `pocketId` dan menambah `toPocketId`. Pengeluaran atau transfer yang membuat saldo negatif ditolak di aplikasi.

### 3.4 `users/{uid}/cards/{cardId}`

| Field | Tipe | Wajib | Keterangan |
|-------|------|-------|------------|
| `holderName` | string | ya | Default dari `displayName` |
| `pocketId` | string | ya | Dompet yang ditampilkan di bawah kartu |
| `last4` | string | tidak | 4 digit, hanya label tampilan |
| `theme` | string | ya | `cream`, `yellow`, `dark` |
| `createdAt` | timestamp | ya | |

Kartu di MVP adalah kartu tampilan (visual) yang terhubung ke satu dompet. Bukan kartu debit sungguhan dan tidak menyimpan nomor kartu lengkap.

### 3.5 Indeks dan Security Rules

`firestore.indexes.json` (komposit):

| Koleksi | Field |
|---------|-------|
| `transactions` | `pocketId` asc, `occurredAt` desc |
| `transactions` | `type` asc, `occurredAt` desc |

Query satu field (`occurredAt` saja) memakai indeks otomatis Firestore dan tidak perlu didaftarkan.

`firestore.rules`:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid} {
      allow read, write: if request.auth != null && request.auth.uid == uid;

      match /pockets/{id} {
        allow read: if request.auth != null && request.auth.uid == uid;
        allow create, update: if request.auth != null && request.auth.uid == uid
          && request.resource.data.balance is int
          && request.resource.data.balance >= 0;
        allow delete: if false;   // pakai archived = true
      }

      match /transactions/{id} {
        allow read: if request.auth != null && request.auth.uid == uid;
        allow create: if request.auth != null && request.auth.uid == uid
          && request.resource.data.amount is int
          && request.resource.data.amount > 0
          && request.resource.data.type in ['income', 'expense', 'transfer'];
        allow update, delete: if false;  // transaksi tidak diubah di MVP
      }

      match /cards/{id} {
        allow read, write: if request.auth != null && request.auth.uid == uid;
      }
    }
  }
}
```

Keterbatasan MVP: Rules tidak bisa memastikan saldo dan transaksi selalu konsisten. Konsistensi dijaga di klien lewat satu `db.runTransaction` per transaksi (bagian 7). Jika nanti ada sinkronisasi asli, pindahkan penulisan saldo ke Cloud Functions.

### 3.6 Katalog Provider (statis, bukan di Firestore)

`data/ProvidersCatalog.kt` berisi daftar tetap. Setiap entri `ProviderInfo`: `id`, `name`, `kind` (`ewallet` atau `bank`), `logoRes`, `colorHex`.

| kind | id |
|------|----|
| ewallet | `gopay`, `dana`, `ovo`, `shopeepay`, `linkaja` |
| bank | `jago`, `bca`, `bri`, `bni`, `mandiri`, `bsi`, `seabank`, `blu` |

Antarmuka untuk sinkronisasi masa depan (`data/BalanceProvider.kt`):

```kotlin
interface BalanceProvider {
    val providerId: String
    suspend fun fetchBalance(pocket: Pocket): Long   // manual: kembalikan pocket.balance
}
class ManualBalanceProvider(override val providerId: String) : BalanceProvider { /* MVP */ }
```

### 3.7 Kategori (statis)

`data/Categories.kt`:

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
| `pockets/new` | `PocketFormScreen` | `pockets` | F04 |
| `pockets/link` | `LinkProviderScreen` | `ProvidersCatalog`, `pockets` | F05 |
| `pockets/{id}` | `PocketDetailScreen` | `pockets/{id}`, `transactions` per dompet | F04 |
| `transactions` | `TransactionsScreen` (tab 3) | grid fitur + 1 kartu | F06, F07 |
| `transactions/add/{type}` | `AddTransactionScreen` (`income` atau `expense`) | `pockets`, `transactions` | F06 |
| `transactions/transfer` | `TransferScreen` | `pockets`, `transactions` | F07 |
| `transactions/history` | `TransactionHistoryScreen` | `transactions` | F06 |
| `cards` | `CardsScreen` (tab 4) | `cards`, `pockets` | F08 |
| `cards/add` | `AddCardScreen` | `cards` | F08 |
| `reports` | `ReportScreen` | `transactions`, `pockets` | F09 |
| `profile` | `ProfileScreen` (tab 5) | `users/{uid}` | F10 |
| `profile/edit` | `EditProfileScreen` | `users/{uid}` | F10 |
| `profile/pin` | `ChangePinScreen` | DataStore | F10 |

Aturan redirect di `AppNavGraph.kt` (start destination dihitung dari state `AuthViewModel`):
1. Belum login → `login`.
2. Sudah login, belum ada PIN di perangkat → `pin/create`.
3. Sudah login, ada PIN, sesi terkunci → `pin/enter`.
4. Selainnya boleh masuk ke tab.

### Daftar fitur MVP

| Kode | Fitur | Kriteria uji |
|------|-------|--------------|
| F01 | Login nomor HP (OTP) dan Google | Login berhasil, dokumen `users/{uid}` dan "Dompet Utama" terbentuk sekali saja |
| F02 | Buat dan masuk dengan PIN 6 digit | 5 kali salah → logout dan wajib login ulang; PIN tidak muncul di Firestore |
| F03 | Beranda ringkasan | Total saldo semua dompet, 5 aktivitas terbaru, ikon mata menyembunyikan saldo |
| F04 | Dompet: tambah, ubah, arsipkan, lihat detail | "Aset Saya" = jumlah saldo dompet tidak diarsipkan |
| F05 | Hubungkan provider (mode manual) | Memilih GoPay/DANA/OVO/Jago/bank membuat dompet dengan `syncMode = manual` |
| F06 | Catat pemasukan dan pengeluaran | Saldo dompet berubah tepat sebesar nominal; riwayat bisa difilter |
| F07 | Transfer antar dompet | Saldo asal berkurang dan tujuan bertambah dalam satu operasi atomik |
| F08 | Kartu tampilan | Tambah kartu, tampil nama dan saldo dompet terkait |
| F09 | Laporan keuangan PDF | Unduh/bagikan PDF sesuai periode dan dompet; angka sama dengan riwayat |
| F10 | Profil dan keamanan | Ubah nama, ganti PIN, keluar |

---

## 5. Komponen UI Utama

| Composable | File | Dipakai di |
|------------|------|------------|
| `MainScaffold` | `core/ui/MainScaffold.kt` | 5 tab |
| `AppBottomBar` | `core/ui/AppBottomBar.kt` | `MainScaffold` |
| `PinPad` | `core/ui/PinPad.kt` | create/enter/change PIN |
| `HideBalanceText` | `core/ui/HideBalanceText.kt` | Beranda, Dompet, Kartu |
| `PocketTile` | `core/ui/PocketTile.kt` | Grid Dompet |
| `FeatureTile` | `core/ui/FeatureTile.kt` | Beranda, Transaksi |
| `TransactionRow` | `core/ui/TransactionRow.kt` | Beranda, riwayat, detail dompet |
| `SectionHeader` | `core/ui/SectionHeader.kt` | Beranda, Transaksi |
| `PrimaryButton` | `core/ui/PrimaryButton.kt` | Semua form |
| `EmptyState` | `core/ui/EmptyState.kt` | Daftar kosong |
| `BalanceHeroCard` | `feature/home/HomeScreen.kt` | Kartu saldo di Beranda |
| `VirtualCard` | `feature/cards/CardsScreen.kt` | Kartu vertikal |

### Pemetaan layar referensi → layar Dompetku

| Referensi | Dompetku | Perubahan |
|-----------|----------|-----------|
| **Kantong** (judul, ikon menu `•••` dan ikon dokumen, kolom cari, tab Semua / Kantong saya / Investasi / Dik… / +, kartu "Aset Saya" dengan ikon info dan mata, grid 2 kolom, banner ungu bawah) | **Dompet** | Judul "Dompet". Tab: Semua, Dompet saya, Provider. Grid berisi Dompet Utama dan dompet provider; kartu "Hubungkan GoPay" tetap ada untuk provider yang belum dihubungkan. Deposito, Dolar AS, Emas tidak ada. Banner bawah memuat teks Dompetku. Ikon dokumen di kanan atas membuka `reports`. |
| **Transaksi** (judul, "Transfer & Bayar" grid 4×2, tombol pil Tagih Uang dan Scan QRIS, "Kartu Debit" + Lihat Semua, kartu dengan saldo) | **Transaksi** | Label diganti: Transfer Antar Dompet, Catat Pemasukan, Catat Pengeluaran, Laporan, dan 4 tile bertanda "Segera hadir" (Topup Pulsa & Data, PLN, Internet & TV, Fitur Lainnya). Pil "Tagih Uang" dan "Scan QRIS" tampil dengan badge "Segera hadir". Bagian bawah: "Kartu Dompetku" + Lihat Semua. |
| **Kartu** (judul, pil "Cek Promo", tombol `?`, tombol `+`, kartu vertikal berisi nama pemilik, baris dompet + saldo di bawah) | **Kartu** | "Cek Promo" diganti "Panduan". `?` membuka bottom sheet bantuan. `+` membuka `cards/add`. |
| **Beranda** (gambar 1: header logo + avatar inisial, kartu saldo, 5 aksi cepat, banner, Shortcut 4×2, Aktivitas Terbaru) | **Beranda** | Kartu "Saldo Total" dengan chip dompet utama dan "Lihat Semua Dompet". Aksi cepat: Transfer, Dompet, Catat, Laporan, Lainnya. Shortcut 4×2 diisi fitur MVP dan "Segera hadir". Aktivitas Terbaru dari 5 transaksi terakhir. |
| (tidak ada di referensi) | **Profile** | Avatar inisial, nama, nomor/email, Edit Profil, Ganti PIN, Keluar. Gaya kartu dan jarak sama dengan layar lain. |

---

## 6. Desain Visual (token awal)

Nilai hex di bawah adalah **perkiraan dari screenshot**. Agent wajib mengambil warna aktual dengan eyedropper dari gambar 2–4 dan memperbarui `Color.kt` sebelum membangun layar.

| Token (`Color.kt`) | Perkiraan | Dipakai untuk |
|--------------------|-----------|---------------|
| `Primary` | `#FFAA00` | Aksen utama, tab aktif, tombol pil |
| `PrimaryGlow` | `#FFD54F` | Gradien kuning di pojok atas setiap tab |
| `Background` | `#FAFAFA` | Latar layar |
| `Surface` | `#FFFFFF` | Kartu putih |
| `SurfaceCream` | `#F7F1E8` | Kartu Dompet Utama, kartu fisik |
| `Promo` | `#A30BAE` | Banner bawah di Dompet |
| `TextPrimary` | `#111111` | Judul dan angka |
| `TextSecondary` | `#8A8A8A` | Label, tab tidak aktif |
| `Income` | `#1E9E5A` | Nominal pemasukan |
| `Expense` | `#D93025` | Nominal pengeluaran |

Aturan tampilan yang terlihat di referensi dan harus ditiru:
- Judul layar sangat tebal (±34 sp, bold), rata kiri, di atas latar gradien kuning yang memudar ke putih (`Brush.verticalGradient` di belakang header).
- Kartu putih dengan sudut membulat besar (±24 dp) dan bayangan sangat lembut.
- Grid dua kolom di Dompet (`LazyVerticalGrid`), kartu tinggi ±150 dp: ikon besar di kiri atas, nama di bawahnya, saldo tebal di bawah nama.
- Bottom bar 5 item: ikon outline abu-abu; item aktif memakai ikon berwarna dan label lebih besar. Komponen `NavigationBar` Material3 dikustomisasi penuh, tanpa indikator pil bawaan.
- Font: **Plus Jakarta Sans** (400/500/600/700) di `res/font`. Ini pendekatan terdekat yang gratis; bila Anda punya file font aslinya, ganti di sana.
- Status bar transparan dan edge-to-edge (`enableEdgeToEdge()`), gradien kuning menembus area status bar seperti di referensi.
- Teks UI semuanya di `strings.xml`, bahasa Indonesia.

Dilarang: ikon Material default tanpa penyesuaian, bayangan hitam pekat, gradien ungu-biru generik, teks "Lorem ipsum", dan logo atau ilustrasi dari app lain.

---

## 7. Alur Data Fitur Kunci

### F01 — Login
1. Pengguna memilih "Masuk dengan Nomor HP" atau "Masuk dengan Google" di `LoginScreen`.
2. **HP:** `AuthViewModel.sendOtp(phone, activity)` → `AuthRepository.verifyPhone` (`PhoneAuthProvider.verifyPhoneNumber`) → `OtpScreen` → `confirmOtp(code)` → `signInWithCredential`.
   **Google:** `AuthRepository.signInWithGoogle(activityContext)` memakai Credential Manager (`GetGoogleIdOption`) lalu `GoogleAuthProvider.getCredential(idToken)`.
3. `UserRepository.ensureUserDocument(uid)`: jika `users/{uid}` belum ada, buat dokumen dan "Dompet Utama" dalam satu `WriteBatch`.
4. `AppNavGraph` mengarahkan ke `pin/create` atau `pin/enter`.

### F02 — PIN
- **Buat:** pengguna mengetik 6 digit dua kali di `CreatePinScreen`. `PinManager.setPin(pin)` membuat salt acak 16 byte, menghitung PBKDF2-HMAC-SHA256 (`SecretKeyFactory`, 100.000 iterasi), mengenkripsi `salt + hash` lewat `KeystoreCrypto` (AES-GCM, kunci di Android Keystore), lalu menyimpannya di DataStore. PIN asli tidak disimpan.
- **Masuk:** `PinManager.verify(pin)` mendekripsi dan membandingkan hash dengan perbandingan waktu-konstan. Salah → naikkan `failCount`. Jeda 30 detik setelah 3 kali salah. Setelah 5 kali salah → `AuthRepository.signOut()`, hapus data PIN, kembali ke `login`.
- **Kunci otomatis:** `AppLockObserver` (`DefaultLifecycleObserver` pada `ProcessLifecycleOwner`) mencatat waktu `onStop`; jika kembali setelah lebih dari 60 detik, set `locked = true`.

### F04/F05 — Dompet dan hubungkan provider
1. Pengguna menekan kartu "Hubungkan GoPay" atau `+` → `pockets/link`.
2. Memilih provider dari `ProvidersCatalog`, mengisi nama akun, nomor tersamar, dan saldo awal.
3. `PocketRepository.create(Pocket(..., syncMode = "manual"))` → `users/{uid}/pockets/{id}`.
4. `PocketRepository.observeAll()` (`callbackFlow` + `addSnapshotListener`) memperbarui `PocketsScreen` dan total "Aset Saya" secara otomatis.

### F06 — Catat pemasukan/pengeluaran
1. `AddTransactionScreen` memvalidasi: nominal > 0, dompet dipilih, dan untuk pengeluaran saldo cukup.
2. `TransactionRepository.add(entry)` menjalankan `db.runTransaction`: baca dompet, hitung saldo baru, `set` dokumen transaksi, `update` saldo dompet.
3. Kembali ke layar sebelumnya; Beranda dan Dompet ter-update lewat Flow.

### F07 — Transfer antar dompet
Sama dengan F06, tetapi `runTransaction` menyentuh tiga dokumen: dompet asal (kurangi), dompet tujuan (tambah), dan satu dokumen transaksi `type = transfer`. Semua pembacaan dilakukan sebelum penulisan pertama (aturan Firestore transaction). Dompet asal dan tujuan tidak boleh sama.

### F09 — Laporan PDF
1. `ReportScreen`: pilih periode (Bulan ini, Bulan lalu, Pilih tanggal) dan dompet (Semua atau satu).
2. `ReportViewModel.generate()` mengambil transaksi dari Firestore sesuai filter.
3. `ReportPdfBuilder.build(data)` menggambar dokumen dengan `PdfDocument` dan `Canvas` (A4, 595×842 pt, halaman baru otomatis saat tabel penuh):
   - Kop: nama app, nama pengguna, periode, tanggal cetak.
   - Ringkasan: total pemasukan, total pengeluaran, selisih, saldo akhir tiap dompet.
   - Rincian per kategori pengeluaran (nominal dan persentase).
   - Tabel semua transaksi: tanggal, dompet, kategori, catatan, nominal.
4. `ReportExporter.save(bytes, name)` menyimpan ke folder Downloads lewat `MediaStore.Downloads` (tanpa izin penyimpanan di API 29+). `ReportExporter.share(uri)` membuka `Intent.ACTION_SEND` lewat `FileProvider` (`res/xml/file_paths.xml`). Nama file: `laporan-dompetku-YYYY-MM.pdf`.
5. Font Plus Jakarta Sans dimuat dengan `ResourcesCompat.getFont` dan dipakai pada `Paint` agar tampilan PDF konsisten.

---

## 8. Konfigurasi & Environment

Tidak ada file `.env`. Konfigurasi Firebase memakai file bawaan.

| Item | Contoh | Fungsi |
|------|--------|--------|
| `app/google-services.json` | dari Firebase Console | Menghubungkan app ke proyek Firebase. Masuk `.gitignore`. |
| Sidik jari SHA-1 dan SHA-256 | dari `./gradlew signingReport` | Didaftarkan di Firebase untuk build debug dan release. Wajib agar OTP dan Google Sign-In berjalan. |
| Web client ID | `default_web_client_id` dari `google-services.json` setelah Google diaktifkan | Dipakai `GetGoogleIdOption.setServerClientId` |
| Nomor uji Auth | `+62 812-0000-0000` → kode `123456` | Uji OTP tanpa kirim SMS (Firebase Console → Authentication → Sign-in method → Phone) |
| `applicationId` | `id.dompetku.app` | Harus sama dengan yang didaftarkan di Firebase |

Aktifkan di Firebase Console: **Authentication** (Phone dan Google), **Cloud Firestore** (mode produksi, lalu deploy Rules). Verifikasi nomor HP di Android bergantung pada Google Play services dan Play Integrity, jadi uji di perangkat atau emulator yang memiliki Google Play. Kuota SMS OTP di paket gratis terbatas; cek batasnya saat setup dan pakai nomor uji selama pengembangan.

Perintah:

```bash
./gradlew assembleDebug                      # build debug
./gradlew installDebug                       # pasang ke perangkat
./gradlew test                               # unit test
./gradlew connectedAndroidTest               # uji instrumentasi
./gradlew assembleRelease                    # build rilis
firebase deploy --only firestore:rules,firestore:indexes
```

---

## 9. Urutan Pengerjaan untuk Agent (irisan vertikal)

Tiap milestone menghasilkan sesuatu yang bisa dijalankan dan diuji. Jangan melompat.

| M | Hasil | Fitur | Syarat lulus |
|---|-------|-------|--------------|
| M0 | Proyek Gradle, Hilt, Firebase terhubung, tema + token warna, `MainScaffold` 5 tab kosong | — | App terbuka, 5 tab berpindah |
| M1 | Login HP dan Google, dokumen user + Dompet Utama | F01 | Login sukses, dokumen terbentuk sekali |
| M2 | Buat dan masuk PIN, kunci otomatis | F02 | Skenario 5 kali salah lulus |
| M3 | Tab Dompet: daftar, tambah, detail, hubungkan provider | F04, F05 | Total "Aset Saya" benar |
| M4 | Catat pemasukan/pengeluaran + riwayat | F06 | Saldo berubah tepat |
| M5 | Transfer antar dompet | F07 | Dua saldo berubah atomik |
| M6 | Beranda dan tab Transaksi (grid, badge "Segera hadir") | F03 | Sesuai pemetaan bagian 5 |
| M7 | Tab Kartu | F08 | Kartu tampil dengan saldo dompet |
| M8 | Laporan PDF | F09 | Angka PDF sama dengan riwayat |
| M9 | Profile, penyempurnaan tampilan terhadap referensi, Security Rules dideploy | F10 | Perbandingan berdampingan dengan screenshot |

Aturan kerja agent:
- Satu milestone per sesi; tutup dengan `./gradlew test` dan build debug yang sukses.
- Jangan membuat file atau nama baru di luar dokumen ini.
- Semua teks UI berada di `strings.xml`, bahasa Indonesia.
- Setiap milestone UI dibandingkan langsung dengan screenshot terkait sebelum dinyatakan selesai.

---

## 10. Di Luar MVP (dicatat agar tidak melebar)

Sinkronisasi saldo asli (DANA, GoPay, OVO, open banking), Scan QRIS, pembayaran tagihan, topup pulsa, deposito, emas, kantong Dolar AS, biometrik, notifikasi push, mode gelap, iOS, dan grafik analitik.

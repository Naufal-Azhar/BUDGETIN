# Myduit — Android App (Full Native)

Aplikasi pengatur keuangan pribadi. Offline, data lokal di device. 
UI berbahasa Indonesia, format Rupiah (`id-ID`).

Porting dari web app lama (Express + node:sqlite + vanilla JS) ke Kotlin + Jetpack Compose.

---

## Stack

| Komponen | Teknologi |
|---|---|
| Bahasa | Kotlin |
| UI | Jetpack Compose + Material 3 |
| DB | Room (SQLite) |
| Navigasi | Navigation Compose |
| Async | Coroutines + Flow |
| Preferensi | DataStore Preferences |
| Gambar | Coil |
| Build | AGP 9.2.0, Gradle 9.6.0, KSP 2.2.10-2.0.2 |
| minSdk / targetSdk | 26 / 37 |

Detail versi library: lihat `README-library.md` di repo root.

---

## Skema Database (identik dengan web lama)

```mermaid
erDiagram
    CATEGORIES ||--o{ TRANSACTIONS : "memiliki"
    GOALS ||--o{ GOAL_DEPOSITS : "menerima"

    CATEGORIES {
        INTEGER id PK
        TEXT name
        TEXT type "income|expense"
    }
    TRANSACTIONS {
        INTEGER id PK
        TEXT type "income|expense"
        INTEGER amount "> 0"
        INTEGER category_id FK
        TEXT note
        TEXT date "YYYY-MM-DD"
        TEXT photo "path /uploads/xxx.jpg"
        TEXT barcode "≤64 char"
        TEXT created_at
    }
    GOALS {
        INTEGER id PK
        TEXT title
        INTEGER target_amount "> 0"
        TEXT period "monthly|yearly"
        TEXT deadline "YYYY-MM-DD"
        TEXT status "active|done"
        TEXT photo
        TEXT barcode
        TEXT created_at
    }
    GOAL_DEPOSITS {
        INTEGER id PK
        INTEGER goal_id FK "ON DELETE CASCADE"
        INTEGER amount "> 0"
        TEXT date
        TEXT note
        TEXT created_at
    }
```

### Aturan bisnis
- Kategori **tidak bisa dihapus** jika masih dipakai transaksi.
- Duplikat nama+jenis kategori ditolak.
- Hapus target → setorannya ikut terhapus (CASCADE).
- Setoran target **sengaja dipisah** dari transaksi harian (agar saldo bulanan tidak terdistorsi).
- Progres target dihitung dari `SUM(goal_deposits.amount)`, bukan disimpan.

---

## Struktur Kode

```
android/app/src/main/java/com/myduit/app/
├── MyduitApp.kt              # Application + AppContainer
├── AppContainer.kt           # DI sederhana (DB, settings, repo)
├── MainActivity.kt           # Entry, edge-to-edge, setContent
├── data/
│   ├── Entities.kt           # 4 @Entity (snake_case @ColumnInfo agar cocok DB lama)
│   ├── CategoryDao.kt
│   ├── TransactionDao.kt
│   ├── GoalDao.kt
│   ├── MyduitDatabase.kt     # Room builder + seed 14 kategori + reset()
│   ├── MyduitRepository.kt   # Validasi + operasi gabungan
│   ├── PhotoStore.kt         # Simpan/hapus foto di filesDir/uploads
│   └── SettingsStore.kt      # DataStore (dk_hide)
├── backup/
│   ├── BackupManager.kt      # Export/import ZIP (DB + foto)
│   └── LegacyImporter.kt     # Import zip dari web app lama (money.db + uploads/)
└── ui/
    ├── Theme.kt              # Warna/radius (dari style.css lama)
    ├── Format.kt             # fmtIDR, formatWithThousands, tanggal, emoji
    ├── Previews.kt           # @Preview untuk Android Studio
    ├── PhotoPicker.kt        # System photo picker
    ├── nav/MyduitNavHost.kt  # Bottom nav 4 tab
    └── screens/
        ├── ContainerVMFactory.kt
        ├── DashboardScreen.kt / DashboardViewModel.kt
        ├── TransactionsScreen.kt / TransactionsViewModel.kt
        ├── GoalsScreen.kt / GoalsViewModel.kt
        └── MoreScreen.kt / MoreViewModel.kt
```

---

## Fitur v1

| Fitur | Status |
|---|---|
| Dashboard (saldo bulan, ringkasan tahun, bar kategori, mini target) | ✅ |
| Transaksi CRUD + filter (jenis/kategori/cari) + foto bukti | ✅ |
| Target CRUD + setoran + riwayat + tandai selesai + foto | ✅ |
| Kategori CRUD (proteksi hapus terpakai) | ✅ |
| Sembunyikan nominal | ✅ |
| Format ribuan otomatis saat input | ✅ |
| Backup ke ZIP (DB + foto) via SAF | ✅ |
| Restore dari backup | ✅ |
| Import data dari web app lama | ✅ |
| Scan barcode | ⏳ belum |
| PIN/biometrik | ⏳ belum |

---

## Build & Install

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location D:\project\Receipt\android

.\gradlew.bat :app:assembleDebug     # build APK
.\gradlew.bat :app:installDebug      # install ke device/emulator
```

APK: `android/app/build/outputs/apk/debug/app-debug.apk`

Atau buka folder `android/` langsung di Android Studio → Run ▶.

---

## Import Data dari Web Lama

1. Zip isi folder `data/`: `money.db` + folder `uploads/`
   ```
   zip -r backup-lama.zip money.db uploads/
   ```
2. Di app: tab **Lainnya** → **Import data dari aplikasi web lama** → pilih zip
3. App restart otomatis, data langsung muncul

Format ZIP:
```
money.db              # SQLite dari node:sqlite
uploads/<file>        # foto bukti barang
```

Skema DB lama identik dengan Room sekarang, jadi tidak perlu konversi.
File `data/` di repo ini **disimpan** untuk keperluan import ini.

---

## Catatan Teknis

- `PhotoStore` menyimpan relatif `/uploads/xxx.jpg` agar path dari DB lama tetap valid.
- Hapus transaksi/target → file foto ikut dihapus (perbaikan dari web yang bocor file).
- `AppContainer.reset()` dipanggil setelah restore/import karena file `money.db` di disk diganti.
- `android.disallowKotlinSourceSets=false` di `gradle.properties` — workaround KSP 2.2.10-2.0.2 belum aman dengan AGP 9 built-in Kotlin. Hapus saat bump KSP ke 2.3.12+.

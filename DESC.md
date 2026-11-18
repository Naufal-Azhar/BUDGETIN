# DESC.md — Deskripsi Menyeluruh Proyek Myduit

> Dokumen ini menjelaskan **seluruh isi workspace** `D:\project\Receipt` apa adanya: kode, data, aset, build, dokumen lama, dan kondisi runtime. Tujuannya menjadi bahan mentah untuk breakdown UI/UX.
>
> Dicatat: 17 November 2026 · Branch `main` · Working tree belum bersih (perubahan tema Command Code belum di-commit).

---

## 1. Ringkasan Eksekutif

**Myduit** adalah aplikasi Android native untuk mencatat keuangan pribadi secara **offline penuh**. Pengguna mencatat pemasukan/pengeluaran, melihat ringkasan bulanan, menabung untuk target barang, mengelola kategori, dan membuat/merestore backup ZIP. Seluruh data tinggal di perangkat: database Room/SQLite, foto di penyimpanan privat aplikasi, preferensi di DataStore.

Aplikasi adalah hasil **porting dari web app lama** (Express + `node:sqlite` + vanilla JS) ke **Kotlin + Jetpack Compose + Material 3**. UI berbahasa Indonesia, nominal Rupiah, tanggal ISO `YYYY-MM-DD`.

Saat ini aplikasi berada di tahap **v1 fungsional tanpa test otomatis**, dengan tema visual yang sudah diubah mengikuti bahasa desain **Command Code** (kanvas hitam, aksen ungu, label monospace, panel persegi bergaris tipis).

---

## 2. Identitas & Konteks

| Atribut | Nilai |
|---|---|
| Nama aplikasi | Myduit |
| Package / applicationId | `com.myduit.app` |
| Namespace | `com.myduit.app` |
| Jenis | Aplikasi Android native, single-activity |
| Target pengguna | Individu yang mencatat keuangan pribadi harian |
| Bahasa UI | Indonesia (string di-hardcode di Kotlin) |
| Format uang | Rupiah `id-ID`, contoh `Rp 77.777` |
| Format tanggal | ISO `YYYY-MM-DD` untuk data; tampilan `d MMM yyyy` / `d MMM` |
| Mode data | 100% offline, tanpa permission jaringan |
| Penyimpanan | Room (`money.db`), `filesDir/uploads`, DataStore (`myduit_prefs`) |
| Backup | ZIP via Storage Access Framework (SAF) |
| Versi | versionCode `1`, versionName `1.0` |
| SDK | minSdk 26, targetSdk 37, compileSdk 37 |
| Status repo | 2 commit; perubahan tema & audit belum di-commit |

### 2.1 Asal-usul

- Commit `2f92d85` — porting web app lama (Express + vanilla JS) ke Kotlin + Jetpack Compose.
- Commit `2935639` — update tema dark/light.
- Pekerjaan sesi terakhir: port tema Command Code, build debug sukses, screenshot preview di `.preview/`.
- `HANDOFF-AUDIT.md` mencatat perbaikan kritis backup (WAL vs snapshot DB), pembersihan dependency kamera, penghapusan `LegacyImporter`, dan daftar hal yang sengaja tidak diubah.

### 2.2 Catatan penting tentang dokumentasi lama

`android/PROJECT.md` dan `README-library.md` **tidak sepenuhnya sinkron** dengan kode sekarang:

- `PROJECT.md` masih menyebut `LegacyImporter.kt`, `importLegacy`, dan fitur “Import data dari aplikasi web lama”. Kode dan UI-nya sudah dihapus.
- `PROJECT.md` menyebut `MyduitDatabase.reset()`; method itu tidak ada di kode saat ini.
- `PROJECT.md` menyebut skema DB “identik” dan import tanpa konversi; restore sekarang memakai `DataCopier`.
- `README-library.md` mencantumkan CameraX dan `documentfile` yang tidak ada di `build.gradle.kts`, serta `room-ktx` yang juga tidak dipakai eksplisit.
- Dokumentasi menyebut app restart setelah restore; implementasi sekarang mengganti data dalam transaksi Room tanpa restart.

---

## 3. Peta Workspace Lengkap

### 3.1 Root `D:\project\Receipt`

| Path | Isi / fungsi |
|---|---|
| `.git/` | Riwayat Git, branch `main`. |
| `.gitignore` | Mengabaikan `node_modules`, build Android, APK/AAB, keystore, `.idea`, `local.properties`, file OS. |
| `.idea/` | Metadata Android Studio/IntelliJ. |
| `.commandcode/` | Konfigurasi agent; berisi `taste/taste.md`. Preferensi tercatat: pekerjaan harus tetap terisolasi di workspace (tidak menulis/commit/push ke luar). |
| `.preview/` | Screenshot hasil build terbaru: `dashboard-dark.png`, `dashboard-light.png`, `transactions-dark.png`, `goals-dark.png`, `more-dark.png`. |
| `android/` | Seluruh proyek Android (Gradle, source, resource). |
| `data/` | Data legacy dari web lama: `money.db` + `uploads/`. Dipakai sebagai bahan referensi/restore; bukan data runtime app. |
| `data-lama-import.zip` | ZIP legacy berisi `money.db` + 3 foto placeholder. |
| `icon/decfd613f4aacd5f41f1f210bc073b4b.jpg` | Gambar sumber ikon, 1179×981 px (rasio tidak persegi). Mipmap launcher yang terpasang juga berukuran 1179×981, tetapi file-nya hasil re-encode (hash berbeda). |
| `HANDOFF-AUDIT.md` | Catatan audit teknis: bug backup WAL, perbaikan restore, cleanup dependency, keputusan desain. |
| `README-library.md` | Daftar library (sebagian sudah usang). |

### 3.2 Folder `android/`

| Path | Isi |
|---|---|
| `build.gradle.kts` (root) | Plugin AGP 9.2.0, KSP 2.2.10-2.0.2, Kotlin Compose 2.2.10. |
| `settings.gradle.kts` | `rootProject.name = "Myduit"`, hanya module `:app`. |
| `gradle.properties` | JVM args 2 GB, AndroidX, `android.nonTransitiveRClass=true`, workaround `android.disallowKotlinSourceSets=false`. |
| `gradlew`, `gradlew.bat` | Wrapper Gradle 9.6.0. |
| `gradle/wrapper/gradle-wrapper.properties` | Distribusi Gradle 9.6.0. |
| `local.properties` | `sdk.dir` menunjuk SDK lokal pengguna (di-ignore Git). |
| `PROJECT.md` | Dokumentasi proyek (sebagian usang). |
| `app/` | Module aplikasi. |
| `.gradle/`, `.kotlin/`, `build/` | Cache/build output, di-ignore Git. |

### 3.3 Struktur source Kotlin (27 file, ±2.483 baris)

```text
android/app/src/main/java/com/myduit/app/
├── MyduitApp.kt                 # Application; membuat AppContainer
├── AppContainer.kt              # DI manual: DB, settings, repository, state dark
├── MainActivity.kt              # Entry; edge-to-edge; Surface; NavHost
├── data/
│   ├── Entities.kt              # 4 entity Room
│   ├── CategoryDao.kt           # Query kategori
│   ├── TransactionDao.kt        # Query/filter/totals/breakdown transaksi
│   ├── GoalDao.kt               # Goal + GoalWithProgress + deposit
│   ├── MyduitDatabase.kt        # Room DB v1 + seed 14 kategori
│   ├── MyduitRepository.kt      # Validasi + operasi gabungan + backup
│   ├── PhotoStore.kt            # Simpan/hapus/validasi foto privat
│   └── SettingsStore.kt         # DataStore: hideNominal
├── backup/
│   ├── BackupManager.kt         # Export/import ZIP aman
│   └── DataCopier.kt            # Salin tabel dari SQLite lama/backup ke Room
└── ui/
    ├── Theme.kt                 # Token warna, tipografi, shape, system bar
    ├── Format.kt                # Rupiah, tanggal, emoji, deadline
    ├── Previews.kt              # @Preview Android Studio
    ├── PhotoPicker.kt           # System Photo Picker
    ├── nav/
    │   └── MyduitNavHost.kt     # Bottom nav 4 tab + toggle tema
    └── screens/
        ├── ContainerVMFactory.kt
        ├── DashboardScreen.kt / DashboardViewModel.kt
        ├── TransactionsScreen.kt / TransactionsViewModel.kt
        ├── GoalsScreen.kt / GoalsViewModel.kt
        └── MoreScreen.kt / MoreViewModel.kt
```

### 3.4 Resource Android

| Path | Isi |
|---|---|
| `res/values/strings.xml` | Hanya `app_name = Myduit`. |
| `res/values/colors.xml` | Token Command Code: `bg #000000`, `surface #09090B`, `ink #FAFAFA`, `ink_soft #A1A1AA`, `brand #2E1B9C`, `brand_text #556AF3`, `border #222225`, `window_bg #000000`. |
| `res/values/themes.xml` | `Theme.Myduit` parent `android:Theme.Material.NoActionBar`; status/nav bar transparan; `windowLightStatusBar=false`; `windowBackground=@color/window_bg`. |
| `res/values-night/themes.xml` | Sama dengan versi light (aplikasi mengatur ikon system bar dari Compose). |
| `res/mipmap/ic_launcher.png` | 1179×981 px. |
| `res/mipmap/ic_launcher_round.png` | 1179×981 px. |
| `AndroidManifest.xml` | Satu activity; `allowBackup=false`; tanpa permission apa pun; `adjustResize`. |

Catatan: tidak ada folder `drawable/`, `font/`, `xml/`, `values-v31/`, atau splash screen khusus.

### 3.5 Build output

- APK debug: `android/app/build/outputs/apk/debug/app-debug.apk` — **22,18 MB**.
- Build terakhir sukses (`:app:assembleDebug`).
- Ada artifact audit lama: `android/app/build/runtime-audit/more.xml`, `more-scroll.xml`.
- Build log menunjukkan JDK 25 terdeteksi, Kotlin fallback ke target JVM 24; `compileOptions` proyek tetap Java 17.

### 3.6 Data legacy (`data/`)

Database SQLite lama:

| Tabel | Jumlah baris |
|---|---|
| `categories` | 14 |
| `transactions` | 19 |
| `goals` | 4 |
| `goal_deposits` | 7 |

Detail data legacy:

- Rentang transaksi: `2026-08-01` sampai `2026-10-19`.
- 0 transaksi punya foto; 0 goal punya foto.
- 1 goal punya `barcode` (`8991234567890`).
- `PRAGMA user_version = 0`.
- Contoh transaksi: expense Rp 500.000 (Belanja), income Rp 8.500.000 (Gaji bulan ini), expense Rp 325.000 (Belanja bulanan), expense Rp 78.000 (Makan malam), expense Rp 52.000 (Ojek + bensin).
- Contoh goal: “Sepatu lari” Rp 1.200.000 (monthly), “Laptop baru” Rp 15.000.000 (yearly), “Dana darurat” Rp 6.000.000, “Kamera mirrorless” Rp 8.500.000.
- `uploads/` berisi 3 file PNG **1×1 px, 70 byte** (placeholder, bukan foto nyata).
- `data-lama-import.zip` berisi 4 entry: `money.db` 32.768 byte + 3 PNG placeholder.

`data/` **bukan** database yang dipakai aplikasi saat runtime. Database runtime ada di perangkat (`/data/data/com.myduit.app/databases/money.db`). Saat ini emulator preview menyimpan satu transaksi uji `Rp 77.777` (kategori Belanja), berbeda dari data legacy.

---

## 4. Stack & Konfigurasi Build

| Komponen | Versi / detail |
|---|---|
| Bahasa | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Compose BOM | 2025.10.00 |
| Compose Compiler | Plugin Kotlin Compose 2.2.10 |
| AGP | 9.2.0 |
| Gradle | 9.6.0 |
| KSP | 2.2.10-2.0.2 |
| Room | 2.7.0 (`room-runtime` + `room-compiler` via KSP) |
| DataStore | 1.1.1 (`preferences`) |
| Navigation | `navigation-compose` 2.9.0 |
| Lifecycle | runtime-ktx & viewmodel-compose 2.8.7 |
| Activity | activity-compose 1.10.0 |
| Core | core-ktx 1.15.0 |
| Gambar | Coil Compose 2.7.0 |
| Coroutines | kotlinx-coroutines-android 1.9.0 |
| Ikon | `material-icons-extended` |
| Animasi | `compose-animation` |
| Release | `isMinifyEnabled = false` |
| Test | **Tidak ada** `src/test` maupun `src/androidTest` |

Dependency handling:

- `RepositoriesMode.FAIL_ON_PROJECT_REPOS`, repository `google()` + `mavenCentral()`.
- Tidak ada Hilt/Koin; DI manual lewat `AppContainer`.
- Tidak ada WorkManager, Retrofit, Firebase, analytics, atau permission runtime.

---

## 5. Arsitektur Runtime

### 5.1 Alur startup

```text
MyduitApp.onCreate()
  └── AppContainer(applicationContext)
        ├── database  → MyduitDatabase.get(ctx)  (Room "money.db")
        ├── settings  → SettingsStore(ctx)      (DataStore "myduit_prefs")
        ├── repository→ MyduitRepository(db, ctx)
        └── dark      → MutableStateFlow(true)  (default hitam)
MainActivity.onCreate()
  └── enableEdgeToEdge()
  └── MyduitTheme(container)
        ├── collect dark
        ├── atur isAppearanceLightStatus/NavigationBars
        └── MaterialTheme(colorScheme, typography, shapes)
              └── Surface(background)
                    └── MyduitNavHost(container)
```

### 5.2 Lapisan & tanggung jawab

```text
Compose Screen
  │  collectAsStateWithLifecycle()
  ▼
ViewModel (per tab)
  │  StateFlow / suspend call
  ▼
MyduitRepository
  │  validasi + orkestrasi
  ├── CategoryDao / TransactionDao / GoalDao
  ├── PhotoStore
  ├── SettingsStore
  └── BackupManager → DataCopier
        ▼
      Room SQLite
```

- **Screen** hanya bertanggung jawab UI dan event; form memakai state lokal `remember`.
- **ViewModel** menyediakan flow dan operasi suspend; dibuat lewat `ContainerVMFactory` (bukan reflection).
- **Repository** adalah satu-satunya pintu operasi data dan validasi.
- **DAO** menyediakan query reaktif (`Flow`) dan operasi tulis.
- **BackupManager** berjalan di `Dispatchers.IO`, dilindungi `Mutex`, dan memakai `NonCancellable` saat commit restore.

### 5.3 State & lifecycle

- Data list/total berasal dari Room `Flow`, otomatis refresh saat DB berubah.
- `hideNominal` dari DataStore, dipakai Dashboard, Goals, dan formatter.
- `dark` hanya `MutableStateFlow` di `AppContainer`; **tidak dipersistensi** dan reset ke `true` saat proses aplikasi mati.
- Tab memakai Navigation Compose dengan `saveState`/`restoreState`; transisi fade + slide 140–220 ms.
- Tidak ada state loading global, offline banner, atau error boundary.

### 5.4 Threading

- Query Room reaktif berjalan di background secara internal.
- Backup/restore eksplisit `withContext(Dispatchers.IO)`.
- **Catatan:** `PhotoStore.copyFromUri()` adalah `suspend` tetapi tidak memindahkan dispatcher; pemanggilan dari `rememberCoroutineScope()` (Main) berarti penyalinan file bisa berjalan di main thread.

---

## 6. Model Domain & Database

### 6.1 Skema Room (`money.db`, version 1, exportSchema=false)

```mermaid
erDiagram
    CATEGORIES ||--o{ TRANSACTIONS : "category_id"
    GOALS ||--o{ GOAL_DEPOSITS : "goal_id (CASCADE)"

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
        TEXT photo "path /uploads/xxx"
        TEXT barcode "<= 64 char"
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
        INTEGER goal_id FK
        INTEGER amount "> 0"
        TEXT date
        TEXT note
        TEXT created_at
    }
```

### 6.2 Aturan bisnis yang diterapkan repository

- Nama kategori wajib tidak kosong; jenis hanya `income`/`expense`.
- Duplikat kombinasi nama + jenis kategori ditolak (`dupCount`).
- Kategori tidak bisa dihapus jika masih dipakai transaksi (`usageCount`).
- Transaksi: jenis valid, nominal > 0, tanggal regex `YYYY-MM-DD`.
- Target: judul wajib, target > 0, periode `monthly`/`yearly`, deadline valid.
- Setoran: nominal > 0, tanggal valid.
- Hapus transaksi/goal ikut menghapus file foto.
- Progress goal dihitung `SUM(goal_deposits.amount)`, bukan kolom tersimpan.
- Goal berstatus `done` tetap ditampilkan; ordering: aktif dulu, lalu deadline terdekat.
- Barcode hanya divalidasi panjang ≤ 64; belum ada UI scan.

### 6.3 Seed kategori (14)

| Income | Expense |
|---|---|
| Gaji | Makan & Minum |
| Bonus | Transportasi |
| Freelance | Tagihan |
| Investasi | Belanja |
| Hadiah | Hiburan |
| Lain-lain | Kesehatan |
| | Pendidikan |
| | Lain-lain |

### 6.4 Query penting

- `TransactionDao.observeFiltered`: filter bulan (`substr(date,6,2)`), tahun (`substr(date,1,4)`), tipe, kategori, dan `note LIKE %q%`; urut tanggal + id menurun.
- `totals`: agregasi income/expense/count untuk bulan+tahun.
- `categoryBreakdown`: group by `category_id, type` untuk tahun + bulan.
- `GoalDao.observeAll`: subquery `SUM(goal_deposits)` sebagai `deposited`; aktif dulu, deadline naik.
- `observeDeposits`: riwayat setoran per goal, tanggal + id menurun.

---

## 7. Fitur & Inventaris Layar (Bahan UI/UX)

### 7.1 Information Architecture

Bottom navigation 4 tab:

1. **Beranda** — ikon BarChart
2. **Transaksi** — ikon ReceiptLong
3. **Target** — ikon Savings
4. **Lainnya** — ikon MoreHoriz

Di atas bottom bar, pojok kiri, ada **FilledIconButton** untuk toggle terang/hitam. Bottom bar hanya tampil pada tab utama; halaman form/detail berupa dialog di atas tab.

### 7.2 Dashboard / Beranda

**Tujuan pengguna:** melihat kondisi uang bulan ini sekilas dan ke mana pengeluaran pergi.

**Komposisi (LazyColumn, padding 16 dp, spacing 12 dp):**

| Urutan | Komponen | Isi | Perilaku |
|---|---|---|---|
| 1 | Header | `//` mono + “Myduit” headline | Statis |
| 2 | Hero card | Gradien ungu `#2E1B9C → #556AF3`, label “Sisa bulan ini”, saldo `income - expense` bulan berjalan, dua chip “Masuk” dan “Keluar” | Bukan tombol; hanya informasi |
| 3 | Year card | “Tahun ini”, baris Pemasukan (hijau), Pengeluaran (merah), Selisih (putih) | Angka dari breakdown bulan berjalan (label “Tahun ini” menyesatkan) |
| 4 | Section label | `// pengeluaran per kategori` | Hanya tampil jika ada pengeluaran |
| 5 | Category bar | Nama kategori + nominal, progress bar relatif terhadap pengeluaran terbesar | Bukan filter/klik |
| 6 | Section label | `// target aktif` | Hanya jika ada goal aktif |
| 7 | Goal mini card | Emoji, judul, persentase, progress bar, “terkumpul / target” | Bukan klik |
| 8 | Spacer | 80 dp | Ruang untuk navbar |

**State:**
- Kosong total: tetap menampilkan hero Rp 0 dan year card Rp 0; section kategori/target hilang.
- `hideNominal` aktif: saldo dan nominal ditampilkan `Rp ••••`.
- Tidak ada loading indicator, error state, pull-to-refresh, atau pemilih bulan/tahun.

**Gesekan/kandidat breakdown:**
- Bulan/tahun terkunci pada saat ViewModel dibuat; tidak ada navigasi periode.
- “Tahun ini” menjumlahkan breakdown bulanan, bukan setahun.
- Hero tidak bisa diklik untuk detail.
- Tidak ada breakdown pemasukan, hanya pengeluaran.
- Bar kategori tidak menunjukkan persentase atau selisih vs budget.

### 7.3 Transaksi

**Tujuan pengguna:** mencari, memfilter, mencatat, mengedit, dan menghapus transaksi.

**Komposisi:**

| Bagian | Detail |
|---|---|
| Search field | Placeholder “Cari catatan…”, container `surfaceVariant`, sudut 0 dp, ikon clear saat ada query |
| Filter chips | “Semua”, “Masuk”, “Keluar” (single-select) |
| List | `LazyColumn`, spacing 8 dp; tiap `TrxCard` |
| TrxCard | Emoji kategori, nama kategori, catatan (1 baris), tanggal `d MMM`, nominal kanan (hijau/merah, mono) |
| FAB | Lingkaran/rounded square ungu `#2E1B9C`, ikon `+`, membuka form |
| Empty state | Teks tengah “Belum ada transaksi” |

**Form dialog (AlertDialog):**
- Chip jenis: Pengeluaran / Pemasukan (default expense).
- Nominal: numeric keyboard, format ribuan otomatis.
- Kategori: `ExposedDropdownMenu` yang difilter sesuai jenis.
- Tanggal: **text field manual** `YYYY-MM-DD` (default hari ini).
- Catatan: text field satu baris.
- Foto: tombol “Foto” membuka system Photo Picker; preview 56 dp; tombol “Hapus foto”.
- Tombol: Simpan; Batal; Hapus (hanya saat edit).
- Error validasi tampil sebagai teks merah di bawah form.

**State & perilaku:**
- List hanya menampilkan bulan + tahun berjalan; tidak ada pemilih periode.
- `categoryId` ada di ViewModel tetapi **tidak ada UI filter kategori**.
- `hideNominal` **tidak diterapkan** di daftar transaksi.
- Hapus langsung dieksekusi tanpa konfirmasi/undo.
- Hasil simpan/hapus hanya menutup dialog; error memakai Toast.

### 7.4 Target

**Tujuan pengguna:** membuat target barang, mencatat setoran, memantau progres, dan menandai selesai.

**Komposisi list:**

| Bagian | Detail |
|---|---|
| List | `LazyColumn`, spacing 8 dp |
| GoalCard | Foto 48 dp atau emoji, judul, deadline, chip “Selesai”, “terkumpul / target”, progress bar |
| FAB | Ungu, ikon `+` |
| Empty state | “Belum ada target” |

**Form Target (AlertDialog):**
- Nama barang.
- Harga target (format ribuan).
- Chip periode: Bulanan / Tahunan (mengubah default deadline).
- Tenggat: text field `YYYY-MM-DD`.
- Foto: picker + preview 56 dp.
- Simpan / Batal.

**Detail Target (AlertDialog):**
- Foto besar 140 dp (jika ada).
- “Terkumpul: Rp X / Rp Y” + progress bar.
- “Tenggat: …”.
- Tombol “Setor” untuk membuka field nominal + catatan dan tombol “Tambah Setor”.
- Riwayat setoran: nominal, tanggal, catatan, ikon hapus per baris.
- Aksi: “Sudah Dibeli” (mark done), “Edit”, ikon hapus, “Tutup”.
- Error tampil sebagai teks merah.

**State & perilaku:**
- Goal selesai tetap tampil (ordering di bawah goal aktif).
- Hapus goal/setoran tanpa konfirmasi.
- Setoran sengaja tidak masuk transaksi harian agar saldo bulanan tidak terdistorsi.
- Tidak ada estimasi “kurang berapa” atau “berapa per bulan untuk mencapai deadline”.

### 7.5 Lainnya

**Tujuan pengguna:** preferensi privasi, kategori, dan backup.

**Komposisi:**

| Bagian | Detail |
|---|---|
| Header | `//` + “Lainnya” |
| Switch card | “Sembunyikan nominal” + subtitle “Tampil nominal jadi ••••” |
| Section | `// kategori` |
| Category row | Nama, label “Pemasukan”/“Pengeluaran”, ikon hapus |
| Tombol | Outlined “Tambah Kategori” |
| Section | `// backup & data` |
| Tombol | “Backup ke file ZIP” (CreateDocument `application/zip`) |
| Tombol | “Restore dari backup” (OpenDocument `*/*`) |
| Helper text | “Backup berisi database + foto. Restore mengganti semua data lokal.” |
| Spacer | 80 dp |

**Dialog Tambah Kategori:** nama, chip Pengeluaran/Pemasukan, Tambah/Batal.

**Feedback:** semua pesan sukses/gagal memakai Toast (`Backup dibuat`, `Restore selesai`, pesan exception). Tidak ada progress dialog, konfirmasi restore, atau ringkasan isi backup sebelum restore.

**Catatan:** fitur import dari web lama sudah dihapus; tidak ada tombol/UI-nya.

### 7.6 Inventaris dialog

| Dialog | Field/aksi | Catatan UX |
|---|---|---|
| `TrxFormDialog` | Jenis, nominal, kategori, tanggal, catatan, foto, simpan, hapus, batal | Tanggal manual; kategori dropdown; tidak bisa ganti tipe tanpa reset kategori |
| `GoalFormDialog` | Judul, target, periode, tenggat, foto, simpan, batal | Tidak ada field setoran awal |
| `GoalDetailSheet` | Foto, progres, tenggat, form setoran, riwayat, aksi | Nama “Sheet” tetapi memakai AlertDialog, bukan bottom sheet |
| `AddCategoryDialog` | Nama, jenis, tambah, batal | Duplikat ditolak repository |

### 7.7 Feedback, empty, dan error

- **Toast** untuk sukses/gagal di luar dialog.
- **Teks merah** di dalam dialog untuk error simpan.
- **Empty state** hanya teks satu baris; tanpa ilustrasi/CTA.
- Tidak ada loading state, skeleton, progress backup, disabled state saat proses, atau retry.
- Tidak ada konfirmasi untuk aksi destruktif (hapus transaksi, goal, setoran, kategori bila tidak terpakai, restore).
- Tidak ada undo/snackbar action.

---

## 8. Design System yang Sekarang Dipakai

Tema diambil dari token Command Code (`commandcode.ai`) dan diterapkan ke Material 3.

### 8.1 Palet

| Token | Light | Dark |
|---|---|---|
| background | `#FFFFFF` | `#000000` |
| surface | `#FFFFFF` | `#09090B` |
| onBackground/onSurface | `#09090B` | `#FAFAFA` |
| surfaceVariant | `#F4F4F5` | `#18181B` |
| onSurfaceVariant | `#71717A` | `#A1A1AA` |
| primary (CTA) | `#18181B` | `#FAFAFA` |
| onPrimary | `#FAFAFA` | `#18181B` |
| secondary (brand text/aksen) | `#556AF3` | `#556AF3` |
| secondaryContainer | `#EDEBFF` | `#191938` |
| onSecondaryContainer | `#2E1B9C` | `#C7B8F5` |
| tertiary (income) | `#00A544` | `#4ADE80` |
| error (expense) | `#D1242F` | `#F85149` |
| outline/outlineVariant | `#E4E4E7` | `#222225` |
| brand fill (FAB/hero) | `#2E1B9C` | `#2E1B9C` |

### 8.2 Tipografi

- **Sans** (default sistem/Roboto) untuk judul, isi, dan nama.
- **Monospace** untuk label, chip, metadata, tanggal, dan nominal.
- Heading letter spacing rapat (`-0.5 sp` untuk headline besar).
- Label letter spacing `+0.4 sp`.
- `bodySmall` memakai monospace.

### 8.3 Shape, spacing, elevation

| Elemen | Nilai |
|---|---|
| Panel/card | `RoundedCornerShape(0.dp)` — persegi |
| `Shapes.extraSmall` | 2 dp |
| `Shapes.small` | 4 dp |
| `Shapes.medium` | 6 dp |
| `Shapes.large` | 8 dp |
| `Shapes.extraLarge` | 2 dp (dialog persegi) |
| Tombol Material 3 | default pill/full |
| Border panel | 1 dp `outlineVariant` |
| Padding konten | 12–16 dp |
| Jarak antar item | 8–12 dp |
| Bottom spacer | 80 dp |
| Elevation | 0 (mengandalkan border dan kontras surface) |

### 8.4 Komponen visual yang sudah diterapkan

- Hero gradien ungu → periwinkle dengan border putih transparan.
- Panel gelap `#09090B` dengan border 1 px.
- Section label monospace `// …`.
- Progress bar persegi dengan track `surfaceVariant` dan fill ungu/periwinkle.
- Bottom nav hitam, divider 1 px, indikator tab ungu gelap.
- Tombol utama putih (dark) / hitam (light) berbentuk pill.
- FAB ungu dengan ikon putih.
- Dialog persegi dengan surface `#141416` (dark).

### 8.5 System bar & window

- Edge-to-edge.
- Ikon status/navigation bar diatur dinamis berdasarkan `dark` lewat `WindowCompat`.
- Window background hitam agar splash tidak putih.
- Default aplikasi: **mode hitam**.
- Toggle tema tidak disimpan; proses app mati mengembalikan ke hitam.

### 8.6 Bukti visual

Screenshot di `.preview/`:

- `dashboard-dark.png` — hero ungu, panel bordered, nav hitam.
- `dashboard-light.png` — kanvas putih, panel putih bordered, aksen tetap ungu.
- `transactions-dark.png` — search, chip filter, kartu transaksi bordered, FAB ungu.
- `goals-dark.png` — empty state “Belum ada target”, FAB ungu.
- `more-dark.png` — switch, daftar kategori bordered, section label mono.

---

## 9. Format & Konten

### 9.1 Uang

- `fmtIDR(v)` → `Rp 8.500.000` (Locale `id-ID`, `NumberFormat`).
- `fmtIDR(v, hide)` → `Rp ••••` jika mode sembunyikan aktif.
- Input nominal memakai `formatWithThousands`: hanya digit, titik tiap 3 digit dari kanan.
- Tidak ada desimal, tidak ada multi-currency.

### 9.2 Tanggal

- Data disimpan `YYYY-MM-DD`.
- Tampilan penuh: `d MMM yyyy` (contoh `19 Okt 2026`).
- Tampilan pendek: `d MMM` (contoh `19 Okt`).
- Deadline default: akhir bulan berjalan (monthly) atau 31 Desember (yearly).
- Input tanggal masih manual, belum memakai DatePicker.

### 9.3 Emoji

Kategori dan goal memakai emoji sebagai ikon:

- Kategori: gaji 💼, bonus 🎁, freelance 💻, investasi 📈, hadiah 🎀, makan 🍽️, transport 🚗, tagihan 🧾, belanja 🛍️, hiburan 🎬, kesehatan 💊, pendidikan 📚, income fallback 💰, lainnya 📦.
- Goal: hp/phone 📱, sepatu 👟, laptop 💻, motor 🏍️, mobil 🚗, rumah 🏠, liburan ✈️, nikah 💍, pendidikan 📚, gadget 🎧, fallback 🎯.

### 9.4 Copy UI (inventaris)

- “Sisa bulan ini”, “Masuk”, “Keluar”, “Tahun ini”, “Pemasukan”, “Pengeluaran”, “Selisih”.
- “Pengeluaran per kategori”, “Target aktif”.
- “Cari catatan…”, “Semua”, “Masuk”, “Keluar”, “Belum ada transaksi”.
- “Catat Transaksi”, “Edit Transaksi”, “Nominal (Rp)”, “Kategori”, “Tanggal (YYYY-MM-DD)”, “Catatan”, “Foto”, “Hapus foto”, “Simpan”, “Batal”, “Hapus”.
- “Target Baru”, “Edit Target”, “Nama barang”, “Harga target (Rp)”, “Bulanan”, “Tahunan”, “Tenggat (YYYY-MM-DD)”.
- “Terkumpul”, “Tenggat”, “Setor”, “Nominal setor (Rp)”, “Tambah Setor”, “Riwayat setoran”, “Belum ada setoran”, “Sudah Dibeli”, “Edit”, “Tutup”.
- “Lainnya”, “Sembunyikan nominal”, “Tampil nominal jadi ••••”, “Kategori”, “Tambah Kategori”, “Kategori Baru”, “Nama”, “Backup & Data”, “Backup ke file ZIP”, “Restore dari backup”, “Backup berisi database + foto. Restore mengganti semua data lokal.”
- “Backup dibuat”, “Restore selesai”, “Restore gagal”.

---

## 10. Foto, Backup, dan Restore

### 10.1 Foto

- Disimpan di `filesDir/uploads/` (privat aplikasi).
- Path database relatif `/uploads/<timestamp>-<random>.<ext>`.
- Ekstensi ditentukan MIME: png/webp, default jpg.
- Validasi path mencegah traversal (`..`, slash, null, di luar root).
- Foto dihapus saat transaksi/goal dihapus.
- Tidak ada kompresi/resize; tidak ada kamera langsung (hanya system Photo Picker).
- Tidak ada permission kamera/galeri di manifest.

### 10.2 Export backup

- Trigger: tombol “Backup ke file ZIP” → SAF `CreateDocument("application/zip")`.
- Nama file default `myduit-backup.zip`.
- Isi ZIP: `myduit.db`, `uploads/<file>`, `manifest.json` (`{"format":"myduit-backup","version":1}`).
- Snapshot DB dibuat dengan menyalin schema + rows ke SQLite baru di dalam transaksi Room (bukan menyalin file WAL hidup).
- Export gagal jika ada path foto di DB yang filenya tidak ditemukan.
- Operasi memakai `Mutex` agar tidak tumpang tindih.
- Tidak ada progress indicator.

### 10.3 Import/restore

- Trigger: tombol “Restore dari backup” → SAF `OpenDocument("*/*")`.
- Ekstraksi ke folder temp di `filesDir` (satu filesystem, rename murah).
- Batas keamanan: maksimal 100.000 entry, maksimal 4 GiB, nama entry divalidasi, duplikat ditolak, path foto divalidasi.
- Foto dipasang dengan nama UUID baru; file lama tetap ada sampai commit DB berhasil.
- Commit DB dalam satu transaksi: hapus semua tabel lalu salin lewat `DataCopier`; `NonCancellable`.
- Jika gagal, foto yang sudah dipasang dihapus dan data lama tetap.
- Setelah sukses, foto lama dihapus.
- Tidak ada pratinjau isi backup, konfirmasi “ganti semua data?”, atau laporan berapa baris/foto yang dipulihkan.

### 10.4 DataCopier

- Menyalin `categories`, `transactions`, `goals`, `goal_deposits`.
- Memetakan path foto lama ke path baru.
- Dipakai oleh restore; tidak lagi dipakai untuk import web lama dari UI.

---

## 11. Batasan, Inkonsistensi, dan Risiko

### 11.1 Perilaku/logika yang perlu diputuskan

1. **“Tahun ini” bukan setahun.** `YearCard` menjumlahkan `breakdown` yang di-scope ke bulan berjalan. Secara visual label dan angka tidak cocok.
2. **Bulan/tahun dashboard & transaksi terkunci.** Tidak ada pemilih periode; `_month`/`_year` hanya diisi saat ViewModel dibuat.
3. **Filter kategori mati.** `TransactionsViewModel.categoryId` ada, tetapi tidak ada setter maupun UI untuk memilih kategori.
4. **Hide nominal tidak konsisten.** Daftar transaksi memakai `fmtIDR(t.amount)` tanpa flag `hide`; beberapa layar lain menerapkannya.
5. **Tanggal manual.** Semua tanggal diketik `YYYY-MM-DD`; rawan typo dan friction di mobile.
6. **Aksi destruktif tanpa konfirmasi/undo.** Hapus transaksi, goal, setoran, kategori, dan restore langsung berjalan.
7. **Restore langsung mengganti data.** Tidak ada pratinjau/konfirmasi; hanya teks bantuan.
8. **Tidak ada progress/loading.** Backup/restore dan operasi file tidak memberi umpan balik proses.
9. **Foto disalin berpotensi di main thread.** `PhotoStore.copyFromUri` tidak memindahkan dispatcher.
10. **Foto tidak dikompresi.** Backup dan storage bisa membesar; belum ada batas ukuran foto.
11. **Tema tidak persisten.** Mode terang/hitam reset ke hitam saat proses mati.
12. **Ikon launcher tidak persegi.** 1179×981 px; berisiko ter-crop di launcher.
13. **Barcode belum ada UI.** Kolom tersedia, validasi panjang ada, tetapi tidak ada scan/input.
14. **Tidak ada PIN/biometrik/enkripsi.** Database dan foto tidak dienkripsi; `allowBackup=false`.
15. **Tidak ada test otomatis.** Tidak ada unit/UI test; regresi hanya dicek manual di emulator.
16. **String hardcoded.** Tidak ada resource localization; sulit menambah bahasa.
17. **Dark mode Compose vs XML.** Theme XML selalu gelap; Compose yang mengoreksi icon bar. Flash awal bisa hitam walau nanti mode terang.
18. **`exportSchema=false` + versi 1.** Belum ada strategi migrasi Room.
19. **`PROJECT.md`/`README-library.md` usang.** Jangan dijadikan sumber kebenaran.
20. **Build release belum di-minify.** APK debug 22,18 MB; ukuran release belum diukur.

### 11.2 Hal yang sudah aman/baik

- Validasi data terpusat di repository.
- Backup memakai snapshot DB, bukan menyalin file WAL hidup.
- Restore memvalidasi ZIP, path, ukuran, duplikat, dan commit atomik.
- Foto privat, tanpa permission, tanpa network.
- `allowBackup=false` mencegah auto-backup Android menyalin data sensitif.
- Query reaktif Room membuat UI otomatis sinkron.
- Navigasi tab menyimpan state.
- Theme Command Code konsisten di light/dark.

---

## 12. Bahan Breakdown UI/UX

Bagian ini bukan resep final, tetapi kerangka agar breakdown UI/UX bisa dilakukan sistematis.

### 12.1 Matriks layar

| Layar | Tujuan utama | Aksi utama | Beban informasi | State yang perlu didesain | Gesekan sekarang |
|---|---|---|---|---|---|
| Beranda | Menjawab “uang saya bagaimana bulan ini?” | Tidak ada aksi utama; navigasi ke detail | Tinggi (saldo, tahun, kategori, goal) | Zero data, banyak data, hide nominal, error/loading | Tidak bisa ganti bulan; “tahun” salah; hero pasif |
| Transaksi | Menemukan & mencatat transaksi | `+` catat; tap untuk edit | Tinggi (list panjang) | Kosong, hasil pencarian kosong, filter aktif, hide nominal, foto | Tanggal manual; filter kategori tak ada; hapus tanpa konfirmasi |
| Target | Memantau & menambah tabungan | `+` target; “Setor” | Sedang | Kosong, aktif, selesai, progres 0/100%, riwayat kosong | Tidak ada simulasi deadline; hapus tanpa konfirmasi |
| Lainnya | Mengatur privasi, kategori, backup | Switch, tambah kategori, backup/restore | Rendah–sedang | Switch on/off, error duplikat, proses backup/restore | Restore berisiko; tanpa progress; tanpa konfirmasi |
| Toggle tema | Mengubah tampilan | Tap ikon | Rendah | Terang/hitam | Tidak persist |

### 12.2 Journey map ringkas

**A. Mencatat pengeluaran (target: < 10 detik)**
1. Buka app → Beranda.
2. Tap FAB di tab Transaksi (butuh pindah tab dulu).
3. Pilih jenis (default Pengeluaran).
4. Isi nominal (numeric + format ribuan).
5. Pilih kategori dari dropdown.
6. Isi tanggal manual / biarkan default.
7. (Opsional) catatan + foto.
8. Simpan → dialog tertutup, list refresh.

**B. Memahami pengeluaran bulan ini**
1. Beranda → lihat hero saldo.
2. Lihat bar kategori.
3. Tidak ada drill-down/filter; tidak bisa pindah bulan.

**C. Menabung untuk target**
1. Tab Target → FAB → isi nama, target, periode, deadline, foto.
2. Buka detail target → “Setor” → nominal + catatan → tambah.
3. Lihat riwayat dan progress.
4. “Sudah Dibeli” untuk menutup target.

**D. Mengamankan data**
1. Lainnya → “Backup ke file ZIP” → pilih lokasi SAF.
2. Untuk memulihkan: “Restore dari backup” → pilih ZIP → data langsung diganti.

### 12.3 Inventaris komponen yang bisa distandardisasi

| Komponen | Dipakai di | Perilaku sekarang | Peluang UX |
|---|---|---|---|
| Hero balance card | Beranda | Gradien, read-only | Aksi “lihat detail”, ganti periode |
| Stat card | Beranda (Tahun ini) | 3 baris teks | Grafik mini, perbaiki label |
| Border panel | Semua layar | 1 px, sudut 0 | Konsisten sebagai “surface” utama |
| Progress bar | Beranda, Target | Linear, tanpa label persen di goal card | Tambah persentase/sisa nominal |
| Filter chip | Transaksi, form | Single-select | Tambah filter kategori, multi-filter |
| Text field | Semua form | Outlined, tanpa helper inline | Date picker, validasi inline |
| Dropdown | Form transaksi | Exposed menu | Searchable untuk kategori banyak |
| FAB | Transaksi, Target | Ungu, ikon + | Contextual action, long-press quick add |
| Dialog | Form/detail | AlertDialog persegi | Bottom sheet untuk mobile, scroll |
| Switch | Lainnya | DataStore | Konfirmasi visual hide nominal |
| Toast | Lainnya | Pesan singkat | Snackbar dengan aksi undo |
| Emoji avatar | List & card | Berfungsi sebagai ikon | Ganti ikon konsisten/ilustrasi |
| Empty state | Transaksi, Target | Teks saja | Ilustrasi + CTA |
| Section label | Beranda, Lainnya | `//` mono | Jadikan pola konsisten di semua layar |

### 12.4 Checklist state yang belum ada

- Loading awal/daftar.
- Proses backup/restore (indeterminate + progress byte).
- Sukses dengan ringkasan (mis. “12 transaksi, 3 foto dipulihkan”).
- Error jaringan — tidak relevan (offline).
- Error database/storage (disk penuh, file corrupt).
- Konfirmasi hapus/restore.
- Undo setelah hapus.
- Empty state dengan CTA.
- State “foto tidak ditemukan”.
- State “kategori belum ada” saat membuat transaksi.
- State “target selesai” yang lebih jelas (arsip vs aktif).
- State “hide nominal” di seluruh permukaan, termasuk daftar transaksi.

### 12.5 Prinsip UX yang cocok untuk proyek ini

1. **Capture-first, rendah friksi.** Aksi utama adalah mencatat pengeluaran; kurangi langkah, sediakan default cerdas (tanggal hari ini, kategori terakhir, keypad langsung).
2. **Glanceable money.** Nominal adalah raja: hierarki visual harus membuat saldo, pemasukan, dan pengeluaran terbaca dalam sekali lihat.
3. **Offline = trust.** Tidak ada loading jaringan; fokus pada kejelasan penyimpanan lokal, status backup, dan keamanan data.
4. **Safe destructive actions.** Konfirmasi/undo untuk hapus dan restore; backup sebelum restore.
5. **Konsisten dengan Command Code.** Kanvas hitam/putih, aksen ungu, mono untuk angka/label, panel persegi bergaris tipis, tombol pill. Jangan menambah gradien dekoratif baru di luar hero.
6. **Mobile-first forms.** Date picker, bottom sheet, keyboard action “Next/Simpan”, validasi inline.
7. **Aksesibilitas.** Emoji bukan satu-satunya pembeda kategori; tambahkan label, content description, dan kontras yang cukup.
8. **Periode adalah kebutuhan inti.** Pengguna perlu melihat bulan lalu/tahun ini; jadikan pemilih periode bagian dari IA, bukan tambahan opsional.

### 12.6 Pertanyaan keputusan sebelum redesign

1. Apakah dashboard harus default “bulan berjalan” dengan navigasi bulan, atau ringkasan “hari ini + bulan”?
2. Apakah “Sisa bulan ini” berarti income - expense, atau budget - expense?
3. Apakah target menabung harus mengurangi saldo bulanan, atau tetap terpisah seperti sekarang?
4. Apakah pengguna butuh multi-dompet/akun, atau cukup satu total?
5. Apakah kategori perlu ikon/warna tetap, atau cukup emoji?
6. Apakah restore harus meminta konfirmasi dan/atau membuat backup otomatis sebelum menimpa?
7. Apakah data perlu PIN/biometrik dan enkripsi sebelum fitur lain?
8. Apakah perlu onboarding singkat untuk menjelaskan offline & backup?
9. Apakah perlu mode gelap persisten dan mengikuti sistem?
10. Apakah perlu dukungan bahasa selain Indonesia?

---

## 13. Lampiran: Ringkasan Cepat

| Aspek | Fakta |
|---|---|
| Jumlah file Kotlin | 51 |
| Baris Kotlin | ±11.285 |
| Layar utama | 4 tab + 5 layar fitur |
| Tabel DB | 9 |
| Kategori seed | 14 |
| Library utama | Compose, Room, DataStore, Navigation, Coil, ML Kit OCR |
| Permission | Tidak ada |
| Test | Tidak ada |
| APK debug | 67,16 MB (termasuk model OCR bundled) |
| Data legacy | 19 transaksi, 4 goal, 7 setoran, 14 kategori |
| Screenshot | 5 file di `.preview/` (gambar lama, sebelum revisi 2) |
| Default tema | Premium dark finance, persisten (revisi 2) |
| Backup format | ZIP v2: DB + uploads + manifest (kompatibel v1) |
| Status git | 2 commit, working tree kotor |

---

*Dokumen ini dibuat dari pembacaan langsung seluruh source, resource, konfigurasi build, data legacy, aset, dan kondisi runtime emulator pada 17 November 2026.*

---

## 14. Revisi 2 — Premium Dark Finance (Terimplementasi)

Revisi ini mengikuti `MYDUIT_UIUX_SPEC.md` v2 dan **menggantikan arah visual Command Code**. Tidak ada dependency baru, tidak ada perubahan stack, dan data/backup tetap kompatibel.

### 14.1 P0 yang sudah diperbaiki

| Masalah lama | Perbaikan |
|---|---|
| “Tahun ini” menjumlahkan bulan berjalan | Kartu tahun diganti hero total saldo + metrik periode terpilih |
| Tidak bisa pindah bulan/tahun | `MonthSelector` + dialog bulan/tahun di Beranda dan Transaksi, periode dibagikan lewat `AppContainer` |
| Hide nominal tidak konsisten | Diterapkan di hero, metrik, chart, kategori, target, riwayat setoran, dan daftar transaksi |
| Tema tidak tersimpan | DataStore `dark_theme`; `AppContainer.dark` adalah `StateFlow` persisten |
| Tanggal diketik manual | `MyduitDatePickerDialog` untuk transaksi, target, dan setoran |
| Hapus tanpa konfirmasi | `ConfirmDialog` untuk transaksi, target, setoran, kategori, dan restore |
| Restore langsung menimpa | `BackupManager.inspectFrom` + dialog pratinjau isi ZIP + konfirmasi destruktif |
| Salin foto di main thread | `PhotoStore.copyFromUri` memakai `Dispatchers.IO` |
| Feedback minim | Spinner simpan/backup/restore, snackbar, empty state, dan pesan error |

### 14.2 P1 yang sudah didesain ulang

- **Design system baru:** navy `#0B1220`, surface berlapis `#162238` / `#1C2942` / `#22314D`, aksen kuning `#F1E55B`, income `#3DDC97`, expense `#FF7A7A`, chart blue/purple/orange.
- **Bentuk:** kartu 24dp, kartu sekunder 18dp, input 16dp, pill 999dp. Tidak ada lagi panel persegi/monospace-heavy.
- **Beranda:** hero saldo kuning, 3 metrik ringkas, grafik arus kas 6 bulan, progress kategori, carousel target, dan transaksi terbaru.
- **Transaksi:** header periode, search pill, filter jenis + kategori, kartu transaksi rounded, bottom sheet quick add/edit, “Simpan lagi”, foto, dan konfirmasi hapus.
- **Target:** ringkasan total tabungan, filter Semua/Aktif/Selesai, kartu target dengan sisa & deadline, detail bottom sheet dengan insight “perlu menabung Rp X/bulan”, riwayat setoran, dan konfirmasi.
- **Lainnya:** switch tema gelap persisten, hide nominal, manajemen kategori dengan konfirmasi, kartu backup, dan pratinjau restore.
- **Navigasi:** bottom bar mengambang rounded 24dp, indikator biru, empat tab tetap.
- **Ikon:** emoji diganti ikon Material finance-style di dalam lingkaran bertint.
- **Launcher:** adaptive icon vektor navy + wallet kuning.

### 14.3 File baru

```text
ui/Icons.kt                              # mapping ikon kategori/target + warna chart
ui/components/Components.kt              # card, header, metric, chip, picker, dialog, row
ui/components/Charts.kt                  # cash-flow chart + category progress
ui/components/TransactionEditorSheet.kt  # quick add/edit bottom sheet
ui/components/GoalSheets.kt              # form target + detail target
res/drawable/ic_launcher_foreground.xml
res/mipmap-anydpi-v26/ic_launcher.xml
res/mipmap-anydpi-v26/ic_launcher_round.xml
```

### 14.4 Perubahan skema/API

- Tidak ada perubahan tabel atau versi Room.
- `TransactionDao` mendapat `observeMonthlyTotals()` (read-only).
- `BackupManager` mendapat `inspectFrom()` dan manifest `exportedAt` (format tetap v1).
- Edit transaksi/target kini mempertahankan `barcode`, `createdAt`, dan `status` lama.
- `AppContainer` kini menyimpan periode terpilih bersama dan tema persisten.

### 14.5 Status fase

P2, P3, dan P4 sudah diimplementasikan pada Revisi 3 dan Revisi 4.

### 14.6 Verifikasi

- `:app:assembleDebug` **sukses** setelah revisi.
- Tidak ada instalasi ke emulator/perangkat pada revisi ini (sesuai instruksi).
- Screenshot `.preview/` adalah hasil build **sebelum** revisi 2 dan tidak merepresentasikan tampilan baru.

---

## 15. Revisi 3 — P2 & P3 Terimplementasi

Revisi ini menuntaskan fase P2 dan P3 dari `MYDUIT_UIUX_SPEC.md`. P4 belum dikerjakan dan menunggu konfirmasi.

### 15.1 Skema database v2

Room dinaikkan ke **version 2**. Karena pengguna menyatakan belum memasukkan data nyata, upgrade memakai `fallbackToDestructiveMigration(true)`.

Tabel baru:

| Tabel | Isi |
|---|---|
| `wallets` | Dompet: nama, jenis (cash/bank/ewallet/savings), saldo awal, warna, arsip |
| `transfers` | Transfer antar dompet (tidak dihitung income/expense) |
| `budgets` | Batas pengeluaran per kategori per bulan, unique `(category_id, month)` |
| `recurring_templates` | Template transaksi berulang + jadwal berikutnya |
| `subscriptions` | Langganan berulang + siklus + jatuh tempo |

Kolom baru:

- `transactions.wallet_id` (nullable, untuk kompatibilitas backup lama).

Seed baru:

- Wallet default **“Tunai”** saat database dibuat.
- 14 kategori lama tetap.

### 15.2 P2 yang selesai

- **Budget kategori:** layar Budget dengan pemilih bulan, total limit/terpakai/sisa, progress per kategori, status Aman/Hampir/Lewat, tambah/edit/hapus, dan konfirmasi hapus.
- **Multiple wallets:** layar Dompet dengan saldo awal, saldo berjalan, arsip, edit, hapus aman, dan transfer antar dompet.
- **Transfer:** tidak memengaruhi pemasukan/pengeluaran; muncul di riwayat transfer pada layar Dompet.
- **Transaksi berdompet:** quick add/edit punya pemilih dompet; daftar transaksi menampilkan nama dompet.
- **Chart lanjutan:** grafik arus kas 6 bulan, tren pengeluaran kumulatif (area + line), donut komposisi kategori (termasuk slice “Lainnya”).
- **Calendar heatmap:** grid bulanan dengan intensitas pengeluaran; ketuk tanggal untuk melihat transaksi hari itu.
- **Total saldo:** hero Beranda memakai jumlah saldo dompet (termasuk saldo awal dan transfer), bukan sekadar net transaksi.

### 15.3 P3 yang selesai

- **Recurring templates:** CRUD template, aktif/jeda, frekuensi harian/mingguan/bulanan, pemilih dompet opsional, dan aksi “Jalankan jatuh tempo” dengan konfirmasi.
- **Subscription tracker:** CRUD langganan, siklus mingguan/bulanan/tahunan, total setara bulanan, aktif/nonaktif, dan “Tandai dibayar” yang membuat transaksi serta memajukan jadwal.
- **Spending forecast:** kartu perkiraan akhir bulan di layar Analitik, memakai rata-rata pengeluaran harian; label jelas “Perkiraan”, bukan AI.
- **Customizable dashboard:** urutan widget dan visibilitas dapat diubah dari Lainnya; widget dapat dinaikkan/diturunkan, disembunyikan, dan direset. Widget: saldo utama, dompet, metrik, grafik, kategori, target, transaksi terbaru.
- **Analitik:** layar baru berisi forecast, arus kas, tren, donut, dan kalender.

### 15.4 Layar & rute baru

| Rute | Layar | Parameter |
|---|---|---|
| `budgets` | BudgetScreen | `onBack` |
| `wallets` | WalletsScreen | `onBack` |
| `insights` | InsightsScreen | `onBack` |
| `recurring` | RecurringScreen | `onBack` |
| `subscriptions` | SubscriptionsScreen | `onBack` |

Semua dapat dibuka dari **Lainnya**; Dompet, Budget, dan Analitik juga ditautkan dari Beranda. Bottom bar tetap 4 tab dan disembunyikan pada layar fitur.

File baru utama:

```text
data/WalletDao.kt, BudgetDao.kt, TransferDao.kt, RecurringDao.kt, SubscriptionDao.kt
data/DashboardPrefs.kt
ui/FeatureText.kt
ui/screens/BudgetScreen.kt / BudgetViewModel.kt
ui/screens/WalletsScreen.kt / WalletsViewModel.kt
ui/screens/InsightsScreen.kt / InsightsViewModel.kt
ui/screens/RecurringScreen.kt / RecurringViewModel.kt
ui/screens/SubscriptionsScreen.kt / SubscriptionsViewModel.kt
```

### 15.5 Backup & kompatibilitas

- Format backup naik ke **manifest v2** dan menyertakan tabel baru.
- Restore v2 memulihkan semua tabel baru.
- Restore backup **v1 lama** tetap didukung:
  - Tabel baru yang tidak ada dilewati.
  - `transactions.wallet_id` yang tidak ada diisi `NULL`, lalu dipetakan ke wallet default setelah restore.
  - Jika backup tidak punya wallet, dibuat wallet “Tunai”.
- Preview restore menampilkan jumlah dompet, budget, transfer, template berulang, dan langganan.

### 15.6 Peringatan upgrade

Karena memakai destructive migration:

- Database lokal on-device akan **dibuat ulang** saat pertama kali versi v2 dijalankan.
- Ini aman hanya karena belum ada data pengguna nyata.
- Backup ZIP lama tetap bisa direstore setelah aplikasi v2 berjalan.

### 15.7 Verifikasi

- `:app:assembleDebug` **BUILD SUCCESSFUL**.
- `:app:lintDebug` **BUILD SUCCESSFUL**.
- Tidak ada instalasi ke emulator/perangkat.
- File data legacy di `data/` tidak diubah.

### 15.8 P4

P4 sudah diimplementasikan pada Revisi 4; lihat bagian 16.

---

## 16. Revisi 4 — P4 Terimplementasi

P4 menambahkan lapisan intelligence dan convenience tanpa jaringan/cloud.

### 16.1 OCR struk offline

- Dependency baru: `com.google.mlkit:text-recognition:16.0.1` (model Latin **bundled**).
- Tidak menambah permission; OCR berjalan di perangkat dan tidak memanggil server.
- Implementasi: `data/ReceiptOcr.kt`.
- Alur:
  1. Di quick add/edit transaksi, tekan **Scan struk (offline)**.
  2. Pilih foto bila belum ada; foto juga tetap terlampir sebagai bukti.
  3. OCR mengekstrak kandidat **nominal**, **tanggal**, dan **nama merchant**.
  4. Nominal/tanggal/catatan diisi sebagai **usulan**; pengguna memeriksa dan menyimpan manual.
- Heuristik parsing:
  - Prioritas baris yang mengandung `grand total`, `total`, `jumlah`, `amount`, `subtotal`.
  - Normalisasi angka Indonesia: `77.777`, `77,777`, `1.234.567,00`.
  - Fallback hanya membaca angka pada baris ber-`Rp`/`IDR` agar tidak mengambil tahun/telepon.
  - Tanggal: `17/11/2026`, `17-11-2026`, `2026-11-17`, `17 Nov 2026`, `17 November 2026`.
- Batasan: hasil OCR tidak selalu sempurna; desainnya sengaja review-first, bukan auto-save.

### 16.2 Insight lanjutan

Kartu **Ringkasan insight** di layar Analitik menampilkan:

- Rata-rata pengeluaran harian.
- Rasio tabungan (`income - expense` / income).
- Perubahan pengeluaran vs bulan lalu.
- Kategori pengeluaran terbesar.
- Transaksi pengeluaran terbesar.
- Persentase budget terpakai.
- Total langganan aktif per bulan.

### 16.3 Convenience

- **Duplikat transaksi** dari sheet edit: menyalin nominal/kategori/dompet/catatan, mengosongkan foto, memakai tanggal hari ini, dan menyimpan sebagai transaksi baru (`id=0`).
- **Ekspor CSV** semua transaksi dari Lainnya:
  - Kolom: id, type, amount, category, wallet, note, date, photo, barcode, created_at.
  - UTF-8 + BOM agar rapi di Excel/Sheets.
  - `CsvExporter.kt`; tetap via SAF, tanpa permission.

### 16.4 Dashboard lanjutan

Dua widget baru:

- **Perkiraan akhir bulan** (forecast deterministik).
- **Budget bulan ini** (terpakai/limit/progress).

Kustomisasi dashboard sekarang mendukung:

- Tampilkan/sembunyikan widget.
- Naik/turun lewat tombol.
- **Long-press drag handle** untuk memindahkan widget.
- Reset ke susunan default.
- Semua tersimpan di DataStore.

### 16.5 Ukuran APK

APK debug menjadi **67,16 MB** karena model OCR Latin dan native pipeline ML Kit ikut dibundel untuk semua ABI. Ini konsekuensi dari OCR yang benar-benar offline. Jika ukuran perlu ditekan nanti, opsi berikutnya adalah ABI splits atau model unbundled (mengorbankan offline-first).

### 16.6 Verifikasi

- `:app:assembleDebug` **BUILD SUCCESSFUL**.
- `:app:lintDebug` **BUILD SUCCESSFUL**.
- Tidak ada instalasi ke emulator/perangkat.
- File data legacy di `data/` tidak diubah.

### 16.7 Status fase

P0, P1, P2, P3, dan P4 selesai. Tidak ada fase lanjutan yang diminta.




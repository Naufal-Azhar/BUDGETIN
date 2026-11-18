# BUG_AUDIT_REPORT.md — Myduit

Tanggal audit: 2026-11-18
Ruang lingkup: seluruh source Kotlin yang ada di `D:\project\Receipt\android`, skema Room v1/v2, DataStore, penyimpanan foto privat, ZIP backup/restore, CSV, serta smoke test UI di emulator.
Build yang diuji: debug dan release unsigned dari working tree saat audit.

> Dokumen ini membedakan **confirmed**, **suspected**, **unimplemented**, dan **not tested**. Tidak ada klaim "100% bug-free". Tidak ada commit/push.

## 1. Ringkasan hasil

- **P0 yang ditemukan dan diperbaiki:** migrasi Room memakai `fallbackToDestructiveMigration(true)` sehingga upgrade v1→v2 berpotensi menghapus seluruh data. Diganti dengan `Migration(1, 2)` eksplisit dan diuji end-to-end dengan database v1 nyata.
- **P1 yang ditemukan dan diperbaiki:** setoran target yatim saat target dihapus; validasi tanggal yang hanya regex sehingga tanggal mustahil diterima; hapus foto di main thread.
- **P2 yang ditemukan dan diperbaiki:** foto yatim saat ganti/hapus/failed save; CSV formula injection; kontras teks tema terang; aturan backup Android 12+; update baris yang silently gagal.
- **P2/P3 yang masih terbuka:** restore menerima baris finansial malformed, export gagal total jika satu foto hilang, belum ada resize/batas ukuran foto, release belum di-minify/ABI split, overflow nominal, chart tanpa semantics, ikon launcher, dan belum ada instrumented test suite.
- **Verifikasi:** `assembleDebug`, `lintDebug` (0 error), 8 unit test lulus, `assembleRelease` lulus, migrasi v1→v2 lulus, backup v2 roundtrip lulus, restore backup v1 lulus, smoke test 9 layar lulus.
- **Kesimpulan:** tidak ada P0 yang masih reproducible pada lingkungan yang diuji. Aplikasi belum bisa disebut bebas bug; sisa risiko didokumentasikan di bawah.

## 2. Metode dan batas

Yang benar-benar dijalankan:

1. Baca `DESC.md`, `MYDUIT_AGENT_START.md`, `MYDUIT_PERFORMANCE_BUG_AUDIT.md`, lalu verifikasi langsung ke source (bukan hanya dokumen).
2. `git status` untuk memastikan perubahan user tidak ditimpa; tidak ada commit/push.
3. `:app:assembleDebug`, `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:assembleRelease`.
4. Membuat APK v1 dari commit `2935639` di worktree sementara **di dalam workspace**, memperbaiki satu import yang hilang hanya di worktree tersebut, lalu:
   - install v1, buat 2 transaksi + 1 target + 1 setoran,
   - install build baru di atasnya,
   - verifikasi migrasi Room.
5. Menghapus target berisi setoran lewat UI, lalu memeriksa database dengan Python/SQLite.
6. Export ZIP, inspect preview, restore ZIP v2 lewat UI; lalu restore ZIP v1 melalui UI.
7. Benchmark query sintetis 10.000 transaksi pada database terpisah (bukan database user).
8. Cold start, memori, dan frame stats di emulator.

Yang **tidak** dijalankan dan tidak boleh dianggap lulus:

- Profiling physical device, Perfetto/System Trace, StrictMode, Macrobenchmark/Baseline Profile.
- TalkBack, font scaling ekstrem, rotasi, process death, API 26–36, ukuran layar lain.
- Menambah/menghapus foto nyata lewat UI untuk memverifikasi cleanup file.
- CSV dibuka di Excel/Google Sheets untuk memverifikasi formula injection.
- Restore ZIP malformed/adversarial, ZIP path traversal, ZIP bomb.
- Backup saat salah satu file foto hilang.
- Automated instrumented/Room migration test di repo (migrasi diuji manual, bukan instrumented test).

## 3. Register temuan

| ID | Area | Severity | Status | Temuan | Bukti / reproduksi | Perbaikan / verifikasi |
|---|---|---|---|---|---|---|
| AUD-001 | Room / upgrade | **P0** | **Fixed** | `MyduitDatabase` memakai `fallbackToDestructiveMigration(true)` pada v2, sehingga user v1 kehilangan seluruh data saat upgrade. | Source lama: `.fallbackToDestructiveMigration(true)`. | Tambah `MIGRATION_1_2` (transactions.wallet_id + 5 tabel baru), hapus fallback destruktif. Diuji: v1 `user_version=1`, 2 transaksi/1 goal/1 deposit; setelah upgrade `user_version=2`, data sama, wallet Tunai id=1, `wallet_id=1`. |
| AUD-002 | Goals / data integrity | **P1** | **Fixed** | Hapus goal tidak menghapus `goal_deposits`; tidak ada FK/cascade. Row yatim bisa muncul kembali jika rowid goal dipakai ulang. | Source lama `deleteGoal` hanya `goalDao.delete(g)`. | `deleteGoal` memakai `db.withTransaction { deleteDepositsForGoal; delete }`. Diuji lewat UI: setelah hapus target, `goals=0`, `goal_deposits=0`. |
| AUD-003 | Validasi finansial | **P1** | **Fixed** | Validasi tanggal hanya regex `YYYY-MM-DD`; `2026-02-30` dan `2026-99-99` lolos. Periode budget juga hanya regex sehingga `2026-99` bisa diterima. | `validateTrx`, transfer, recurring, subscription, goal, deposit memakai regex; `upsertBudget` memakai regex bulan. | Helper `requireIsoDate` memakai `LocalDate.parse` setelah format check; `upsertBudget` memakai `YearMonth.parse`. 3 unit test tanggal lulus (valid, 30 Feb, non-padded). |
| AUD-004 | Performance / lifecycle | **P1** | **Fixed** | `PhotoStore.deleteByPath` melakukan file I/O dari pemanggil (ViewModel scope Main) saat hapus transaksi/goal. | Source: `deleteByPath` non-suspend; dipanggil `deleteTrx/deleteGoal`. | `deleteByPath` sekarang `suspend` + `Dispatchers.IO`. Tidak ada StrictMode trace; verifikasi code review. |
| AUD-005 | Foto / storage | P2 | **Fixed** | Foto lama tidak dihapus saat foto diganti/dihapus; foto baru yatim jika penyimpanan DB gagal; foto bisa dipakai bersama. | `saveTrxWithPhoto`/`GoalsViewModel.save` menyalin foto sebelum validasi; tidak ada cleanup. | Salin → simpan → hapus foto lama hanya jika tidak dipakai lagi (`photoUsage` di transactions+goals); file baru dihapus jika save gagal. Belum diuji dengan file foto nyata. |
| AUD-006 | CSV / security | P2 | **Fixed** | Field CSV yang dimulai `=`, `+`, `-`, `@`, tab, CR bisa dieksekusi sebagai formula saat dibuka di spreadsheet. | `CsvExporter.escape` hanya mengapit tanda kutip. | Prefix apostrof untuk field berbahaya. Belum diuji di Excel/Sheets. |
| AUD-007 | Accessibility / light theme | P2 | **Fixed** | Teks sekunder dan label income/expense tema terang di bawah kontras AA. | `Muted` alpha 0.72; `IncomeLight` #0E9F6E; `ExpenseLight` #E5484D. | `Muted` alpha 0.9; light income #047857; light expense #B91C1C. Screenshot `.preview/audit-light.png`. Perhitungan kontras perkiraan ±4.6:1, ±5.6:1, ±6.5:1; bukan automated audit. |
| AUD-008 | Privacy / Android 12+ | P2 | **Fixed** | `allowBackup=false` saja tidak memberi aturan eksplisit cloud/D2D; lint `DataExtractionRules`. | Manifest sebelum perubahan. | Tambah `android:fullBackupContent="false"` + `@xml/data_extraction_rules` yang mengecualikan semua domain. Warning lint hilang. |
| AUD-009 | CRUD integrity | P2 | **Fixed** | `@Update` mengembalikan Unit; edit transaksi/goal yang sudah tidak ada bisa terlihat "berhasil" tanpa row berubah. | `saveTrx`/`saveGoal` lama. | DAO update mengembalikan `Int`; repository `require(updated > 0)`. |
| AUD-010 | Restore / adversarial | P2 | **Open (suspected)** | Restore menyalin nilai DB apa adanya; backup malformed dapat berisi amount negatif, tanggal invalid, kategori/wallet yatim, atau transfer ke wallet tidak ada. Tidak ada post-copy validation. | Code review `DataCopier` + `importFrom`; belum dibuat ZIP malformed untuk diuji. | Belum diperbaiki agar tidak memblokir backup legacy yang toleran. Rekomendasi: validasi pasca-copy di dalam transaksi, rollback jika invalid. |
| AUD-011 | Backup / UX | P2 | **Open** | Export gagal total jika satu path foto di DB tidak punya file. | `exportTo` `require(photo != null && photo.isFile)`. | Tidak diubah; trade-off agar backup tidak dibuat dalam kondisi tidak lengkap. Perlu UX yang menjelaskan file mana yang hilang. |
| AUD-012 | Foto / performance | P2 | **Open** | Tidak ada resize/kompresi atau batas ukuran foto; gambar besar memperbesar storage, backup, dan risiko OOM saat OCR. | `PhotoStore.copyFromUri` menyalin stream apa adanya. | Belum diubah; perlu keputusan kualitas/ukuran. |
| AUD-013 | Release / APK | P2 | **Open** | Release belum minify/shrink; APK unsigned 55.72 MB, debug 67.16 MB. | `isMinifyEnabled = false`; ukuran diukur. | Belum diubah; perlu signing config dan pengujian R8/ABI splits. |
| AUD-014 | Nominal / overflow | P2 | **Open (suspected)** | Nominal mendekati `Long.MAX_VALUE` dapat diterima; `SUM` SQLite dan perhitungan total bisa overflow. Input > Long dikonversi gagal menjadi 0 dan ditolak UI. | `toLongOrNull`, `SUM(amount)`, `income + expense`. | Belum diubah; perlu batas nominal domain dan/atau BigDecimal untuk agregat. |
| AUD-015 | Accessibility | P3 | **Open** | Canvas chart dan heatmap tidak punya semantics/contentDescription; TalkBack hanya membaca teks legend. | `Canvas` di `Charts.kt`. | Belum diubah; perlu semantics ringkasan. |
| AUD-016 | Resource / launcher | P3 | **Open** | Lint: `mipmap-anydpi-v26` obsolete (minSdk 26), ikon PNG lama mengisi penuh, round=square duplikat. | `lint-results-debug.txt`. | Percobaan memindahkan adaptive icon ke `mipmap-anydpi` gagal AAPT; dikembalikan. Tidak ada perubahan fungsional. |
| AUD-017 | Security / optional | P3 | **Open (optional)** | Tidak ada app lock/biometric/enkripsi DB/foto. | `allowBackup=false`, data privat, tetapi DB plaintext. | Bukan vulnerability eksploit; fitur opsional. Jangan diklaim sebagai bug yang sudah diperbaiki. |
| AUD-018 | Backup / TOCTOU | P3 | **Open (suspected)** | Preview dan restore memakai URI yang sama; provider dapat mengubah isi antara inspect dan import. | `MoreViewModel` menyimpan `pendingUri`. | Belum diubah; rekomendasi salin ke file privat saat inspect. |
| AUD-019 | Test infrastructure | P3 | **Open** | Tidak ada instrumented test/Room migration test di repo; `exportSchema=false`. | Build config. | Migrasi v1→v2 diuji manual; 8 unit test ditambahkan. Instrumented test belum. |
| AUD-020 | Seeding / edge | P3 | **Open** | `seedIfEmpty` tidak mengisi kategori jika kategori kosong tetapi wallet sudah ada. | `categories == 0 && wallets == 0` / `wallets == 0`. | Belum diubah; edge setelah user menghapus semua kategori atau restore kosong. |

## 4. Pemeriksaan finansial dan data

### 4.1 Migrasi v1 → v2 (nyata)

Database v1 sebelum upgrade:

```text
user_version 1
tables: categories, goal_deposits, goals, room_master_table, sqlite_sequence, transactions
categories 14, transactions 2, goals 1, deposits 1
```

Setelah APK baru dipasang dan dibuka:

```text
version 2
wallets: (1, Tunai, cash, 0)
transactions: (1, expense, 12345, wallet_id=1, migration-expense)
              (2, income, 50000, wallet_id=1, migration-income)
goals: (1, Migration goal, 1000000, active)
deposits: (1, 250000, migration-deposit)
budget index: index_budgets_category_id_month
```

Dashboard setelah migrasi menampilkan Total Saldo Rp 37.655 dan wallet Tunai Rp 37.655, konsisten dengan 50.000 − 12.345.

### 4.2 Hapus target + setoran

Setelah target dihapus lewat UI:

```text
goals 0
deposits 0
```

### 4.3 Backup/restore

Export v2 dan restore:

```text
ZIP entries: myduit.db, manifest.json
manifest: {"format":"myduit-backup","version":2,...}
preview: 2 transaksi, 0 target, 14 kategori, 1 wallet
restore: trx=2, categories=14, wallets=1
```

Restore backup v1:

```text
preview: version 1, transaksi 2, target 1, setoran 1, kategori 14, wallet 0
restore: trx=2, wallet=1, goals=1, deposits=1, wallet_ids=[(1,)]
```

Artinya jalur v1 tetap kompatibel dan transaksi lama dipetakan ke wallet default.

### 4.4 Perhitungan yang diaudit

- Total saldo = initial balance + income − expense + transfer masuk − transfer keluar per wallet; sudah dicek di `WalletDao`.
- `Sisa` bulanan = income − expense periode, bukan saldo akun; label dipisahkan.
- Budget spent memakai expense per kategori dan bulan; tidak memasukkan income/transfer.
- Goal progress = `SUM(goal_deposits)` / target; target tanpa setoran = 0.
- Recurring/subscription membuat transaksi dengan amount tervalidasi > 0; tidak dihitung dua kali dalam satu transaksi DB.
- Belum ada pengujian overflow `Long`/`SUM`; lihat AUD-014.

## 5. Temuan yang sudah diperbaiki sebelum audit ini

Bagian ini tidak dikerjakan ulang; hanya diverifikasi ada di source saat ini:

- `ContainerVMFactory` sudah memuat semua ViewModel.
- Navigasi bulan/tahun dan periode bersama.
- Hide nominal dipakai di dashboard, transaksi, target, chart, dan sheet.
- Tema gelap/terang persisten via DataStore.
- Date picker, konfirmasi hapus, preview restore.
- `PhotoStore.copyFromUri` sudah `Dispatchers.IO`.
- Seed kategori/wallet di `onOpen`.

## 6. Area yang belum diuji / batas klaim

- Tidak ada pengujian pada perangkat fisik; semua runtime test di emulator `sdk_gphone64_x86_64` API 37.
- Tidak ada pengujian API 26–36.
- Tidak ada pengujian TalkBack, font scale, rotasi, process death.
- Tidak ada pengujian restore adversarial, ZIP traversal, atau backup dengan foto.
- Tidak ada pengujian CSV di aplikasi spreadsheet.
- Tidak ada pengujian perilaku saat storage hampir penuh atau file foto corrupt.
- Tidak ada benchmark release di perangkat fisik; angka performa di `PERFORMANCE_BASELINE.md` adalah baseline emulator, bukan target produksi.

## 7. Kesimpulan

Tidak ada P0 yang masih reproducible setelah perbaikan migrasi. P1 yang ditemukan sudah diperbaiki dan diverifikasi (migrasi, orphan deposit, tanggal, main-thread delete). Sisa temuan P2/P3 di atas harus dianggap risiko yang diketahui, bukan bug yang sudah hilang. Aplikasi belum boleh disebut "100% bug-free".

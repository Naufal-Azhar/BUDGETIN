# CHANGES_SUMMARY.md — Audit & Performance Hardening

Tanggal: 2026-11-18
Tidak ada commit/push. Semua perubahan berada di `D:\project\Receipt`.

## 1. Ringkasan perubahan

Audit ini tidak melakukan rewrite dan tidak mengganti stack. Perubahan berfokus pada data integrity, validasi finansial, backup compatibility, privasi, aksesibilitas, dan bukti regresi.

## 2. File yang berubah / ditambah

| File | Perubahan | Alasan / risiko |
|---|---|---|
| `android/app/src/main/java/com/myduit/app/data/MyduitDatabase.kt` | Tambah `MIGRATION_1_2`, hapus `fallbackToDestructiveMigration(true)` | P0: upgrade v1→v2 tidak boleh menghapus data. Migrasi membuat wallet/transfer/budget/recurring/subscription dan `transactions.wallet_id`, lalu memetakan transaksi lama ke “Tunai”. |
| `android/app/src/main/java/com/myduit/app/data/DateValidation.kt` **(baru)** | Helper `requireIsoDate` (`LocalDate.parse`) | Regex lama menerima tanggal mustahil. |
| `android/app/src/main/java/com/myduit/app/data/MyduitRepository.kt` | Pakai `requireIsoDate`; validasi `YearMonth` untuk budget; update row count; cleanup foto; hapus deposit saat goal dihapus; validasi goal deposit | Mencegah tanggal/periode invalid, edit “silently sukses”, foto yatim, dan setoran yatim. |
| `android/app/src/main/java/com/myduit/app/data/TransactionDao.kt` | `update` mengembalikan `Int`; tambah `get(id)` dan `photoUsage(path)` | Deteksi edit stale + cleanup foto shared-reference. |
| `android/app/src/main/java/com/myduit/app/data/GoalDao.kt` | `update` mengembalikan `Int`; tambah `get`, `photoUsage`, `deleteDepositsForGoal` | Sama seperti transaksi; hapus setoran dalam transaksi DB. |
| `android/app/src/main/java/com/myduit/app/data/PhotoStore.kt` | `deleteByPath` suspend + IO; cleanup file parsial; pisahkan `dir`/`ensureDir` | P1: file I/O tidak di main thread; partial copy tidak tertinggal; read path tidak memicu `mkdirs` di main. |
| `android/app/src/main/java/com/myduit/app/ui/screens/GoalsViewModel.kt` | Pakai `repo.saveGoalWithPhoto` | Cleanup foto baru/lama konsisten dengan transaksi. |
| `android/app/src/main/java/com/myduit/app/backup/CsvExporter.kt` | Escape formula-leading fields | P2 security: CSV injection saat dibuka spreadsheet. |
| `android/app/src/main/java/com/myduit/app/ui/Theme.kt` | `Muted` alpha 0.9; light income #047857; light expense #B91C1C | Accessibility kontras tema terang. |
| `android/app/src/main/AndroidManifest.xml` | Tambah `dataExtractionRules`, `fullBackupContent=false` | Privacy Android 12+; hilangkan warning lint. |
| `android/app/src/main/res/xml/data_extraction_rules.xml` **(baru)** | Exclude semua domain cloud/device-transfer | Mencegah data keuangan ikut backup sistem. |
| `android/app/src/main/java/com/myduit/app/ui/screens/BudgetScreen.kt` | `mutableLongStateOf` untuk categoryId | Menghilangkan lint hint autoboxing. |
| `android/app/src/main/java/com/myduit/app/ui/screens/RecurringScreen.kt` | `mutableLongStateOf` untuk categoryId | Sama. |
| `android/app/src/main/java/com/myduit/app/ui/screens/SubscriptionsScreen.kt` | `mutableLongStateOf` untuk categoryId | Sama. |
| `android/app/build.gradle.kts` | Tambah `testImplementation("junit:junit:4.13.2")` | Unit test regresi. |
| `android/app/src/test/java/com/myduit/app/ui/FormatTest.kt` **(baru)** | 3 test format uang | Bukti format nominal/hide. |
| `android/app/src/test/java/com/myduit/app/data/ValidationTest.kt` **(baru)** | 3 test tanggal + path foto | Bukti validasi. |
| `android/app/src/test/java/com/myduit/app/data/ReceiptOcrTest.kt` **(baru)** | 2 test parser OCR | Bukti nominal/format Indonesia. |
| `BUG_AUDIT_REPORT.md`, `PERFORMANCE_BASELINE.md`, `REGRESSION_TEST_MATRIX.md`, `CHANGES_SUMMARY.md` | Artefak audit | Deliverable wajib. |

## 3. Perilaku yang berubah

1. **Upgrade database tidak lagi destruktif.** DB v1 dimigrasikan ke v2; transaksi lama mendapat `wallet_id` wallet “Tunai”.
2. **Tanggal mustahil ditolak** oleh repository untuk transaksi, transfer, budget-related dates, recurring, subscription, goal, dan deposit.
3. **Hapus target** kini juga menghapus semua setoran target dalam satu transaksi DB.
4. **Hapus/ganti foto** tidak lagi menghapus file yang masih direferensikan transaksi/goal lain; file baru dihapus jika penyimpanan gagal.
5. **Hapus foto berjalan di IO**, bukan main thread.
6. **CSV** memberi prefix apostrof pada field user yang dimulai karakter formula.
7. **Tema terang** memakai warna income/expense dan teks sekunder yang lebih kontras.
8. **Backup sistem Android** dikecualikan eksplisit untuk semua domain.
9. **Edit transaksi/goal yang sudah tidak ada** menghasilkan error, bukan sukses palsu.
10. **Build release** tetap `isMinifyEnabled=false`; belum ada perubahan signing/ProGuard.

## 4. Dampak kompatibilitas

- ZIP backup v1 dan v2 tetap dapat dibaca/direstore; diuji di emulator.
- Skema Room naik dari v1 ke v2; **tidak ada** perubahan versi baru setelah audit ini.
- Data v1 yang sudah dimigrasikan manual di emulator tetap valid.
- API 26+ tidak berubah; `dataExtractionRules` hanya dipakai Android 12+, atribut lama tetap ada.
- Tidak ada dependency runtime baru; hanya JUnit untuk unit test.

## 5. Verifikasi

- `assembleDebug`: sukses.
- `lintDebug`: 0 error, 14 warning.
- `testDebugUnitTest`: 8 test, 0 failure.
- `assembleRelease`: sukses (unsigned, 55,72 MB).
- Migrasi v1→v2: lulus dengan data nyata.
- Hapus goal + deposit: 0/0.
- Backup v2 export → preview → restore: lulus.
- Restore backup v1: lulus, wallet default dibuat.
- Smoke test: Beranda, Transaksi, Target, Lainnya, Dompet, Budget, Analitik, Transaksi berulang, Langganan.
- Tidak diuji: lihat `REGRESSION_TEST_MATRIX.md`.

## 6. Catatan rollback

- Jika migrasi perlu diubah lagi, jangan menambah `fallbackToDestructiveMigration`. Tambah `Migration(2, 3)` baru dan uji dengan salinan DB.
- Perubahan cleanup foto bergantung pada `photoUsage`; jika skema foto berubah, perbarui kedua query (`transactions.photo`, `goals.photo`).
- Perubahan kontras mengubah tampilan tema terang; screenshot pembanding ada di `.preview/audit-light.png`.

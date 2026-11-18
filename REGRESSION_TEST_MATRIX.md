# REGRESSION_TEST_MATRIX.md — Myduit

Tanggal: 2026-11-18
Lingkungan: emulator `sdk_gphone64_x86_64`, API 37, debug APK; build release diuji hanya sampai compile/package.

Legenda: **PASS** = dijalankan dan lolos; **FAIL** = dijalankan dan gagal; **NOT TESTED** = tidak dijalankan / tidak bisa diuji aman; **N/A** = tidak berlaku.

## 1. Build dan statik

| Area | Skenario | Hasil | Bukti |
|---|---|---|---|
| Build | `:app:assembleDebug` | **PASS** | `BUILD SUCCESSFUL` |
| Build | `:app:assembleRelease` | **PASS** | `BUILD SUCCESSFUL`, `app-release-unsigned.apk` 55,72 MB |
| Lint | `:app:lintDebug` | **PASS** | 0 error, 14 warning (dependency/ikon) |
| Unit tests | `:app:testDebugUnitTest` | **PASS** | 8 test, 0 failure, 0 error |
| Instrumented tests | Room/backup/UI instrumentation | **NOT TESTED** | Belum ada test runner/instrumented suite |

## 2. Database dan migrasi

| Skenario | Hasil | Bukti |
|---|---|---|
| Fresh install membuat kategori + wallet | PASS (tidak diulang khusus; terlihat di UI) | Dashboard wallet Tunai, 14 kategori |
| Migrasi Room v1→v2 tanpa kehilangan data | **PASS** | v1: 2 trx/1 goal/1 deposit; v2: data sama, wallet Tunai, wallet_id=1, user_version=2 |
| Migrasi tidak memakai destructive fallback | **PASS** | Source `.addMigrations(MIGRATION_1_2)`, tanpa `fallbackToDestructiveMigration` |
| Hapus goal + setoran | **PASS** | Setelah hapus via UI: goals=0, deposits=0 |
| Hapus transaksi + foto | **NOT TESTED** | Butuh file foto nyata; cleanup dikodekan |
| Ganti/hapus foto transaksi/goal | **NOT TESTED** | Cleanup + reference-count dikodekan, belum runtime |
| Simpan foto gagal di tengah | **NOT TESTED** | Cleanup partial file dikodekan |
| Nominal `Long` ekstrem/overflow | **NOT TESTED** | Risiko terbuka AUD-014 |

## 3. Finansial dan CRUD

| Skenario | Hasil | Bukti |
|---|---|---|
| Total saldo = income − expense saat hanya 1 wallet | PASS | Dashboard v1/v2: Rp 37.655 = 50.000 − 12.345 |
| Wallet balance mengikuti transaksi | PASS | Wallet Tunai Rp 37.655 |
| Income/expense tampil terpisah | PASS | Dashboard dan Transaksi |
| Goal progress dari deposit | PASS | v1 UI: 25% = 250.000/1.000.000 |
| Target tanpa deposit = 0%, bukan “dari Rp 1” | NOT TESTED in this run | Perbaikan sebelumnya ada di source |
| Tambah/edit/hapus transaksi via UI | NOT TESTED (baru) | Perlu input UI penuh; tidak diklaim |
| Validasi tanggal mustahil | **PASS** via unit test | 2026-02-30 dan 2026-2-3 ditolak |
| Validasi tanggal di form UI | NOT TESTED | Form memakai date picker; invalid manual tidak bisa diketik |
| Double-save / rapid save | NOT TESTED | Tombol disabled saat saving; belum stress test |
| Transfer dompet | NOT TESTED | Layar terbuka, belum transaksi penuh |
| Budget CRUD | NOT TESTED | Layar terbuka |
| Recurring/subscription CRUD + run due | NOT TESTED | Layar terbuka |
| Hapus kategori yang dipakai | NOT TESTED in this run | Guard repository ada |

## 4. Backup, restore, CSV

| Skenario | Hasil | Bukti |
|---|---|---|
| Export ZIP v2 | **PASS** | ZIP 1.860 B; entri `myduit.db`, `manifest.json`; manifest version 2 |
| Preview backup v2 | **PASS** | 2 transaksi, 14 kategori, 1 wallet, 0 foto; warning replace |
| Restore backup v2 | **PASS** | Setelah restore: trx=2, cat=14, wallet=1 |
| Backup v1 tetap terbaca | **PASS** | Preview version 1: 2 trx, 1 target, 1 deposit, 14 cat, 0 wallet |
| Restore backup v1 | **PASS** | Setelah restore: trx=2, wallet=1, goals=1, deposits=1, wallet_id=1 |
| Restore malformed/adversarial ZIP | **NOT TESTED** | Kode membatasi 100k entry/4 GiB dan path; validasi baris finansial belum ada |
| Restore dengan foto | **NOT TESTED** | Tidak ada foto pada dataset uji |
| Export ketika foto hilang | **NOT TESTED** | Dikodekan gagal; lihat AUD-011 |
| CSV export | **NOT TESTED** | File exporter ada; belum buka spreadsheet |
| CSV injection | **NOT TESTED** | Escape formula dikodekan; belum diuji Excel/Sheets |
| Cancel SAF create/open | **NOT TESTED** | Tidak diotomasi |

## 5. UI / UX / tema / accessibility

| Skenario | Hasil | Bukti |
|---|---|---|
| Beranda | **PASS** | Dashboard, total saldo, chart donut, wallet |
| Transaksi | **PASS** | Kalender transaksi, filter, list |
| Target | **PASS** | Summary, card, detail, delete confirmation |
| Lainnya | **PASS** | Theme, hide, kategori, dashboard settings, backup |
| Dompet | **PASS** | Total saldo dompet, list, tombol transfer/tambah |
| Budget | **PASS** | Empty state, periode |
| Analitik | **PASS** | Forecast, insight, donut, kalender |
| Transaksi berulang | **PASS** | Empty state, tombol |
| Langganan | **PASS** | Empty state, tombol |
| Tema gelap | **PASS** | Dashboard setelah toggle |
| Tema terang | **PASS** | Screenshot `.preview/audit-light.png`; teks sekunder terbaca |
| Dialog Kamera/Galeri di transaksi | **PASS** | Dialog “Lampirkan foto / Kamera / Galeri / Batal” |
| Ambil foto via kamera dari transaksi | **PASS** | Kamera terbuka, shutter → Done, kembali ke sheet dengan “Foto terlampir” + thumbnail |
| Scan struk via kamera | **PASS** | Dialog “Scan struk”, kamera → OCR berjalan, pesan “Teks terbaca…” tampil |
| Dialog Kamera/Galeri di target | **PASS** | Dialog yang sama muncul di form Target Baru |
| Galeri dari dialog baru | **PASS (picker terbuka)** | `com.google.android.photopicker` terbuka; pemilihan file belum diselesaikan |
| Izin/kamera tidak tersedia | NOT TESTED | Fallback pesan error dikodekan; belum diuji tanpa kamera |
| Persistensi tema setelah process restart | NOT TESTED explicitly | DataStore dikodekan; belum force-stop + cek ulang di run ini |
| Light/dark contrast otomatis | NOT TESTED | Perbaikan visual, bukan automated contrast check |
| TalkBack / semantics chart | NOT TESTED | Chart Canvas belum punya semantics |
| Font scaling ekstrem | NOT TESTED | — |
| Rotasi / process death | NOT TESTED | — |
| API 26–36 | NOT TESTED | Hanya API 37 |

## 6. Performance / lifecycle

| Skenario | Hasil | Bukti |
|---|---|---|
| Cold start stabil | **PASS (terukur)** | 2.230 / 2.355 / 2.234 ms (emulator) |
| Cold start pertama setelah install | PASS (outlier) | 9,3–12,4 s pada emulator |
| Memori idle | terukur | PSS 115.623 KB, RSS 248.592 KB |
| Scroll dashboard | terukur | 20,20% janky, median 17 ms (emulator) |
| Query 10k sintetis | terukur | 0,42–1,20 ms median (desktop SQLite) |
| Main-thread photo delete | **FIXED** | Code review; belum StrictMode |
| Backup/restore durasi data besar | NOT TESTED | — |
| ANR | NOT TESTED | — |
| Process death saat sheet terbuka | NOT TESTED | — |
| Storage hampir penuh | NOT TESTED | — |

## 7. Kesimpulan matrix

- Semua pengujian yang ditandai **PASS** benar-benar dijalankan pada build/emulator ini.
- Area yang tidak dijalankan ditandai **NOT TESTED** dan tidak boleh dianggap lulus.
- Regression utama yang berhasil diverifikasi: migrasi data, orphan deposit, backup v2, restore v1, dan smoke test seluruh layar utama.

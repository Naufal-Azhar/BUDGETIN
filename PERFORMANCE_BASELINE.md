# PERFORMANCE_BASELINE.md — Myduit

Tanggal: 2026-11-18
Status: baseline pengukuran, bukan klaim produksi.

## 1. Lingkungan

| Item | Nilai |
|---|---|
| Perangkat | Android Emulator `sdk_gphone64_x86_64` |
| API | 37 |
| ABI | x86_64 |
| Build fingerprint | `google/sdk_gphone64_x86_64/emu64xa:17/CE2A.260420.019/15611780:user/release-keys` |
| Build type | `user` (emulator image), APK **debug** untuk startup/frame |
| Build tools | Gradle 9.6.0, JDK dari Android Studio JBR |
| Data uji | 2 transaksi, 1 wallet, 14 kategori |

**Penting:** angka di bawah tidak boleh dibandingkan langsung dengan perangkat fisik. Emulator memakai renderer/CPU host dan bukan bukti performa produksi.

## 2. Ukuran build

| Artefak | Ukuran | Catatan |
|---|---:|---|
| `app-debug.apk` | **67,16 MB** | Termasuk model OCR ML Kit bundled semua ABI + tooling debug |
| `app-release-unsigned.apk` | **55,72 MB** | `isMinifyEnabled = false`, belum di-sign, belum ABI split |

Tidak ada penurunan ukuran yang diklaim dari audit ini. Kandidat pengurangan: R8/shrinkResources, ABI splits, dan keputusan bundling model OCR.

## 3. Startup

Perintah: `adb shell am start -W -n com.myduit.app/.MainActivity` setelah `am force-stop`.

| Run | LaunchState | TotalTime | WaitTime |
|---|---|---:|---:|
| 1 | COLD | **2.230 ms** | 2.233 ms |
| 2 | COLD | **2.355 ms** | 2.357 ms |
| 3 | COLD | **2.234 ms** | 2.236 ms |

Catatan:
- Pada pengukuran pertama setelah install/boot, sempat tercatat **9,3–12,4 detik** (cold start pertama, emulator belum stabil/JIT). Angka tersebut adalah outlier lingkungan, bukan angka stabil.
- Warm start tidak diukur secara terpisah karena `am start -W` mengembalikan `TotalTime: 0` saat activity sudah top.
- Startup mencakup pembacaan DataStore, inisialisasi Room, dan rendering dashboard; OCR belum diinisialisasi saat startup.

## 4. Memori

Setelah dashboard terbuka dan idle:

```text
Java Heap:   12.608 KB
Native Heap: 11.456 KB
TOTAL PSS:  115.623 KB  (±112,9 MB)
TOTAL RSS:  248.592 KB  (±242,8 MB)
TOTAL SWAP:       0 KB
```

Tidak ada pengukuran steady-state jangka panjang, leak, atau memory pressure.

## 5. Frame stats

Skenario: `gfxinfo reset`, dua swipe vertikal 500 ms di dashboard, lalu baca `gfxinfo`.

```text
Total frames rendered: 99
Janky frames: 20 (20,20%)
Janky frames (legacy): 13 (13,13%)
50th percentile: 17 ms
90th percentile: 26 ms
95th percentile: 32 ms
99th percentile: 48 ms
Number Missed Vsync: 0
Number Slow UI thread: 8
```

Interpretasi:
- Median 17 ms berada di sekitar frame budget 60 Hz (16,7 ms); 90th/95th melewati budget.
- 20% janky di emulator bukan bukti bahwa perangkat fisik juga janky, tetapi tetap sinyal untuk profiling.
- Belum dijalankan Perfetto/System Trace/Layout Inspector; belum ada bukti recomposition spesifik.

## 6. Query database sintetis

Database SQLite terpisah (bukan database aplikasi), 10.000 transaksi, 8 kategori, 1 wallet, 24 bulan. Desktop SQLite 3.50.4; 30 iterasi per query.

| Query | Median | Rata-rata | Query plan |
|---|---:|---:|---|
| Daftar transaksi per bulan+tahun | 0,66 ms | 0,71 ms | `SCAN transactions` + temp B-tree |
| Filter bulan+tahun+type+category | 0,68 ms | 0,71 ms | `SCAN transactions` + temp B-tree |
| Totals income/expense | 0,62 ms | 0,65 ms | `SCAN transactions` |
| Category breakdown | 0,81 ms | 0,85 ms | `SCAN transactions` + temp B-tree |
| Wallet balance | 1,20 ms | 1,27 ms | scan wallet + 4 correlated subquery |
| Budget bulan | 0,42 ms | 0,43 ms | index budget + correlated subquery |

Kesimpulan sementara: pada 10.000 row, query masih di bawah 1,3 ms di desktop. **Belum ada bukti** bahwa index tambahan pada `transactions(date/type/category_id)` diperlukan untuk skala ini. Untuk 100.000+ row atau device lambat, ukur ulang sebelum menambah index; index menambah biaya tulis dan migrasi.

## 7. I/O dan threading

- `PhotoStore.copyFromUri` memakai `Dispatchers.IO`.
- `PhotoStore.deleteByPath` sekarang `suspend` + `Dispatchers.IO` (perbaikan audit).
- `PhotoStore.fileForPath` masih melakukan `canonicalFile`/`exists` saat dipanggil dari UI untuk preview; ukurannya kecil tetapi belum dihapus dari main thread.
- Backup export/import dan CSV berjalan di `Dispatchers.IO`.
- OCR berjalan di `Dispatchers.IO`; satu recognizer dibuat per scan dan ditutup.
- Belum ada StrictMode trace; klaim main-thread I/O hanya berdasarkan code review + perbaikan yang terlihat.

## 8. Area yang belum diukur

- Startup release (belum di-sign/install).
- Cold/warm start perangkat fisik.
- Scroll transaksi 1.000/10.000 row di device.
- Quick Add open/save latency.
- Backup/restore durasi dan memori untuk data besar/foto.
- Image decode/Coil cache.
- Baseline Profile/Macrobenchmark.
- ANR/watchdog.
- Baterai.

## 9. Rekomendasi berikutnya

1. Ukur ulang release build di perangkat fisik; jangan optimasi berdasarkan emulator saja.
2. Aktifkan R8 + resource shrinking dan ABI splits; ukur dampak ke OCR/backup.
3. Tambah batas/resize foto dan ukur dampaknya ke storage/backup.
4. Profil dashboard/transaksi dengan Perfetto sebelum menambah index atau mengubah chart.
5. Jika data >100.000 row, uji index `transactions(date)`, `transactions(type,date)`, dan `transactions(category_id,date)` dengan query plan nyata.

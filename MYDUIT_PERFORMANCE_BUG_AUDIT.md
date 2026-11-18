# MYDUIT — Native Performance Hardening & Comprehensive Bug Audit

**Version:** 1.1 | **Status:** Agent implementation instructions | **Scope:** Existing native Android application

## 0. Read first

1. `DESC.md` — existing implementation and known risks (report, not a substitute for code verification).
2. `MYDUIT_UIUX_SPEC.md` — updated Premium Dark Finance visual direction and feature roadmap.
3. Inspect actual Kotlin source, Gradle configuration, Room entities/DAO, DataStore, ZIP backup, and `.preview/` screenshots.
4. Run `git status` and protect all user changes. Do not assume `PROJECT.md` / `README-library.md` reflect current code.

**Critical instruction:** This is a **full audit of the existing app**, not a request to rewrite it. Keep Kotlin + Jetpack Compose + Material 3, Room/SQLite, DataStore, local private photos, and offline-only operation. No WebView, cross-platform rewrite, cloud dependencies, internet permission, or persistent background service.

## 1. Objectives and constraints

- Find **reproducible bugs, financial correctness defects, data-loss risks, UI regressions, security issues, lifecycle failures, performance bottlenecks, and accessibility issues**.
- Fix confirmed high-severity issues first, then optimize measured bottlenecks, then apply the Premium Dark Finance redesign without regression.
- Preserve real user data, photo paths, existing functionality, ZIP-backup compatibility, and safe atomic restore behavior.
- Never run destructive migrations, clear app data, overwrite real backups, replace a database, or modify user photos without explicit approval. Use test data / emulator clones for destructive scenarios.
- Do not commit or push unless explicitly instructed.
- Report **confirmed bug / suspected risk / unimplemented feature / design improvement** as separate statuses. Never pretend unrun tests passed or benchmark numbers were measured.

## 2. Mandatory audit coverage

### 2.1 Functional and UX bugs
- Walk through **Beranda, Transaksi, Target, Lainnya** and every dialog/sheet, empty state, form, and navigation path.
- Verify transaction CRUD (income/expense), search and filtering, category creation/deletion restrictions, goal CRUD, deposits, completion state, photo attachments, hide nominal, theme changes, and backup/restore.
- Verify field validation: empty, zero, negative, oversized amounts, invalid date, special characters, long labels, double-taps, back navigation, canceled picker actions, reentrant dialogs, and rapid repeated saves.
- Verify period navigation across month/year boundaries and device date changes; cross-check labels with actual aggregates.
- Test keyboard and system-back behavior, system bars/insets, accessibility labels, font scaling, touch targets, and contrast in both themes.

### 2.2 Financial calculations and domain correctness (highest priority)
- Cross-check each income, expense, net monthly flow, yearly aggregate, category breakdown, goal deposit total, remaining goal amount, and progress percentage against the underlying Room rows.
- Verify **`Sisa bulan ini` (income minus expense)** is not misrepresented as account balance or remaining budget; verify `Tahun ini` actually uses a year range or is relabeled accurately.
- Verify no double counting on edit/delete/undo, period changes, rapid saves, and after restore.
- Test `Long` amount boundaries, aggregate overflow risks, zero denominators, and unexpected invalid legacy records.
- Keep existing goal deposits separate from expense totals unless the user approves a new accounting rule. Do **not** audit hypothetical wallet/transfer bugs as implemented functionality until those features exist.

### 2.3 Room, persistence, migration, and media
- Inspect entity/DAO/repository constraints, query correctness and ordering, transaction boundaries, foreign keys, and cascade semantics.
- Verify historical rows survive schema migrations, with explicit versioned migration tests when schema changes. Do not use destructive migration fallback.
- Audit Room `Flow` collection and lifecycle, process death recreation, device rotation, and saved UI state.
- Validate private photo handling: URI permissions, missing/corrupted files, path traversal, deletion cleanup, oversized images, file writes on correct dispatcher, and failed copies.
- Inspect query plans for month/years/category filtering; index only when evidence supports it.

### 2.4 Backup / restore: adversarial and recovery cases
- Validate ZIP manifest versions, path traversal, duplicate entries, oversized archives, unsupported formats, missing photos, malformed database, canceled SAF actions, storage failures, and partial I/O exceptions.
- Test WAL-safe snapshot behavior, atomic replacement, rollback on failure, before/after record counts and relationships, and idempotent repeated restore on **test copies only**.
- Require a clear preview and confirmation before any data-replacing restore; verify UI reliably communicates that local data will be replaced.
- Test compatibility with old `manifest.json` version 1 backups. Any new tables must have a documented restore mapping and roundtrip tests.
- Never test restore against the user's only copy of data.

### 2.5 Performance, RAM, CPU, battery and stability
- Establish baseline on a **release-like/profileable build** on a physical device if available; distinguish emulator-only observations.
- Measure cold/warm startup, app navigation, Quick Add open/save latency, scroll jank/frame time, memory steady-state/peaks, image decode, charts, backup, query latency, and APK/AAB size.
- Inspect for ANR/main-thread disk operations (notably `PhotoStore.copyFromUri()` from `DESC.md`), excess recomposition, Flow collectors, retained references, memory leaks, and unnecessary repeated database work.
- Use Android Studio Profiler, Perfetto/System Trace, StrictMode (debug only), Layout Inspector, and APK Analyzer as appropriate. Consider Macrobenchmark/Baseline Profiles only if useful and supported by the environment.
- Compare measured before/after results on the same device/build conditions. Do not enforce arbitrary RAM/APK targets at the cost of correctness.
- Avoid background polling, startup OCR initialization, or elaborate visual effects that produce jank. Optimize images and lazy lists without destroying intended Premium Dark Finance design.

### 2.6 Security and privacy
- Audit input validation, file URI handling, ZIP extraction, temp-file cleanup, filename checks, storage access, and leakage of sensitive financial amounts in logs, notifications, screenshots, or accessibility descriptions where inappropriate.
- Check `allowBackup=false`, permission manifest, offline behavior, and that no hidden telemetry/network dependency is introduced.
- Review dependency and Android build warnings for actionable issues, but distinguish advisories from exploitable bugs.
- Note current lack of app lock/encryption as **risk/optional feature**, not a fabricated vulnerability exploit.

### 2.7 Compatibility, lifecycle, and edge cases
- Test supported Android API levels and available screen sizes/orientations; test light/dark/system mode, large fonts, gesture navigation, low-memory process death and state restoration.
- Test empty database, high data counts (100/1,000/10,000 synthetic transactions), long notes, many categories, no photos, missing photos, nearly full storage, and no access to selected document.
- Exercise rapid switching between tabs, repeated opening/closing sheets, foreground/background transitions, and interrupted save/restore.
- Include accessibility checks with TalkBack and non-color indicators where feasible.

## 3. Known investigation leads from DESC.md (verify before labeling as bugs)

1. `Tahun ini` card may show monthly figures mislabeled as yearly.
2. Current period may be frozen in ViewModel; month/year selector is missing.
3. Transaction category filter state may exist without working user control.
4. Hide-nominal appears inconsistent in transaction history.
5. Date input is typed manually, causing UX friction and invalid-date risk.
6. Delete actions and restore lack clear confirmation/undo/preview.
7. `PhotoStore.copyFromUri()` may perform I/O on main thread.
8. Theme preference does not persist between process restarts.
9. Photo size/resize and failure cleanup need review.
10. Automated tests and Room migration coverage are absent in the reported code.
11. Check status/navigation bar appearance at startup in light theme.
12. Backup and restore validator/snapshot implementation is described as hardened: **protect it rather than rewriting it casually**.

## 4. Severity and triage

- **P0 / Critical:** Data loss, wrong financial totals, unsafe restore, DB corruption, privacy leak, reproducible destructive bug.
- **P1 / High:** Crash, ANR, blocked main thread, broken essential transaction flow, major accessibility blocker.
- **P2 / Medium:** Broken filters/period UI, theme persistence, incorrect visual state, moderate performance regression.
- **P3 / Low:** Minor spacing, polish, non-blocking animation/jitter.

For each finding, record:
`ID | area | severity | status | affected version/device | reproduction steps | expected vs actual | evidence | suspected root cause | proposed fix | regression test | verification result`.

Where a test cannot be run, mark **Not tested** and give a reason. Avoid labeling speculation as a confirmed defect.

## 5. Execution workflow (gated)

### Gate A — Inventory and non-destructive baseline
- Verify project structure, Gradle/build variants, Git state, expected flows, and all current data/backup mechanisms.
- Create test-only data and test archives; identify safe execution environment.
- Run available build, lint, static checks, tests and smoke tests. Report tool/environment gaps honestly.
- Produce initial bug register and baseline measurements. **No cosmetic rewrite before this gate.**

### Gate B — Fix data integrity and crash-level findings
- Fix reproducible P0/P1 issues with minimal patches; add focused tests.
- Re-run targeted functional and backup regression checks after each change.
- Preserve existing v1 ZIP readability and Room data migration safety.

### Gate C — Measured optimization
- Fix confirmed main-thread I/O, recomposition, query and image performance problems.
- Audit R8/resource shrinking and dependency weight with **release** testing.
- Measure again, record improvement or regression, revert optimizations that reduce stability.

### Gate D — UI/UX redesign with regression checks
- Apply `MYDUIT_UIUX_SPEC.md` Premium Dark Finance design gradually.
- Compare screenshots in light/dark, different device sizes and font scales.
- Verify quick-add, transactions, goals, backup, and privacy flows still function.

### Gate E — Final verification
- Complete full smoke/regression matrix, high-data-count tests, restore roundtrip on cloned data, performance comparison and outstanding-risk list.
- Stop for user review; **do not commit, push, or perform destructive operations automatically**.

## 6. Mandatory test matrix

| Area | Minimum scenarios |
|---|---|
| Transaction CRUD | Create/edit/delete; zero/invalid/huge amount; double save; date boundary |
| Totals & budget | Month/year boundary; cross-check SQL rows; no incorrect double counting |
| Categories | Duplicate; used-category delete; category filter |
| Goals | Setor; delete setor; goal completed; 0%, 100%, >100%; deadline |
| Privacy | Every money UI including lists, charts, sheets, and accessibility |
| Themes | Light/dark/system; process restart; status bar; contrast |
| Photos | Normal, large, corrupt, canceled, missing, and deletion cleanup |
| Backup | Create ZIP; restore legacy v1; malformed ZIP; interrupted restore; data preservation |
| Performance | Cold/warm start, scroll, transaction save, large lists, main-thread I/O |
| Android lifecycle | Rotation, background/foreground, process recreation, low memory |
| Offline | All core flows work without connectivity or network permission |
| Accessibility | Large text, TalkBack labels, focus, touch targets, reduced motion |

## 7. Required final artifacts

1. `BUG_AUDIT_REPORT.md` — issue register including reproducibility, severity, evidence, status, and limitations.
2. `PERFORMANCE_BASELINE.md` — before/after measurements, device/build context, methodology, and unmeasured items.
3. `REGRESSION_TEST_MATRIX.md` — test cases and pass/fail/not-tested results.
4. `CHANGES_SUMMARY.md` — changed files, cause, fix, risks, and user-visible behavior.
5. Screenshots/recordings when available, with dark/light comparison.
6. Build/lint/unit/instrumented test results; explicitly state what could not be executed.

**Completion definition:** No known reproducible P0 defects remain, core finance and backup tests pass in tested environments, no major performance regression is introduced, and remaining findings are documented. Do not claim the app is "100% bug-free".

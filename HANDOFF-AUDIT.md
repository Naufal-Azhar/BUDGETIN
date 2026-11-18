# Handoff: Myduit repository audit

## Goal

Continue the whole-repository audit/cleanup in ponytail ultra mode. User explicitly asked to clean up remaining over-engineering, but to leave the current extended Material icons as-is. The current session also found and fixed a critical backup bug. Do not redo those changes without checking the tree first.

## Project

- Native offline Android personal-finance app in Kotlin + Jetpack Compose.
- One user/device/process; local Room SQLite database (`money.db`), private photo files (`files/uploads`), ZIP backup/restore through SAF.
- Android project: `android/`; app package: `com.myduit.app`.
- There are no test source files (`src/test` or `src/androidTest`).
- Entry points: `MainActivity`, `MyduitApp`; app flow via `MyduitNavHost`.
- Gradle: AGP 9.2.0, Gradle 9.6.0, Kotlin Compose 2.2.10, Room 2.7.0; minSdk 26, targetSdk 37.

## Work done this session

### Critical data-loss issue found and fixed

`BackupManager.exportTo` used to checkpoint and copy the live `money.db` file. Room uses WAL mode. On the emulator, the live DB file was 4 KB with no tables while `money.db-wal` was 61 KB and contained the actual records. The old ZIP only contained the incomplete DB, so restoring it could lose all data.

Fix now in `android/app/src/main/java/com/myduit/app/backup/BackupManager.kt`:
- Use SQLite `VACUUM INTO` on the live Room connection to create a standalone snapshot in cache.
- Escape SQL quotes in the snapshot path and fail if the snapshot file is empty.
- ZIP the snapshot as `myduit.db`, then photos and manifest.
- Restore extracts DB and photos to a temporary folder in one ZIP pass; validates/extracts DB before touching live files; applies DB rows through `DataCopier` in a Room transaction; only replaces live photos after DB transaction succeeds.

Verified on Medium Phone API 37 emulator:
- Backup ZIP contained a self-contained 36 KB DB with transaction row `(id=1, expense, 77777)`; SQLite CLI on host confirmed table and row.
- Restore round-trip: add second transaction `4444`, restore backup, only original `77777` remains.
- Photo round-trip: backup included `uploads/test-abc.jpg`; delete test photo; restore returned it to `files/uploads`.
- No AndroidRuntime FATAL during restore.
- `:app:installDebug` passed after latest edits. Earlier `:app:assembleDebug` also passed before latest small restore-flow edits; rerun final build now.

### Smaller cleanups already done

- Removed unused CameraX dependencies (4) and CAMERA permission/feature from manifest. App uses system Photo Picker.
- Removed `androidx.documentfile:documentfile`; no code uses it.
- Removed legacy importer UI-independent chain: `LegacyImporter.kt`, `MyduitRepository.importLegacy`, `MoreViewModel.importLegacy`. However, git status oddly still shows `LegacyImporter.kt` modified rather than deleted; inspect file and status. It might be a tracked deletion represented strangely by the harness, or the file was re-created; confirm before claiming removal.
- Removed unused `CategoryDao` APIs (`observeByType`, `get`, `count`, `insertAll`) and unused imports.
- Removed the unused duplicate seed helper/category factory; retained database callback SQL seed.
- Changed `MyduitDatabase.reset(ctx)` to `reset()` because its argument was unused.
- Keyed transaction and goal form `remember` state on `editing?.id`, avoiding stale fields when switching records.
- `BackupManager` no longer has duplicate unzip passes; photos are staged in temp dir then copied after DB transaction success.

## Do not do / decisions

- User chose **not** to replace extended icons. Keep `material-icons-extended`; current distinct icons are BarChart, ReceiptLong, Savings, MoreHoriz, LightMode, DarkMode. 35 MB Gradle AAR but APK shrinks unused icon code; changing art is a user-visible tradeoff the user declined.
- Do not remove ViewModels: pass-through-looking ViewModels follow normal lifecycle ownership and moving repository access into composables would be worse.
- Do not replace `ContainerVMFactory` solely for fewer lines; the current small `when` factory works, and native alternative is not clearly smaller.
- Do not merge restore extraction with DB copy; staging before mutation prevents corrupt archive/data loss.
- Keep `DataCopier`: it is needed by restore to translate backup DB rows into the Room schema.

## Important current state / caution

- This repo may be dirty with user changes. Never reset/checkout/revert anything. Inspect `git status` and each touched file before cleanup.
- There were 15 modified paths in latest git status, including some pre-existing user work from previous tasks (theme, navigation, search polish, etc.). Don't overwrite them.
- Last emulator state: Myduit running; test DB had transaction 77777 and a deliberately fake 8-byte `files/uploads/test-abc.jpg` created solely to verify photo backup/restore. Clean this fake photo and test transaction/data from emulator if appropriate, but do not use `pm clear` without user approval because it deletes app data. Safer: remove only the exact test photo and delete the exact transaction via UI/SQL, or leave emulator state and report it.
- `data/` contains the original legacy source DB and uploads; `data-lama-import.zip` exists. No need to delete unless explicitly asked.
- Current mode user request: ponytail ultra active.

## Next steps

1. Run `git status --short`, inspect full diff for all changed files, especially the anomalous `LegacyImporter.kt` status. Do not assume intended changes are the only changes.
2. Rebuild/install once after the final edits:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
   Set-Location D:\project\Receipt\android
   .\gradlew.bat :app:installDebug --console=plain
   ```
3. Review remaining real findings only. Prior potential leftovers need grep verification before claiming dead code: repository `getGoal`, `deposited`, `getTrx`; ViewModel `setCategory`; `androidx.room:room-ktx`; `kotlinx-coroutines-android`; `isSystemInDarkTheme`; `PhotoStore.randomHex`; imports. Earlier audit claimed some unused APIs remain. Either remove with a build check or state why kept.
4. Add no broad framework. If a risky data behavior is worth a test, add the smallest test only if test setup is already available; otherwise report that none exists (don't quietly add a large test stack).
5. Update README docs only when asked; current `android/PROJECT.md` still has stale legacy import instructions and claims Room schema is identical to old DB even though conversion now uses `DataCopier`.
6. Finish with a concise report: real fixes, build/test evidence, unresolved known limits. Do not report estimates as measured APK savings.

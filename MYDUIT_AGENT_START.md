# Myduit — AI Agent Start Task (Revised Visual Direction)

Read in this order:
1. `DESC.md`
2. `MYDUIT_UIUX_SPEC.md`
3. Actual Kotlin source code and current previews/screenshots

## Important correction
Previous direction that emphasized a square `Command Code` visual identity is **no longer the target visual style**.

### New visual target
The user wants Myduit redesigned to look like a **premium dark finance mobile app**:
- rounded cards
- deep navy/dark background
- standout total balance card
- soft layered surfaces
- compact metric cards
- clean charts
- mobile-first layout
- polished and modern finance feeling

You are **not** rebuilding the app from scratch.
Keep:
- Kotlin
- Jetpack Compose
- Room
- DataStore
- offline-first architecture
- ZIP backup/restore
- existing four-tab navigation as base structure

## Current priority
Implement in this order:

### P0 — fix correctness and UX safety
- fix the incorrect/misleading period summary logic
- add proper month/year navigation
- make hide-nominal consistent everywhere
- persist theme selection
- replace manual date typing with date picker
- add delete confirmation or undo
- add restore preview and destructive confirmation
- move photo copy work off main thread
- improve loading and feedback states

### P1 — redesign visual layer to premium finance style
- redesign dashboard cards
- redesign quick add flow
- redesign transaction history UI
- redesign target/goals UI
- redesign settings / backup page
- apply consistent premium finance design system

## Constraints
- Do not introduce network/cloud
- Do not break backup compatibility carelessly
- Do not do unnecessary tech stack replacement
- Do not commit or push automatically
- Show changes clearly and stop for review after major progress

If an earlier document conflicts with this revised visual direction, follow `MYDUIT_UIUX_SPEC.md`.

## Additional mandatory requirement — Comprehensive Bug Audit & Performance Hardening
Before major visual refactors, read and follow `MYDUIT_PERFORMANCE_BUG_AUDIT.md`.
Audit all core screens, financial calculations, database, photo storage, backup/restore, privacy, accessibility, lifecycle, Android compatibility, and performance. Separate **confirmed bugs** from **suspected risks** and **unimplemented features**. Record reproduction steps, severity, evidence, fixes and regression results. Fix data-loss and financial-integrity issues before cosmetics. Use safe test data; never perform destructive tests on the user's live database. Deliver the audit report, performance baseline, regression matrix, and file-by-file change summary. Do not claim tests passed unless actually run.

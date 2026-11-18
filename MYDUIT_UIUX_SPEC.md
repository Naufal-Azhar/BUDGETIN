# MYDUIT — UI/UX Redesign & Implementation Specification

**Version:** 2.0  
**Basis:** `DESC.md` (17 November 2026) + user visual direction update  
**Status:** Revised target specification for the existing Android app

> **Important:** This specification replaces the earlier visual direction.  
> **Do not use the old Command Code square-panel aesthetic as the primary redesign target.**  
> Keep the existing **Android native architecture** and offline-first behavior, but redesign the UI to match a **premium dark finance mobile app** style similar to the user-provided inspiration: rounded cards, deep navy background, high-contrast amounts, clean minimal charts, soft layering, and modern mobile-first interactions.

---

## 0. Source of truth & implementation boundaries

### Verified from `DESC.md`
Myduit is currently:
- Android native app
- Kotlin + Jetpack Compose + Material 3
- Offline-only
- Uses Room/SQLite, DataStore, private local photo storage, and ZIP backup/restore
- Has four main tabs: **Beranda, Transaksi, Target, Lainnya**

### Hard constraints
1. **Keep Kotlin + Jetpack Compose + Room + DataStore.** Do not rebuild as web/PWA.
2. **Stay offline-first** and **no network permission**.
3. **Do not break existing data** for transactions, goals, categories, photos, and ZIP backup/restore.
4. Preserve the existing app purpose: quick personal finance recording for one user.
5. Redesign the UI visually, but **do not destroy the current product structure** unless explicitly required.
6. Advanced features may be phased in, but the **core capture flow must remain simple and fast**.
7. The visual target is now **premium dark finance**, not developer-tool/dashboard aesthetic.

### Design goal summary
The app should feel like:
- modern and premium
- mobile-first
- elegant and calm
- high trust for money tracking
- quick for daily use
- visually closer to the uploaded inspiration: dark, layered, rounded, bright summary card, soft charting, bottom navigation, compact finance cards

---

## 1. Design direction (new visual target)

### 1.1 Reference style
Use a **premium finance app** visual language inspired by the provided image:
- Dark blue / navy app background
- Multiple surface layers with subtle depth
- Rounded corners (not square cards)
- Main balance card that stands out strongly
- Small summary cards below the hero card
- Minimal line and bar charts
- Bottom navigation with rounded treatment
- High-contrast currency values
- Colorful but controlled accents
- Friendly, polished mobile layout

### 1.2 Overall feel
Keywords:
- Premium
- Dark
- Financial
- Clean
- Rounded
- Soft depth
- High contrast
- Minimal data visualization
- Mobile-centric

### 1.3 What to avoid
Do **not** use these as the main visual direction anymore:
- hard square cards everywhere
- flat black-and-white “developer console” feeling
- overly technical monospace-heavy layout
- dense borders with no depth
- harsh utilitarian layout that feels like admin panel
- too many labels like `// section` unless used very subtly

Monospace may still be used sparingly for numbers or tags if it helps, but it is **not** the main visual character anymore.

---

## 2. Product goals

### Primary goals
1. Record expenses and income quickly.
2. Let the user understand monthly money condition at a glance.
3. Keep transactions, goals, and budgeting easy to review.
4. Make the UI pleasant enough that the user wants to keep using it.
5. Keep backup/restore safe and understandable.

### UX priorities
Priority order:
1. Quick transaction entry
2. Clear monthly summary
3. Good readability of money values
4. Trust and safety around destructive actions and backup
5. Clean and premium visual consistency
6. Advanced analytics as secondary

---

## 3. Information architecture

Keep the four main tabs, but redesign their hierarchy and visual presentation.

### Main tabs
1. **Beranda** — overview dashboard
2. **Transaksi** — transaction history, filters, quick add
3. **Target** — savings goals
4. **Lainnya** — settings, categories, backup, future advanced pages

### Additional sub-pages or modal flows (phase-based)
- Budget categories
- Wallets / accounts
- Subscription tracker
- Spending forecast
- Receipt OCR flow
- Customizable dashboard settings

These can live inside **Lainnya** or be opened as secondary screens, instead of adding too many bottom-nav items.

---

## 4. Visual system

## 4.1 Core design language

The UI should be built around:
- rounded cards
- layered surfaces
- compact card-based dashboard
- clear spacing
- readable charts
- strong hierarchy of money values

### Visual hierarchy
1. Total balance / monthly summary
2. Key metrics (income, expense, remaining)
3. Chart / category insight
4. Latest transactions / goals
5. Utility actions

---

## 4.2 Color system

Suggested starting tokens:

| Token | Value | Usage |
|---|---|---|
| `bgPrimary` | `#0B1220` | App background |
| `bgSecondary` | `#10192B` | Surface background |
| `surface` | `#162238` | Main cards |
| `surfaceSoft` | `#1C2942` | Secondary cards |
| `surfaceElevated` | `#22314D` | Elevated card layer |
| `textPrimary` | `#F8FAFC` | Main text |
| `textSecondary` | `#A8B3C7` | Secondary text |
| `textMuted` | `#7B879C` | Low-emphasis text |
| `accentPrimary` | `#F1E55B` | Hero balance card / important CTA highlight |
| `accentDark` | `#1C2240` | Accent support |
| `income` | `#3DDC97` | Income / positive |
| `expense` | `#FF7A7A` | Expense / negative |
| `chartBlue` | `#66A3FF` | Chart line / info |
| `chartPurple` | `#9F7AEA` | Chart highlight |
| `chartOrange` | `#FFB454` | Category ring/chart highlight |
| `borderSoft` | `rgba(255,255,255,0.08)` | Soft border |
| `shadowTint` | `rgba(0,0,0,0.35)` | Soft shadow |

### Color behavior rules
- Hero balance card may be **yellow / warm highlight** like the inspiration.
- Other cards should stay in dark navy/blue family.
- Use green for positive money, red for negative money, blue/purple/orange for charts and accents.
- Avoid too many saturated colors at once.
- Keep charts readable on dark surfaces.

---

## 4.3 Typography

Recommended:
- Primary font: **Inter**, **SF Pro**, or Android equivalent clean sans
- Secondary numeric emphasis: same family with tabular figures if possible

### Type scale
| Level | Size | Weight | Usage |
|---|---|---|---|
| Display | 28–34sp | Bold | Total balance |
| H1 | 22–24sp | SemiBold/Bold | Screen title |
| H2 | 18–20sp | SemiBold | Card titles |
| Body | 14–16sp | Regular | Main content |
| Small | 12–13sp | Medium | Metadata |
| Caption | 11–12sp | Regular | Secondary info |

### Typography rules
- Money values must be highly legible.
- Avoid too much tiny muted text.
- Titles should be concise.
- Use sentence case, not overly technical labeling.

---

## 4.4 Shape & spacing

### Shape tokens
| Component | Radius |
|---|---|
| App shell / large cards | 24dp |
| Secondary cards | 20dp |
| Chips | 14–18dp |
| Bottom nav container | 24dp |
| FAB / quick action | 20–24dp |
| Inputs | 16–20dp |
| Small pills / tags | 999dp |

### Spacing system
Base unit: 4dp

Common spacing:
- 8dp
- 12dp
- 16dp
- 20dp
- 24dp
- 32dp

Use generous breathing room, especially on the dashboard.

---

## 4.5 Elevation & shadows

This UI should not feel flat.
Use:
- soft shadow under floating surfaces
- layered cards
- subtle separation from background
- low-contrast border plus shadow

Avoid harsh material elevation stacks. The feeling should be soft and premium.

---

## 4.6 Iconography

Use clean outline or filled icons consistently.
Category emoji can stay temporarily for compatibility, but the preferred redesign direction is:
- better finance-style icons
- consistent icon circle/avatar backgrounds
- category icons with subtle color tint

---

## 5. Reusable component system

Create reusable Compose components as needed.

Recommended components:
- `MyduitScaffold`
- `DashboardHeroCard`
- `MetricMiniCard`
- `InsightChartCard`
- `CategoryProgressCard`
- `TransactionListItem`
- `QuickAddSheet`
- `RoundedSearchBar`
- `FilterChipGroup`
- `WalletCard`
- `BudgetProgressItem`
- `GoalCard`
- `SubscriptionCard`
- `ForecastCard`
- `HeatmapCard`
- `SectionHeader`
- `PrimaryActionButton`
- `SecondaryActionButton`
- `ConfirmationSheet`
- `BackupStatusCard`

All components must have:
- loading state if needed
- empty state if needed
- error-friendly state if needed
- dark/light theme compatibility
- accessibility semantics

---

## 6. Screen-by-screen UI/UX specification

## 6.1 Beranda (Dashboard)

### Purpose
Give the user a quick, beautiful summary of current financial condition.

### Layout order
1. Greeting / profile strip (optional lightweight top row)
2. Main balance card
3. Small metric cards
4. Monthly income/expense chart
5. Budget category progress
6. Savings goals preview
7. Recent transactions preview

### Main balance card
Should visually resemble the inspiration:
- standout highlighted card
- rounded
- high-contrast amount
- shows total balance or “saldo total”
- includes small labels for monthly income and expense

Suggested content:
- `Total Balance`
- `Rp x.xxx.xxx`
- income summary
- expense summary
- optional wallet summary badge

### Mini metric cards
Below hero:
- wallet total or active wallets
- monthly spending
- monthly income
- budget remaining
- forecast snippet (later phase)

### Chart card
Show monthly income vs expense in a clean minimal chart.
Requirements:
- readable on dark background
- line or bar-line hybrid
- month selector
- touch interactions optional but not required for MVP

### Budget category progress section
Show top categories with progress bars.
Each item shows:
- category icon/name
- used amount
- remaining or limit
- percentage
- progress bar

### Savings goal preview
Show compact goal cards or horizontal carousel.
Each card shows:
- goal name
- current saved / target
- progress
- due info or status

### Dashboard interactions
- quick add transaction button must be accessible from here
- month selector should exist
- cards may navigate to detailed screen
- customizable dashboard comes later

### Empty state
If no data exists:
- show welcoming card
- explain first step
- CTA: `Tambah transaksi pertama`

---

## 6.2 Quick Add Transaction

### Goal
Make recording a transaction extremely fast.

### Interaction model
Use a **bottom sheet** or modal sheet rather than a rigid alert dialog.

### Fields
Required:
- type: expense / income / transfer (transfer later when wallets exist)
- amount
- category
- wallet/account (when implemented)
- date

Optional:
- note
- photo / receipt
- recurring template selection

### UX rules
- amount field should be primary focus
- numeric keypad optimized
- categories easy to tap
- use date picker, not manual date typing
- allow save and save-and-add-another
- show success feedback with undo if possible

### Speed features
- remember last used category if appropriate
- remember last wallet if appropriate
- default date = today
- allow photo attachment

---

## 6.3 Transaksi

### Purpose
Browse, search, filter, and edit transaction history.

### Layout
1. Header
2. Search bar
3. Filter chips / pills
4. Transaction list
5. Floating add button

### Search and filters
Include:
- search by note
- filter by type
- filter by category
- filter by month/year
- future: filter by wallet/account

### Transaction list item
Each item should show:
- icon/avatar
- category or note
- date
- amount
- wallet (if available)
- optional tag or receipt indicator

Visual style:
- rounded card or semi-card row
- compact but clear
- colored amount
- strong readability

### Edit/Delete behavior
- tap item = open detail/edit sheet
- delete requires confirmation or undo
- no silent destructive action

### Privacy mode
Hide nominal must apply consistently here too.

### Empty states
- no transactions at all
- no results for current filters
- no category exists for selected type

---

## 6.4 Multiple Wallets / Accounts

### Important
This is a later-phase feature, because current app does not yet model wallets.

### Purpose
Allow separation of money sources:
- cash
- bank
- e-wallet
- savings

### Wallet UI
Show wallet cards with:
- wallet name
- current balance
- optional icon/color
- account type

### Rules
- transfer must not count as income/expense
- default migration should safely map old data later
- keep wallet design visually aligned with premium finance style

---

## 6.5 Budgets

### Purpose
Let user control category spending against targets.

### UI
Budget screen or section shows:
- month selector
- total budget usage summary
- category-by-category progress bars
- over-budget warnings

Each row shows:
- category
- spent
- limit
- remaining
- progress bar
- status label

---

## 6.6 Target (Savings Goals)

### Purpose
Track saving goals clearly and attractively.

### Goal list design
Each goal card shows:
- title
- saved amount / target amount
- progress bar
- percent complete
- due date or status
- optional image/icon

### Goal detail screen/sheet
Show:
- large goal header
- progress summary
- amount remaining
- deposit history
- add deposit action
- mark as completed

### UX improvement
Add helpful insight such as:
- `Kurang Rp... lagi`
- `Agar tercapai tepat waktu, perlu menabung sekitar Rp... per bulan`

Goal deposits remain separate from normal transactions unless intentionally designed otherwise.

---

## 6.7 Subscription Tracking

### Purpose
Track recurring paid services.

### UI
Each subscription card shows:
- service name
- amount
- billing cycle
- next due date
- category or wallet
- active/inactive status

Should be simple and not too enterprise-like.

---

## 6.8 Spending Forecast

### Purpose
Give a simple estimate of end-of-month spending.

### UX rule
Start with simple deterministic forecast.
Do **not** pretend it is AI prediction.

### Card content
- current spent amount
- projected end-of-month amount
- explanation of formula
- optional note about recurring expenses impact

Label clearly as `Perkiraan`.

---

## 6.9 Calendar Heatmap

### Purpose
Help user see which dates had heavier spending.

### UI
- month calendar grid
- intensity-based spending indication
- tap date to open transactions for that date

Should use a compact premium finance style, not GitHub-style harsh blocks.

---

## 6.10 Receipt OCR

### Purpose
Help prefill transaction data from receipt photos.

### Flow
1. user picks receipt image
2. OCR runs locally/offline
3. app extracts candidate total/date/merchant
4. user reviews and edits
5. app saves only after confirmation

### Constraint
Must remain offline and should not degrade core app performance.
This is a later phase.

---

## 6.11 Customizable Dashboard

### Purpose
Allow the user to personalize home widgets.

### First version
Only allow:
- show/hide widgets
- reorder widgets
- reset layout

Do not build complex drag-and-drop first unless needed.

---

## 7. Micro-interactions

Use subtle, tasteful motion.

Examples:
- smooth bottom sheet reveal
- soft amount transition
- progress bar fill animation
- chart transition on month change
- FAB press feedback
- success snackbar
- skeleton or loading shimmer where appropriate

Keep it elegant and minimal.
No noisy animations.

---

## 8. UX corrections needed from current app

These are important based on `DESC.md`.

### Must fix
1. `Tahun ini` card logic/label mismatch
2. Add explicit month/year selector
3. Apply hide nominal everywhere consistently
4. Replace manual date typing with proper date picker
5. Add delete confirmation or undo
6. Add safe restore preview + explicit confirmation
7. Move photo copy off main thread
8. Persist theme selection
9. Improve empty states
10. Add better feedback/loading for long operations

These are P0/P1 priorities.

---

## 9. Architecture guidance for implementation

Keep architecture simple.

### Recommended structure
- UI layer: Compose screens/components
- ViewModel layer: state and events
- Repository layer: business rules + data access orchestration
- Room/DataStore: local persistence

### Principles
- Avoid over-engineering
- Keep reusable UI components practical
- Source of truth stays local
- Domain rules must remain accurate
- Do not add unnecessary frameworks

### State handling
Use ViewModel-driven screen state.
Keep UI state predictable.
Use repository methods for data integrity.

---

## 10. Implementation phases

## Phase P0 — UX correctness and safety
- fix wrong labels / aggregations
- month selector
- theme persistence
- date picker
- hide nominal consistency
- delete confirmation / undo
- restore preview & confirmation
- better loading/feedback
- move photo IO off main thread

## Phase P1 — core redesign foundation
- redesign dashboard to premium dark finance style
- redesign transaction list and quick add sheet
- redesign goal cards and goal details
- redesign settings / more page
- consistent rounded design system
- better spacing / typography / card hierarchy

## Phase P2 — budgeting & richer finance structure
- budget category progress
- better charting
- calendar heatmap
- multiple wallets/accounts (if approved)

## Phase P3 — advanced productivity features
- recurring templates
- subscription tracker
- spending forecast
- customizable dashboard

## Phase P4 — optional intelligence layer
- receipt OCR
- more insights and convenience features

---

## 11. Acceptance criteria

### Visual acceptance
- UI clearly resembles a premium dark finance app
- cards are rounded, layered, and visually polished
- main balance section stands out strongly
- charts feel modern and clean
- layout is mobile-first and elegant

### Functional acceptance
- user can quickly add a transaction
- user can review monthly financial summary clearly
- backup/restore remains safe
- privacy mode is consistent
- redesign does not break core data

### Engineering acceptance
- no unnecessary stack rewrite
- code remains maintainable
- components are reusable where it helps
- no network dependency introduced

---

## 12. Explicit instruction for AI coding agent

When implementing this redesign:
1. **Do not redesign Myduit as a square Command Code dashboard anymore.**
2. Use the **premium dark finance mobile UI** direction from this document.
3. Keep the Android native stack and local architecture.
4. Start with **P0**, then **P1**.
5. Before changing advanced features, stabilize core UX.
6. If something in earlier docs conflicts with this updated style direction, **this document wins**.

---

## 13. Short summary

**Myduit should become:**
- an elegant mobile personal finance app
- dark and premium in appearance
- fast for daily transaction capture
- visually similar in feel to the uploaded inspiration
- still offline-first and technically simple
- still based on the existing Android project


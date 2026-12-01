# Design Identity — KeepBill: Receipt & Warranty Vault

**Package**: `io.appfactory.keepbill`  
**Slug**: `keepbill-vault`  
**Tagline**: Snap receipts & serials offline — track warranties, return deadlines, and search every line item locally.

---

## 1. Archetype
**Archival Ledger & Thermal Cardstock**  
*(Distinct from ChromaTrue's 18% middle-grey Optical Precision Instrument, LabelRay's Botanical Apothecary, SplitLedger's electric-cobalt Swiss Utility, and InkForm's Prussian-blue Drafting Desk: KeepBill evokes a museum-grade warranty cabinet paired with crisp archival thermal cardstock, deep forest-teal filing stamps, notched claim stubs, and unmistakable return/warranty countdown meters.)*

---

## 2. Brand Mood & Core Visual Principles
KeepBill replaces anxious shoebox clutter and subscription-capped cloud warranty trackers with a calm, permanent, physical-feeling personal archive:
- **Light Mode ("Archival Stone & Forest-Teal Vault")**: Warm archival stone (`#F6F4EE`) canvas, crisp white thermal proof cards (`#FFFFFF`), recessed cardstock filing trays (`#EFECE3`), deep forest-teal primary (`#0F4C5C`), and hairline rules (`#D7D2C5`).
- **Dark Mode ("Vault Obsidian & Luminous Teal")**: Deep vault obsidian (`#111316`) canvas, dark slate proof cards (`#171A1F`), elevated trays (`#232830`), and luminous archival teal (`#5CC3D8`).
- **Shape + Color + `tnum` Status Encoding (Never Hue Alone)**:
  - **Active Coverage (`● SAFE`)**: Archival Seal Green (`#1B6B56` light / `#4ADEA8` dark)
  - **Return Window Countdown (`◆ RETURN`)**: Amber Countdown (`#D97706` light / `#FBBF24` dark)
  - **Urgent <= 7d / Expiring (`▲ URGENT`)**: Expiry Crimson (`#C81E1E` light / `#F87171` dark)
  - **Expired / Archive (`■ ENDED`)**: Muted Slate (`#4E555E` light / `#9AA2AE` dark)

---

## 3. Color System (`ui/theme/Color.kt`)
| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `background` | `#F6F4EE` | `#111316` | Warm archival stone / vault obsidian canvas |
| `surface` | `#F6F4EE` | `#111316` | Main vault surface |
| `surfaceContainerLowest` | `#FFFFFF` | `#171A1F` | Receipt proof & warranty ledger cards |
| `surfaceContainerLow` | `#EFECE3` | `#1C2026` | Filing trays, serial plate cards, widget cards |
| `surfaceContainer` | `#E8E4D8` | `#232830` | Filter bars, search strips, batch shoebox queue |
| `surfaceContainerHigh` | `#DFDACB` | `#2C323D` | Pressed index tabs & countdown meter tracks |
| `primary` | `#0F4C5C` | `#5CC3D8` | Deep archival forest-teal / luminous teal primary |
| `onPrimary` | `#FFFFFF` | `#042C36` | High-contrast label on primary |
| `primaryContainer` | `#CBE7EE` | `#0C3F4D` | Active vault filter & primary highlight pill |
| `onPrimaryContainer` | `#072B35` | `#C2EEF7` | Text on primary container |
| `secondary` | `#1B6B56` | `#4ADEA8` | Active warranty health & claim-ready accent |
| `secondaryContainer` | `#D1EFE5` | `#0A4636` | Healthy warranty countdown pill container |
| `onSecondaryContainer` | `#083A2C` | `#B9F7DE` | Text on secondary container |
| `tertiary` | `#D97706` | `#FBBF24` | Return-window countdown & Pro vision accent |
| `tertiaryContainer` | `#FEF3C7` | `#593502` | Return window alert pill & Pro preview chip |
| `onTertiaryContainer` | `#5A2D00` | `#FEF3C7` | Text on tertiary container |
| `error` | `#C81E1E` | `#F87171` | Expiry crimson (<= 7d warning, expired, validation) |
| `errorContainer` | `#FEE2E2` | `#5C1111` | Critical deadline container |
| `onErrorContainer` | `#5F0A0A` | `#FEE2E2` | Text on error container |
| `onSurface` | `#15181C` | `#F2F0EA` | Primary ledger ink (>= 13:1 contrast) |
| `onSurfaceVariant` | `#4E555E` | `#B0B6BF` | Secondary dates, store notes, subtitles (>= 4.8:1) |
| `outline` | `#7B8087` | `#7D8591` | Input borders & focused cardstock outline |
| `outlineVariant` | `#D7D2C5` | `#2E343F` | Hairline ledger dividers & card borders |

### Material You Dynamic Color Strategy
- **Default**: `false` — KeepBill launches in its signature Archival Stone & Forest-Teal palette so thermal proof cards and amber/crimson countdown alerts remain unmistakable.
- **Settings Opt-In**: `"Material You Dynamic Palette"` toggle in Settings allows Android 12+ wallpaper-derived chrome while preserving semantic return/expiry badges.

---

## 4. Typography Pairing (`res/font/` + `ui/theme/Type.kt`)
- **Display & Editorial Mastheads**: **DM Serif Display** (`dm_serif_display_regular.ttf`) for `displayLarge`, `headlineLarge`, `headlineMedium`, vault screen mastheads, and Claim Packet headings.
- **UI Labels & Body Copy**: **Inter** (`inter_regular.ttf`, `inter_medium.ttf`, `inter_semibold.ttf`, `inter_bold.ttf`) for crisp hierarchy across filters, warranty policy notes, and category tags up to `1.5x` font scale.
- **Serials, SKUs, Prices, Tax & Countdown Metrics**: **JetBrains Mono** (`jetbrains_mono_regular.ttf`, `jetbrains_mono_medium.ttf`) with `fontFeatureSettings = "tnum"` on every price, tax total, model number, serial number, SKU, purchase date, and `days remaining` counter.

---

## 5. Layout Architecture & Adaptive Surfaces
KeepBill launches **directly into the Vault Ledger** — **zero login wall**, **zero onboarding slides**, **zero item limits**, **zero ads**.

1. **Vault (`VaultScreen` — Instant-Value Home)**:
   - Top Archival Masthead + **Return & Warranty Radar Strip**: shows active return windows (`<= 14d` / `<= 30d`), upcoming warranty expiries (`30d` & `7d`), and total protected asset value in `tnum` monospace.
   - **Instant Search & Semantic Query Bar**:
     - Free: Instant Room **FTS5** keyword search across merchant, product title, model/serial, category, notes, and OCR text + category/status filter chips (`All`, `Return Open`, `Expiring Soon`, `Protected`, `Tax Deductible`).
     - Pro: Toggleable or automatic **On-Device Semantic Receipt Search** (TF-IDF + domain semantic embeddings) so queries like `"kitchen appliance"` or `"winter tires"` rank `"Best Buy — KitchenAid KSM150"` or `"Discount Tire — Michelin X-Ice"` accurately with match score & reason pills.
   - **Vault Proof Cards**: Each card displays store & product title, category stamp, `tnum` price & purchase date, **Tactile Warranty Countdown Progress Pill** (with return-deadline marker), Model/Serial badge, thermal-enhanced thumbnail badge, and 1-tap `Inspect / Claim PDF`.
   - **Purposeful Empty State**: Inviting archival filing-card illustration/glyph with primary CTA `"Snap First Receipt"`, secondary `"Try Sample Receipt"`, and `"Import PDF / Photo"`.
   - **Adaptive Layout (`WindowWidthSizeClass`)**: Compact uses single-column list + `NavigationBar`; Medium/Expanded uses `NavigationRail` + two-pane split (scrollable ledger list on left, live Warranty Detail & 1-Tap Claim PDF preview on right).

2. **Snap & Lab (`CaptureScreen` — Receipt, Invoice & Serial-Plate Studio)**:
   - **Live CameraX Capture Viewfinder** (gracefully degrades on denied permission / camera-less emulators) with mode switch: `Receipt / Invoice`, `Serial Plate`, and **Pro** `Batch Shoebox`.
   - **Interactive Demo Receipt & Serial-Plate Bench**: 4 realistic sample documents (*Best Buy KitchenAid Stand Mixer + Extended Receipt*, *Home Depot Multi-Item Hardware Receipt*, *Bosch Dishwasher Rating & Serial Plate*, *Michelin Winter Tires Auto Invoice*) plus Gallery Picker & Android Share Sheet (`image/*`, `application/pdf`).
   - **Thermal-Ink Adaptive High-Contrast Enhancer**: Real local bitmap pipeline that normalizes uneven store lighting, boosts faded thermal grey ink to crisp black-on-archival-white, and lets users toggle/preview `Original` vs `Thermal Ink Enhanced` before saving.
   - **Pro Structured Vision Parser & Multi-Item Splitter**:
     - `foss`: 100% open-source local text/layout structured extractor (merchant, date, currency, subtotal, tax, total, return window, warranty duration, model #, serial #, SKU, line items).
     - `play`: Adds bundled Google ML Kit Text Recognition v2 feeding the structured receipt & appliance serial-plate parser.
     - Multi-Item Receipt Splitter: lets users turn one multi-item hardware/electronics receipt into individual item warranties with one tap (`Split into N Item Warranties`).

3. **Claim & Tax (`ClaimsTaxScreen` — Radar, Claim Packets & Year-End Bundles)**:
   - **Return & Warranty Alert Timeline**: 7-day critical alerts, 30-day notice window, and local WorkManager reminder test/schedule controls (`30d` & `7d` prior).
   - **1-Tap Claim Packet PDF Generator (Free)**: Select any item (or edit attached receipt photo + product photo + serial plate details) and build a crisp multi-section **Manufacturer / Insurance Claim Packet PDF** via Android `PdfDocument`, complete with claim checklist, store/date/price/model/serial block, and embedded thermal-enhanced receipt & product images, exportable via system Share Sheet.
   - **Year-End Deductible Tax Bundle & Portable Backups**:
     - Free: Full portable **ZIP** (manifest JSON + CSV + stored proof images), **CSV**, and **JSON** vault export & validated import.
     - Pro: **Batch Shoebox Filing** + **Year-End Deductible Tax Bundle CSV & Multi-Page PDF Export** grouped by tax year & category.

4. **Settings & Vault Sync (`SettingsScreen`)**:
   - **Free <-> Pro Preview Switcher (`BuildConfig.BILLING_ENABLED = false`)**: Instant 1-tap toggle between `AppTier.FREE` and `AppTier.PRO` plus transparent Free vs Pro comparison sheet.
   - **Optional Account & Vault Sync Card**:
     - `play`: Credential Manager (`androidx.credentials` + `googleid`) + Firebase Auth (`firebase-auth`), optional Firebase Firestore / Crashlytics / Remote Config wired strictly in `src/play/` behind `src/main/` interfaces, with automatic **Local Google OAuth Preview** when `google-services.json` is not provisioned or under Robolectric.
     - `foss`: Zero-GMS local vault profile & offline JSON/ZIP backup status (zero Play Services, zero `INTERNET` permission).
   - Theme mode (`System` / `Light` / `Dark`), Material You toggle, Alert Schedule preferences (`30d` & `7d`), Default Currency.

---

## 6. Signature Micro-Interactions & Tactile Haptics
1. **Tactile Warranty Countdown Progress Pill**: Custom animated progress bar (`animateFloatAsState`) displaying elapsed vs remaining return & warranty windows with milestone tick markers (`7d`, `30d`, `End`), shape+color status chip, and `tnum` days readout.
2. **Thermal-Ink Cardstock Contrast Toggle / Split Reveal**: Smooth animated crossfade & Canvas grid guide comparing raw faded thermal paper against thermal-ink enhanced proof.
3. **Archival Stamp Haptics**:
   - `HapticFeedbackType.TextHandleMove` when toggling category chips, thermal-ink filter, or line-item split checkboxes.
   - `HapticFeedbackType.LongPress` when sealing a receipt into the vault, generating a Claim Packet PDF, or completing a Batch Shoebox filing pass.

---

## 7. Native Android Superpowers
1. **Jetpack Glance Home-Screen Widget (`KeepBillWidget` — "Return & Warranty Radar")**: Shows open return deadlines, <=30d expiring warranties, protected asset total, and 1-tap `Quick Snap` & `Open Radar` actions.
2. **Static App Shortcuts (`shortcuts.xml`)**: `Quick Snap Receipt`, `Add Serial Plate`, `Expiring Radar`.
3. **Android Share Target (`ACTION_SEND` / `ACTION_SEND_MULTIPLE` for `image/*` & `application/pdf`)**: Share email/Amazon invoice PDFs or gallery receipt photos directly into KeepBill's Capture & Parser workbench.
4. **Offline WorkManager Notification Engine (`WarrantyAlertWorker`)**: Periodic local check delivering 30-day & 7-day return/warranty notifications completely offline.

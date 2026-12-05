# KeepBill Vault — Complete Button, Feature & Screen Audit Matrix

**App**: KeepBill Vault (`io.appfactory.keepbill` FOSS / `com.keepbillvault` Play)  
**Audit Date**: 2026-12-05  
**Scope**: 100% of screens, navigation tabs, FABs, top-bar actions, chips, toggles, forms, dialogs, sheets, Settings items, Free vs Pro Preview controls, and native Android superpowers.

---

## 1. Navigation Shell (`AppRoot.kt`)

| Control / Element | Location | Expected Real Function | Status |
|---|---|---|---|
| Bottom Nav: `Vault` (`nav_vault`) | `KeepBillBottomBar` / `KeepBillNavRail` | Switches active pane to `VaultScreen`, dismisses Auth/Pro overlays, persists state | ✅ Verified |
| Bottom Nav: `Snap` (`nav_capture`) | `KeepBillBottomBar` / `KeepBillNavRail` | Switches active pane to `CaptureScreen` | ✅ Verified |
| Bottom Nav: `Claims & Tax` (`nav_claims_tax`) | `KeepBillBottomBar` / `KeepBillNavRail` | Switches active pane to `ClaimsTaxScreen` | ✅ Verified |
| Bottom Nav: `Settings` (`nav_settings`) | `KeepBillBottomBar` / `KeepBillNavRail` | Switches active pane to `SettingsScreen` | ✅ Verified |
| Quick Snap FAB (`cd_quick_snap_receipt`) | `VaultScreen` scaffold FAB | Navigates directly to `CaptureScreen` (`CAPTURE`) | ✅ Verified |
| Undo Snackbar Action (`action_undo`) | `UndoDeleteSnackbarEffect` | Restores `lastDeletedItem` back into Room DB & selects it | ✅ Verified |
| System Back Handler (`AppRootBackHandler`) | `AppRoot` | Dismisses Policy Sheet → Reauth Dialog → Delete Step → Logout Dialog → Forgot PW → Auth → Pro Sheet → Selected Item → navigates to Vault | ✅ Verified |

---

## 2. Vault Screen & Detail Inspector (`VaultScreen.kt`, `ArchivalComponents.kt`, `VaultDetailComponents.kt`)

| Control / Element | Location | Expected Real Function | Status |
|---|---|---|---|
| Tier Header Chip (`FREE • TRY PRO` / `PRO ACTIVE`) | `VaultHeaderRow` | Opens `SubscriptionScreen` (`showProSheet = true`) | ✅ Verified |
| Empty State: `Snap First Receipt` | `VaultEmptyStateCard` | Navigates to `CaptureScreen` | ✅ Verified |
| Empty State: `Try Sample` | `VaultEmptyStateCard` | Renders Best Buy Stand Mixer bitmap, runs thermal enhancement + OCR, opens `CaptureScreen` | ✅ Verified |
| Empty State: `Import PDF` | `VaultEmptyStateCard` | Launches `ActivityResultContracts.OpenDocument` (`application/pdf`, `image/*`), decodes & opens `CaptureScreen` | ✅ Verified |
| Search Field (`search_cd`) | `SearchAndSemanticBar` | Filters vaulted items via FTS5/LIKE keyword or Pro on-device semantic vector search (120ms debounce) | ✅ Verified |
| Search Clear (`search_clear_cd`) | `SearchAndSemanticBar` trailing icon | Clears `searchQuery` & refreshes full visible list | ✅ Verified |
| Semantic Chip (`Semantic (Pro)` / `Semantic AI`) | `SearchAndSemanticBar` | Free: opens `SubscriptionScreen` on **first tap**. Pro: toggles `useSemanticSearch` & recomputes matches | 🔧 Fixed (was silently flipping `useSemanticSearch=false` on 1st tap on Free tier; fixed in `VaultScreen.kt` & `KeepBillViewModel.kt`) |
| Filter Chips (`All`, `Return Open`, `Expiring <=30d`, `Protected`, `Tax Deductible`) | `FilterChipsStrip` | Filters visible items by return window, 30d urgency, active protection, or tax-deductible flag | ✅ Verified |
| Category Chips (`All Categories`, 8 `ItemCategory` chips) | `FilterChipsStrip` | Filters visible items by category; tapping active category toggles back to `null` | ✅ Verified |
| `Clear Search & Filters` | `NoMatchesCard` | Resets search query, filter chip to `ALL`, and category filter to `null` | ✅ Verified |
| Vault Proof Card | `VaultProofCard` | Opens item detail in `ModalBottomSheet` (compact) or right pane (expanded width) | ✅ Verified |
| Detail Claim Status Chips (`Filed`, `Return Window`, `Claim Ready`, `Submitted`, `Resolved`) | `VaultDetailInspector` | Persists `ClaimStatus` update in Room DB & shows localized status banner | ✅ Verified |
| `Generate 1-Tap Claim Packet PDF` | `VaultDetailInspector` | Renders archival `PdfDocument` (receipt + product photo + serials + metadata) & opens Android share sheet | ✅ Verified |
| `Remove From Vault` | `VaultDetailInspector` | Opens `Remove From Vault?` confirmation dialog | ✅ Verified |
| Delete Dialog: `Remove` / `Keep` | `VaultScreen` `AlertDialog` | `Keep` dismisses; `Remove` deletes from Room DB with Undo snackbar & prunes media after timeout/dismiss | ✅ Verified |

---

## 3. Capture & Camera Screen (`CaptureScreen.kt`, `CameraPreviewPane.kt`)

| Control / Element | Location | Expected Real Function | Status |
|---|---|---|---|
| Capture Mode: `Receipt / Invoice` | `CaptureHeaderAndModes` | Sets `CaptureMode.RECEIPT` | ✅ Verified |
| Capture Mode: `Serial Plate` | `CaptureHeaderAndModes` | Sets `CaptureMode.SERIAL_PLATE` (preserves receipt photo & attaches product/serial plate) | ✅ Verified |
| Capture Mode: `Batch Shoebox (Pro)` | `CaptureHeaderAndModes` | Free: opens `SubscriptionScreen`. Pro: enables `CaptureMode.BATCH_SHOEBOX` | ✅ Verified |
| `Enable Camera Viewfinder` | `CameraFallbackCard` | Requests `android.permission.CAMERA` runtime permission | ✅ Verified |
| Torch Toggle (`camera_cd_torch_on` / `off`) | `CameraControlsOverlay` | Toggles `camera.cameraControl.enableTorch(...)` | ✅ Verified |
| `Snap Receipt` / `Snap Serial Plate` | `CameraControlsOverlay` | Captures CameraX `ImageCapture` frame, rotates via EXIF, enhances thermal ink & runs OCR | ✅ Verified |
| `Photo` import button | `CaptureImportButtonsRow` | Launches `GetContent("image/*")` and runs thermal enhancement + OCR | ✅ Verified |
| `PDF Invoice` import button | `CaptureImportButtonsRow` | Launches `OpenDocument("application/pdf")`, renders first page & runs OCR | ✅ Verified |
| `Product` import button | `CaptureImportButtonsRow` | Launches `GetContent("image/*")` and attaches product/serial plate photo | ✅ Verified |
| Demo Bench Chips (5 realistic fixtures) | `DemoBenchStrip` | Renders synthetic thermal/serial bitmap, enhances ink, runs OCR & Pro parser | ✅ Verified |
| Thermal Comparison `Original` / `Enhanced` chips | `ThermalInkComparisonCard` | Crossfades between raw and CLAHE/threshold enhanced thermal receipt bitmap | ✅ Verified |
| Pro Multi-Item Splitter Checkboxes & `Split Into N Individual Warranties` | `MultiItemSplitterCard` (Pro) | Toggles detected line items and inserts N separate `VaultItem` warranties into Room DB | ✅ Verified |
| Batch Shoebox `Queue Photos` / `Demo Receipt` / Row Checkbox / Remove `IconButton` / `Auto-File N Shoebox Receipts` | `BatchShoeboxSection` (Pro) | Queues multi-image/demo receipts, toggles selection, prunes removed media, commits all selected items to Room DB | ✅ Verified |
| `Pro Auto-Parse` chip | `ReceiptMetadataEditor` (Free) | Opens `SubscriptionScreen` | ✅ Verified |
| Form Fields (`Merchant`, `Title`, `Date`, `Total`, `Return Days`, `Warranty Months`, `Model #`, `Serial #`, `Category` chips, `Flag as Tax Deductible` switch, `Notes`) | `ReceiptMetadataEditor` | Live-updates `CaptureDraftState` with ISO date & decimal validation; persisted to `SavedStateHandle` + sidecar | ✅ Verified |
| `Seal & Save to Vault` | `ReceiptSubmitCard` | Validates draft, saves `VaultItem` + line items to Room DB, navigates to `VAULT`, selects new item | ✅ Verified |
| `Queue in Batch Shoebox` | `ReceiptSubmitCard` (Pro) | Appends current draft into `batchQueue` & switches to `BATCH_SHOEBOX` mode | ✅ Verified |

---

## 4. Claims, Radar & Tax Screen (`ClaimsTaxScreen.kt`)

| Control / Element | Location | Expected Real Function | Status |
|---|---|---|---|
| `Run Offline Radar Alert Check Now` | `DeadlineRadarCard` | Requests `POST_NOTIFICATIONS` on API 33+ and triggers `WarrantyAlertWorker.postGroupedAlerts` + status banner | ✅ Verified |
| `Claim PDF` (per item row) | `ClaimPacketSection` | Generates real Claim Packet `PdfDocument` and launches share chooser | ✅ Verified |
| `Export Complete ZIP (JSON + CSV + Photos)` | `PortableBackupSection` | Builds portable ZIP archive with `vault-backup.json`, `vault-register.csv`, and disambiguated `media/` photos | ✅ Verified |
| `CSV Register` | `PortableBackupSection` | Writes `keepbill-vault-register.csv` & opens share chooser | ✅ Verified |
| `JSON Backup` | `PortableBackupSection` | Writes `keepbill-vault-backup.json` & opens share chooser | ✅ Verified |
| `Restore / Merge Backup (JSON / ZIP)` + `Merge` / `Replace Vault` dialog | `PortableBackupSection` | Opens document picker, validates bounded size/path safety, merges or replaces Room DB | ✅ Verified |
| Tax Year Filter Chips (`2026`, `2025`, ...) | `YearEndTaxBundleCard` | Switches `taxYearFilter` and recomputes deductible spend & tax totals | ✅ Verified |
| `Preview Pro for Tax Bundle Exports` | `TaxBundleActionsRow` (Free) | Opens `SubscriptionScreen` | ✅ Verified |
| `Tax Bundle PDF` | `TaxBundleActionsRow` (Pro) | Generates multi-page tax register `PdfDocument` & shares | ✅ Verified |
| `Tax CSV` | `TaxBundleActionsRow` (Pro) | Writes `keepbill-tax-<year>.csv` & shares | ✅ Verified |

---

## 5. Settings, Subscription, Auth & Policy (`SettingsScreen.kt`, `SettingsAccountCards.kt`, `SubscriptionScreen.kt`, `AuthScreen.kt`, `PolicyDialogs.kt`)

| Control / Element | Location | Expected Real Function | Status |
|---|---|---|---|
| `Enable Local FOSS Profile` (FOSS) / `Sign In / Create Account` (Play) | `AccountCloudSyncCard` | FOSS: activates offline local profile. Play: opens `AuthScreen` | ✅ Verified |
| `Save Snapshot` (FOSS) / `Sync Now` (Play) | `AccountCloudSyncCard` | Exports JSON snapshot locally (FOSS) or to Firebase Firestore `keepbill-vault` DB (Play) & records localized `Last sync` | 🔧 Fixed (localized `VaultSyncOutcome` strings in all 13 locales) |
| `Log Out` + Confirmation Dialog (`Log Out` / `Stay Signed In`) | `AccountCloudSyncCard` & `PolicyDialogs` | Signs out & clears sync status while keeping local receipts intact | ✅ Verified |
| `Delete Account` + 2-Step Dialog (`Continue` -> type `DELETE` -> `Delete Forever` + Reauth) | `AccountCloudSyncCard` (Play) & `PolicyDialogs` | Deletes Firestore cloud backup first, then deletes Firebase Auth user while preserving local vault | ✅ Verified |
| `Manage Plan & Compare` | `SubscriptionSummaryCard` | Opens `SubscriptionScreen` | ✅ Verified |
| Theme Chips (`System`, `Archival Stone`, `Vault Obsidian`) | `AppearanceAndPrefsCard` | Persists `ThemeMode` in DataStore & updates live theme + edge-to-edge system bars | ✅ Verified |
| Switches: `Material You Dynamic Palette`, `30-Day Alerts`, `7-Day Alerts`, `Archival Tactile Haptics` | `AppearanceAndPrefsCard` | Persists boolean settings in DataStore & applies immediately | ✅ Verified |
| Currency Chips (`USD`, `EUR`, `GBP`, `CAD`, `AUD`, `JPY`, etc.) | `AppearanceAndPrefsCard` | Persists `defaultCurrency` in DataStore & updates money formatting | ✅ Verified |
| `App Language` card & `Choose App Language` Radio Dialog (System Default + 13 locales) | `LanguageSectionCard` & `LanguagePickerDialog` | Updates `LocaleManager.applicationLocales` (API 33+) or SharedPrefs + `recreate()` (API 26–32) | ✅ Verified |
| `Export & Restore Backups` row | `DataAndPrivacyCard` | Navigates to `ClaimsTaxScreen` | ✅ Verified |
| `Clear Export Cache` row + Confirmation Dialog | `DataAndPrivacyCard` & `ClearExportCacheDialog` | Deletes cached export files in `cacheDir/exports` & refreshes byte count | ✅ Verified |
| `Privacy Policy` / `Terms of Service` rows | `DataAndPrivacyCard` | Opens `PolicyDocumentSheet` (`ModalBottomSheet`) with `Close` button | ✅ Verified |
| `Rate KeepBill` / `Share KeepBill` / `Send Feedback` | `AboutAndGrowthCard` | Opens external URL / Android share sheet / `mailto:` intent safely | ✅ Verified |
| `Open-Source Licenses` | `AboutAndGrowthCard` | Opens `PolicyDocumentSheet` with Apache 2.0 & font/library attributions | ✅ Verified |
| `Developer & Preview Options` accordion + `Free Tier` / `Pro Preview` chips + `Activate Pro Preview` / `Reset to Free Tier` | `DeveloperPreviewSection` (Debug builds) | Toggles `AppTier.FREE ↔ AppTier.PRO` via `LocalPreviewEntitlementRepository` | ✅ Verified |
| Subscription Screen: `Back` `IconButton`, `Monthly` / `Annual` / `Lifetime Vault` plan cards, `Unlock Pro Preview` / `Switch Back to Free Tier`, `Restore Purchases` (Play), `Manage Plan` (Play), `Terms of Service`, `Privacy Policy` | `SubscriptionScreen` | Selects plan, toggles Free/Pro preview, opens legal sheets, restores Play entitlements | ✅ Verified |
| Auth Screen: `Back`, `Continue Offline`, `Sign In`/`Create Account` chips, `Continue with Google`, `Display Name`/`Email`/`Password` fields, Password Visibility toggle, `Forgot Password?` + `Reset Password` dialog, `Sign In with Email`/`Create Account with Email`, `Continue Without Account` | `AuthScreen` (Play) | Full Credential Manager Google Sign-In, Firebase Email/Password auth & password reset with Local Preview fallback | ✅ Verified |

---

## 6. Native Android Superpowers

| Feature | Component | Expected Real Function | Status |
|---|---|---|---|
| Glance Home-Screen Widget (`Return & Warranty Radar`) | `KeepBillWidget.kt` / `KeepBillWidgetReceiver` | Displays live protected value, count, open returns, `<=30d` count, `Quick Snap` & `Open Radar` deep links | ✅ Verified |
| App Shortcuts (3 static shortcuts) | `shortcuts.xml` (foss & play) & `MainActivity.kt` | Launches directly into `snap_receipt`, `scan_serial`, or `expiry_radar` mode | ✅ Verified |
| Share Target (`ACTION_SEND`, `ACTION_SEND_MULTIPLE`) | `AndroidManifest.xml` & `MainActivity.kt` | Imports shared image/PDF into Capture or multiple images into Pro Batch Shoebox | ✅ Verified |
| WorkManager Offline Alerts | `WarrantyAlertWorker.kt` | Daily periodic + immediate 30d/7d return & warranty grouped notifications | ✅ Verified |

# KeepBill Vault — Deep QA, Button Audit & 13-Language Visual Verification Report

**App**: KeepBill Vault (`io.appfactory.keepbill` FOSS / `com.keepbillvault` Play)  
**Repository**: https://github.com/maansinghsidhu/keepbill-vault  
**Pull Request**: https://github.com/maansinghsidhu/keepbill-vault/pull/3 (`feat/deep-qa-button-i18n-audit`)  
**Verified Green CI Run (commit `b6cf714`)**: https://github.com/maansinghsidhu/keepbill-vault/actions/runs/47524334925  
**Audit Date**: 2026-12-05

---

## 1. Executive Summary & Real-Execution Gate

All checks ran against compiled Android builds and a real KVM hardware-accelerated **Android API 33 (`google_apis` x86_64, `pixel_6`)** emulator on GitHub Actions (zero local Gradle/emulator runs, zero stubbed handlers, zero weakened tests or linters):

| Gate | Scope | Outcome |
|---|---|---|
| **Stage 1 — Static Analysis & Unit/Robolectric Tests** (`2m51s`) | `spotlessCheck`, `detekt`, `lintFossDebug`, `compileFossDebugKotlin`, `testFossDebugUnitTest`, `testPlayDebugUnitTest` | Passed (100% green) |
| **Stage 2 — Dual-Flavor R8 APKs & FOSS Purity** | `assembleFossRelease`, `assemblePlayRelease`, `assembleFossDebug`, `aapt2` & ZIP inspection (`Verify FOSS APK Purity`) | Passed (zero GMS / Firebase / Play Services / `INTERNET` permission in FOSS) |
| **Stage 2 — Maestro Real Emulator Button E2E** (`20m30s` Stage 2) | `.maestro/01_vault_core_flow.yaml` + `.maestro/02_settings_subscription_and_account.yaml` (`36` screenshots + `buttons_contact_sheet.png`) | Passed (`36/36` screenshots captured & visually inspected) |
| **Stage 2 — 13-Language Emulator Visual & Logcat Sweep** | `en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar` (`26` screenshots + `i18n_contact_sheet.png`, `FATAL EXCEPTION` check) | Passed (`26/26` screenshots captured, visually inspected, zero crashes) |
| **i18n Structural Validator** | `python scripts/validate_i18n.py keepbill-vault` across all 13 `values*/strings.xml`, `locales_config.xml`, manifest & docs | `[PASS]` |

---

## 2. Bugs, UX/i18n Defects & Test Races Found and Fixed

1. **Free-Tier `Semantic (Pro)` First-Tap No-Op (`VaultScreen.kt`, `KeepBillViewModel.kt`)**
   - **Root Cause**: `useSemanticSearch` defaulted to `true`, so tapping `Semantic (Pro)` on Free tier dispatched `ToggleSemanticSearch(false)` instead of gating on `AppTier.PRO` first and opening `SubscriptionScreen` (`KeepBill Plans & Pro`).
   - **Fix & Verification**: Updated `VaultScreen.kt` and `KeepBillViewModel.kt` so Free-tier taps immediately open `KeepBill Plans & Pro` on the very first tap; added real assertion in `AppRootUiTest.kt` and verified end-to-end in Maestro screenshot `16_free_semantic_chip_opens_pro.png`.
2. **Hardcoded English Strings in Runtime Status Messages (`KeepBillViewModel.kt`, `foss/.../PlatformVaultRemoteServices.kt`, `play/.../PlatformVaultRemoteServices.kt`)**
   - **Root Cause**: `status_vault_read_warning`, `sync_dest_*`, and `sync_summary_*` used raw English strings rather than localized Android string resources.
   - **Fix & Verification**: Extracted to `values/strings.xml` and translated across all 13 locales; replaced untranslated strings in `values-fr` (`urgency_label_protected`), `values-tr` (`sub_badge_pro`, `capture_field_model`), and `values-in` (`capture_field_model`); updated `LocalizationTest.kt` to accept Arabic-Indic `%1$d` formatting (`٢`).
3. **Long-Locale Button & Chip Clipping / Ellipsize Defects (`ArchivalComponents.kt`, `SettingsAccountCards.kt`, `SettingsScreen.kt`, `CaptureScreen.kt`, `values-{es,fr,it}`)**
   - **Observed in earlier emulator sweep (`47516898483`)**:
     - `Try Sample` / `Import PDF` inside `VaultEmptyStateCard` clipped on single-line constraints in `de`, `es`, `fr`, `pt-BR`, `it`, `ja`, `tr`, `id`. Extracted `EmptyVaultSecondaryActions` with `PaddingValues(horizontal = 10.dp, vertical = 10.dp)`, `maxLines = 2`, and `TextAlign.Center`.
     - Card titles in `SubscriptionSummaryCard` and `AccountCloudSyncCard` benefited from `maxLines = 2` for `de` and `ja` wrapping (`Lokales Profil & Schnappschüsse`).
     - Theme selector chips in `AppearanceAndPrefsCard` clipped on the right edge in `ja` (`ボルトオブシディアン`). Switched the Theme chip container from horizontal `Row` to wrapping `FlowRow`.
     - Demo bench strip in `CaptureScreen.kt` switched to `FlowRow` and moved into `CapturePreviewAndBenchSection` so thermal previews remain visible immediately upon loading samples.
     - Shortened `nav_claims_tax` bottom navigation labels for 1-line fit in `es` (`Reclamos e IR`), `fr` (`SAV & impôts`), and `it` (`Casi e tasse`).
   - **Verified**: Visually confirmed clean multi-line wrapping and zero clipping across all `26` fresh screenshots in `47524334925`.
4. **Async Tier Update Race in Robolectric Test (`AuthAndSubscriptionUiTest.kt`)**
   - **Root Cause**: `SetPreviewTier(AppTier.PRO)` updates DataStore asynchronously; asserting `KEEPBILL PRO` synchronously raced on slower runners.
   - **Fix**: Awaited the recomposed UI state cleanly using `waitUntil`.
5. **CI Stage 2 FOSS Purity Enforcement (`.github/workflows/ci.yml`, `.github/scripts/run-maestro.sh`)**
   - Added automated `Verify FOSS APK Purity (No GMS/Firebase/Internet)` check inspecting `app-foss-release-unsigned.apk` via `aapt2` and `unzip`, plus 13-locale KVM emulator sweep and Pillow contact-sheet generation.

---

## 3. Functional Button E2E Verification (`36/36` Screenshots Inspected)

Every interactive control documented in [BUTTON_AUDIT_MATRIX.md](./BUTTON_AUDIT_MATRIX.md) was exercised against `io.appfactory.keepbill` in `.maestro/01_vault_core_flow.yaml` and `.maestro/02_settings_subscription_and_account.yaml` and visually inspected via `buttons_contact_sheet.png` and individual full-resolution PNGs:

| # | Screenshot | Control / Flow Verified | Visual & Functional Verdict |
|---|---|---|---|
| 01 | `01_vault_empty.png` | Cold launch empty vault state, header, Free chip, bottom nav | Pass — edge-to-edge padding & empty CTA card clean |
| 02 | `02_vault_snap_first_nav.png` | `Snap First Receipt` CTA -> `CaptureScreen` | Pass — navigates to `Snap & Extract`, shows modes & demo bench |
| 03 | `03_capture_try_sample.png` | Vault `Try Sample` CTA -> Best Buy Stand Mixer bitmap & OCR | Pass — thermal receipt preview & extracted metadata loaded |
| 04 | `04_capture_thermal_original.png` | `Original` toggle on Thermal-Ink Contrast Filter | Pass — switches preview rendering cleanly |
| 05 | `05_capture_thermal_enhanced.png` | `Enhanced` toggle on Thermal-Ink Contrast Filter | Pass — restores crisp enhanced high-contrast receipt |
| 06 | `06_capture_serial_plate_mode.png` | `Serial Plate` capture mode chip | Pass — camera/preview badge updates for serial plate mode |
| 07 | `07_capture_bosch_serial_plate.png` | `Bosch · Serial Plate` demo bench sample | Pass — `Product / Serial Plate Attached` card & preview rendered |
| 08 | `08_capture_form_tax_toggle.png` | `Receipt / Invoice` mode + form entry + `Tax Deductible` switch | Pass — `Apple Store`, `MacBook Pro 14`, `$1,730.92`, switch ON |
| 09 | `09_vault_saved_detail_sheet.png` | `Seal & Save to Vault` -> Room DB persist + Detail sheet | Pass — snackbar confirmation, `$1,730.92` metric updated |
| 10 | `10_detail_claim_ready.png` | `Claim Ready` status chip inside Detail sheet | Pass — active chip highlighted & snackbar confirms update |
| 11 | `11_detail_claim_pdf_share.png` | `Generate 1-Tap Claim Packet PDF` -> Android Share Sheet | Pass — real PDF generated via `FileProvider` & chooser shown |
| 12 | `12_detail_delete_keep.png` | `Remove From Vault` -> `Keep It` cancel dialog | Pass — item remains intact in detail inspector |
| 13 | `13_vault_delete_undo_snackbar.png` | `Remove From Vault` -> `Remove` -> Undo snackbar | Pass — item removed & Undo snackbar displayed |
| 14 | `14_vault_restored_after_undo.png` | Snackbar `Undo` action | Pass — `MacBook Pro 14` restored to Room & visible in Vault |
| 15 | `15_vault_fab_to_capture.png` | Vault Quick Snap FAB (`cd_quick_snap_receipt`) | Pass — navigates straight to clean `Snap & Extract` |
| 16 | `16_free_semantic_chip_opens_pro.png` | Free-tier `Semantic (Pro)` chip first-tap gate | Pass — opens `KeepBill Plans & Pro` immediately on 1st tap |
| 17 | `17_vault_no_matches_filter.png` | `Return Open` + `Expiring <=30d` filter chips empty state | Pass — shows `No vaulted receipts match this filter.` + Reset |
| 18 | `18_vault_search_active.png` | `Clear Search & Filters` -> search `"MacBook"` -> `Clear search` | Pass — live search filters to `MacBook Pro 14` & clears cleanly |
| 19 | `19_claims_radar_tax.png` | Bottom nav `Claims & Tax` -> `Claims, Radar & Tax` screen | Pass — active 30d alert card, PDF generator, backups & Tax card |
| 20 | `20_claims_radar_check.png` | `Run Offline Radar Alert Check Now` + notification permission | Pass — radar scan completes without crash |
| 21 | `21_claims_json_share.png` | `JSON Backup` export -> Android Share Sheet | Pass — `keepbill-vault-backup.json` exported & share sheet opened |
| 22 | `22_plans_and_pro.png` | Tax Bundle `2025` / `2026` chips & `Preview Pro for Tax Bundle Exports` | Pass — opens `KeepBill Plans & Pro` comparison & plan options |
| 23 | `23_sub_terms_sheet.png` | `Terms of Service` row on Subscription screen | Pass — modal bottom sheet renders full terms + `Close` CTA |
| 24 | `24_sub_privacy_sheet.png` | `Privacy Policy` row on Subscription screen | Pass — modal bottom sheet renders full privacy details + `Close` |
| 25 | `25_claims_pro_tax_unlocked.png` | `Unlock Pro Preview (Lifetime Vault)` CTA | Pass — unlocks Pro & activates `Tax Bundle PDF` / `Tax CSV` |
| 26 | `26_capture_pro_splitter.png` | `Home Depot · Multi-Tool` -> `Pro Multi-Item Receipt Splitter` | Pass — parses 3 tool warranties (`$179`, `$139`, `$89`) with checkboxes |
| 27 | `27_vault_pro_split_saved.png` | `Split Into 3 Individual Warranties` commit | Pass — all 3 Home Depot items persisted & listed in Vault |
| 28 | `28_capture_batch_shoebox_queued.png` | `Batch Shoebox` mode -> `Demo Receipt` -> `Queue in Batch Shoebox` | Pass — `4x Michelin X-Ice Snow` queued (`Auto-File 1 Shoebox Receipts`) |
| 29 | `29_vault_batch_filed.png` | `Auto-File 1 Shoebox Receipts` commit | Pass — `5 FILED` (`$2,999.59` protected value), `Semantic AI` active |
| 30 | `30_settings_main.png` | Bottom nav `Settings` -> `Vault Settings` | Pass — shows Offline FOSS Profile, `KEEPBILL PRO`, Preferences |
| 31 | `31_settings_foss_snapshot.png` | `Enable Local FOSS Profile` -> `Save Snapshot` | Pass — saves `5` items to `foss-vault-snapshot.json` with timestamp |
| 32 | `32_settings_dark_theme.png` | `Log Out` (`Stay Signed In` / `Log Out`) + `Vault Obsidian` dark theme | Pass — dark palette renders crisp contrast across cards & chips |
| 33 | `33_settings_language_dialog.png` | `App Language` -> `Choose App Language` dialog | Pass — displays System Default + all 13 native language names |
| 34 | `34_settings_clear_cache_dialog.png` | `Clear Export Cache` -> confirmation dialog -> `Clear Cache` | Pass — clears export cache safely (`0 B`) |
| 35 | `35_settings_licenses_sheet.png` | `Open-Source Licenses` -> modal sheet -> `Close` | Pass — displays Apache 2.0 & OFL 1.1 notices cleanly |
| 36 | `36_settings_dev_reset_free.png` | `Developer & Preview Options` -> `Free Tier` reset | Pass — resets badge back to `FREE PLAN` cleanly |

---

## 4. 13-Language Visual & RTL Verification (`26/26` Screenshots Inspected)

Each locale was applied on API 33 KVM via `adb shell cmd locale set-app-locales io.appfactory.keepbill --locales <locale>`, relaunched cleanly, checked for zero `FATAL EXCEPTION` in `adb logcat`, and visually inspected across Vault Home (`*_01_home.png`) and Settings (`*_02_settings.png`):

| Locale | Screenshots | Script / Layout / Overflow / Untranslated Check |
|---|---|---|
| `ar` (Arabic RTL) | `ar_01_home.png`, `ar_02_settings.png` | Pass — full RTL mirroring (nav bar order reversed right-to-left, FAB anchored bottom-start, switches & progress cards mirrored), crisp Arabic script, zero English leaks |
| `de` (German) | `de_01_home.png`, `de_02_settings.png` | Pass — long strings (`Lokales Profil & Schnappschüsse`, `Tresor-Obsidian`, `Fälle & Steuer`) wrap cleanly without clipping |
| `en` (English) | `en_01_home.png`, `en_02_settings.png` | Pass — reference archival layout, typography & spacing |
| `es` (Spanish) | `es_01_home.png`, `es_02_settings.png` | Pass — `Bóveda`, `Capturar`, `Reclamos e IR`, `Ajustes` all single-line; cards & chips clean |
| `fr` (French) | `fr_01_home.png`, `fr_02_settings.png` | Pass — `Coffre`, `Capturer`, `SAV & impôts`, `Paramètres` crisp; zero English leftovers |
| `hi` (Hindi) | `hi_01_home.png`, `hi_02_settings.png` | Pass — Devanagari glyphs (`कीपबिल`, `वॉल्ट सेटिंग्स`) cleanly spaced & legible |
| `id` (Indonesian) | `id_01_home.png`, `id_02_settings.png` | Pass — `Brankas`, `Potret`, `Klaim & Pajak`, `Pengaturan` clean & unwrapped |
| `it` (Italian) | `it_01_home.png`, `it_02_settings.png` | Pass — `Archivio`, `Scatta`, `Casi e tasse`, `Impostazioni` clean; badges wrap properly |
| `ja` (Japanese) | `ja_01_home.png`, `ja_02_settings.png` | Pass — `FlowRow` theme chips (`システム`, `アーカイブストーン`, `ボルトオブシディアン`) & 2-line title fix prevent all clipping |
| `ko` (Korean) | `ko_01_home.png`, `ko_02_settings.png` | Pass — Hangul typography (`킵빌`, `보관함 설정`) crisp with balanced padding |
| `pt-BR` (Portuguese Brazil) | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | Pass — `Cofre`, `Capturar`, `Garantias e IR`, `Ajustes` clean; zero overflow |
| `tr` (Turkish) | `tr_01_home.png`, `tr_02_settings.png` | Pass — `Kasa`, `Çek`, `Talep ve Vergi`, `Ayarlar` & diacritics (`ÜCRETSİZ`, `ÇEVRİMDIŞI`) clean |
| `zh-CN` (Simplified Chinese) | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | Pass — `存票宝` / `保险库设置` crisp with zero truncation |

---

## 5. Final Sign-Off

KeepBill Vault passed all static analysis, unit/Robolectric tests, FOSS binary purity verification, full 36-screenshot functional Maestro flows, and 13-language visual/RTL inspection on CI run `47524334925`. Temporary downloaded `.qa-artifacts/` were removed before final report commit and PR merge.

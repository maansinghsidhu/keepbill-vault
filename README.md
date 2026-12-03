# KeepBill: Receipt & Warranty Vault

![KeepBill: Receipt & Warranty Vault Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="keepbill-vault screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="keepbill-vault screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="keepbill-vault screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="keepbill-vault screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Offline receipt, warranty & serial vault with 1-tap claim PDFs — zero ads, zero item caps, zero login wall.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Product Page](https://img.shields.io/badge/Website-Northfield%20Software-0F4C5C?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/keepbill-vault.html)
[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](LICENSE)

Explore the [KeepBill App Page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/keepbill-vault.html) or download signed FOSS APKs directly from [GitHub Releases](https://github.com/maansinghsidhu/keepbill-vault/releases).

KeepBill is a native Kotlin + Jetpack Compose Android app engineered around an **Archival Ledger & Thermal Cardstock** design identity (`io.appfactory.keepbill`). It launches directly into your private local vault so you can capture receipts, restore faded thermal ink, track return windows and warranty expirations, and generate insurer-ready Claim Packet PDFs completely offline.

---

## Key Capabilities: Free vs. On-Device Pro

KeepBill stores **unlimited items** in the free tier and includes an optional Pro feature preview in **Settings** so every capability can be evaluated without paywalls.

| Capability | Free Tier | On-Device Pro Tier |
| :--- | :--- | :--- |
| **Receipt, Warranty & Serial Storage** | Unlimited items, completely offline | Unlimited items, completely offline |
| **CameraX Capture & Thermal-Ink Enhancer** | Included (restores faded thermal paper) | Included |
| **Return & Warranty Expiry Alerts** | 30-day & 7-day offline WorkManager alerts | 30-day & 7-day offline WorkManager alerts |
| **1-Tap Claim Packet PDF Generator** | Bundles receipt + product photo + serial block | Included |
| **Vault Search** | Instant Room **FTS5** keyword search | **On-Device Semantic Search** (intent & match reasons) |
| **Structured Vision & Multi-Item Splitting** | Manual & local text extraction | Auto-parses receipts/serial plates + **1-tap multi-item split** |
| **Bulk Capture & Tax Exports** | Portable **ZIP**, **CSV**, and **JSON** backups | **Batch Shoebox Scanner** + **Year-End Deductible Tax Bundle (CSV/PDF)** |

---

## Privacy Guarantee & Flavor Isolation

KeepBill enforces strict compile-time separation between its `foss` and `play` product flavors:

| Guarantee | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet / Network Access** | Zero `INTERNET` permission required; 100% offline | Optional user-initiated Tenant Auth & Named Firestore backup sync |
| **Analytics, Ads & Trackers** | Zero ads, zero analytics, zero telemetry | Zero ads, zero third-party ad SDKs |
| **Proprietary Binaries / GMS** | Zero Play Services, zero Firebase, zero ML Kit | Google Credential Manager, Firebase Auth/Sync & ML Kit Vision strictly isolated under `src/play/` |
| **Account & Data Control** | Local-only export/import; zero accounts | Play-compliant in-app account deletion & data export |

---

## Native Android Superpowers

- **Jetpack Glance Home-Screen Widget (`KeepBillWidget`)**: *Return & Warranty Radar* displays active return windows, warranties expiring within 30 days, protected asset totals, and 1-tap `Quick Snap` / `Open Radar` actions.
- **Static App Shortcuts (`shortcuts.xml`)**: Long-press the launcher icon for `Quick Snap Receipt`, `Add Serial Plate`, or `Expiring Radar`.
- **Android Share Target (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Share PDF invoices or receipt photos (`image/*`, `application/pdf`) directly from email or gallery apps into KeepBill's capture and parser workbench.
- **Offline WorkManager Notification Engine (`WarrantyAlertWorker`)**: Periodic local checks fire 30-day and 7-day return/warranty notifications with zero background network calls.

---

## Build from Source

Requires **JDK 17** and **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Build 100% open-source FOSS debug APK (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Run local JVM & Robolectric/Compose unit tests for FOSS
./gradlew testFossDebugUnitTest

# Build Google Play flavor debug APK (auto-falls back to Local Preview if google-services.json is absent)
./gradlew assemblePlayDebug
```

To run the full static analysis and test gate:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## License

KeepBill is licensed under the [Apache License, Version 2.0](LICENSE).
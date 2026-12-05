# KeepBill: Receipt & Warranty Vault — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.keepbillvault` (Google Play) · `io.appfactory.keepbill` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Local On-Device Storage First
Camera capture, thermal-ink image restoration, receipt OCR, barcode/serial parsing, PDF Claim Packet generation, and semantic vault search run **100% on your device**. Your receipts, warranty dates, serial numbers, and proof photos never leave your phone unless you explicitly export or sync them.

## 2. Zero Ads & Zero Trackers
KeepBill contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Saved receipts, proof photos, and portable backups stay exclusively in local device storage.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, your vault snapshot is synced only when you trigger **Sync Now** to your isolated KeepBill cloud workspace (`keepbill-vault` Firestore database). You can log out with one tap or permanently delete your cloud account and all synced cloud vault data anytime from **Settings -> Account & Cloud Sync -> Delete Account**.

## 5. Data Portability & Control
You retain full ownership of your archive at all times:
- Export complete portable **ZIP** archives (JSON + CSV + photos), **CSV** registers, **JSON** backups, and **Tax Bundle CSV/PDF** reports directly from **Claims & Tax**.
- Clear temporary export share cache anytime from **Settings**.
- Restore or merge backups anytime without vendor lock-in.

## 6. Personal Record-Keeping Notice
KeepBill helps organize store receipts, return deadlines, warranty expirations, and claim packets. Always retain original purchase proof when required and verify merchant return or manufacturer warranty terms directly with the seller or manufacturer.

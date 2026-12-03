# KeepBill: Brankas Struk & Garansi

**Brankas struk, garansi & nomor seri offline dengan PDF klaim 1-ketuk — tanpa iklan, tanpa batas item, tanpa login wajib.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill adalah aplikasi Android asli berbasis Kotlin + Jetpack Compose dengan identitas visual **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). Aplikasi ini langsung membuka brankas lokal pribadi Anda untuk memotret struk, memulihkan tinta termal yang pudar, melacak batas retur dan masa garansi, serta membuat Paket Klaim PDF sepenuhnya secara offline.

---

## Kemampuan Utama: Gratis vs. Pro di Perangkat

KeepBill menyimpan **item tak terbatas** di paket gratis dan menyediakan pratinjau fitur Pro opsional di **Pengaturan** sehingga setiap kemampuan dapat diuji tanpa paywall.

| Kemampuan | Paket Gratis | Paket Pro di Perangkat |
| :--- | :--- | :--- |
| **Penyimpanan Struk, Garansi & Seri** | Item tak terbatas, 100% offline | Item tak terbatas, 100% offline |
| **Tangkap CameraX & Penguat Tinta Termal** | Termasuk (memulihkan kertas termal pudar) | Termasuk |
| **Peringatan Retur & Kedaluwarsa Garansi** | Peringatan WorkManager offline 30h & 7h | Peringatan WorkManager offline 30h & 7h |
| **Generator PDF Paket Klaim 1-Ketuk** | Gabungkan struk + foto produk + blok seri | Termasuk |
| **Pencarian Brankas** | Pencarian kata kunci instan Room **FTS5** | **Pencarian Semantik Lokal** (maksud & alasan) |
| **Visi Terstruktur & Pemecah Multi-Item** | Ekstraksi teks lokal & manual | Auto-urai struk/pelat seri + **pecah 1-ketuk** |
| **Pemindaian Massal & Ekspor Pajak** | Cadangan portabel **ZIP**, **CSV**, dan **JSON** | **Pemindai Batch** + **Bundel Pajak Tahunan (CSV/PDF)** |

---

## Jaminan Privasi & Isolasi Flavor

KeepBill menerapkan pemisahan waktu kompilasi yang ketat antara flavor `foss` dan `play`:

| Jaminan | Flavor `foss` (F-Droid / IzzyOnDroid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Akses Internet / Jaringan** | Nol izin `INTERNET`; 100% offline | Auth opsional & sinkronisasi Firestore khusus |
| **Iklan, Analitik & Pelacak** | Nol iklan, nol analitik, nol telemetri | Nol iklan, nol SDK iklan pihak ketiga |
| **Biner Propietari / GMS** | Nol Play Services, nol Firebase, nol ML Kit | Credential Manager, Firebase & ML Kit di bawah `src/play/` |
| **Kontrol Akun & Data** | Ekspor/impor lokal saja; tanpa akun | Penghapusan akun & ekspor data dalam aplikasi |

---

## Fitur Bawaan Android

- **Widget Layar Utama Jetpack Glance (`KeepBillWidget`)**: *Radar Retur & Garansi* menampilkan retur aktif, garansi berakhir dalam 30 hari, total nilai terlindungi, dan aksi cepat.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Tekan lama ikon aplikasi untuk Tangkap Cepat, Tambah Pelat Seri, atau Radar Kedaluwarsa.
- **Target Berbagi Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Bagikan faktur PDF atau foto langsung ke KeepBill.
- **Mesin Notifikasi Offline (`WarrantyAlertWorker`)**: Pemeriksaan lokal berkala 30 hari dan 7 hari tanpa panggilan jaringan.

---

## Bangun dari Kode Sumber

Memerlukan **JDK 17** dan **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lisensi

KeepBill dilisensikan di bawah [Apache License, Version 2.0](../../LICENSE).

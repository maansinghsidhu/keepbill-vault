# KeepBill: Beleg- und Garantietresor

**Offline-Tresor für Belege, Garantien & Seriennummern mit 1-Tipp Schadens-PDF — keine Werbung, keine Objektlimits, kein Login-Zwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill ist eine native Kotlin + Jetpack Compose Android-App mit der Design-Identität **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). Sie startet direkt in Ihren privaten lokalen Tresor, um Belege zu erfassen, verblasste Thermotinte zu verstärken, Rückgabe- und Garantiefristen zu verfolgen und versicherungsreife Schadens-PDFs komplett offline zu erstellen.

---

## Kernfunktionen: Free vs. On-Device Pro

KeepBill speichert **unbegrenzt Einträge** kostenlos und enthält eine optionale Pro-Vorschau in den **Einstellungen**, sodass jede Funktion ohne Paywall getestet werden kann.

| Funktion | Free-Stufe | On-Device-Pro-Stufe |
| :--- | :--- | :--- |
| **Beleg-, Garantie- & Seriennummern-Speicher** | Unbegrenzt, komplett offline | Unbegrenzt, komplett offline |
| **CameraX-Aufnahme & Thermotinten-Verstärker** | Enthalten (stellt verblasstes Thermopapier her) | Enthalten |
| **Rückgabe- & Garantieablauf-Warnungen** | 30-Tage- & 7-Tage-Offline-WorkManager-Warnungen | 30-Tage- & 7-Tage-Offline-WorkManager-Warnungen |
| **1-Tipp Schadensmappe als PDF** | Bündelt Beleg + Produktfoto + Seriennummer | Enthalten |
| **Tresor-Suche** | Sofortige Room-**FTS5**-Volltextsuche | **Semantische On-Device-Suche** (Intention & Gründe) |
| **Strukturierte Vision & Mehrfach-Aufteilung** | Manuell & lokale Textextraktion | Auto-Analyse von Belegen/Typenschildern + **1-Tipp-Teilung** |
| **Stapelerfassung & Steuerexport** | Portable **ZIP**-, **CSV**- & **JSON**-Backups | **Stapel-Scanner** + **Steuerpaket (CSV/PDF)** |

---

## Datenschutzgarantie & Flavor-Trennung

KeepBill erzwingt eine strikte Trennung zur Compile-Zeit zwischen `foss` und `play`:

| Garantie | `foss`-Flavor (F-Droid / IzzyOnDroid / GitHub) | `play`-Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet- / Netzwerkzugriff** | Keine `INTERNET`-Berechtigung; 100 % offline | Optionales Tenant-Auth & benanntes Firestore-Backup |
| **Werbung, Analytics & Tracker** | Keine Werbung, keine Analytics, keine Telemetrie | Keine Werbung, keine Werbe-SDKs Dritter |
| **Proprietäre Binaries / GMS** | Keine Play Services, kein Firebase, kein ML Kit | Credential Manager, Firebase & ML Kit strikt unter `src/play/` |
| **Konto- & Datenkontrolle** | Nur lokaler Export/Import; keine Konten | Play-konforme Kontolöschung & Datenexport in der App |

---

## Native Android-Superkräfte

- **Jetpack-Glance-Startbildschirm-Widget (`KeepBillWidget`)**: *Rückgabe- & Garantie-Radar* zeigt aktive Fristen, innerhalb von 30 Tagen ablaufende Garantien, geschützte Werte und Schnellaktionen.
- **Statische App-Shortcuts (`shortcuts.xml`)**: Langes Drücken des App-Icons für Schnellerfassung, Typenschild oder Radar.
- **Android Share Target (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Teilen Sie PDF-Rechnungen oder Fotos direkt an KeepBill.
- **Offline-WorkManager-Engine (`WarrantyAlertWorker`)**: Periodische lokale Prüfungen für 30- und 7-Tage-Hinweise ohne Netzwerkaufrufe.

---

## Aus dem Quellcode bauen

Erfordert **JDK 17** und **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lizenz

KeepBill steht unter der [Apache License, Version 2.0](../../LICENSE).

# KeepBill: Archivio Scontrini e Garanzie

**Archivio offline di scontrini, garanzie e numeri di serie con PDF di reclamo in 1 tocco — zero pubblicità, zero limiti di articoli, zero login obbligatorio.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill è un'app Android nativa in Kotlin + Jetpack Compose progettata attorno all'identità visiva **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). Si apre direttamente nel tuo archivio locale privato per acquisire scontrini, ripristinare l'inchiostro termico sbiadito, monitorare scadenze di reso e garanzia e generare fascicoli di reclamo PDF interamente offline.

---

## Funzionalità principali: Free vs. Pro su dispositivo

KeepBill salva **elementi illimitati** nel piano gratuito e include un'anteprima Pro facoltativa in **Impostazioni** per provare ogni funzione senza paywall.

| Funzionalità | Piano Gratuito | Piano Pro su Dispositivo |
| :--- | :--- | :--- |
| **Archivio scontrini, garanzie e seriali** | Elementi illimitati, 100% offline | Elementi illimitati, 100% offline |
| **Acquisizione CameraX & Inchiostro Termico** | Incluso (ripristina carta termica sbiadita) | Incluso |
| **Avvisi di reso e scadenza garanzia** | Avvisi offline WorkManager a 30 e 7 giorni | Avvisi offline WorkManager a 30 e 7 giorni |
| **Generatore PDF Fascicolo di Reclamo** | Scontrino + foto prodotto + blocco seriale in 1 tocco | Incluso |
| **Ricerca nell'archivio** | Ricerca istantanea Room **FTS5** | **Ricerca semantica locale** (intento e motivi) |
| **Visione strutturata & divisione multi-articolo** | Inserimento manuale ed estrazione locale | Analisi auto scontrini/targhette + **divisione 1 tocco** |
| **Acquisizione in lotti & export fiscale** | Backup portatili **ZIP**, **CSV** e **JSON** | **Scanner in lotti** + **Pacchetto fiscale (CSV/PDF)** |

---

## Garanzia di privacy e isolamento delle varianti

KeepBill applica una separazione rigorosa in fase di compilazione tra `foss` e `play`:

| Garanzia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accesso Internet / Rete** | Zero permessi `INTERNET`; 100% offline | Auth opzionale & sync su Firestore dedicato |
| **Pubblicità, analytics e tracker** | Zero pubblicità, zero analytics, zero telemetria | Zero pubblicità, zero SDK pubblicitari terzi |
| **Binari proprietari / GMS** | Zero Play Services, zero Firebase, zero ML Kit | Credential Manager, Firebase & ML Kit sotto `src/play/` |
| **Controllo account e dati** | Solo esportazione/importazione locale; zero account | Eliminazione account in-app ed export dei dati |

---

## Superpoteri nativi Android

- **Widget schermata Home Jetpack Glance (`KeepBillWidget`)**: *Radar Resi e Garanzie* mostra finestre attive, garanzie in scadenza entro 30 giorni, totale protetto e azioni rapide.
- **Scorciatoie app statiche (`shortcuts.xml`)**: Tieni premuta l'icona per scatto rapido, aggiunta targhetta seriale o radar scadenze.
- **Destinazione condivisione (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Condividi fatture PDF o foto direttamente in KeepBill.
- **Motore offline notifiche (`WarrantyAlertWorker`)**: Controlli periodici locali a 30 e 7 giorni senza chiamate di rete.

---

## Compilazione dal sorgente

Richiede **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licenza

KeepBill è distribuito sotto [Licenza Apache, Versione 2.0](../../LICENSE).

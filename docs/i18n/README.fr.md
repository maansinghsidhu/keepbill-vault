# KeepBill : Coffre de Reçus et Garanties

**Coffre hors ligne de reçus, garanties et numéros de série avec PDF de réclamation en 1 touche — zéro publicité, zéro plafond, zéro connexion obligatoire.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill est une application Android native Kotlin + Jetpack Compose conçue autour d'une identité visuelle **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). Elle s'ouvre directement sur votre coffre privé local pour capturer des reçus, raviver l'encre thermique délavée, suivre retours et garanties et générer des dossiers de réclamation PDF entièrement hors ligne.

---

## Fonctionnalités clés : Gratuit vs Pro sur l'appareil

KeepBill stocke un **nombre illimité d'articles** gratuitement et propose un aperçu Pro facultatif dans **Paramètres** pour évaluer chaque fonction sans barrière de paiement.

| Fonctionnalité | Niveau Gratuit | Niveau Pro sur l'Appareil |
| :--- | :--- | :--- |
| **Stockage reçus, garanties & séries** | Illimité, 100 % hors ligne | Illimité, 100 % hors ligne |
| **Capture CameraX & Encre Thermique** | Inclus (restaure le papier thermique effacé) | Inclus |
| **Alertes retour & expiration de garantie** | Alertes locales WorkManager à 30 j et 7 j | Alertes locales WorkManager à 30 j et 7 j |
| **Générateur PDF Dossier de Réclamation** | Reçu + photo produit + bloc série en 1 touche | Inclus |
| **Recherche dans le coffre** | Recherche instantanée Room **FTS5** | **Recherche sémantique locale** (intentions & motifs) |
| **Vision structurée & découpage multi-articles** | Saisie manuelle et texte local | Auto-analyse reçus/plaques + **découpage 1 touche** |
| **Capture par lot & export fiscal** | Sauvegardes portables **ZIP**, **CSV**, **JSON** | **Scanner par lot** + **Dossier fiscal annuel (CSV/PDF)** |

---

## Garantie de confidentialité & isolation des variantes

KeepBill impose une séparation stricte à la compilation entre les variantes `foss` et `play` :

| Garantie | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accès Internet / Réseau** | Zéro permission `INTERNET` ; 100 % hors ligne | Connexion optionnelle et sync Firestore nommé |
| **Publicités, analytique & traceurs** | Zéro pub, zéro analytique, zéro télémétrie | Zéro pub, zéro SDK publicitaire tiers |
| **Binaires propriétaires / GMS** | Zéro Play Services, zéro Firebase, zéro ML Kit | Credential Manager, Firebase Auth/Sync & ML Kit sous `src/play/` |
| **Contrôle du compte & des données** | Export/import uniquement local ; zéro compte | Suppression de compte dans l'app et export des données |

---

## Superpouvoirs natifs Android

- **Widget Jetpack Glance (`KeepBillWidget`)** : *Radar Retours & Garanties* affiche retours actifs, garanties expirant sous 30 jours, total protégé et actions rapides.
- **Raccourcis statiques (`shortcuts.xml`)** : Appui long sur l'icône pour capture rapide, plaque de série ou radar.
- **Cible de partage (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)** : Partagez factures PDF ou photos directement vers KeepBill.
- **Moteur local de notifications (`WarrantyAlertWorker`)** : Vérifications locales à 30 j et 7 j sans aucun appel réseau.

---

## Compiler depuis les sources

Nécessite **JDK 17** et **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licence

KeepBill est sous licence [Apache License, Version 2.0](../../LICENSE).

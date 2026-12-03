# キープビル (KeepBill): レシート・保証書金庫

**1タップ請求用PDF付き・完全オフラインのレシート・保証書・シリアル番号金庫 — 広告ゼロ、件数上限ゼロ、ログイン不要。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill（キープビル）は、**Archival Ledger & Thermal Cardstock（保存台帳と感熱紙カード）**のデザイン理念に基づいて構築されたネイティブ Kotlin + Jetpack Compose Androidアプリです（`io.appfactory.keepbill`）。起動直後からあなた専用のローカル金庫が開き、レシート撮影、薄れた感熱インクの補正、返品・保証期限の追跡、保険請求用PDFの作成まで完全にオフラインで完結します。

---

## 主な機能：無料版 vs オンデバイスPro版

KeepBill は無料版で**件数無制限**の保存に対応しており、**設定**画面の任意切り替えにより課金壁なしで Pro 機能も試用できます。

| 機能 | 無料ティア | オンデバイス Pro ティア |
| :--- | :--- | :--- |
| **レシート・保証書・シリアル番号の保存** | 件数無制限・完全オフライン | 件数無制限・完全オフライン |
| **CameraX撮影＆感熱インク強調** | 搭載（薄れた感熱紙を鮮明化） | 搭載 |
| **返品・保証期限通知** | 30日前＆7日前ローカルWorkManager通知 | 30日前＆7日前ローカルWorkManager通知 |
| **1タップ請求パックPDF作成** | レシート＋製品写真＋シリアル欄を統合 | 搭載 |
| **金庫検索** | 高速 Room **FTS5** キーワード検索 | **端末内セマンティック検索**（意図＆理由表示） |
| **構造化ビジョン＆複数品目分割** | 手動入力＋ローカル文字抽出 | レシート/銘板自動解析＋**1タップ品目分割** |
| **一括スキャン＆確定申告用出力** | ポータブル **ZIP** / **CSV** / **JSON** | **連続スキャナー**＋**年間税務バンドル(CSV/PDF)** |

---

## プライバシー保証とビルド分離

KeepBill は `foss` と `play` フレーバーをコンパイル時に厳格に分離しています：

| 保証項目 | `foss` フレーバー (F-Droid / IzzyOnDroid / GitHub) | `play` フレーバー (Google Play) |
| :--- | :--- | :--- |
| **インターネット接続** | `INTERNET` 権限ゼロ・完全オフライン | 任意のアカウント認証＆専用Firestore同期 |
| **広告・解析・追跡** | 広告ゼロ・解析ゼロ・テレメトリゼロ | 広告ゼロ・第三者広告SDKゼロ |
| **独自バイナリ / GMS** | Play開発者サービス・Firebase・ML Kit ゼロ | `src/play/` 配下に厳格隔離 |
| **アカウント＆データ管理** | ローカル書出/読込のみ・アカウント不要 | アプリ内アカウント完全削除＆データ書出 |

---

## Android ネイティブ機能

- **Jetpack Glance ホームウィジェット (`KeepBillWidget`)**: 有効な返品期間、30日以内の保証期限、保護総額、1タップ撮影を表示。
- **アプリショートカット (`shortcuts.xml`)**: アイコン長押しでクイック撮影・シリアル銘板追加・期限レーダーを起動。
- **共有ターゲット (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: メールやギャラリーから PDF 請求書や画像を直接 KeepBill へ共有。
- **ローカル通知エンジン (`WarrantyAlertWorker`)**: 通信ゼロで30日前・7日前の通知を定期チェック。

---

## ソースからのビルド

**JDK 17** および **Android SDK Platform 35**（`minSdk = 26`, `targetSdk = 35`）が必要です。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## ライセンス

KeepBill は [Apache License, Version 2.0](../../LICENSE) のもとで公開されています。

# キープビル (KeepBill) — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.keepbill`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内ローカル保存優先
カメラ撮影、感熱インク復元、レシートOCR、バーコード/シリアル解析、PDF請求パック生成、セマンティック検索はすべて **100% お使いの端末内で実行** されます。明示的に書き出しや同期を行わない限り、レシート、保証期限、シリアル番号、証拠写真が端末外へ送信されることはありません。

## 2. 広告ゼロ・トラッカーゼロ
KeepBill には **広告SDK**、**行動解析ツール**、**サードパーティ製トラッキングライブラリ** が一切含まれていません。

## 3. オープンソースのオフラインモード（`foss` フレーバー）
オープンソース版の `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releases 配布）では **`INTERNET` 権限を一切宣言していません**。保存データとバックアップは端末内ストレージのみに留まります。

## 4. 任意のクラウド同期（`play` フレーバー）
サインインは完全に任意です。Google Play 版で Google またはメールでサインインした場合でも、金庫のスナップショットはユーザーが **今すぐ同期** を実行したときのみ、分離された専用 Firestore ワークスペース（`keepbill-vault`）へ送信されます。ワンタップでログアウトでき、**設定 -> アカウントとクラウド同期 -> アカウント削除** からクラウド上のアカウントとデータをいつでも完全削除できます。

## 5. データの可搬性と管理
アーカイブの所有権は常にユーザーにあります：
- **請求と税務** 画面から完全な **ZIP**（JSON + CSV + 写真）、**CSV** 台帳、**JSON** バックアップ、**税務バンドル CSV/PDF** をいつでも書き出せます。
- 一時共有キャッシュは **設定** からいつでも消去できます。
- ロックインなしでバックアップの復元・統合が可能です。

## 6. 個人記録に関するご注意
KeepBill は購入レシート、返品期限、保証期限、請求資料の整理を支援するツールです。必要に応じて購入証明の原本も保管し、返品・保証条件は必ず販売店またはメーカーへ直接ご確認ください。

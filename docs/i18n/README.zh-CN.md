# 存票宝 (KeepBill)：小票与保修凭证保险库

**离线购物小票、保修与序列号保险库，支持一键导出理赔 PDF —— 零广告、无数量上限、免强制登录。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

存票宝（KeepBill）是一款基于 **Archival Ledger & Thermal Cardstock（档案账本与热敏纸卡片）** 设计理念打造的原生 Kotlin + Jetpack Compose Android 应用（`io.appfactory.keepbill`）。应用启动即进入您的私密本地保险库，离线完成小票拍摄、褪色热敏字迹修复、退货与保修期追踪以及理赔 PDF 材料包生成。

---

## 核心能力：免费版 vs 端侧 Pro 版

KeepBill 免费版支持保存**无限数量条目**，并在**设置**中提供可选的 Pro 功能预览开关，无需付费墙即可体验全部能力。

| 能力 | 免费版 | 端侧 Pro 版 |
| :--- | :--- | :--- |
| **小票、保修与序列号存储** | 无限条目，100% 离线 | 无限条目，100% 离线 |
| **CameraX 拍摄与热敏字迹增强** | 包含（修复褪色热敏纸） | 包含 |
| **退货与保修到期提醒** | 提前 30 天与 7 天离线 WorkManager 提醒 | 提前 30 天与 7 天离线 WorkManager 提醒 |
| **一键生成理赔材料包 PDF** | 整合小票 + 实物照片 + 序列号信息块 | 包含 |
| **保险库检索** | 毫秒级 Room **FTS5** 关键词搜索 | **端侧语义搜索**（理解意图并展示匹配原因） |
| **结构化视觉与多品项拆分** | 手动录入与本地文本提取 | 自动解析小票/铭牌 + **一键多商品拆分** |
| **批量录入与税务导出** | 便携 **ZIP**、**CSV** 与 **JSON** 备份 | **批量鞋盒扫描仪** + **年度税务台账 (CSV/PDF)** |

---

## 隐私保障与风味隔离

KeepBill 在编译期严格隔离 `foss` 与 `play` 产品风味：

| 保障项 | `foss` 风味 (F-Droid / IzzyOnDroid / GitHub) | `play` 风味 (Google Play) |
| :--- | :--- | :--- |
| **网络 / 互联网访问** | 零 `INTERNET` 权限；100% 离线 | 可选账户登录与指定 Firestore 云备份 |
| **广告、分析与追踪** | 零广告、零分析、零遥测 | 零广告、零第三方广告 SDK |
| **专有库 / GMS** | 零 Play 服务、零 Firebase、零 ML Kit | 仅在 `src/play/` 下集成 Credential Manager / Firebase / ML Kit |
| **账户与数据控制** | 仅本地导入导出；无账号系统 | 应用内永久注销账号并清除云端数据 |

---

## 原生 Android 超级特性

- **Jetpack Glance 桌面微件 (`KeepBillWidget`)**：*退货与保修雷达*显示活跃退货窗口、30 天内到期保修、受保护资产总额及快捷操作。
- **静态应用快捷方式 (`shortcuts.xml`)**：长按图标直达快速拍小票、添加序列号铭牌或到期雷达。
- **系统分享目标 (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**：从邮件或相册直接把 PDF 发票与照片分享进 KeepBill。
- **离线通知引擎 (`WarrantyAlertWorker`)**：零网络请求定期本地检查并发送 30 天 / 7 天提醒。

---

## 从源码构建

需要 **JDK 17** 与 **Android SDK Platform 35**（`minSdk = 26`, `targetSdk = 35`）。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## 开源许可

KeepBill 采用 [Apache License, Version 2.0](../../LICENSE) 开源协议。

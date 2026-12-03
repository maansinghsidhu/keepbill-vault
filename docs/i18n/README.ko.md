# 킵빌 (KeepBill): 영수증 및 보증서 보관함

**원터치 청구 PDF 생성을 지원하는 오프라인 영수증·보증서·일련번호 보관함 — 광고 없음, 저장 개수 제한 없음, 강제 로그인 없음.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

킵빌(KeepBill)은 **Archival Ledger & Thermal Cardstock(보존용 장부와 감열지 카드)** 디자인 정체성을 바탕으로 구축된 네이티브 Kotlin + Jetpack Compose 안드로이드 앱입니다(`io.appfactory.keepbill`). 실행 즉시 개인 로컬 보관함으로 열려 영수증 촬영, 흐려진 감열 잉크 복원, 반품·보증 기간 추적 및 청구용 PDF 패키지 생성을 완전 오프라인으로 처리합니다.

---

## 주요 기능: 무료 vs. 온디바이스 Pro

KeepBill은 무료 티어에서 **무제한 항목** 저장을 지원하며 **설정**에서 결제 장벽 없이 Pro 기능 미리보기를 전환해 테스트할 수 있습니다.

| 기능 | 무료 티어 | 온디바이스 Pro 티어 |
| :--- | :--- | :--- |
| **영수증·보증서·일련번호 저장** | 무제한 항목, 100% 오프라인 | 무제한 항목, 100% 오프라인 |
| **CameraX 촬영 및 감열 잉크 보정** | 포함 (흐릿한 감열지 복원) | 포함 |
| **반품 및 보증 만료 알림** | 30일·7일 전 오프라인 WorkManager 알림 | 30일·7일 전 오프라인 WorkManager 알림 |
| **원터치 청구 패키지 PDF 생성** | 영수증 + 제품 사진 + 일련번호 블록 통합 | 포함 |
| **보관함 검색** | 즉시 Room **FTS5** 키워드 검색 | **온디바이스 시맨틱 검색** (의도 및 일치 이유) |
| **구조화 비전 및 다중 품목 분할** | 수동 및 로컬 텍스트 추출 | 영수증/명판 자동 분석 + **원터치 분할** |
| **일괄 스캔 및 세무 내보내기** | 휴대용 **ZIP**, **CSV**, **JSON** 백업 | **일괄 슈박스 스캐너** + **연간 세무 번들(CSV/PDF)** |

---

## 개인정보 보호 보장 및 플레이버 격리

KeepBill은 컴파일 시점에 `foss`와 `play` 빌드를 엄격하게 분리합니다:

| 보장 항목 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
| :--- | :--- | :--- |
| **인터넷 / 네트워크 접근** | `INTERNET` 권한 없음; 100% 오프라인 | 선택적 계정 인증 및 지정 Firestore 동기화 |
| **광고, 분석 및 추적기** | 광고 없음, 분석 없음, 텔레메트리 없음 | 광고 없음, 제3자 광고 SDK 없음 |
| **독점 바이너리 / GMS** | Play 서비스, Firebase, ML Kit 없음 | Credential Manager, Firebase & ML Kit는 `src/play/`에만 격리 |
| **계정 및 데이터 제어** | 로컬 전용 내보내기/가져오기; 계정 없음 | 앱 내 계정 삭제 및 데이터 내보내기 지원 |

---

## 안드로이드 네이티브 기능

- **Jetpack Glance 홈 화면 위젯 (`KeepBillWidget`)**: *반품 및 보증 레이더*가 활성 반품 기한, 30일 내 만료 보증, 보호 자산 총액 및 빠른 동작을 표시합니다.
- **정적 앱 바로가기 (`shortcuts.xml`)**: 아이콘을 길게 눌러 빠른 촬영, 일련번호 명판 추가, 만료 레이더로 이동합니다.
- **안드로이드 공유 대상 (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: PDF 송장이나 사진을 KeepBill로 직접 공유합니다.
- **오프라인 WorkManager 알림 엔진 (`WarrantyAlertWorker`)**: 네트워크 호출 없이 30일 및 7일 전 로컬 알림을 발송합니다.

---

## 소스에서 빌드하기

**JDK 17** 및 **Android SDK Platform 35**(`minSdk = 26`, `targetSdk = 35`)가 필요합니다.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## 라이선스

KeepBill은 [Apache License, Version 2.0](../../LICENSE)에 따라 배포됩니다.

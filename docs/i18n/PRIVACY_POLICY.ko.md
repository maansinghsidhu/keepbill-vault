# 킵빌 (KeepBill): 영수증 및 보증서 보관함 — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.keepbill`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 기기 내 로컬 저장소 우선
카메라 촬영, 감열 잉크 복원, 영수증 OCR, 바코드/일련번호 분석, PDF 청구 패키지 생성 및 시맨틱 검색은 **100% 기기 내부에서 실행**됩니다. 사용자가 직접 내보내거나 동기화하지 않는 한 영수증, 보증 날짜, 일련번호 및 증빙 사진은 휴대폰을 떠나지 않습니다.

## 2. 광고 없음 및 추적기 없음
KeepBill에는 **광고 SDK**, **행동 분석 도구**, **제3자 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
F-Droid, IzzyOnDroid 및 GitHub Releases로 배포되는 오픈소스 `foss` 빌드는 **`INTERNET` 권한을 선언하지 않습니다**. 저장된 영수증, 사진 및 백업은 로컬 기기 저장소에만 보관됩니다.

## 4. 선택적 클라우드 동기화 (`play` 플레이버)
로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 또는 이메일로 로그인하더라도 **지금 동기화**를 실행할 때만 격리된 KeepBill Firestore 작업 공간(`keepbill-vault`)으로 스냅샷이 전송됩니다. 언제든 원터치로 로그아웃하거나 **설정 -> 계정 및 클라우드 동기화 -> 계정 삭제**에서 클라우드 계정과 데이터를 영구 삭제할 수 있습니다.

## 5. 데이터 이동성 및 제어
사용자는 언제나 데이터에 대한 완전한 소유권을 유지합니다:
- **청구 및 세무**에서 전체 **ZIP** 아카이브(JSON + CSV + 사진), **CSV** 장부, **JSON** 백업 및 **세무 번들 CSV/PDF**를 직접 내보내세요.
- **설정**에서 임시 내보내기 공유 캐시를 언제든 삭제할 수 있습니다.
- 종속 없이 백업을 복원하거나 병합할 수 있습니다.

## 6. 개인 기록 보관 안내
KeepBill은 구매 영수증, 반품 마감, 보증 만료 및 청구 자료 정리를 돕습니다. 필요한 경우 원본 구매 증빙을 계속 보관하고 판매처 또는 제조사에 직접 조건을 확인하세요.

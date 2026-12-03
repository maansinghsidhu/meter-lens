# 미터렌즈 — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.meterlens`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 온디바이스 OCR 및 분석 우선
카메라 계량기 OCR(7세그먼트 LCD 및 회전 드럼 분류), 소비량 정규화, 요금 예측, 누수 이상 탐지, SHA-256 사진 무결성 해시, PDF 분쟁 보고서 생성은 **100% 사용자 기기 내에서 실행**됩니다. 계량기 사진이나 카메라 영상이 외부로 전송되지 않습니다.

## 2. 광고 없음 & 추적기 없음
미터렌즈에는 **광고 SDK**, **행동 분석 도구**, **제3자 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 버전)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 및 `ACCESS_NETWORK_STATE` 권한을 완전히 제거**합니다. 모든 계량기, 검침 내역, 요금제, 사진 증빙, CSV/JSON 내보내기는 로컬 기기 저장소에만 보관됩니다.

## 4. 선택적 클라우드 동기화 (`play` 버전)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 로그인을 선택한 경우에만 계량기, 검침 기록, 요금제 및 요약 통계만 격리된 클라우드 작업 공간(`/tenants/meter-lens/users/{uid}/...`)에 동기화됩니다. 원본 사진 증빙, 개인 연락처, 결제 권한 필드는 업로드되지 않습니다. **설정**에서 언제든 원탭으로 로그아웃할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
언제든 데이터에 대한 완전한 제어권을 갖습니다:
- **설정**에서 **ECAS CSV** 가져오기/내보내기 또는 전체 **JSON 백업** 스냅샷을 직접 생성할 수 있습니다.
- 개인 기록 보관을 위해 타임스탬프가 찍힌 **사진 증빙 PDF 분쟁 보고서**를 로컬로 내보낼 수 있습니다.
- 앱 내에서 언제든 개별 검침 기록, 계량기, 요금제를 삭제할 수 있습니다.

## 6. 정보 제공 목적 고지
미터렌즈는 개인 기록 및 정보 참고용으로만 소비 분석, 요금 추정, 누수/대기전력 알림을 제공하며, 공인 계량 검정이나 전문 배관·전기 점검을 대체하지 **않습니다**. 항상 실제 계량기 눈금과 공식 요금 청구서를 확인하세요.

# 미터렌즈

**카메라 OCR, SHA-256 사진 증빙, 누수 이상 탐지, 요금 예측 기능을 갖춘 완전 오프라인 전기·가스·수도·난방·태양광 계량기 추적기 — 광고 없음, 계정 불필요, FOSS 빌드 인터넷 권한 제로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

패키지 ID: `io.appfactory.meterlens` · 버전: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · 스택: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## 스위스 정밀 계기판 디자인 & 네이티브 Android 기능

미터렌즈는 **Swiss Precision Gauge & Architectural Utility Ledger**([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md))를 바탕으로 제도지 라이트 모드(`#F7F8FA`)와 변전소 그래파이트 다크 모드(`#10141A`), `1dp` 테크니컬 헤어라인, 고정폭 숫자 드럼(`tnum`)을 제공합니다.

| 기능 | 미터렌즈 구현 |
| :--- | :--- |
| **Glance 홈 화면 위젯** | `MeterLensGlanceWidget`이 **월 예상 요금**과 **일일 사용량**을 표시하며 원탭 **OCR 스캔**, **+ 검침** 실행 |
| **매월 1일 WorkManager 알림** | `MonthlyReminderWorker`가 사용자 지정 일시에 알림 및 인라인 빠른 작업 제공 |
| **정적 앱 바로가기** | `shortcuts.xml`을 통해 **OCR 스캔**, **검침 기록**, **요금 예측** 즉시 실행 |
| **직접 사진 공유 대상** | `MainActivity`가 `ACTION_SEND`(`image/*`)를 처리해 갤러리 사진을 바로 OCR로 전달 |
| **촉각 계기판 Canvas** | `RollingCounterDrum` 햅틱 드럼, `UtilityConsumptionChartCanvas` 정규화 차트, `OcrDigitCorrectionStrip` 원탭 교정 |
| **즉시 샘플 홈 실험실** | `SampleHomeGenerator`로 현실적인 4종 계량기 데이터를 오프라인에서 즉시 생성 |

---

## 무료 오프라인 코어 vs Pro 스튜디오 도구

| 기능 | 무료 코어 | Pro 스튜디오 |
| :--- | :---: | :---: |
| 무제한 계량기(전기·가스·수도·난방·태양광), 광고·계정 없음 | 지원 | 지원 |
| **SHA-256** 체크섬 포함 타임스탬프 **사진 증빙**(`PhotoProofStore`) | 지원 | 지원 |
| 정규화 일간/월간 차트 및 **단일·주야간 요금 예측** | 지원 | 지원 |
| **ECAS CSV** 가져오기 및 전체 **JSON / CSV** 로컬 백업 | 지원 | 지원 |
| **온디바이스 카메라 OCR**(7세그먼트 LCD·드럼, 손전등·눈부심 보정) | — | 지원 |
| **숨은 수도 누수 & 대기전력 이상 탐지 레이더**(`AnomalyDetectorEngine`) | — | 지원 |
| **다단계 누진 및 시간대별(TOU)** 요금 엔진 | — | 지원 |
| **타임스탬프 사진 증빙 PDF 분쟁 보고서** 내보내기(`DisputePdfExporter`) | — | 지원 |

---

## 듀얼 플레이버 격리 & 프라이버시 (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **`INTERNET`·`ACCESS_NETWORK_STATE` 권한 완전 제거**, GMS·Firebase·추적기 없음. 순수 Kotlin 오픈소스 OCR.
- **`play` (`app/src/play/`)**: 광고 없음. 선택적 Google 로그인 시에만 `/tenants/meter-lens/users/{uid}/...`에 요약 데이터 동기화(원본 사진·개인정보 제외).

---

## 빌드 및 라이선스

**JDK 17** 및 **Android SDK Platform 35** 필요. `apps/meter-lens/`에서 실행:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

라이선스: **Apache License, Version 2.0**([`LICENSE`](../../LICENSE)). 번들 폰트(SIL OFL 1.1): **Plus Jakarta Sans**, **JetBrains Mono**.

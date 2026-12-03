# メーターレンズ

**カメラOCR・SHA-256写真証明・漏水異常検知・請求額予測を備えた、完全オフラインの電気・ガス・水道・暖房・太陽光メーター管理アプリ — 広告ゼロ、アカウント不要、FOSS版はインターネット権限ゼロ。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

パッケージID: `io.appfactory.meterlens` · バージョン: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · スタック: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## スイス製精密計器デザイン & Androidネイティブ機能

メーターレンズは **Swiss Precision Gauge & Architectural Utility Ledger**（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）をコンセプトに、製図用紙ライトモード（`#F7F8FA`）と変電所グラファイトダークモード（`#10141A`）、`1dp`の極細ライン、等幅数字ドラム（`tnum`）で構成されています。

| 機能 | メーターレンズでの実装 |
| :--- | :--- |
| **Glanceホームウィジェット** | `MeterLensGlanceWidget` が**月間予測料金**と**日別消費率**を表示し、ワンタップで**OCRスキャン**・**+ 検針記録**へ遷移 |
| **毎月1日のWorkManager通知** | `MonthlyReminderWorker` が設定可能な日付に通知を送り、インラインでOCR/クイック記録を提供 |
| **静的アプリアイコンショートカット** | `shortcuts.xml` で**OCRスキャン**・**検針記録**・**料金予測**を直接起動 |
| **写真共有ターゲット** | `MainActivity` が `ACTION_SEND`（`image/*`）を受け取り、ギャラリー写真を直接OCRへ連携 |
| **タクタイル計器Canvas** | `RollingCounterDrum` によるドラム演出、`UtilityConsumptionChartCanvas` の正規化グラフ、`OcrDigitCorrectionStrip` の1タップ修正 |
| **サンプル宅ラボ** | `SampleHomeGenerator` が4つのリアルなメーター履歴を数秒で生成 |

---

## 無料オフラインコア vs Proスタジオツール

| 機能 | 無料コア | Proスタジオ |
| :--- | :---: | :---: |
| 無制限のメーター（電気・ガス・水道・暖房・太陽光）、広告・登録不要 | 対応 | 対応 |
| タイムスタンプ＆**SHA-256**チェックサム付き**証拠写真**（`PhotoProofStore`） | 対応 | 対応 |
| 正規化日別/月別グラフ＆**一律・昼夜別料金**予測 | 対応 | 対応 |
| **ECAS CSV**取込＆完全な**JSON / CSV**ローカルバックアップ | 対応 | 対応 |
| **端末内カメラOCR**（7セグLCD・回転ドラム、ライト制御・反射補正） | — | 対応 |
| **隠れた漏水・待機電力異常検知レーダー**（`AnomalyDetectorEngine`） | — | 対応 |
| **多段階・時間帯別（TOU）**料金計算エンジン | — | 対応 |
| **タイムスタンプ写真証明付きPDF異議レポート**出力（`DisputePdfExporter`） | — | 対応 |

---

## デュアルフレーバー分離とプライバシー（`foss` vs `play`）

- **`foss` (`app/src/foss/`)**: **`INTERNET`・`ACCESS_NETWORK_STATE`権限ゼロ**、GMS・Firebase・トラッカー一切なし。純Kotlinの100%オープンソースOCR。
- **`play` (`app/src/play/`)**: 広告ゼロ。任意のGoogleサインイン時のみ `/tenants/meter-lens/users/{uid}/...` へ最小限のメタデータを同期（写真原本や個人情報は送信しません）。

---

## ビルドとライセンス

**JDK 17** および **Android SDK Platform 35** が必要です。`apps/meter-lens/` にて：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

ライセンス: **Apache License, Version 2.0**（[`LICENSE`](../../LICENSE)）。同梱フォント（SIL OFL 1.1）：**Plus Jakarta Sans** / **JetBrains Mono**。

# MedidorLens

**Rastreador offline de medidores de energia elétrica, gás, água, aquecimento e energia solar com OCR por câmera, provas fotográficas SHA-256, detecção de vazamentos e previsão de faturas — zero anúncios, zero contas e zero permissão de internet em compilações FOSS.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

ID do pacote: `io.appfactory.meterlens` · Versão: `1.0.0` (`10000`) · SDK mín.: `26` · SDK alvo: `35` · Stack: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Design de Precisão Suíça e Recursos Nativos do Android

O MedidorLens segue a estética de **Medidor de Precisão Suíça e Livro Técnico** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)), com modo claro papel técnico (`#F7F8FA`) e modo escuro grafite (`#10141A`), linhas de `1dp`, tambores numéricos tabulares (`tnum`) e cores dedicadas por utilidade.

| Recurso | Implementação no MedidorLens |
| :--- | :--- |
| **Widget Glance na Tela Inicial** | `MeterLensGlanceWidget` exibe **Fatura Mensal Est.** e **Consumo Diário** com atalhos de 1 toque para **Escanear OCR** e **+ Registrar** |
| **Lembretes no 1º dia do mês** | `MonthlyReminderWorker` agenda notificações mensais configuráveis com botões rápidos |
| **Atalhos Estáticos do App** | `shortcuts.xml` oferece atalhos diretos para **Escanear OCR**, **Registrar leitura** e **Previsão** |
| **Alvo de Compartilhamento de Foto** | `MainActivity` trata `ACTION_SEND` (`image/*`) para encaminhar fotos da Galeria direto ao OCR |
| **Canvas de Instrumentos Táteis** | `RollingCounterDrum` anima tambores com resposta tátil; `UtilityConsumptionChartCanvas` traça consumo normalizado; `OcrDigitCorrectionStrip` corrige dígitos em 1 toque |
| **Casa de Exemplo Instantânea** | `SampleHomeGenerator` cria 4 medidores realistas para testar gráficos, previsões e OCR offline em segundos |

---

## Núcleo Gratuito Offline vs. Ferramentas Pro

| Recurso | Núcleo Gratuito | Pro Studio |
| :--- | :---: | :---: |
| Medidores ilimitados (Luz, Gás, Água, Aquecimento, Solar) sem anúncios ou contas | Sim | Sim |
| Fotos com carimbo de data/hora e checksum **SHA-256** (`PhotoProofStore`) | Sim | Sim |
| Gráficos diários/mensais normalizados e previsão **Fixa e Dupla (Dia/Noite)** | Sim | Sim |
| Importação **CSV ECAS** e backup completo **JSON / CSV** | Sim | Sim |
| **OCR de câmera no aparelho** para LCD 7 segmentos e tambores com lanterna e antireflexo | — | Sim |
| **Detector de vazamentos ocultos de água e cargas em standby** (`AnomalyDetectorEngine`) | — | Sim |
| Motor tarifário **multifaixa e horário TOU** | — | Sim |
| Exportador de **Relatório PDF de contestação com foto** (`DisputePdfExporter`) | — | Sim |

---

## Isolamento Dual-Flavor e Privacidade (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **Zero permissões `INTERNET` ou `ACCESS_NETWORK_STATE`**, zero GMS, zero Firebase, zero rastreadores. OCR 100% código aberto em Kotlin puro.
- **`play` (`app/src/play/`)**: Zero anúncios; login opcional com Google e sincronização isolada em `/tenants/meter-lens/users/{uid}/...` sem enviar fotos de prova ou dados pessoais.

---

## Compilação e Licença

Requer **JDK 17** e **Android SDK Platform 35**. Em `apps/meter-lens/`:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Licença **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Fontes incluídas localmente sob SIL OFL 1.1: **Plus Jakarta Sans** e **JetBrains Mono**.

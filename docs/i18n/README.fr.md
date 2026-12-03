# CompteurLens

**Suivi 100 % hors ligne des compteurs d’électricité, gaz, eau, chauffage et solaire avec OCR caméra, preuves photo SHA-256, détection de fuites et prévision de factures — zéro pub, zéro compte et zéro permission internet en version FOSS.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

ID du paquet : `io.appfactory.meterlens` · Version : `1.0.0` (`10000`) · SDK min : `26` · SDK cible : `35` · Stack : Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Design d’Horlogerie Suisse & Atouts Natifs Android

CompteurLens adopte une esthétique **Jauge de Précision Suisse & Registre Technique** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) avec thème clair papier technique (`#F7F8FA`), thème sombre graphite (`#10141A`), bordures de `1dp`, compteurs tabulaires (`tnum`) et couleurs dédiées par énergie.

| Capacité | Implémentation CompteurLens |
| :--- | :--- |
| **Widget d’accueil Glance** | `MeterLensGlanceWidget` affiche la **Facture mensuelle est.** et la **Conso quotidienne** avec accès direct **Scanner OCR** et **+ Relever** |
| **Rappels du 1er du mois** | `MonthlyReminderWorker` planifie des rappels mensuels personnalisables avec actions rapides |
| **Raccourcis d’application** | `shortcuts.xml` permet de lancer directement **Scanner OCR**, **Saisir relevé** ou **Prévision** |
| **Cible de partage photo** | `MainActivity` gère `ACTION_SEND` (`image/*`) pour envoyer une photo de compteur depuis la Galerie |
| **Instruments tactiles Canvas** | `RollingCounterDrum` anime les rouleaux ; `UtilityConsumptionChartCanvas` trace les débits journaliers ; `OcrDigitCorrectionStrip` corrige chaque chiffre en un geste |
| **Maison exemple instantanée** | `SampleHomeGenerator` génère 4 compteurs réalistes pour tester graphiques, prévisions et OCR hors ligne |

---

## Cœur Gratuit Hors Ligne vs Outils Pro

| Fonctionnalité | Cœur Gratuit | Studio Pro |
| :--- | :---: | :---: |
| Compteurs illimités (Électricité, Gaz, Eau, Chauffage, Solaire) sans pub ni compte | Oui | Oui |
| Preuves photo horodatées avec somme **SHA-256** (`PhotoProofStore`) | Oui | Oui |
| Graphiques normalisés et prévision **Tarif fixe & Heures Pleines/Creuses** | Oui | Oui |
| Import **CSV ECAS** et sauvegarde complète **JSON / CSV** | Oui | Oui |
| **OCR caméra local** pour LCD 7 segments et rouleaux avec torche et anti-reflets | — | Oui |
| **Détecteur de fuites d’eau cachées & veille** (`AnomalyDetectorEngine`) | — | Oui |
| Moteur tarifaire **multi-paliers & plages TOU** | — | Oui |
| Export de **Dossier PDF de litige avec photo** (`DisputePdfExporter`) | — | Oui |

---

## Isolation Dual-Flavor & Vie Privée (`foss` vs `play`)

- **`foss` (`app/src/foss/`)** : **Zéro permission `INTERNET` ou `ACCESS_NETWORK_STATE`**, zéro GMS, zéro Firebase, zéro traceur. OCR 100 % open source en Kotlin pur.
- **`play` (`app/src/play/`)** : Zéro pub ; connexion Google facultative et synchronisation isolée sous `/tenants/meter-lens/users/{uid}/...` sans jamais envoyer les photos brutes ni données personnelles.

---

## Compilation & Licence

Requiert **JDK 17** et **Android SDK Platform 35**. Depuis `apps/meter-lens/` :

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Licence **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Polices embarquées sous SIL OFL 1.1 : **Plus Jakarta Sans** et **JetBrains Mono**.

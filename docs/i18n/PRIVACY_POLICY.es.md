# MedidorLens — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.meterlens`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. OCR y Análisis en el Dispositivo Primero
El reconocimiento OCR de contadores por cámara (LCD de 7 segmentos y tambores giratorios), la normalización de consumos, la previsión de facturas, la detección de fugas, el cálculo de hash SHA-256 y la generación de informes PDF se ejecutan **100 % en tu dispositivo**. Las fotos de contadores y fotogramas de cámara nunca salen de tu teléfono.

## 2. Cero Anuncios y Cero Rastreadores
MedidorLens no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) elimina **por completo los permisos `INTERNET` y `ACCESS_NETWORK_STATE`**. Todos los contadores, lecturas, tarifas, pruebas fotográficas y exportaciones CSV/JSON permanecen exclusivamente en el almacenamiento local del dispositivo.

## 4. Sincronización Opcional en la Nube (Variante `play`)
El inicio de sesión es estrictamente opcional. Si decides iniciar sesión con Google en la compilación de Google Play, solo se sincronizan tus contadores, lecturas, tarifas y conteos de telemetría con tu espacio aislado de MeterLens en la nube (`/tenants/meter-lens/users/{uid}/...`). Nunca se suben pruebas fotográficas sin procesar, datos personales ni campos de facturación. Puedes cerrar sesión en un toque desde **Ajustes**.

## 5. Control de Almacenamiento Local y Portabilidad de Datos
Tienes control total sobre tus datos en todo momento:
- Importa y exporta lecturas mediante **CSV ECAS** o copias completas en **JSON** directamente desde **Ajustes**.
- Exporta localmente **Informes PDF de disputa con foto** para tus registros personales.
- Elimina lecturas individuales, contadores o tarifas en cualquier momento dentro de la app.

## 6. Aviso de Herramienta Informativa
MedidorLens ofrece análisis de consumo, estimaciones de factura y alertas de fugas/consumo en espera únicamente con fines informativos y de registro personal — **no** sustituye a la medición oficial certificada ni a una inspección profesional de fontanería o electricidad. Verifica siempre los diales físicos y las facturas oficiales de tu compañía.

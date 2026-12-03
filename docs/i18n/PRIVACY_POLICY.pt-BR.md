# MedidorLens — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.meterlens`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. OCR e Análises no Aparelho Primeiro
O OCR de medidores por câmera (LCD de 7 segmentos e tambores giratórios), a normalização de consumo, a previsão de faturas, a detecção de vazamentos, o hash SHA-256 das fotos e a geração de relatórios PDF ocorrem **100% no seu aparelho**. Fotos e quadros da câmera nunca saem do celular.

## 2. Zero Anúncios e Zero Rastreadores
O MedidorLens não contém **nenhum SDK de anúncios**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação `foss` de código aberto (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) remove **completamente as permissões `INTERNET` e `ACCESS_NETWORK_STATE`**. Todos os medidores, leituras, tarifas, fotos e exportações CSV/JSON permanecem exclusivamente no armazenamento local.

## 4. Sincronização Opcional na Nuvem (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google na versão Google Play, apenas medidores, leituras, tarifas e contagens resumidas são sincronizados com seu espaço isolado na nuvem (`/tenants/meter-lens/users/{uid}/...`). Fotos de prova, dados pessoais de contato ou direitos de cobrança nunca são enviados. Você pode sair com um toque em **Configurações**.

## 5. Controle Local e Portabilidade de Dados
Você tem controle total dos seus dados a qualquer momento:
- Importe e exporte leituras via **CSV ECAS** ou backups completos em **JSON** diretamente em **Configurações**.
- Exporte localmente **Relatórios PDF de contestação com foto** para seus registros.
- Exclua leituras individuais, medidores ou tarifas a qualquer momento dentro do app.

## 6. Aviso de Uso Informativo
O MedidorLens fornece análises de consumo, estimativas de conta e alertas de vazamento/standby apenas para fins informativos e controle pessoal — **não** substitui medição oficial certificada ou vistoria técnica hidráulica/elétrica. Confira sempre o medidor físico e as faturas oficiais da concessionária.

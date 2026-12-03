# KeepBill: Cofre de Recibos e Garantias

**Cofre offline de recibos, garantias e números de série com PDF de solicitação em 1 toque — zero anúncios, zero limites de itens, zero login obrigatório.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill é um aplicativo Android nativo em Kotlin + Jetpack Compose projetado com a identidade visual **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). Ele abre diretamente no seu cofre local privado para capturar recibos, restaurar tinta térmica desbotada, acompanhar prazos de devolução e gerar pacotes de solicitação em PDF totalmente offline.

---

## Principais recursos: Grátis vs. Pro no Dispositivo

O KeepBill armazena **itens ilimitados** no plano gratuito e oferece uma prévia opcional do Pro em **Configurações** para avaliar cada recurso sem paywalls.

| Recurso | Plano Gratuito | Plano Pro no Dispositivo |
| :--- | :--- | :--- |
| **Armazenamento de recibos, garantias e séries** | Itens ilimitados, 100% offline | Itens ilimitados, 100% offline |
| **Captura CameraX e Realce de Tinta Térmica** | Incluído (restaura papel térmico desbotado) | Incluído |
| **Alertas de devolução e vencimento de garantia** | Alertas offline WorkManager em 30d e 7d | Alertas offline WorkManager em 30d e 7d |
| **Gerador PDF de Solicitação em 1 toque** | Junta recibo + foto do produto + série | Incluído |
| **Busca no cofre** | Busca instantânea Room **FTS5** | **Busca semântica local** (intenção e motivos) |
| **Visão estruturada e divisão multi-item** | Extração manual e texto local | Autoanálise de recibos/placas + **divisão em 1 toque** |
| **Captura em lote e exportação fiscal** | Backups portáteis **ZIP**, **CSV** e **JSON** | **Scanner em lote** + **Pacote fiscal anual (CSV/PDF)** |

---

## Garantia de privacidade e isolamento de variantes

O KeepBill aplica separação rigorosa em tempo de compilação entre as variantes `foss` e `play`:

| Garantia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acesso à Internet / Rede** | Zero permissão `INTERNET`; 100% offline | Autenticação opcional e sync no Firestore nomeado |
| **Anúncios, analytics e rastreadores** | Zero anúncios, zero analytics, zero telemetria | Zero anúncios, zero SDKs de anúncios de terceiros |
| **Binários proprietários / GMS** | Zero Play Services, zero Firebase, zero ML Kit | Credential Manager, Firebase Auth/Sync e ML Kit sob `src/play/` |
| **Controle de conta e dados** | Exportação/importação apenas local; zero contas | Exclusão de conta no app e exportação de dados |

---

## Superpoderes nativos do Android

- **Widget na tela inicial Jetpack Glance (`KeepBillWidget`)**: *Radar de Devoluções e Garantias* exibe janelas ativas, garantias vencendo em 30 dias, valor protegido e ações rápidas.
- **Atalhos estáticos (`shortcuts.xml`)**: Pressione e segure o ícone para captura rápida, placa de série ou radar.
- **Destino de compartilhamento (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Compartilhe faturas em PDF ou fotos diretamente para o KeepBill.
- **Motor offline de notificações (`WarrantyAlertWorker`)**: Verificações locais periódicas de 30 e 7 dias sem chamadas de rede.

---

## Compilar a partir do código-fonte

Requer **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licença

KeepBill é licenciado sob a [Licença Apache, Versão 2.0](../../LICENSE).

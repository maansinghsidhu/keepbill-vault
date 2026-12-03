# KeepBill: Bóveda de Recibos y Garantías

**Bóveda offline de recibos, garantías y números de serie con PDF de reclamo en 1 toque — cero anuncios, cero límites de artículos, cero registro obligatorio.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill es una app nativa de Android en Kotlin + Jetpack Compose diseñada en torno a una identidad visual **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). Se inicia directamente en tu bóveda local privada para capturar recibos, restaurar tinta térmica descolorida, seguir plazos de devolución y vencimientos de garantía, y generar paquetes de reclamo en PDF completamente sin conexión.

---

## Capacidades principales: Gratis vs. Pro en el dispositivo

KeepBill almacena **artículos ilimitados** en el nivel gratuito e incluye una vista previa opcional de Pro en **Ajustes** para evaluar cada función sin muros de pago.

| Capacidad | Nivel Gratuito | Nivel Pro en Dispositivo |
| :--- | :--- | :--- |
| **Almacenamiento de recibos, garantías y series** | Artículos ilimitados, 100 % offline | Artículos ilimitados, 100 % offline |
| **Captura CameraX y Realce de Tinta Térmica** | Incluido (restaura papel térmico descolorido) | Incluido |
| **Alertas de devolución y vencimiento de garantía** | Alertas locales WorkManager a 30 y 7 días | Alertas locales WorkManager a 30 y 7 días |
| **Generador PDF de Paquete de Reclamo en 1 toque** | Agrupa recibo + foto del producto + bloque de serie | Incluido |
| **Búsqueda en la bóveda** | Búsqueda instantánea Room **FTS5** | **Búsqueda semántica local** (intención y motivos) |
| **Visión estructurada y división multiartículo** | Extracción manual y texto local | Autoanálisis de recibos/placas + **división en 1 toque** |
| **Captura masiva y exportaciones fiscales** | Copias portátiles **ZIP**, **CSV** y **JSON** | **Escáner por lotes** + **Paquete fiscal anual (CSV/PDF)** |

---

## Garantía de privacidad y aislamiento de variantes

KeepBill aplica una separación estricta en tiempo de compilación entre sus variantes `foss` y `play`:

| Garantía | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acceso a Internet / Red** | Cero permiso `INTERNET`; 100 % sin conexión | Autenticación opcional y respaldo en Firestore nombrado |
| **Anuncios, analítica y rastreo** | Cero anuncios, cero analítica, cero telemetría | Cero anuncios, cero SDK publicitarios de terceros |
| **Binarios propietarios / GMS** | Cero Play Services, cero Firebase, cero ML Kit | Credential Manager, Firebase Auth/Sync y ML Kit bajo `src/play/` |
| **Control de cuenta y datos** | Solo exportación/importación local; cero cuentas | Eliminación de cuenta en la app y exportación de datos |

---

## Superpoderes nativos de Android

- **Widget de inicio Jetpack Glance (`KeepBillWidget`)**: *Radar de Devoluciones y Garantías* muestra devoluciones activas, garantías que vencen en 30 días, total protegido y acciones rápidas.
- **Accesos directos estáticos (`shortcuts.xml`)**: Mantén pulsado el ícono para abrir captura rápida, añadir placa de serie o ver el radar.
- **Destino de compartir (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Comparte facturas PDF o fotos (`image/*`, `application/pdf`) directo a KeepBill.
- **Motor local de notificaciones (`WarrantyAlertWorker`)**: Comprobaciones periódicas locales a 30 y 7 días sin llamadas de red.

---

## Compilar desde el código fuente

Requiere **JDK 17** y **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licencia

KeepBill se distribuye bajo la [Licencia Apache, Versión 2.0](../../LICENSE).

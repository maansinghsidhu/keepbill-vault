# KeepBill: Fiş ve Garanti Kasası

**Tek dokunuşla talep PDF'si sunan çevrimdışı fiş, garanti ve seri numarası kasası — sıfır reklam, sıfır öğe sınırı, sıfır zorunlu giriş.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

KeepBill, **Archival Ledger & Thermal Cardstock** görsel kimliği (`io.appfactory.keepbill`) etrafında geliştirilmiş yerel bir Kotlin + Jetpack Compose Android uygulamasıdır. Doğrudan özel yerel kasanıza açılarak fişleri yakalamanızı, solmuş termal mürekkebi canlandırmanızı, iade ve garanti bitişlerini takip etmenizi ve tamamen çevrimdışı olarak sigortaya hazır Talep Paketi PDF'leri oluşturmanızı sağlar.

---

## Temel Özellikler: Ücretsiz vs. Cihaz İçi Pro

KeepBill ücretsiz katmanda **sınırsız öğe** saklar ve her özelliğin ödeme duvarı olmadan test edilebilmesi için **Ayarlar** içinde isteğe bağlı bir Pro önizleme anahtarı içerir.

| Özellik | Ücretsiz Katman | Cihaz İçi Pro Katmanı |
| :--- | :--- | :--- |
| **Fiş, Garanti & Seri No Depolama** | Sınırsız öğe, %100 çevrimdışı | Sınırsız öğe, %100 çevrimdışı |
| **CameraX Çekim & Termal Mürekkep Güçlendirici** | Dahil (solmuş termal kağıdı onarır) | Dahil |
| **İade & Garanti Bitiş Uyarıları** | 30 gün ve 7 gün önce çevrimdışı WorkManager uyarıları | 30 gün ve 7 gün önce çevrimdışı WorkManager uyarıları |
| **Tek Dokunuşla Talep Paketi PDF** | Fiş + ürün fotoğrafı + seri no bloğunu birleştirir | Dahil |
| **Kasa Arama** | Anında Room **FTS5** anahtar kelime araması | **Cihaz İçi Anlamsal Arama** (niyet ve eşleşme nedenleri) |
| **Yapılandırılmış Görüntü & Çoklu Öğe Bölme** | Manuel ve yerel metin çıkarma | Fiş/plaka otomatik ayrıştırma + **tek dokunuşla bölme** |
| **Toplu Çekim & Vergi Dışa Aktarımı** | Taşınabilir **ZIP**, **CSV** ve **JSON** yedekler | **Toplu Tarayıcı** + **Yıllık Vergi Paketi (CSV/PDF)** |

---

## Gizlilik Garantisi ve Sürüm Ayrımı

KeepBill, `foss` ve `play` ürün varyantları arasında derleme zamanında katı ayrım uygular:

| Garanti | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
| :--- | :--- | :--- |
| **İnternet / Ağ Erişimi** | Sıfır `INTERNET` izni; %100 çevrimdışı | İsteğe bağlı kimlik doğrulama ve adlandırılmış Firestore senkronizasyonu |
| **Reklamlar, Analitik ve İzleyiciler** | Sıfır reklam, sıfır analitik, sıfır telemetri | Sıfır reklam, sıfır üçüncü taraf reklam SDK'sı |
| **Özel İkili Dosyalar / GMS** | Sıfır Play Hizmetleri, sıfır Firebase, sıfır ML Kit | Credential Manager, Firebase ve ML Kit yalnızca `src/play/` altında |
| **Hesap ve Veri Kontrolü** | Yalnızca yerel dışa/içe aktarma; hesap yok | Uygulama içi kalıcı hesap silme ve veri dışa aktarımı |

---

## Yerel Android Süper Güçleri

- **Jetpack Glance Ana Ekran Widget'ı (`KeepBillWidget`)**: *İade ve Garanti Radarı* aktif iadeleri, 30 gün içinde bitecek garantileri, korunan toplamı ve hızlı eylemleri gösterir.
- **Statik Uygulama Kısayolları (`shortcuts.xml`)**: Hızlı Çekim, Seri Plakası Ekle veya Bitiş Radarı için uygulama simgesine uzun basın.
- **Android Paylaşım Hedefi (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: E-posta veya galeri uygulamalarından PDF faturaları veya fotoğrafları doğrudan KeepBill'e paylaşın.
- **Çevrimdışı WorkManager Bildirim Motoru (`WarrantyAlertWorker`)**: Ağ çağrısı olmadan 30 günlük ve 7 günlük periyodik yerel kontroller.

---

## Kaynaktan Derleme

**JDK 17** ve **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) gerektirir.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lisans

KeepBill [Apache License, Version 2.0](../../LICENSE) altında lisanslanmıştır.

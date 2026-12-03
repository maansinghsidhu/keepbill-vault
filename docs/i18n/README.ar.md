# كيب بيل (KeepBill): خزينة الفواتير والضمانات

**خزينة فواتير وضمانات وأرقام تسلسلية بدون إنترنت مع ملفات PDF للمطالبة بضغطة واحدة — صفر إعلانات، صفر حدود للعناصر، صفر تسجيل دخول إلزامي.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

كيب بيل (KeepBill) هو تطبيق أندرويد أصلي بلغة Kotlin + Jetpack Compose مصمم بهوية **Archival Ledger & Thermal Cardstock** (`io.appfactory.keepbill`). يفتح مباشرة على خزينتك المحلية الخاصة لالتقاط الفواتير، واستعادة الحبر الحراري الباهت، وتتبع مواعيد الاسترجاع والضمان، وإنشاء ملفات PDF جاهزة للمطالبات دون اتصال بالإنترنت تماماً.

---

## القدرات الرئيسية: المجاني مقابل Pro على الجهاز

يخزن KeepBill **عدداً غير محدود من العناصر** في الخطة المجانية ويتضمن معاينة اختيارية لمزايا Pro في **الإعدادات** لتجربة كل ميزة دون حواجز دفع.

| القدرة | الخطة المجانية | خطة Pro على الجهاز |
| :--- | :--- | :--- |
| **تخزين الفواتير والضمانات والأرقام التسلسلية** | عناصر غير محدودة، 100% بدون إنترنت | عناصر غير محدودة، 100% بدون إنترنت |
| **التقاط CameraX ومحسّن الحبر الحراري** | مشمول (يستعيد الورق الحراري الباهت) | مشمول |
| **تنبيهات الاسترجاع وانتهاء الضمان** | تنبيهات WorkManager محلية قبل 30 و7 أيام | تنبيهات WorkManager محلية قبل 30 و7 أيام |
| **منشئ ملف PDF للمطالبة بضغطة واحدة** | يدمج الفاتورة + صورة المنتج + الرقم التسلسلي | مشمول |
| **البحث في الخزينة** | بحث فوري بالكلمات المفتاحية عبر Room **FTS5** | **بحث دلالي على الجهاز** (المعنى وأسباب التطابق) |
| **الرؤية المنظمة وتقسيم العناصر المتعددة** | استخراج نص يدوي ومحلي | تحليل تلقائي للفواتير واللوحات + **تقسيم بضغطة واحدة** |
| **المسح المجمع وتصدير الضرائب** | نسخ احتياطية محمولة **ZIP** و**CSV** و**JSON** | **ماسح مجمع** + **حزمة ضرائب سنوية (CSV/PDF)** |

---

## ضمان الخصوصية وعزل النسخ

يفرض KeepBill فصلاً صارماً أثناء البناء بين نسختي `foss` و`play`:

| الضمان | نسخة `foss` (F-Droid / IzzyOnDroid / GitHub) | نسخة `play` (Google Play) |
| :--- | :--- | :--- |
| **الوصول إلى الإنترنت / الشبكة** | صفر إذن `INTERNET`؛ 100% بدون إنترنت | مصادقة اختيارية ومزامنة Firestore مخصصة |
| **الإعلانات والتحليلات والمتتبعات** | صفر إعلانات، صفر تحليلات، صفر قياس عن بُعد | صفر إعلانات، صفر حزم SDK إعلانية خارجية |
| **المكونات المغلقة / GMS** | صفر خدمات Google Play أو Firebase أو ML Kit | Credential Manager وFirebase وML Kit معزولة تحت `src/play/` |
| **التحكم بالحساب والبيانات** | تصدير واستيراد محلي فقط؛ بلا حسابات | حذف الحساب والبيانات السحابية من داخل التطبيق |

---

## قدرات أندرويد الأصلية

- **أداة الشاشة الرئيسية Jetpack Glance (`KeepBillWidget`)**: يعرض *رادار الاسترجاع والضمان* فترات الاسترجاع النشطة والضمانات المنتهية خلال 30 يوماً وإجمالي الأصول المحمية.
- **اختصارات التطبيق الثابتة (`shortcuts.xml`)**: اضغط مطولاً على أيقونة التطبيق للالتقاط السريع أو إضافة لوحة تسلسل أو رادار الانتهاء.
- **هدف المشاركة (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: شارك فواتير PDF أو الصور مباشرة إلى KeepBill.
- **محرك الإشعارات المحلي (`WarrantyAlertWorker`)**: فحص محلي دوري لتنبيهات 30 يوماً و7 أيام دون أي اتصال شبكي.

---

## البناء من المصدر

يتطلب **JDK 17** و**Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## الترخيص

تطبيق KeepBill مرخص بموجب [رخصة Apache الإصدار 2.0](../../LICENSE).

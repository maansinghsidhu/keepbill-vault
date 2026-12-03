# कीपबिल (KeepBill): रसीद और वारंटी वॉल्ट

**1-टैप क्लेम PDF के साथ ऑफ़लाइन रसीद, वारंटी व सीरियल नंबर वॉल्ट — शून्य विज्ञापन, शून्य आइटम सीमा, शून्य अनिवार्य लॉगिन।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-KeepBill-0F4C5C?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.keepbill)
[![F-Droid](https://img.shields.io/badge/F--Droid-KeepBill-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.keepbill/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-KeepBill-1B6B56?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.keepbill)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-232830?logo=github&logoColor=white)](https://github.com/maansinghsidhu/keepbill-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D97706.svg)](../../LICENSE)

कीपबिल (KeepBill) एक नेटिव Kotlin + Jetpack Compose Android ऐप है जिसे **Archival Ledger & Thermal Cardstock** डिज़ाइन पहचान (`io.appfactory.keepbill`) के साथ तैयार किया गया है। यह सीधे आपके निजी स्थानीय वॉल्ट में खुलता है ताकि आप रसीदें कैप्चर कर सकें, फीकी थर्मल स्याही को निखार सकें, रिटर्न व वारंटी समाप्ति ट्रैक कर सकें और पूरी तरह ऑफ़लाइन बीमा-तैयार क्लेम पैकेट PDF बना सकें।

---

## मुख्य क्षमताएँ: मुफ़्त बनाम ऑन-डिवाइस Pro

KeepBill मुफ़्त टियर में **असीमित आइटम** सहेजता है और **सेटिंग्स** में वैकल्पिक Pro फ़ीचर पूर्वावलोकन शामिल करता है ताकि बिना पेवॉल हर सुविधा आज़माई जा सके।

| क्षमता | मुफ़्त टियर | ऑन-डिवाइस Pro टियर |
| :--- | :--- | :--- |
| **रसीद, वारंटी व सीरियल स्टोरेज** | असीमित आइटम, 100% ऑफ़लाइन | असीमित आइटम, 100% ऑफ़लाइन |
| **CameraX कैप्चर व थर्मल-स्याही एन्हांसर** | शामिल (फीके थर्मल पेपर को निखारता है) | शामिल |
| **रिटर्न व वारंटी समाप्ति अलर्ट** | 30-दिन व 7-दिन पहले ऑफ़लाइन WorkManager अलर्ट | 30-दिन व 7-दिन पहले ऑफ़लाइन WorkManager अलर्ट |
| **1-टैप क्लेम पैकेट PDF जनरेटर** | रसीद + उत्पाद फ़ोटो + सीरियल ब्लॉक जोड़ता है | शामिल |
| **वॉल्ट खोज** | तुरंत Room **FTS5** कीवर्ड खोज | **ऑन-डिवाइस सिमेंटिक खोज** (अर्थ व मिलान कारण) |
| **संरचित विज़न व बहु-आइटम विभाजन** | मैनुअल व स्थानीय टेक्स्ट निष्कर्षण | रसीद/प्लेट ऑटो-पार्स + **1-टैप विभाजन** |
| **बैच कैप्चर व टैक्स निर्यात** | पोर्टेबल **ZIP**, **CSV** और **JSON** बैकअप | **बैच शूबॉक्स स्कैनर** + **वार्षिक टैक्स बंडल (CSV/PDF)** |

---

## गोपनीयता गारंटी और फ़्लेवर अलगाव

KeepBill अपने `foss` और `play` प्रोडक्ट फ़्लेवर के बीच कड़ा कंपाइल-टाइम अलगाव रखता है:

| गारंटी | `foss` फ़्लेवर (F-Droid / IzzyOnDroid / GitHub) | `play` फ़्लेवर (Google Play) |
| :--- | :--- | :--- |
| **इंटरनेट / नेटवर्क एक्सेस** | शून्य `INTERNET` अनुमति; 100% ऑफ़लाइन | वैकल्पिक अकाउंट लॉगिन व नामित Firestore सिंक |
| **विज्ञापन, एनालिटिक्स व ट्रैकर** | शून्य विज्ञापन, शून्य एनालिटिक्स, शून्य टेलीमेट्री | शून्य विज्ञापन, शून्य तृतीय-पक्ष विज्ञापन SDK |
| **प्रोप्राइटरी बाइनरी / GMS** | शून्य Play Services, Firebase या ML Kit | केवल `src/play/` के अंतर्गत Credential Manager / Firebase / ML Kit |
| **खाता और डेटा नियंत्रण** | केवल स्थानीय निर्यात/आयात; कोई खाता नहीं | ऐप में ही खाता विलोपन व डेटा निर्यात |

---

## नेटिव Android क्षमताएँ

- **Jetpack Glance होम-स्क्रीन विजेट (`KeepBillWidget`)**: *रिटर्न व वारंटी रडार* सक्रिय रिटर्न, 30 दिनों में समाप्त वारंटी, सुरक्षित कुल राशि व त्वरित क्रियाएँ दिखाता है।
- **स्टैटिक ऐप शॉर्टकट (`shortcuts.xml`)**: त्वरित स्नैप, सीरियल प्लेट या रडार के लिए ऐप आइकन दबाकर रखें।
- **Android शेयर टारगेट (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: ईमेल या गैलरी से PDF बिल व फ़ोटो सीधे KeepBill में साझा करें।
- **ऑफ़लाइन WorkManager इंजन (`WarrantyAlertWorker`)**: बिना नेटवर्क कॉल के 30 और 7 दिन पहले स्थानीय जांच।

---

## सोर्स से बिल्ड करें

**JDK 17** और **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) आवश्यक है।

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assemblePlayDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## लाइसेंस

KeepBill [Apache License, Version 2.0](../../LICENSE) के अंतर्गत लाइसेंस प्राप्त है।

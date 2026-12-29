# Sawt

**A music player for Android: your own library, a home-screen widget, and an app that updates itself.**

[العربية](#العربية) · [Install](#install) · [Updates](#updates) · [Build from source](#build-from-source) · [Credits and licence](#credits-and-licence)

[![Latest release](https://img.shields.io/github/v/release/abdullah4xx/Sawt?label=release&color=EDEDED&labelColor=0A0A0B)](https://github.com/abdullah4xx/Sawt/releases/latest)
[![Build](https://github.com/abdullah4xx/Sawt/actions/workflows/build.yml/badge.svg)](https://github.com/abdullah4xx/Sawt/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-GPL--3.0-EDEDED?labelColor=0A0A0B)](LICENSE)

<p align="center">
  <img src="docs/img/now-playing.png" width="30%" alt="Now playing">
  <img src="docs/img/settings.png" width="30%" alt="Settings">
</p>

## What it is

Sawt plays the music already on the phone. It reads the device library through `MediaStore`, so nothing is uploaded and no account is needed: open it, grant access to audio files, and the songs, albums, artists, genres and playlists are there.

It is written in Kotlin with Jetpack Compose and plays through AndroidX Media3, with a foreground playback service and a `MediaSession`, so playback keeps going when the screen is off and shows up on the lock screen and in the system media controls. Arabic works through the whole app, including a full right-to-left layout.

The app has no server of its own. The only time it touches the network is to ask GitHub whether a newer release exists.

## What it does

**Library**
- Songs, albums, artists, genres and playlists, each with search, sorting and filtering.
- The tabs you do not use can be hidden, and the library can be rescanned from settings.
- Album and artist detail pages, with queueing straight from any list.

**Playback**
- Queue, shuffle, repeat, and a now-playing screen with a scrubber.
- Crossfade, a sleep timer, playback speed, pre-amp gain, and a shortcut to the device equalizer.
- Volume boost: pressing volume up at 100% goes to 150%, 200% and 300%.
- A home-screen widget with the current track and transport controls.

**Quran recitation safeguard**
- A track recognised as Quran recitation, adhan, ruqyah, dua or adhkar, or recited by a qari, is never crossfaded, overlapped or faded out early, whatever the crossfade setting says. This is enforced in the playback engine, not in the UI.

**Look**
- Several visual styles with matching launcher icons: ink, Material 3, Nothing, blur and liquid glass, each in light and dark.
- An app-icon switcher, so the launcher icon can change with the style.

**Language**
- English and Arabic, with the Arabic layout fully right-to-left.

## Updates

The app updates itself and never sends you to a download page.

- Once every 12 hours on launch, and any time from **Settings → About → Updates**, it asks the GitHub Releases API of this repository for the latest release. That is the only endpoint it talks to.
- It compares the release's `versionCode` with the installed one. If the release is newer, it downloads the APK from the release asset.
- The download is checked twice before anything is installed: its SHA-256 against the digest GitHub reports for the asset, and its signing certificate against the installed app's. An APK that fails either check is deleted and refused.
- The verified file is handed to the system installer from inside the app. Android asks once for permission to install apps from Sawt; after that, updates are a single tap.
- When a new release is found in the background, a notification opens the updates page directly.

Every release here is built and signed by CI from the same fixed key, so a release APK always installs over the previous one. The `versionCode:` line in each release body is what the app reads, and the APK asset is named `sawt-<version>.apk`.

## Install

Download the APK from the [latest release](https://github.com/abdullah4xx/Sawt/releases/latest) and open it. Android will ask to allow installs from your browser or file manager the first time.

If an older Sawt build signed with a different key is already installed, uninstall it first: Android refuses to install an update over an app signed with another key.

## Build from source

Requirements: JDK 21 and the Android SDK with platform `android-37.0` and build-tools `37.0.0`.

```bash
git clone https://github.com/abdullah4xx/Sawt.git
cd Sawt

# a keystore for the release build
keytool -genkeypair -keystore release.jks -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 2048 -validity 10950 \
  -dname "CN=Sawt" -storepass yourpassword -keypass yourpassword

KEYSTORE_PATH=$PWD/release.jks \
STORE_PASSWORD=yourpassword \
KEY_PASSWORD=yourpassword \
./gradlew :app:assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`.

CI does the same thing:

- [`.github/workflows/build.yml`](.github/workflows/build.yml) compiles a release APK on every push to `main`.
- [`.github/workflows/release.yml`](.github/workflows/release.yml) builds, signs with the release key held in the repository secrets, verifies the signature with `apksigner`, and publishes the APK when a `v*` tag is pushed.

To cut a release: bump `versionCode` and `versionName` in `app/build.gradle.kts`, push, then push a matching tag.

## Credits and licence

Sawt is built on the [Auxio](https://github.com/OxygenCobalt/Auxio) codebase by OxygenCobalt, and keeps its licence.

The ink-style interface components come from [Inklet](https://github.com/ggoggam/inklet) by Daniel Belyi (MIT); its licence text is kept at `app/src/main/java/dev/ggoggam/inklet/LICENSE_INKLET.txt`.

Sawt is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. The full text is in [LICENSE](LICENSE).

---

## العربية

**مشغّل موسيقى لأندرويد: مكتبتك على جهازك، وويدجت على الشاشة الرئيسية، وتطبيق يحدّث نفسه.**

Sawt مشغّل موسيقى يقرأ الأغاني الموجودة على الهاتف نفسه. لا يرفع شيئًا ولا يحتاج إلى حساب: افتح التطبيق، واسمح له بالوصول إلى الملفات الصوتية، فتظهر الأغاني والألبومات والفنانون والأنواع وقوائم التشغيل.

التطبيق مكتوب بـKotlin وJetpack Compose، ويشغّل الصوت عبر AndroidX Media3 مع خدمة تشغيل في الخلفية وجلسة وسائط، فيستمر التشغيل بعد إطفاء الشاشة ويظهر في إشعارات النظام وشاشة القفل. الواجهة العربية مدعومة بالكامل مع اتجاه من اليمين إلى اليسار.

لا يوجد خادم خاص بالتطبيق، ولا يتصل بالشبكة إلا لسؤال GitHub عن وجود إصدار أحدث.

### المزايا

- **المكتبة:** أغانٍ وألبومات وفنانون وأنواع وقوائم تشغيل، مع بحث وترتيب وتصفية، وإمكانية إخفاء التبويبات غير المستخدمة.
- **التشغيل:** قائمة تشغيل، عشوائي، تكرار، شاشة تشغيل مع شريط تقدّم، انتقال تدريجي بين الأغاني، مؤقت نوم، سرعة تشغيل، واختصار لمعادل الصوت في الجهاز.
- **مضاعفة الصوت:** الضغط على زر رفع الصوت عند 100% يرفع المستوى إلى 150% ثم 200% ثم 300%.
- **ويدجت الشاشة الرئيسية:** الأغنية الحالية وأزرار التحكم.
- **حماية التلاوات القرآنية:** أي مقطع يُعرَف بأنه تلاوة قرآنية أو أذان أو رقية أو دعاء أو أذكار، أو بصوت قارئ، لا يُدمج مع غيره ولا يُخفَّض صوته قبل نهايته، بصرف النظر عن إعداد الانتقال التدريجي. هذا مضبوط داخل محرّك التشغيل نفسه.
- **المظهر:** عدة أنماط بصرية مع أيقونات تطبيق مطابقة لها، فاتحة وداكنة.
- **اللغة:** العربية والإنجليزية.

### التحديثات

- يفحص التطبيق إصدارات GitHub لهذا المستودع مرة كل 12 ساعة عند الفتح، أو عند الطلب من **الإعدادات ← حول ← التحديثات**.
- يقارن رقم الإصدار بالإصدار المثبّت، وينزّل ملف APK من الإصدار الأحدث إن وُجد.
- يتحقق من الملف مرتين قبل التثبيت: من بصمة SHA-256 التي يعلنها GitHub، ومن شهادة التوقيع مقارنةً بتوقيع التطبيق المثبّت. أي ملف يفشل في أحدهما يُحذف ويُرفض.
- يفتح مثبّت النظام من داخل التطبيق، فيكفي السماح مرة واحدة بتثبيت التطبيقات من Sawt، ثم يصبح التحديث بضغطة واحدة.

كل إصدار هنا يُبنى ويُوقّع آليًا بالمفتاح الثابت نفسه، لذلك يُثبَّت الإصدار الجديد فوق السابق مباشرة. رقم `versionCode:` في نص كل إصدار هو ما يقرأه التطبيق، واسم ملف التثبيت `sawt-<version>.apk`.

### التثبيت

نزّل ملف APK من [أحدث إصدار](https://github.com/abdullah4xx/Sawt/releases/latest) وافتحه. سيطلب أندرويد السماح بالتثبيت من المتصفح أو مدير الملفات في المرة الأولى فقط.

إذا كان هناك إصدار قديم من Sawt مثبّت ومُوقَّع بمفتاح مختلف، احذفه أولًا، لأن أندرويد يرفض التثبيت فوق تطبيق موقَّع بمفتاح آخر.

### البناء من المصدر

يحتاج البناء إلى JDK 21 وإلى Android SDK مع `android-37.0` و`build-tools;37.0.0`، ثم:

```bash
git clone https://github.com/abdullah4xx/Sawt.git
cd Sawt
KEYSTORE_PATH=$PWD/release.jks STORE_PASSWORD=... KEY_PASSWORD=... \
  ./gradlew :app:assembleRelease
```

ملف APK يظهر في `app/build/outputs/apk/release/`.

### الحقوق والترخيص

بُني Sawt على قاعدة كود [Auxio](https://github.com/OxygenCobalt/Auxio) لصاحبه OxygenCobalt، ويحتفظ بترخيصه.

مكوّنات الواجهة بأسلوب الحبر مأخوذة من [Inklet](https://github.com/ggoggam/inklet) لصاحبه Daniel Belyi برخصة MIT، ونص ترخيصه محفوظ في `app/src/main/java/dev/ggoggam/inklet/LICENSE_INKLET.txt`.

Sawt برنامج حر: يمكنك إعادة توزيعه و/أو تعديله وفق شروط رخصة GNU العامة العمومية كما نشرتها مؤسسة البرمجيات الحرة، الإصدار الثالث أو أي إصدار أحدث. النص الكامل في ملف [LICENSE](LICENSE).

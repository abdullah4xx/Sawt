<p align="center">
  <img src="docs/assets/hero-listening.jpg" width="100%" alt="Sawt — Android Music Player" />
</p>

<h1 align="center">Sawt</h1>

<p align="center">
  <strong>A clean, privacy-first music player for Android with Bluetooth Audio Device Intelligence, Quran recitation protection, and five handcrafted visual styles.</strong>
</p>

<p align="center">
  <a href="https://abdullah4xx.github.io/Sawt/"><strong>Website</strong></a> ·
  <a href="#العربية">العربية</a> ·
  <a href="#features">Features</a> ·
  <a href="#website--github-pages">GitHub Pages</a> ·
  <a href="#install">Install</a> ·
  <a href="#updates">Updates</a> ·
  <a href="#build-from-source">Build</a> ·
  <a href="#credits-and-licence">Licence</a>
</p>

<p align="center">
  <a href="https://github.com/abdullah4xx/Sawt/releases/latest"><img src="https://img.shields.io/github/v/release/abdullah4xx/Sawt?label=release&color=EDEDED&labelColor=0A0A0B" alt="Latest release" /></a>
  <a href="https://github.com/abdullah4xx/Sawt/actions/workflows/build.yml"><img src="https://github.com/abdullah4xx/Sawt/actions/workflows/build.yml/badge.svg" alt="Build" /></a>
  <a href="https://github.com/abdullah4xx/Sawt/actions/workflows/pages.yml"><img src="https://github.com/abdullah4xx/Sawt/actions/workflows/pages.yml/badge.svg" alt="Pages" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-EDEDED?labelColor=0A0A0B" alt="GPL-3.0" /></a>
</p>

<p align="center">
  <img src="docs/img/shot-1.png" width="23%" alt="Library" />
  <img src="docs/img/shot-2.png" width="23%" alt="Now playing" />
  <img src="docs/img/shot-3.png" width="23%" alt="Queue" />
  <img src="docs/img/shot-4.png" width="23%" alt="Settings" />
</p>

## What it is

Sawt plays the music already on your phone. It reads the local library through `MediaStore`—no uploads, no account, no ads, and no tracking. Open it, grant audio permission, and your songs, albums, artists, genres, and playlists are ready immediately.

Built in **Kotlin** and **Jetpack Compose** on top of **AndroidX Media3** with a foreground playback service and `MediaSession` for reliable lock-screen, notification, and background playback. Supports **English** and full right-to-left **Arabic** with manual language switching.

The app has no server of its own. Network access is used solely to check GitHub Releases for newer versions.

## Features

**Library**
- Songs, albums, artists, genres, and playlists with instant search, sorting, filtering, and customizable tabs.
- Album and artist detail pages with direct queueing and quick library rescanning.

**Playback**
- Queue management, shuffle, repeat, and a fluid now-playing screen with scrubber.
- Crossfade, sleep timer, playback speed, pre-amp gain, and system equalizer shortcut.
- Smart volume boost: pressing volume up beyond 100% steps cleanly through 150%, 200%, and 300%.
- Home-screen widget displaying the current track and transport controls.

**Bluetooth Audio Device Intelligence**
- Detects connected & paired Bluetooth audio devices and identifies the active audio output route.
- Honest multi-source battery telemetry (`OS/HFP`, `BLE GATT BAS`, and pluggable `BLE` advertisement decoders gated by RSSI proximity)—never fabricates percentages and clearly displays update age or stale status.
- **Universal Audio Device Visual Library**: 14 original, brand-free hardware visuals (Open-fit TWS, In-ear TWS, Stemless, Stem, Open-ear clip, Sport ear-hook, Bone conduction, Over-ear, On-ear, Neckband, Bluetooth Speaker, Charging Case, Display Case, and Specialty) with automatic matching and manual override when unknown.
- Smart controls: auto play/pause on connect & disconnect, wear-sensor response when broadcasted by earbuds, low-battery alerts, connection notifications, custom names, and favorites.

**Quran recitation safeguard**
- Any track recognized as Quran recitation, adhan, ruqyah, dua, or adhkar—or recited by a qari—is never crossfaded, overlapped, or faded out early, regardless of the crossfade setting. Enforced directly inside the playback engine.

**Look & Language**
- Five cohesive visual styles with matching launcher icons: **Inklet**, **Material 3**, **Liquid Glass**, **Blur**, and **Nothing OS**—each in light and dark mode.
- Full **English** and **Arabic (RTL)** localization with manual switching.

## Website & GitHub Pages

A bilingual static landing page lives inside [`docs/`](docs/) and deploys automatically to GitHub Pages whenever changes are pushed to `main` via [`.github/workflows/pages.yml`](.github/workflows/pages.yml).

One-time repository setup on GitHub:
1. Open **Settings → Pages**.
2. Under **Build and deployment → Source**, choose **GitHub Actions**.
3. Push to `main` (or trigger **Deploy GitHub Pages** manually from the **Actions** tab).

Live URL: **[https://abdullah4xx.github.io/Sawt/](https://abdullah4xx.github.io/Sawt/)**

## Updates

Sawt updates itself directly inside the app:
- Checks the GitHub Releases API every 12 hours on launch (or anytime from **Settings → About → Updates**).
- Compares `versionCode` with the installed app and downloads the signed APK asset.
- Verifies **both** the SHA-256 digest reported by GitHub and the APK's signing certificate before handing it to Android's installer. Any file failing verification is rejected and deleted.

Every release APK is built and signed by CI with the same key (`sawt-<version>.apk`).

## Install

Requires **Android 7.0+ (API 24)**. Download the latest APK from [GitHub Releases](https://github.com/abdullah4xx/Sawt/releases/latest) and open it.

If an older Sawt build signed with a different key is installed, uninstall it first before installing an official release.

## Build from source

Requirements: **JDK 21** and Android SDK (`android-37.0`, `build-tools;37.0.0`).

```bash
git clone https://github.com/abdullah4xx/Sawt.git
cd Sawt

keytool -genkeypair -keystore release.jks -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 2048 -validity 10950 \
  -dname "CN=Sawt" -storepass yourpassword -keypass yourpassword

KEYSTORE_PATH=$PWD/release.jks \
STORE_PASSWORD=yourpassword \
KEY_PASSWORD=yourpassword \
./gradlew :app:assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`.

## Credits and licence

- Built on the [Auxio](https://github.com/OxygenCobalt/Auxio) codebase by OxygenCobalt (GPL-3.0).
- Ink-style components from [Inklet](https://github.com/ggoggam/inklet) by Daniel Belyi (MIT), licence preserved at `app/src/main/java/dev/ggoggam/inklet/LICENSE_INKLET.txt`.
- Playback powered by **AndroidX Media3**.

Sawt is free software licensed under the **GNU General Public License v3.0 or later**. See [LICENSE](LICENSE).

---

## العربية

**مشغّل موسيقى محلي وأنيق لأندرويد: مكتبتك على جهازك، ذكاء متكامل لأجهزة البلوتوث، حماية التلاوات القرآنية، و5 أنماط تصميم متكاملة.**

- 🌐 **الموقع الرسمي:** [https://abdullah4xx.github.io/Sawt/](https://abdullah4xx.github.io/Sawt/)
- ⬇️ **التحميل:** [أحدث إصدار على GitHub Releases](https://github.com/abdullah4xx/Sawt/releases/latest)

Sawt يشغّل الصوتيات الموجودة على الهاتف مباشرةً دون رفع أو حساب أو إعلانات أو تتبّع، ومكتوب بـ **Kotlin** و**Jetpack Compose** فوق محرّك **AndroidX Media3** مع دعم كامل للغة العربية واتجاه من اليمين لليسار (RTL).

### أبرز المزايا

- **المكتبة والتشغيل:** أغانٍ وألبومات وفنانون وأنواع وقوائم تشغيل مع بحث وترتيب وتصفية، انتقال تدريجي، مؤقت نوم، سرعة تشغيل، معادل الصوت، وويدجت للشاشة الرئيسية.
- **مضاعفة الصوت الذكية:** رفع الصوت بعد 100% يرفع المستوى إلى 150% ثم 200% ثم 300%.
- **ذكاء أجهزة البلوتوث:** اكتشاف الأجهزة المتصلة والمقترنة، قراءات بطارية حقيقية متعددة المصادر (`HFP` / `GATT BAS` / بث `BLE`) مع توضيح وقت التحديث أو عدم الدعم، و**مكتبة من 14 مجسّمًا أصليًا** لأشكال السماعات مع تعرّف تلقائي وإمكانية التحديد اليدوي، إضافةً لإيقاف/استئناف تلقائي ومستشعر الأذن وتنبيهات البطارية المنخفضة.
- **حماية التلاوات القرآنية:** أي تلاوة أو أذان أو رقية أو دعاء أو أذكار لا يُدمج مع غيره ولا يُخفَّض صوته قبل نهايته، ومضبوطة داخل محرّك التشغيل نفسه.
- **المظهر واللغة:** 5 أنماط بصرية (**حبر وورق**، **ماتيريال 3**، **زجاج سائل**، **ضبابي**، **Nothing OS**) بالوضعين الفاتح والداكن مع أيقونات تطبيق مطابقة، وتبديل يدوي بين العربية والإنجليزية.
- **التحديث الذاتي الآمن:** يتحقق من إصدارات GitHub ويتأكد من بصمة **SHA-256** وشهادة التوقيع قبل تثبيت التحديث.

### الموقع الرسمي والنشر التلقائي (GitHub Pages)

يوجد موقع تعريفي ثنائي اللغة (عربي / إنجليزي) داخل مجلد [`docs/`](docs/)، ويُنشر تلقائيًا على **GitHub Pages** بمجرد رفع التعديلات إلى فرع `main` عبر [`.github/workflows/pages.yml`](.github/workflows/pages.yml).

لتفعيل النشر مرة واحدة في مستودع GitHub:
1. افتح **Settings → Pages**.
2. من خيار **Source** اختر **GitHub Actions**.
3. ادفع التعديلات إلى `main` وسيعمل النشر تلقائيًا على: `https://abdullah4xx.github.io/Sawt/`.

### الحقوق والترخيص

- مبني على مشروع [Auxio](https://github.com/OxygenCobalt/Auxio) لصاحبه OxygenCobalt.
- مكوّنات الحبر مأخوذة من [Inklet](https://github.com/ggoggam/inklet) لصاحبه Daniel Belyi (رخصة MIT).
- مرخّص تحت رخصة **GNU GPL v3.0** — النص الكامل في ملف [LICENSE](LICENSE).

<p align="center"><img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120"></p>
<h1 align="center"><b>Sawt</b></h1>
<h4 align="center">A fast, offline music player for Android.</h4>

<p align="center">
    <a href="https://github.com/abdullah4xx/Sawt/blob/dev/LICENSE"><img alt="License" src="https://img.shields.io/badge/license-GPL--3.0-blue?style=flat"></a>
    <img alt="Minimum SDK" src="https://img.shields.io/badge/API-24%2B-blue?style=flat">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat">
</p>

<p align="center">
    <a href="#english">English</a> | <a href="#العربية">العربية</a>
</p>

---

<a id="english"></a>

## English

**Sawt** (صوت, "sound") is a local music player for Android. It reads the audio files already on your phone and plays them, with no account, no ads, no analytics and no network connection of any kind.

It is built on the codebase of [Auxio](https://github.com/OxygenCobalt/Auxio) by Alexander Capehart (OxygenCobalt), which is where the playback engine, the music library and the design come from. Sawt keeps that work intact and carries it forward as its own app; the credit section below says exactly what that means.

### What it does

- **Library browsing** by album, artist, genre, playlist and folder, with sorting and filtering on every list.
- **Search** across the whole library, with the filters you choose.
- **Real queue management**: play next, add to queue, drag to reorder, and the queue survives the app being closed.
- **Gapless playback** and accurate seeking, on top of a modern media stack rather than the old Android `MediaPlayer`.
- **ReplayGain** support, so tracks from different albums do not jump in volume.
- **Wide format support**: FLAC, ALAC, MP3, AAC, Vorbis, Opus, WAV and more, read through taglib and the ffmpeg decoder extension.
- **Proper tag reading**: multi-value artists, album artists, artwork, disc and track numbers, and compilations.
- **Themes**: light, dark and black, with a dynamic accent colour picked from your own artwork.
- **Home screen widgets** in several sizes, an Android Auto entry, and media controls on the lock screen and notification shade.
- **Tasker** integration, so playback can be started and stopped from automation.
- **Plays offline, always.** There is no network permission in the app.

### Screenshots

Screenshots are not in the repository yet. The build could not be run in the environment this README was written in, so rather than reuse the upstream project's screenshots, this section stays empty until they are taken from Sawt itself.

### Requirements

- JDK 21
- Android SDK with platform 37 and build-tools for it
- Android NDK `28.2.13676358`
- `ninja` on the `PATH` (the taglib build script uses it)
- Git submodules initialised

### Build

```bash
git clone https://github.com/abdullah4xx/Sawt.git
cd Sawt
git submodule update --init --recursive

./gradlew app:assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/app-debug.apk`. The release build is minified with R8:

```bash
./gradlew app:assembleRelease
```

Code formatting is enforced with spotless (ktfmt for Kotlin, the Eclipse CDT profile for C++), and the licence header in `NOTICE` is applied to every source file:

```bash
./gradlew spotlessApply    # format
./gradlew spotlessCheck    # what CI runs
```

### Installing

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

The debug build uses the application id `com.abdullah4xx.sawt.debug`, so it installs next to a release build instead of replacing it.

### Project layout

| Path | What it is |
| --- | --- |
| `app/` | The Android application: UI, playback service, settings, widgets, Tasker plugin |
| `musikr/` | The music library: file scanning, tag parsing, the Room database, and the taglib JNI bindings |
| `media/` | Git submodule: a patched AndroidX Media3 used for playback |
| `musikr/src/main/cpp/taglib/` | Git submodule: taglib, built with the NDK |

### Licence

Sawt is free software, licensed under the **GNU General Public License v3.0**. You can use it, study it, share it and modify it under the terms of that licence. The full text is in [LICENSE](LICENSE), and the GPL requires that any distributed modified version stays under the same licence.

### Credit

Sawt is built on **Auxio**, Copyright (c) the Auxio Project, by Alexander Capehart ([OxygenCobalt](https://github.com/OxygenCobalt)), released under the GPL-3.0. The upstream copyright notice is kept in every source file, and the original project remains at [github.com/OxygenCobalt/Auxio](https://github.com/OxygenCobalt/Auxio). What changed here is the product identity: the name, the application id and the package, not the licence and not the authorship of the code Sawt is built from.

Sawt also uses [AndroidX Media3](https://github.com/androidx/media), [taglib](https://taglib.org/), [FFmpeg](https://ffmpeg.org/), [Kotlin](https://kotlinlang.org/), [Hilt](https://dagger.dev/hilt/), [Coil](https://coil-kt.github.io/coil/) and [Material Components for Android](https://github.com/material-components/material-components-android), each under its own licence.

---

<a id="العربية"></a>

## العربية

**صوت** مشغّل موسيقى محلي لأندرويد. يقرأ ملفات الصوت الموجودة على هاتفك ويشغّلها، من غير حساب ولا إعلانات ولا تتبّع ولا أي اتصال بالشبكة.

بُني التطبيق على شيفرة [Auxio](https://github.com/OxygenCobalt/Auxio) للمطوّر Alexander Capehart (OxygenCobalt)، ومنه جاء محرّك التشغيل ومكتبة الموسيقى والتصميم. يحافظ صوت على هذا العمل كما هو ويكمل به كتطبيق مستقل، وقسم الحقوق في آخر هذا الملف يوضّح معنى ذلك بدقة.

### ما يفعله التطبيق

- **تصفّح المكتبة** حسب الألبوم والفنان والتصنيف وقائمة التشغيل والمجلد، مع ترتيب وفلترة في كل قائمة.
- **بحث** في المكتبة كلها، مع الفلاتر التي تختارها.
- **إدارة حقيقية لقائمة الانتظار**: تشغيل تالٍ، وإضافة إلى القائمة، وإعادة الترتيب بالسحب، والقائمة تبقى محفوظة بعد إغلاق التطبيق.
- **تشغيل متصل بلا فراغات** وتنقّل دقيق، على بنية وسائط حديثة لا على `MediaPlayer` القديم في أندرويد.
- **دعم ReplayGain** حتى لا تتفاوت الأصوات بين مقطوعات من ألبومات مختلفة.
- **دعم واسع للصيغ**: FLAC وALAC وMP3 وAAC وVorbis وOpus وWAV وغيرها، تُقرأ عبر taglib وملحق فكّ الترميز ffmpeg.
- **قراءة صحيحة للوسوم**: تعدّد الفنانين، وفنان الألبوم، وصور الغلاف، وأرقام الأقراص والمقطوعات، والألبومات المشتركة.
- **سمات**: فاتحة وداكنة وسوداء، مع لون تمييز يُستخرج من غلاف ما تشغّله.
- **ودجات** للشاشة الرئيسية بعدة أحجام، ودخول من Android Auto، وأدوات تحكّم في شاشة القفل وشريط الإشعارات.
- **تكامل مع Tasker**، فيمكن تشغيل التشغيل وإيقافه من الأتمتة.
- **يعمل بلا إنترنت دائمًا.** التطبيق لا يطلب صلاحية الشبكة أصلًا.

### لقطات الشاشة

لا توجد لقطات في المستودع بعد. لم يكن بالإمكان تشغيل البناء في البيئة التي كُتب فيها هذا الملف، وبدلًا من إعادة استخدام لقطات المشروع الأصلي، يبقى هذا القسم فارغًا حتى تُلتقط من صوت نفسه.

### المتطلّبات

- JDK 21
- حزمة تطوير أندرويد مع المنصّة 37 وأدوات البناء الخاصة بها
- Android NDK بإصدار `28.2.13676358`
- أداة `ninja` في `PATH` (يستخدمها سكربت بناء taglib)
- تهيئة الـsubmodules

### البناء

```bash
git clone https://github.com/abdullah4xx/Sawt.git
cd Sawt
git submodule update --init --recursive

./gradlew app:assembleDebug
```

يخرج ملف APK للتطوير في `app/build/outputs/apk/debug/app-debug.apk`. ونسخة الإصدار تُبنى مع تصغير R8:

```bash
./gradlew app:assembleRelease
```

تنسيق الشيفرة مفروض بأداة spotless (ktfmt لـKotlin وملف Eclipse CDT لـC++)، ورأس الرخصة الموجود في `NOTICE` يُطبَّق على كل ملف مصدري:

```bash
./gradlew spotlessApply    # للتنسيق
./gradlew spotlessCheck    # ما يشغّله التكامل المستمر
```

### التثبيت

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

نسخة التطوير تستخدم المعرّف `com.abdullah4xx.sawt.debug`، فتُثبَّت بجانب نسخة الإصدار بدل أن تحلّ محلّها.

### بنية المشروع

| المسار | ما هو |
| --- | --- |
| `app/` | تطبيق أندرويد: الواجهة، وخدمة التشغيل، والإعدادات، والودجات، وملحق Tasker |
| `musikr/` | مكتبة الموسيقى: فحص الملفات، وقراءة الوسوم، وقاعدة بيانات Room، وروابط JNI مع taglib |
| `media/` | Submodule: نسخة معدّلة من AndroidX Media3 تُستخدم في التشغيل |
| `musikr/src/main/cpp/taglib/` | Submodule: مكتبة taglib، تُبنى بالـNDK |

### الرخصة

صوت برنامج حر، مرخّص بموجب **رخصة جنو العمومية العامة الإصدار الثالث (GPL-3.0)**. يمكنك استخدامه ودراسته ومشاركته وتعديله وفق شروط تلك الرخصة. النص الكامل في [LICENSE](LICENSE)، والرخصة تُلزم بأن تبقى أي نسخة معدّلة تُوزّع تحت الرخصة نفسها.

### الحقوق والإسناد

بُني صوت على **Auxio**، حقوق نشره محفوظة لمشروع Auxio وللمطوّر Alexander Capehart ([OxygenCobalt](https://github.com/OxygenCobalt))، الصادر تحت رخصة GPL-3.0. إشعار حقوق النشر الأصلي محفوظ في كل ملف مصدري، والمشروع الأصلي باقٍ على [github.com/OxygenCobalt/Auxio](https://github.com/OxygenCobalt/Auxio). ما تغيّر هنا هو هوية المنتج: الاسم ومعرّف التطبيق والحزمة، لا الرخصة ولا نسبة الشيفرة التي بُني عليها صوت.

يستخدم صوت كذلك [AndroidX Media3](https://github.com/androidx/media) و[taglib](https://taglib.org/) و[FFmpeg](https://ffmpeg.org/) و[Kotlin](https://kotlinlang.org/) و[Hilt](https://dagger.dev/hilt/) و[Coil](https://coil-kt.github.io/coil/) و[Material Components for Android](https://github.com/material-components/material-components-android)، وكلٌّ منها تحت رخصته الخاصة.

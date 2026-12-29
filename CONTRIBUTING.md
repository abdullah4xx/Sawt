# Contributing to Sawt

Sawt is a local music player for Android, built on the [Auxio](https://github.com/OxygenCobalt/Auxio) codebase. Bug reports and pull requests are welcome.

## Before you start

- **Bug reports** go through the [issue template](.github/ISSUE_TEMPLATE/bug_report.yml). The version number from **Settings → About**, your device and your Android version are the three details that make a report actionable.
- **Large changes** (a new screen, a new visual style, a new dependency) are worth an issue first. Sawt has five interface styles over one shared component layer, so a change to a shared component lands in all five.
- **Translations** live in `app/src/main/res/values/strings.xml` (English) and `values-ar/strings.xml` (Arabic). Both files carry the same keys; a new string needs both.

## Build from source

Requirements: **JDK 21** and the Android SDK with `platforms;android-37.0` and `build-tools;37.0.0`.

```bash
git clone https://github.com/abdullah4xx/Sawt.git
cd Sawt
```

The release build reads its signing key from the environment, so a local build needs a keystore of your own:

```bash
keytool -genkeypair -keystore release.jks -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 2048 -validity 10950 \
  -dname "CN=Sawt" -storepass yourpassword -keypass yourpassword

KEYSTORE_PATH=$PWD/release.jks \
STORE_PASSWORD=yourpassword \
KEY_PASSWORD=yourpassword \
./gradlew :app:assembleRelease
```

`./gradlew :app:assembleDebug` builds a debug APK signed with the standard debug key. Its application id is `com.abdullah4xx.sawt.debug`, so it installs beside the release build.

## Checks before opening a pull request

```bash
./gradlew :app:lintRelease
```

CI runs the same lint task on every push and pull request (`.github/workflows/lint.yml`) and a release build (`.github/workflows/build.yml`). Fix lint errors; warnings inherited from the upstream codebase are not a blocker.

## Code style

- Kotlin, Jetpack Compose, Material 3 tokens. Follow the file you are editing rather than reformatting it.
- Interface text goes through `stringResource`. No literal UI strings in Kotlin.
- Anything visual has to work in both directions: Sawt ships English and Arabic with full RTL, so use `start`/`end` padding rather than `left`/`right`.
- Keep the five visual styles working. A component that only looks right in Material 3 is not finished.

## Licence

Sawt is licensed under the **GNU General Public License v3.0 or later**. By contributing you agree that your work is published under the same licence. A distributed build has to publish its source, so keep the Auxio and Inklet notices intact (`LICENSE`, `app/src/main/java/dev/ggoggam/inklet/LICENSE_INKLET.txt`).

---

## العربية

**صوت** مشغّل موسيقى محلي لأندرويد مبني على كود [Auxio](https://github.com/OxygenCobalt/Auxio). البلاغات وطلبات الدمج مرحّب بها.

- **بلاغ الأخطاء:** استخدم [قالب البلاغ](.github/ISSUE_TEMPLATE/bug_report.yml) واذكر رقم الإصدار من **الإعدادات ← حول**، ونوع الجهاز، وإصدار أندرويد.
- **التغييرات الكبيرة** (شاشة جديدة، نمط بصري جديد، مكتبة جديدة) يُفضّل أن تبدأ كبلاغ أو اقتراح، لأن الأنماط الخمسة تشترك في نفس طبقة المكوّنات.
- **الترجمة:** النصوص في `app/src/main/res/values/strings.xml` (إنجليزي) و`values-ar/strings.xml` (عربي)، وكل مفتاح جديد يحتاج النصين.

**البناء:** يحتاج JDK 21 مع `platforms;android-37.0` و`build-tools;37.0.0`، ومفتاح توقيع خاص بك عبر المتغيّرات `KEYSTORE_PATH` و`STORE_PASSWORD` و`KEY_PASSWORD` كما في المثال أعلاه.

**قبل طلب الدمج:** شغّل `./gradlew :app:lintRelease`، والتزم بنصوص `stringResource` وبـ`start`/`end` بدل `left`/`right` حتى يظل الاتجاه العربي سليمًا.

**الرخصة:** المشروع تحت **GPL-3.0**، وأي نسخة موزّعة يجب أن تنشر كودها المصدري مع الحفاظ على إشعارات Auxio وInklet.

(() => {
  const REPO = "abdullah4xx/Sawt";
  const FALLBACK_VERSION = "v1.0.1";
  const RELEASES_URL = `https://github.com/${REPO}/releases/latest`;

  const dict = {
    ar: {
      pageTitle: "صوت (Sawt) — مشغّل موسيقى احترافي لأندرويد",
      navFeatures: "المزايا",
      navBluetooth: "البلوتوث الذكي",
      navQuran: "حماية التلاوات",
      navThemes: "المظهر",
      navDownload: "التحميل",
      langToggle: "English",
      heroBadge: "إصدار مفتوح المصدر • أندرويد 7.0 فأحدث",
      heroTitle: "صوتك ومكتبتك، بهدوء وفخامة.",
      heroLead:
        "مشغّل صوتيات محلي لأندرويد يجمع بين سرعة Media3، وذكاء أجهزة البلوتوث، وحماية التلاوات القرآنية، مع 5 أنماط بصرية أنيقة ودعم كامل للعربية دون أي إعلانات أو تتبّع.",
      ctaDownload: "تحميل أحدث إصدار APK",
      ctaSource: "استعراض الكود على GitHub",
      metaOffline: "يعمل بدون إنترنت أو حساب",
      metaLicense: "رخصة GPL-3.0 الحرة",
      metaUpdates: "تحديث ذاتي موثّق بـ SHA-256",
      statStyles: "5 أنماط بصرية",
      statStylesSub: "فاتحة وداكنة بأيقونات مطابقة",
      statShapes: "14 مجسّم صوتي",
      statShapesSub: "أصلية وبدون شعارات تجارية",
      statBoost: "حتى 300%",
      statBoostSub: "مضاعفة الصوت الذكية",
      statPrivacy: "0 خوادم",
      statPrivacySub: "ملفاتك تبقى على هاتفك فقط",
      showcaseEyebrow: "لقطات حقيقية من التطبيق",
      showcaseTitle: "واجهة مريحة للعين، سريعة بيد واحدة",
      showcaseSub:
        "كل شاشة مصممة لتمنحك تحكمًا فوريًا بمكتبتك وقائمة التشغيل وإعدادات الصوت من غير ازدحام.",
      f1Title: "مكتبة منظّمة بالكامل",
      f1Desc: "أغانٍ وألبومات وفنانون وأنواع وقوائم تشغيل، مع بحث سريع وترتيب وتصفية وإخفاء التبويبات غير المستخدمة.",
      f2Title: "محرّك Media3 احترافي",
      f2Desc: "تشغيل مستقر بالخلفية وشاشة القفل مع انتقال تدريجي، مؤقت نوم، تحكم بالسرعة، وويدجت للشاشة الرئيسية.",
      f3Title: "مضاعفة الصوت الذكية",
      f3Desc: "عند الضغط على رفع الصوت فوق 100% يرتفع المستوى تدريجيًا إلى 150% ثم 200% ثم 300% عند الحاجة.",
      btEyebrow: "Bluetooth Audio Device Intelligence",
      btTitle: "ذكاء متكامل لأجهزة البلوتوث ومجسمات أصلية",
      btDesc:
        "يتعرّف التطبيق على سماعاتك المتصلة ويعرض قراءات البطارية الحقيقية فقط (دون أرقام وهمية) ومعلومات الصوت والترميز مع اختيار تلقائي لأقرب مجسم أصلي.",
      bt1: "قراءات بطارية حقيقية متعددة المصادر (النظام / GATT BAS / بث BLE) مع توضيح حالة التحديث أو عدم الدعم.",
      bt2: "التعرّف التلقائي على شكل الجهاز مع خيار التحديد اليدوي عند تعذّر التعرّف، وحفظ الاسم المخصّص والمفضلة.",
      bt3: "ميزات ذكية: إيقاف واستئناف تلقائي عند الفصل والاتصال، استجابة لمستشعر الأذن، وتنبيهات البطارية المنخفضة.",
      shapeLabels: [
        "لاسلكية مفتوحة", "داخل الأذن", "بدون أعواد", "بأعواد", "مفتوحة بمشبك",
        "رياضية بخطاف", "توصيل عظمي", "رأس كاملة", "على الأذن", "طوق للرقبة",
        "مكبر صوت", "علبة شحن", "علبة بشاشة", "تصميم خاص"
      ],
      quranEyebrow: "ميزة فريدة داخل محرّك التشغيل",
      quranTitle: "حماية التلاوات القرآنية والأذكار",
      quranDesc:
        "أي مقطع يُعرَف بأنه تلاوة قرآنية أو أذان أو رقية أو دعاء أو أذكار لا يُدمج مع غيره ولا يُخفَّض صوته قبل نهايته، حتى لو كان الانتقال التدريجي مفعّلًا.",
      q1: "مُطبَّقة مباشرة داخل محرّك التشغيل وليس مجرد خيار شكلي في الواجهة.",
      q2: "تحترم هدوء الاستماع ووضوح المقاطع من أول ثانية حتى نهايتها.",
      q3: "تعمل تلقائيًا دون أي إعداد إضافي من المستخدم.",
      themesEyebrow: "الهوية البصرية",
      themesTitle: "5 أنماط تصميم وأيقونات تطبيق مطابقة",
      themesDesc:
        "جرّب ألوان الأنماط مباشرة على الصفحة: حبر وورق، ماتيريال 3، زجاج سائل، ضبابي، وNothing OS — كل نمط يأتي بالوضعين الفاتح والداكن وأيقونة إطلاق مطابقة.",
      tInklet: "حبر وورق",
      tMaterial: "ماتيريال 3",
      tLiquid: "زجاج سائل",
      tBlur: "ضبابي",
      tNothing: "Nothing OS",
      bentoEyebrow: "تفاصيل تهمك",
      bentoTitle: "مبني للخصوصية والأداء الحقيقي",
      b1Title: "خصوصية تامة",
      b1Desc: "لا يرفع ملفاتك ولا يطلب حسابًا. يتصل بالإنترنت فقط عند فحص وجود إصدار أحدث على GitHub.",
      b2Title: "تحديث ذاتي آمن",
      b2Desc: "يتحقق تلقائيًا من بصمة SHA-256 وشهادة التوقيع قبل تسليم التحديث لمثبّت أندرويد.",
      b3Title: "عربية أصيلة RTL",
      b3Desc: "تجربة عربية مصاغة بعناية مع اتجاه كامل من اليمين لليسار وإمكانية التبديل اليدوي مع الإنجليزية.",
      b4Title: "بدون أي إعلانات",
      b4Desc: "تجربة صافية وخفيفة تركّز على الاستماع والتحكم دون إزعاج بصري أو استهلاك بطارية غير مبرر.",
      b5Title: "ويدجت أنيق",
      b5Desc: "تحكم بالتشغيل مباشرة من الشاشة الرئيسية مع عرض اسم المقطع والأزرار الأساسية.",
      b6Title: "مفتوح المصدر",
      b6Desc: "الكود الكامل متاح على GitHub تحت رخصة GPL-3.0 مبني على Auxio وInklet وAndroidX Media3.",
      ctaTitle: "جاهز لتجربة صوت؟",
      ctaDesc: "نزّل أحدث إصدار مباشرة من GitHub Releases وثبّته على جهازك الأندرويد في ثوانٍ.",
      verifyPrefix: "أحدث إصدار متاح:",
      verifySuffix: "• ملف APK موقّع وآمن",
      footerRights: "مفتوح المصدر برخصة GPL-3.0 • مبني على Auxio و Inklet",
      footerRepo: "GitHub",
      footerReleases: "الإصدارات",
      footerIssues: "الإبلاغ عن مشكلة"
    },
    en: {
      pageTitle: "Sawt — A clean, intelligent music player for Android",
      navFeatures: "Features",
      navBluetooth: "Bluetooth",
      navQuran: "Recitation Guard",
      navThemes: "Themes",
      navDownload: "Download",
      langToggle: "العربية",
      heroBadge: "Open source • Android 7.0+",
      heroTitle: "Your library, calm and refined.",
      heroLead:
        "A local-first Android music player combining Media3 playback, Bluetooth Audio Device Intelligence, a Quran recitation safeguard, and five cohesive visual styles—with zero ads or tracking.",
      ctaDownload: "Download Latest APK",
      ctaSource: "View Source on GitHub",
      metaOffline: "Works offline, no account",
      metaLicense: "GPL-3.0 Free Software",
      metaUpdates: "SHA-256 verified self-updates",
      statStyles: "5 visual styles",
      statStylesSub: "Light & dark with matching icons",
      statShapes: "14 device visuals",
      statShapesSub: "Original, brand-free hardware art",
      statBoost: "Up to 300%",
      statBoostSub: "Smart volume boost",
      statPrivacy: "0 servers",
      statPrivacySub: "Your audio stays on your phone",
      showcaseEyebrow: "Real app screenshots",
      showcaseTitle: "Calm to look at, effortless one-handed",
      showcaseSub:
        "Every screen is tuned for quick access to your library, queue, and audio controls without clutter.",
      f1Title: "Complete local library",
      f1Desc: "Songs, albums, artists, genres, and playlists with instant search, sorting, filtering, and customizable tabs.",
      f2Title: "Rock-solid Media3 engine",
      f2Desc: "Background playback, lock-screen controls, crossfade, sleep timer, playback speed, and a home-screen widget.",
      f3Title: "Smart volume boost",
      f3Desc: "Press volume up beyond 100% to step cleanly through 150%, 200%, and 300% whenever tracks are mastered quietly.",
      btEyebrow: "Bluetooth Audio Device Intelligence",
      btTitle: "Smart device telemetry & original visuals",
      btDesc:
        "Detects connected audio hardware, reads real multi-source battery data honestly (never fabricated), inspects active audio capabilities, and pairs each device with a tailored original shape.",
      bt1: "Multi-source battery reporting (OS/HFP, GATT BAS, BLE advertisements) with clear timestamps and honest status.",
      bt2: "Automatic hardware-shape matching with manual selection when unknown, plus custom naming and favorites.",
      bt3: "Smart controls: auto play/pause on connect & disconnect, wear-sensor response, and low-battery alerts.",
      shapeLabels: [
        "Open-fit TWS", "In-ear TWS", "Stemless buds", "Stem earbuds", "Open-ear clip",
        "Sport ear-hook", "Bone conduction", "Over-ear", "On-ear", "Neckband",
        "BT Speaker", "Charging case", "Display case", "Specialty"
      ],
      quranEyebrow: "Engine-level safeguard",
      quranTitle: "Quran Recitation Safeguard",
      quranDesc:
        "Tracks recognized as Quran recitation, adhan, ruqyah, dua, or adhkar are never crossfaded, overlapped, or faded out early—regardless of your crossfade setting.",
      q1: "Enforced inside the playback engine itself, not merely hidden in the UI.",
      q2: "Preserves every word from the opening breath to the closing silence.",
      q3: "Runs automatically with zero configuration needed.",
      themesEyebrow: "Visual craft",
      themesTitle: "5 visual styles with matching app icons",
      themesDesc:
        "Preview the palette directly on this page: Inklet, Material 3, Liquid Glass, Blur, and Nothing OS—each crafted in light and dark with a matching launcher icon.",
      tInklet: "Inklet",
      tMaterial: "Material 3",
      tLiquid: "Liquid Glass",
      tBlur: "Blur",
      tNothing: "Nothing OS",
      bentoEyebrow: "Built properly",
      bentoTitle: "Private, verified, and open source",
      b1Title: "Privacy first",
      b1Desc: "No uploads, no accounts, no analytics. Network access is used solely to check GitHub for newer releases.",
      b2Title: "Verified self-updates",
      b2Desc: "Checks both the GitHub SHA-256 digest and the signing certificate before handing an APK to Android.",
      b3Title: "Native Arabic & English",
      b3Desc: "Full right-to-left Arabic localization and clean English copy with manual switching anytime.",
      b4Title: "Zero ads or bloat",
      b4Desc: "Focused entirely on listening, clean motion, and respecting your battery.",
      b5Title: "Home-screen widget",
      b5Desc: "See the active track and control playback directly from your launcher.",
      b6Title: "Open source",
      b6Desc: "GPL-3.0 source available on GitHub, built on Auxio, Inklet, and AndroidX Media3.",
      ctaTitle: "Ready to try Sawt?",
      ctaDesc: "Download the latest signed APK straight from GitHub Releases and install it in seconds.",
      verifyPrefix: "Latest release:",
      verifySuffix: "• Signed & verified APK",
      footerRights: "Open source under GPL-3.0 • Built on Auxio & Inklet",
      footerRepo: "GitHub",
      footerReleases: "Releases",
      footerIssues: "Issues"
    }
  };

  let currentLang = localStorage.getItem("sawt_lang") || "ar";
  let latestVersion = FALLBACK_VERSION;
  let latestDownloadUrl = RELEASES_URL;

  function applyLanguage(lang) {
    currentLang = dict[lang] ? lang : "ar";
    localStorage.setItem("sawt_lang", currentLang);
    const t = dict[currentLang];

    document.documentElement.lang = currentLang;
    document.documentElement.dir = currentLang === "ar" ? "rtl" : "ltr";
    document.title = t.pageTitle;

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      if (t[key]) el.textContent = t[key];
    });

    const shapesContainer = document.getElementById("shape-chips");
    if (shapesContainer) {
      shapesContainer.innerHTML = "";
      t.shapeLabels.forEach((label) => {
        const span = document.createElement("span");
        span.className = "chip";
        span.textContent = label;
        shapesContainer.appendChild(span);
      });
    }

    updateReleaseLabels();
  }

  function updateReleaseLabels() {
    const t = dict[currentLang];
    const verEl = document.getElementById("release-version");
    if (verEl) {
      verEl.textContent = `${t.verifyPrefix} ${latestVersion} ${t.verifySuffix}`;
    }
    document.querySelectorAll("[data-release-link]").forEach((link) => {
      link.setAttribute("href", latestDownloadUrl);
    });
  }

  async function fetchLatestRelease() {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" }
      });
      if (!res.ok) return;
      const data = await res.json();
      if (data.tag_name) latestVersion = data.tag_name;
      const apk = (data.assets || []).find((a) =>
        typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk")
      );
      latestDownloadUrl = (apk && apk.browser_download_url) || data.html_url || RELEASES_URL;
      updateReleaseLabels();
    } catch {
      // Keep graceful static fallback URL and version label
    }
  }

  function setupStylePreview() {
    const pills = document.querySelectorAll(".style-pill");
    pills.forEach((pill) => {
      pill.addEventListener("click", () => {
        const style = pill.getAttribute("data-style-target");
        document.body.setAttribute("data-style", style);
        pills.forEach((p) => p.classList.toggle("active", p === pill));
      });
    });
  }

  function setupReveal() {
    const items = document.querySelectorAll(".reveal");
    if (!("IntersectionObserver" in window)) {
      items.forEach((el) => el.classList.add("visible"));
      return;
    }
    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("visible");
            io.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.14 }
    );
    items.forEach((el) => io.observe(el));
  }

  document.addEventListener("DOMContentLoaded", () => {
    const langBtn = document.getElementById("lang-toggle");
    if (langBtn) {
      langBtn.addEventListener("click", () => {
        applyLanguage(currentLang === "ar" ? "en" : "ar");
      });
    }
    applyLanguage(currentLang);
    setupStylePreview();
    setupReveal();
    fetchLatestRelease();
  });
})();

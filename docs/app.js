(() => {
  const REPO = "abdullah4xx/Sawt";
  const RELEASES = `https://github.com/${REPO}/releases/latest`;

  const dict = {
    ar: {
      title: "صوت",
      lead: "مشغّل موسيقى محلي لأندرويد، من غير حساب ولا إعلانات.",
      t1: "بلوتوث",
      t2: "حماية التلاوات",
      t3: "خمسة أنماط",
      ctaDownload: 'تحميل <span class="ltr">APK</span>',
      ctaSource: "الكود",
      download: "تحميل",
      shotsLabel: "من التطبيق",
      license: 'رخصة <span class="ltr">GPL-3.0</span>',
      credits: 'مبني على <span class="ltr">Auxio</span> و<span class="ltr">Inklet</span>',
      docTitle: "صوت — مشغّل موسيقى لأندرويد",
    },
    en: {
      title: "Sawt",
      lead: "A local music player for Android. No account, no ads.",
      t1: "Bluetooth",
      t2: "Quran safeguard",
      t3: "five styles",
      ctaDownload: "Download APK",
      ctaSource: "Source",
      download: "Download",
      shotsLabel: "From the app",
      license: "GPL-3.0 licence",
      credits: "built on Auxio and Inklet",
      docTitle: "Sawt — a music player for Android",
    },
  };

  /* ---------- language ---------- */

  const langButton = document.getElementById("lang");

  function applyLanguage(lang) {
    const strings = dict[lang];
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === "ar" ? "rtl" : "ltr";
    document.title = strings.docTitle;
    document.querySelectorAll("[data-i18n]").forEach((node) => {
      const value = strings[node.dataset.i18n];
      if (value) node.innerHTML = value;
    });
    langButton.textContent = lang === "ar" ? "EN" : "ع";
    try {
      localStorage.setItem("sawt-lang", lang);
    } catch (_) {}
    drawAll();
  }

  langButton.addEventListener("click", () => {
    applyLanguage(document.documentElement.lang === "ar" ? "en" : "ar");
  });

  /* ---------- chalk drawing ---------- */

  const SVG_NS = "http://www.w3.org/2000/svg";
  const chalk = "#f2f2ec";
  const chalkDim = "#8f8f88";

  function clearSvg(host) {
    host.querySelectorAll(":scope > .rough-svg").forEach((node) => node.remove());
  }

  function newSvg(host, width, height) {
    const svg = document.createElementNS(SVG_NS, "svg");
    svg.setAttribute("class", "rough-svg");
    svg.setAttribute("width", String(width));
    svg.setAttribute("height", String(height));
    svg.setAttribute("aria-hidden", "true");
    host.prepend(svg);
    return svg;
  }

  function drawAll() {
    if (typeof rough === "undefined") return;

    document.querySelectorAll('[data-rough="rect"]').forEach((host) => {
      const width = host.clientWidth;
      const height = host.clientHeight;
      if (!width || !height) return;
      clearSvg(host);
      const svg = newSvg(host, width, height);
      const filled = host.classList.contains("solid");
      svg.appendChild(
        rough.svg(svg).rectangle(1, 1, width - 2, height - 2, {
          roughness: 1.4,
          bowing: 1.1,
          stroke: chalk,
          strokeWidth: 1.2,
          fill: filled ? chalk : undefined,
          fillStyle: "solid",
        }),
      );
    });

    document.querySelectorAll('[data-rough="frame"]').forEach((host) => {
      const width = host.clientWidth;
      const height = host.clientHeight;
      if (!width || !height) return;
      clearSvg(host);
      const svg = newSvg(host, width, height);
      svg.appendChild(
        rough.svg(svg).rectangle(1, 1, width - 2, height - 2, {
          roughness: 1.8,
          bowing: 1.6,
          stroke: chalk,
          strokeWidth: 1.1,
        }),
      );
    });

    document.querySelectorAll('[data-rough="rule"]').forEach((host) => {
      const width = host.clientWidth;
      const height = host.clientHeight || 8;
      if (!width) return;
      clearSvg(host);
      const svg = newSvg(host, width, height);
      svg.appendChild(
        rough.svg(svg).line(2, height / 2, width - 2, height / 2, {
          roughness: 2.2,
          bowing: 1.4,
          stroke: chalkDim,
          strokeWidth: 1,
        }),
      );
    });
  }

  /* ---------- rules between sections ---------- */

  const bar = document.querySelector(".bar");
  if (bar) {
    const rule = document.createElement("div");
    rule.className = "rule";
    rule.dataset.rough = "rule";
    bar.after(rule);
  }
  const footer = document.querySelector("footer");
  if (footer) {
    const rule = document.createElement("div");
    rule.className = "rule";
    rule.dataset.rough = "rule";
    footer.before(rule);
  }

  /* ---------- latest version ---------- */

  fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
    headers: { Accept: "application/vnd.github+json" },
  })
    .then((response) => (response.ok ? response.json() : null))
    .then((release) => {
      if (release && release.tag_name) {
        document.getElementById("version").textContent = release.tag_name;
      }
    })
    .catch(() => {});

  /* ---------- start ---------- */

  let saved = "ar";
  try {
    saved = localStorage.getItem("sawt-lang") || "ar";
  } catch (_) {}
  applyLanguage(saved);

  let pending;
  window.addEventListener("resize", () => {
    clearTimeout(pending);
    pending = setTimeout(drawAll, 120);
  });
  if (document.fonts && document.fonts.ready) {
    document.fonts.ready.then(drawAll);
  }
  window.addEventListener("load", drawAll);
})();

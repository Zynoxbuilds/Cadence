/**
 * Single configuration block — update `githubRepo` (e.g. "ayushdev677/cadence")
 * once your GitHub repository and first release are published.
 */
const CADENCE_CONFIG = {
  githubRepo: "Zynoxbuilds/Cadence", // Example: "ayushdev677/cadence"
  fallbackVersion: "1.0.0",
  fallbackApkSize: "Android APK",
  fallbackSha256: "Published alongside each GitHub Release",
  upiId: "ayush..badmosh@fam",
  upiPayeeName: "Ayush",
  upiNote: "Support Cadence",
  playConsoleGoalInr: 2100,
  playConsoleRaisedInr: 0, // Update manually as voluntary tips arrive
  supportEmail: "ayushdev677@gmail.com"
};

const LEGAL_COPY = {
  privacy: {
    title: "Privacy Policy",
    updated: "December 2026",
    sections: [
      {
        heading: "What stays on your device",
        body: "Device screen-time stats (Usage Access), read-only calendar Focus Block scans, Session Stamp photos, audio mix settings, and quiet reminder schedules stay locally on your device."
      },
      {
        heading: "What syncs to your account",
        body: "When signed in with Google, Cadence stores your profile preferences, subjects, tasks, focus sessions, schedules, achievements, and optional Focus Room or Duo streak state in your Firebase database so progress persists across reinstalls."
      },
      {
        heading: "Optional permissions",
        body: "Every Android permission in Cadence is optional. Core focus timing, ambient soundscapes, tasks, and local progress work without granting Usage Access, Accessibility Shield, Calendar, Notifications, or Camera."
      },
      {
        heading: "Updates & voluntary support",
        body: "Update checks read public GitHub Releases metadata over HTTPS without sending personal data. Optional UPI tips happen directly inside your own UPI app — Cadence never sees or stores payment details."
      },
      {
        heading: "Zero ads or data brokers",
        body: "Cadence never sells personal information, never embeds ad trackers, and never builds behavioral advertising profiles."
      }
    ]
  },
  terms: {
    title: "Terms of Use",
    updated: "December 2026",
    sections: [
      {
        heading: "Personal wellbeing tool",
        body: "Cadence is designed to support calmer study and focus habits. It is not medical, therapeutic, or clinical advice."
      },
      {
        heading: "Fair use",
        body: "Please use Focus Rooms, Duo Streaks, and study tools respectfully. Do not abuse public spaces or attempt to bypass security protections."
      },
      {
        heading: "Your data controls",
        body: "You can export a portable JSON copy of your records, clear local Session Stamp photos, revoke any optional permission, or permanently delete your account data anytime inside Cadence."
      },
      {
        heading: "Direct releases",
        body: "APK downloads hosted on GitHub Releases are verified by SHA-256 checksum and Android package signing so updates install cleanly over previous versions."
      }
    ]
  }
};

const ALLOWED_GITHUB_HOSTS = new Set([
  "github.com",
  "www.github.com",
  "objects.githubusercontent.com",
  "github-releases.githubusercontent.com"
]);

function isTrustedGitHubUrl(raw) {
  try {
    const parsed = new URL(raw);
    return parsed.protocol === "https:" && ALLOWED_GITHUB_HOSTS.has(parsed.hostname.toLowerCase());
  } catch {
    return false;
  }
}

function buildUpiUri(amountInr) {
  const params = new URLSearchParams({
    pa: CADENCE_CONFIG.upiId,
    pn: CADENCE_CONFIG.upiPayeeName,
    cu: "INR",
    tn: CADENCE_CONFIG.upiNote
  });
  if (Number.isInteger(amountInr) && amountInr >= 1 && amountInr <= 100000) {
    params.set("am", `${amountInr}.00`);
  }
  return `upi://pay?${params.toString().replace(/\+/g, "%20")}`;
}

function formatBytesToMb(bytes) {
  if (!bytes || bytes <= 0) return CADENCE_CONFIG.fallbackApkSize;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB APK`;
}

let toastTimer = null;
function showToast(message) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = message;
  el.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add("hidden"), 2600);
}

async function copyText(text, successMsg) {
  try {
    await navigator.clipboard.writeText(text);
    showToast(successMsg);
  } catch {
    const temp = document.createElement("textarea");
    temp.value = text;
    document.body.appendChild(temp);
    temp.select();
    document.execCommand("copy");
    document.body.removeChild(temp);
    showToast(successMsg);
  }
}

/* --- Daylight / Focus Room Theme Toggle --- */
function initTheme() {
  const root = document.documentElement;
  const btn = document.getElementById("themeToggle");
  const label = document.getElementById("themeToggleLabel");
  const saved = localStorage.getItem("cadence_site_theme");
  const preferred = saved || (window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");

  const apply = (mode) => {
    root.setAttribute("data-theme", mode);
    if (label) label.textContent = mode === "dark" ? "Daylight" : "Focus Room";
  };
  apply(preferred);

  btn?.addEventListener("click", () => {
    const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
    apply(next);
    localStorage.setItem("cadence_site_theme", next);
  });
}

/* --- Ambient Floating Botanical Pollen Canvas --- */
function initPollenCanvas() {
  const canvas = document.getElementById("pollenCanvas");
  if (!canvas || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
  const ctx = canvas.getContext("2d");
  if (!ctx) return;

  let w = 0;
  let h = 0;
  const resize = () => {
    w = canvas.width = window.innerWidth;
    h = canvas.height = window.innerHeight;
  };
  resize();
  window.addEventListener("resize", resize);

  const count = Math.min(34, Math.max(16, Math.floor(window.innerWidth / 44)));
  const particles = Array.from({ length: count }, (_, idx) => ({
    x: Math.random() * w,
    y: Math.random() * h,
    r: 1.4 + Math.random() * 2.4,
    vx: (Math.random() - 0.5) * 0.24,
    vy: -0.15 - Math.random() * 0.28,
    alpha: 0.16 + Math.random() * 0.32,
    warm: idx % 4 === 0
  }));

  const tick = () => {
    const isDark = document.documentElement.getAttribute("data-theme") === "dark";
    ctx.clearRect(0, 0, w, h);
    for (const p of particles) {
      p.x += p.vx;
      p.y += p.vy;
      if (p.y < -12) {
        p.y = h + 12;
        p.x = Math.random() * w;
      }
      if (p.x < -12) p.x = w + 12;
      if (p.x > w + 12) p.x = -12;

      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
      if (p.warm) {
        ctx.fillStyle = isDark ? `rgba(221,165,111,${p.alpha})` : `rgba(179,107,48,${p.alpha * 0.7})`;
      } else {
        ctx.fillStyle = isDark ? `rgba(125,194,162,${p.alpha})` : `rgba(45,106,82,${p.alpha * 0.75})`;
      }
      ctx.fill();
    }
    requestAnimationFrame(tick);
  };
  requestAnimationFrame(tick);
}

/* --- Scroll Progress & Stagger Reveals --- */
function initScrollEffects() {
  const bar = document.getElementById("scrollProgress");
  window.addEventListener("scroll", () => {
    const doc = document.documentElement;
    const max = doc.scrollHeight - doc.clientHeight;
    const pct = max > 0 ? (doc.scrollTop / max) * 100 : 0;
    if (bar) bar.style.width = `${pct}%`;
  }, { passive: true });

  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("visible");
          observer.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.14 }
  );
  document.querySelectorAll(".reveal").forEach((el) => observer.observe(el));

  // Animate Play Console goal bar once scrolled into view
  const goalFill = document.getElementById("goalFill");
  const goalLabel = document.getElementById("goalLabel");
  const goalBar = document.getElementById("goalProgressBar");
  if (goalFill && goalLabel && goalBar) {
    const pct = Math.min(100, Math.max(0, (CADENCE_CONFIG.playConsoleRaisedInr / CADENCE_CONFIG.playConsoleGoalInr) * 100));
    goalLabel.textContent = `₹${CADENCE_CONFIG.playConsoleRaisedInr.toLocaleString("en-IN")} / ₹${CADENCE_CONFIG.playConsoleGoalInr.toLocaleString("en-IN")}`;
    goalBar.setAttribute("aria-valuenow", String(CADENCE_CONFIG.playConsoleRaisedInr));
    const goalObserver = new IntersectionObserver((entries) => {
      if (entries.some((e) => e.isIntersecting)) {
        goalFill.style.width = `${Math.max(pct, CADENCE_CONFIG.playConsoleRaisedInr > 0 ? 4 : 0)}%`;
        goalObserver.disconnect();
      }
    }, { threshold: 0.35 });
    goalObserver.observe(goalBar);
  }
}

/* --- Subtle Pointer Spotlight on Cards --- */
function initSpotlightCards() {
  document.querySelectorAll(".spotlight-card").forEach((card) => {
    card.addEventListener("pointermove", (e) => {
      const rect = card.getBoundingClientRect();
      card.style.setProperty("--mx", `${e.clientX - rect.left}px`);
      card.style.setProperty("--my", `${e.clientY - rect.top}px`);
    });
  });
}

/* --- Whisper-Soft Web Audio Synthesizer for Live Orb Demo --- */
function createCadenceWebAudio() {
  const STORAGE_KEY = "cadence_site_sound_muted";
  let ctx = null;
  let muted = false;
  try {
    muted = localStorage.getItem(STORAGE_KEY) === "true";
  } catch {
    muted = false;
  }

  const ensureContext = () => {
    if (muted) return null;
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return null;
    if (!ctx) {
      try {
        ctx = new AudioCtx();
      } catch {
        return null;
      }
    }
    if (ctx.state === "suspended") {
      ctx.resume().catch(() => {});
    }
    return ctx;
  };

  const playNote = (c, freq, delaySec, durationSec, peakGain, endFreq = null) => {
    const t0 = c.currentTime + delaySec;
    const osc = c.createOscillator();
    const gain = c.createGain();
    osc.type = "sine";
    osc.frequency.setValueAtTime(freq, t0);
    if (endFreq !== null) {
      osc.frequency.exponentialRampToValueAtTime(Math.max(40, endFreq), t0 + durationSec);
    }
    gain.gain.setValueAtTime(0.0001, t0);
    gain.gain.linearRampToValueAtTime(peakGain, t0 + 0.012);
    gain.gain.exponentialRampToValueAtTime(0.0001, t0 + durationSec);
    osc.connect(gain);
    gain.connect(c.destination);
    osc.start(t0);
    osc.stop(t0 + durationSec + 0.03);
  };

  return {
    isMuted: () => muted,
    setMuted: (next) => {
      muted = Boolean(next);
      try {
        localStorage.setItem(STORAGE_KEY, String(muted));
      } catch {
        // Ignore storage restrictions
      }
    },
    unlock: () => {
      ensureContext();
    },
    playStart: () => {
      const c = ensureContext();
      if (!c) return;
      // Warm rising fifth (D4 -> A4)
      playNote(c, 293.66, 0, 0.34, 0.085);
      playNote(c, 440.0, 0.1, 0.42, 0.09);
    },
    playPause: () => {
      const c = ensureContext();
      if (!c) return;
      // Gentle downward sigh (E4 -> C#4)
      playNote(c, 329.63, 0, 0.24, 0.06, 277.18);
    },
    playResume: () => {
      const c = ensureContext();
      if (!c) return;
      // Subtle upward pulse (C#4 -> E4)
      playNote(c, 277.18, 0, 0.22, 0.065, 329.63);
    },
    playTick: (soft = false) => {
      if (!ctx || ctx.state !== "running" || muted) return;
      playNote(ctx, soft ? 740 : 880, 0, 0.045, soft ? 0.018 : 0.04);
    },
    playComplete: () => {
      const c = ensureContext();
      if (!c) return;
      // Warm singing-bowl triad (A3 + E4 + A4)
      playNote(c, 220.0, 0, 1.85, 0.095);
      playNote(c, 329.63, 0.04, 1.55, 0.05);
      playNote(c, 440.0, 0.08, 1.25, 0.035);
    },
    playGlassPing: () => {
      const c = ensureContext();
      if (!c) return;
      playNote(c, 1174.66, 0, 0.24, 0.045);
      playNote(c, 2349.32, 0, 0.14, 0.012);
    }
  };
}

let cadenceAudio = null;

/* --- Live Interactive Focus Timer Orb Demo --- */
function initFocusDemo() {
  const timeEl = document.getElementById("demoTimeDisplay");
  const captionEl = document.getElementById("demoCaption");
  const badgeEl = document.getElementById("demoStatusBadge");
  const ringEl = document.getElementById("orbProgress");
  const haloEl = document.getElementById("orbHalo");
  const startBtn = document.getElementById("demoStartBtn");
  const resetBtn = document.getElementById("demoResetBtn");
  const soundBtn = document.getElementById("demoSoundToggle");
  const chips = document.querySelectorAll(".timer-card .chip");
  if (!timeEl || !ringEl || !startBtn || !resetBtn) return;

  cadenceAudio = createCadenceWebAudio();
  const syncSoundButton = () => {
    if (!soundBtn || !cadenceAudio) return;
    const isMuted = cadenceAudio.isMuted();
    soundBtn.classList.toggle("muted", isMuted);
    soundBtn.setAttribute("aria-pressed", String(!isMuted));
    soundBtn.setAttribute("aria-label", isMuted ? "Unmute timer sounds" : "Mute timer sounds");
  };
  syncSoundButton();

  soundBtn?.addEventListener("click", () => {
    if (!cadenceAudio) return;
    const nextMuted = !cadenceAudio.isMuted();
    cadenceAudio.setMuted(nextMuted);
    syncSoundButton();
    if (!nextMuted) {
      cadenceAudio.unlock();
      cadenceAudio.playGlassPing();
    }
  });

  const circumference = 2 * Math.PI * 102;
  let totalSec = 15 * 60;
  let remainingSec = totalSec;
  let timerId = null;

  const render = () => {
    const mins = Math.floor(remainingSec / 60);
    const secs = remainingSec % 60;
    timeEl.textContent = `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
    const frac = totalSec > 0 ? remainingSec / totalSec : 1;
    ringEl.style.strokeDashoffset = String(circumference * (1 - frac));
  };

  const pause = (silent = false) => {
    const wasRunning = Boolean(timerId);
    clearInterval(timerId);
    timerId = null;
    startBtn.textContent = remainingSec === totalSec ? "Start focus" : "Resume";
    if (badgeEl) badgeEl.textContent = remainingSec === 0 ? "Complete" : "Paused";
    haloEl?.classList.remove("breathing");
    if (!silent && wasRunning && remainingSec > 0) {
      cadenceAudio?.playPause();
    }
  };

  const start = () => {
    const isResume = remainingSec > 0 && remainingSec < totalSec;
    if (remainingSec <= 0) remainingSec = totalSec;
    startBtn.textContent = "Pause";
    if (badgeEl) badgeEl.textContent = "Focusing";
    if (captionEl) captionEl.textContent = "Breathe slowly · stay here";
    haloEl?.classList.add("breathing");
    if (isResume) {
      cadenceAudio?.playResume();
    } else {
      cadenceAudio?.playStart();
    }
    timerId = setInterval(() => {
      remainingSec = Math.max(0, remainingSec - 1);
      render();
      if (remainingSec === 0) {
        pause(true);
        cadenceAudio?.playComplete();
        if (captionEl) captionEl.textContent = "Quiet chime · session done";
        showToast("Demo focus block complete.");
      }
    }, 1000);
  };

  startBtn.addEventListener("click", () => (timerId ? pause(false) : start()));
  resetBtn.addEventListener("click", () => {
    pause(true);
    remainingSec = totalSec;
    if (badgeEl) badgeEl.textContent = "Ready";
    if (captionEl) captionEl.textContent = "Deep Study · Calm Breath";
    cadenceAudio?.unlock();
    cadenceAudio?.playTick(false);
    render();
  });

  chips.forEach((chip) => {
    chip.addEventListener("pointerenter", () => {
      cadenceAudio?.playTick(true);
    });
    chip.addEventListener("click", () => {
      pause(true);
      chips.forEach((c) => c.classList.remove("active"));
      chip.classList.add("active");
      totalSec = Number(chip.getAttribute("data-minutes") || "15") * 60;
      remainingSec = totalSec;
      if (badgeEl) badgeEl.textContent = "Ready";
      if (captionEl) captionEl.textContent = totalSec === 300 ? "Gentle 5m Starter" : "Deep Study · Calm Breath";
      cadenceAudio?.unlock();
      cadenceAudio?.playTick(false);
      render();
    });
  });

  render();
}

/* --- GitHub Releases Live Sync --- */
async function initReleasesSync() {
  const versionEl = document.getElementById("releaseVersion");
  const sizeEl = document.getElementById("releaseSize");
  const shaEl = document.getElementById("releaseSha");
  const heroBadge = document.getElementById("heroVersionBadge");
  const heroSize = document.getElementById("heroSizeMeta");
  const noteEl = document.getElementById("releaseStatusNote");
  const mainBtn = document.getElementById("mainApkDownloadBtn");
  const mainBtnLabel = document.getElementById("mainApkBtnLabel");
  const releasesBtn = document.getElementById("releasesPageBtn");
  const copyShaBtn = document.getElementById("copyShaBtn");

  let activeSha = "";

  copyShaBtn?.addEventListener("click", () => {
    if (!activeSha) {
      showToast("Checksum appears once a GitHub Release is linked.");
      return;
    }
    copyText(activeSha, "SHA-256 checksum copied.");
  });

  const slug = CADENCE_CONFIG.githubRepo.trim();
  const validSlug = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/.test(slug);

  if (!validSlug) {
    if (versionEl) versionEl.textContent = `v${CADENCE_CONFIG.fallbackVersion}`;
    if (sizeEl) sizeEl.textContent = CADENCE_CONFIG.fallbackApkSize;
    mainBtn?.addEventListener("click", (e) => {
      e.preventDefault();
      showToast("Add your GitHub repo in website/app.js to activate direct downloads.");
    });
    releasesBtn?.addEventListener("click", (e) => {
      e.preventDefault();
      showToast("Add your GitHub repo in website/app.js to open Release Notes.");
    });
    return;
  }

  const fallbackReleasesUrl = `https://github.com/${slug}/releases/latest`;
  if (mainBtn) mainBtn.href = fallbackReleasesUrl;
  if (releasesBtn) releasesBtn.href = fallbackReleasesUrl;
  if (noteEl) noteEl.textContent = `Connected to github.com/${slug}`;

  try {
    const res = await fetch(`https://api.github.com/repos/${slug}/releases/latest`, {
      headers: { Accept: "application/vnd.github+json" }
    });
    if (!res.ok) return;
    const data = await res.json();
    if (data.draft || data.prerelease) return;

    const tag = String(data.tag_name || CADENCE_CONFIG.fallbackVersion).replace(/^v/i, "");
    if (versionEl) versionEl.textContent = `v${tag}`;
    if (heroBadge) heroBadge.textContent = `Android APK · v${tag} · Zero Ads`;

    const assets = Array.isArray(data.assets) ? data.assets : [];
    const apk = assets.find((a) => String(a.name || "").toLowerCase().endsWith(".apk") && isTrustedGitHubUrl(a.browser_download_url));
    if (apk && mainBtn) {
      mainBtn.href = apk.browser_download_url;
      const prettySize = formatBytesToMb(apk.size);
      if (sizeEl) sizeEl.textContent = prettySize;
      if (heroSize) heroSize.textContent = prettySize;
      if (mainBtnLabel) mainBtnLabel.textContent = `Download v${tag} APK`;
    }

    if (isTrustedGitHubUrl(data.html_url) && releasesBtn) {
      releasesBtn.href = data.html_url;
    }

    const bodyText = String(data.body || "");
    const shaMatch = bodyText.match(/[a-fA-F0-9]{64}/);
    if (shaMatch && shaEl) {
      activeSha = shaMatch[0];
      shaEl.textContent = activeSha;
    }
    if (noteEl) {
      const dateStr = data.published_at ? String(data.published_at).slice(0, 10) : "latest";
      noteEl.textContent = `Synced live from GitHub Releases · updated ${dateStr}`;
    }
  } catch {
    if (noteEl) noteEl.textContent = `Offline preview · download directly from github.com/${slug}`;
  }
}

/* --- Donation Center (UPI QR + Deep Link + Copy) --- */
function initDonationCenter() {
  const chips = document.querySelectorAll(".amount-chip");
  const customWrap = document.getElementById("customAmountWrap");
  const customInput = document.getElementById("customAmountInput");
  const customError = document.getElementById("customAmountError");
  const payBtn = document.getElementById("upiPayBtn");
  const payLabel = document.getElementById("upiPayLabel");
  const copyMain = document.getElementById("copyUpiBtnMain");
  const copyPill = document.getElementById("upiPillCopy");

  let selectedAmount = 99;
  let useCustom = false;

  const updateLink = () => {
    let validAmount = selectedAmount;
    if (useCustom) {
      const raw = customInput ? customInput.value.trim() : "";
      const parsed = Number(raw);
      if (raw && (!Number.isInteger(parsed) || parsed < 1 || parsed > 100000)) {
        customError?.classList.remove("hidden");
        validAmount = null;
      } else {
        customError?.classList.add("hidden");
        validAmount = raw ? parsed : null;
      }
    } else {
      customError?.classList.add("hidden");
    }

    if (payBtn) payBtn.href = buildUpiUri(validAmount);
    if (payLabel) {
      payLabel.textContent = validAmount ? `Open UPI App · ₹${validAmount}` : "Open UPI App";
    }
  };

  chips.forEach((chip) => {
    chip.addEventListener("click", () => {
      chips.forEach((c) => c.classList.remove("active"));
      chip.classList.add("active");
      const val = chip.getAttribute("data-amount");
      if (val === "custom") {
        useCustom = true;
        customWrap?.classList.remove("hidden");
        customInput?.focus();
      } else {
        useCustom = false;
        selectedAmount = Number(val);
        customWrap?.classList.add("hidden");
      }
      updateLink();
    });
  });

  customInput?.addEventListener("input", updateLink);
  payBtn?.addEventListener("click", (e) => {
    if (useCustom && customInput && customInput.value.trim()) {
      const parsed = Number(customInput.value.trim());
      if (!Number.isInteger(parsed) || parsed < 1 || parsed > 100000) {
        e.preventDefault();
        customError?.classList.remove("hidden");
      }
    }
  });

  const handleCopy = () => {
    cadenceAudio?.playGlassPing();
    copyText(CADENCE_CONFIG.upiId, `Copied UPI ID: ${CADENCE_CONFIG.upiId}`);
  };
  copyMain?.addEventListener("click", handleCopy);
  copyPill?.addEventListener("click", handleCopy);

  updateLink();
}

/* --- Modals (Privacy / Terms / QR Zoom) --- */
function initModals() {
  const legalModal = document.getElementById("legalModal");
  const legalTitle = document.getElementById("legalModalTitle");
  const legalBody = document.getElementById("legalModalBody");
  const closeLegal = document.getElementById("closeLegalModal");

  const openLegal = (key) => {
    const doc = LEGAL_COPY[key];
    if (!doc || !legalModal || !legalTitle || !legalBody) return;
    legalTitle.textContent = `${doc.title} · ${doc.updated}`;
    legalBody.innerHTML = "";
    doc.sections.forEach((sec) => {
      const sectionEl = document.createElement("section");
      const h4 = document.createElement("h4");
      h4.textContent = sec.heading;
      const p = document.createElement("p");
      p.textContent = sec.body;
      sectionEl.appendChild(h4);
      sectionEl.appendChild(p);
      legalBody.appendChild(sectionEl);
    });
    legalModal.classList.remove("hidden");
  };

  document.getElementById("openPrivacyBtn")?.addEventListener("click", () => openLegal("privacy"));
  document.getElementById("footerPrivacyBtn")?.addEventListener("click", () => openLegal("privacy"));
  document.getElementById("openTermsBtn")?.addEventListener("click", () => openLegal("terms"));
  document.getElementById("footerTermsBtn")?.addEventListener("click", () => openLegal("terms"));
  closeLegal?.addEventListener("click", () => legalModal?.classList.add("hidden"));
  legalModal?.addEventListener("click", (e) => {
    if (e.target === legalModal) legalModal.classList.add("hidden");
  });

  const qrModal = document.getElementById("qrModal");
  document.getElementById("qrZoomTrigger")?.addEventListener("click", () => qrModal?.classList.remove("hidden"));
  document.getElementById("closeQrModal")?.addEventListener("click", () => qrModal?.classList.add("hidden"));
  qrModal?.addEventListener("click", (e) => {
    if (e.target === qrModal) qrModal.classList.add("hidden");
  });

  window.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      legalModal?.classList.add("hidden");
      qrModal?.classList.add("hidden");
    }
  });
}

document.addEventListener("DOMContentLoaded", () => {
  initTheme();
  initPollenCanvas();
  initScrollEffects();
  initSpotlightCards();
  initFocusDemo();
  initReleasesSync();
  initDonationCenter();
  initModals();
});

# Cadence Download Website, Update Checker & Donation Center

A cohesive $0 launch kit for **Cadence** combining a richly animated static download website ready for GitHub Pages, a safe GitHub Releases update checker with a calm in-app prompt, and a unified **Donation Center** in both the app and the website powered by your cropped UPI QR code and `ayush..badmosh@fam`.

### User Review & Critical Decisions

> [!IMPORTANT]
> All four product choices below reflect your confirmed answers. Two small configuration defaults are noted so you can swap in your real repository URL in seconds after you create your GitHub repo.

- **Confirmed Decision 1 — Updates**: Use a **GitHub Releases check plus a calm in-app prompt** (no Play Store required, zero dynamic code execution). Users see a gentle update sheet with release notes and a **Download Update** button that opens the verified release page or APK in their browser.
- **Confirmed Decision 2 — Website Packaging**: Deliver a **dedicated static website folder ready for GitHub Pages** (pure HTML/CSS/JS, local fonts and assets copied cleanly, zero build server required).
- **Confirmed Decision 3 — UPI QR Presentation**: **Crop cleanly to the rounded QR code square** from your uploaded FamPay card (keeping every QR module intact for reliable scanning) and pair it with the verified UPI ID **`ayush..badmosh@fam`**.
- **Confirmed Decision 4 — In-App Donation Entry**: Place a calm **Support Cadence / Donation Center** card inside **Settings** and **Trust Center** (opening a clean donation sheet with amount chips, one-tap UPI app launch, QR zoom, and copy ID).
- **Recommended Default — GitHub Repo Placeholder**: Until you publish your first GitHub release, the update checker and website share a single config constant for your repository (`<username>/<repo>`), so you only paste your repo name in one place per side to go live.
- **Recommended Default — Optional Goal Tracker**: The Donation Center highlights the honest goal of saving the one-time **$25 (≈ ₹2,100) Google Play Console** fee, keeping the tone grateful and zero-pressure.

---

### 1. Overview & Core Concept

- **What It Does**:
  1. **Animated Cadence Download Website**: A calm, editorial, motion-rich single-page site introducing Cadence's core loop (Focus Timer, Botanical Garden, Weekly Recap, Calm Shield, Trust Center), providing direct APK download with version/size/checksum metadata, a step-by-step sideload + Android 13+ *Restricted Settings* install guide, public **Privacy Policy** and **Terms of Use** modals/sections, and a full **Donation Center**.
  2. **GitHub Releases Update Checker**: Automatically checks your latest GitHub Release at most once per day (with a manual **Check for updates** button in Settings & Trust Center), compares semantic versions cleanly, lets users snooze a version with **Later**, and guides them to the verified HTTPS release link.
  3. **Unified Donation Center (App + Website)**: Displays your cleanly cropped QR code, recipient name (**Ayush**), UPI ID (**`ayush..badmosh@fam`**), preset voluntary amounts (`₹49`, `₹99`, `₹199`, `₹499`, or custom), one-tap **Copy UPI ID**, and **Open UPI App** (`upi://pay` deep link on mobile).
- **Target Audience**: Students, builders, and mindful knowledge workers discovering Cadence directly via link-in-bio, communities, or GitHub while it launches independently outside Google Play.
- **Key Value**: Gives Cadence a trustworthy, zero-cost home on the web, keeps sideloaded users informed about bug fixes and new releases, and offers a frictionless way for happy users to help fund the Google Play launch.

---

### 2. User Experience & Visual Design

- **Key User Flows**:
  - **First-time Web Visitor**: Lands on the animated Daylight Alabaster hero → interacts with a live breathing **Focus Timer Demo** or toggles the **Daylight / Focus Room** mood preview → explores staggered botanical feature cards → clicks **Download APK** → reads the 3-step install & *Restricted Settings* guide → optionally checks the Trust/Privacy readers or supports Cadence in the **Donation Center**.
  - **Returning App User (Update Available)**: Opens Cadence → quiet daily background check detects a newer GitHub Release tag → calm bottom sheet appears showing current vs. new version and release notes → user taps **Download Update** (opens verified HTTPS release page in browser) or **Later** (suppresses that version until they manually check again).
  - **App Supporter**: Opens **Settings** or **Trust Center** → taps **Support Cadence** → opens the Donation Center bottom sheet → chooses an optional amount chip → taps **Open UPI App** (launches GPay/PhonePe/Paytm/FamPay), scans the cropped QR code, or taps **Copy UPI ID**.
- **Visual Identity & Theme** (matched directly to Cadence's app tokens):
  - *Aesthetic Direction*: Warm botanical editorial studio — calm, unhurried, deeply tactile, shifting seamlessly between Daylight Studio and ambient dark Focus Room.
  - *Color Palette*:
    - Daylight Studio (default): Background `#F7F8F6`, Surface `#FFFFFF`, Variant `#EEF1ED`, Ink `#171B19`, Muted `#5D6661`, Rule `#DCE1DB`.
    - Primary Emerald: `#2D6A52` (Container `#E3EFE9`), Secondary Slate Blue: `#3D6485`, Warm Ochre accent: `#B36B30`.
    - Focus Room Dark Toggle: Background `#0B100F`, Surface `#141C1A`, Ink `#F3F5F2`, Accent Sage `#7DC2A2`, Sandstone `#DDA56F`.
  - *Typography*: Bundled **Fraunces** (editorial serif headings & hero), **Inter** (crisp body & UI labels), and **JetBrains Mono** (tabular timer digits, version tags, SHA-256 checksum, UPI ID).
  - *Component Styling*: Generous rounded surfaces (`20–28px`), hairline botanical borders, pill badges, accessible `48dp` / `48px` touch targets, and crisp high-contrast buttons.
- **Interactive Feedback & Motion**:
  - **Website Motion Suite**: Ambient floating botanical pollen canvas in the hero, smooth scroll-linked progress hairline, staggered scroll-reveal entrances (`IntersectionObserver`), interactive breathing Focus Timer preview with real play/pause/reset countdown ring, Daylight ↔ Focus Room animated theme morph, 3D subtle tilt/glow on feature showcase cards, animated Play Console funding progress bar, copy-ID ripple & toast confirmations, and full `prefers-reduced-motion` compliance.
  - **In-App Motion & States**: Spring-animated Donation Center and Update Prompt bottom sheets, subtle haptic ticks on copy/amount selection, clear loading/up-to-date/offline/error states on manual update checks, and zero-nag snoozing.

---

### 3. Key Product Decisions & Trade-Offs

- **Browser-Opened Release Link vs. In-App Silent APK Installer**
  - *Chosen Approach*: Open the verified GitHub Release / APK URL in the user's browser rather than requesting `REQUEST_INSTALL_PACKAGES` or executing downloaded binaries.
  - *Why*: Avoids scary Android unknown-installer permissions, prevents any Dynamic Code Loading risk, and keeps the codebase ready for Google Play review later without rewriting the update flow.
  - *Alternatives Considered*: Downloading and launching an APK installer inside the app adds high permission friction and Play Policy risk for a small indie launch.
- **Pure Static HTML/CSS/JS Website for GitHub Pages**
  - *Chosen Approach*: Zero-bundler static site with local fonts/assets and a live GitHub Releases JSON fetch (plus graceful fallback metadata).
  - *Why*: Deploys straight to GitHub Pages or Cloudflare Pages in minutes for $0, loads fast on budget phones, and requires zero maintenance or server costs.
  - *Alternatives Considered*: React/Next.js builds add unnecessary tooling and hosting overhead for a single-page download site.
- **Cropped QR Square + Strict `upi://pay` URI**
  - *Chosen Approach*: Crop cleanly to just the rounded QR square (preserving every module untouched) and construct properly URL-encoded `upi://pay?pa=ayush..badmosh@fam&pn=Ayush&cu=INR` intents with optional amount and note parameters.
  - *Why*: Matches Cadence's calm visual tone while guaranteeing accurate scanning across all UPI apps (GPay, PhonePe, Paytm, FamPay, BHIM).
  - *Alternatives Considered*: Keeping the full dark red themed card would visually clash with Cadence's botanical interface and shrink the scannable QR area on smaller screens.

---

### 4. Technical Architecture & Data Strategy *(Technical Reference)*

```text
┌──────────────────────────────────────────────────────────────────────┐
│                   GitHub (Free $0 Infrastructure)                    │
│  ┌──────────────────────────────┐  ┌──────────────────────────────┐  │
│  │  GitHub Pages (Static Site)  │  │   GitHub Releases (APKs)     │  │
│  │  • Hero + Live Timer Demo    │  │   • Signed release APK       │  │
│  │  • Features & Screenshots    │  │   • Release notes + SHA-256  │  │
│  │  • Install & Fix Guide       │  │   • /releases/latest JSON    │  │
│  │  • Privacy / Terms / Donate  │  └──────────────┬───────────────┘  │
│  └──────────────▲───────────────┘                 │                  │
└─────────────────┼─────────────────────────────────┼──────────────────┘
                  │ HTTPS metadata fetch            │ HTTPS update check
                  │ (fallback to static config)     │ (daily / manual)
┌─────────────────┴─────────────────────────────────▼──────────────────┐
│                     Cadence Android Application                      │
│  ┌──────────────────────────┐      ┌──────────────────────────────┐  │
│  │   AppUpdateEngine        │      │   DonationSupportConfig      │  │
│  │   • SemVer comparison    │      │   • UPI ID & payee metadata  │  │
│  │   • HTTPS GitHub checks  │─────▶│   • Safe upi://pay builder   │  │
│  │   • 24h throttle & state │      │   • Preset amounts & copy    │  │
│  └────────────┬─────────────┘      └──────────────┬───────────────┘  │
│               ▼                                   ▼                  │
│  ┌──────────────────────────┐      ┌──────────────────────────────┐  │
│  │  UpdatePromptSheet       │      │  DonationCenterSheet         │  │
│  │  • Settings & Trust rows │      │  • Cropped UPI QR display    │  │
│  │  • Gentle launch prompt  │      │  • Open UPI App / Copy ID    │  │
│  └──────────────────────────┘      └──────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

- **Data Model & State**:
  - *Update Preferences (Local DataStore)*: Stores last check timestamp (`lastUpdateCheckEpochMs`) and last snoozed version tag (`dismissedUpdateVersion`) so prompts stay respectful and never spam users.
  - *Update Check State (ViewModel Flow)*: Sealed UI state (`Idle`, `Checking`, `UpToDate`, `UpdateAvailable(info)`, `NotConfigured`, `Error(message)`) driving both the Settings/Trust Center status row and the optional bottom sheet.
  - *Donation Config (Shared Pure Domain Helper)*: Single source of truth for UPI ID (`ayush..badmosh@fam`), payee name (`Ayush`), optional note (`Support Cadence`), preset amounts, and safe URI encoding with unit tests.
  - *Website Config Block*: One clearly marked top-of-script config object holding `githubRepo`, `fallbackVersion`, `fallbackApkSize`, `fallbackSha256`, `upiId`, `upiName`, and `supportEmail` so updates are effortless.
- **Interactive Component & State Mapping**:
  - **Website Theme Switch**: Toggles root Daylight ↔ Focus Room palette tokens smoothly and saves preference locally.
  - **Website Live Focus Demo**: Interactive countdown ring with 5m / 15m / 25m pills, Start/Pause/Reset controls, and breathing ambience status.
  - **Website Release Loader**: Fetches latest GitHub Release tag, APK asset URL, byte size, and published notes automatically on load, falling back gracefully to configured release details when offline or unconfigured.
  - **Website & App Donation Center**: Selecting an amount chip updates both the `upi://pay` deep link and button label dynamically; copying the UPI ID gives instant visual/haptic confirmation; tapping the QR opens a crisp enlarged view for easy scanning; invalid custom amounts show gentle inline validation.
  - **Android Update Flow**: Manual check validates the repo slug is configured, fetches HTTPS JSON with tight timeouts, ignores drafts/prereleases, compares semantic version numbers, only trusts `https://github.com/...` URLs, and gracefully handles offline/rate-limit responses.
- **Security & Policy Notes**:
  - Strict HTTPS-only host allowlisting on both `api.github.com` requests and outbound release URLs.
  - Exact QR pixel preservation when cropping (no filters or redrawing that could hurt scannability).
  - Voluntary support only — no locked features, no checkout walls, no payment data stored in Cadence. *(Note: if you later publish to Google Play, remember to review Google Play's billing rules regarding in-app digital support links.)*

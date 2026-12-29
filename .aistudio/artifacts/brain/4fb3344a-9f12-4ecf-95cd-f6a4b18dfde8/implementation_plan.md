# Cadence — Full Regain-Caliber Renovation Plan

A whole-app product, visual, and Android-system renovation that turns Cadence into a crisp, calming, Regain-caliber digital wellbeing and focus platform—pairing a clean light daylight interface with full-screen ambient dark focus rooms, a rebuilt interactive timer & stopwatch, deeper local Reels/Shorts feed blocking, live Study Rooms on the Focus tab, strict anti-bypass & OEM setup guides, and upgraded home-screen widgets.

## User Review & Critical Decisions

> [!IMPORTANT]
> The four choices below were confirmed and govern this entire renovation. All existing cloud sync, Google Sign-In, Kora AI (secondary entry), and device-local Session Stamps are preserved.

- **Confirmed Visual Mood**: Clean light daylight UI across navigation and dashboards, automatically transforming into **full-screen ambient dark focus rooms** with atmospheric backdrops and minimal floating controls when a session starts. Users can still manually toggle full dark mode across the app.
- **Confirmed Timer & Stopwatch Centerpiece**: Full ambient mode with an **interactive draggable dial + flickable wheel picker**, 5 timer faces (including a classic Flip Clock), tactile **stopwatch milestone/lap markers**, and **one-tap landscape desk-clock mode** with keep-screen-on support.
- **Confirmed Feed Blocking Depth**: Enable **deeper local in-app feed interception** for Instagram Reels, YouTube Shorts, Facebook Reels, and Snapchat Spotlight (keeping DMs, search, and regular videos open), gated behind a **Play-Policy prominent in-app disclosure and explicit consent dialog**.
- **Confirmed Extra Capabilities**:
  - Live **Study Rooms** promoted directly on the main Focus screen.
  - **Strict anti-bypass hardening** (split-screen/floating-window checks & lock discipline) plus a guided **OEM auto-start & battery optimization** setup flow.
  - Upgraded **home-screen widgets** for quick-launching timers/stopwatches and tracking today's focus and screen-time budget.
- **Scope Boundary**: Location-based/geofenced blocking schedules are **not** included in this renovation, keeping location permissions completely out of the app.

---

## 1. Overview & Core Concept

- **What It Does**: Cadence combines an ultra-clean ambient focus studio (Timer, Pomodoro, Stopwatch, live Study Rooms) with surgical distraction controls (per-feed Reels/Shorts/Spotlight blocking, app daily limits, YouTube & browser study allowlists, scheduled blocks), transparent screen-time analytics, and gentle planning.
- **Target Audience**: Students and focused professionals who want a calm, responsive daily companion that genuinely rivals dedicated digital-wellbeing apps without cluttered card grids, paywalled Pomodoro basics, or aggressive neon visuals.
- **Key Value**: Entering a focus session actually *feels* like stepping into a quiet room, while protection stays reliable after reboots and across aggressive Android OEM battery killers.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Tactile Focus Launch (Under 2 Taps)**:
   - Open the **Focus** tab to a spacious, uncluttered canvas: clean segmented switcher (`Timer | Pomodoro | Stopwatch`), giant interactive dial/wheel readout, one compact pill strip (`Activity · Shield · Sound`), a bold `Start Focus` button, and a slim horizontal **Live Study Rooms** strip underneath.
   - Drag around the circular ring **or** flick the horizontal minute wheel directly to set duration (no cramped preset rows or expanding slider cards). Tap the compact `Options` sheet for custom Pomodoro breaks, notes, timer face style, or ambient scene.
2. **Full-Screen Ambient Active Session (Portrait & Landscape)**:
   - Tapping **Start** smoothly fades out the bottom navigation bar and app chrome, shifting the entire screen into an **Ambient Dark Focus Room** layered over bespoke atmospheric artwork (*Midnight Rain Window*, *Misty Pine Forest*, *Deep Space Drift*, *Warm Library Lamp*, *Serene Night Lake*, or *Pure Obsidian*).
   - Only the crisp timer/stopwatch, active subject pill, room/streak whisper, and minimal translucent floating controls (`Sound`, `Scene`, `Desk Clock / Rotate`, `Pause`, `Finish`) remain visible.
   - **Stopwatch Mode**: Displays crisp `HH:MM:SS` tabular numerals (plus optional subtle tenths), an ambient continuous sweep, a one-tap **Mark Lap / Milestone** button to log checkpoints (e.g., *"Finished chapter 3 at 24:10"*), and today's running total focus time underneath.
   - **Landscape Desk-Clock Mode**: Rotates cleanly with `keep screen on` enabled for propping a phone beside a notebook—extra-large numerals, subtle ambient drift, and tap-to-reveal controls.
   - Ending a session opens the serene **Session Stamp** flow (strictly local optional CameraX / Photo Picker capture).
3. **Promoted Live Study Rooms**:
   - Right below the Start button on the Focus tab, a compact **Live Rooms** strip displays active public/joined rooms (live member count, shared countdown, exam/study tag) with one-tap **Join**.
   - Tapping **View All Rooms** opens the full Study Rooms & Leaderboards hub (create public/private room, join by 6-char code, synchronized countdown, real Google profiles, weekly & global leaderboards, report/block safety tools).
4. **Surgical Feed Guard & Reliability Checkup (Shield Tab)**:
   - Organized into four airy sections:
     - **Feed Guard**: Individual toggles for **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight**—each leaving DMs, search, and long-form videos usable. Enabling prompts the **Prominent Accessibility Disclosure** first.
     - **Apps & Daily Limits**: Searchable installed-app picker with real cached icons, one-tap starter presets (*Social*, *Short Video*, *Games*, *News*), per-list daily quotas, and cooldown delays.
     - **Study Modes**: Allowlisted in-app **YouTube Study Player** and **Focus Web Browser** (domain/keyword allowlists & blocklists).
     - **Protection Checkup**: Live status checklist for Usage Access, Accessibility Shield, Notifications, **Battery Optimization Exemption**, **OEM Auto-Start** (device-aware deep links for Xiaomi/MIUI, Samsung, OnePlus/ColorOS, Oppo, Vivo, Realme, Huawei, plus generic fallback), and **Strict Anti-Bypass** status.
5. **Streamlined Overview, Schedule, Analytics & Onboarding**:
   - **Today**: Airy daylight hero with dual calm progress rings (*Focus Goal* in forest emerald, *Screen-Time Budget* in slate blue), quick-launch strip (`25m Focus`, `Stopwatch`, `Shield`), next scheduled block, active rooms peek, recent Session Stamps, and quiet `Ask Kora AI` shortcut.
   - **Schedule**: `Day | Week | Month` planner with recurring block schedules, task conflict warnings, and one-tap session launches.
   - **Analytics**: Crisp side-by-side separation of **Focus Time** vs. **Screen Time & Distractions**, `Today | Week | Month` selector, smooth bar trends, tag breakdowns, and real app-icon usage rankings.
   - **Onboarding (Under 60 Seconds)**: Smooth animated storytelling flow highlighting habit goals, daily budget, tactile *"Pack Distractions into Shield"* micro-interaction, and optional permission setup without blocking entry to manual mode.
   - **Adaptive Tablet / Landscape Layout**: Expanded screens switch to a Navigation Rail / side-by-side two-column layout across Today, Focus, and Analytics with oversized touch targets.

### Visual Identity & Theme

- **Aesthetic Direction**: Modern serene productivity—crisp daylight calm on dashboards, deep cinema-grade stillness inside active focus rooms. No neon glows, purple gradients, cluttered bordered boxes, or mascot clutter.
- **Color Palette & Tokens**:
  - *Light Daylight Default (`--background` / `--surface`)*: Soft alabaster canvas (`#F7F8F6`), pure clean elevated surfaces (`#FFFFFF`), whisper hairline dividers (`#E4E7E2`), crisp charcoal ink (`#171B19`), muted slate secondary text (`#5D6661`).
  - *Primary Focus Accent*: Calm Emerald Forest (`#2D6A52`) with soft sage container (`#E4EFE9`).
  - *Screen-Time / Wellbeing Accent*: Muted Slate Blue (`#3D6485`) with soft mist container (`#E5EEF5`).
  - *Streak / Nudge Accent*: Warm Ochre Amber (`#B36B30`).
  - *Strict Alert / Error*: Muted Terracotta (`#B5433C`).
  - *Ambient Dark Focus Room*: Deep Obsidian/Pine base (`#0B100F`) with bespoke dark atmospheric artwork, 40–65% gradient scrim for guaranteed numeral legibility, crisp warm-white ink (`#F3F5F2`), and luminous sage active ring (`#7DC2A2`).
  - *Optional Full Dark Mode*: Soft nocturnal charcoal (`#101413`) with elevated slate surfaces (`#181E1C`) across all tabs.
- **Typography & Hierarchy**:
  - Clean humanist display & UI pairing using existing bundled fonts (`Fraunces` sparingly for welcoming editorial headers, `Inter` for crisp modern navigation/controls/body, `JetBrains Mono` with strict tabular lining numerals for timers, stopwatches, flip clock digits, and stats).
  - Active Focus numerals scale generously (`64–96.sp` portrait, `110–140.sp` landscape desk clock) with tight optical spacing so numbers stay rock-steady every second.
- **Interactive Artwork & Motion**:
  - **5 pre-bundled ambient backdrop illustrations** generated once for the Focus Studio (rendered asynchronously with Coil + preview-mode guards) so active sessions feel atmospheric and rich with zero network lag or copyright risk.
  - Weighted spring transitions for Focus chrome collapsing into full-screen ambient mode, tactile haptic ticks on dial/wheel increments, smooth flip-clock card ticks, subtle breathing halo (respecting reduced-motion settings), and crisp ripple feedback with `>= 48.dp` touch targets everywhere.

---

## 3. Key Product Decisions & Trade-Offs

- **Split Daylight Shell / Dark Ambient Focus Room**
  - *Chosen Approach*: Keep browsing, planning, and analytics airy and readable in clean light mode while automatically switching into a dark atmospheric workspace during active focus sessions.
  - *Why*: Matches the user's preference directly and creates a powerful psychological cue ("lights dim, time to focus") when a session begins.
  - *Alternatives Considered*: Dark-only UI (feels heavy for daytime planning) or light-only focus screen (lacks immersion and drains battery/glares at night).
- **Deterministic Local Accessibility Node Inspection for Feed Blocking**
  - *Chosen Approach*: Enable `canRetrieveWindowContent="true"` and `typeWindowContentChanged` strictly scoped in code to 4 target packages (YouTube, Instagram, Facebook, Snapchat) using deterministic container-ID and tab-label checks with a 300ms async retry and `GLOBAL_ACTION_BACK` exit. Never set `isAccessibilityTool="true"`; gate behind a prominent pre-permission disclosure dialog.
  - *Why*: Unlocks genuine Reels/Shorts/Spotlight interception while leaving DMs, search, and educational long videos usable—fully honoring Play policy deterministic local-only rules and user privacy.
  - *Alternatives Considered*: App-level blocking only (forces users to give up DMs/search) or server-side screen inspection (violates privacy and Play policy).
- **Strict Anti-Bypass via OS-Safe Enforcement**
  - *Chosen Approach*: Detect split-screen / multi-window / PiP loopholes during active strict locks, enforce cooldown timers and commitment warnings before pausing/cancelling, and guide users through Battery Optimization + OEM Auto-Start settings.
  - *Why*: Delivers reliable Regain-style discipline without resorting to deceptive or Play-restricted Device Admin tricks that trap users out of their device.
- **Free Core Timers, Honest Pro Preview**
  - *Chosen Approach*: Keep Countdown, full customizable Pomodoro cycles, Stopwatch + laps, standard ambient scenes, and Feed Guard completely accessible—keeping the settings comparison screen strictly read-only until real billing exists.
- **Upgraded Dual Android AppWidgets**
  - *Chosen Approach*: Modernize the existing Focus widget to match the new palette with quick `Focus` + `Stopwatch` deep links and progress stats, and add a second **Screen-Time Budget Widget** showing remaining distracting-app allowance and top limit status. Both launch cleanly via `PendingIntent` into the app to comply with Android 14–16 background launch restrictions.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### System Architecture Diagram

```text
┌──────────────────────────────────────────────────────────────────────────┐
│                     Android UI Shell (Jetpack Compose)                   │
│  ┌────────────────────────────────────────────────────────────────────┐  │
│  │  Daylight Adaptive Chrome (Bottom Bar / Tablet Navigation Rail)    │  │
│  │  Today   ·   Focus (Idle + Live Rooms)   ·   Schedule  ·  Shield   │  │
│  │  Analytics   ·   Secondary: Kora AI, Study Rooms Hub, Settings     │  │
│  └───────────────────────────────┬────────────────────────────────────┘  │
│                                  ▼                                       │
│  ┌────────────────────────────────────────────────────────────────────┐  │
│  │     Full-Screen Ambient Focus Room (Portrait & Landscape Desk)     │  │
│  │  5 Coil-loaded Backdrops · 5 Timer Faces · Dial/Wheel · Laps       │  │
│  └────────────────────────────────────────────────────────────────────┘  │
└───────────────┬─────────────────────────────────────────┬────────────────┘
                ▼                                         ▼
┌─────────────────────────────────┐      ┌─────────────────────────────────┐
│     State & ViewModel Layer     │      │    Android Discipline & System  │
│  • CadenceViewModel (Timer,     │      │  • DisciplineAccessibilitySvc   │
│    Laps, Dial/Scene, Stamps)    │      │    (4-pkg Feed Guard + Strict   │
│  • ParityViewModel (Rooms,      │◄────►│     Split-Screen/PiP Guard)     │
│    Blocklists, Web/YT, Ranks)   │      │  • FocusTimerService (FGS +     │
│  • AiAssistantViewModel (Kora)  │      │    Wake/Keep-Alive + Actions)   │
└───────────────┬─────────────────┘      │  • ProceduralAudioEngine (7     │
                │                        │    layered offline soundscapes) │
                ▼                        │  • OemReliabilityHelper (Auto-  │
┌─────────────────────────────────┐      │    Start & Battery Deep Links)  │
│   Persistence & Cloud Sync      │      │  • Dual Home-Screen Widgets     │
│  • DataStore (Scene, Dial Mode, │      │    (Focus + Budget AppWidgets)  │
│    Feed Toggles, Consent Flags, │      └─────────────────────────────────┘
│    Keep-Screen-On, OEM Ack)     │
│  • Local JSON/Files (Session    │
│    Stamps & Private Photos)     │
│  • Firebase Auth (Google) &     │
│    Firestore (Synced Sessions,  │
│    Schedules, Rooms, Rankings)  │
└─────────────────────────────────┘
```

### Data Model & State Additions

- **Local Preferences (DataStore)**:
  - `ambientSceneId` (`RAIN_WINDOW`, `MISTY_FOREST`, `DEEP_SPACE`, `LIBRARY_LAMP`, `NIGHT_LAKE`, `OBSIDIAN`)
  - `keepScreenOn` (bool), `stopwatchTenthsEnabled` (bool), `preferredPickerStyle` (`DIAL` / `WHEEL`)
  - Individual Feed Guard toggles: `blockYoutubeShorts`, `blockInstagramReels`, `blockFacebookReels`, `blockSnapchatSpotlight`
  - `feedGuardDisclosureAccepted` (bool) — **must** be true before `DisciplineAccessibilityService` performs any node-tree inspection
  - `strictBlockMultiWindow` (bool), `oemGuideCompleted` (bool)
- **Active Session State**:
  - Adds in-memory + persisted `stopwatchLaps: List<FocusLap>` (elapsed millis, timestamp, optional label) so milestones survive screen rotation, backgrounding, and process death.
  - Adds `immersiveFocusActive` / `landscapeDeskMode` UI state so rotation and back-navigation stay seamless.
- **Audio Presets**:
  - Expands offline `ProceduralAudioEngine` with `DEEP_SPACE` (low modulated cosmic pad), `RAIN_WINDOW` (layered pink rain + distant soft low-frequency roll), `LOFI_CHORD` (warm Rhodes-style filtered triad drift), keeping `SILENT`, `WHITE_NOISE`, `PINK_NOISE`, `BROWN_NOISE`, and `CUSTOM`.
- **Cloud Schema Compatibility**:
  - Zero breaking Firestore changes. Existing sessions, schedules, blocklists, Study Rooms, and leaderboards continue syncing with current validated rules. `FocusTimerStyle` maps `FLIP_CLOCK` locally first (or safely added to optional allowlist if synced).

### Interactive Component & State Mapping

| Component | User Interaction | State Mutation & Effect |
| :--- | :--- | :--- |
| **Interactive Focus Dial / Wheel** | Drag circular ring or flick minute wheel | Snaps to 1–5m increments with haptic ticks; updates draft duration in ViewModel immediately. |
| **Focus Ambient Engine** | Tap Start / Scene / Sound / Flip / Rotate | Enters full-screen dark canvas, hides nav chrome, starts `FocusTimerService`, triggers `ProceduralAudioEngine`, optionally enables `FLAG_KEEP_SCREEN_ON` & landscape lock. |
| **Stopwatch Milestone Bar** | Tap **Lap** or edit label | Appends `FocusLap` with delta + total elapsed time; persists with timer state; shows scrollable whisper list without shifting primary digits. |
| **Live Rooms Strip (on Focus)** | Tap room pill `Join` or `View All` | Opens synchronized room countdown or full `RoomsHubSection`; updates participant presence via Firestore snapshot listeners. |
| **Feed Guard Toggles + Disclosure** | Toggle Shorts/Reels/Spotlight ON | If consent not yet given, displays Prominent Disclosure dialog detailing local-only deterministic detection & zero data collection; only opens system Accessibility settings on explicit acceptance. |
| **Accessibility Service** | Window state/content event in 4 target apps | Filters strictly to YT/IG/FB/Snap + user-enabled toggles; 300ms async retry checks known short-form container IDs/labels; invokes `GLOBAL_ACTION_BACK` + shows serene Focus Shield overlay without blocking DMs/search. |
| **Strict Anti-Bypass Check** | User tries split-screen / floating window or opens blocked app during Strict session | Detects multi-window / blocked package while lock is active, increments distraction counter, plays calm intercept overlay with remaining countdown and cooldown-gated intentional pause. |
| **OEM Reliability Checkup** | Tap Fix next to Battery / Auto-Start | Launches manufacturer-specific Auto-Start / Battery settings intent with safe fallback to App Details; re-checks live status on resume. |
| **Dual Home-Screen Widgets** | Tap `Start 25m`, `Stopwatch`, or `Shield` | Reads cached daily stats updated on every session/usage refresh; launches `MainActivity` cleanly into the exact target tab/mode. |
| **Tactile Onboarding Packer** | Tap distracting app icons into Shield box | Animated spring-drop feedback creating starter blocklist directly from selected apps before entering Today. |

### Key Sequences & Play-Policy Safeguards

1. **Prominent Accessibility Disclosure Sequence**:
   - User toggles any Feed Guard switch or Strict Shield → App checks `feedGuardDisclosureAccepted` → Displays plain-language disclosure modal explaining: *(a)* why Accessibility is used (local-only Shorts/Reels/Spotlight & blocked-app detection), *(b)* explicit statement that no messages, passwords, or personal data are read, stored, or uploaded, and *(c)* deterministic rule behavior (`Back` action / Shield screen) → Explicit `Agree & Continue` saves consent and opens Accessibility Settings; `Decline` keeps manual timer fully functional.
   - `isAccessibilityTool` remains **omitted / false**.
2. **Focus Mode Transition & Recovery**:
   - Session start writes exact `endEpochMs` (or `elapsedOffsetMs` for stopwatch) to DataStore + starts foreground notification service + refreshes home-screen widget cache. Process death or reboot recovers the exact live timer/stopwatch and laps seamlessly.
3. **Offline Asset Budget**:
   - Exactly **5 generated atmospheric backdrop images** saved as local drawables and rendered with Coil `AsyncImage` (explicit size/aspect ratio + `LocalInspectionMode` preview guard), zero runtime image API dependencies, zero extra APK bloat.
4. **Testing & Verification Plan**:
   - Unit tests for dial snapping math, stopwatch lap delta formatting, feed-guard package/rule matching, OEM intent fallback resolution, and widget budget formatting.
   - `compile_applet` build verification and `./gradlew :app:testDebugUnitTest` run after completing the renovation.

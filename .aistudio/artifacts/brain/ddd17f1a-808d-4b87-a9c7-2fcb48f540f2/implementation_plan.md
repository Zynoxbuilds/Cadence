# Cadence Production Readiness & Full QA Audit

A thorough, end-to-end engineering audit covering the Cadence Android app, Firebase security rules, static download website, permissions & Play Policy compliance, and automated regression testing—fixing every real bug found while keeping Cadence's established look and honest setup states.

## User Review & Critical Decisions

> [!IMPORTANT]
> All four audit priorities were confirmed before planning. Please approve this plan to begin full inspection, fixes, and test execution.

- **Confirmed Scope**: Android app code, UI & navigation; Firebase Firestore rules & data isolation; static download website; security, permissions, and Play Policy checks.
- **Confirmed Setup-State Rule**: Fix all bugs and keep honest setup states for anything awaiting external configuration (such as the optional GitHub Releases repository slug).
- **Confirmed Depth**: Full fixes plus new regression unit/Robolectric tests, full compilation, and automated website checks.
- **Confirmed UI Posture**: Preserve Cadence's established visual design while fixing rough edges, spacing, contrast, overflow, accessibility, and touch-target bugs.

## 1. Overview & Core Concept

- **What This Delivers**: A verified, production-hardened release candidate of Cadence where every button, screen, notification, focus-blocking rule, cloud sync path, and website interaction is audited, fixed where defective, and backed by passing automated test evidence.
- **Who Benefits**: Real students installing Cadence on Android devices (via APK or future Play launch) and visitors downloading or supporting Cadence from the static website.
- **Key Value**: Eliminates silent logic gaps, privacy leaks in logs, overly broad private-room rules, backup/restore edge cases, dead UI affordances, and unverified regressions before public release.

## 2. User Experience & Audit Scope

- **Key User Journeys to Audit End-to-End**:
  1. **First-Run & Onboarding**: Fresh launch, splash, onboarding steps, Google Sign-In flow, guest draft handoff, tutorial completion/replay.
  2. **Focus, Sounds & Focus-Only Blocking**: Starting/pausing/resuming/completing countdown, Pomodoro, stopwatch, and 5-min Zero-Risk sessions; ritual & UI sound cues; auto-blocking selected apps & rules strictly during active focus; unlocking on pause, break, finish, or expiry.
  3. **Notifications & Alert Center**: All 4 categories, quiet hours wrap-around, smart daily cap, one-tap actions (`Start 25m`, `Start 5m`, `Start break`, `Save stamp`, `Open Shield`, `Snooze 15m`), Settings controls, and In-App Alert Center.
  4. **Planner, Calendar Sync & AI Coach**: Task CRUD, recurring schedules, smart schedule preview, optional Calendar sync permissions, and AI assistant graceful error/timeout handling.
  5. **Shield, Analytics & Settings**: Usage permission gates, Accessibility privacy disclosure, Feed Guard scoping, export/delete account data, Trust Center, Support/UPI Donation Center, and GitHub Releases updater (honest unconfigured state).
  6. **Static Download Website**: Navigation, live Focus Timer demo & Web Audio mute toggle, UPI QR display & copy feedback, legal modal, responsive layout, asset integrity, and JS syntax/safety checks.
- **Visual & Accessibility Check**:
  - Verify `48.dp` minimum touch targets on every clickable control, non-null `contentDescription` on icons/images, `testTag` coverage on primary actions, no clipping/overflow on compact or wide screens, safe-area inset handling, and consistent `MaterialTheme.colorScheme` usage.

## 3. Key Audit Decisions & Trade-Offs

- **Evidence-First Verification (No Unverified Claims)**
  - *Chosen Approach*: Run every available local check—Gradle compilation, unit & Robolectric tests, Firestore rules review (and test harness if emulator/Node is available), static website JS/asset checks, and targeted code scans. Clearly distinguish what was verified automatically versus what requires a physical device/emulator or live external credentials.
  - *Why*: An honest report protects real users from hidden release blockers.
- **Zero-Trust Security & Privacy Hardening**
  - *Chosen Approach*:
    - Audit and tighten private-room subcollection read rules so only public rooms or actual room members can inspect participants and waves.
    - Redact personal identifiers (email, user ID) from release-build error logging while keeping actionable debugging context in debug builds.
    - Exclude ephemeral device-local DataStore files (active timer epochs, alert history, dedup keys) from cross-device Auto Backup restores where stale state could confuse a fresh sign-in.
    - Confirm every `WebView`, external intent, URL validator, exported component, and permission request follows least-privilege Play Policy standards.
  - *Why*: Prevents accidental data leaks, stale restored timers, and policy rejections without weakening any user feature.
- **Respecting Notification Master & Category Switches Everywhere**
  - *Chosen Approach*: Audit every notification publisher (including timer completion and schedule reminders) so toggling **Notifications** or **Focus & breaks** off genuinely silences every corresponding OS alert.
  - *Why*: Guarantees the settings users flip match actual app behavior.

## 4. Technical Architecture & Audit Workflow *(Technical Reference)*

```text
┌──────────────────────────────────────────────────────────────────────┐
│                         Phase A: Deep Discovery                      │
│  • Zero-placeholder / dead-handler / secret / log scans              │
│  • Firestore rules & data-isolation review (all collections)         │
│  • AndroidManifest, backup rules, WebView & Play Policy audit        │
│  • Static website asset, link, DOM-sink & Web Audio check            │
└───────────────────────────────┬──────────────────────────────────────┘
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│                        Phase B: Targeted Fixes                       │
│  • Tighten private-room Firestore rules & client data validation     │
│  • Redact PII from release error logs & tighten backup exclusions    │
│  • Fix notification mute gaps, edge cases & lifecycle/state bugs     │
│  • Polish rough UI/UX edges, touch targets & accessibility labels    │
└───────────────────────────────┬──────────────────────────────────────┘
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│                     Phase C: Automated Verification                  │
│  • Add regression JVM / Robolectric tests for every bug fixed        │
│  • Run full unit/Robolectric suite + compile check + JS syntax check │
│  • Re-scan modified code & verify zero regressions                   │
└───────────────────────────────┬──────────────────────────────────────┘
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│                     Phase D: Honest Audit Report                     │
│  • Overall status, issues found/fixed/unresolved, security, perf,    │
│    UI/UX, database, automated test results & physical-device notes   │
└──────────────────────────────────────────────────────────────────────┘
```

- **Security Safeguards Checked**:
  - Client-only keys & zero hardcoded credentials; safe error messages free of raw stack traces or user emails in release logs.
  - Owner-isolated user documents, member-gated private social rooms, read-only subscription entitlements, and bounded monotonic leaderboard/room updates.
  - Safe URL validation (`https://` / `http://` only, blocked `javascript:` / `file:` / `data:` schemes), disabled WebView file access, and safe DOM manipulation on the static website.
  - Minimal permissions (zero `QUERY_ALL_PACKAGES`, zero `SCHEDULE_EXACT_ALARM`, zero broad media storage permissions, explicit Accessibility privacy disclosure).
- **Final Report Structure**: Covers all 12 requested sections clearly—overall readiness status, counts of discovered/fixed/unresolved issues, verified features vs. items requiring live device/credentials, database & security posture, performance & UI/UX findings, exact test/build results, and clear next steps for any remaining external setup.

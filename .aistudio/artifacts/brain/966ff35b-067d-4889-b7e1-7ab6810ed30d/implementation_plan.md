# Shared Duo Streaks & Silent Body-Doubling

Build calm, real-time accountability between two friends and study groups inside Cadence. Grounded in your choices:

- **Pairing flow**: 6-character invite code
- **Shared streak rule**: Both partners focus 15+ minutes daily to grow the streak
- **Silent body-doubling**: Live focus dots plus a quiet wave tap
- **Placement**: Compact card on Home plus a fully renovated Rooms hub

---

## Architecture Overview

```text
┌──────────────────────────────────────────────────────────────────────┐
│                         CADENCE UI LAYER                             │
│                                                                      │
│   ┌─────────────────────────┐    ┌────────────────────────────────┐  │
│   │       Home Screen       │    │      Renovated Rooms Hub       │  │
│   │  ┌───────────────────┐  │    │  • Duo Streak & Partner Card   │  │
│   │  │  Duo Streak Card  │  │───►│  • 6-Char Invite / Join Sheet  │  │
│   │  │  both 15m progress│  │    │  • Active Focus Rooms          │  │
│   │  │  live dot + wave  │  │    │  • Live Dots + Silent Wave     │  │
│   │  └───────────────────┘  │    │  • Soft Weekly League Podium   │  │
│   └─────────────────────────┘    └────────────────────────────────┘  │
└──────────────────────────────┬───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│                    STREAK & PRESENCE LOGIC                           │
│  • Pure Duo Streak calculator (both >= 15m same day -> +1 streak)    │
│  • Safe midnight rollover & same-day idempotency (no double counts)  │
│  • Silent wave cooldown & gentle haptic pulse feedback               │
└──────────────────────────────┬───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│                  REAL-TIME CLOUD SYNC (FIRESTORE)                    │
│  • Dedicated Duo pairs keyed by 6-character invite code              │
│  • Scoped list queries (only pairs & rooms you belong to)            │
│  • Quiet wave events for both Duo pairs and Focus Rooms              │
│  • Strict ownership, schema validation & emulator rule tests         │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 1. Duo Streak Pairing & Daily Rule

- **Create a Duo Code**: Tap "Invite a Partner" to generate a clean 6-character code (avoiding look-alike characters like `0`/`O` and `1`/`I`) and share it via Android's native share sheet.
- **Join by Code**: Entering a friend's 6-character code looks up that exact pairing directly, checks that it has an open seat, and pairs both accounts in real time.
- **Privacy by Design**: Only display name, optional photo, live focus state, today's focus minutes toward the 15-minute goal, and quiet waves are shared. Tasks, notes, and screen-time logs remain completely private.
- **Dual 15-Minute Rule**:
  - Completing any focus session automatically contributes those minutes to your side of your active Duo Streak for today.
  - When **both** partners hit at least **15 minutes** on the same calendar day, the shared streak increments by 1 (strictly once per day).
  - If yesterday was met and neither missed a full day, the streak stays alive until midnight; otherwise it gracefully resets to `0` or `1` when both meet today's goal again.
  - Clear visual states show *Waiting for partner*, *You're at 10/15m*, *Both locked in*, and *Partner needs 6m more*.

## 2. Silent Body-Doubling & Quiet Waves

- **Live Focus Dots**:
  - Breathing emerald dot when a partner is actively focusing
  - Warm amber dot when on break
  - Calm sage outline when ready or finished for the day
  - Automatically syncs when you start, pause, resume, or complete a focus session on the main Timer
- **Silent Wave**:
  - One tap sends a quiet, non-disruptive wave (no chat spam or noisy pop-ups)
  - Triggers a soft haptic tick and a gentle animated ripple + subtle caption (e.g., *"Alex waved at you · just now"*) on the partner's Home card, Duo card, and Active Focus Room roster
  - Built-in short cooldown prevents accidental spam
- **Group Focus Rooms**:
  - Live focus dots and quiet wave buttons on every participant row inside an active room
  - Shared countdown timer updates smoothly with the existing group goal bar

## 3. Home Duo Card & Renovated Rooms Hub

- **Home Screen Card**:
  - Placed naturally alongside the daily rhythm and Kora briefing card
  - **When unpaired**: Calm invitation showing a 1-tap "Start a Duo Streak" action that opens the pairing sheet
  - **When waiting for partner**: Displays the shareable 6-character code with quick Share and Copy actions
  - **When paired**: Shows the shared flame/leaf streak count, dual mini progress bars toward `15m`, both partners' live focus dots, and a direct `48.dp+` Wave button (tapping the card opens the full Rooms hub)
- **Renovated Rooms Hub**:
  - Transitions away from sharp legacy brutalist borders to Cadence's daylight alabaster (`#F7F8F6`) and soft charcoal dark botanical aesthetic with rounded cards, warm hairlines, calm typography, and generous spacing
  - Features a clean segmented switcher for **Duo & Rooms** and **League**, a dedicated Duo Partner hero card with invite/join/leave controls, refreshed public and joined room cards, and an atmospheric Active Room timer view

## 4. Security & Reliability

- **Zero-Trust Firestore Rules**:
  - Exact 6-character document key for Duo pairings: signed-in lookup by exact code only, **no broad listing** by strangers
  - Only the two paired partners can read or update daily progress, presence, and wave fields; immutable identity fields and server timestamp bounds prevent tampering
  - Scoped room wave subcollection allows room members to send lightweight wave events without granting write access to another member's profile
- **Hardened Verification**:
  - Local Firestore emulator security rule tests covering unauthenticated denial, stranger isolation, invite-code joining, dual streak updates, and wave permissions
  - Deploying verified rules to Firebase
  - Robolectric unit tests for Duo Streak math (both meeting 15m, single partner meeting, same-day idempotency, missed-day reset, and wave cooldown)
  - Full app compile and test suite pass

---

## Key UX & Edge Cases

- **Unpaired or waiting state**: Clear copy and instant share/cancel actions so a user is never stuck with a dangling invite.
- **Re-joining / leaving**: Either partner can calmly leave a Duo Streak via a confirmation dialog; leaving closes the pair cleanly so either user can start a fresh one.
- **Reduced motion**: Breathing dots and wave ripples automatically settle to calm static indicators when reduced motion is enabled.
- **Touch targets & contrast**: Every button (Wave, Share, Copy, Join, Leave, Back) enforces at least `48.dp` touch areas and crisp WCAG contrast in both light and dark themes.

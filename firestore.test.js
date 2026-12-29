const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validProfile(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    displayName: "Aarav Sharma",
    academicLevel: "HIGH_SCHOOL",
    dailyGoalMinutes: 120,
    schoolStartHour: 8,
    schoolEndHour: 15,
    preferredStudyWindow: "EVENING",
    themeMode: "DARK",
    defaultDisciplineMode: "MANUAL",
    shareScreenTimeTotals: false,
    focusNotificationsEnabled: true,
    nudgeNotificationsEnabled: true,
    xpTotal: 0,
    level: 1,
    currentStreak: 0,
    longestStreak: 0,
    streakFreezesAvailable: 2,
    onboardingComplete: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any Cadence data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("focusSessions").get());
});

test("Owner can create, read, and partially update profile; ghost field & cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: pastDate(1000) }));

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 150,
      themeMode: "LIGHT",
      updatedAt: pastDate(1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 90,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Subjects, tasks, and focusSessions enforce owner scope and Kotlin payload parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  // Subject
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_physics").set({
      userId: ALICE_UID,
      name: "Physics",
      colorKey: "MINT",
      weeklyTargetMinutes: 300,
      priority: "HIGH",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("subjects").get());

  // Task (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Solve rotational motion problems",
      subjectId: "sub_physics",
      subjectName: "Physics",
      taskType: "ASSIGNMENT",
      priority: "HIGH",
      difficulty: "HARD",
      estimatedMinutes: 45,
      dueDate: "2026-12-28",
      scheduledDate: "2026-12-23",
      scheduledStartMinutes: 1020,
      scheduledDurationMinutes: 45,
      recurrence: "NONE",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_2").set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Invalid ID field",
      taskType: "TASK",
      priority: "LOW",
      difficulty: "EASY",
      estimatedMinutes: 20,
      recurrence: "NONE",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update task to COMPLETED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "COMPLETED",
      completedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Focus Session
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").set({
      userId: ALICE_UID,
      subjectId: "sub_physics",
      subjectName: "Physics",
      taskId: "task_1",
      taskTitle: "Solve rotational motion problems",
      plannedMinutes: 45,
      actualMinutes: 45,
      breakMinutes: 10,
      disciplineMode: "STRICT",
      distractionAttempts: 1,
      note: "Focused cleanly on torque derivations.",
      status: "COMPLETED",
      dateKey: "2026-12-23",
      startedAt: ts,
      endedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").update({
      note: "Updated reflection.",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").update({
      actualMinutes: 200,
    })
  );
});

test("Screen-time aggregates, XP events, achievements, AI threads, and artifacts enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("screenTimeDaily").doc("2026-12-23").set({
      userId: ALICE_UID,
      dateKey: "2026-12-23",
      totalScreenMinutes: 180,
      studyAppsMinutes: 95,
      distractionMinutes: 55,
      topDistractionCategory: "Social",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid date key rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("screenTimeDaily").doc("invalid-date").set({
      userId: ALICE_UID,
      dateKey: "invalid-date",
      totalScreenMinutes: 10,
      studyAppsMinutes: 5,
      distractionMinutes: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // XP event immutable (no update allowed)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("xpEvents").doc("xp_1").set({
      userId: ALICE_UID,
      amount: 45,
      source: "FOCUS",
      description: "Completed 45-min focus block",
      dateKey: "2026-12-23",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("xpEvents").doc("xp_1").update({
      amount: 500,
    })
  );

  // Achievement
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("ach_first_focus").set({
      userId: ALICE_UID,
      code: "FIRST_FOCUS",
      title: "First Focus Block",
      progressCurrent: 1,
      progressTarget: 1,
      unlocked: true,
      unlockedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // AI conversation & messages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiConversations").doc("conv_1").set({
      userId: ALICE_UID,
      mode: "TUTOR",
      title: "Thermodynamics intuition",
      subjectName: "Physics",
      preview: "Explain entropy with an everyday example",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiConversations").doc("conv_1").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "USER",
      content: "Explain entropy simply.",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("aiConversations").doc("conv_1").collection("messages").get()
  );

  // Study artifact
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyArtifacts").doc("art_1").set({
      userId: ALICE_UID,
      artifactType: "FLASHCARD_DECK",
      title: "Optics Formulas",
      subjectName: "Physics",
      payloadText: "{\"cards\":[{\"front\":\"Lens formula\",\"back\":\"1/f = 1/v - 1/u\"}]}",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Parity private collections enforce owner scope, validators, and read-only entitlements", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(6000);

  // Recurring study schedule
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("schedules").doc("sch_1").set({
      userId: ALICE_UID,
      title: "Evening Deep Work",
      scheduleType: "STUDY_ROUTINE",
      subjectName: "Math",
      daysOfWeek: [1, 2, 3, 4, 5],
      startMinutes: 1020,
      durationMinutes: 60,
      disciplineMode: "NUDGE",
      enabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("schedules").get());

  // Active timer sync (must be docId == 'current')
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activeTimer").doc("current").set({
      userId: ALICE_UID,
      phase: "FOCUS",
      timerMode: "POMODORO",
      subjectName: "Physics",
      plannedSeconds: 1500,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activeTimer").doc("other").set({
      userId: ALICE_UID,
      phase: "FOCUS",
      timerMode: "POMODORO",
      subjectName: "Physics",
      plannedSeconds: 1500,
      updatedAt: ts,
    })
  );

  // App blocklist, blockingEvent, websiteBlocklist, youtubeAllowlist, notification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appBlocklists").doc("bl_1").set({
      userId: ALICE_UID,
      name: "Social Apps",
      category: "SOCIAL",
      packageNames: ["com.instagram.android"],
      dailyLimitMinutes: 30,
      cooldownSeconds: 15,
      strictLockEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockingEvents").doc("ev_1").set({
      userId: ALICE_UID,
      blocklistName: "Social Apps",
      targetLabel: "Instagram",
      eventType: "BLOCKED",
      dateKey: "2026-12-23",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("websiteBlocklists").doc("wb_1").set({
      userId: ALICE_UID,
      name: "Study Only",
      mode: "ALLOWLIST",
      category: "STUDY",
      domains: ["khanacademy.org"],
      keywords: [],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("youtubeAllowlist").doc("yt_1").set({
      userId: ALICE_UID,
      entryType: "CHANNEL",
      externalId: "@3blue1brown",
      title: "3Blue1Brown",
      enabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      category: "WELLBEING",
      title: "Great focus today",
      body: "You finished 2 deep blocks.",
      read: false,
      createdAt: ts,
    })
  );

  // Entitlements are read-only for clients
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("entitlements").doc("subscription").set({
      tier: "PRO",
      active: true,
    })
  );
});

test("Focus rooms, participants, reports, and leaderboards enforce social privacy and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(6000);

  // Public room created by Alice
  await assertSucceeds(
    aliceDb.collection("focusRooms").doc("room_pub").set({
      hostUid: ALICE_UID,
      hostName: "Aarav Sharma",
      title: "Evening Sprint",
      description: "Quiet 50m study block",
      visibility: "PUBLIC",
      inviteCode: "AB12CD",
      examTag: "JEE",
      maxMembers: 10,
      memberCount: 1,
      memberUids: [ALICE_UID],
      status: "LOBBY",
      targetMinutes: 50,
      groupGoalMinutes: 200,
      totalFocusedMinutes: 0,
      sessionEndsAtEpochMs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Private room created by Alice - Bob cannot read
  await assertSucceeds(
    aliceDb.collection("focusRooms").doc("room_priv").set({
      hostUid: ALICE_UID,
      hostName: "Aarav Sharma",
      title: "Private Group",
      visibility: "PRIVATE",
      inviteCode: "ZZ99XX",
      maxMembers: 5,
      memberCount: 1,
      memberUids: [ALICE_UID],
      status: "LOBBY",
      targetMinutes: 25,
      groupGoalMinutes: 100,
      totalFocusedMinutes: 0,
      sessionEndsAtEpochMs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("focusRooms").doc("room_pub").get());
  await assertFails(bobDb.collection("focusRooms").doc("room_priv").get());

  // Bob joins public room validly
  await assertSucceeds(
    bobDb.collection("focusRooms").doc("room_pub").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: pastDate(1000),
    })
  );
  // Bob cannot hijack room title or jump totalFocusedMinutes > 240
  await assertFails(
    bobDb.collection("focusRooms").doc("room_pub").update({
      title: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("focusRooms").doc("room_pub").update({
      totalFocusedMinutes: 900,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    bobDb.collection("focusRooms").doc("room_pub").update({
      totalFocusedMinutes: 50,
      updatedAt: pastDate(500),
    })
  );

  // Participant self-write & moderation report create-only
  await assertSucceeds(
    bobDb.collection("focusRooms").doc("room_pub").collection("participants").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Kumar",
      role: "MEMBER",
      focusStatus: "FOCUSING",
      minutesThisSession: 25,
      joinedAt: ts,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("focusRooms").doc("room_pub").collection("participants").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Spoof",
      role: "HOST",
      focusStatus: "DONE",
      minutesThisSession: 0,
      joinedAt: ts,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("focusRooms").doc("room_pub").collection("reports").doc("rep_1").set({
      reporterUid: BOB_UID,
      reportedUid: ALICE_UID,
      reason: "Inappropriate name",
      details: "",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("focusRooms").doc("room_pub").collection("reports").doc("rep_1").get());

  // Leaderboard bounded monotonic writes
  await assertSucceeds(
    aliceDb.collection("leaderboards").doc("global_all").collection("entries").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Aarav Sharma",
      focusMinutes: 45,
      sessionsCompleted: 1,
      streakDays: 3,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboards").doc("global_all").collection("entries").doc(ALICE_UID).update({
      focusMinutes: 90,
      sessionsCompleted: 2,
      updatedAt: pastDate(1000),
    })
  );
  // Reject huge jump or decrease or cross-user edit
  await assertFails(
    aliceDb.collection("leaderboards").doc("global_all").collection("entries").doc(ALICE_UID).update({
      focusMinutes: 2000,
      sessionsCompleted: 3,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("leaderboards").doc("global_all").collection("entries").doc(ALICE_UID).update({
      focusMinutes: 95,
      sessionsCompleted: 3,
      updatedAt: pastDate(500),
    })
  );
});

test("Duo pairs enforce 6-char code lookup, no stranger list, partner join, and silent wave ownership", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carol_789").firestore();
  const ts = pastDate(8000);
  const code = "K7M2P9";

  // Create waiting Duo pair (mirrors Kotlin payload without @DocumentId id)
  await assertSucceeds(
    aliceDb.collection("duoPairs").doc(code).set({
      inviteCode: code,
      status: "WAITING",
      memberUids: [ALICE_UID],
      hostUid: ALICE_UID,
      hostName: "Aarav Sharma",
      hostFocusStatus: "READY",
      hostFocusEndsAtEpochMs: 0,
      hostTodayMinutes: 0,
      hostLastDateKey: "2026-12-24",
      dailyGoalMinutes: 15,
      streakDays: 0,
      longestStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unauthenticated denied
  await assertFails(unauthDb.collection("duoPairs").doc(code).get());
  // Broad unfiltered list denied for strangers
  await assertFails(bobDb.collection("duoPairs").get());
  // Scoped list works for member
  await assertSucceeds(aliceDb.collection("duoPairs").where("memberUids", "array-contains", ALICE_UID).get());
  // Direct exact code lookup works for signed-in Bob
  await assertSucceeds(bobDb.collection("duoPairs").doc(code).get());

  // Bob joins waiting code validly
  await assertSucceeds(
    bobDb.collection("duoPairs").doc(code).update({
      guestUid: BOB_UID,
      guestName: "Bob Kumar",
      guestFocusStatus: "READY",
      guestFocusEndsAtEpochMs: 0,
      guestTodayMinutes: 0,
      guestLastDateKey: "2026-12-24",
      memberUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );

  // Third party Carol cannot mutate or delete the pair
  await assertFails(
    carolDb.collection("duoPairs").doc(code).update({
      streakDays: 99,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(carolDb.collection("duoPairs").doc(code).delete());

  // Active partner can update minutes, increment streak by 1, and send own wave
  await assertSucceeds(
    bobDb.collection("duoPairs").doc(code).update({
      guestTodayMinutes: 15,
      guestLastDateKey: "2026-12-24",
      guestFocusStatus: "DONE",
      streakDays: 1,
      longestStreak: 1,
      lastBothMetDate: "2026-12-24",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("duoPairs").doc(code).update({
      lastWaveByUid: ALICE_UID,
      lastWaveByName: "Aarav",
      lastWaveAtEpochMs: Date.now() - 1000,
      updatedAt: pastDate(200),
    })
  );

  // Cannot spoof partner's wave UID or jump streak by > 1
  await assertFails(
    bobDb.collection("duoPairs").doc(code).update({
      lastWaveByUid: ALICE_UID,
      lastWaveByName: "Spoof",
      lastWaveAtEpochMs: Date.now() - 500,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    aliceDb.collection("duoPairs").doc(code).update({
      streakDays: 50,
      updatedAt: pastDate(100),
    })
  );

  // Focus room silent wave enforces sender identity
  await assertSucceeds(
    bobDb.collection("focusRooms").doc("room_pub").collection("waves").doc("wave_1").set({
      fromUid: BOB_UID,
      fromName: "Bob Kumar",
      toUid: ALICE_UID,
      createdAtEpochMs: Date.now() - 500,
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("focusRooms").doc("room_pub").collection("waves").doc("wave_spoof").set({
      fromUid: ALICE_UID,
      fromName: "Spoof",
      toUid: BOB_UID,
      createdAtEpochMs: Date.now() - 500,
      createdAt: pastDate(500),
    })
  );
});



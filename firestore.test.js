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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function validJourneyPayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Alice Dev",
    currentPhase: 2,
    currentChapterId: "ch_04",
    currentTopicId: "ch_04_l4",
    lastLessonId: "ch_04_l4",
    lastLessonTitle: "Sliding Window",
    lastChapterTitle: "Arrays and Matrices",
    lastSectionIndex: 1,
    lastCompletedLessonId: "ch_04_l3",
    assessmentsEnabled: true,
    totalLearningTimeSec: 3600,
    currentStreakDays: 4,
    longestStreakDays: 7,
    lastActiveDayKey: "2026-12-04",
    lastActiveAt: ts,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: denied all reads and writes across collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("journey").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("journey").set(
      validJourneyPayload(ALICE_UID, ts)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chapter_progress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("topic_progress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("practice_progress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("learning_sessions").get()
  );
});

test("Journey profile: owner create, partial update, immutable createdAt, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const journeyRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("profile")
    .doc("journey");

  await assertSucceeds(journeyRef.set(validJourneyPayload(ALICE_UID, created)));
  await assertSucceeds(journeyRef.get());

  // Valid partial update
  await assertSucceeds(
    journeyRef.update({
      currentTopicId: "ch_04_l5",
      lastLessonId: "ch_04_l5",
      lastLessonTitle: "Prefix Sum",
      totalLearningTimeSec: 4200,
      lastActiveAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    journeyRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field
  await assertFails(
    journeyRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    journeyRef.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Chapter, topic, practice, and session subcollections: owner CRUD & validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Chapter progress
  const chRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chapter_progress")
    .doc("ch_04");
  await assertSucceeds(
    chRef.set({
      userId: ALICE_UID,
      chapterId: "ch_04",
      status: "IN_PROGRESS",
      manualOverride: false,
      completionConfirmed: false,
      assessmentPassed: false,
      assessmentBestScore: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    chRef.update({
      status: "COMPLETED",
      completionConfirmed: true,
      assessmentPassed: true,
      assessmentBestScore: 100,
      updatedAt: updated,
    })
  );
  // Reject invalid enum status
  await assertFails(
    chRef.update({
      status: "DONE_INVALID",
      updatedAt: updated,
    })
  );

  // Topic progress
  const topicRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("topic_progress")
    .doc("ch_04_l4");
  await assertSucceeds(
    topicRef.set({
      userId: ALICE_UID,
      chapterId: "ch_04",
      lessonId: "ch_04_l4",
      status: "IN_PROGRESS",
      lastSectionIndex: 2,
      timeSpentSec: 320,
      studied: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    topicRef.update({
      status: "COMPLETED",
      timeSpentSec: 640,
      updatedAt: updated,
    })
  );

  // Practice progress (separate from conceptual learning)
  const practiceRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("practice_progress")
    .doc("lc_53");
  await assertSucceeds(
    practiceRef.set({
      userId: ALICE_UID,
      problemId: "lc_53",
      chapterId: "ch_04",
      status: "SOLVED",
      notes: "Kadane O(n) single pass",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    practiceRef.update({
      status: "NEEDS_REVISION",
      updatedAt: updated,
    })
  );

  // Learning session
  const sessionRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("learning_sessions")
    .doc("sess_001");
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      chapterId: "ch_04",
      chapterTitle: "Arrays and Matrices",
      lessonId: "ch_04_l4",
      lessonTitle: "Sliding Window",
      startedAtMs: Date.now() - 300000,
      durationSec: 300,
      dayKey: "2026-12-04",
      completionStatus: "IN_PROGRESS",
      problemsSolvedDelta: 1,
      lastActiveAt: created,
      createdAt: created,
    })
  );
  await assertSucceeds(
    sessionRef.update({
      durationSec: 480,
      completionStatus: "COMPLETED",
      lastActiveAt: updated,
    })
  );

  // Subcollection list queries mirror Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_progress").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("topic_progress").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("practice_progress").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learning_sessions")
      .orderBy("startedAtMs", "desc")
      .get()
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's learning data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("journey")
      .set(validJourneyPayload(ALICE_UID, created));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapter_progress")
      .doc("ch_01")
      .set({
        userId: ALICE_UID,
        chapterId: "ch_01",
        status: "COMPLETED",
        manualOverride: false,
        completionConfirmed: true,
        assessmentPassed: true,
        assessmentBestScore: 100,
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("journey").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chapter_progress").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapter_progress")
      .doc("ch_01")
      .update({ status: "NOT_STARTED", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("topic_progress")
      .doc("ch_01_l1")
      .set({
        userId: BOB_UID,
        chapterId: "ch_01",
        lessonId: "ch_01_l1",
        status: "COMPLETED",
        lastSectionIndex: 0,
        timeSpentSec: 60,
        studied: true,
        createdAt: created,
        updatedAt: created,
      })
  );
});

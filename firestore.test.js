const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sakib_01";
const ADMIN_EMAIL = "sakib.sadman.jim@gmail.com";
const DB_ADMIN_UID = "db_admin_02";
const STUDENT_UID = "student_rahim_01";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validRoutinePayload(uid = ADMIN_UID) {
  const ts = pastDate(10000);
  return {
    scope: "public",
    dayOfWeek: "SUNDAY",
    startPeriod: 1,
    endPeriod: 1,
    startTime: "08:00",
    endTime: "08:45",
    subject: "Physics-1",
    subjectColorHex: "#DB2777",
    teacher: "Md. Musfikur Rahman",
    teacherCode: "MR",
    room: "2203",
    freePeriod: false,
    updatedBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validExamPayload(uid = ADMIN_UID) {
  const ts = pastDate(10000);
  return {
    scope: "public",
    subject: "Mathematics-1",
    subjectCode: "25911",
    subjectColorHex: "#0D9488",
    dateIso: "2026-12-13",
    startTime: "09:00",
    endTime: "10:00",
    updatedBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validNoticePayload(uid = ADMIN_UID) {
  const ts = pastDate(10000);
  return {
    scope: "public",
    title: "Class Start Announcement",
    body: "1st Semester 2026 classes begin on 11 October 2026.",
    publishedDateIso: "2026-10-08",
    pinned: true,
    imageUrl: "https://raw.githubusercontent.com/rgsi/assets/main/notice-img/welcome.png",
    authorName: "RGSI Admin",
    updatedBy: uid,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("routine_entries").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("exams").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("notices").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("routine_entries").doc("sun_1").set(validRoutinePayload()));
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

test("Authenticated students can read public scoped collections but cannot write or run unfiltered list", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("routine_entries").doc("sun_1").set(validRoutinePayload());
    await db.collection("exams").doc("exam_1").set(validExamPayload());
    await db.collection("notices").doc("notice_1").set(validNoticePayload());
  });

  const studentDb = testEnv
    .authenticatedContext(STUDENT_UID, { email: "student@example.com", email_verified: true })
    .firestore();

  // Scoped reads succeed (mirroring Kotlin repository queries)
  await assertSucceeds(studentDb.collection("routine_entries").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("exams").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("notices").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("routine_entries").doc("sun_1").get());

  // Unfiltered list queries must fail
  await assertFails(studentDb.collection("routine_entries").get());
  await assertFails(studentDb.collection("exams").get());
  await assertFails(studentDb.collection("notices").get());

  // All student writes must fail
  await assertFails(studentDb.collection("routine_entries").doc("sun_2").set(validRoutinePayload(STUDENT_UID)));
  await assertFails(studentDb.collection("routine_entries").doc("sun_1").update({ room: "9999", updatedBy: STUDENT_UID, updatedAt: pastDate(1000) }));
  await assertFails(studentDb.collection("routine_entries").doc("sun_1").delete());
  await assertFails(studentDb.collection("exams").doc("exam_2").set(validExamPayload(STUDENT_UID)));
  await assertFails(studentDb.collection("notices").doc("notice_2").set(validNoticePayload(STUDENT_UID)));

  // Students cannot escalate privileges via /admins
  await assertFails(studentDb.collection("admins").doc(STUDENT_UID).set({ role: "admin", createdAt: pastDate() }));
});

test("Email spoofing test: unverified admin email cannot write", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertFails(spoofDb.collection("routine_entries").doc("sun_1").set(validRoutinePayload("spoof_uid")));
  await assertFails(spoofDb.collection("exams").doc("exam_1").set(validExamPayload("spoof_uid")));
  await assertFails(spoofDb.collection("notices").doc("notice_1").set(validNoticePayload("spoof_uid")));
});

test("Verified admin can create, partial-update, and delete routine, exams, and notices", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Routine create + partial update + delete
  await assertSucceeds(adminDb.collection("routine_entries").doc("sun_1").set(validRoutinePayload()));
  await assertSucceeds(
    adminDb.collection("routine_entries").doc("sun_1").update({
      room: "2403",
      note: "L+P/1",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  // Reject immutable createdAt change
  await assertFails(
    adminDb.collection("routine_entries").doc("sun_1").update({
      createdAt: pastDate(500),
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );
  // Reject ghost field shadow update
  await assertFails(
    adminDb.collection("routine_entries").doc("sun_2").set({
      ...validRoutinePayload(),
      id: "sun_2",
    })
  );
  // Reject future timestamp
  await assertFails(
    adminDb.collection("routine_entries").doc("sun_3").set({
      ...validRoutinePayload(),
      createdAt: new Date(Date.now() + 60000),
    })
  );
  await assertSucceeds(adminDb.collection("routine_entries").doc("sun_1").delete());

  // Exam create + update + delete
  await assertSucceeds(adminDb.collection("exams").doc("exam_1").set(validExamPayload()));
  await assertSucceeds(
    adminDb.collection("exams").doc("exam_1").update({
      room: "Hall-1",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(adminDb.collection("exams").doc("exam_1").delete());

  // Notice create + unsafe URL rejection + pin toggle + delete
  await assertSucceeds(adminDb.collection("notices").doc("notice_1").set(validNoticePayload()));
  await assertFails(
    adminDb.collection("notices").doc("notice_bad_url").set({
      ...validNoticePayload(),
      imageUrl: "http://evil.example.com/phish.png",
    })
  );
  await assertSucceeds(
    adminDb.collection("notices").doc("notice_1").update({
      pinned: false,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(adminDb.collection("notices").doc("notice_1").delete());
});

test("Database-listed admin in /admins/{uid} can write and read own admin doc", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(DB_ADMIN_UID).set({
      role: "admin",
      createdAt: pastDate(20000),
    });
  });

  const dbAdmin = testEnv
    .authenticatedContext(DB_ADMIN_UID, { email: "dept.head@rgsi.gov.bd", email_verified: true })
    .firestore();

  await assertSucceeds(dbAdmin.collection("admins").doc(DB_ADMIN_UID).get());
  await assertFails(dbAdmin.collection("admins").doc(ADMIN_UID).get());
  await assertSucceeds(dbAdmin.collection("exams").doc("exam_db_admin").set(validExamPayload(DB_ADMIN_UID)));
});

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

function validDepartmentPayload(uid = ADMIN_UID) {
  const ts = pastDate(10000);
  return {
    scope: "public",
    nameEn: "Photogrammetry",
    nameBn: "ফটোগ্রামেট্রি",
    active: true,
    displayOrder: 1,
    updatedBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTeacherPayload(uid = ADMIN_UID, departmentId = "photogrammetry") {
  const ts = pastDate(10000);
  return {
    scope: "public",
    departmentId,
    name: "Md. Anamul Haque",
    abbreviation: "ANA",
    active: true,
    updatedBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoutinePayload(uid = ADMIN_UID, departmentId = "photogrammetry") {
  const ts = pastDate(10000);
  return {
    scope: "public",
    departmentId,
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

function validExamPayload(uid = ADMIN_UID, departmentId = "photogrammetry") {
  const ts = pastDate(10000);
  return {
    scope: "public",
    departmentId,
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

function validNoticePayload(uid = ADMIN_UID, departmentId = "photogrammetry") {
  const ts = pastDate(10000);
  return {
    scope: "public",
    departmentId,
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
  await assertFails(unauthDb.collection("departments").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("teachers").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("routine_entries").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("exams").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("notices").where("scope", "==", "public").get());
  await assertFails(unauthDb.collection("departments").doc("photogrammetry").set(validDepartmentPayload()));
  await assertFails(unauthDb.collection("teachers").doc("t_ana").set(validTeacherPayload()));
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

test("Authenticated students can read public scoped collections but cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("departments").doc("photogrammetry").set(validDepartmentPayload());
    await db.collection("teachers").doc("t_ana").set(validTeacherPayload());
    await db.collection("routine_entries").doc("sun_1").set(validRoutinePayload());
    await db.collection("exams").doc("exam_1").set(validExamPayload());
    await db.collection("notices").doc("notice_1").set(validNoticePayload());
  });

  const studentDb = testEnv
    .authenticatedContext(STUDENT_UID, { email: "student@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(studentDb.collection("departments").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("teachers").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("routine_entries").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("exams").where("scope", "==", "public").get());
  await assertSucceeds(studentDb.collection("notices").where("scope", "==", "public").get());

  await assertFails(studentDb.collection("departments").doc("new_dept").set(validDepartmentPayload(STUDENT_UID)));
  await assertFails(studentDb.collection("departments").doc("photogrammetry").update({ active: false, updatedBy: STUDENT_UID, updatedAt: pastDate(1000) }));
  await assertFails(studentDb.collection("teachers").doc("t_new").set(validTeacherPayload(STUDENT_UID)));
  await assertFails(studentDb.collection("routine_entries").doc("sun_2").set(validRoutinePayload(STUDENT_UID)));
  await assertFails(studentDb.collection("exams").doc("exam_2").set(validExamPayload(STUDENT_UID)));
  await assertFails(studentDb.collection("notices").doc("notice_2").set(validNoticePayload(STUDENT_UID)));
});

test("Verified admin can CRUD departments, teachers, and department-scoped data", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(
    adminDb.collection("departments").doc("photogrammetry").set({
      ...validDepartmentPayload(),
      routineReviewed: false,
    })
  );
  await assertSucceeds(
    adminDb.collection("departments").doc("photogrammetry").update({
      nameBn: "ফটোগ্রামেট্রি বিভাগ",
      active: false,
      displayOrder: 2,
      routineReviewed: true,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    adminDb.collection("departments").doc("photogrammetry").update({
      routineReviewed: "yes",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(adminDb.collection("teachers").doc("t_ana").set(validTeacherPayload()));
  await assertSucceeds(
    adminDb.collection("teachers").doc("t_ana").update({
      departmentId: "land_resources",
      abbreviation: "ANM",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(adminDb.collection("routine_entries").doc("sun_1").set(validRoutinePayload(ADMIN_UID, "geoinformatics")));
  await assertSucceeds(adminDb.collection("exams").doc("exam_1").set(validExamPayload(ADMIN_UID, "land_resources")));
  await assertSucceeds(adminDb.collection("notices").doc("notice_1").set(validNoticePayload(ADMIN_UID, "photogrammetry")));

  await assertSucceeds(adminDb.collection("teachers").doc("t_ana").delete());
  await assertSucceeds(adminDb.collection("departments").doc("photogrammetry").delete());
});

test("Admin writes without valid departmentId or invalid fields are rejected", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const missingDeptRoutine = validRoutinePayload();
  delete missingDeptRoutine.departmentId;
  await assertFails(adminDb.collection("routine_entries").doc("bad_1").set(missingDeptRoutine));

  const badDeptExam = validExamPayload(ADMIN_UID, "bad dept id!");
  await assertFails(adminDb.collection("exams").doc("bad_2").set(badDeptExam));

  const missingDeptNotice = validNoticePayload();
  delete missingDeptNotice.departmentId;
  await assertFails(adminDb.collection("notices").doc("bad_3").set(missingDeptNotice));

  const badTeacher = validTeacherPayload(ADMIN_UID, "");
  await assertFails(adminDb.collection("teachers").doc("bad_4").set(badTeacher));
});

test("DB-backed admin can also manage departments and teachers", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(DB_ADMIN_UID).set({
      role: "admin",
      createdAt: pastDate(20000),
    });
  });

  const dbAdmin = testEnv
    .authenticatedContext(DB_ADMIN_UID, { email: "co_admin@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(dbAdmin.collection("departments").doc("land_resources").set(validDepartmentPayload(DB_ADMIN_UID)));
  await assertSucceeds(dbAdmin.collection("teachers").doc("t_db").set(validTeacherPayload(DB_ADMIN_UID, "land_resources")));
});

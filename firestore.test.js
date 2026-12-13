const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_101";
const BOB_UID = "bob_student_202";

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

function validProfilePayload(uid, timestamp = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    fullName: "Maya Lin",
    email: "maya@edu.org",
    university: "Pacific Institute of Technology",
    major: "Computer Science",
    academicYear: "Junior (Year 3)",
    gpa: 3.78,
    attendancePercent: 94,
    creditsCompleted: 92,
    creditsTotal: 120,
    careerGoal: "ML Engineer",
    skills: ["Kotlin", "Python", "SQL"],
    semesterGpas: [3.5, 3.65, 3.78],
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validStudentPayload(uid, timestamp = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    name: "Elena Vance",
    studentCode: "EDU-2026-104",
    department: "Computer Science",
    yearLevel: "Senior",
    gpa: 3.92,
    attendance: 97,
    status: "EXCELLING",
    advisorNotes: "Strong honors research candidate.",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validReportPayload(uid, timestamp = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    moduleType: "RESUME",
    title: "SWE Intern Resume Audit",
    summary: "Strong technical projects; add measurable latency metrics.",
    content: "ATS Score: 84/100. Recommended updates included.",
    score: 84,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

test("Unauthenticated users cannot read or write profiles, students, or reports", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ai_reports").get()
  );
});

test("Profile: owner can create, read, and partially update; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update mirroring EduPathRepository.updateProfile()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Maya Lin-Chen",
      gpa: 3.85,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field / @DocumentId 'id' rejected on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, created),
      isAdmin: true,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, created),
      id: BOB_UID,
    })
  );
});

test("Smart Student Management: owner CRUD & list succeed; invalid status, future timestamp, and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").get()
  );

  const studentRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("students")
    .doc("stu_01");

  await assertSucceeds(studentRef.set(validStudentPayload(ALICE_UID, created)));
  await assertSucceeds(
    studentRef.update({
      gpa: 3.95,
      status: "EXCELLING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid status enum denied
  await assertFails(
    studentRef.update({
      status: "UNKNOWN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("stu_future")
      .set(validStudentPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Cross-user list/get/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_01").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(studentRef.delete());
});

test("AI Reports: owner create, list, delete succeed; invalid moduleType or out-of-range score fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const reportRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("ai_reports")
    .doc("rep_01");

  await assertSucceeds(reportRef.set(validReportPayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").get()
  );

  // Out-of-range score rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_reports")
      .doc("rep_bad_score")
      .set({ ...validReportPayload(ALICE_UID, created), score: 150 })
  );

  // Invalid moduleType rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_reports")
      .doc("rep_bad_type")
      .set({ ...validReportPayload(ALICE_UID, created), moduleType: "INVALID" })
  );

  // Cross-user read rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("rep_01").get()
  );

  await assertSucceeds(reportRef.delete());
});

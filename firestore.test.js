const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-bindusac-954dfe88-5957-4e59-8485-5f737685e954";
const TUTOR_UID = "tutor_bindu_101";
const STUDENT_UID = "student_aarav_202";
const OTHER_STUDENT_UID = "student_rohan_303";
const STRANGER_UID = "stranger_999";
const ACADEMY_ID = "BINDU482";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

async function seedAcademyWithStudent() {
  const now = pastTimestamp(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore(DATABASE_ID);
    await db.collection("academies").doc(ACADEMY_ID).set({
      ownerUid: TUTOR_UID,
      academyName: "Bindu's Academy",
      tutorName: "Bindu",
      memberUids: [STUDENT_UID],
      batchIds: ["batch_1"],
      sessionLogIds: ["log_1"],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_1").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      localBatchId: 1,
      name: "Class 10 Maths",
      subject: "Mathematics",
      daysCsv: "MON,WED,FRI",
      timeSlot: "5:00 PM - 6:00 PM",
      meetingLink: "https://meet.google.com/abc-defg-hij",
      defaultMonthlyFee: 1500,
      colorIndex: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("academies").doc(ACADEMY_ID).collection("session_logs").doc("log_1").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      batchId: "batch_1",
      localBatchId: 1,
      dateIso: "2026-12-12",
      topicTaught: "Quadratic Equations",
      homeworkAssigned: "Solve Exercise 4.1 Q1-5",
      homeworkStatus: "ASSIGNED",
      cancelled: false,
      cancellationNote: "",
      homeworkImageBase64: "dGVzdF93b3Jrc2hlZXQ=",
      homeworkImageOriginalKb: 420,
      homeworkImageCompressedKb: 48,
      homeworkImageCleared: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("academies").doc(ACADEMY_ID).collection("students").doc("student_1").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      localStudentId: 1,
      batchId: "batch_1",
      localBatchId: 1,
      name: "Aarav Sharma",
      phone: "+919876543210",
      monthlyFee: 1500,
      active: true,
      linkedUid: STUDENT_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("academies").doc(ACADEMY_ID).collection("attendance").doc("att_1").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      batchId: "batch_1",
      studentId: "student_1",
      studentUid: STUDENT_UID,
      dateIso: "2026-12-12",
      status: "PRESENT",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("academies").doc(ACADEMY_ID).collection("fees").doc("fee_1").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      studentId: "student_1",
      studentUid: STUDENT_UID,
      monthKey: "2026-12",
      amount: 1500,
      status: "PAID",
      paidDateIso: "2026-12-05",
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated user: cannot read or write academies or subcollections", async () => {
  await seedAcademyWithStudent();
  const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);

  await assertFails(unauthDb.collection("academies").doc(ACADEMY_ID).get());
  await assertFails(unauthDb.collection("academies").get());
  await assertFails(
    unauthDb.collection("academies").doc("HACK123").set({
      ownerUid: TUTOR_UID,
      academyName: "Fake",
      tutorName: "Fake",
      memberUids: [],
      batchIds: [],
      sessionLogIds: [],
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    unauthDb.collection("academies").doc(ACADEMY_ID).collection("session_logs").doc("log_1").get()
  );
});

test("Tutor: can create academy, batches, session logs, students, attendance, fees & query owned docs", async () => {
  const tutorDb = testEnv.authenticatedContext(TUTOR_UID).firestore(DATABASE_ID);
  const ts = pastTimestamp(5000);

  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).set({
      ownerUid: TUTOR_UID,
      academyName: "Bindu's Academy",
      tutorName: "Bindu",
      memberUids: [],
      batchIds: [],
      sessionLogIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    tutorDb.collection("academies").doc("FUTURE1").set({
      ownerUid: TUTOR_UID,
      academyName: "Bindu's Academy",
      tutorName: "Bindu",
      memberUids: [],
      batchIds: [],
      sessionLogIds: [],
      createdAt: new Date(Date.now() + 120000),
      updatedAt: ts,
    })
  );

  // Tutor can query owned academies
  await assertSucceeds(
    tutorDb.collection("academies").where("ownerUid", "==", TUTOR_UID).limit(1).get()
  );

  // Tutor can check existence (.get) of non-existent subcollection docs before upsert
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_1").get()
  );
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("session_logs").doc("log_1").get()
  );
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("students").doc("s_1").get()
  );
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("attendance").doc("att_1").get()
  );
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("fees").doc("fee_1").get()
  );

  // Create batch & update academy index
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_1").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      localBatchId: 1,
      name: "Class 10 Maths",
      subject: "Mathematics",
      daysCsv: "MON,WED,FRI",
      timeSlot: "5:00 PM - 6:00 PM",
      meetingLink: "https://meet.google.com/abc-defg-hij",
      defaultMonthlyFee: 1500,
      colorIndex: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).update({
      batchIds: ["batch_1"],
      updatedAt: pastTimestamp(1000),
    })
  );

  // Reject setting @DocumentId `id` field inside payload
  await assertFails(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_2").set({
      id: "batch_2",
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      localBatchId: 2,
      name: "Invalid",
      subject: "Math",
      daysCsv: "TUE",
      timeSlot: "4 PM",
      meetingLink: "",
      defaultMonthlyFee: 1000,
      colorIndex: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Tutor list queries align with rules; unfiltered queries fail
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("batches").where("ownerUid", "==", TUTOR_UID).get()
  );
  await assertFails(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("batches").get()
  );
});

test("Student on another phone: can join academy via code, fetch batches/homework, and submit compressed answer", async () => {
  await seedAcademyWithStudent();
  const otherDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore(DATABASE_ID);
  const ts = pastTimestamp(2000);

  // Before joining, student cannot read batches/session_logs or non-existent submission
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_1").get()
  );
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(`log_1_${OTHER_STUDENT_UID}`).get()
  );

  // Student looks up academy by join code (no PII)
  await assertSucceeds(otherDb.collection("academies").doc(ACADEMY_ID).get());

  // Student self-joins memberUids (array grows by 1 with own UID)
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).update({
      memberUids: [STUDENT_UID, OTHER_STUDENT_UID],
      updatedAt: ts,
    })
  );

  // Hijack attempt (modifying academyName or removing another student) must fail
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).update({
      academyName: "Hacked Academy",
      updatedAt: ts,
    })
  );
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).update({
      memberUids: [OTHER_STUDENT_UID],
      updatedAt: ts,
    })
  );

  // After joining, student can read batch and session log + compressed worksheet
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_1").get()
  );
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("session_logs").doc("log_1").get()
  );

  // Student creates enrollment link request
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("enrollments").doc(OTHER_STUDENT_UID).set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      studentUid: OTHER_STUDENT_UID,
      studentName: "Rohan Verma",
      batchId: "batch_1",
      linkedStudentId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student checks if submission exists before creating it, then submits homework answer + compressed image
  const subDocId = `log_1_${OTHER_STUDENT_UID}`;
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).get()
  );
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      sessionLogId: "log_1",
      studentUid: OTHER_STUDENT_UID,
      studentId: "",
      studentName: "Rohan Verma",
      answerText: "Solved Q1 to Q5",
      answerImageBase64: "dGVzdF9hbnN3ZXI=",
      imageOriginalKb: 500,
      imageCompressedKb: 55,
      checked: false,
      tutorRemark: "",
      imageCleared: false,
      submittedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student cannot self-approve (`checked: true`)
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).update({
      checked: true,
      updatedAt: pastTimestamp(500),
    })
  );
});

test("Tutor Check & Clear storage cleanup + PII isolation between students", async () => {
  await seedAcademyWithStudent();
  const tutorDb = testEnv.authenticatedContext(TUTOR_UID).firestore(DATABASE_ID);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore(DATABASE_ID);
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore(DATABASE_ID);
  const ts = pastTimestamp(3000);

  // Student submits answer
  const subDocId = `log_1_${STUDENT_UID}`;
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      sessionLogId: "log_1",
      studentUid: STUDENT_UID,
      studentId: "student_1",
      studentName: "Aarav Sharma",
      answerText: "Attached photo",
      answerImageBase64: "dGVzdF9waG90bw==",
      imageOriginalKb: 640,
      imageCompressedKb: 62,
      checked: false,
      tutorRemark: "",
      imageCleared: false,
      submittedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Tutor marks checked & clears Base64 image to save cloud storage
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).update({
      checked: true,
      tutorRemark: "Well done",
      answerImageBase64: "",
      imageCompressedKb: 0,
      imageCleared: true,
      checkedAt: pastTimestamp(1000),
      updatedAt: pastTimestamp(1000),
    })
  );

  // Student can read own PII (student doc, attendance, fees, submissions) via filtered queries
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("students").where("linkedUid", "==", STUDENT_UID).get()
  );
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("attendance").where("studentUid", "==", STUDENT_UID).get()
  );
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("fees").where("studentUid", "==", STUDENT_UID).get()
  );
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("submissions").where("studentUid", "==", STUDENT_UID).get()
  );

  // Stranger / another student CANNOT read Aarav's PII, attendance, fees, or submission
  await assertFails(
    strangerDb.collection("academies").doc(ACADEMY_ID).collection("students").doc("student_1").get()
  );
  await assertFails(
    strangerDb.collection("academies").doc(ACADEMY_ID).collection("attendance").doc("att_1").get()
  );
  await assertFails(
    strangerDb.collection("academies").doc(ACADEMY_ID).collection("fees").doc("fee_1").get()
  );
  await assertFails(
    strangerDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).get()
  );
});

test("Real-time collection list, Academy UPI/Contact settings, Billing modes & Multi-photo review", async () => {
  await seedAcademyWithStudent();
  const tutorDb = testEnv.authenticatedContext(TUTOR_UID).firestore(DATABASE_ID);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore(DATABASE_ID);
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore(DATABASE_ID);
  const ts = pastTimestamp(2000);

  // Joined student can observe entire batches & session_logs collections; stranger cannot
  await assertSucceeds(studentDb.collection("academies").doc(ACADEMY_ID).collection("batches").get());
  await assertSucceeds(studentDb.collection("academies").doc(ACADEMY_ID).collection("session_logs").get());
  await assertFails(strangerDb.collection("academies").doc(ACADEMY_ID).collection("batches").get());
  await assertFails(strangerDb.collection("academies").doc(ACADEMY_ID).collection("session_logs").get());

  // Tutor updates Contact + UPI/QR settings on Academy; student cannot hijack UPI
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).update({
      tutorPhone: "+919810012345",
      tutorWhatsapp: "+919810012345",
      tutorEmail: "bindu@academy.in",
      callingHours: "Mon-Sat 4 PM - 8 PM",
      upiId: "bindu@okicici",
      paymentQrBase64: "cXJfaW1hZ2U=",
      updatedAt: pastTimestamp(1000),
    })
  );
  await assertFails(
    studentDb.collection("academies").doc(ACADEMY_ID).update({
      upiId: "hacker@upi",
      updatedAt: pastTimestamp(500),
    })
  );

  // Per-class batch & multi-photo session log
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("batches").doc("batch_2").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      localBatchId: 2,
      name: "Grade 12 Physics",
      subject: "Physics",
      daysCsv: "TUE,THU",
      timeSlot: "6:00 PM - 7:00 PM",
      meetingLink: "",
      defaultMonthlyFee: 0,
      billingMode: "PER_CLASS",
      perClassRate: 250,
      colorIndex: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("session_logs").doc("log_multi").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      batchId: "batch_2",
      localBatchId: 2,
      dateIso: "2026-12-13",
      topicTaught: "Electrostatics",
      homeworkAssigned: "Solve Q1-Q10",
      homeworkStatus: "ASSIGNED",
      cancelled: false,
      cancellationNote: "",
      homeworkImageBase64: "cGFnZTE=",
      homeworkImagesBase64: ["cGFnZTE=", "cGFnZTI="],
      homeworkImageOriginalKb: 800,
      homeworkImageCompressedKb: 95,
      homeworkImageCleared: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student submits multi-photo answer; Tutor marks NEEDS_REVISION then REVIEWED
  const subDocId = `log_multi_${STUDENT_UID}`;
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      sessionLogId: "log_multi",
      studentUid: STUDENT_UID,
      studentId: "student_1",
      studentName: "Aarav Sharma",
      answerText: "2 pages attached",
      answerImageBase64: "YW5zMQ==",
      answerImagesBase64: ["YW5zMQ==", "YW5zMg=="],
      imageOriginalKb: 600,
      imageCompressedKb: 75,
      checked: false,
      reviewStatus: "SUBMITTED",
      tutorRemark: "",
      imageCleared: false,
      submittedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).update({
      checked: false,
      reviewStatus: "NEEDS_REVISION",
      tutorRemark: "Recheck Q4 calculation",
      updatedAt: pastTimestamp(800),
    })
  );
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("submissions").doc(subDocId).update({
      checked: true,
      reviewStatus: "REVIEWED",
      tutorRemark: "Great fix!",
      answerImageBase64: "",
      answerImagesBase64: [],
      imageCompressedKb: 0,
      imageCleared: true,
      checkedAt: pastTimestamp(500),
      updatedAt: pastTimestamp(500),
    })
  );
});

test("Payment Claims & Targeted/Broadcast Notifications isolation", async () => {
  await seedAcademyWithStudent();
  const tutorDb = testEnv.authenticatedContext(TUTOR_UID).firestore(DATABASE_ID);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore(DATABASE_ID);
  const otherDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore(DATABASE_ID);
  const ts = pastTimestamp(2000);

  // Add OTHER_STUDENT_UID as an academy member for isolation checks
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).update({
      memberUids: [STUDENT_UID, OTHER_STUDENT_UID],
      updatedAt: ts,
    })
  );

  // Student creates payment claim
  const claimId = `2026-12_${STUDENT_UID}`;
  await assertSucceeds(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("payment_claims").doc(claimId).set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      studentUid: STUDENT_UID,
      studentId: "student_1",
      studentName: "Aarav Sharma",
      monthKey: "2026-12",
      amount: 1500,
      upiIdUsed: "bindu@okicici",
      transactionNote: "GPay UTR 88421",
      proofImageBase64: "cHJvb2Y=",
      status: "PENDING",
      tutorNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student cannot self-approve claim, and OTHER_STUDENT_UID cannot read it
  await assertFails(
    studentDb.collection("academies").doc(ACADEMY_ID).collection("payment_claims").doc(claimId).update({
      status: "APPROVED",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("payment_claims").doc(claimId).get()
  );

  // Tutor approves and clears screenshot
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("payment_claims").doc(claimId).update({
      status: "APPROVED",
      tutorNote: "Verified",
      proofImageBase64: "",
      updatedAt: pastTimestamp(400),
    })
  );

  // Notifications: broadcast ("") and private (STUDENT_UID)
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("notifications").doc("n_broadcast").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      title: "Live Class Starting",
      message: "Join Class 10 Maths now",
      category: "LIVE_CLASS",
      batchId: "b_1",
      targetStudentUid: "",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    tutorDb.collection("academies").doc(ACADEMY_ID).collection("notifications").doc("n_private").set({
      ownerUid: TUTOR_UID,
      academyId: ACADEMY_ID,
      title: "Private Fee Reminder",
      message: "Your Dec fee is overdue",
      category: "FEE",
      batchId: "",
      targetStudentUid: STUDENT_UID,
      createdAt: ts,
    })
  );

  // Student reads inbox via `in ['', uid]` query
  await assertSucceeds(
    studentDb
      .collection("academies")
      .doc(ACADEMY_ID)
      .collection("notifications")
      .where("targetStudentUid", "in", ["", STUDENT_UID])
      .get()
  );

  // Other student can read broadcast but NOT private notification
  await assertSucceeds(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("notifications").doc("n_broadcast").get()
  );
  await assertFails(
    otherDb.collection("academies").doc(ACADEMY_ID).collection("notifications").doc("n_private").get()
  );
});

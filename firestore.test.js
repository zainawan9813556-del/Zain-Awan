const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_zain";
const ADMIN_EMAIL = "zainawan9813556@gmail.com";
const TEACHER_UID = "teacher_sana";
const STUDENT_ALICE_UID = "student_alice";
const PARENT_ALICE_UID = "parent_alice";
const STUDENT_BOB_UID = "student_bob";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

async function seedBaseRecords() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      email: "sana@majss.edu.pk",
      displayName: "Ms. Sana Tariq",
      role: "teacher",
      assignedClasses: ["Grade 10-A"],
      linkedStudentIds: [],
      preferredLanguage: "en",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(STUDENT_ALICE_UID).set({
      uid: STUDENT_ALICE_UID,
      email: "alice@majss.edu.pk",
      displayName: "Hamza Ali",
      role: "student",
      assignedClasses: [],
      linkedStudentIds: ["stu_alice"],
      preferredLanguage: "en",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("students").doc("stu_alice").set({
      rollNumber: "MAJSS-101",
      fullName: "Hamza Ali",
      fullNameUrdu: "حمزہ علی",
      fatherName: "Tariq Mehmood",
      className: "Grade 10-A",
      section: "A",
      admissionDate: "2025-04-01",
      guardianPhone: "0300-5551234",
      address: "Talagang Road, Chakwal",
      status: "active",
      studentUid: STUDENT_ALICE_UID,
      parentUid: PARENT_ALICE_UID,
      teacherUids: [TEACHER_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("students").doc("stu_bob").set({
      rollNumber: "MAJSS-102",
      fullName: "Bilal Ahmed",
      fullNameUrdu: "بلال احمد",
      fatherName: "Sajid Khan",
      className: "Grade 9-A",
      section: "A",
      admissionDate: "2025-04-01",
      guardianPhone: "0312-9998877",
      address: "Bhoun Road, Chakwal",
      status: "active",
      studentUid: STUDENT_BOB_UID,
      parentUid: "parent_bob",
      teacherUids: ["other_teacher"],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("attendance").doc("2026-12-15_stu_alice").set({
      studentId: "stu_alice",
      studentName: "Hamza Ali",
      rollNumber: "MAJSS-101",
      className: "Grade 10-A",
      date: "2026-12-15",
      status: "present",
      remarks: "",
      markedByUid: TEACHER_UID,
      markedByName: "Ms. Sana Tariq",
      studentUid: STUDENT_ALICE_UID,
      parentUid: PARENT_ALICE_UID,
      teacherUids: [TEACHER_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("exam_results").doc("res_alice_math").set({
      studentId: "stu_alice",
      studentName: "Hamza Ali",
      rollNumber: "MAJSS-101",
      className: "Grade 10-A",
      examTerm: "Mid-Term 2026",
      subject: "Mathematics",
      obtainedMarks: 92,
      totalMarks: 100,
      grade: "A+",
      remarks: "Excellent work",
      teacherUid: TEACHER_UID,
      studentUid: STUDENT_ALICE_UID,
      parentUid: PARENT_ALICE_UID,
      teacherUids: [TEACHER_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("fee_records").doc("fee_alice_dec").set({
      studentId: "stu_alice",
      studentName: "Hamza Ali",
      rollNumber: "MAJSS-101",
      className: "Grade 10-A",
      monthLabel: "December 2026",
      challanNo: "CH-2026-101",
      amountPkr: 6500,
      paidAmountPkr: 6500,
      dueDate: "2026-12-10",
      status: "paid",
      paidDate: "2026-12-08",
      studentUid: STUDENT_ALICE_UID,
      parentUid: PARENT_ALICE_UID,
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("homework").doc("hw_10a").set({
      className: "Grade 10-A",
      subject: "Mathematics",
      title: "Quadratic Equations Ex 1.2",
      description: "Solve questions 1 to 10 in neat notebook.",
      dueDate: "2026-12-18",
      teacherUid: TEACHER_UID,
      teacherName: "Ms. Sana Tariq",
      status: "active",
      viewerUids: [STUDENT_ALICE_UID, PARENT_ALICE_UID, TEACHER_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("notices").doc("notice_1").set({
      title: "Winter Vacation Schedule",
      titleUrdu: "سردیوں کی تعطیلات کا شیڈول",
      body: "Winter break starts December 24.",
      bodyUrdu: "سردیوں کی تعطیلات 24 دسمبر سے شروع ہوں گی۔",
      category: "holiday",
      audience: "all",
      publishedBy: "Principal Office",
      authorUid: ADMIN_UID,
      pinned: true,
      viewerUids: [STUDENT_ALICE_UID, PARENT_ALICE_UID, TEACHER_UID, ADMIN_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedBaseRecords();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("attendance").get());
  await assertFails(unauthDb.collection("exam_results").get());
  await assertFails(unauthDb.collection("fee_records").get());
  await assertFails(unauthDb.collection("homework").get());
  await assertFails(unauthDb.collection("notices").get());
  await assertFails(
    unauthDb.collection("notices").doc("hack").set({ title: "Hack" })
  );
});

test("Email spoofing with unverified email is rejected for admin access", async () => {
  await seedBaseRecords();
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(spoofDb.collection("students").get());
  await assertFails(spoofDb.collection("fee_records").doc("fee_alice_dec").get());
});

test("Bootstrapped Admin has full read/write access and schema checks still reject bad payloads", async () => {
  const adminDb = adminContext().firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Principal Zain",
      role: "admin",
      assignedClasses: [],
      linkedStudentIds: [],
      preferredLanguage: "en",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("students").doc("stu_new").set({
      rollNumber: "MAJSS-201",
      fullName: "Ayesha Khan",
      fullNameUrdu: "عائشہ خان",
      fatherName: "Imran Khan",
      className: "Grade 8-A",
      section: "A",
      admissionDate: "2026-12-15",
      guardianPhone: "0301-1234567",
      address: "Chakwal City",
      status: "active",
      studentUid: "",
      parentUid: "",
      teacherUids: [TEACHER_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ghost field & @DocumentId 'id' injection must fail even for Admin
  await assertFails(
    adminDb.collection("students").doc("stu_bad").set({
      id: "stu_bad",
      rollNumber: "MAJSS-999",
      fullName: "Bad Payload",
      fullNameUrdu: "",
      fatherName: "Test",
      className: "Grade 8-A",
      section: "A",
      admissionDate: "2026-12-15",
      guardianPhone: "0301-1234567",
      address: "",
      status: "active",
      studentUid: "",
      parentUid: "",
      teacherUids: [],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp tampered beyond request.time must fail
  await assertFails(
    adminDb.collection("students").doc("stu_future").set({
      rollNumber: "MAJSS-998",
      fullName: "Future Kid",
      fullNameUrdu: "",
      fatherName: "Test",
      className: "Grade 8-A",
      section: "A",
      admissionDate: "2026-12-15",
      guardianPhone: "0301-1234567",
      address: "",
      status: "active",
      studentUid: "",
      parentUid: "",
      teacherUids: [],
      adminUids: [ADMIN_UID],
      createdAt: new Date(Date.now() + 120000),
      updatedAt: ts,
    })
  );
});

test("Student can access only own records and cannot escalate role or access others", async () => {
  await seedBaseRecords();
  const aliceDb = testEnv.authenticatedContext(STUDENT_ALICE_UID).firestore();

  // Filtered queries matching Kotlin repository succeed
  await assertSucceeds(
    aliceDb.collection("students").where("studentUid", "==", STUDENT_ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("attendance").where("studentUid", "==", STUDENT_ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("exam_results").where("studentUid", "==", STUDENT_ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("fee_records").where("studentUid", "==", STUDENT_ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("homework").where("viewerUids", "array-contains", STUDENT_ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("notices").where("viewerUids", "array-contains", STUDENT_ALICE_UID).get()
  );

  // Homework personal completion subcollection works
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(STUDENT_ALICE_UID)
      .collection("homework_completions")
      .doc("hw_10a")
      .set({
        homeworkId: "hw_10a",
        completed: true,
        updatedAt: pastDate(),
      })
  );

  // Unfiltered list queries MUST fail
  await assertFails(aliceDb.collection("students").get());
  await assertFails(aliceDb.collection("fee_records").get());

  // Cross-student read MUST fail
  await assertFails(aliceDb.collection("students").doc("stu_bob").get());

  // Role escalation MUST fail
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc("new_hacker").set({
      uid: "new_hacker",
      email: "h@x.com",
      displayName: "Hacker",
      role: "teacher",
      assignedClasses: [],
      linkedStudentIds: [],
      preferredLanguage: "en",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Student cannot edit exam results or fees
  await assertFails(
    aliceDb.collection("exam_results").doc("res_alice_math").update({
      obtainedMarks: 100,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("fee_records").doc("fee_alice_dec").update({
      status: "paid",
      updatedAt: pastDate(),
    })
  );
});

test("Parent can read linked child progress only and cannot mutate records", async () => {
  await seedBaseRecords();
  const parentDb = testEnv.authenticatedContext(PARENT_ALICE_UID).firestore();

  await assertSucceeds(
    parentDb.collection("students").where("parentUid", "==", PARENT_ALICE_UID).get()
  );
  await assertSucceeds(
    parentDb.collection("attendance").where("parentUid", "==", PARENT_ALICE_UID).get()
  );
  await assertSucceeds(
    parentDb.collection("exam_results").where("parentUid", "==", PARENT_ALICE_UID).get()
  );
  await assertSucceeds(
    parentDb.collection("fee_records").where("parentUid", "==", PARENT_ALICE_UID).get()
  );

  await assertFails(parentDb.collection("students").doc("stu_bob").get());
  await assertFails(
    parentDb.collection("exam_results").doc("res_alice_math").update({
      obtainedMarks: 100,
      updatedAt: pastDate(),
    })
  );
});

test("Teacher has controlled permissions: can mark assigned class attendance/marks/homework, cannot access fees or admit/delete students", async () => {
  await seedBaseRecords();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const ts = pastDate();

  // Teacher can read assigned students, attendance, marks
  await assertSucceeds(
    teacherDb.collection("students").where("teacherUids", "array-contains", TEACHER_UID).get()
  );
  await assertSucceeds(
    teacherDb.collection("attendance").where("teacherUids", "array-contains", TEACHER_UID).get()
  );

  // Teacher can update attendance for assigned student
  await assertSucceeds(
    teacherDb.collection("attendance").doc("2026-12-15_stu_alice").update({
      status: "leave",
      remarks: "Medical leave",
      markedByUid: TEACHER_UID,
      markedByName: "Ms. Sana Tariq",
      updatedAt: ts,
    })
  );

  // Teacher can update exam marks for assigned student
  await assertSucceeds(
    teacherDb.collection("exam_results").doc("res_alice_math").update({
      obtainedMarks: 95,
      totalMarks: 100,
      grade: "A+",
      remarks: "Updated after recheck",
      teacherUid: TEACHER_UID,
      updatedAt: ts,
    })
  );

  // Teacher can create homework
  await assertSucceeds(
    teacherDb.collection("homework").doc("hw_new").set({
      className: "Grade 10-A",
      subject: "Physics",
      title: "Chapter 3 Numericals",
      description: "Complete 1-5",
      dueDate: "2026-12-20",
      teacherUid: TEACHER_UID,
      teacherName: "Ms. Sana Tariq",
      status: "active",
      viewerUids: [STUDENT_ALICE_UID, TEACHER_UID],
      adminUids: [ADMIN_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher CANNOT read or update fee_records
  await assertFails(teacherDb.collection("fee_records").doc("fee_alice_dec").get());
  await assertFails(teacherDb.collection("fee_records").get());
  await assertFails(
    teacherDb.collection("fee_records").where("studentUid", "==", STUDENT_ALICE_UID).get()
  );
  await assertFails(
    teacherDb.collection("fee_records").doc("fee_alice_dec").update({
      status: "unpaid",
      updatedAt: ts,
    })
  );

  // Teacher CANNOT delete or admit active students
  await assertFails(teacherDb.collection("students").doc("stu_alice").delete());
  await assertFails(
    teacherDb.collection("students").doc("stu_hack").set({
      rollNumber: "MAJSS-500",
      fullName: "Unauthorized Kid",
      fullNameUrdu: "",
      fatherName: "Parent",
      className: "Grade 10-A",
      section: "A",
      admissionDate: "2026-12-15",
      guardianPhone: "0300-1112233",
      address: "",
      status: "active",
      studentUid: "",
      parentUid: "",
      teacherUids: [TEACHER_UID],
      adminUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher CANNOT create pinned notice
  await assertFails(
    teacherDb.collection("notices").doc("pinned_attempt").set({
      title: "Fake Pinned",
      titleUrdu: "",
      body: "Body",
      bodyUrdu: "",
      category: "urgent",
      audience: "all",
      publishedBy: "Ms. Sana",
      authorUid: TEACHER_UID,
      pinned: true,
      viewerUids: [TEACHER_UID],
      adminUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

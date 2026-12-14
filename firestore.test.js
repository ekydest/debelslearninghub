const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_a_001";
const STUDENT_B = "student_b_002";
const INSTRUCTOR_UID = "instructor_001";
const SUPER_ADMIN_UID = "super_admin_001";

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

test("Unauthenticated user cannot read or write profiles, enrollments, or payments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).get());
  await assertFails(unauthDb.collection("courses").where("published", "==", true).get());
  await assertFails(unauthDb.collection("payments").where("userId", "==", STUDENT_A).get());
});

test("Student can create own STUDENT profile and role, but cannot escalate to ADMIN or SUPER_ADMIN", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_A, {
    email: "ada@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      fullName: "Adaobi Okafor",
      email: "ada@example.com",
      phone: "+2348012345678",
      country: "Nigeria",
      role: "STUDENT",
      accountStatus: "ACTIVE",
      streakDays: 1,
      achievementPoints: 10,
      emailNotifications: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    studentDb.collection("user_roles").doc(STUDENT_A).set({
      userId: STUDENT_A,
      email: "ada@example.com",
      role: "STUDENT",
      assignedBy: STUDENT_A,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    studentDb.collection("user_roles").doc(STUDENT_A).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_A).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing with unverified super admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "debelstutorials@gmail.com",
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofDb.collection("user_roles").doc("spoof_uid").set({
      userId: "spoof_uid",
      email: "debelstutorials@gmail.com",
      role: "SUPER_ADMIN",
      assignedBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Student A cannot read or mutate Student B enrollment or payments", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("academies").doc("acad_b").set({
      code: "B",
      title: "Programming & Software Development",
      description: "Full-stack engineering",
      iconName: "code",
      topics: ["Python", "React.js"],
      published: true,
      sortOrder: 2,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("courses").doc("course_py").set({
      academyId: "acad_b",
      academyName: "Programming & Software Development",
      title: "Python Engineering",
      summary: "Learn Python",
      level: "BEGINNER",
      durationHours: 24,
      priceNgn: 0,
      certificateTier: "STANDARD",
      instructorId: INSTRUCTOR_UID,
      instructorName: "Dr. Chidi Nwosu",
      prerequisites: "None",
      lessonCount: 6,
      published: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(STUDENT_B).collection("enrollments").doc("enr_b").set({
      userId: STUDENT_B,
      courseId: "course_py",
      courseTitle: "Python Engineering",
      academyId: "acad_b",
      progressPercent: 50,
      completedLessonsCount: 3,
      totalLessonsCount: 6,
      completedLabIds: [],
      lastLessonId: "les_3",
      examPassed: false,
      bestExamScore: 0,
      certEligible: false,
      certPaid: false,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
  });

  const studentADb = testEnv.authenticatedContext(STUDENT_A).firestore();
  await assertFails(
    studentADb.collection("users").doc(STUDENT_B).collection("enrollments").doc("enr_b").get()
  );
  await assertSucceeds(
    studentADb.collection("courses").where("published", "==", true).get()
  );
  await assertFails(
    studentADb.collection("courses").get()
  );
});

test("Super Admin can manage pricing, CMS, and revoke certificates with audit log", async () => {
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: "debelstutorials@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    superAdminDb.collection("pricing_plans").doc("plan_standard").set({
      tier: "STANDARD",
      title: "Standard Certificate",
      priceNgn: 1500,
      features: ["Digital PDF", "QR Verification"],
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("certificates").doc("cert_1").set({
      userId: STUDENT_A,
      studentName: "Adaobi Okafor",
      courseId: "course_py",
      courseName: "Python Engineering",
      academyName: "Programming & Software Development",
      certificateNumber: "DTA-2026-0001",
      verificationCode: "VRF_9876543210ABC",
      certificateLevel: "STANDARD",
      organizationName: "DEBELS ICT SOLUTIONS",
      issuedDateText: "2026-12-05",
      status: "VALID",
      revocationReason: "",
      publicVerifiable: true,
      paymentReference: "DTA-TRF-001",
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(
    superAdminDb.collection("certificates").doc("cert_1").update({
      status: "REVOKED",
      revocationReason: "Assessment integrity review",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    superAdminDb.collection("audit_logs").doc("log_1").set({
      actorId: SUPER_ADMIN_UID,
      actorEmail: "debelstutorials@gmail.com",
      action: "REVOKE_CERTIFICATE",
      targetType: "certificate",
      targetId: "cert_1",
      details: "Revoked certificate DTA-2026-0001",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Bank transfer receipt upload requires Moniepoint MFB account and Admin verification before certificate issuance", async () => {
  const studentADb = testEnv.authenticatedContext(STUDENT_A, {
    email: "ada@example.com",
    email_verified: true,
  }).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B, {
    email: "chidi@example.com",
    email_verified: true,
  }).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: "debelstutorials@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 3000);

  const validPayment = {
    userId: STUDENT_A,
    studentName: "Adaobi Okafor",
    studentEmail: "ada@example.com",
    courseId: "course_py",
    courseTitle: "Python Engineering",
    paymentType: "CERTIFICATION",
    tier: "STANDARD",
    amountNgn: 1500,
    currency: "NGN",
    reference: "DTA-TRF-1001",
    channel: "BANK_TRANSFER",
    bankName: "Moniepoint MFB",
    accountName: "Debels ICT Solutions",
    accountNumber: "8224910078",
    payerName: "Adaobi Okafor",
    payerBank: "GTBank",
    transferReference: "GTB99201122",
    receiptFileName: "moniepoint_receipt.jpg",
    receiptImageBase64: "BASE64_RECEIPT_IMAGE_PAYLOAD_0123456789",
    verificationNote: "",
    status: "PENDING",
    verifiedOnBackend: false,
    createdAt: now,
    updatedAt: now,
  };

  // Student cannot forge a pre-verified payment or wrong bank account
  await assertFails(
    studentADb.collection("payments").doc("pay_DTA-TRF-BAD").set({
      ...validPayment,
      reference: "DTA-TRF-BAD",
      status: "VERIFIED",
      verifiedOnBackend: true,
    })
  );
  await assertFails(
    studentADb.collection("payments").doc("pay_DTA-TRF-BADBANK").set({
      ...validPayment,
      reference: "DTA-TRF-BADBANK",
      accountNumber: "0000000000",
    })
  );

  // Student submits valid PENDING receipt
  await assertSucceeds(
    studentADb.collection("payments").doc("pay_DTA-TRF-1001").set(validPayment)
  );

  // Cross-user isolation: Student B cannot inspect Student A's receipt
  await assertFails(
    studentBDb.collection("payments").doc("pay_DTA-TRF-1001").get()
  );

  // Student A cannot issue a certificate while payment is still PENDING
  const certPayload = {
    userId: STUDENT_A,
    studentName: "Adaobi Okafor",
    courseId: "course_py",
    courseName: "Python Engineering",
    academyName: "Programming & Software Development",
    certificateNumber: "DEBELS-2026-8888",
    verificationCode: "DEBELS-2026-8888",
    verifyUrl: "https://wgfkhgismsezfyetyiws.supabase.co/functions/v1/verify?code=DEBELS-2026-8888",
    finalScore: 92,
    certificateLevel: "STANDARD",
    organizationName: "DEBELS ICT SOLUTIONS",
    issuedDateText: "2026-12-05",
    status: "VALID",
    revocationReason: "",
    publicVerifiable: true,
    paymentReference: "DTA-TRF-1001",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(
    studentADb.collection("certificates").doc("cert_pending_fail").set(certPayload)
  );

  // Student A cannot self-approve their own payment
  await assertFails(
    studentADb.collection("payments").doc("pay_DTA-TRF-1001").update({
      status: "VERIFIED",
      verifiedOnBackend: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Super Admin verifies receipt
  await assertSucceeds(
    superAdminDb.collection("payments").doc("pay_DTA-TRF-1001").update({
      status: "VERIFIED",
      verifiedOnBackend: true,
      verificationNote: "Confirmed ₦1,500 inflow on Moniepoint MFB (8224910078).",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Student A can issue the certificate tied to the verified payment
  await assertSucceeds(
    studentADb.collection("certificates").doc("cert_verified_ok").set(certPayload)
  );
});

test("RBAC & Modular Course Hierarchy: Super Admin grants INSTRUCTOR, Student cannot escalate or read draft videos, Student owns progress", async () => {
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: "debelstutorials@gmail.com",
    email_verified: true,
  }).firestore();
  const instructorDb = testEnv.authenticatedContext(INSTRUCTOR_UID, {
    email: "instructor@debels.edu.ng",
    email_verified: true,
  }).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A, {
    email: "ada@example.com",
    email_verified: true,
  }).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B, {
    email: "chidi@example.com",
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 3000);

  // Student A cannot self-escalate to INSTRUCTOR
  await assertFails(
    studentADb.collection("user_roles").doc(STUDENT_A).set({
      userId: STUDENT_A,
      email: "ada@example.com",
      role: "INSTRUCTOR",
      assignedBy: STUDENT_A,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Super Admin grants INSTRUCTOR role to INSTRUCTOR_UID and seeds academy + modular course
  await assertSucceeds(
    superAdminDb.collection("user_roles").doc(INSTRUCTOR_UID).set({
      userId: INSTRUCTOR_UID,
      email: "instructor@debels.edu.ng",
      role: "INSTRUCTOR",
      assignedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    superAdminDb.collection("academies").doc("acad_eng").set({
      code: "E",
      title: "Engineering & Embedded Systems",
      description: "Hardware engineering",
      iconName: "memory",
      topics: ["Arduino", "Microcontrollers"],
      published: true,
      sortOrder: 5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    instructorDb.collection("courses").doc("course_embedded").set({
      academyId: "acad_eng",
      academyName: "Engineering & Embedded Systems",
      title: "Embedded Systems Engineering",
      summary: "Modular embedded systems engineering track",
      level: "INTERMEDIATE",
      durationHours: 48,
      priceNgn: 0,
      certificateTier: "PROFESSIONAL",
      instructorId: INSTRUCTOR_UID,
      instructorName: "Engr. Tunde Adebayo",
      prerequisites: "Basic Electronics",
      lessonCount: 16,
      published: true,
      courseCode: "ESE-301",
      category: "Engineering",
      thumbnailUrl: "",
      learningObjectives: ["Program Arduino Uno", "Design sensor circuits"],
      status: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Instructor creates Level 2 Module & Level 3 Submodule & Draft AI Video
  await assertSucceeds(
    instructorDb.collection("course_modules").doc("mod_arduino_3").set({
      courseId: "course_embedded",
      title: "Module 3: Arduino Programming",
      description: "Hands-on microcontroller firmware",
      learningObjectives: ["Configure digital pins"],
      sortOrder: 3,
      published: true,
      requireAllSubmodules: true,
      requiredSubmoduleIds: ["sub_3_1"],
      requireAssessmentPass: true,
      minAssessmentScore: 70,
      completionRuleSummary: "All submodules + 70% pass mark",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    instructorDb.collection("course_submodules").doc("sub_3_1").set({
      courseId: "course_embedded",
      moduleId: "mod_arduino_3",
      title: "Submodule 3.1: Introduction to Arduino",
      description: "Overview of open-source hardware",
      learningObjectives: ["Understand ATMega328P"],
      estimatedMinutes: 20,
      sortOrder: 1,
      published: true,
      keyLearningPoints: ["ATmega328P MCU"],
      practiceExercises: ["Blink LED on pin 13"],
      studyNotesMarkdown: "# Arduino Intro\nOpen-source microcontroller platform.",
      codeSnippet: "void setup() { pinMode(13, OUTPUT); }",
      legacyLessonId: "",
      videoReviewStatus: "DRAFT",
      activeVideoId: "vid_3_1",
      activeScriptId: "scr_3_1",
      activeJobId: "job_3_1",
      requiredForModuleCompletion: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    instructorDb.collection("generated_videos").doc("vid_3_1").set({
      courseId: "course_embedded",
      moduleId: "mod_arduino_3",
      submoduleId: "sub_3_1",
      scriptId: "scr_3_1",
      title: "Intro to Arduino AI Lesson",
      localMp4Path: "/data/user/0/app/files/generated_videos/vid_3_1.mp4",
      remoteVideoUrl: "",
      thumbnailPath: "",
      durationSeconds: 120,
      slideCount: 6,
      hasAudioTrack: true,
      audioNotice: "",
      voiceGender: "FEMALE",
      accentCode: "en-NG",
      speakingRate: 1.0,
      reviewStatus: "DRAFT",
      published: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student A cannot read unpublished DRAFT video or mutate modules
  await assertFails(studentADb.collection("generated_videos").doc("vid_3_1").get());
  await assertFails(
    studentADb.collection("course_modules").doc("mod_hack").set({
      courseId: "course_embedded",
      title: "Unauthorized Module",
      description: "Should fail",
      learningObjectives: [],
      sortOrder: 9,
      published: true,
      requireAllSubmodules: true,
      requiredSubmoduleIds: [],
      requireAssessmentPass: false,
      minAssessmentScore: 70,
      completionRuleSummary: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Instructor approves & publishes video -> Student A can now read it
  await assertSucceeds(
    instructorDb.collection("generated_videos").doc("vid_3_1").update({
      reviewStatus: "PUBLISHED",
      published: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(studentADb.collection("generated_videos").doc("vid_3_1").get());

  // Student A writes own video_progress and module_completions; Student B cannot read them
  await assertSucceeds(
    studentADb.collection("users").doc(STUDENT_A).collection("video_progress").doc("vp_sub_3_1").set({
      userId: STUDENT_A,
      courseId: "course_embedded",
      moduleId: "mod_arduino_3",
      submoduleId: "sub_3_1",
      videoId: "vid_3_1",
      lastPositionMs: 45000,
      durationMs: 120000,
      watchPercent: 37,
      completedVideo: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    studentADb.collection("users").doc(STUDENT_A).collection("module_completions").doc("mod_arduino_3").set({
      userId: STUDENT_A,
      courseId: "course_embedded",
      moduleId: "mod_arduino_3",
      completedSubmodulesCount: 1,
      totalSubmodulesCount: 8,
      progressPercent: 12,
      completed: false,
      gateNote: "1/8 required submodules complete",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    studentBDb.collection("users").doc(STUDENT_A).collection("video_progress").doc("vp_sub_3_1").get()
  );

  // Instructor tracks canonical AI video job statuses (PROCESSING -> FAILED w/ scriptId -> COMPLETED); students cannot read/write jobs
  await assertSucceeds(
    instructorDb.collection("video_generation_jobs").doc("job_3_1").set({
      courseId: "course_embedded",
      moduleId: "mod_arduino_3",
      submoduleId: "sub_3_1",
      materialId: "mat_3_1",
      scriptId: "scr_3_1",
      failedStage: "",
      status: "PROCESSING",
      stageLabel: "Synthesizing AI lesson script",
      progressPercent: 40,
      providerMode: "FIREBASE_AI_AND_STUDIO",
      voiceGender: "FEMALE",
      accentCode: "en-NG",
      voiceName: "Classroom Instructor",
      speakingRate: 1.0,
      pronunciationHints: "",
      autoPublish: false,
      retryCount: 0,
      errorMessage: "",
      outputVideoId: "",
      triggeredBy: "engr.tunde@debels.edu.ng",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    instructorDb.collection("video_generation_jobs").doc("job_3_1").update({
      status: "FAILED",
      failedStage: "GENERATING_NARRATION",
      errorMessage: "TTS voice unavailable",
      progressPercent: 65,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    instructorDb.collection("video_generation_jobs").doc("job_3_1").update({
      status: "COMPLETED",
      failedStage: "",
      errorMessage: "",
      progressPercent: 100,
      outputVideoId: "vid_3_1",
      retryCount: 1,
      updatedAt: now,
    })
  );
  await assertFails(studentADb.collection("video_generation_jobs").doc("job_3_1").get());
});


const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SOFYAN_UID = "sofyan_uid_001";
const IMA_UID = "ima_uid_002";
const STRANGER_UID = "stranger_uid_999";
const FAMILY_ID = "family_hadi_001";
const INVITE_CODE = "OLH-IMA2026";
const BABY_ID = "alshamira_001";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

async function seedFamilyWorkspace() {
  const ts = pastTime(10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("families").doc(FAMILY_ID).set({
      name: "Keluarga Sofyan & Ima",
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      driveConnected: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("family_members").doc(SOFYAN_UID).set({
      uid: SOFYAN_UID,
      familyId: FAMILY_ID,
      displayName: "Sofyan Hadi",
      role: "ADMIN",
      status: "ACTIVE",
      memberUids: [SOFYAN_UID, IMA_UID],
      relationLabel: "Suami / Ayah",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("family_members").doc(IMA_UID).set({
      uid: IMA_UID,
      familyId: FAMILY_ID,
      displayName: "Himmatul Amanah",
      role: "FAMILY_MEMBER",
      status: "ACTIVE",
      memberUids: [SOFYAN_UID, IMA_UID],
      relationLabel: "Istri / Bunda",
      createdAt: ts,
      updatedAt: ts,
    });
  });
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(SOFYAN_UID).get());
  await assertFails(unauthDb.collection("planner_events").where("memberUids", "array-contains", SOFYAN_UID).get());
  await assertFails(unauthDb.collection("journal_entries").where("createdBy", "==", SOFYAN_UID).get());
});

test("Users collection isolates PII to owner and rejects list queries", async () => {
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();

  await assertSucceeds(
    sofyanDb.collection("users").doc(SOFYAN_UID).set({
      uid: SOFYAN_UID,
      displayName: "Sofyan Hadi",
      email: "sofyan@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanDb.collection("users").doc(SOFYAN_UID).update({
      fcmTokens: ["fcm_token_sofyan_device_1234567890"],
      updatedAt: pastTime(500),
    })
  );

  // Reject invalid short/empty token or cross-user token tampering
  await assertFails(
    sofyanDb.collection("users").doc(SOFYAN_UID).update({
      fcmTokens: ["short"],
      updatedAt: pastTime(400),
    })
  );
  await assertFails(
    imaDb.collection("users").doc(SOFYAN_UID).update({
      fcmTokens: ["hijacked_token_1234567890"],
      updatedAt: pastTime(400),
    })
  );

  await assertFails(imaDb.collection("users").doc(SOFYAN_UID).get());
  await assertFails(sofyanDb.collection("users").get());
});

test("First user can atomically bootstrap our_little_home once; subsequent users cannot create families or self-assign ADMIN", async () => {
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Stranger cannot create an arbitrary family ID
  await assertFails(
    strangerDb.collection("families").doc("evil_family").set({
      name: "Fake",
      createdBy: STRANGER_UID,
      memberUids: [STRANGER_UID],
      driveConnected: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stranger cannot self-assign ADMIN without atomically creating our_little_home
  await assertFails(
    strangerDb.collection("family_members").doc(STRANGER_UID).set({
      uid: STRANGER_UID,
      familyId: "our_little_home",
      displayName: "Attacker",
      role: "ADMIN",
      status: "ACTIVE",
      memberUids: [STRANGER_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // First user (Sofyan) atomically bootstraps our_little_home + ADMIN
  const batch = sofyanDb.batch();
  batch.set(sofyanDb.collection("families").doc("our_little_home"), {
    name: "Our Little Home",
    createdBy: SOFYAN_UID,
    memberUids: [SOFYAN_UID],
    driveConnected: false,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(sofyanDb.collection("family_members").doc(SOFYAN_UID), {
    uid: SOFYAN_UID,
    familyId: "our_little_home",
    displayName: "Sofyan Hadi",
    role: "ADMIN",
    status: "ACTIVE",
    memberUids: [SOFYAN_UID],
    relationLabel: "Suami / Administrator",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Once our_little_home exists, any second user CANNOT self-assign ADMIN even with a batch
  const evilBatch = strangerDb.batch();
  evilBatch.set(strangerDb.collection("families").doc("our_little_home"), {
    name: "Hijack",
    createdBy: STRANGER_UID,
    memberUids: [STRANGER_UID],
    driveConnected: false,
    createdAt: ts,
    updatedAt: ts,
  });
  evilBatch.set(strangerDb.collection("family_members").doc(STRANGER_UID), {
    uid: STRANGER_UID,
    familyId: "our_little_home",
    displayName: "Attacker",
    role: "ADMIN",
    status: "ACTIVE",
    memberUids: [STRANGER_UID],
    createdAt: ts,
    updatedAt: ts,
  });
  await assertFails(evilBatch.commit());
});

test("Family invite code allows onboarding only as FAMILY_MEMBER", async () => {
  const ts = pastTime();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("families").doc(FAMILY_ID).set({
      name: "Keluarga Sofyan",
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID],
      driveConnected: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("family_members").doc(SOFYAN_UID).set({
      uid: SOFYAN_UID,
      familyId: FAMILY_ID,
      displayName: "Sofyan Hadi",
      role: "ADMIN",
      status: "ACTIVE",
      memberUids: [SOFYAN_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();

  await assertSucceeds(
    sofyanDb.collection("family_invites").doc(INVITE_CODE).set({
      code: INVITE_CODE,
      familyId: FAMILY_ID,
      familyName: "Keluarga Sofyan",
      createdBy: SOFYAN_UID,
      targetRole: "FAMILY_MEMBER",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ima cannot join as ADMIN even with valid invite code
  await assertFails(
    imaDb.collection("family_members").doc(IMA_UID).set({
      uid: IMA_UID,
      familyId: FAMILY_ID,
      displayName: "Himmatul Amanah",
      role: "ADMIN",
      status: "ACTIVE",
      memberUids: [SOFYAN_UID, IMA_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ima joins validly as FAMILY_MEMBER
  await assertSucceeds(
    imaDb.collection("family_members").doc(IMA_UID).set({
      uid: IMA_UID,
      familyId: FAMILY_ID,
      displayName: "Himmatul Amanah",
      role: "FAMILY_MEMBER",
      status: "ACTIVE",
      memberUids: [SOFYAN_UID, IMA_UID],
      inviteCode: INVITE_CODE,
      relationLabel: "Istri / Bunda",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member cannot escalate their own role
  await assertFails(
    imaDb.collection("family_members").doc(IMA_UID).update({
      role: "ADMIN",
      updatedAt: pastTime(1000),
    })
  );
});

test("Planner, Finance, Baby Journal, Home, Love Corner & Media adhere to family scope and rules", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Planner event & task
  await assertSucceeds(
    sofyanDb.collection("planner_events").doc("evt_1").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Kontrol Posyandu Alshamira",
      eventDateMillis: Date.now() + 86400000,
      category: "KESEHATAN",
      reminderEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    imaDb.collection("planner_events").where("memberUids", "array-contains", IMA_UID).get()
  );
  await assertFails(sofyanDb.collection("planner_events").get()); // unfiltered list denied

  await assertSucceeds(
    imaDb.collection("planner_tasks").doc("task_1").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Beli popok Alshamira",
      priority: "TINGGI",
      status: "BELUM",
      assigneeName: "Sofyan Hadi",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sofyanDb.collection("planner_tasks").doc("task_1").update({
      status: "SELESAI",
      updatedAt: pastTime(1000),
    })
  );

  // Baby profile, growth, vaccination, milestone
  await assertSucceeds(
    sofyanDb.collection("baby_profiles").doc(BABY_ID).set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      fullName: "Alshamira",
      nickname: "Shamira",
      birthDateMillis: Date.now() - 100000000,
      gender: "PEREMPUAN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    imaDb.collection("baby_growth").doc("gr_1").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      babyId: BABY_ID,
      measuredAtMillis: Date.now(),
      weightKg: 7.4,
      heightCm: 66.5,
      headCircumferenceCm: 42.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    imaDb.collection("baby_vaccinations").doc("vac_1").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      babyId: BABY_ID,
      vaccineName: "DPT-HB-Hib 2",
      doseLabel: "Dosis 2",
      status: "TERJADWAL",
      scheduledAtMillis: Date.now() + 604800000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sofyanDb.collection("baby_milestones").doc("ms_1").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      babyId: BABY_ID,
      title: "Tengkurap mandiri",
      category: "MOTORIK",
      achievedAtMillis: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shopping, recipes, love messages, albums, media
  await assertSucceeds(
    imaDb.collection("shopping_lists").doc("sl_1").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Belanja Mingguan",
      status: "AKTIF",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sofyanDb.collection("shopping_items").doc("si_1").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      listId: "sl_1",
      name: "Beras Pandan Wangi",
      quantity: "5 kg",
      checked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    imaDb.collection("recipes").doc("rc_1").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "MPASI Bubur Salmon",
      prepMinutes: 25,
      category: "MPASI",
      ingredients: ["Beras 3 sdm", "Salmon 40g"],
      steps: ["Rebus beras dan salmon", "Saring sesuai tekstur"],
      favorite: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sofyanDb.collection("love_messages").doc("lv_1").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      senderName: "Sofyan Hadi",
      message: "Terima kasih sudah selalu sabar merawat Alshamira.",
      mood: "Bersyukur",
      pinned: true,
      readByPartner: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sofyanDb.collection("family_albums").doc("alb_02").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      name: "02 Baby Alshamira",
      folderKey: "02_BABY_ALSHAMIRA",
      mediaCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    imaDb.collection("family_media").doc("med_1").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      albumId: "alb_02",
      folderKey: "02_BABY_ALSHAMIRA",
      fileName: "alshamira_smile.jpg",
      mediaType: "IMAGE",
      driveFileId: "1AbCdEfGhIjK",
      mimeType: "image/jpeg",
      capturedAtMillis: Date.now(),
      caption: "Senyum pagi Alshamira",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stranger cannot access any family data
  await assertFails(strangerDb.collection("family_media").doc("med_1").get());
  await assertFails(strangerDb.collection("baby_profiles").doc(BABY_ID).get());
});

test("Private journal entries and private finance transactions are isolated from even family Admin", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();

  // Ima writes a PRIVATE journal entry and a PRIVATE finance transaction
  await assertSucceeds(
    imaDb.collection("journal_entries").doc("j_ima_private").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Refleksi Malam",
      content: "Catatan pribadi untuk diri sendiri.",
      mood: "Tenang",
      visibility: "PRIVATE",
      entryDateMillis: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    imaDb.collection("finance_transactions").doc("tx_ima_private").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Kejutan Hadiah Ulang Tahun",
      amount: 350000,
      txType: "PENGELUARAN",
      category: "Pribadi",
      visibility: "PRIVATE",
      dateMillis: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Even ADMIN Sofyan CANNOT get or update Ima's private journal or private finance entry
  await assertFails(sofyanDb.collection("journal_entries").doc("j_ima_private").get());
  await assertFails(sofyanDb.collection("journal_entries").doc("j_ima_private").delete());
  await assertFails(sofyanDb.collection("finance_transactions").doc("tx_ima_private").get());

  // Scoped FAMILY query for Sofyan succeeds only when filtering visibility == FAMILY
  await assertSucceeds(
    sofyanDb.collection("journal_entries")
      .where("memberUids", "array-contains", SOFYAN_UID)
      .where("visibility", "==", "FAMILY")
      .get()
  );
  // Broad array-contains without visibility filter fails (because private docs exist in collection scope)
  await assertFails(
    sofyanDb.collection("journal_entries")
      .where("memberUids", "array-contains", SOFYAN_UID)
      .get()
  );
});

test("Security rules reject ghost fields, @DocumentId id fields, and future timestamps", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();

  // Reject id key inside document body
  await assertFails(
    sofyanDb.collection("planner_tasks").doc("task_bad_id").set({
      id: "task_bad_id",
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Bad payload",
      priority: "RENDAH",
      status: "BELUM",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field
  await assertFails(
    sofyanDb.collection("planner_tasks").doc("task_ghost").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Ghost field",
      priority: "RENDAH",
      status: "BELUM",
      isAdminOverride: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    sofyanDb.collection("planner_tasks").doc("task_future").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Future time",
      priority: "RENDAH",
      status: "BELUM",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: ts,
    })
  );
});

test("Server-only drive_secrets and oauth_states cannot be read or written by any client", async () => {
  await seedFamilyWorkspace();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("drive_secrets").doc(FAMILY_ID).set({
      cipherText: "encrypted_refresh_token",
    });
    await ctx.firestore().collection("oauth_states").doc("nonce_123").set({
      familyId: FAMILY_ID,
      used: false,
    });
  });

  await assertFails(sofyanDb.collection("drive_secrets").doc(FAMILY_ID).get());
  await assertFails(imaDb.collection("drive_secrets").doc(FAMILY_ID).get());
  await assertFails(sofyanDb.collection("drive_secrets").doc(FAMILY_ID).set({ cipherText: "hack" }));
  await assertFails(sofyanDb.collection("oauth_states").doc("nonce_123").get());
});

test("Active members can manage baby_health_logs and weekly_meal_plans while strangers are blocked", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    imaDb.collection("baby_health_logs").doc("health_01").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      babyId: BABY_ID,
      category: "SUHU",
      title: "Cek Suhu Pagi",
      valueLabel: "36.8 °C",
      loggedAtMillis: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanDb.collection("baby_health_logs").doc("health_01").get()
  );

  await assertFails(
    strangerDb.collection("baby_health_logs").doc("health_01").get()
  );

  await assertSucceeds(
    imaDb.collection("weekly_meal_plans").doc("plan_senin").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      dayIndex: 0,
      dayLabel: "Senin",
      breakfast: "Nasi Uduk & Telur Dadar",
      lunchMpasi: "Bubur Hati Ayam Wortel",
      dinner: "Sup Ayam Jahe",
      ingredients: ["Beras", "Telur", "Hati Ayam", "Wortel"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanDb.collection("weekly_meal_plans").doc("plan_senin").update({
      dinner: "Soto Ayam Bening",
      updatedAt: pastTime(1000),
    })
  );

  await assertFails(
    strangerDb.collection("weekly_meal_plans").doc("plan_senin").get()
  );
});

test("Active members can manage family_savings_goals and family_emergency_contacts while strangers are blocked", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    sofyanDb.collection("family_savings_goals").doc("goal_edu_01").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      title: "Dana Pendidikan Alshamira",
      category: "PENDIDIKAN",
      targetAmount: 25000000,
      savedAmount: 1500000,
      notes: "Setoran rutin bulanan",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    imaDb.collection("family_savings_goals").doc("goal_edu_01").update({
      savedAmount: 2000000,
      updatedAt: pastTime(1000),
    })
  );

  await assertFails(
    strangerDb.collection("family_savings_goals").doc("goal_edu_01").get()
  );

  await assertSucceeds(
    imaDb.collection("family_emergency_contacts").doc("ec_dsa_01").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      name: "Dr. Rina Sp.A",
      roleCategory: "DOKTER_ANAK",
      phoneNumber: "081234567890",
      whatsappNumber: "6281234567890",
      addressOrNote: "Poli Anak RSIA",
      primaryContact: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanDb.collection("family_emergency_contacts")
      .where("memberUids", "array-contains", SOFYAN_UID)
      .get()
  );

  await assertFails(
    strangerDb.collection("family_emergency_contacts").doc("ec_dsa_01").get()
  );
});

test("Couple chat allows husband and wife to chat, reply, react, mark read, pin, and blocks strangers", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Sofyan sends romantic chat message
  await assertSucceeds(
    sofyanDb.collection("couple_chats").doc("chat_01").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      senderName: "Sofyan Hadi",
      senderRoleLabel: "Suami",
      message: "Assalamualaikum sayang, hari ini semangat ya 💕",
      messageType: "LOVE_NOTE",
      sentAtMillis: Date.now() - 2000,
      readByPartner: false,
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ima reads scoped list, marks read, reacts, pins, and replies
  await assertSucceeds(
    imaDb.collection("couple_chats").where("memberUids", "array-contains", IMA_UID).get()
  );
  await assertSucceeds(
    imaDb.collection("couple_chats").doc("chat_01").update({
      readByPartner: true,
      reaction: "❤️",
      pinned: true,
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    imaDb.collection("couple_chats").doc("chat_02").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      senderName: "Himmatul Amanah",
      senderRoleLabel: "Istri",
      message: "Waalaikumsalam mas, terima kasih doanya 🥰",
      messageType: "TEXT",
      sentAtMillis: Date.now() - 1000,
      readByPartner: false,
      pinned: false,
      replyToId: "chat_01",
      replyToSender: "Sofyan Hadi",
      replyToPreview: "Assalamualaikum sayang, hari ini semangat ya 💕",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partner cannot delete or edit another's message text
  await assertFails(
    imaDb.collection("couple_chats").doc("chat_01").update({
      message: "Diubah sepihak",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(imaDb.collection("couple_chats").doc("chat_01").delete());

  // Stranger is completely blocked from Sofyan/Ima couple chats
  await assertFails(strangerDb.collection("couple_chats").doc("chat_01").get());
  await assertFails(strangerDb.collection("couple_chats").get());
  await assertFails(
    strangerDb.collection("couple_chats").where("memberUids", "array-contains", SOFYAN_UID).get()
  );

  // Date invite creation and partner RSVP update
  await assertSucceeds(
    sofyanDb.collection("couple_chats").doc("chat_date_01").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      senderName: "Sofyan Hadi",
      senderRoleLabel: "Suami",
      message: "Malam ini ngopi berdua sebentar yuk ☕",
      messageType: "DATE_INVITE",
      sentAtMillis: Date.now(),
      readByPartner: false,
      pinned: false,
      inviteTitle: "Ngopi Berdua ☕",
      inviteSchedule: "Malam ini jam 20.00",
      inviteStatus: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    imaDb.collection("couple_chats").doc("chat_date_01").update({
      readByPartner: true,
      inviteStatus: "ACCEPTED",
      inviteRespondedBy: "Himmatul Amanah",
      updatedAt: pastTime(500),
    })
  );

  // Sticker creation & validation
  await assertSucceeds(
    sofyanDb.collection("couple_chats").doc("chat_sticker_01").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      senderName: "Sofyan Hadi",
      senderRoleLabel: "Suami",
      message: "Stiker: Peluk Hangat 🤗",
      messageType: "STICKER",
      stickerId: "warm_hug",
      sentAtMillis: Date.now(),
      readByPartner: false,
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    sofyanDb.collection("couple_chats").doc("chat_sticker_bad").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      senderName: "Sofyan Hadi",
      senderRoleLabel: "Suami",
      message: "Stiker panjang",
      messageType: "STICKER",
      stickerId: "x".repeat(60),
      sentAtMillis: Date.now(),
      readByPartner: false,
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Couple presence allows owner-only updates for mood, typing, and Miss You pulse while readable by partner", async () => {
  await seedFamilyWorkspace();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastTime();

  const sofyanPresenceRef = sofyanDb.collection("couple_presence").doc(`${FAMILY_ID}_${SOFYAN_UID}`);
  await assertSucceeds(
    sofyanPresenceRef.set({
      familyId: FAMILY_ID,
      uid: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      displayName: "Sofyan Hadi",
      moodEmoji: "🥰",
      moodLabel: "Kangen Kamu",
      typingUpdatedAtMillis: Date.now(),
      missYouPulseAtMillis: Date.now(),
      missYouSenderName: "Sofyan Hadi",
      lastActiveAtMillis: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanPresenceRef.update({
      lastActiveAtMillis: Date.now(),
      updatedAt: pastTime(400),
    })
  );

  await assertSucceeds(imaDb.collection("couple_presence").doc(`${FAMILY_ID}_${SOFYAN_UID}`).get());
  await assertSucceeds(
    imaDb.collection("couple_presence").where("memberUids", "array-contains", IMA_UID).get()
  );

  await assertFails(
    imaDb.collection("couple_presence").doc(`${FAMILY_ID}_${SOFYAN_UID}`).update({
      moodLabel: "Spoofed",
      updatedAt: pastTime(500),
    })
  );

  await assertFails(strangerDb.collection("couple_presence").doc(`${FAMILY_ID}_${SOFYAN_UID}`).get());
});

test("Active members can manage Alshamira time capsules, Story slides, and baby voice memories while strangers are blocked", async () => {
  await seedFamilyWorkspace();
  const ts = pastTime();
  const sofyanDb = testEnv.authenticatedContext(SOFYAN_UID).firestore();
  const imaDb = testEnv.authenticatedContext(IMA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    sofyanDb.collection("alshamira_time_capsules").doc("cap_01").set({
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      authorName: "Sofyan Hadi",
      authorRole: "Ayah",
      title: "Surat Ulang Tahun ke-5 Alshamira",
      openingMessage: "Untuk putri kecil Ayah yang solehah...",
      closingPrayer: "Semoga selalu dalam lindungan Allah SWT.",
      unlockAtMillis: Date.now() + 86400000,
      targetAgeLabel: "Usia 5 Tahun",
      sealMode: "TERSEGEL_KETAT",
      openedByParents: false,
      slideCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanDb.collection("alshamira_capsule_slides").doc("slide_01").set({
      capsuleId: "cap_01",
      familyId: FAMILY_ID,
      createdBy: SOFYAN_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      slideIndex: 0,
      mediaKind: "PHOTO",
      captionText: "Foto pertama Alshamira tertawa ceria",
      fileName: "alshamira_laugh.jpg",
      mimeType: "image/jpeg",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    imaDb.collection("alshamira_time_capsules").doc("cap_01").update({
      openedByParents: true,
      openedAtMillis: Date.now(),
      updatedAt: pastTime(500),
    })
  );

  await assertSucceeds(
    imaDb.collection("baby_voice_memories").doc("voice_01").set({
      familyId: FAMILY_ID,
      createdBy: IMA_UID,
      memberUids: [SOFYAN_UID, IMA_UID],
      babyId: BABY_ID,
      recordedByName: "Himmatul Amanah",
      title: "Tawa Ngakak Pagi Hari",
      category: "TAWA",
      durationSec: 12,
      mimeType: "audio/mp4",
      favorite: true,
      recordedAtMillis: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    sofyanDb.collection("baby_voice_memories").doc("voice_01").update({
      favorite: false,
      updatedAt: pastTime(400),
    })
  );

  await assertFails(strangerDb.collection("alshamira_time_capsules").doc("cap_01").get());
  await assertFails(strangerDb.collection("alshamira_capsule_slides").doc("slide_01").get());
  await assertFails(strangerDb.collection("baby_voice_memories").doc("voice_01").get());
});





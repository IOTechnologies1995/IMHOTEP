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

function pastTimestamp() {
  return new Date(Date.now() - 2000);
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

function validAccount(uid) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    providerName: "MyChart - Epic",
    portalType: "MYCHART",
    organization: "Johns Hopkins Medicine",
    memberHandle: "a.khepri@mychart",
    status: "CONNECTED",
    syncAppointments: true,
    syncRecords: true,
    syncBilling: true,
    lastSyncedLabel: "Just now",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAppointment(uid) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    title: "Orthopedic Pre-Op Consult",
    providerName: "Dr. Amun Ra",
    specialty: "Orthopedic Surgery",
    location: "Pavilion B, Suite 402",
    portalSource: "MyChart - Epic",
    scheduledAtMillis: Date.now() + 86400000,
    reminderEnabled: true,
    reminderMinutesBefore: 60,
    notes: "Bring MRI disc",
    status: "UPCOMING",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReading(uid) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    metricType: "GLUCOSE",
    value: 112.5,
    unit: "mg/dL",
    contextTag: "FASTING",
    deviceName: "Dexcom G7",
    recordedAtMillis: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProcedure(uid) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    guideId: "guide_knee_scope",
    title: "Arthroscopic Knee Repair",
    cptCode: "29881",
    surgeonName: "Dr. Nefertiti Chen",
    facilityName: "Obsidian Ambulatory Center",
    facilityType: "AMBULATORY_CENTER",
    scheduledAtMillis: Date.now() + 604800000,
    estimatedBilledCost: 8400,
    completedChecklistIds: ["prep_fasting"],
    notes: "Arrange driver",
    status: "UPCOMING",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validInsurance(uid) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    carrierName: "Aetna",
    planName: "Choice POS II",
    memberId: "W123456789",
    groupNumber: "GRP-8840",
    networkType: "PPO",
    annualDeductible: 2000,
    deductibleMet: 750,
    oopMax: 6000,
    oopMet: 1200,
    coinsurancePercent: 20,
    specialistCopay: 40,
    isPrimary: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("insurancePlans").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").doc("acc1").set(validAccount(ALICE_UID))
  );
});

test("Cross-user access is strictly denied across user-scoped subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").doc("acc_1").set(validAccount(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("insurancePlans").doc("ins_1").set(validInsurance(ALICE_UID))
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").doc("acc_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("insurancePlans").doc("ins_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").doc("acc_2").set(validAccount(BOB_UID))
  );
});

test("Owner can create, list, update, and delete healthcareAccounts, readings, procedures, and insurancePlans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const ts = pastTimestamp();

  await assertSucceeds(
    userDoc.set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(userDoc.collection("healthcareAccounts").doc("acc_1").set(validAccount(ALICE_UID)));
  await assertSucceeds(userDoc.collection("appointments").doc("appt_1").set(validAppointment(ALICE_UID)));
  await assertSucceeds(userDoc.collection("wearableReadings").doc("read_1").set(validReading(ALICE_UID)));
  await assertSucceeds(userDoc.collection("procedures").doc("proc_1").set(validProcedure(ALICE_UID)));
  await assertSucceeds(userDoc.collection("insurancePlans").doc("ins_1").set(validInsurance(ALICE_UID)));

  await assertSucceeds(userDoc.collection("healthcareAccounts").get());
  await assertSucceeds(userDoc.collection("appointments").get());
  await assertSucceeds(userDoc.collection("wearableReadings").get());
  await assertSucceeds(userDoc.collection("procedures").get());
  await assertSucceeds(userDoc.collection("insurancePlans").get());

  await assertSucceeds(
    userDoc.collection("procedures").doc("proc_1").update({
      completedChecklistIds: ["prep_fasting", "prep_driver"],
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(userDoc.collection("healthcareAccounts").doc("acc_1").delete());
});

test("Shadow Update Test: Ghost fields and invalid enums are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const accRef = aliceDb.collection("users").doc(ALICE_UID).collection("healthcareAccounts").doc("acc_ghost");

  const withGhost = { ...validAccount(ALICE_UID), isAdmin: true };
  await assertFails(accRef.set(withGhost));

  const badEnum = { ...validAccount(ALICE_UID), portalType: "UNKNOWN_PORTAL" };
  await assertFails(accRef.set(badEnum));
});

test("Terminal state locking prevents updating completed appointments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const apptRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_term");

  await assertSucceeds(apptRef.set(validAppointment(ALICE_UID)));
  await assertSucceeds(apptRef.update({ status: "COMPLETED", updatedAt: pastTimestamp() }));
  await assertFails(apptRef.update({ reminderEnabled: false, updatedAt: pastTimestamp() }));
});

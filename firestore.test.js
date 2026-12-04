const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "rohit_tech_001";
const BOB_UID = "other_user_002";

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

function validProfilePayload(ts = new Date(Date.now() - 2000)) {
  return {
    labName: "Maheshwari Pathology Lab",
    hospitalName: "Maheshwari Nursing Home",
    technicianName: "Rohit Kumar",
    qualification: "DMLT",
    phone: "+91 6398340539",
    address: "Maheshwari Nursing Home Campus",
    regNumber: "MPL-DMLT-01",
    footerNote: "Clinically correlate with patient symptoms.",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReportPayload(ts = new Date(Date.now() - 2000)) {
  return {
    reportNumber: "MPL-20261202-001",
    patientName: "Rajesh Sharma",
    patientAge: "42 Yrs",
    patientGender: "Male",
    patientPhone: "+91 9876543210",
    referredBy: "Dr. Maheshwari",
    sampleType: "Blood (EDTA & Serum)",
    panelNames: ["Complete Blood Count (CBC)", "Blood Sugar"],
    results: [
      {
        parameterName: "Hemoglobin (Hb)",
        category: "Hematology (CBC)",
        measuredValue: "10.8",
        numericValue: 10.8,
        unit: "g/dL",
        refMin: 13.0,
        refMax: 17.0,
        refRangeText: "13.0 - 17.0",
        status: "LOW",
      },
      {
        parameterName: "Fasting Blood Sugar",
        category: "Diabetes Profile",
        measuredValue: "156",
        numericValue: 156.0,
        unit: "mg/dL",
        refMin: 70.0,
        refMax: 100.0,
        refRangeText: "70 - 100",
        status: "HIGH",
      },
    ],
    abnormalCount: 2,
    highCount: 1,
    lowCount: 1,
    subtotalAmount: 450,
    discountAmount: 50,
    totalAmount: 400,
    paidAmount: 250,
    balanceAmount: 150,
    paymentStatus: "PARTIAL",
    clinicalNotes: "Repeat FBS after 2 weeks.",
    reportDateMillis: Date.now() - 2000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCustomTestPayload(ts = new Date(Date.now() - 2000)) {
  return {
    name: "Vitamin D (25-OH)",
    category: "Biochemistry",
    unit: "ng/mL",
    maleMin: 30.0,
    maleMax: 100.0,
    femaleMin: 30.0,
    femaleMax: 100.0,
    refRangeText: "30.0 - 100.0",
    price: 850,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reports").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set(validReportPayload())
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lab_profile").doc("default").set(validProfilePayload())
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("custom_tests").doc("test_1").set(validCustomTestPayload())
  );
});

test("Owner can create, read, list, update payment, edit, and delete reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const reportsCol = aliceDb.collection("users").doc(ALICE_UID).collection("reports");
  const createdTs = new Date(Date.now() - 10000);
  await assertSucceeds(reportsCol.doc("rep_001").set(validReportPayload(createdTs)));
  await assertSucceeds(reportsCol.doc("rep_001").get());
  await assertSucceeds(reportsCol.get());
  await assertSucceeds(
    reportsCol.doc("rep_001").update({
      paidAmount: 400,
      balanceAmount: 0,
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    reportsCol.doc("rep_001").update({
      patientName: "Rajesh K. Sharma",
      clinicalNotes: "Verified by Rohit Kumar, DMLT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(reportsCol.doc("rep_001").delete());
});

test("Owner can create and update lab_profile and custom_tests", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("lab_profile").doc("default");
  const testCol = aliceDb.collection("users").doc(ALICE_UID).collection("custom_tests");
  const createdTs = new Date(Date.now() - 8000);
  await assertSucceeds(profileRef.set(validProfilePayload(createdTs)));
  await assertSucceeds(
    profileRef.update({
      phone: "+91 6398340539",
      address: "Main Road, Maheshwari Nursing Home",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(testCol.doc("vit_d").set(validCustomTestPayload(createdTs)));
  await assertSucceeds(testCol.get());
  await assertSucceeds(testCol.doc("vit_d").update({ price: 900, updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(testCol.doc("vit_d").delete());
});

test("Cross-user isolation blocks Bob from accessing Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("reports").doc("rep_secret").set(validReportPayload());
    await db.collection("users").doc(ALICE_UID).collection("lab_profile").doc("default").set(validProfilePayload());
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_secret").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_secret").update({
      paidAmount: 0,
      balanceAmount: 400,
      paymentStatus: "DUE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_secret").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lab_profile").doc("default").get());
});

test("Red Team validation rejects ghost fields, id injection, immutable createdAt change, future timestamps, and invalid values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const reportsCol = aliceDb.collection("users").doc(ALICE_UID).collection("reports");
  await assertFails(reportsCol.doc("rep_bad_id").set({ ...validReportPayload(), id: "rep_bad_id" }));
  await assertFails(reportsCol.doc("rep_ghost").set({ ...validReportPayload(), isVerifiedAdmin: true }));
  await assertFails(reportsCol.doc("rep_future").set(validReportPayload(new Date(Date.now() + 60000))));
  await assertFails(reportsCol.doc("rep_bad_status").set({ ...validReportPayload(), paymentStatus: "FREE_HACK" }));
  await assertFails(reportsCol.doc("rep_empty").set({ ...validReportPayload(), results: [] }));
  await assertFails(reportsCol.doc("rep_neg").set({ ...validReportPayload(), totalAmount: -100 }));
  await assertSucceeds(reportsCol.doc("rep_immut").set(validReportPayload()));
  await assertFails(
    reportsCol.doc("rep_immut").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

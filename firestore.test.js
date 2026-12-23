const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_emilio";
const ADMIN_EMAIL = "boxburguertgz@gmail.com";
const EMP_UID = "emp_carlos";
const EMP_EMAIL = "carlos.mendez@gmail.com";
const STRANGER_UID = "stranger_999";
const STRANGER_EMAIL = "intruso@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ws(db) {
  return db.collection("workspaces").doc("evasoft");
}

function adminCtx() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function empCtx() {
  return testEnv
    .authenticatedContext(EMP_UID, {
      email: EMP_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function strangerCtx() {
  return testEnv
    .authenticatedContext(STRANGER_UID, {
      email: STRANGER_EMAIL,
      email_verified: true,
    })
    .firestore();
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

test("Unauthenticated users are denied across the entire workspace", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(ws(unauth).get());
  await assertFails(ws(unauth).collection("employees").get());
  await assertFails(ws(unauth).collection("folios").get());
  await assertFails(ws(unauth).collection("goals").get());
  await assertFails(ws(unauth).collection("allowedEmails").doc(EMP_EMAIL).get());
});

test("Super Admin (boxburguertgz@gmail.com) has full access; unverified email denied", async () => {
  const adminDb = adminCtx();
  const unverifiedDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const now = new Date(Date.now() - 5000);

  await assertFails(
    ws(unverifiedDb).set({
      companyName: "Grupo Evasoft",
      superAdminEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ws(adminDb).set({
      companyName: "Grupo Evasoft",
      superAdminEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ws(adminDb).collection("allowedEmails").doc(EMP_EMAIL).set({
      email: EMP_EMAIL,
      fullName: "Carlos Méndez",
      accessRole: "OPERADOR",
      employeeId: "emp_1",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ws(adminDb).collection("employees").doc("emp_1").set({
      code: "EMP-001",
      fullName: "Carlos Méndez",
      roleTitle: "Operador",
      department: "Operaciones",
      email: EMP_EMAIL,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field
  await assertFails(
    ws(adminDb).collection("employees").doc("emp_bad").set({
      code: "EMP-002",
      fullName: "Bad",
      roleTitle: "Op",
      department: "Ops",
      active: true,
      createdBy: ADMIN_UID,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Stranger Google account is blocked from workspace data and other emails", async () => {
  const adminDb = adminCtx();
  const strangerDb = strangerCtx();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    ws(adminDb).collection("allowedEmails").doc(EMP_EMAIL).set({
      email: EMP_EMAIL,
      fullName: "Carlos Méndez",
      accessRole: "OPERADOR",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Stranger can check their own email (gets null/not-found allowed), CANNOT read Carlos's email or list allowlist
  await assertSucceeds(
    ws(strangerDb).collection("allowedEmails").doc(STRANGER_EMAIL).get()
  );
  await assertFails(
    ws(strangerDb).collection("allowedEmails").doc(EMP_EMAIL).get()
  );
  await assertFails(ws(strangerDb).collection("allowedEmails").get());

  // Stranger cannot read or write operational collections
  await assertFails(ws(strangerDb).collection("employees").get());
  await assertFails(ws(strangerDb).collection("folios").get());
  await assertFails(ws(strangerDb).collection("goals").get());
  await assertFails(
    ws(strangerDb).collection("folios").doc("f1").set({
      folioNumber: "EV-2026-9999",
      title: "Intrusión",
      category: "Operaciones",
      amount: 100,
      status: "PENDIENTE",
      createdBy: STRANGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authorized active employee can read workspace and manage folios/goals, but cannot manage users/employees or delete", async () => {
  const adminDb = adminCtx();
  const empDb = empCtx();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(
    ws(adminDb).collection("allowedEmails").doc(EMP_EMAIL).set({
      email: EMP_EMAIL,
      fullName: "Carlos Méndez",
      accessRole: "OPERADOR",
      employeeId: "emp_1",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ws(adminDb).collection("employees").doc("emp_1").set({
      code: "EMP-001",
      fullName: "Carlos Méndez",
      roleTitle: "Operador",
      department: "Operaciones",
      email: EMP_EMAIL,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Can check own allowlist doc & read workspace collections
  await assertSucceeds(ws(empDb).collection("allowedEmails").doc(EMP_EMAIL).get());
  await assertSucceeds(ws(empDb).collection("employees").get());
  await assertSucceeds(ws(empDb).collection("folios").get());
  await assertSucceeds(ws(empDb).collection("goals").get());

  // Can create & update a folio
  await assertSucceeds(
    ws(empDb).collection("folios").doc("f1").set({
      folioNumber: "EV-2026-0001",
      title: "Evidencia campo",
      category: "Operaciones",
      amount: 500,
      status: "PENDIENTE",
      createdBy: EMP_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(empDb).collection("folios").doc("f1").update({
      status: "EN_REVISION",
      updatedAt: later,
    })
  );

  // Cannot delete folios, modify employees, or modify allowlist
  await assertFails(ws(empDb).collection("folios").doc("f1").delete());
  await assertFails(
    ws(empDb).collection("employees").doc("emp_2").set({
      code: "EMP-002",
      fullName: "Fake",
      roleTitle: "Op",
      department: "Ops",
      active: true,
      createdBy: EMP_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    ws(empDb).collection("allowedEmails").doc(STRANGER_EMAIL).set({
      email: STRANGER_EMAIL,
      fullName: "Friend",
      accessRole: "OPERADOR",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Suspended employee (active=false) loses access immediately", async () => {
  const adminDb = adminCtx();
  const empDb = empCtx();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(
    ws(adminDb).collection("allowedEmails").doc(EMP_EMAIL).set({
      email: EMP_EMAIL,
      fullName: "Carlos Méndez",
      accessRole: "OPERADOR",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(ws(empDb).collection("folios").get());

  // Suspend employee
  await assertSucceeds(
    ws(adminDb).collection("allowedEmails").doc(EMP_EMAIL).update({
      active: false,
      updatedAt: later,
    })
  );

  await assertFails(ws(empDb).collection("folios").get());
  await assertFails(ws(empDb).collection("employees").get());
  await assertFails(ws(empDb).collection("goals").get());
});

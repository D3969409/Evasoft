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

// --- Unauthenticated Denial ---
test("Unauthenticated user: denied across all workspace collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("employees").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("folios").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("folios")
      .doc("f1")
      .set({
        userId: ALICE_UID,
        folioNumber: "EV-2026-0001",
        title: "Unauthorized",
        category: "Operaciones",
        amount: 100,
        status: "PENDIENTE",
        createdAt: now,
        updatedAt: now,
      })
  );
});

// --- WorkspaceProfile ---
test("WorkspaceProfile: owner CRUD + private Super Admin config succeeds, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ana López",
      email: "ana@evasoft.mx",
      companyName: "Grupo Evasoft",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      superAdminName: "Emilio Dario Torres Angel",
      superAdminEmail: "emilio@evasoft.mx",
      superAdminPasswordHash: "a".repeat(64),
      superAdminPasswordSalt: "b".repeat(32),
      privateModeEnabled: true,
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
});

// --- Employees ---
test("Employees: Kotlin create/partial update/list succeed; extra @DocumentId 'id' & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const empCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("employees");

  // Empty collection list succeeds
  await assertSucceeds(empCol.get());

  await assertSucceeds(
    empCol.doc("emp_01").set({
      userId: ALICE_UID,
      code: "EMP-001",
      fullName: "Carlos Méndez",
      roleTitle: "Coordinador Operativo",
      department: "Operaciones",
      email: "carlos@evasoft.mx",
      phone: "9611234567",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle active status (matches partial update in Kotlin)
  await assertSucceeds(
    empCol.doc("emp_01").update({
      active: false,
      updatedAt: updated,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employees")
      .doc("emp_01")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("employees").get()
  );

  // Reject 'id' field in body (would clash with @DocumentId)
  await assertFails(
    empCol.doc("emp_02").set({
      id: "emp_02",
      userId: ALICE_UID,
      code: "EMP-002",
      fullName: "Extra ID",
      roleTitle: "Analista",
      department: "Admin",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    empCol.doc("emp_03").set({
      userId: ALICE_UID,
      code: "EMP-003",
      fullName: "Future User",
      roleTitle: "Analista",
      department: "Admin",
      active: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});

// --- Goals ---
test("Goals: create, progress update, and invalid status/target rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const goalsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("goals");

  await assertSucceeds(
    goalsCol.doc("goal_01").set({
      userId: ALICE_UID,
      title: "Cerrar auditoría trimestral",
      department: "Administración",
      targetValue: 100,
      currentValue: 45,
      unit: "%",
      dueDate: "2026-12-31",
      status: "ACTIVA",
      notes: "Revisión con finanzas",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    goalsCol.doc("goal_01").update({
      currentValue: 100,
      status: "COMPLETADA",
      updatedAt: updated,
    })
  );

  // Reject invalid status casing
  await assertFails(
    goalsCol.doc("goal_01").update({
      currentValue: 50,
      status: "activa",
      updatedAt: updated,
    })
  );

  // Reject targetValue <= 0
  await assertFails(
    goalsCol.doc("goal_02").set({
      userId: ALICE_UID,
      title: "Meta inválida",
      department: "Operaciones",
      targetValue: 0,
      currentValue: 0,
      unit: "Unidades",
      status: "ACTIVA",
      createdAt: created,
      updatedAt: created,
    })
  );
});

// --- Folios ---
test("Folios: create with optional compressed photo, status update, immutable folioNumber", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const foliosCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("folios");

  await assertSucceeds(
    foliosCol.doc("folio_01").set({
      userId: ALICE_UID,
      folioNumber: "EV-2026-0001",
      title: "Compra de refacciones",
      category: "Compras",
      assignedTo: "Carlos Méndez",
      amount: 4850.5,
      status: "PENDIENTE",
      notes: "Urgente para sucursal norte",
      photoBase64: "dGVzdF9pbWFnZQ==",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Status-only action update
  await assertSucceeds(
    foliosCol.doc("folio_01").update({
      status: "APROBADO",
      updatedAt: updated,
    })
  );

  // Reject mutating immutable folioNumber
  await assertFails(
    foliosCol.doc("folio_01").update({
      folioNumber: "EV-2026-9999",
      status: "APROBADO",
      updatedAt: updated,
    })
  );

  // Reject negative amount
  await assertFails(
    foliosCol.doc("folio_02").set({
      userId: ALICE_UID,
      folioNumber: "EV-2026-0002",
      title: "Monto negativo",
      category: "Operaciones",
      amount: -50,
      status: "PENDIENTE",
      createdAt: created,
      updatedAt: created,
    })
  );
});

// --- DirectoryUsers ---
test("DirectoryUsers: owner CRUD with hashed credentials succeeds, invalid role fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const usersCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("directoryUsers");

  await assertSucceeds(
    usersCol.doc("dir_01").set({
      userId: ALICE_UID,
      fullName: "Laura Sánchez",
      username: "laura.s",
      email: "laura@evasoft.mx",
      accessRole: "SUPERVISOR",
      department: "Operaciones",
      passwordHash: "c".repeat(64),
      passwordSalt: "d".repeat(32),
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    usersCol.doc("dir_02").set({
      userId: ALICE_UID,
      fullName: "Rol inválido",
      email: "x@evasoft.mx",
      accessRole: "ROOT_HACKER",
      department: "TI",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    usersCol.doc("dir_03").set({
      userId: ALICE_UID,
      fullName: "Hash gigante",
      email: "y@evasoft.mx",
      accessRole: "OPERADOR",
      department: "Operaciones",
      passwordHash: "x".repeat(300),
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

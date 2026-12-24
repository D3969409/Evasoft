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

test("Seed batch succeeds when workspaces/evasoft already exists (and overwriting createdAt is rejected)", async () => {
  const adminDb = adminCtx();
  const t1 = new Date(Date.now() - 10000);
  const t2 = new Date(Date.now() - 2000);

  // ensureWorkspaceMeta creates workspaces/evasoft first
  await assertSucceeds(
    ws(adminDb).set({
      companyName: "Grupo Evasoft",
      superAdminEmail: ADMIN_EMAIL,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Overwriting workspaces/evasoft with a new createdAt must fail (this was the bug in seedInitialData)
  await assertFails(
    ws(adminDb).set({
      companyName: "Grupo Evasoft",
      superAdminEmail: ADMIN_EMAIL,
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Fixed seedInitialData skips workspaceRef when it already exists and batch-writes seed docs
  const batch = adminDb.batch();
  batch.set(ws(adminDb).collection("employees").doc("seed_emp_1"), {
    code: "EMP-001",
    fullName: "Carlos Méndez Ruiz",
    roleTitle: "Coordinador Operativo",
    department: "Operaciones",
    phone: "9611004821",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: t2,
    updatedAt: t2,
  });
  batch.set(ws(adminDb).collection("goals").doc("seed_goal_1"), {
    title: "Reducción de tiempos de folio",
    department: "Operaciones",
    targetValue: 90,
    currentValue: 68,
    unit: "%",
    dueDate: "2026-12-31",
    status: "ACTIVA",
    notes: "Optimizar validaciones entre compras y dirección.",
    createdBy: ADMIN_UID,
    createdAt: t2,
    updatedAt: t2,
  });
  batch.set(ws(adminDb).collection("folios").doc("seed_folio_1"), {
    folioNumber: "EV-2026-0101",
    title: "Mantenimiento preventivo servidores",
    category: "Soporte",
    assignedTo: "Jorge Herrera Cruz",
    amount: 12500,
    status: "APROBADO",
    notes: "Registro inicial cargado automáticamente en la nube.",
    createdBy: ADMIN_UID,
    createdAt: t2,
    updatedAt: t2,
  });
  batch.set(ws(adminDb).collection("directoryUsers").doc("seed_super_admin"), {
    fullName: "Emilio Dario Torres Angel",
    email: ADMIN_EMAIL,
    accessRole: "SUPER_ADMIN",
    department: "Dirección General",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: t2,
    updatedAt: t2,
  });
  await assertSucceeds(batch.commit());
});

test("Workplace formRecords, learningModules, and learningProgress enforce member/admin/owner rules", async () => {
  const adminDb = adminCtx();
  const empDb = empCtx();
  const strangerDb = strangerCtx();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  // Authorize employee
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

  // Stranger is blocked from all new collections
  await assertFails(ws(strangerDb).collection("formRecords").get());
  await assertFails(ws(strangerDb).collection("learningModules").get());
  await assertFails(
    ws(strangerDb).collection("learningProgress").where("userId", "==", STRANGER_UID).get()
  );

  // Authorized employee can create & update a formRecord, cannot delete
  await assertSucceeds(
    ws(empDb).collection("formRecords").doc("fmt_1").set({
      templateType: "VIATICOS",
      folioCode: "FMT-2026-1001",
      title: "Viáticos visita sucursal",
      department: "Operaciones",
      preparedBy: "Carlos Méndez",
      recordDate: "2026-12-23",
      status: "ENVIADO",
      fields: { destino: "Tapachula", montoEstimado: "1800" },
      checklistStates: { comprobantes: true, itinerario: true },
      observations: "Salida temprana",
      signatureConfirmed: true,
      createdBy: EMP_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(empDb).collection("formRecords").doc("fmt_1").update({
      status: "APROBADO",
      updatedAt: later,
    })
  );
  await assertFails(ws(empDb).collection("formRecords").doc("fmt_1").delete());

  // Super Admin creates learning module; employee reads it but cannot mutate
  await assertSucceeds(
    ws(adminDb).collection("learningModules").doc("mod_1").set({
      title: "Inducción Grupo Evasoft",
      category: "INDUCCION",
      level: "BASICO",
      durationMinutes: 15,
      summary: "Conoce la estructura, políticas y herramientas del espacio de trabajo.",
      steps: ["Revisa el tablero principal", "Registra tus folios y formatos"],
      keyPoints: ["Usa tu correo autorizado", "Adjunta evidencia clara"],
      quizQuestion: "¿Quién autoriza nuevos correos de empleados?",
      quizOptions: ["Cualquier empleado", "El Súper Administrador", "Nadie"],
      quizCorrectIndex: 1,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(ws(empDb).collection("learningModules").get());
  await assertFails(
    ws(empDb).collection("learningModules").doc("mod_hack").set({
      title: "No permitido",
      category: "INDUCCION",
      level: "BASICO",
      durationMinutes: 5,
      summary: "Intento de escritura",
      steps: ["Paso 1"],
      keyPoints: [],
      quizQuestion: "¿Sí o no?",
      quizOptions: ["Sí", "No"],
      quizCorrectIndex: 0,
      createdBy: EMP_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employee writes ONLY their own learningProgress & queries scoped by userId
  await assertSucceeds(
    ws(empDb).collection("learningProgress").doc(`${EMP_UID}_mod_1`).set({
      userId: EMP_UID,
      userEmail: EMP_EMAIL,
      moduleId: "mod_1",
      completed: true,
      quizScore: 100,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(empDb).collection("learningProgress").where("userId", "==", EMP_UID).get()
  );
  // Employee cannot forge another user's progress or list everyone's progress
  await assertFails(
    ws(empDb).collection("learningProgress").doc(`${ADMIN_UID}_mod_1`).set({
      userId: ADMIN_UID,
      userEmail: ADMIN_EMAIL,
      moduleId: "mod_1",
      completed: true,
      quizScore: 100,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(ws(empDb).collection("learningProgress").get());

  // Super Admin can list all learningProgress and delete test records
  await assertSucceeds(ws(adminDb).collection("learningProgress").get());
  await assertSucceeds(ws(adminDb).collection("formRecords").doc("fmt_1").delete());
});

test("4-tier RBAC enforces Dirección, Gerencia, Jefatura, and Cocina permissions across operations collections", async () => {
  const direccionDb = adminCtx();
  const gerenciaDb = testEnv.authenticatedContext("uid_gerencia", { email: "gerente@gmail.com", email_verified: true }).firestore();
  const jefaturaDb = testEnv.authenticatedContext("uid_jefe", { email: "jefe@gmail.com", email_verified: true }).firestore();
  const cocinaDb = testEnv.authenticatedContext("uid_cocina", { email: "cocina@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  // Register Gerencia, Jefatura (dk_box), Cocina (dk_box)
  await assertSucceeds(
    ws(direccionDb).collection("allowedEmails").doc("gerente@gmail.com").set({
      email: "gerente@gmail.com",
      fullName: "Karla Gerente",
      accessRole: "ADMIN",
      jobPosition: "GERENTE_OPERACIONES",
      unitId: "TODAS",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(direccionDb).collection("allowedEmails").doc("jefe@gmail.com").set({
      email: "jefe@gmail.com",
      fullName: "Luis Jefe",
      accessRole: "SUPERVISOR",
      jobPosition: "JEFE_COCINA",
      unitId: "dk_box",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(direccionDb).collection("allowedEmails").doc("cocina@gmail.com").set({
      email: "cocina@gmail.com",
      fullName: "Erick Cocinero",
      accessRole: "OPERADOR",
      jobPosition: "COCINERO",
      unitId: "dk_box",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Business units: Dirección writes, everyone reads
  await assertSucceeds(
    ws(direccionDb).collection("businessUnits").doc("dk_box").set({
      name: "Dark Kitchen Box",
      shortName: "DK Box",
      weeklySalesGoal: 119000,
      prodCostTargetPct: 44,
      appTaxPct: 11,
      indirectCostPct: 3.2,
      rentPct: 6,
      staffFoodPct: 1.8,
      payrollPct: 15,
      minAppRating: 4.6,
      maxWeeklyComplaints: 15,
      hasAppChannels: true,
      stores: ["Box Burguer", "Wings Box"],
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(ws(cocinaDb).collection("businessUnits").get());
  await assertFails(ws(gerenciaDb).collection("businessUnits").doc("dk_box").update({ weeklySalesGoal: 1000, updatedAt: later }));

  // Daily values cuts: Jefatura+ (scoped to unit) writes/reads; Cocina DENIED
  await assertSucceeds(
    ws(jefaturaDb).collection("dailyCuts").doc("cut_box_1").set({
      unitId: "dk_box",
      folioCode: "CVD-2026-001",
      date: "2026-12-23",
      shift: "Completo",
      storeSales: { "Box Burguer": { UBER: 1200, VENTA_FISICA: 500 } },
      cashPhysicalReceived: 500,
      bankTransferReceived: 0,
      terminalCardReceived: 0,
      supplierExpenses: {},
      appRatingAvg: 4.8,
      complaintsCount: 1,
      deliveredBy: "Luis Jefe",
      receivedBy: "Emilio",
      createdBy: "uid_jefe",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(ws(gerenciaDb).collection("dailyCuts").get());
  await assertSucceeds(ws(jefaturaDb).collection("dailyCuts").where("unitId", "==", "dk_box").get());
  await assertFails(ws(jefaturaDb).collection("dailyCuts").where("unitId", "==", "dk_furia").get());
  await assertFails(ws(cocinaDb).collection("dailyCuts").where("unitId", "==", "dk_box").get());

  // Preliminary cuts: Cocina allowed within own unit, denied on another unit
  await assertSucceeds(
    ws(cocinaDb).collection("preliminaryCuts").doc("pre_1").set({
      unitId: "dk_box",
      folioCode: "PRE-001",
      date: "2026-12-23",
      shift: "Vespertino",
      openingCash: 1000,
      lastOrderNumbers: { "Box Burguer": { UBER: "45" } },
      closingCashDelivered: 2500,
      deliveredBy: "Erick Cocinero",
      receivedBy: "Luis Jefe",
      createdBy: "uid_cocina",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    ws(cocinaDb).collection("preliminaryCuts").doc("pre_other").set({
      unitId: "dk_furia",
      folioCode: "PRE-002",
      date: "2026-12-23",
      shift: "Vespertino",
      openingCash: 1000,
      lastOrderNumbers: {},
      closingCashDelivered: 1200,
      deliveredBy: "Erick",
      receivedBy: "Jefe",
      createdBy: "uid_cocina",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Real operating costs: Dirección writes, Gerencia reads, Jefatura/Cocina DENIED
  await assertSucceeds(
    ws(direccionDb).collection("unitCosts").doc("cost_1").set({
      unitId: "dk_box",
      date: "2026-12-23",
      servicesCost: 1200,
      rentCost: 7000,
      indirectCost: 800,
      payrollCost: 3000,
      staffFoodCost: 400,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(ws(gerenciaDb).collection("unitCosts").get());
  await assertFails(
    ws(gerenciaDb).collection("unitCosts").doc("cost_2").set({
      unitId: "dk_box",
      date: "2026-12-23",
      servicesCost: 100,
      rentCost: 0,
      indirectCost: 0,
      payrollCost: 0,
      staffFoodCost: 0,
      createdBy: "uid_gerencia",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(ws(jefaturaDb).collection("unitCosts").get());
  await assertFails(ws(cocinaDb).collection("unitCosts").get());

  // Supervision visits & Staff credits: Gerencia+ only; Jefatura/Cocina DENIED
  await assertSucceeds(
    ws(gerenciaDb).collection("supervisionVisits").doc("sup_1").set({
      unitId: "dk_box",
      date: "2026-12-23",
      supervisorName: "Karla Gerente",
      equipmentList: ["Plancha", "Freidora"],
      itemStatuses: { Plancha: "CUMPLE", Freidora: "NO_CUMPLE" },
      itemNotes: { Freidora: "Requiere limpieza" },
      itemPhotos: {},
      overallScorePct: 50,
      createdBy: "uid_gerencia",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(ws(jefaturaDb).collection("supervisionVisits").get());
  await assertFails(ws(cocinaDb).collection("staffCredits").get());

  // Attendance: Jefatura+ scoped by unit; Cocina DENIED
  await assertSucceeds(
    ws(jefaturaDb).collection("attendanceRecords").doc("att_1").set({
      unitId: "dk_box",
      date: "2026-12-23",
      employeeId: "emp_1",
      employeeName: "Erick Cocinero",
      jobPosition: "COCINERO",
      status: "PRESENTE",
      dailyWage: 320,
      extraPay: 0,
      deduction: 0,
      createdBy: "uid_jefe",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(ws(cocinaDb).collection("attendanceRecords").where("unitId", "==", "dk_box").get());

  // Work tasks & handoff: Gerencia creates, Jefatura & Cocina can update/transfer within dk_box
  await assertSucceeds(
    ws(gerenciaDb).collection("workTasks").doc("task_1").set({
      unitId: "dk_box",
      title: "Limpiar freidora",
      description: "Limpieza profunda fin de turno",
      assignedBy: "Karla Gerente",
      assignedTo: "Luis Jefe",
      dueDate: "2026-12-23",
      priority: "ALTA",
      status: "PENDIENTE",
      transferHistory: [],
      createdBy: "uid_gerencia",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(jefaturaDb).collection("workTasks").doc("task_1").update({
      assignedTo: "Erick Cocinero",
      status: "TRASPASADA",
      transferHistory: ["Karla Gerente -> Luis Jefe -> Erick Cocinero"],
      updatedAt: later,
    })
  );
  await assertSucceeds(
    ws(cocinaDb).collection("workTasks").doc("task_1").update({
      status: "COMPLETADA",
      completionNote: "Lista y sanitizada",
      updatedAt: later,
    })
  );
  await assertFails(ws(cocinaDb).collection("workTasks").doc("task_1").delete());
  await assertSucceeds(ws(gerenciaDb).collection("workTasks").doc("task_1").delete());

  // NOM-251 module creation by Gerencia allowed, deletion denied for Gerencia
  await assertSucceeds(
    ws(gerenciaDb).collection("learningModules").doc("mod_receta_1").set({
      title: "Receta Box Burguer Clásica",
      category: "RECETARIOS",
      level: "BASICO",
      durationMinutes: 10,
      summary: "Gramajes y montaje oficial de Box Burguer.",
      steps: ["Sellar carne sirloin", "Tostar pan brioche"],
      keyPoints: ["71 °C interno"],
      quizQuestion: "¿Qué pan usa?",
      quizOptions: ["Brioche", "Bolillo"],
      quizCorrectIndex: 0,
      createdBy: "uid_gerencia",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(ws(gerenciaDb).collection("learningModules").doc("mod_receta_1").delete());
  await assertSucceeds(ws(direccionDb).collection("learningModules").doc("mod_receta_1").delete());

  // 57-item Apertura checklist (Mercadito de Sabores) allowed + Jefatura sign-off (reviewedBy)
  const aperturaChecks = {};
  for (let i = 1; i <= 57; i++) {
    aperturaChecks[`ap_${String(i).padStart(2, "0")}`] = i % 2 === 0;
  }
  await assertSucceeds(
    ws(cocinaDb).collection("shiftChecklists").doc("chk_ap_57").set({
      unitId: "dk_box",
      type: "APERTURA",
      date: "2026-12-23",
      dayLabel: "Miércoles",
      checkedItems: aperturaChecks,
      notes: "Sin faltantes críticos",
      completedBy: "Erick Cocinero",
      createdBy: "uid_cocina",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ws(jefaturaDb).collection("shiftChecklists").doc("chk_ap_57").update({
      reviewedBy: "Luis Jefe",
      updatedAt: later,
    })
  );
  // Over 100 keys still rejected
  const oversizedChecks = {};
  for (let i = 1; i <= 101; i++) {
    oversizedChecks[`k_${i}`] = true;
  }
  await assertFails(
    ws(cocinaDb).collection("shiftChecklists").doc("chk_bad").set({
      unitId: "dk_box",
      type: "APERTURA",
      date: "2026-12-23",
      checkedItems: oversizedChecks,
      completedBy: "Erick Cocinero",
      createdBy: "uid_cocina",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Checklist photo evidence and Dirección / Gerencia Administrativa approval workflow", async () => {
  const direccionDb = testEnv.authenticatedContext("uid_dir", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const gAdminDb = testEnv.authenticatedContext("uid_gadm", { email: "gadmin@grupoevasoft.mx", email_verified: true }).firestore();
  const gOpsDb = testEnv.authenticatedContext("uid_gops", { email: "gops@grupoevasoft.mx", email_verified: true }).firestore();
  const cocinaDb = testEnv.authenticatedContext("uid_coc", { email: "coc@grupoevasoft.mx", email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(ws(direccionDb).collection("allowedEmails").doc("gadmin@grupoevasoft.mx").set({
    email: "gadmin@grupoevasoft.mx", fullName: "Ana Admin", accessRole: "ADMIN", jobPosition: "GERENTE_ADMINISTRATIVO", unitId: "TODAS", active: true, createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(ws(direccionDb).collection("allowedEmails").doc("gops@grupoevasoft.mx").set({
    email: "gops@grupoevasoft.mx", fullName: "Karla Ops", accessRole: "ADMIN", jobPosition: "GERENTE_OPERACIONES", unitId: "TODAS", active: true, createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(ws(direccionDb).collection("allowedEmails").doc("coc@grupoevasoft.mx").set({
    email: "coc@grupoevasoft.mx", fullName: "Erick Cocina", accessRole: "OPERADOR", jobPosition: "COCINERO", unitId: "dk_box", active: true, createdAt: now, updatedAt: now,
  }));

  // Cocina creates checklist with photo evidence and sends for approval (ENVIADO)
  await assertSucceeds(ws(cocinaDb).collection("shiftChecklists").doc("chk_ev_1").set({
    unitId: "dk_box",
    type: "INTERMEDIO",
    date: "2026-12-23",
    checkedItems: { int_01: true },
    evidencePhotos: { "4:00 PM": "data_base64_stub" },
    completedBy: "Erick Cocina",
    approvalStatus: "ENVIADO",
    submittedBy: "Erick Cocina",
    createdBy: "uid_coc",
    createdAt: now,
    updatedAt: now,
  }));

  // Cocina cannot self-approve
  await assertFails(ws(cocinaDb).collection("shiftChecklists").doc("chk_ev_1").update({
    approvalStatus: "APROBADO",
    approvedBy: "Erick Cocina",
    updatedAt: later,
  }));

  // Gerente de Operaciones cannot approve (only Dirección or Gerente Administrativo)
  await assertFails(ws(gOpsDb).collection("shiftChecklists").doc("chk_ev_1").update({
    approvalStatus: "APROBADO",
    approvedBy: "Karla Ops",
    updatedAt: later,
  }));

  // Gerente Administrativo CAN approve
  await assertSucceeds(ws(gAdminDb).collection("shiftChecklists").doc("chk_ev_1").update({
    approvalStatus: "APROBADO",
    approvedBy: "Ana Admin",
    approvalNote: "Evidencias completas",
    updatedAt: later,
  }));

  // FormRecord create & Dirección approve works
  await assertSucceeds(ws(cocinaDb).collection("formRecords").doc("frm_1").set({
    templateType: "BITACORA_DIARIA",
    folioCode: "BIT-2026-1001",
    title: "Bitácora turno",
    department: "Cocina",
    preparedBy: "Erick Cocina",
    recordDate: "2026-12-23",
    status: "ENVIADO",
    fields: { turno: "Matutino" },
    checklistStates: { item1: true },
    signatureConfirmed: true,
    approvalStatus: "ENVIADO",
    submittedBy: "Erick Cocina",
    createdBy: "uid_coc",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(ws(direccionDb).collection("formRecords").doc("frm_1").update({
    status: "APROBADO",
    approvalStatus: "APROBADO",
    approvedBy: "Dirección General",
    approvalNote: "OK",
    updatedAt: later,
  }));
});




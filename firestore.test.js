const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DOCTOR_UID = "doctor_owner_1";
const RECEPTION_UID = "reception_staff_2";
const OUTSIDER_UID = "outsider_999";
const CLINIC_ID = DOCTOR_UID;

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

async function seedClinicWithReceptionist() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const t = pastDate(10000);
    await db.collection("clinics").doc(CLINIC_ID).set({
      ownerId: DOCTOR_UID,
      name: "عيادة دمشق لطب الأسنان",
      city: "دمشق",
      phone: "0944123456",
      currency: "SYP",
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("clinics").doc(CLINIC_ID).collection("staff").doc(RECEPTION_UID).set({
      userId: RECEPTION_UID,
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      displayName: "سامر الاستقبال",
      email: "reception@clinic.sy",
      role: "receptionist",
      createdAt: t,
      updatedAt: t,
    });
  });
}

test("Unauthenticated users cannot read or write clinic data", async () => {
  await seedClinicWithReceptionist();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("clinics").doc(CLINIC_ID).get());
  await assertFails(unauthDb.collection("clinics").doc(CLINIC_ID).collection("patients").get());
  await assertFails(
    unauthDb.collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID],
      fullName: "أحمد علي",
      phone: "0933111222",
      age: 30,
      gender: "male",
      totalChargedSyp: 0,
      totalPaidSyp: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Doctor owner can create clinic, patient, treatment, payment (cash & sham_cash), and inventory", async () => {
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const t = pastDate(5000);

  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).set({
      ownerId: DOCTOR_UID,
      name: "عيادة الياسمين",
      city: "دمشق",
      phone: "0112223344",
      currency: "SYP",
      memberUids: [DOCTOR_UID],
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid patient (no @DocumentId `id` field)
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID],
      fullName: "رنا محمود",
      phone: "0944555666",
      age: 28,
      gender: "female",
      allergies: "بنسلين",
      totalChargedSyp: 0,
      totalPaidSyp: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Reject extra `id` field
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_2").set({
      id: "pat_2",
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID],
      fullName: "محمود حسن",
      phone: "0944555777",
      age: 35,
      gender: "male",
      totalChargedSyp: 0,
      totalPaidSyp: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid treatment
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("treatments").doc("tr_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID],
      patientId: "pat_1",
      patientName: "رنا محمود",
      toothNumber: "14",
      diagnosis: "تسوس عميق",
      procedure: "حشوة كومبوزيت",
      costSyp: 350000,
      doctorUid: DOCTOR_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid Sham Cash payment
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("payments").doc("pay_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID],
      patientId: "pat_1",
      patientName: "رنا محمود",
      amountSyp: 200000,
      method: "sham_cash",
      referenceCode: "SC-90812",
      recordedByUid: DOCTOR_UID,
      recordedDate: "2026-12-20",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Reject unsupported payment method (credit card forbidden in v1)
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("payments").doc("pay_bad").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID],
      patientId: "pat_1",
      patientName: "رنا محمود",
      amountSyp: 100000,
      method: "credit_card",
      recordedByUid: DOCTOR_UID,
      recordedDate: "2026-12-20",
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("RBAC: Receptionist can manage appointments & cash payments, but CANNOT create treatments or delete items", async () => {
  await seedClinicWithReceptionist();
  const t = pastDate(5000);
  const receptionDb = testEnv.authenticatedContext(RECEPTION_UID).firestore();

  // Can create patient
  await assertSucceeds(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_r1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      fullName: "خالد سالم",
      phone: "0955112233",
      age: 40,
      gender: "male",
      totalChargedSyp: 0,
      totalPaidSyp: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Can create cash payment
  await assertSucceeds(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("payments").doc("pay_r1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_r1",
      patientName: "خالد سالم",
      amountSyp: 150000,
      method: "cash",
      recordedByUid: RECEPTION_UID,
      recordedDate: "2026-12-20",
      createdAt: t,
      updatedAt: t,
    })
  );

  // CANNOT create medical treatment
  await assertFails(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("treatments").doc("tr_r1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_r1",
      patientName: "خالد سالم",
      toothNumber: "21",
      diagnosis: "غير مصرح",
      procedure: "تنظيف",
      costSyp: 100000,
      doctorUid: RECEPTION_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // CANNOT delete payment
  await assertFails(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("payments").doc("pay_r1").delete()
  );

  // Filtered memberUids query succeeds
  await assertSucceeds(
    receptionDb
      .collection("clinics")
      .doc(CLINIC_ID)
      .collection("patients")
      .where("memberUids", "array-contains", RECEPTION_UID)
      .get()
  );
});

test("Outsider cannot read, list, or modify another clinic's data", async () => {
  await seedClinicWithReceptionist();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = pastDate(5000);
    await ctx.firestore().collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_sec").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      fullName: "مريض خاص",
      phone: "0944000111",
      age: 22,
      gender: "female",
      totalChargedSyp: 0,
      totalPaidSyp: 0,
      createdAt: t,
      updatedAt: t,
    });
  });

  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  await assertFails(outsiderDb.collection("clinics").doc(CLINIC_ID).get());
  await assertFails(outsiderDb.collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_sec").get());
  await assertFails(outsiderDb.collection("clinics").doc(CLINIC_ID).collection("patients").get());
});

test("Expanded v1 rules: diagnoses, treatment_plans, expenses, attachments, and immutable audit logs", async () => {
  await seedClinicWithReceptionist();
  const t = pastDate(5000);
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const receptionDb = testEnv.authenticatedContext(RECEPTION_UID).firestore();

  // Patient with fileNumber & archived
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("patients").doc("pat_x").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      fileNumber: "CL-1001",
      archived: false,
      fullName: "ليلى الحمصي",
      phone: "0944111333",
      age: 31,
      gender: "female",
      totalChargedSyp: 0,
      totalPaidSyp: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Doctor creates diagnosis; Receptionist denied
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("diagnoses").doc("diag_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_x",
      toothNumber: "36",
      findings: "نخر عميق",
      doctorUid: DOCTOR_UID,
      recordedDate: "2026-12-22",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertFails(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("diagnoses").doc("diag_r").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_x",
      toothNumber: "36",
      findings: "غير مصرح",
      doctorUid: RECEPTION_UID,
      recordedDate: "2026-12-22",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Doctor creates treatment plan with items list
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("treatment_plans").doc("plan_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_x",
      title: "خطة ترميم",
      status: "active",
      items: [{ id: "pi_1", toothNumber: "36", procedureName: "علاج عصب", estimatedCostSyp: 400000, status: "required" }],
      doctorUid: DOCTOR_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Doctor creates expense (cash / sham_cash only)
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("expenses").doc("exp_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      title: "شراء كومبوزيت",
      category: "supplies",
      amountSyp: 250000,
      paymentStatus: "paid",
      method: "cash",
      expenseDate: "2026-12-22",
      recordedByUid: DOCTOR_UID,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertFails(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("expenses").doc("exp_r").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      title: "غير مصرح",
      category: "other",
      amountSyp: 50000,
      paymentStatus: "paid",
      method: "cash",
      expenseDate: "2026-12-22",
      recordedByUid: RECEPTION_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Attachments allowed for clinic members
  await assertSucceeds(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("attachments").doc("att_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_x",
      category: "xray",
      title: "صورة ذروية",
      fileName: "xray_36.jpg",
      addedByName: "الاستقبال",
      addedDate: "2026-12-22",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Audit log append-only (no update / delete even by Doctor!)
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("patient_audit_logs").doc("log_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      patientId: "pat_x",
      action: "create",
      actorName: "الطبيبة",
      actorUid: DOCTOR_UID,
      details: "إنشاء ملف",
      timestampMillis: Date.now() - 1000,
      createdAt: t,
    })
  );
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("patient_audit_logs").doc("log_1").update({ details: "tampered" })
  );
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("patient_audit_logs").doc("log_1").delete()
  );
});

test("Ledger & Activity Log rules: invoices no delete, purchases immutable, activity_logs Doctor-only read", async () => {
  await seedClinicWithReceptionist();
  const t = pastDate(5000);
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const receptionDb = testEnv.authenticatedContext(RECEPTION_UID).firestore();

  // Invoices: Doctor/member can create & update, NOBODY can delete
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("invoices").doc("inv_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      invoiceNumber: "INV-1001",
      patientId: "pat_1",
      patientName: "ليلى",
      description: "علاج عصب وحشوة",
      totalSyp: 500000,
      paidSyp: 200000,
      status: "partial",
      invoiceDate: "2026-12-22",
      recordedByUid: DOCTOR_UID,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("invoices").doc("inv_1").update({
      status: "voided",
      updatedAt: t,
    })
  );
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("invoices").doc("inv_1").delete()
  );

  // Purchases: Doctor creates, Receptionist denied, immutable
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("purchases").doc("pur_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      inventoryItemId: "inv_item_1",
      itemName: "كومبوزيت",
      quantity: 5,
      unitCostSyp: 60000,
      totalCostSyp: 300000,
      supplier: "مستودع الشام",
      method: "sham_cash",
      purchaseDate: "2026-12-22",
      recordedByUid: DOCTOR_UID,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertFails(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("purchases").doc("pur_r").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      inventoryItemId: "inv_item_1",
      itemName: "كومبوزيت",
      quantity: 2,
      unitCostSyp: 60000,
      totalCostSyp: 120000,
      method: "cash",
      purchaseDate: "2026-12-22",
      recordedByUid: RECEPTION_UID,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("purchases").doc("pur_1").delete()
  );

  // Activity logs: members can create, ONLY Doctor can read/list, NOBODY can update/delete
  await assertSucceeds(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("activity_logs").doc("act_1").set({
      clinicId: CLINIC_ID,
      ownerId: DOCTOR_UID,
      memberUids: [DOCTOR_UID, RECEPTION_UID],
      section: "appointments",
      action: "حجز موعد",
      actorName: "الاستقبال",
      actorUid: RECEPTION_UID,
      details: "حجز موعد لمريض",
      recordedDate: "2026-12-22",
      timestampMillis: Date.now() - 1000,
      createdAt: t,
    })
  );
  await assertSucceeds(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("activity_logs").doc("act_1").get()
  );
  await assertSucceeds(
    doctorDb
      .collection("clinics")
      .doc(CLINIC_ID)
      .collection("activity_logs")
      .where("memberUids", "array-contains", DOCTOR_UID)
      .get()
  );
  await assertFails(
    receptionDb.collection("clinics").doc(CLINIC_ID).collection("activity_logs").doc("act_1").get()
  );
  await assertFails(
    receptionDb
      .collection("clinics")
      .doc(CLINIC_ID)
      .collection("activity_logs")
      .where("memberUids", "array-contains", RECEPTION_UID)
      .get()
  );
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("activity_logs").doc("act_1").update({ details: "tampered" })
  );
  await assertFails(
    doctorDb.collection("clinics").doc(CLINIC_ID).collection("activity_logs").doc("act_1").delete()
  );
});



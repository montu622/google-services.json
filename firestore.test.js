const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_1";
const OP_UID = "operator_emp_1";
const CUST_UID = "customer_user_1";
const OTHER_UID = "other_user_9";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const SAMPLE_SALT = "a1b2c3d4e5f60718293a4b5c6d7e8f90";
const SAMPLE_HASH =
  "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

function pastDate(msAgo = 5000) {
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

test("Public guest: can submit valid connection request without login, cannot read or tamper", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    unauthDb.collection("connection_requests").doc("req_001").set({
      fullName: "করিম উদ্দিন",
      phone: "01711223344",
      area: "মিরপুর-১০",
      address: "বাড়ি ১২, রোড ৪, ব্লক এ",
      nidNumber: "1990123456789",
      packageSpeed: "25 Mbps",
      packagePrice: 465,
      note: "সকালে সংযোগ চাই",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject price mismatch (tampered 25 Mbps for 400 Tk)
  await assertFails(
    unauthDb.collection("connection_requests").doc("req_bad").set({
      fullName: "করিম উদ্দিন",
      phone: "01711223344",
      area: "মিরপুর-১০",
      address: "বাড়ি ১২, রোড ৪",
      packageSpeed: "25 Mbps",
      packagePrice: 400,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject guest trying to read PII requests
  await assertFails(unauthDb.collection("connection_requests").get());
  await assertFails(unauthDb.collection("connection_requests").doc("req_001").get());
});

test("Admin (verified owner email): can configure admin_config, create operator, and view all data", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "montu622@gmail.com",
      email_verified: true,
    })
    .firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "montu622@gmail.com",
      createdAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("admin_config").doc("primary").set({
      userId: ADMIN_UID,
      adminUsername: "mashfi_admin",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      portalUrl: "https://asthatec.net/bo/web",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("operators").doc("OP101").set({
      userId: ADMIN_UID,
      operatorCode: "OP101",
      fullName: "রহিম মিয়া",
      phone: "01712000111",
      area: "সদর",
      roleTitle: "লাইনম্যান",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(adminDb.collection("operators").get());
  await assertSucceeds(adminDb.collection("transactions").get());
  await assertSucceeds(adminDb.collection("connection_requests").get());
});

test("Spoofed unverified owner email: denied admin privileges", async () => {
  const spoofDb = testEnv
    .authenticatedContext(OTHER_UID, {
      email: "montu622@gmail.com",
      email_verified: false,
    })
    .firestore();
  const created = pastDate(5000);

  await assertFails(
    spoofDb.collection("admins").doc(OTHER_UID).set({
      userId: OTHER_UID,
      email: "montu622@gmail.com",
      createdAt: created,
    })
  );
  await assertFails(spoofDb.collection("admin_config").doc("primary").get());
  await assertFails(spoofDb.collection("operators").get());
});

test("Operator flow: bind device, create session, record own transactions, denied admin actions", async () => {
  const created = pastDate(15000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("operators").doc("OP101").set({
      userId: ADMIN_UID,
      operatorCode: "OP101",
      fullName: "রহিম মিয়া",
      phone: "01712000111",
      area: "সদর",
      roleTitle: "কালেক্টর",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: "",
      createdAt: created,
      updatedAt: created,
    });
  });

  const opDb = testEnv.authenticatedContext(OP_UID).firestore();

  // Operator reads own operator record and binds UID
  await assertSucceeds(opDb.collection("operators").doc("OP101").get());
  await assertSucceeds(
    opDb.collection("operators").doc("OP101").update({
      assignedUid: OP_UID,
      updatedAt: pastDate(2000),
    })
  );

  // Another user cannot hijack bound operator
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    otherDb.collection("operators").doc("OP101").update({
      assignedUid: OTHER_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Operator writes session linked to bound operator
  await assertSucceeds(
    opDb.collection("operator_sessions").doc(OP_UID).set({
      userId: OP_UID,
      operatorId: "OP101",
      operatorName: "রহিম মিয়া",
      active: true,
      createdAt: created,
      updatedAt: pastDate(2000),
    })
  );

  // Operator creates ledger transaction
  await assertSucceeds(
    opDb.collection("transactions").doc("tx_001").set({
      userId: OP_UID,
      operatorCode: "OP101",
      operatorName: "রহিম মিয়া",
      txType: "INCOME",
      category: "মাসিক বিল",
      customerId: "MSF-105",
      customerName: "জামাল হোসেন",
      amount: 465,
      monthLabel: "ডিসেম্বর ২০২৬",
      note: "নগদ গ্রহণ",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Operator can query own transactions; cannot list all transactions unfiltered
  await assertSucceeds(
    opDb.collection("transactions").where("userId", "==", OP_UID).get()
  );
  await assertFails(opDb.collection("transactions").get());

  // Operator cannot access admin_config or delete operators
  await assertFails(opDb.collection("admin_config").doc("primary").get());
  await assertFails(opDb.collection("operators").doc("OP101").delete());
});

test("Customer complaints: customer submits and lists only own, staff resolves", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("operators").doc("OP101").set({
      userId: ADMIN_UID,
      operatorCode: "OP101",
      fullName: "রহিম মিয়া",
      phone: "01712000111",
      area: "সদর",
      roleTitle: "টেকনিশিয়ান",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: OP_UID,
      createdAt: created,
      updatedAt: created,
    });
    await ctx.firestore().collection("operator_sessions").doc(OP_UID).set({
      userId: OP_UID,
      operatorId: "OP101",
      operatorName: "রহিম মিয়া",
      active: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const custDb = testEnv.authenticatedContext(CUST_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const opDb = testEnv.authenticatedContext(OP_UID).firestore();

  await assertSucceeds(
    custDb.collection("complaints").doc("cmp_001").set({
      userId: CUST_UID,
      customerId: "MSF-202",
      customerName: "সালমা বেগম",
      phone: "01715556666",
      area: "পূর্ব পাড়া",
      category: "ইন্টারনেট নেই",
      description: "রাউটারে লাল বাতি জ্বলছে সকাল থেকে",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field `id`
  await assertFails(
    custDb.collection("complaints").doc("cmp_bad").set({
      id: "cmp_bad",
      userId: CUST_UID,
      customerId: "MSF-202",
      customerName: "সালমা বেগম",
      phone: "01715556666",
      area: "পূর্ব পাড়া",
      category: "ধীর গতি",
      description: "গতি কম পাচ্ছি",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Customer sees only own complaints
  await assertSucceeds(
    custDb.collection("complaints").where("userId", "==", CUST_UID).get()
  );
  await assertFails(otherDb.collection("complaints").doc("cmp_001").get());
  await assertFails(otherDb.collection("complaints").get());

  // Staff updates complaint status to RESOLVED
  await assertSucceeds(
    opDb.collection("complaints").doc("cmp_001").update({
      status: "RESOLVED",
      assignedOperatorId: "OP101",
      resolutionNote: "ফাইবার ক্যাবল জয়েন্ট ঠিক করা হয়েছে",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: non-admin operator cannot modify RESOLVED complaint
  await assertFails(
    opDb.collection("complaints").doc("cmp_001").update({
      status: "PENDING",
      updatedAt: pastDate(500),
    })
  );
});

test("Employee Gmail-linked operator: verified matching Gmail can query/bind, wrong or unverified Gmail denied", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "montu622@gmail.com",
      email_verified: true,
    })
    .firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    adminDb.collection("operators").doc("ASAD001").set({
      userId: ADMIN_UID,
      operatorCode: "ASAD001",
      email: "asad.staff@gmail.com",
      fullName: "আসাদ",
      phone: "01613907896",
      area: "ছয়ঘরিয়া",
      roleTitle: "টেকনিশিয়ান",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Employee with matching verified Gmail can query, read, and bind own UID
  const asadDb = testEnv
    .authenticatedContext("asad_uid_1", {
      email: "asad.staff@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    asadDb.collection("operators").where("email", "==", "asad.staff@gmail.com").get()
  );
  await assertSucceeds(asadDb.collection("operators").doc("ASAD001").get());
  await assertSucceeds(
    asadDb.collection("operators").doc("ASAD001").update({
      assignedUid: "asad_uid_1",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    asadDb.collection("operator_sessions").doc("asad_uid_1").set({
      userId: "asad_uid_1",
      operatorId: "ASAD001",
      operatorName: "আসাদ",
      active: true,
      createdAt: created,
      updatedAt: pastDate(2000),
    })
  );

  // Wrong Gmail cannot read/list or hijack
  const strangerDb = testEnv
    .authenticatedContext("stranger_uid", {
      email: "stranger@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(
    strangerDb.collection("operators").where("email", "==", "asad.staff@gmail.com").get()
  );
  await assertFails(strangerDb.collection("operators").doc("ASAD001").get());
  await assertFails(
    strangerDb.collection("operators").doc("ASAD001").update({
      assignedUid: "stranger_uid",
      updatedAt: pastDate(1000),
    })
  );

  // Spoofed unverified Gmail cannot read/list or bind
  const unverifiedDb = testEnv
    .authenticatedContext("spoof_asad", {
      email: "asad.staff@gmail.com",
      email_verified: false,
    })
    .firestore();
  await assertFails(
    unverifiedDb.collection("operators").where("email", "==", "asad.staff@gmail.com").get()
  );
  await assertFails(unverifiedDb.collection("operators").doc("ASAD001").get());

  // Mixed-case email stored in operators doc can still be read/bound by verified lowercase Gmail
  await assertSucceeds(
    adminDb.collection("operators").doc("MIXED1").set({
      userId: ADMIN_UID,
      operatorCode: "MIXED1",
      email: "Mixed.Op@Gmail.com",
      fullName: "মিক্সড অপারেটর",
      phone: "01710000111",
      area: "উত্তর পাড়া",
      roleTitle: "টেকনিশিয়ান",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  const mixedOpDb = testEnv
    .authenticatedContext("mixed_uid_1", {
      email: "mixed.op@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(mixedOpDb.collection("operators").doc("MIXED1").get());
  await assertSucceeds(
    mixedOpDb.collection("operators").doc("MIXED1").update({
      assignedUid: "mixed_uid_1",
      updatedAt: pastDate(1500),
    })
  );
});

test("Customer account flow & WhatsApp fields: admin creates, customer binds, hijack denied", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "montu622@gmail.com",
      email_verified: true,
    })
    .firestore();
  const created = pastDate(10000);

  // Admin creates operator with WhatsApp number
  await assertSucceeds(
    adminDb.collection("operators").doc("ANIS001").set({
      userId: ADMIN_UID,
      operatorCode: "ANIS001",
      email: "anisur@gmail.com",
      fullName: "আনিসুর",
      phone: "01711000222",
      whatsappNumber: "01711000222",
      area: "পূর্ব পাড়া",
      roleTitle: "টেকনিশিয়ান",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin creates customer ID + password + WhatsApp
  await assertSucceeds(
    adminDb.collection("customers").doc("MSF-301").set({
      userId: ADMIN_UID,
      customerCode: "MSF-301",
      fullName: "কামাল উদ্দিন",
      phone: "01718889999",
      whatsappNumber: "01718889999",
      area: "বাজার রোড",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  const custDb = testEnv.authenticatedContext(CUST_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Customer cannot list all customers
  await assertFails(custDb.collection("customers").get());

  // Customer reads unbound own ID and binds device UID
  await assertSucceeds(custDb.collection("customers").doc("MSF-301").get());
  await assertSucceeds(
    custDb.collection("customers").doc("MSF-301").update({
      assignedUid: CUST_UID,
      updatedAt: pastDate(2000),
    })
  );

  // Another user cannot read or hijack already-bound customer
  await assertFails(otherDb.collection("customers").doc("MSF-301").get());
  await assertFails(
    otherDb.collection("customers").doc("MSF-301").update({
      assignedUid: OTHER_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Customer submits complaint with mandatory WhatsApp number
  await assertSucceeds(
    custDb.collection("complaints").doc("cmp_wa_01").set({
      userId: CUST_UID,
      customerId: "MSF-301",
      customerName: "কামাল উদ্দিন",
      phone: "01718889999",
      whatsappNumber: "01718889999",
      area: "বাজার রোড",
      category: "ইন্টারনেট নেই",
      description: "সকাল থেকে লাইন বন্ধ আছে",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Customer auto-saves updated WhatsApp number to their customer profile; cannot tamper with active/name
  await assertSucceeds(
    custDb.collection("customers").doc("MSF-301").update({
      assignedUid: CUST_UID,
      whatsappNumber: "01819998888",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    custDb.collection("customers").doc("MSF-301").update({
      assignedUid: CUST_UID,
      fullName: "হ্যাকার",
      updatedAt: pastDate(900),
    })
  );
});

test("Public complaints: guest can submit without login, cannot read/tamper; staff can read and resolve", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("operators").doc("OP101").set({
      userId: ADMIN_UID,
      operatorCode: "OP101",
      fullName: "রহিম মিয়া",
      phone: "01712000111",
      area: "সদর",
      roleTitle: "টেকনিশিয়ান",
      passwordSalt: SAMPLE_SALT,
      passwordHash: SAMPLE_HASH,
      active: true,
      assignedUid: OP_UID,
      createdAt: created,
      updatedAt: created,
    });
    await ctx.firestore().collection("operator_sessions").doc(OP_UID).set({
      userId: OP_UID,
      operatorId: "OP101",
      operatorName: "রহিম মিয়া",
      active: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const opDb = testEnv.authenticatedContext(OP_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Guest submits valid complaint without login
  await assertSucceeds(
    unauthDb.collection("public_complaints").doc("pcmp_001").set({
      customerId: "MSF-505",
      customerName: "রফিকুল ইসলাম",
      phone: "01719001122",
      whatsappNumber: "01719001122",
      area: "বটতলা মোড়",
      category: "ইন্টারনেট নেই",
      description: "রাউটারে লাল বাতি জ্বলছে",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Guest cannot submit directly as RESOLVED
  await assertFails(
    unauthDb.collection("public_complaints").doc("pcmp_bad").set({
      customerName: "রফিকুল ইসলাম",
      phone: "01719001122",
      whatsappNumber: "01719001122",
      area: "বটতলা মোড়",
      category: "ইন্টারনেট নেই",
      description: "রাউটারে লাল বাতি জ্বলছে",
      status: "RESOLVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Guest or non-staff cannot read/list/update public complaints
  await assertFails(unauthDb.collection("public_complaints").get());
  await assertFails(unauthDb.collection("public_complaints").doc("pcmp_001").get());
  await assertFails(otherDb.collection("public_complaints").get());
  await assertFails(
    unauthDb.collection("public_complaints").doc("pcmp_001").update({
      status: "RESOLVED",
      updatedAt: pastDate(1000),
    })
  );

  // Staff can list and resolve public complaint
  await assertSucceeds(opDb.collection("public_complaints").get());
  await assertSucceeds(
    opDb.collection("public_complaints").doc("pcmp_001").update({
      status: "RESOLVED",
      assignedOperatorId: "OP101",
      resolutionNote: "লাইন ঠিক করা হয়েছে",
      updatedAt: pastDate(1000),
    })
  );
});




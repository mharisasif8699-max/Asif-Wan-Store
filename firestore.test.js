const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_owner";
const BOB_UID = "bob_other_user";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: cannot read or write customers, rates, or payments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rates").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("payments").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      code: "123456",
      name: "Bilal",
      phone: "03001234567",
      place: "Phularwan",
      given: 500,
      received: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's store data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      code: "112233",
      name: "Tariq",
      phone: "03001112233",
      place: "Main Bazaar",
      given: 1000,
      received: 200,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("rates").doc("rate_1").set({
      userId: ALICE_UID,
      name: "Sugar",
      unit: "Per Kg",
      buy: 130,
      sell: 150,
      updatedAtLabel: "18/12/2026",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rates").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").update({
      given: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: batch create customer + transaction, partial update, and reject shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Atomic batch create: customer + initial udhar transaction
  const batch = aliceDb.batch();
  const custRef = aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1");
  const txRef = custRef.collection("transactions").doc("tx_1");
  batch.set(custRef, {
    userId: ALICE_UID,
    code: "654321",
    name: "Usman",
    phone: "03011234567",
    place: "Phularwan",
    given: 1200,
    received: 0,
    lastItem: "Flour 10kg",
    lastTxDate: "18/12/2026",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(txRef, {
    userId: ALICE_UID,
    customerId: "cust_1",
    type: "udhar",
    item: "Flour 10kg",
    amount: 1200,
    dateLabel: "18/12/2026",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Valid partial update
  await assertSucceeds(
    custRef.update({
      received: 500,
      lastItem: "Cash",
      lastTxDate: "18/12/2026",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_2").set({
      id: "cust_2",
      userId: ALICE_UID,
      code: "999999",
      name: "Invalid",
      phone: "—",
      place: "—",
      given: 0,
      received: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_3").set({
      userId: ALICE_UID,
      code: "888888",
      name: "Future",
      phone: "—",
      place: "—",
      given: 0,
      received: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    custRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Rate items: create, update, delete, and negative bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const rateRef = aliceDb.collection("users").doc(ALICE_UID).collection("rates").doc("rate_1");

  await assertSucceeds(
    rateRef.set({
      userId: ALICE_UID,
      name: "Cooking Oil",
      unit: "1 Litre",
      buy: 480,
      sell: 520,
      updatedAtLabel: "18/12/2026",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    rateRef.update({
      buy: 490,
      sell: 530,
      updatedAtLabel: "18/12/2026",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative price rejected
  await assertFails(
    rateRef.update({
      buy: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(rateRef.delete());
});

test("Payment proofs: create pending, approve once, block terminal state re-update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);
  const custRef = aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_p1");

  await assertSucceeds(
    custRef.set({
      userId: ALICE_UID,
      code: "555111",
      name: "Hamza",
      phone: "03021234567",
      place: "Phularwan",
      given: 2000,
      received: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  const payRef = aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1");
  await assertSucceeds(
    payRef.set({
      userId: ALICE_UID,
      customerId: "cust_p1",
      customerCode: "555111",
      customerName: "Hamza",
      customerPlace: "Phularwan",
      method: "JazzCash",
      amount: 1000,
      trxId: "TRX998877",
      screenshotBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      status: "pending",
      dateLabel: "18/12/2026",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Approve payment atomically with customer balance + transaction
  const batch = aliceDb.batch();
  const txRef = custRef.collection("transactions").doc("tx_pay_1");
  batch.update(payRef, {
    status: "approved",
    updatedAt: new Date(Date.now() - 500),
  });
  batch.update(custRef, {
    received: 1000,
    lastItem: "آن لائن ادائیگی (JazzCash)",
    lastTxDate: "18/12/2026",
    updatedAt: new Date(Date.now() - 500),
  });
  batch.set(txRef, {
    userId: ALICE_UID,
    customerId: "cust_p1",
    type: "vasooli",
    item: "آن لائن ادائیگی (JazzCash)",
    amount: 1000,
    dateLabel: "18/12/2026",
    createdAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch.commit());

  // Terminal state lock: cannot flip approved -> rejected
  await assertFails(
    payRef.update({
      status: "rejected",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

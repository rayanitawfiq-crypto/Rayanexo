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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated user cannot read/write user collections or paymentOrders, can read public configs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("creations").get()
  );
  await assertFails(unauthDb.collection("paymentOrders").get());
  await assertSucceeds(unauthDb.collection("paymentConfigs").get());
  await assertSucceeds(unauthDb.collection("appConfig").doc("billing").get());
});

test("User profile create, preferences, credits, self-upgrade block, and admin upgrade", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "rayanitawfiq@gmail.com" })
    .firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@rayanexo.com",
      plan: "free",
      dailyDate: "2026-12-12",
      chatUsedToday: 0,
      imageUsedToday: 0,
      videoUsedToday: 0,
      preferredLanguage: "en",
      preferredTheme: "dark",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ku",
      preferredTheme: "light",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyDate: "2026-12-12",
      chatUsedToday: 5,
      imageUsedToday: 2,
      videoUsedToday: 50,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-upgrade to pro or ultra
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "pro",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject exceeding free daily chat limit
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyDate: "2026-12-12",
      chatUsedToday: 21,
      imageUsedToday: 2,
      videoUsedToday: 15,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin can upgrade Alice to ultra, unlocking ultra limits
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      plan: "ultra",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyDate: "2026-12-12",
      chatUsedToday: 500,
      imageUsedToday: 80,
      videoUsedToday: 900,
      updatedAt: new Date(Date.now() - 10),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 10),
    })
  );
});

test("Chat sessions and messages CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  const chatRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chats")
    .doc("chat_1");

  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      title: "Architecture Discussion",
      modelName: "gemini-4-hydrogen",
      lastMessagePreview: "How should I structure...",
      messageCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    chatRef.update({
      title: "Renamed Chat",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    chatRef.collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "Hello Rayanexo!",
      hasAttachment: false,
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
});

test("Payment configs & billing settings admin-only writes, paymentOrders workflow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "rayanitawfiq@gmail.com" })
    .firestore();
  const past = new Date(Date.now() - 5000);

  // Non-admin cannot edit bank configs or billing rate
  await assertFails(
    aliceDb.collection("paymentConfigs").doc("fib").set({
      methodId: "fib",
      displayName: "First Iraq Bank (FIB)",
      accountName: "Hacker",
      accountNumber: "0000",
      instructions: "",
      enabled: true,
      sortOrder: 1,
      updatedAt: past,
    })
  );

  // Admin can configure FIB, Zain Cash, and billing settings
  await assertSucceeds(
    adminDb.collection("paymentConfigs").doc("fib").set({
      methodId: "fib",
      displayName: "First Iraq Bank (FIB)",
      accountName: "Rayan Tawfiq",
      accountNumber: "IQ00FIB123456789",
      instructions: "Send IQD or USD and upload receipt",
      iconBase64: "iVBORw0KGgo=",
      qrCodeBase64: "iVBORw0KGgo=",
      enabled: true,
      sortOrder: 1,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    adminDb.collection("appConfig").doc("billing").set({
      iqdPerUsd: 1690,
      proPriceUsd: 20,
      ultraPriceUsd: 100,
      telegramUrl: "https://t.me/rayanexo",
      whatsappUrl: "https://wa.me/9647500000000",
      updatedAt: past,
    })
  );

  // Alice submits a valid pending payment order
  await assertSucceeds(
    aliceDb.collection("paymentOrders").doc("ord_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@rayanexo.com",
      planId: "ultra",
      amountUsd: 100,
      amountIqd: 169000,
      paymentMethodId: "fib",
      paymentMethodName: "First Iraq Bank (FIB)",
      screenshotBase64: "data_base64_receipt_sample",
      transferNote: "Ref 9911",
      status: "pending",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot self-approve her order
  await assertFails(
    aliceDb.collection("paymentOrders").doc("ord_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Bob cannot list all orders or read Alice's order
  await assertFails(bobDb.collection("paymentOrders").doc("ord_1").get());
  await assertFails(bobDb.collection("paymentOrders").get());

  // Alice can query her own orders
  await assertSucceeds(
    aliceDb
      .collection("paymentOrders")
      .where("userId", "==", ALICE_UID)
      .get()
  );

  // Admin can list all orders and approve Alice's order
  await assertSucceeds(adminDb.collection("paymentOrders").get());
  await assertSucceeds(
    adminDb.collection("paymentOrders").doc("ord_1").update({
      status: "approved",
      reviewedBy: "rayanitawfiq@gmail.com",
      adminNote: "Verified FIB transfer",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

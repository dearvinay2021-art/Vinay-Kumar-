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
const ADMIN_EMAIL = "dearvinay2021@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function userPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    fullName: "Aarav Sharma",
    phone: "9876543210",
    email: "aarav@example.com",
    primaryLotteryNumber: "VLS-123456",
    walletBalance: 0,
    bankStatus: "NONE",
    language: "hi",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function bankPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    bankName: "State Bank of India",
    accountHolderName: "Aarav Sharma",
    accountNumber: "123456789012",
    ifscCode: "SBIN0001234",
    accountMasked: "•••• •••• 9012",
    verificationStatus: "PENDING",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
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

test("Unauthenticated users are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("draws").get());
  await assertFails(unauthDb.collection("draw_results").get());
  await assertFails(unauthDb.collection("tickets").get());
  await assertFails(unauthDb.collection("transactions").get());
  await assertFails(unauthDb.collection("notifications").get());
});

test("User registration, profile update, and privilege escalation guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(userPayload(ALICE_UID)));

  // Reject walletBalance spoofing on create
  await assertFails(
    aliceDb.collection("users").doc("evil_uid").set(userPayload("evil_uid", { walletBalance: 50000 }))
  );

  // Reject bankStatus VERIFIED spoofing on create
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(userPayload(BOB_UID, { bankStatus: "VERIFIED" }))
  );

  // Reject extra @DocumentId 'id' key
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(userPayload(BOB_UID, { id: BOB_UID }))
  );

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(userPayload(BOB_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Valid owner partial update (language + fullName)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Aarav Verma",
      language: "en",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot inflate wallet balance or verify bank
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bankStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot read Bob or list all users
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(userPayload(BOB_UID)));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Spoofed unverified admin email rejected
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(spoofDb.collection("users").get());

  // Verified admin can list all users & update wallet/bankStatus
  const admDb = adminContext().firestore();
  await assertSucceeds(admDb.collection("users").get());
  await assertSucceeds(
    admDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 500,
      bankStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Private bank account PII isolation and admin verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("bank").set(bankPayload(ALICE_UID))
  );

  // Bob CANNOT read or modify Alice's bank account
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("bank").set(bankPayload(ALICE_UID, { verificationStatus: "VERIFIED" })));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("bank").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").get());

  // Owner CANNOT self-verify
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("bank").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin CAN read and verify
  await assertSucceeds(admDb.collection("users").doc(ALICE_UID).collection("private").doc("bank").get());
  await assertSucceeds(
    admDb.collection("users").doc(ALICE_UID).collection("private").doc("bank").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Draws, tickets, lucky draw results, transactions, and notifications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();
  const ts = new Date(Date.now() - 2000);

  // Draw: non-admin cannot create, admin can create
  const drawData = {
    drawCode: "DRAW-2026-01",
    titleEn: "Mega Star Jackpot",
    titleHi: "मेगा स्टार जैकपॉट",
    prizeAmount: 50000,
    ticketPrice: 50,
    status: "OPEN",
    totalTickets: 0,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("draws").doc("draw_1").set(drawData));
  await assertSucceeds(admDb.collection("draws").doc("draw_1").set(drawData));
  await assertSucceeds(aliceDb.collection("draws").get());

  // Free starter ticket creation allowed for owner; paid ticket rejected for non-admin
  const starterTicket = {
    userId: ALICE_UID,
    ownerName: "Aarav Sharma",
    drawId: "draw_1",
    drawTitle: "Mega Star Jackpot",
    ticketNumber: "VLS-778899",
    pricePaid: 0,
    status: "ACTIVE",
    starterTicket: true,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(aliceDb.collection("tickets").doc("tkt_1").set(starterTicket));
  await assertFails(
    aliceDb.collection("tickets").doc("tkt_paid").set({ ...starterTicket, pricePaid: 50, starterTicket: false })
  );

  // Ticket query alignment: scoped works, unfiltered rejected for non-admin
  await assertSucceeds(aliceDb.collection("tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("tickets").get());
  await assertSucceeds(admDb.collection("tickets").get());

  // Official Draw Result: admin only create, immutable, signed-in readable
  const resultData = {
    drawId: "draw_1",
    drawCode: "DRAW-2026-01",
    drawTitleEn: "Mega Star Jackpot",
    drawTitleHi: "मेगा स्टार जैकपॉट",
    winnerUserId: ALICE_UID,
    winnerName: "Aarav Sharma",
    winnerTicketNumber: "VLS-778899",
    prizeAmount: 50000,
    totalParticipants: 1,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("draw_results").doc("res_1").set(resultData));
  await assertSucceeds(admDb.collection("draw_results").doc("res_1").set(resultData));
  await assertSucceeds(bobDb.collection("draw_results").get());
  await assertFails(admDb.collection("draw_results").doc("res_1").update({ winnerName: "Tampered" }));

  // Transactions: user creates PENDING deposit; cannot self-approve
  const txData = {
    userId: ALICE_UID,
    userName: "Aarav Sharma",
    txType: "DEPOSIT",
    amount: 500,
    status: "PENDING",
    referenceNote: "UPI123456",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("transactions").doc("tx_bad").set({ ...txData, status: "APPROVED" }));
  await assertSucceeds(aliceDb.collection("transactions").doc("tx_1").set(txData));
  await assertFails(
    aliceDb.collection("transactions").doc("tx_1").update({ status: "APPROVED", updatedAt: new Date(Date.now() - 500) })
  );
  await assertSucceeds(
    admDb.collection("transactions").doc("tx_1").update({
      status: "APPROVED",
      adminNote: "Verified UTR",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("transactions").get());

  // Notifications: admin creates result notif, owner can mark readFlag
  const notifData = {
    userId: ALICE_UID,
    titleEn: "Winner!",
    titleHi: "बधाई विजेता!",
    bodyEn: "You won ₹50,000!",
    bodyHi: "आपने ₹50,000 जीते!",
    category: "RESULT",
    readFlag: false,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("notifications").doc("n_bad").set(notifData));
  await assertSucceeds(admDb.collection("notifications").doc("n_1").set(notifData));
  await assertSucceeds(
    aliceDb.collection("notifications").doc("n_1").update({
      readFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("notifications").doc("n_1").get());
  await assertSucceeds(aliceDb.collection("notifications").where("userId", "==", ALICE_UID).get());
});

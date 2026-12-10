const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_laluna_123";
const BOB_UID = "bob_laluna_456";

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

function buildValidProfile(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    name: "Juan Dela Cruz",
    email: "juan@example.com",
    phone: "09171234567",
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildValidOrder(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    orderRef: "#LL-4821",
    orderMode: "delivery",
    customerName: "Juan Dela Cruz",
    customerPhone: "09171234567",
    memberId: "LL-4567",
    modeDetails: "Address: 123 Luna St, Brgy. Central",
    itemsSummary: "1x Sisig Platter (₱250), 1x Spanish Latte Iced (₱145)",
    itemCount: 2,
    subtotal: 395,
    deliveryFee: 50,
    total: 445,
    paymentMethod: "GCash",
    orderSlip: "🔥 LALUNA GRILL + CAFE — NEW ORDER 🔥\nRef: #LL-4821\nTOTAL: ₱445",
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write profiles or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .set(buildValidOrder(ALICE_UID))
  );
});

test("User profile: owner create, contact update, loyalty update succeed; ghost fields & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, created))
  );

  // Read own profile succeeds; Bob cannot read Alice's profile (PII isolation)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Update contact info succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Juan M. Dela Cruz",
      phone: "09179998888",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Link LaLuna x Stampee loyalty card succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyMemberId: "LL-8888",
      loyaltyName: "Juan M. Dela Cruz",
      loyaltyPhone: "09179998888",
      loyaltyCardUrl: "https://stampee.co/la-luna-grill-cafe/card/abc",
      loyaltyActive: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "09170000000",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject Bob writing to Alice's profile
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Loyalty points: bounded earn & 10-point free drink redeem succeed; forging & premature redeem fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject creating profile with pre-forged loyaltyPoints > 0
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...buildValidProfile(ALICE_UID, created),
      loyaltyPoints: 50,
      totalPointsEarned: 50,
    })
  );

  // Valid create with initial 0 points succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...buildValidProfile(ALICE_UID, created),
      loyaltyPoints: 0,
      totalPointsEarned: 0,
      freeDrinksRedeemed: 0,
    })
  );

  // Earn +6 points succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 6,
      totalPointsEarned: 6,
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Reject minting > 10 points in a single write
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 50,
      totalPointsEarned: 50,
      updatedAt: new Date(Date.now() - 3500),
    })
  );

  // Reject premature free drink redemption when loyaltyPoints < 10
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 0,
      freeDrinksRedeemed: 1,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Earn +5 more points (total = 11) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 11,
      totalPointsEarned: 11,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Redeem 7 points for a FREE 8th drink (11 -> 4, redeemed 0 -> 1) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 4,
      freeDrinksRedeemed: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject Bob mutating Alice's loyalty points
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 2,
      totalPointsEarned: 12,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders subcollection: owner create, list, status transition succeed; terminal lock & tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Listing empty subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );

  // Create valid order (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .set(buildValidOrder(ALICE_UID, created))
  );

  // Create valid order without optional memberId (mirrors .filterValues { it != null })
  const noMemberOrder = buildValidOrder(ALICE_UID, created);
  delete noMemberOrder.memberId;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_2")
      .set(noMemberOrder)
  );

  // Reject extra `id` key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_bad_id")
      .set({ ...buildValidOrder(ALICE_UID, created), id: "order_bad_id" })
  );

  // Reject mismatched total != subtotal + deliveryFee
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_bad_total")
      .set({ ...buildValidOrder(ALICE_UID, created), total: 1 })
  );

  // Reject initial status != 'pending' / 'sent'
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_bad_status")
      .set({ ...buildValidOrder(ALICE_UID, created), status: "confirmed" })
  );

  // Cross-user isolation: Bob cannot list, get, or update Alice's orders
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "confirmed",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Real-time staff status progression: 'pending' -> 'confirmed' -> 'ready' -> 'completed'
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .update({
        status: "confirmed",
        updatedAt: new Date(Date.now() - 3000),
      })
  );

  // Reject backward regression: 'confirmed' -> 'pending'
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .update({
        status: "pending",
        updatedAt: new Date(Date.now() - 2500),
      })
  );

  // Advance 'confirmed' -> 'ready'
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .update({
        status: "ready",
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Reject backward regression: 'ready' -> 'confirmed'
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .update({
        status: "confirmed",
        updatedAt: new Date(Date.now() - 1500),
      })
  );

  // Owner marks 'ready' -> 'completed'
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .update({
        status: "completed",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal state locking: cannot update 'completed' order again
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .update({
        status: "cancelled",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

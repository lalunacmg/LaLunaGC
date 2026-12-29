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

function buildValidLoyaltyCard(uid, cardUniqueId = "card_stampee_001", ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    memberId: "LL-4567",
    cardUniqueId,
    cardUrl: `https://stampee.co/la-luna-grill-cafe/card/${cardUniqueId}`,
    customerName: "Juan Dela Cruz",
    customerPhone: "09171234567",
    customerEmail: "juan@example.com",
    stampsEarned: 0,
    maxStamps: 8,
    status: "active",
    rewardDescription: "8th Drink FREE",
    enrolledAt: ts,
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
    customerEmail: "juan@example.com",
    memberId: "LL-4567",
    loyaltyCardUniqueId: "card_stampee_001",
    deliveryAddress: "123 Luna St, Brgy. Tangaro, Catarman",
    modeDetails: "Address: 123 Luna St, Brgy. Tangaro, Catarman",
    itemsSummary: "1x Sisig Platter (₱250), 1x Spanish Latte Iced (₱145)",
    itemCount: 2,
    subtotal: 395,
    deliveryFee: 50,
    total: 445,
    paymentMethod: "Credit/Debit Card (Tap on Terminal)",
    orderSlip: "🔥 LALUNA GRILL + CAFE — NEW ORDER 🔥\nRef: #LL-4821\nTOTAL: ₱445",
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write profiles, loyaltyCards, or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("loyaltyCards").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_1")
      .set(buildValidLoyaltyCard(ALICE_UID, "card_1"))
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

test("User profile: customer details, preferences, loyalty sync & order stats succeed; invalid enums & tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...buildValidProfile(ALICE_UID, created),
      loyaltyStatus: "not_enrolled",
      loyaltyTier: "EMBER MEMBER",
      loyaltyStamps: 0,
      loyaltyMaxStamps: 8,
      loyaltyPoints: 0,
      totalPointsEarned: 0,
      completedCardsCount: 0,
      freeDrinksRedeemed: 0,
      totalOrdersCount: 0,
      lifetimeSpend: 0,
    })
  );

  // Read own profile succeeds; Bob cannot read Alice's profile (PII isolation)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Action 1: Update rich customer details & preferences succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Juan M. Dela Cruz",
      email: "juan.delacruz@example.com",
      phone: "09179998888",
      birthday: "1996-05-14",
      defaultDeliveryAddress: "Purok 2, Brgy. Tangaro, Catarman",
      deliveryNotes: "Near blue gate, call on arrival",
      preferredOrderMode: "dinein",
      preferredSeatingArea: "Al Fresco",
      preferredPaymentMethod: "Credit/Debit Card",
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Reject invalid preferredSeatingArea enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredSeatingArea: "VIP Lounge",
      updatedAt: new Date(Date.now() - 4500),
    })
  );

  // Reject invalid preferredPaymentMethod enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredPaymentMethod: "Crypto",
      updatedAt: new Date(Date.now() - 4400),
    })
  );

  // Action 2: Link & sync LaLuna x Stampee loyalty card with full metadata succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyMemberId: "LL-8888",
      loyaltyName: "Juan M. Dela Cruz",
      loyaltyPhone: "09179998888",
      loyaltyEmail: "juan.delacruz@example.com",
      loyaltyCardUrl: "https://stampee.co/la-luna-grill-cafe/card/card_stampee_001",
      loyaltyCardUniqueId: "card_stampee_001",
      loyaltyActive: true,
      loyaltyStatus: "active",
      loyaltyTier: "EMBER MEMBER",
      loyaltyStamps: 3,
      loyaltyMaxStamps: 8,
      loyaltyEnrolledAt: new Date(Date.now() - 4000),
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Action 2: Increment completedCardsCount by +1 upon re-enrollment succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyStatus: "re_enrolled",
      loyaltyStamps: 0,
      loyaltyTier: "GOLDEN MOON",
      completedCardsCount: 1,
      updatedAt: new Date(Date.now() - 3500),
    })
  );

  // Reject forged completedCardsCount jump (+5)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      completedCardsCount: 6,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Action 3: Record order completion statistics (+1 order, bounded spend) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalOrdersCount: 1,
      lifetimeSpend: 445,
      preferredOrderMode: "delivery",
      preferredPaymentMethod: "GCash/QRPh",
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Reject forged totalOrdersCount jump (+10)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalOrdersCount: 11,
      lifetimeSpend: 1000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1200),
      updatedAt: new Date(Date.now() - 1200),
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

test("Loyalty points: bounded earn & 7-point free drink redeem succeed; forging & premature redeem fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject creating profile with pre-forged loyaltyPoints > 0 or totalOrdersCount > 0
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...buildValidProfile(ALICE_UID, created),
      loyaltyPoints: 50,
      totalPointsEarned: 50,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...buildValidProfile(ALICE_UID, created),
      totalOrdersCount: 5,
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

  // Reject premature free drink redemption when loyaltyPoints < 7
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

test("LoyaltyCards subcollection: owner CRUD, stamp sync, terminal lock & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const enrolled = new Date(Date.now() - 10000);

  // Listing empty subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loyaltyCards").get()
  );

  // Owner creates active loyalty card record
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .set(buildValidLoyaltyCard(ALICE_UID, "card_stampee_001", enrolled))
  );

  // Reject extra @DocumentId `id` field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_bad_id")
      .set({ ...buildValidLoyaltyCard(ALICE_UID, "card_bad_id", enrolled), id: "card_bad_id" })
  );

  // Cross-user isolation: Bob cannot read, list, update, or delete Alice's loyalty cards
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loyaltyCards").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .update({
        stampsEarned: 8,
        updatedAt: new Date(Date.now() - 5000),
      })
  );

  // Owner syncs live stamps 0 -> 8 and marks card completed
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .update({
        stampsEarned: 8,
        status: "completed",
        completedAt: new Date(Date.now() - 4000),
        updatedAt: new Date(Date.now() - 4000),
      })
  );

  // Reject immutable cardUniqueId or enrolledAt mutation
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .update({
        cardUniqueId: "hijacked_id",
        updatedAt: new Date(Date.now() - 3500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .update({
        enrolledAt: new Date(Date.now() - 3500),
        updatedAt: new Date(Date.now() - 3500),
      })
  );

  // Owner transitions completed -> archived upon re-enrollment
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .update({
        status: "archived",
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Terminal state lock: archived card cannot be modified again
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .update({
        status: "active",
        stampsEarned: 1,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Owner can delete their own loyalty card record
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loyaltyCards")
      .doc("card_stampee_001")
      .delete()
  );
});

test("Orders subcollection: owner create (with enriched fields), list, status transitions & delete succeed; terminal lock & tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Listing empty subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );

  // Create valid order with enriched customer/loyalty/delivery fields (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .set(buildValidOrder(ALICE_UID, created))
  );

  // Create valid dine-in order with seatingArea and omitted optional fields (mirrors .filterValues { it != null })
  const dineInOrder = buildValidOrder(ALICE_UID, created);
  delete dineInOrder.memberId;
  delete dineInOrder.loyaltyCardUniqueId;
  delete dineInOrder.customerEmail;
  delete dineInOrder.deliveryAddress;
  dineInOrder.orderMode = "dinein";
  dineInOrder.seatingArea = "Cafe Indoor (No AC)";
  dineInOrder.deliveryFee = 0;
  dineInOrder.total = dineInOrder.subtotal;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_2")
      .set(dineInOrder)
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

  // Cross-user isolation: Bob cannot list, get, update, or delete Alice's orders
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
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").delete()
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

  // Owner can delete previous order
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .delete()
  );
});

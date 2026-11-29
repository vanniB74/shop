const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bari_01";
const BOB_UID = "bob_bari_02";
const ADMIN_UID = "admin_giovanni";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("shopping_items").get()
  );
  await assertFails(
    unauthDb
      .collection("published_flyers")
      .where("approvalStatus", "==", "APPROVED")
      .get()
  );
});

test("User profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const nowPast = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Famiglia Rossi",
      email: "rossi@example.com",
      homeAddress: "Via Sparano 10, Bari",
      radiusKm: 15,
      fuelConsumptionLPer100Km: 6.5,
      fuelPricePerLiter: 1.829,
      planBEnabled: true,
      subscriptionTier: "FREE_TRIAL",
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      radiusKm: 20,
      fuelPricePerLiter: 1.799,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field and invalid radius
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      radiusKm: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Shopping items CRUD, partial update, and @DocumentId id rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("shopping_items")
      .doc("item_olio")
      .set({
        userId: ALICE_UID,
        productName: "Olio extravergine di oliva",
        category: "Condimenti",
        quantity: 2,
        unit: "litro",
        preferredBrand: "De Santis",
        planBEstimatedPrice: 9.5,
        checked: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("shopping_items")
      .doc("item_olio")
      .update({
        quantity: 3,
        checked: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject id field inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("shopping_items")
      .doc("item_bad")
      .set({
        id: "item_bad",
        userId: ALICE_UID,
        productName: "Pasta",
        category: "Pasta e riso",
        quantity: 1,
        unit: "500 g",
        planBEstimatedPrice: 1.2,
        checked: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject cross-user list/read
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("shopping_items").get()
  );
});

test("Workspace flyers, Guardian reports, and Brand decisions respect owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workspace_flyers")
      .doc("offer_demo_1")
      .set({
        userId: ALICE_UID,
        chainSlug: "conad",
        chainName: "Conad Bari",
        storeArea: "Bari - Poggiofranco",
        productName: "Olio extravergine di oliva",
        brand: "Pantaleo",
        category: "Condimenti",
        format: "1 litro",
        unit: "L",
        price: 7.49,
        unitPrice: 7.49,
        startDate: "2026-11-24",
        endDate: "2026-12-05",
        pageNumber: 2,
        approvalStatus: "APPROVED",
        demoData: true,
        demoSessionId: "sess_001",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("guardian_reports")
      .doc("rep_g6_1")
      .set({
        userId: ALICE_UID,
        code: "G6",
        name: "Coerenza prezzi",
        severity: "AVVISO",
        triggerDesc: "Prezzo al kg incoerente con formato 700 g",
        contextDesc: "Lidl Bari - Pagina 3",
        evidence: "Passata Mutti 700g a 1.49€ dichiarato 1.49€/kg invece di 2.13€/kg",
        aiDiagnosis: "Il prezzo unitario è stato copiato dal prezzo a confezione.",
        perfectFix: "Aggiorna unitPrice a 2.13 €/kg.",
        confidence: 96,
        status: "NUOVO",
        occurrences: 1,
        chainName: "Lidl Bari",
        demoSessionId: "sess_001",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("brand_decisions")
      .doc("dec_1")
      .set({
        userId: ALICE_UID,
        itemKey: "olio_evo",
        brand: "Pantaleo",
        chainSlug: "conad",
        decisionType: "SUBSTITUTION",
        originalBrand: "De Santis",
        approved: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("guardian_reports").get()
  );
});

test("Published flyers: only verified admin Giovanni Burdi can publish non-demo offers; users can query APPROVED only", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "gianniburdi@gmail.com",
      email_verified: true,
    })
    .firestore();

  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "gianniburdi@gmail.com",
      email_verified: false,
    })
    .firestore();

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const validPublishedPayload = {
    userId: ADMIN_UID,
    chainSlug: "conad",
    chainName: "Conad Bari",
    storeArea: "Bari - Via Melo",
    productName: "Pasta di semola",
    brand: "Barilla",
    category: "Pasta e riso",
    format: "500 g",
    unit: "kg",
    price: 0.99,
    unitPrice: 1.98,
    startDate: "2026-11-24",
    endDate: "2026-12-06",
    pageNumber: 1,
    approvalStatus: "APPROVED",
    demoData: false,
    createdAt: created,
    updatedAt: created,
  };

  // Spoofed unverified email rejected
  await assertFails(
    spoofedAdminDb
      .collection("published_flyers")
      .doc("pub_1")
      .set({ ...validPublishedPayload, userId: "spoof_uid" })
  );

  // Normal user cannot write
  await assertFails(
    aliceDb
      .collection("published_flyers")
      .doc("pub_1")
      .set({ ...validPublishedPayload, userId: ALICE_UID })
  );

  // Admin cannot publish demoData: true
  await assertFails(
    adminDb
      .collection("published_flyers")
      .doc("pub_demo")
      .set({ ...validPublishedPayload, demoData: true })
  );

  // Verified admin publishes real offer
  await assertSucceeds(
    adminDb.collection("published_flyers").doc("pub_1").set(validPublishedPayload)
  );

  // Signed-in user must filter by approvalStatus == APPROVED
  await assertSucceeds(
    aliceDb
      .collection("published_flyers")
      .where("approvalStatus", "==", "APPROVED")
      .get()
  );

  // Unfiltered list query rejected
  await assertFails(aliceDb.collection("published_flyers").get());
});

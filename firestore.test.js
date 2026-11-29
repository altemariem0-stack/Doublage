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
const EVE_UID = "eve_789";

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

test("Unauthenticated access is denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rooms").doc("DUB742").get());
  await assertFails(
    unauthDb.collection("rooms").doc("DUB742").set({
      code: "DUB742",
      hostId: ALICE_UID,
      mode: "PARALLEL",
      sceneId: "alien_cockpit",
      status: "LOBBY",
      roundSeconds: 60,
      showcaseIndex: 0,
      winnerUid: "",
      memberUids: [ALICE_UID],
      memberNames: ["Alice"],
      memberRoles: [0],
      memberSubmitted: [false],
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile & savedDubs enforce strict owner isolation and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLang: "ar",
      gamesPlayed: 0,
      wins: 0,
      avatarColor: "#FF3D68",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read or write Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ wins: 99, updatedAt: new Date(Date.now() - 1000) }));

  // Alice cannot inject ghost field or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 1,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // SavedDubs create, query, rename, and cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedDubs").doc("dub_1").set({
      userId: ALICE_UID,
      title: "Space Comedy",
      sceneId: "alien_cockpit",
      sceneTitle: "Cosmic Panic",
      mode: "PARALLEL",
      effectSummary: "CHIPMUNK",
      durationMs: 4200,
      audioChunks: ["AAAA"],
      lineLabels: ["Line 1"],
      lineEffects: ["CHIPMUNK"],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("savedDubs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedDubs").get());
});

test("GameRoom lifecycle: create, join, host transition, takes, votes, terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Host Alice creates room DUB742
  await assertSucceeds(
    aliceDb.collection("rooms").doc("DUB742").set({
      code: "DUB742",
      hostId: ALICE_UID,
      mode: "PARALLEL",
      sceneId: "alien_cockpit",
      status: "LOBBY",
      roundSeconds: 90,
      showcaseIndex: 0,
      winnerUid: "",
      memberUids: [ALICE_UID],
      memberNames: ["Alice"],
      memberRoles: [0],
      memberSubmitted: [false],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unfiltered list on rooms must fail; memberUids-filtered query succeeds
  await assertFails(aliceDb.collection("rooms").get());
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());

  // Bob joins room DUB742
  await assertSucceeds(
    bobDb.collection("rooms").doc("DUB742").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Alice", "Bob"],
      memberRoles: [0, 1],
      memberSubmitted: [false, false],
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Non-host Bob cannot change room status to RECORDING
  await assertFails(
    bobDb.collection("rooms").doc("DUB742").update({
      status: "RECORDING",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Host Alice starts RECORDING
  await assertSucceeds(
    aliceDb.collection("rooms").doc("DUB742").update({
      status: "RECORDING",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Alice and Bob upload takes
  await assertSucceeds(
    aliceDb.collection("rooms").doc("DUB742").collection("takes").doc(`${ALICE_UID}_0`).set({
      roomId: "DUB742",
      userId: ALICE_UID,
      displayName: "Alice",
      lineIndex: 0,
      roleIndex: 0,
      effect: "CHIPMUNK",
      audioB64: "AQIDBA==",
      durationMs: 2500,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: created,
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("DUB742").collection("takes").doc(`${BOB_UID}_0`).set({
      roomId: "DUB742",
      userId: BOB_UID,
      displayName: "Bob",
      lineIndex: 0,
      roleIndex: 0,
      effect: "MONSTER",
      audioB64: "BQYHCA==",
      durationMs: 2800,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: created,
      updatedAt: new Date(Date.now() - 2400),
    })
  );

  // Eve (non-member) cannot list takes unfiltered or get Alice's take directly
  await assertFails(
    eveDb.collection("rooms").doc("DUB742").collection("takes").get()
  );
  await assertFails(
    eveDb.collection("rooms").doc("DUB742").collection("takes").doc(`${ALICE_UID}_0`).get()
  );
  await assertFails(
    eveDb.collection("rooms").doc("DUB742").collection("takes").doc(`${EVE_UID}_0`).set({
      roomId: "DUB742",
      userId: EVE_UID,
      displayName: "Eve",
      lineIndex: 0,
      roleIndex: 0,
      effect: "NORMAL",
      audioB64: "AAAA",
      durationMs: 1200,
      memberUids: [ALICE_UID, BOB_UID, EVE_UID],
      createdAt: created,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Members can query takes using memberUids filter
  await assertSucceeds(
    aliceDb.collection("rooms").doc("DUB742").collection("takes").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Voting: Bob votes for Alice (valid), Bob voting for Bob fails (self-vote blocked)
  await assertFails(
    bobDb.collection("rooms").doc("DUB742").collection("votes").doc(BOB_UID).set({
      roomId: "DUB742",
      userId: BOB_UID,
      targetUid: BOB_UID,
      reaction: "FIRE",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: created,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("DUB742").collection("votes").doc(BOB_UID).set({
      roomId: "DUB742",
      userId: BOB_UID,
      targetUid: ALICE_UID,
      reaction: "OSCAR",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: created,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Host transitions room to terminal RESULTS state
  await assertSucceeds(
    aliceDb.collection("rooms").doc("DUB742").update({
      status: "RESULTS",
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: no further updates allowed after RESULTS
  await assertFails(
    aliceDb.collection("rooms").doc("DUB742").update({
      winnerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

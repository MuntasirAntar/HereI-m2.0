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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pairId(a, b) {
  return [a, b].sort().join("__");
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("locations").doc(ALICE_UID).get());
  await assertFails(unauth.collection("connections").where("userIds", "array-contains", ALICE_UID).get());
  await assertFails(
    unauth.collection("invites").doc("ABCD2345").set({
      code: "ABCD2345",
      fromUid: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
      expiresAt: new Date(Date.now() + 60_000),
      used: false,
    })
  );
});

test("User profile + username atomic transaction creation, update, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Non-atomic profile creation without username reservation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      displayName: "Alice",
      username: "alice_here",
      photoURL: null,
      sharingPaused: false,
      createdAt: past,
    })
  );

  // Atomic batch creation succeeds
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("users").doc(ALICE_UID), {
    displayName: "Alice",
    username: "alice_here",
    photoURL: null,
    sharingPaused: false,
    createdAt: past,
  });
  batch.set(aliceDb.collection("usernames").doc("alice_here"), {
    uid: ALICE_UID,
    username: "alice_here",
  });
  await assertSucceeds(batch.commit());

  // Unconnected user cannot read Alice's profile
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).get());

  // List users is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Alice can update displayName & sharingPaused, preserving createdAt & username
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice M.",
      sharingPaused: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot mutate username or inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "hacked_name",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Invite redemption, connection query alignment, sharing consent, location gating, and ping", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await adminDb.collection("users").doc(ALICE_UID).set({
      displayName: "Alice",
      username: "alice_1",
      photoURL: null,
      sharingPaused: false,
      createdAt: past,
    });
    await adminDb.collection("users").doc(BOB_UID).set({
      displayName: "Bob",
      username: "bob_2",
      photoURL: null,
      sharingPaused: false,
      createdAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = Date.now();

  // Alice creates a 24h single-use invite
  await assertSucceeds(
    aliceDb.collection("invites").doc("ABCD2345").set({
      code: "ABCD2345",
      fromUid: ALICE_UID,
      createdAt: new Date(now - 1000),
      expiresAt: new Date(now + 12 * 60 * 60 * 1000),
      used: false,
    })
  );

  // Bob checks non-existent connection and his own block doc inside the join flow
  const connId = pairId(ALICE_UID, BOB_UID);
  await assertSucceeds(bobDb.collection("invites").doc("ABCD2345").get());
  await assertSucceeds(bobDb.collection("connections").doc(connId).get());
  await assertSucceeds(bobDb.collection("blocks").doc(`${BOB_UID}__${ALICE_UID}`).get());
  await assertFails(charlieDb.collection("connections").doc(connId).get());
  await assertFails(bobDb.collection("blocks").doc(`${ALICE_UID}__${BOB_UID}`).get());

  // Bob redeems invite atomically with connection creation
  const joinBatch = bobDb.batch();
  joinBatch.set(bobDb.collection("connections").doc(connId), {
    userIds: [ALICE_UID, BOB_UID].sort(),
    inviteCode: "ABCD2345",
    createdAt: new Date(now - 500),
  });
  joinBatch.update(bobDb.collection("invites").doc("ABCD2345"), {
    used: true,
    usedBy: BOB_UID,
    usedAt: new Date(now - 500),
  });
  await assertSucceeds(joinBatch.commit());

  // Contact listeners on sharing and pings docs before any share/ping exists must succeed
  await assertSucceeds(bobDb.collection("sharing").doc(`${ALICE_UID}__${BOB_UID}`).get());
  await assertSucceeds(bobDb.collection("sharing").doc(`${BOB_UID}__${ALICE_UID}`).get());
  await assertSucceeds(bobDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).get());
  await assertFails(charlieDb.collection("sharing").doc(`${ALICE_UID}__${BOB_UID}`).get());
  await assertFails(charlieDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).get());

  // Filtered connection query succeeds; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("connections").where("userIds", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("connections").get());

  // Connected Bob can read Alice profile, but NOT her location before she enables sharing
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("locations").doc(ALICE_UID).set({
      lat: 37.7749,
      lng: -122.4194,
      accuracy: 10,
      speed: null,
      heading: null,
      battery: 0.9,
      expiresAt: null,
      updatedAt: new Date(now - 500),
    })
  );
  await assertFails(bobDb.collection("locations").doc(ALICE_UID).get());

  // Alice enables sharing with Bob for 1 hour
  await assertSucceeds(
    aliceDb.collection("sharing").doc(`${ALICE_UID}__${BOB_UID}`).set({
      ownerUid: ALICE_UID,
      viewerUid: BOB_UID,
      enabled: true,
      expiresAt: new Date(now + 60 * 60 * 1000),
      sos: false,
      updatedAt: new Date(now - 500),
    })
  );

  // Now Bob can read Alice's location, while Charlie still cannot
  await assertSucceeds(bobDb.collection("locations").doc(ALICE_UID).get());
  await assertFails(charlieDb.collection("locations").doc(ALICE_UID).get());

  // Alice sends a configurable 4-hour I'm here ping to Bob; >8h is rejected
  await assertFails(
    aliceDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).set({
      ownerUid: ALICE_UID,
      viewerUid: BOB_UID,
      lat: 37.775,
      lng: -122.419,
      accuracy: 8,
      speed: 0,
      heading: null,
      battery: 0.85,
      createdAt: new Date(now - 500),
      expiresAt: new Date(now + 9 * 60 * 60 * 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).set({
      ownerUid: ALICE_UID,
      viewerUid: BOB_UID,
      lat: 37.775,
      lng: -122.419,
      accuracy: 8,
      speed: 0,
      heading: null,
      battery: 0.85,
      createdAt: new Date(now - 500),
      expiresAt: new Date(now + 4 * 60 * 60 * 1000),
    })
  );
  await assertSucceeds(bobDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).get());
  await assertFails(charlieDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).get());

  // Expired ping doc remains readable by connected non-blocked viewer (client filters expired pings)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).update({
      expiresAt: new Date(Date.now() - 60_000),
    });
  });
  await assertSucceeds(bobDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).get());
  await assertFails(charlieDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`).get());

  // Filtered ownership queries used by account deletion succeed; unfiltered fail
  await assertSucceeds(aliceDb.collection("invites").where("fromUid", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("sharing").where("ownerUid", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("invites").get());
  await assertFails(aliceDb.collection("sharing").get());

  // Atomic removeOrBlock batch deletes connection, sharing, pings and creates block
  const blockBatch = aliceDb.batch();
  blockBatch.delete(aliceDb.collection("connections").doc(connId));
  blockBatch.delete(aliceDb.collection("sharing").doc(`${ALICE_UID}__${BOB_UID}`));
  blockBatch.delete(aliceDb.collection("sharing").doc(`${BOB_UID}__${ALICE_UID}`));
  blockBatch.delete(aliceDb.collection("pings").doc(`${ALICE_UID}__${BOB_UID}`));
  blockBatch.delete(aliceDb.collection("pings").doc(`${BOB_UID}__${ALICE_UID}`));
  blockBatch.set(aliceDb.collection("blocks").doc(`${ALICE_UID}__${BOB_UID}`), {
    blockerUid: ALICE_UID,
    blockedUid: BOB_UID,
    createdAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(blockBatch.commit());
  await assertSucceeds(aliceDb.collection("blocks").where("blockerUid", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("blocks").get());
});

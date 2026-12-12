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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("stories").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("reels").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("calls").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("stories").doc("story_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "@alice",
      caption: "Hi",
      backdropKey: "sunset",
      vibeTag: "Chill",
      pollVotesA: 0,
      pollVotesB: 0,
      reactionCount: 0,
      viewCount: 0,
      visibility: "public",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Private users PII isolation: owner succeeds, cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      streakCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ streakCount: 99, updatedAt: new Date(Date.now() - 500) }));

  // Reel recommendation signals subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reel_signals").doc("reel_1").set({
      userId: ALICE_UID,
      reelId: "reel_1",
      authorId: BOB_UID,
      tags: ["synth", "live"],
      soundtrackMood: "Midnight Synth • 118 BPM",
      watchTimeMs: 4200,
      liked: true,
      commented: false,
      completedLoopCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("reel_signals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reel_signals").get());
});

test("Public profiles: discoverable list query succeeds, unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice",
      vibeStatus: "🎧 In the Zone",
      online: true,
      discoverable: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(bobDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("public_profiles").get());
  await assertFails(bobDb.collection("public_profiles").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date() }));
});

test("Stories, Polls & Interactions: Kotlin payloads and engagement rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "@alice",
      caption: "Sunset on the roof",
      backdropKey: "sunset",
      vibeTag: "☕ Chill",
      pollQuestion: "Coffee or Matcha?",
      pollOptionA: "Coffee",
      pollOptionB: "Matcha",
      pollVotesA: 0,
      pollVotesB: 0,
      reactionCount: 0,
      viewCount: 0,
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(bobDb.collection("stories").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("stories").get());

  // Bob can increment poll vote & record interaction
  await assertSucceeds(
    bobDb.collection("stories").doc("story_1").update({
      pollVotesA: 1,
      viewCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("stories").doc("story_1").collection("interactions").doc(BOB_UID).set({
      userId: BOB_UID,
      storyId: "story_1",
      authorId: ALICE_UID,
      pollChoice: "A",
      reactionEmoji: "🔥",
      viewed: true,
      createdAt: created,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot jump votes by +10 or hijack caption
  await assertFails(bobDb.collection("stories").doc("story_1").update({ pollVotesA: 11, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("stories").doc("story_1").update({ caption: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
});

test("Reels & Real-Time Comments: creation, query alignment, like & pin rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "@alice",
      title: "Midnight Synth Session",
      caption: "Testing new loops",
      backdropKey: "synth",
      soundtrackMood: "Midnight Synth • 118 BPM",
      tags: ["synth", "studio"],
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(bobDb.collection("reels").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("reels").get());

  // Bob adds real-time comment
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      reelId: "reel_1",
      authorName: "Bob",
      authorHandle: "@bob",
      text: "This beat is wild!",
      likeCount: 0,
      pinned: false,
      reelVisibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("reels").doc("reel_1").collection("comments").where("reelVisibility", "==", "public").get()
  );

  // Alice (reel owner) pins Bob's comment; Charlie cannot pin it
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").collection("comments").doc("c_1").update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(
    charlieDb.collection("reels").doc("reel_1").collection("comments").doc("c_1").update({
      pinned: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Chats, Messages & Calls: participant isolation and call terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "Hey!",
      lastMessageSenderId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").set({
      chatId: "chat_ab",
      senderId: BOB_UID,
      senderName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Yo! Watching your reel",
      messageType: "TEXT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Charlie cannot access Alice-Bob chat or messages
  await assertFails(charlieDb.collection("chats").doc("chat_ab").get());
  await assertFails(charlieDb.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());

  // Call session with terminal state locking
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "VIDEO",
      status: "RINGING",
      durationSeconds: 0,
      muted: false,
      cameraEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob answers call, then ends it
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "CONNECTED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      status: "ENDED",
      durationSeconds: 42,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot update ENDED call
  await assertFails(
    aliceDb.collection("calls").doc("call_1").update({
      status: "CONNECTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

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

test("Unauthenticated users cannot read or write any PulseFit collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workouts")
      .doc("w1")
      .set({
        title: "Morning Run",
        category: "CARDIO",
        durationMinutes: 30,
        caloriesBurned: 320,
        completedDate: "2026-12-23",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("User profile create, partial update, isolation, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      displayName: "Alice",
      dailyMinutesGoal: 45,
      dailyCaloriesGoal: 500,
      dailyWaterGoalMl: 2500,
      weeklyWorkoutsGoal: 5,
      weightUnit: "KG",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyMinutesGoal: 60,
      weightUnit: "LB",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      dailyMinutesGoal: 90,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Root users list denied
  await assertFails(aliceDb.collection("users").get());

  // Mutating createdAt denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field denied
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      displayName: "Bob",
      dailyMinutesGoal: 45,
      dailyCaloriesGoal: 500,
      dailyWaterGoalMl: 2500,
      weeklyWorkoutsGoal: 4,
      weightUnit: "KG",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Workouts CRUD mirrors Kotlin repository payloads and rejects invalid fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create with optional fields omitted
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").set({
      title: "Full Body Strength",
      category: "STRENGTH",
      durationMinutes: 45,
      caloriesBurned: 380,
      completedDate: "2026-12-23",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid create with optional fields populated
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_2").set({
      title: "Tempo Track Run",
      category: "CARDIO",
      durationMinutes: 32,
      caloriesBurned: 410,
      completedDate: "2026-12-23",
      setsCount: 6,
      repsCount: 6,
      distanceKm: 5.5,
      notes: "Strong negative splits",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Empty/non-empty list matches Kotlin query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").update({
      durationMinutes: 50,
      caloriesBurned: 420,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_3").set({
      id: "w_3",
      title: "Bad Payload",
      category: "HIIT",
      durationMinutes: 20,
      caloriesBurned: 220,
      completedDate: "2026-12-23",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_4").set({
      title: "Future Run",
      category: "CARDIO",
      durationMinutes: 20,
      caloriesBurned: 200,
      completedDate: "2026-12-23",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").delete()
  );
});

test("Hydration daily docs enforce dateId match and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hydration")
      .doc("2026-12-23")
      .set({
        date: "2026-12-23",
        amountMl: 750,
        goalMl: 2500,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hydration")
      .doc("2026-12-23")
      .update({
        amountMl: 1000,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Mismatched date rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hydration")
      .doc("2026-12-22")
      .set({
        date: "2026-12-23",
        amountMl: 250,
        goalMl: 2500,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Body metrics enforce numeric weight bounds and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bodyMetrics")
      .doc("m_1")
      .set({
        weightKg: 72.4,
        recordedDate: "2026-12-23",
        note: "Morning check-in",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bodyMetrics")
      .doc("m_2")
      .set({
        weightKg: 5,
        recordedDate: "2026-12-23",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").get()
  );
});

test("Meals CRUD enforces calorie/macro bounds, partial updates, and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").set({
      name: "Oatmeal & Berries",
      mealType: "BREAKFAST",
      calories: 320,
      loggedDate: "2026-12-23",
      proteinG: 12,
      carbsG: 54,
      fatG: 6,
      fiberG: 8.2,
      sugarG: 9.5,
      sodiumMg: 12,
      potassiumMg: 290,
      calciumMg: 48,
      ironMg: 3.4,
      vitaminCMg: 4.0,
      vitaminDMcg: 0.0,
      quantityGrams: 150.0,
      quantityLabel: "150 g",
      servings: 1.5,
      nutrientHighlights: ["Fiber", "Iron", "Manganese"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ageYears: 26,
      biologicalSex: "MALE",
      heightCm: 176.0,
      bodyWeightKg: 72.5,
      activityLevel: "MODERATE",
      goalType: "LOSE",
      dailyCalorieIntakeGoal: 2250,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").update({
      calories: 400,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid calorie bound rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_2").set({
      name: "Too Big",
      mealType: "DINNER",
      calories: 9999,
      loggedDate: "2026-12-23",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").delete()
  );
});

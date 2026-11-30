const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PASSENGER_UID = "passenger_1";
const CAPTAIN_UID = "captain_1";
const OTHER_UID = "other_2";
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "shakir759902@gmail.com";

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(PASSENGER_UID).get());
  await assertFails(db.collection("rides").where("status", "==", "searching").get());
  await assertFails(db.collection("kyc_requests").doc(CAPTAIN_UID).get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("kyc_requests").get());
});

test("User CRUD & PII isolation: owner can create/read/update own doc; others cannot read or block self", async () => {
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    passengerDb.collection("users").doc(PASSENGER_UID).set({
      userId: PASSENGER_UID,
      name: "Aarav Verma",
      phone: "9876543210",
      totalRides: 0,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(passengerDb.collection("users").doc(PASSENGER_UID).get());
  await assertFails(otherDb.collection("users").doc(PASSENGER_UID).get());
  await assertFails(passengerDb.collection("users").get());
  // Cannot self-escalate or alter status
  await assertFails(
    passengerDb.collection("users").doc(PASSENGER_UID).update({
      status: "blocked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Shadow field rejected
  await assertFails(
    passengerDb.collection("users").doc(PASSENGER_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Captain KYC Base64 flow & Admin Approval/Rejection", async () => {
  const captainDb = testEnv.authenticatedContext(CAPTAIN_UID).firestore();
  const adminDb = adminContext().firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    captainDb.collection("captains").doc(CAPTAIN_UID).set({
      userId: CAPTAIN_UID,
      name: "Rohan Singh",
      phone: "9988776655",
      vehicleType: "BIKE",
      vehicleNumber: "UP20AB1234",
      kycStatus: "not_submitted",
      rejectionReason: "",
      status: "active",
      onlineActive: false,
      lat: 29.3724,
      lng: 78.37,
      selfieBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Captain cannot self-approve KYC
  await assertFails(
    captainDb.collection("captains").doc(CAPTAIN_UID).update({
      kycStatus: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Captain submits Base64 KYC request
  await assertSucceeds(
    captainDb.collection("kyc_requests").doc(CAPTAIN_UID).set({
      captainId: CAPTAIN_UID,
      userId: CAPTAIN_UID,
      name: "Rohan Singh",
      phone: "9988776655",
      vehicleType: "BIKE",
      vehicleNumber: "UP20AB1234",
      aadhaarNumber: "123456789012",
      dlNumber: "UP2020220001234",
      aadhaarFrontBase64: "data_base64_af",
      aadhaarBackBase64: "data_base64_ab",
      dlFrontBase64: "data_base64_df",
      dlBackBase64: "data_base64_db",
      rcPhotoBase64: "data_base64_rc",
      selfieBase64: "data_base64_selfie",
      status: "pending",
      rejectionReason: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other user cannot read KYC PII
  await assertFails(otherDb.collection("kyc_requests").doc(CAPTAIN_UID).get());

  // Admin approves KYC and issues Duty Pass
  await assertSucceeds(
    adminDb.collection("kyc_requests").doc(CAPTAIN_UID).update({
      status: "approved",
      rejectionReason: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("captains").doc(CAPTAIN_UID).update({
      kycStatus: "approved",
      dutyPassExpiresAt: new Date(Date.now() + 86400000),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Bijnor District Geo-Fence & End-to-End Ride Lifecycle", async () => {
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const captainDb = testEnv.authenticatedContext(CAPTAIN_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Outside Bijnor District (e.g. Delhi 28.61, 77.20) MUST fail!
  await assertFails(
    passengerDb.collection("rides").doc("ride_outside").set({
      passengerUid: PASSENGER_UID,
      passengerName: "Aarav",
      passengerPhone: "9876543210",
      captainUid: "",
      captainName: "",
      captainPhone: "",
      captainVehicleNumber: "",
      captainSelfieBase64: "",
      vehicleType: "AUTO",
      pickupAddress: "Outside Bijnor",
      pickupLat: 28.6139,
      pickupLng: 77.209,
      dropAddress: "Bijnor Center",
      dropLat: 29.3724,
      dropLng: 78.37,
      distanceKm: 120.0,
      etaMinutes: 180,
      fareInr: 1500,
      rideOtp: "1234",
      status: "searching",
      paymentMethod: "",
      rating: 0,
      rejectedBy: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid ride strictly inside Bijnor District succeeds
  await assertSucceeds(
    passengerDb.collection("rides").doc("ride_1").set({
      passengerUid: PASSENGER_UID,
      passengerName: "Aarav",
      passengerPhone: "9876543210",
      captainUid: "",
      captainName: "",
      captainPhone: "",
      captainVehicleNumber: "",
      captainSelfieBase64: "",
      vehicleType: "AUTO",
      pickupAddress: "Bijnor Sector A (29.372, 78.136)",
      pickupLat: 29.372,
      pickupLng: 78.136,
      dropAddress: "Bijnor East Zone (29.410, 78.420)",
      dropLat: 29.41,
      dropLng: 78.42,
      distanceKm: 28.5,
      etaMinutes: 45,
      fareInr: 377,
      rideOtp: "4829",
      status: "searching",
      paymentMethod: "",
      rating: 0,
      rejectedBy: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered queries match Kotlin repositories
  await assertSucceeds(passengerDb.collection("rides").where("passengerUid", "==", PASSENGER_UID).get());
  await assertSucceeds(captainDb.collection("rides").where("status", "==", "searching").get());

  // Captain accepts -> starts -> completes -> passenger pays & rates
  await assertSucceeds(
    captainDb.collection("rides").doc("ride_1").update({
      captainUid: CAPTAIN_UID,
      captainName: "Rohan",
      captainPhone: "9988776655",
      captainVehicleNumber: "UP20AB1234",
      captainSelfieBase64: "selfie_b64",
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    captainDb.collection("rides").doc("ride_1").update({
      status: "ongoing",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  await assertSucceeds(
    captainDb.collection("rides").doc("ride_1").update({
      status: "completed",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  await assertSucceeds(
    passengerDb.collection("rides").doc("ride_1").update({
      paymentMethod: "UPI_QR",
      rating: 5,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Terminal state lock: passenger cannot cancel or mutate after completion & rating
  await assertFails(
    passengerDb.collection("rides").doc("ride_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

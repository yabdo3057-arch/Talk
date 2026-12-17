#!/usr/bin/env node
/**
 * Grants (or revokes) the platform-owner custom claim. Run ONCE per Firebase project.
 *
 *   1. Firebase console -> Project settings -> Service accounts -> "Generate new private key"
 *      (keep that file OUT of git).
 *   2. In CMD, from the functions folder:
 *        cd functions && npm install
 *        set GOOGLE_APPLICATION_CREDENTIALS=D:\keys\serviceAccount.json
 *        set GOOGLE_CLOUD_PROJECT=<your-firebase-project-id>
 *        node set-owner-claim.mjs yabdo3057@gmail.com
 *      Revoke:  node set-owner-claim.mjs yabdo3057@gmail.com --revoke
 *   3. Sign out and back in so the new token carries the claim.
 */
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";

const email = process.argv[2];
const revoke = process.argv.includes("--revoke");
if (!email) {
  console.error("Usage: node set-owner-claim.mjs <email> [--revoke]");
  process.exit(1);
}
initializeApp({ projectId: process.env.GOOGLE_CLOUD_PROJECT });
const auth = getAuth();
const user = await auth.getUserByEmail(email);
if (!user.emailVerified && !revoke) {
  console.error(`Refusing: ${email} is not a verified email.`);
  process.exit(1);
}
const claims = { ...(user.customClaims || {}) };
if (revoke) delete claims.owner;
else claims.owner = true;
await auth.setCustomUserClaims(user.uid, claims);
console.log(`${revoke ? "Revoked" : "Granted"} owner claim for ${email} (uid ${user.uid}).`);

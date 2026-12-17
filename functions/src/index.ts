import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";

initializeApp();

// Must match firebase.json -> firestore[0].database
const db = getFirestore("ai-studio-android-talkstag-27af12a2-4fb5-43f9-a6cb-1dc24df65a2b");

// Server-side gift catalog (mirror of VirtualGift in Models.kt). Clients send only the code.
const GIFTS: Record<string, { cost: number; crownPoints: number; emoji: string; summary: string }> = {
  rose: { cost: 25, crownPoints: 50, emoji: "🌹", summary: "sent a Rose" },
  heart: { cost: 100, crownPoints: 200, emoji: "❤️", summary: "sent a Heart" },
  fire: { cost: 250, crownPoints: 500, emoji: "🔥", summary: "sent Stage Fire" },
  mic_drop: { cost: 800, crownPoints: 1800, emoji: "🎤", summary: "sent a Golden Mic" },
  diamond: { cost: 2500, crownPoints: 6500, emoji: "💎", summary: "sent a Diamond" },
  crown: { cost: 10000, crownPoints: 30000, emoji: "👑", summary: "sent a Royal Crown" },
};

const CROWN_THRESHOLDS = [500, 2000, 7500, 25000, 100000];
const crownLevelFor = (points: number) => CROWN_THRESHOLDS.filter((t) => points >= t).length;
const MAX_COINS = 100_000_000;
const clean = (v: unknown, max: number, fallback: string) =>
  (typeof v === "string" ? v.trim().slice(0, max) : "") || fallback;

/**
 * sendGift({ roomId, recipientId, giftCode }) -> { crownLevel }
 * Everything is decided server-side: price, balance check, crown points, room announcement.
 */
export const sendGift = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in first.");

  const { roomId, recipientId, giftCode } = request.data ?? {};
  const gift = GIFTS[String(giftCode)];
  if (!gift) throw new HttpsError("invalid-argument", "Unknown gift.");
  if (typeof roomId !== "string" || typeof recipientId !== "string" || !roomId || !recipientId) {
    throw new HttpsError("invalid-argument", "roomId and recipientId are required.");
  }

  const senderRef = db.doc(`publicProfiles/${uid}`);
  const recipientRef = db.doc(`publicProfiles/${recipientId}`);
  const roomRef = db.doc(`rooms/${roomId}`);
  const senderPartRef = roomRef.collection("participants").doc(uid);
  const recipientPartRef = roomRef.collection("participants").doc(recipientId);
  const bannedRef = db.doc(`bannedUsers/${uid}`);
  const msgRef = roomRef.collection("messages").doc();

  const crownLevel = await db.runTransaction(async (tx) => {
    const [sender, recipient, room, senderPart, recipientPart, banned] = await Promise.all([
      tx.get(senderRef), tx.get(recipientRef), tx.get(roomRef),
      tx.get(senderPartRef), tx.get(recipientPartRef), tx.get(bannedRef),
    ]);

    if (banned.exists) throw new HttpsError("permission-denied", "You are banned.");
    if (!room.exists) throw new HttpsError("not-found", "Room not found.");
    if (!sender.exists || !recipient.exists) throw new HttpsError("not-found", "Profile not found.");
    if (!senderPart.exists) throw new HttpsError("failed-precondition", "Join the room first.");
    if (!recipientPart.exists) throw new HttpsError("failed-precondition", "Recipient is not in this room.");

    // Owner = server-issued custom claim (never a Firestore field a user could edit)
    const isOwner = request.auth?.token.owner === true && request.auth?.token.email_verified === true;
    if (!isOwner && recipientId === uid) throw new HttpsError("invalid-argument", "Choose another member.");

    const balance = Number(sender.get("coinBalance") ?? 0);
    if (!isOwner) {
      if (balance < gift.cost) {
        throw new HttpsError("failed-precondition", `Not enough coins: need ${gift.cost}, have ${balance}.`);
      }
      tx.update(senderRef, { coinBalance: balance - gift.cost, updatedAt: FieldValue.serverTimestamp() });
    }

    const prevPoints = Number(recipient.get("crownPoints") ?? 0);
    const nextPoints = prevPoints + gift.crownPoints;
    const level = crownLevelFor(nextPoints);
    const crownUpdate = { crownPoints: nextPoints, crownLevel: level, updatedAt: FieldValue.serverTimestamp() };
    tx.update(recipientRef, crownUpdate);
    tx.update(recipientPartRef, crownUpdate);

    const senderName = clean(senderPart.get("displayName") ?? sender.get("displayName"), 40, "Member");
    const recipientName = clean(recipientPart.get("displayName") ?? recipient.get("displayName"), 40, "Member");
    const upgraded = level > crownLevelFor(prevPoints) ? " · Crown Upgraded ✨" : "";
    const role = String(senderPart.get("role") ?? "listener");
    const tier = String(sender.get("authorityTier") ?? "member");

    tx.set(msgRef, {
      roomId,
      senderId: uid,
      senderName,
      senderPhotoUrl: senderPart.get("photoUrl") ?? null,
      senderRole: ["owner", "admin", "host", "speaker", "listener"].includes(role) ? role : "listener",
      senderAuthorityTier: ["owner", "admin", "member"].includes(tier) ? tier : "member",
      senderStaffTitle: clean(sender.get("staffTitle"), 32, ""),
      senderNameColor: clean(sender.get("nameColor"), 16, ""),
      senderCrownLevel: Math.min(5, Number(sender.get("crownLevel") ?? 0)),
      messageType: "gift",
      text: `${gift.emoji} ${senderName} ${gift.summary} to ${recipientName}${upgraded}`,
      giftCode: String(giftCode),
      recipientId,
      recipientName,
      giftCost: gift.cost,
      giftCrownPoints: gift.crownPoints,
      createdAt: FieldValue.serverTimestamp(),
    });
    return level;
  });

  return { crownLevel };
});

/**
 * grantCoins({ targetUserId, amount }) -> { balance }
 * Owner-only for now. Real purchases must be added as a separate function that verifies a
 * Google Play / Stripe receipt server-side before crediting coins.
 */
export const grantCoins = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in first.");
  if (request.auth?.token.owner !== true || request.auth?.token.email_verified !== true) {
    throw new HttpsError("permission-denied", "Owner only.");
  }

  const { targetUserId, amount } = request.data ?? {};
  if (typeof targetUserId !== "string" || !Number.isInteger(amount) || amount < 1 || amount > 1_000_000) {
    throw new HttpsError("invalid-argument", "Bad targetUserId or amount.");
  }
  const ref = db.doc(`publicProfiles/${targetUserId}`);
  const balance = await db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (!snap.exists) throw new HttpsError("not-found", "Profile not found.");
    const next = Math.min(MAX_COINS, Number(snap.get("coinBalance") ?? 0) + amount);
    tx.update(ref, { coinBalance: next, updatedAt: FieldValue.serverTimestamp() });
    return next;
  });
  return { balance };
});

"use strict";

function friendPairKey(uidA, uidB) {
  return [String(uidA || "").trim(), String(uidB || "").trim()].sort().join("_");
}

async function sendFriendRequest(db, uid, { targetUid, nowMs = Date.now() }) {
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");
  if (cleanTarget === uid) throw new Error("You cannot send a friend request to yourself.");

  const pairId = friendPairKey(uid, cleanTarget);
  const reqRef = db.collection("friend_requests").document(pairId);
  const myUserRef = db.collection("users").document(uid);
  const targetUserRef = db.collection("users").document(cleanTarget);
  const friendRef = myUserRef.collection("friends").document(cleanTarget);

  return db.runTransaction(async (tx) => {
    const [mySnap, targetSnap, existingFriendSnap, existingReqSnap] = await Promise.all([
      tx.get(myUserRef),
      tx.get(targetUserRef),
      tx.get(friendRef),
      tx.get(reqRef),
    ]);

    if (!mySnap.exists) throw new Error("Your player profile is not synced online yet.");
    if (!targetSnap.exists || targetSnap.data()?.accountStatus === "deleted") {
      throw new Error("Target player not found.");
    }
    if (existingFriendSnap.exists) {
      throw new Error("You are already friends with this player.");
    }
    if (existingReqSnap.exists && existingReqSnap.data()?.status === "pending") {
      throw new Error("A friend request is already pending between you and this player.");
    }

    const myData = mySnap.data() || {};
    const targetData = targetSnap.data() || {};
    const payload = {
      id: pairId,
      fromUid: uid,
      toUid: cleanTarget,
      fromName: String(myData.displayName || "Player").slice(0, 24),
      fromAvatarId: Number(myData.avatarId || 0),
      toName: String(targetData.displayName || "Player").slice(0, 24),
      toAvatarId: Number(targetData.avatarId || 0),
      participantUids: [uid, cleanTarget],
      status: "pending",
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
    };
    tx.set(reqRef, payload);
    return payload;
  });
}

async function respondFriendRequest(db, uid, { requestId, accept, nowMs = Date.now() }) {
  const cleanId = String(requestId || "").trim();
  if (!cleanId) throw new Error("requestId is required.");
  const reqRef = db.collection("friend_requests").document(cleanId);

  return db.runTransaction(async (tx) => {
    const reqSnap = await tx.get(reqRef);
    if (!reqSnap.exists) throw new Error("Friend request not found.");
    const req = reqSnap.data() || {};
    if (req.toUid !== uid) throw new Error("Only the recipient can respond to this friend request.");
    if (req.status !== "pending") throw new Error(`Friend request already ${req.status}.`);

    const fromUid = String(req.fromUid || "");
    if (!accept) {
      tx.update(reqRef, { status: "declined", updatedAtMs: nowMs });
      return { requestId: cleanId, status: "declined" };
    }

    const fromUserRef = db.collection("users").document(fromUid);
    const toUserRef = db.collection("users").document(uid);
    const fromLbRef = db.collection("leaderboard").document(fromUid);
    const toLbRef = db.collection("leaderboard").document(uid);

    const [fromUserSnap, toUserSnap, fromLbSnap, toLbSnap] = await Promise.all([
      tx.get(fromUserRef),
      tx.get(toUserRef),
      tx.get(fromLbRef),
      tx.get(toLbRef),
    ]);

    const fromUser = fromUserSnap.exists ? fromUserSnap.data() || {} : {};
    const toUser = toUserSnap.exists ? toUserSnap.data() || {} : {};
    const fromLb = fromLbSnap.exists ? fromLbSnap.data() || {} : {};
    const toLb = toLbSnap.exists ? toLbSnap.data() || {} : {};

    tx.set(toUserRef.collection("friends").document(fromUid), {
      uid: fromUid,
      displayName: String(fromUser.displayName || req.fromName || "Player"),
      avatarId: Number(fromUser.avatarId ?? req.fromAvatarId ?? 0),
      trophies: Number(fromLb.trophies || 0),
      leagueTitle: String(fromLb.leagueTitle || "Wood I"),
      sinceMs: nowMs,
      updatedAtMs: nowMs,
    });
    tx.set(fromUserRef.collection("friends").document(uid), {
      uid,
      displayName: String(toUser.displayName || req.toName || "Player"),
      avatarId: Number(toUser.avatarId ?? req.toAvatarId ?? 0),
      trophies: Number(toLb.trophies || 0),
      leagueTitle: String(toLb.leagueTitle || "Wood I"),
      sinceMs: nowMs,
      updatedAtMs: nowMs,
    });
    tx.update(reqRef, { status: "accepted", updatedAtMs: nowMs });
    return { requestId: cleanId, status: "accepted", friendUid: fromUid };
  });
}

async function removeFriend(db, uid, { friendUid }) {
  const cleanFriend = String(friendUid || "").trim();
  if (!cleanFriend) throw new Error("friendUid is required.");
  const myFriendRef = db.collection("users").document(uid).collection("friends").document(cleanFriend);
  const theirFriendRef = db.collection("users").document(cleanFriend).collection("friends").document(uid);
  const reqRef = db.collection("friend_requests").document(friendPairKey(uid, cleanFriend));

  await db.runTransaction(async (tx) => {
    tx.delete(myFriendRef);
    tx.delete(theirFriendRef);
    const reqSnap = await tx.get(reqRef);
    if (reqSnap.exists) {
      tx.delete(reqRef);
    }
  });
  return { removed: true, friendUid: cleanFriend };
}

async function sendRoomInvite(db, uid, { targetUid, roomCode, nowMs = Date.now() }) {
  const cleanTarget = String(targetUid || "").trim();
  const code = String(roomCode || "").trim().toUpperCase();
  if (!cleanTarget || !code) throw new Error("targetUid and roomCode are required.");
  if (cleanTarget === uid) throw new Error("Cannot invite yourself.");

  const friendRef = db.collection("users").document(uid).collection("friends").document(cleanTarget);
  const senderRef = db.collection("users").document(uid);
  const roomRef = db.collection("online_rooms").document(code);
  const inviteId = `inv_${code}_${uid}_${cleanTarget}`;
  const inviteRef = db.collection("room_invites").document(inviteId);

  return db.runTransaction(async (tx) => {
    const [friendSnap, senderSnap, roomSnap] = await Promise.all([
      tx.get(friendRef),
      tx.get(senderRef),
      tx.get(roomRef),
    ]);
    if (!friendSnap.exists) throw new Error("You can only send direct room invites to friends.");
    if (!roomSnap.exists) throw new Error("Waiting room not found.");
    const room = roomSnap.data() || {};
    if (room.status !== "waiting") throw new Error("Room is no longer waiting for players.");
    const memberUids = Array.isArray(room.memberUids) ? room.memberUids : [];
    if (!memberUids.includes(uid)) throw new Error("You must be inside the room to invite a friend.");
    if (memberUids.includes(cleanTarget)) throw new Error("Friend is already in this room.");
    const maxPlayers = Math.min(4, Math.max(2, Number(room.maxPlayers || 2)));
    if (memberUids.length >= maxPlayers) throw new Error("Room is already full.");

    const senderData = senderSnap.exists ? senderSnap.data() || {} : {};
    const payload = {
      id: inviteId,
      roomCode: code,
      fromUid: uid,
      fromName: String(senderData.displayName || room.hostName || "Friend").slice(0, 24),
      toUid: cleanTarget,
      participantUids: [uid, cleanTarget],
      matchMode: String(room.matchMode || "friend"),
      maxPlayers,
      status: "pending",
      createdAtMs: nowMs,
      expiresAtMs: nowMs + 10 * 60 * 1000,
    };
    tx.set(inviteRef, payload);
    return payload;
  });
}

async function respondRoomInvite(
  db,
  uid,
  { inviteId, accept, playerName = "Player", avatarId = 0, tokenStyle = "token_classic", nowMs = Date.now() }
) {
  const cleanId = String(inviteId || "").trim();
  if (!cleanId) throw new Error("inviteId is required.");
  const inviteRef = db.collection("room_invites").document(cleanId);

  return db.runTransaction(async (tx) => {
    const invSnap = await tx.get(inviteRef);
    if (!invSnap.exists) throw new Error("Room invite not found.");
    const inv = invSnap.data() || {};
    if (inv.toUid !== uid) throw new Error("Only the invited player can respond.");
    if (inv.status !== "pending") throw new Error(`Invite already ${inv.status}.`);

    if (!accept) {
      tx.update(inviteRef, { status: "declined", updatedAtMs: nowMs });
      return { inviteId: cleanId, status: "declined", roomCode: inv.roomCode };
    }
    if (Number(inv.expiresAtMs || 0) > 0 && nowMs > Number(inv.expiresAtMs)) {
      tx.update(inviteRef, { status: "expired", updatedAtMs: nowMs });
      throw new Error("Room invite has expired.");
    }

    const code = String(inv.roomCode || "").trim().toUpperCase();
    const roomRef = db.collection("online_rooms").document(code);
    const roomSnap = await tx.get(roomRef);
    if (!roomSnap.exists) throw new Error("Invited room no longer exists.");
    const room = roomSnap.data() || {};
    if (room.status !== "waiting") throw new Error("Invited room has already started.");

    const members = Array.isArray(room.members) ? [...room.members] : [];
    const memberUids = Array.isArray(room.memberUids) ? [...room.memberUids] : [];
    const maxPlayers = Math.min(4, Math.max(2, Number(room.maxPlayers || 2)));

    if (!memberUids.includes(uid)) {
      if (memberUids.length >= maxPlayers) throw new Error("Invited room is already full.");
      const usedColors = new Set(members.map((m) => m.color));
      const nextColor = ["RED", "GREEN", "BLUE", "YELLOW"].find((c) => !usedColors.has(c)) || "BLUE";
      members.push({
        uid,
        name: String(playerName || "Player").slice(0, 24),
        avatarId: Number(avatarId || 0),
        color: nextColor,
        tokenStyle: String(tokenStyle || "token_classic"),
      });
      memberUids.push(uid);
      tx.update(roomRef, { members, memberUids, updatedAtMs: nowMs });
    }

    tx.update(inviteRef, { status: "accepted", updatedAtMs: nowMs });
    return { inviteId: cleanId, status: "accepted", roomCode: code };
  });
}

module.exports = {
  friendPairKey,
  sendFriendRequest,
  respondFriendRequest,
  removeFriend,
  sendRoomInvite,
  respondRoomInvite,
};

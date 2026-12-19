"use strict";

const crypto = require("node:crypto");
const { CLUB_CHAT_COOLDOWN_MS, PRESENCE_ONLINE_WINDOW_MS } = require("./constants");
const { calculatePlayerValue } = require("./playerValue");

const MAX_CLUB_MEMBERS = 30;

function friendPairKey(uidA, uidB) {
  return [String(uidA || "").trim(), String(uidB || "").trim()].sort().join("_");
}

function resolveEffectivePresence(userData = {}, nowMs = Date.now()) {
  const rawStatus = String(userData.presenceStatus || "").toLowerCase();
  const lastSeen = Number(userData.lastSeenAtMs || userData.updatedAtMs || 0);
  if (rawStatus === "offline") return "offline";
  if (lastSeen > 0 && nowMs - lastSeen <= PRESENCE_ONLINE_WINDOW_MS) {
    return rawStatus === "in_match" ? "in_match" : "online";
  }
  return "offline";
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

async function updatePresence(db, uid, { status = "online", currentRoomCode = "", nowMs = Date.now() }) {
  const raw = String(status || "online").trim().toLowerCase();
  const presenceStatus = ["online", "in_match", "offline"].includes(raw) ? raw : "online";
  const roomCode = presenceStatus === "in_match" ? String(currentRoomCode || "").trim().toUpperCase().slice(0, 16) : "";
  const userRef = db.collection("users").document(uid);
  const snap = await userRef.get();
  if (!snap.exists) {
    return { updated: false, presenceStatus, lastSeenAtMs: nowMs };
  }
  await userRef.update({
    presenceStatus,
    currentRoomCode: roomCode,
    lastSeenAtMs: nowMs,
    updatedAtMs: nowMs,
  });
  return { updated: true, presenceStatus, currentRoomCode: roomCode, lastSeenAtMs: nowMs };
}

async function listFriendsWithPresence(db, uid, { nowMs = Date.now() }) {
  const friendsSnap = await db.collection("users").document(uid).collection("friends").get();
  if (friendsSnap.empty) {
    return { friends: [], nowMs };
  }
  const baseFriends = friendsSnap.docs.map((d) => ({ uid: d.id, ...(d.data() || {}) }));
  const enriched = await Promise.all(
    baseFriends.map(async (f) => {
      const fUid = String(f.uid || "");
      const [uSnap, lSnap] = await Promise.all([
        db.collection("users").document(fUid).get(),
        db.collection("leaderboard").document(fUid).get(),
      ]);
      const uData = uSnap.exists ? uSnap.data() || {} : {};
      const lData = lSnap.exists ? lSnap.data() || {} : {};
      const presenceStatus = resolveEffectivePresence(uData, nowMs);
      return {
        uid: fUid,
        displayName: String(uData.displayName || f.displayName || "Player"),
        avatarId: Number(uData.avatarId ?? f.avatarId ?? 0),
        trophies: Number(lData.trophies ?? f.trophies ?? 0),
        leagueTitle: String(lData.leagueTitle || f.leagueTitle || "Bronze III"),
        sinceMs: Number(f.sinceMs || 0),
        presenceStatus,
        lastSeenAtMs: Number(uData.lastSeenAtMs || f.updatedAtMs || 0),
        currentRoomCode: presenceStatus === "in_match" ? String(uData.currentRoomCode || "") : "",
        clubId: String(uData.clubId || ""),
        clubName: String(uData.clubName || ""),
      };
    })
  );
  const rankOrder = { in_match: 0, online: 1, offline: 2 };
  enriched.sort((a, b) => {
    const rDiff = (rankOrder[a.presenceStatus] ?? 2) - (rankOrder[b.presenceStatus] ?? 2);
    if (rDiff !== 0) return rDiff;
    return Number(b.trophies || 0) - Number(a.trophies || 0);
  });
  return { friends: enriched, nowMs };
}

async function createClub(
  db,
  uid,
  { name, tag, description = "", badgeId = "badge_royal_crest", minTrophies = 0, isOpen = true, nowMs = Date.now() }
) {
  const cleanName = String(name || "").trim().replace(/\s+/g, " ").slice(0, 28);
  const cleanTag = String(tag || "").trim().toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 5);
  const cleanDesc = String(description || "").trim().slice(0, 140);
  const cleanBadge = String(badgeId || "badge_royal_crest").trim().slice(0, 48);
  const minTrophyReq = Math.max(0, Math.min(5000, Math.round(Number(minTrophies || 0))));

  if (cleanName.length < 3) throw new Error("Club name must be at least 3 characters.");
  if (cleanTag.length < 2) throw new Error("Club tag must be 2 to 5 alphanumeric characters.");

  const clubId = `clb_${crypto.randomBytes(4).toString("hex")}`;
  const clubRef = db.collection("clubs").document(clubId);
  const memberRef = clubRef.collection("members").document(uid);
  const userRef = db.collection("users").document(uid);
  const lbRef = db.collection("leaderboard").document(uid);

  return db.runTransaction(async (tx) => {
    const [uSnap, lbSnap] = await Promise.all([tx.get(userRef), tx.get(lbRef)]);
    if (!uSnap.exists) throw new Error("Player account not found.");
    const uData = uSnap.data() || {};
    if (uData.clubId) {
      throw new Error("Leave your current club before creating a new one.");
    }
    const lbData = lbSnap.exists ? lbSnap.data() || {} : {};
    const trophies = Math.max(0, Number(lbData.trophies || 0));
    const displayName = String(uData.displayName || "Player").slice(0, 24);
    const avatarId = Number(uData.avatarId || 0);
    const playerValue = Number(uData.playerValue || calculatePlayerValue(uData, lbData));

    const clubDoc = {
      id: clubId,
      name: cleanName,
      tag: cleanTag,
      description: cleanDesc,
      badgeId: cleanBadge,
      leaderUid: uid,
      leaderName: displayName,
      minTrophies: minTrophyReq,
      isOpen: Boolean(isOpen),
      memberCount: 1,
      memberUids: [uid],
      totalTrophies: trophies,
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
    };
    const memberDoc = {
      uid,
      displayName,
      avatarId,
      role: "LEADER",
      trophies,
      leagueTitle: String(lbData.leagueTitle || "Bronze III"),
      playerValue,
      joinedAtMs: nowMs,
      lastChatAtMs: 0,
    };

    tx.set(clubRef, clubDoc);
    tx.set(memberRef, memberDoc);
    tx.update(userRef, {
      clubId,
      clubName: cleanName,
      clubTag: cleanTag,
      clubRole: "LEADER",
      updatedAtMs: nowMs,
    });

    return { club: clubDoc, member: memberDoc };
  });
}

async function joinClub(db, uid, { clubId, nowMs = Date.now() }) {
  const cleanId = String(clubId || "").trim();
  if (!cleanId) throw new Error("clubId is required.");

  const clubRef = db.collection("clubs").document(cleanId);
  const memberRef = clubRef.collection("members").document(uid);
  const userRef = db.collection("users").document(uid);
  const lbRef = db.collection("leaderboard").document(uid);

  return db.runTransaction(async (tx) => {
    const [clubSnap, uSnap, lbSnap, existingMemberSnap] = await Promise.all([
      tx.get(clubRef),
      tx.get(userRef),
      tx.get(lbRef),
      tx.get(memberRef),
    ]);
    if (!clubSnap.exists) throw new Error("Club not found.");
    if (!uSnap.exists) throw new Error("Player account not found.");

    const club = clubSnap.data() || {};
    const uData = uSnap.data() || {};
    const lbData = lbSnap.exists ? lbSnap.data() || {} : {};
    const trophies = Math.max(0, Number(lbData.trophies || 0));

    if (uData.clubId && uData.clubId !== cleanId) {
      throw new Error("Leave your current club before joining another club.");
    }
    if (existingMemberSnap.exists || (Array.isArray(club.memberUids) && club.memberUids.includes(uid))) {
      throw new Error("You are already a member of this club.");
    }
    if (club.isOpen === false) {
      throw new Error("This club is currently closed to new members.");
    }
    const curMembers = Array.isArray(club.memberUids) ? [...club.memberUids] : [];
    if (curMembers.length >= MAX_CLUB_MEMBERS) {
      throw new Error("This club is full (30/30 members).");
    }
    if (trophies < Number(club.minTrophies || 0)) {
      throw new Error(`Requires at least ${club.minTrophies} trophies to join.`);
    }

    curMembers.push(uid);
    const nextMemberUids = Array.from(new Set(curMembers));
    const displayName = String(uData.displayName || "Player").slice(0, 24);
    const avatarId = Number(uData.avatarId || 0);
    const playerValue = Number(uData.playerValue || calculatePlayerValue(uData, lbData));
    const nextTotalTrophies = Math.max(0, Number(club.totalTrophies || 0)) + trophies;

    const memberDoc = {
      uid,
      displayName,
      avatarId,
      role: "MEMBER",
      trophies,
      leagueTitle: String(lbData.leagueTitle || "Bronze III"),
      playerValue,
      joinedAtMs: nowMs,
      lastChatAtMs: 0,
    };

    tx.set(memberRef, memberDoc);
    tx.update(clubRef, {
      memberUids: nextMemberUids,
      memberCount: nextMemberUids.length,
      totalTrophies: nextTotalTrophies,
      updatedAtMs: nowMs,
    });
    tx.update(userRef, {
      clubId: cleanId,
      clubName: String(club.name || ""),
      clubTag: String(club.tag || ""),
      clubRole: "MEMBER",
      updatedAtMs: nowMs,
    });

    return {
      club: {
        ...club,
        memberUids: nextMemberUids,
        memberCount: nextMemberUids.length,
        totalTrophies: nextTotalTrophies,
      },
      member: memberDoc,
    };
  });
}

async function leaveClub(db, uid, { nowMs = Date.now() }) {
  const userRef = db.collection("users").document(uid);
  const uSnap = await userRef.get();
  if (!uSnap.exists) throw new Error("Player account not found.");
  const uData = uSnap.data() || {};
  const clubId = String(uData.clubId || "").trim();
  if (!clubId) throw new Error("You are not currently in a club.");

  const clubRef = db.collection("clubs").document(clubId);
  const membersSnap = await clubRef.collection("members").get();
  const memberRefsMap = new Map(membersSnap.docs.map((d) => [d.id, d]));

  return db.runTransaction(async (tx) => {
    const [clubSnap, userTxSnap] = await Promise.all([tx.get(clubRef), tx.get(userRef)]);
    if (!clubSnap.exists) {
      tx.update(userRef, { clubId: "", clubName: "", clubTag: "", clubRole: "", updatedAtMs: nowMs });
      return { left: true, clubId, clubClosed: true };
    }
    const club = clubSnap.data() || {};
    const leavingMemberData = memberRefsMap.get(uid)?.data() || {};
    const nextMemberUids = (Array.isArray(club.memberUids) ? club.memberUids : []).filter((m) => m !== uid);
    const remainingMembers = membersSnap.docs
      .filter((d) => d.id !== uid)
      .map((d) => ({ uid: d.id, ...(d.data() || {}) }))
      .sort((a, b) => Number(b.trophies || 0) - Number(a.trophies || 0));

    tx.delete(clubRef.collection("members").document(uid));
    if (userTxSnap.exists) {
      tx.update(userRef, {
        clubId: "",
        clubName: "",
        clubTag: "",
        clubRole: "",
        updatedAtMs: nowMs,
      });
    }

    if (nextMemberUids.length === 0 || remainingMembers.length === 0) {
      tx.delete(clubRef);
      return { left: true, clubId, clubClosed: true };
    }

    let nextLeaderUid = String(club.leaderUid || "");
    let nextLeaderName = String(club.leaderName || "Leader");
    if (nextLeaderUid === uid) {
      const successor = remainingMembers[0];
      nextLeaderUid = successor.uid;
      nextLeaderName = String(successor.displayName || "Leader");
      tx.update(clubRef.collection("members").document(successor.uid), { role: "LEADER" });
      tx.update(db.collection("users").document(successor.uid), {
        clubRole: "LEADER",
        updatedAtMs: nowMs,
      });
    }

    const nextTotalTrophies = Math.max(
      0,
      Number(club.totalTrophies || 0) - Number(leavingMemberData.trophies || 0)
    );
    tx.update(clubRef, {
      memberUids: nextMemberUids,
      memberCount: nextMemberUids.length,
      leaderUid: nextLeaderUid,
      leaderName: nextLeaderName,
      totalTrophies: nextTotalTrophies,
      updatedAtMs: nowMs,
    });
    return { left: true, clubId, clubClosed: false, nextLeaderUid };
  });
}

async function listClubs(db, uid, { query = "", nowMs = Date.now() }) {
  const cleanQuery = String(query || "").trim().toLowerCase();
  const [uSnap, clubsSnap] = await Promise.all([
    db.collection("users").document(uid).get(),
    db.collection("clubs").get(),
  ]);
  const uData = uSnap.exists ? uSnap.data() || {} : {};
  const myClubId = String(uData.clubId || "").trim();

  const allClubs = clubsSnap.docs.map((d) => ({ id: d.id, ...(d.data() || {}) }));
  const filteredOpen = allClubs
    .filter((c) => {
      if (!cleanQuery) return true;
      return (
        String(c.name || "").toLowerCase().includes(cleanQuery) ||
        String(c.tag || "").toLowerCase().includes(cleanQuery)
      );
    })
    .sort((a, b) => Number(b.totalTrophies || 0) - Number(a.totalTrophies || 0))
    .slice(0, 30);

  let myClub = myClubId ? allClubs.find((c) => c.id === myClubId) || null : null;
  let myClubMembers = [];
  let myClubMessages = [];

  if (myClubId && myClub) {
    const [membersSnap, msgsSnap] = await Promise.all([
      db.collection("clubs").document(myClubId).collection("members").get(),
      db.collection("clubs").document(myClubId).collection("messages").get(),
    ]);

    myClubMembers = await Promise.all(
      membersSnap.docs.map(async (d) => {
        const m = d.data() || {};
        const [mUserSnap, mLbSnap] = await Promise.all([
          db.collection("users").document(d.id).get(),
          db.collection("leaderboard").document(d.id).get(),
        ]);
        const mUser = mUserSnap.exists ? mUserSnap.data() || {} : {};
        const mLb = mLbSnap.exists ? mLbSnap.data() || {} : {};
        return {
          uid: d.id,
          displayName: String(mUser.displayName || m.displayName || "Player"),
          avatarId: Number(mUser.avatarId ?? m.avatarId ?? 0),
          role: String(m.role || "MEMBER"),
          trophies: Number(mLb.trophies ?? m.trophies ?? 0),
          leagueTitle: String(mLb.leagueTitle || m.leagueTitle || "Bronze III"),
          playerValue: Number(mUser.playerValue ?? m.playerValue ?? 0),
          presenceStatus: resolveEffectivePresence(mUser, nowMs),
          lastSeenAtMs: Number(mUser.lastSeenAtMs || 0),
        };
      })
    );
    myClubMembers.sort((a, b) => {
      if (a.role !== b.role) return a.role === "LEADER" ? -1 : 1;
      return Number(b.trophies || 0) - Number(a.trophies || 0);
    });

    myClubMessages = msgsSnap.docs
      .map((d) => ({ id: d.id, ...(d.data() || {}) }))
      .sort((a, b) => Number(a.createdAtMs || 0) - Number(b.createdAtMs || 0))
      .slice(-25);
  }

  return {
    myClub,
    myClubMembers,
    myClubMessages,
    openClubs: filteredOpen,
    nowMs,
  };
}

async function sendClubMessage(db, uid, { clubId, text, nowMs = Date.now() }) {
  const cleanId = String(clubId || "").trim();
  const cleanText = String(text || "").trim().replace(/\s+/g, " ").slice(0, 160);
  if (!cleanId) throw new Error("clubId is required.");
  if (!cleanText) throw new Error("Message cannot be empty.");

  const clubRef = db.collection("clubs").document(cleanId);
  const memberRef = clubRef.collection("members").document(uid);
  const userRef = db.collection("users").document(uid);
  const msgId = `cmsg_${nowMs}_${crypto.randomBytes(3).toString("hex")}`;
  const msgRef = clubRef.collection("messages").document(msgId);

  return db.runTransaction(async (tx) => {
    const [clubSnap, memberSnap, userSnap] = await Promise.all([
      tx.get(clubRef),
      tx.get(memberRef),
      tx.get(userRef),
    ]);
    if (!clubSnap.exists) throw new Error("Club not found.");
    if (!memberSnap.exists) throw new Error("Only club members can post in club chat.");

    const member = memberSnap.data() || {};
    const uData = userSnap.exists ? userSnap.data() || {} : {};
    const lastAt = Number(member.lastChatAtMs || 0);
    if (lastAt > 0 && nowMs - lastAt < CLUB_CHAT_COOLDOWN_MS) {
      throw new Error("Club chat cooldown active — wait a moment.");
    }

    const payload = {
      id: msgId,
      clubId: cleanId,
      senderUid: uid,
      senderName: String(uData.displayName || member.displayName || "Member").slice(0, 24),
      senderRole: String(member.role || "MEMBER"),
      avatarId: Number(uData.avatarId ?? member.avatarId ?? 0),
      text: cleanText,
      createdAtMs: nowMs,
    };
    tx.set(msgRef, payload);
    tx.update(memberRef, { lastChatAtMs: nowMs });
    return payload;
  });
}

async function searchPlayers(db, uid, { query = "", limit = 15 } = {}) {
  const cleanQuery = String(query || "").trim().toLowerCase().replace(/^#/, "");
  const maxItems = Math.min(25, Math.max(1, Number(limit || 15)));
  const myUserRef = db.collection("users").document(uid);

  const [usersSnap, lbSnap, myFriendsSnap, myReqsSnap] = await Promise.all([
    db.collection("users").get(),
    db.collection("leaderboard").get(),
    myUserRef.collection("friends").get().catch(() => ({ docs: [] })),
    db.collection("friend_requests").where("participantUids", "array-contains", uid).get().catch(() => ({ docs: [] })),
  ]);

  const lbByUid = new Map();
  for (const d of (lbSnap && lbSnap.docs) || []) {
    lbByUid.set(d.id, d.data() || {});
  }
  const friendUids = new Set(((myFriendsSnap && myFriendsSnap.docs) || []).map((d) => d.id));
  const pendingUids = new Set();
  for (const d of (myReqsSnap && myReqsSnap.docs) || []) {
    const r = d.data() || {};
    if (r.status === "pending") {
      if (r.fromUid && r.fromUid !== uid) pendingUids.add(r.fromUid);
      if (r.toUid && r.toUid !== uid) pendingUids.add(r.toUid);
    }
  }

  const results = [];
  for (const d of (usersSnap && usersSnap.docs) || []) {
    const targetUid = d.id;
    if (!targetUid || targetUid === uid) continue;
    const u = d.data() || {};
    if (u.accountStatus === "deleted" || u.blocked === true) continue;
    const displayName = String(u.displayName || "Player").slice(0, 24);
    const shortCode = targetUid.slice(0, 8).toUpperCase();
    if (cleanQuery) {
      const nameMatch = displayName.toLowerCase().includes(cleanQuery);
      const idMatch = targetUid.toLowerCase().startsWith(cleanQuery) || shortCode.toLowerCase().includes(cleanQuery);
      if (!nameMatch && !idMatch) continue;
    }
    const lb = lbByUid.get(targetUid) || {};
    results.push({
      uid: targetUid,
      shortCode,
      displayName,
      avatarId: Number(u.avatarId ?? lb.avatarId ?? 0),
      trophies: Number(lb.trophies || 0),
      leagueTitle: String(lb.leagueTitle || "Bronze III"),
      isFriend: friendUids.has(targetUid),
      isPending: pendingUids.has(targetUid),
    });
  }

  results.sort((a, b) => (b.trophies - a.trophies) || a.displayName.localeCompare(b.displayName));
  return { players: results.slice(0, maxItems) };
}

module.exports = {
  friendPairKey,
  resolveEffectivePresence,
  searchPlayers,
  sendFriendRequest,
  respondFriendRequest,
  removeFriend,
  sendRoomInvite,
  respondRoomInvite,
  updatePresence,
  listFriendsWithPresence,
  createClub,
  joinClub,
  leaveClub,
  listClubs,
  sendClubMessage,
};

/**
 * Trigger: onUserDeleted
 *
 * Fires when a Firebase Authentication user is permanently deleted (either via
 * the in-app self-service deletion flow or manually in Firebase Console).
 *
 * Performs idempotent server-side cleanup:
 * 1. Purges `users/{uid}/devices/*` and `users/{uid}` first to avoid PII leaks.
 * 2. Best-effort purges `avatars/{uid}/` in Firebase Storage.
 * 3. Discovers all groups referencing `uid` via `memberIds` and `collectionGroup("members")`.
 * 4. For solo groups: deletes group cover prefix in Storage and sets `deletionRequested = true`
 *    so `onGroupDeletionRequested` cascades all subcollections.
 * 5. For shared groups: snapshots historical `GROUP`/`SUBUNIT` contributions and withdrawals,
 *    updates/tombstones affected subunits, updates group `memberIds`/`deletedMemberIds`/`createdBy`
 *    + `members` subcollection atomically, and removes ephemeral `nudges` referencing `uid`.
 */

import "../config";
import * as functionsV1 from "firebase-functions/v1";
import { logger } from "firebase-functions/v2";
import * as admin from "firebase-admin";
import { CashWithdrawalDoc, ContributionDoc, GroupDoc, SubunitDoc } from "../types";
import { isPendingUserId } from "../services/pendingUser.service";

const db = () => admin.firestore();

const BATCH_SIZE = 500;
const TOMBSTONE_TTL_MS = 60 * 24 * 60 * 60 * 1000;
const SHARE_SCALE = 10;
const SHARE_SCALE_FACTOR = 10_000_000_000n;

async function deleteRefsInBatches(
  refs: FirebaseFirestore.DocumentReference[]
): Promise<void> {
  for (let i = 0; i < refs.length; i += BATCH_SIZE) {
    const batch = db().batch();
    refs.slice(i, i + BATCH_SIZE).forEach((ref) => batch.delete(ref));
    await batch.commit();
  }
}

async function deleteCollectionInBatches(
  collectionRef: FirebaseFirestore.CollectionReference
): Promise<void> {
  // eslint-disable-next-line no-constant-condition
  while (true) {
    const snapshot = await collectionRef.limit(BATCH_SIZE).get();
    if (snapshot.empty) break;

    const batch = db().batch();
    snapshot.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();

    if (snapshot.size < BATCH_SIZE) break;
  }
}

async function deleteStoragePrefixBestEffort(prefix: string): Promise<void> {
  try {
    await admin.storage().bucket().deleteFiles({ prefix });
  } catch (err) {
    logger.warn("onUserDeleted: Best-effort storage prefix delete failed", { prefix, err });
  }
}

function buildEqualSnapshot(memberIds: string[]): Record<string, string> {
  const sorted = [...memberIds].sort();
  return Object.fromEntries(sorted.map((id) => [id, "1"]));
}

function parseDecimalToScaledBigInt(value: string): bigint | null {
  const trimmed = value.trim();
  if (!trimmed || !/^\d+(\.\d+)?$/.test(trimmed)) return null;
  const [intPart, fracPart = ""] = trimmed.split(".");
  const paddedFrac = fracPart.slice(0, SHARE_SCALE).padEnd(SHARE_SCALE, "0");
  const extraDigit = fracPart.length > SHARE_SCALE ? Number(fracPart[SHARE_SCALE]) : 0;
  let scaled = BigInt(intPart) * SHARE_SCALE_FACTOR + BigInt(paddedFrac);
  if (extraDigit >= 5) {
    scaled += 1n;
  }
  return scaled;
}

function formatScaledBigInt(scaled: bigint): string {
  const intPart = scaled / SHARE_SCALE_FACTOR;
  const fracPart = (scaled % SHARE_SCALE_FACTOR).toString().padStart(SHARE_SCALE, "0");
  const strippedFrac = fracPart.replace(/0+$/, "");
  return strippedFrac.length > 0 ? `${intPart}.${strippedFrac}` : `${intPart}`;
}

export function rescaleSharesAfterRemoval(
  removedUserId: string,
  currentShares: Record<string, string> | undefined
): Record<string, string> {
  if (!currentShares) return {};
  const remainingEntries = Object.entries(currentShares).filter(([id]) => id !== removedUserId);
  if (remainingEntries.length === 0) return {};

  const parsedEntries: Array<[string, bigint]> = [];
  let totalWeight = 0n;
  for (const [id, rawShare] of remainingEntries) {
    const scaled = parseDecimalToScaledBigInt(rawShare);
    if (scaled === null) {
      return Object.fromEntries(remainingEntries);
    }
    parsedEntries.push([id, scaled]);
    totalWeight += scaled;
  }

  if (totalWeight === 0n) {
    return Object.fromEntries(remainingEntries);
  }

  const rescaled: Record<string, string> = {};
  for (const [id, weight] of parsedEntries) {
    const scaledShare = (weight * SHARE_SCALE_FACTOR * 2n + totalWeight) / (2n * totalWeight);
    rescaled[id] = formatScaledBigInt(scaledShare);
  }
  return rescaled;
}

interface PendingDocUpdate {
  ref: FirebaseFirestore.DocumentReference;
  data: Record<string, unknown>;
}

async function commitUpdatesInBatches(updates: PendingDocUpdate[]): Promise<void> {
  for (let i = 0; i < updates.length; i += BATCH_SIZE) {
    const batch = db().batch();
    updates.slice(i, i + BATCH_SIZE).forEach(({ ref, data }) => batch.update(ref, data));
    await batch.commit();
  }
}

function hasNonEmptySnapshot(snapshot: Record<string, string> | undefined): boolean {
  return Boolean(snapshot && Object.keys(snapshot).length > 0);
}

function resolveContributionScope(doc: ContributionDoc): string {
  if (doc.contributionScope && doc.contributionScope.trim().length > 0) {
    return doc.contributionScope;
  }
  return doc.subunitId ? "SUBUNIT" : "USER";
}

function resolveSnapshotForDoc(
  scope: string,
  subunitId: string | undefined,
  groupSnapshot: Record<string, string>,
  affectedSubunitsMap: Map<string, SubunitDoc>
): Record<string, string> | null {
  if (scope === "GROUP") {
    return groupSnapshot;
  }
  if (scope === "SUBUNIT" && subunitId) {
    const subunit = affectedSubunitsMap.get(subunitId);
    if (!subunit) return null;
    if (subunit.memberShares && Object.keys(subunit.memberShares).length > 0) {
      return subunit.memberShares;
    }
    if (subunit.memberIds && subunit.memberIds.length > 0) {
      return buildEqualSnapshot(subunit.memberIds);
    }
  }
  return null;
}

async function snapshotSharedGroupFinancialRecords(
  groupRef: FirebaseFirestore.DocumentReference,
  preRemovalMemberIds: string[],
  affectedSubunitsMap: Map<string, SubunitDoc>
): Promise<void> {
  const groupSnapshot = buildEqualSnapshot(preRemovalMemberIds);
  const [contributionsSnap, withdrawalsSnap] = await Promise.all([
    groupRef.collection("contributions").get(),
    groupRef.collection("cash_withdrawals").get(),
  ]);

  const nowServerTimestamp = admin.firestore.FieldValue.serverTimestamp();
  const pendingUpdates: PendingDocUpdate[] = [];

  for (const docSnap of contributionsSnap.docs) {
    const data = docSnap.data() as ContributionDoc;
    if (data.isDeleted === true || hasNonEmptySnapshot(data.memberSharesSnapshot)) continue;
    const scope = resolveContributionScope(data);
    const snapshot = resolveSnapshotForDoc(scope, data.subunitId, groupSnapshot, affectedSubunitsMap);
    if (snapshot && Object.keys(snapshot).length > 0) {
      pendingUpdates.push({
        ref: docSnap.ref,
        data: {
          memberSharesSnapshot: snapshot,
          serverUpdatedAt: nowServerTimestamp,
          lastUpdatedAt: nowServerTimestamp,
        },
      });
    }
  }

  for (const docSnap of withdrawalsSnap.docs) {
    const data = docSnap.data() as CashWithdrawalDoc;
    if (data.isDeleted === true || hasNonEmptySnapshot(data.memberSharesSnapshot)) continue;
    const scope = data.withdrawalScope || "GROUP";
    const snapshot = resolveSnapshotForDoc(scope, data.subunitId, groupSnapshot, affectedSubunitsMap);
    if (snapshot && Object.keys(snapshot).length > 0) {
      pendingUpdates.push({
        ref: docSnap.ref,
        data: {
          memberSharesSnapshot: snapshot,
          serverUpdatedAt: nowServerTimestamp,
          lastUpdatedAt: nowServerTimestamp,
        },
      });
    }
  }

  if (pendingUpdates.length > 0) {
    await commitUpdatesInBatches(pendingUpdates);
  }
}

async function updateAffectedSubunits(
  groupRef: FirebaseFirestore.DocumentReference,
  uid: string,
  affectedSubunitsMap: Map<string, SubunitDoc>
): Promise<void> {
  if (affectedSubunitsMap.size === 0) return;

  const nowServerTimestamp = admin.firestore.FieldValue.serverTimestamp();
  const updates: PendingDocUpdate[] = [];

  for (const [subunitId, subunit] of affectedSubunitsMap.entries()) {
    const subunitRef = groupRef.collection("subunits").doc(subunitId);
    const remainingSubunitMembers = (subunit.memberIds || []).filter((id) => id !== uid);

    if (remainingSubunitMembers.length === 0) {
      updates.push({
        ref: subunitRef,
        data: {
          memberIds: [],
          memberShares: {},
          isDeleted: true,
          deletedAt: nowServerTimestamp,
          serverUpdatedAt: nowServerTimestamp,
          lastUpdatedAt: nowServerTimestamp,
          expireAt: admin.firestore.Timestamp.fromMillis(Date.now() + TOMBSTONE_TTL_MS),
        },
      });
    } else {
      const rescaledShares = rescaleSharesAfterRemoval(uid, subunit.memberShares);
      updates.push({
        ref: subunitRef,
        data: {
          memberIds: admin.firestore.FieldValue.arrayRemove(uid),
          memberShares: rescaledShares,
          serverUpdatedAt: nowServerTimestamp,
          lastUpdatedAt: nowServerTimestamp,
        },
      });
    }
  }

  await commitUpdatesInBatches(updates);
}

async function deleteUserNudges(
  groupRef: FirebaseFirestore.DocumentReference,
  uid: string
): Promise<void> {
  const [fromSnap, toSnap] = await Promise.all([
    groupRef.collection("nudges").where("fromUserId", "==", uid).get(),
    groupRef.collection("nudges").where("toUserId", "==", uid).get(),
  ]);

  const refsById = new Map<string, FirebaseFirestore.DocumentReference>();
  fromSnap.docs.forEach((doc) => refsById.set(doc.id, doc.ref));
  toSnap.docs.forEach((doc) => refsById.set(doc.id, doc.ref));

  if (refsById.size > 0) {
    await deleteRefsInBatches([...refsById.values()]);
  }
}

async function processSharedGroup(
  groupRef: FirebaseFirestore.DocumentReference,
  group: GroupDoc,
  uid: string,
  preRemovalMemberIds: string[],
  remainingMembers: string[]
): Promise<void> {
  // Step B1 — Load active subunits containing uid
  const subunitsSnap = await groupRef
    .collection("subunits")
    .where("memberIds", "array-contains", uid)
    .get();
  const affectedSubunitsMap = new Map<string, SubunitDoc>();
  for (const docSnap of subunitsSnap.docs) {
    const subunit = docSnap.data() as SubunitDoc;
    if (subunit.isDeleted !== true) {
      affectedSubunitsMap.set(docSnap.id, subunit);
    }
  }

  // Step B2 — Snapshot GROUP-scoped & affected SUBUNIT-scoped contributions and withdrawals
  // BEFORE modifying memberIds / subunits so historical split math stays exact forever.
  await snapshotSharedGroupFinancialRecords(groupRef, preRemovalMemberIds, affectedSubunitsMap);

  // Step B3 — Update or tombstone affected subunits
  await updateAffectedSubunits(groupRef, uid, affectedSubunitsMap);

  // Step B4 — Update group doc + member subcollection atomically
  const successorId =
    group.createdBy === uid
      ? remainingMembers.find((id) => !isPendingUserId(id)) ?? remainingMembers[0]
      : undefined;

  const batch = db().batch();
  const groupUpdate: Record<string, unknown> = {
    memberIds: admin.firestore.FieldValue.arrayRemove(uid),
    deletedMemberIds: admin.firestore.FieldValue.arrayUnion(uid),
    lastUpdatedAt: admin.firestore.FieldValue.serverTimestamp(),
  };
  if (successorId) {
    groupUpdate.createdBy = successorId;
  }
  batch.update(groupRef, groupUpdate);
  batch.delete(groupRef.collection("members").doc(uid));
  if (successorId) {
    batch.set(groupRef.collection("members").doc(successorId), { role: "ADMIN" }, { merge: true });
  }
  await batch.commit();

  // Step B5 — Delete ephemeral nudges referencing uid
  await deleteUserNudges(groupRef, uid);
}

export const onUserDeleted = functionsV1
  .region("europe-west1")
  .runWith({ timeoutSeconds: 300, memory: "512MB" })
  .auth.user()
  .onDelete(async (user) => {
    const uid = user.uid;
    logger.info("onUserDeleted: Starting server-side cleanup", { uid });

    // 1. Purge user profile & device tokens FIRST to avoid PII leakage
    await deleteCollectionInBatches(db().collection("users").doc(uid).collection("devices"));
    await db().collection("users").doc(uid).delete();

    // 2. Purge Firebase Storage avatar (best-effort)
    await deleteStoragePrefixBestEffort(`avatars/${uid}/`);

    // 3. Discover all groups referencing uid
    const [groupsByMemberIds, memberGroupDocs] = await Promise.all([
      db().collection("groups").where("memberIds", "array-contains", uid).get(),
      db().collectionGroup("members").where("userId", "==", uid).get(),
    ]);

    const groupIds = new Set<string>();
    groupsByMemberIds.docs.forEach((doc) => groupIds.add(doc.id));
    memberGroupDocs.docs.forEach((doc) => {
      const parentGroupId = doc.ref.parent.parent?.id;
      if (parentGroupId) {
        groupIds.add(parentGroupId);
      }
    });

    // 4. Process each group
    for (const groupId of groupIds) {
      const groupRef = db().collection("groups").doc(groupId);
      const groupSnap = await groupRef.get();
      if (!groupSnap.exists) continue;

      const group = groupSnap.data() as GroupDoc;
      if (group.deletionRequested === true) continue;

      const preRemovalMemberIds = group.memberIds || [];
      const remainingMembers = preRemovalMemberIds.filter((id) => id !== uid);

      if (remainingMembers.length === 0) {
        await deleteStoragePrefixBestEffort(`groups/${groupId}/`);
        await groupRef.update({
          deletionRequested: true,
          deletedBy: uid,
          deletedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      } else {
        await processSharedGroup(groupRef, group, uid, preRemovalMemberIds, remainingMembers);
      }
    }

    logger.info("onUserDeleted: Cleanup completed", { uid, processedGroupCount: groupIds.size });
  });

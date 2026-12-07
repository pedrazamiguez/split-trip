/**
 * Lifecycle management for unregistered pending user placeholders (`users/pending_*`).
 */

import * as admin from "firebase-admin";
import { logger } from "firebase-functions/v2";
import { UserDoc } from "../types";

const db = () => admin.firestore();

export const PENDING_USER_ID_PREFIX = "pending_";
export const ORPHAN_GRACE_PERIOD_MS = 24 * 60 * 60 * 1000;
export const PENDING_USER_SWEEP_PAGE_SIZE = 200;

export interface OrphanSweepResult {
  scanned: number;
  skippedGracePeriod: number;
  skippedActive: number;
  deleted: number;
  errors: number;
}

export function isPendingUserId(userId: string): boolean {
  return userId.startsWith(PENDING_USER_ID_PREFIX);
}

/**
 * Resolves supported timestamp representations (Firestore Timestamp, Date,
 * epoch milliseconds, or ISO string) into epoch milliseconds.
 */
export function resolveTimestampMillis(value: unknown): number | null {
  if (value instanceof Date) {
    return Number.isFinite(value.getTime()) ? value.getTime() : null;
  }
  if (
    value !== null &&
    typeof value === "object" &&
    "toDate" in value &&
    typeof (value as { toDate?: unknown }).toDate === "function"
  ) {
    const resolved = (value as { toDate: () => Date }).toDate();
    return resolved instanceof Date && Number.isFinite(resolved.getTime())
      ? resolved.getTime()
      : null;
  }
  if (typeof value === "number") {
    return Number.isFinite(value) ? value : null;
  }
  if (typeof value === "string") {
    const parsed = Date.parse(value);
    return Number.isFinite(parsed) ? parsed : null;
  }
  return null;
}

/**
 * Returns `true` when [createdAt] resolves to a valid timestamp younger than
 * [gracePeriodMs] relative to [now] (including future/clock-skew timestamps).
 */
export function isWithinGracePeriod(
  createdAt: unknown,
  now: Date,
  gracePeriodMs: number = ORPHAN_GRACE_PERIOD_MS
): boolean {
  const createdAtMs = resolveTimestampMillis(createdAt);
  if (createdAtMs === null) {
    return false;
  }
  return now.getTime() - createdAtMs < gracePeriodMs;
}

/**
 * Returns `true` if any group document references [memberId] in `memberIds`.
 */
export async function isPendingUserReferencedByAnyGroup(memberId: string): Promise<boolean> {
  const remainingGroups = await db()
    .collection("groups")
    .where("memberIds", "array-contains", memberId)
    .limit(1)
    .get();

  return !remainingGroups.empty;
}

/**
 * Deletes `users/{memberId}` if `memberId` is a pending placeholder (`pending_*`)
 * and no remaining group references it in `memberIds`.
 *
 * Best-effort: logs and swallows errors so reactive trigger cleanup never fails the caller.
 */
export async function deletePendingUserIfOrphaned(memberId: string): Promise<boolean> {
  if (!isPendingUserId(memberId)) {
    return false;
  }

  try {
    const isReferenced = await isPendingUserReferencedByAnyGroup(memberId);
    if (isReferenced) {
      return false;
    }

    await db().collection("users").doc(memberId).delete();
    logger.info("Deleted orphaned pending user document", { memberId });
    return true;
  } catch (err) {
    logger.error("Failed to clean up orphaned pending user document", { memberId, err });
    return false;
  }
}

/**
 * Paginates `users` where `isPending == true` and deletes unreferenced `pending_*`
 * placeholders older than [gracePeriodMs].
 */
export async function sweepOrphanedPendingUsers(
  now: Date = new Date(),
  gracePeriodMs: number = ORPHAN_GRACE_PERIOD_MS
): Promise<OrphanSweepResult> {
  const result: OrphanSweepResult = {
    scanned: 0,
    skippedGracePeriod: 0,
    skippedActive: 0,
    deleted: 0,
    errors: 0,
  };

  let lastDoc: FirebaseFirestore.QueryDocumentSnapshot | undefined;
  let hasMore = true;

  while (hasMore) {
    let query = db()
      .collection("users")
      .where("isPending", "==", true)
      .limit(PENDING_USER_SWEEP_PAGE_SIZE);

    if (lastDoc) {
      query = query.startAfter(lastDoc);
    }

    const snapshot = await query.get();
    if (snapshot.empty) {
      break;
    }

    for (const doc of snapshot.docs) {
      result.scanned += 1;

      if (!isPendingUserId(doc.id)) {
        logger.warn("Skipping non-pending user document matched by isPending sweep", {
          userId: doc.id,
        });
        result.skippedActive += 1;
        continue;
      }

      const data = doc.data() as Partial<UserDoc>;
      const effectiveCreatedAt = data.createdAt ?? data.lastUpdatedAt ?? doc.createTime;
      if (isWithinGracePeriod(effectiveCreatedAt, now, gracePeriodMs)) {
        result.skippedGracePeriod += 1;
        continue;
      }

      try {
        const isReferenced = await isPendingUserReferencedByAnyGroup(doc.id);
        if (isReferenced) {
          result.skippedActive += 1;
        } else {
          await doc.ref.delete();
          logger.info("Deleted orphaned pending user document during sweep", { userId: doc.id });
          result.deleted += 1;
        }
      } catch (err) {
        logger.error("Failed to process pending user document during orphan sweep", {
          userId: doc.id,
          err,
        });
        result.errors += 1;
      }
    }

    lastDoc = snapshot.docs[snapshot.docs.length - 1];
    hasMore = snapshot.size >= PENDING_USER_SWEEP_PAGE_SIZE;
  }

  logger.info("Completed orphaned pending user sweep", result);
  return result;
}

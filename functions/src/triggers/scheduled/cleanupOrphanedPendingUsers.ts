import "../../config";
import * as functions from "firebase-functions/v2";
import {
  OrphanSweepResult,
  sweepOrphanedPendingUsers,
} from "../../services/pendingUser.service";

export async function processOrphanedPendingUsersCleanup(
  now: Date = new Date()
): Promise<OrphanSweepResult> {
  return sweepOrphanedPendingUsers(now);
}

export const cleanupOrphanedPendingUsers = functions.scheduler.onSchedule(
  {
    schedule: "0 3 * * 0",
    timeZone: "UTC",
    retryCount: 1,
    timeoutSeconds: 300,
    memory: "256MiB",
  },
  async () => {
    await processOrphanedPendingUsersCleanup(new Date());
  }
);

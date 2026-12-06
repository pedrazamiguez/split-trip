/**
 * Unit tests for pendingUser.service.ts
 */

jest.mock("firebase-admin", () => {
  const firestoreMock = {
    collection: jest.fn(),
  };

  return {
    firestore: jest.fn(() => firestoreMock),
    initializeApp: jest.fn(),
  };
});

import * as admin from "firebase-admin";
import {
  PENDING_USER_SWEEP_PAGE_SIZE,
  ORPHAN_GRACE_PERIOD_MS,
  isPendingUserId,
  isWithinGracePeriod,
  deletePendingUserIfOrphaned,
  sweepOrphanedPendingUsers,
} from "../services/pendingUser.service";

describe("pendingUser.service", () => {
  let firestoreMock: ReturnType<typeof admin.firestore>;

  beforeEach(() => {
    jest.clearAllMocks();
    firestoreMock = admin.firestore();
  });

  describe("isPendingUserId", () => {
    it("returns true for pending_ prefix and false otherwise", () => {
      expect(isPendingUserId("pending_abc123")).toBe(true);
      expect(isPendingUserId("firebase-uid-123")).toBe(false);
      expect(isPendingUserId("pending")).toBe(false);
      expect(isPendingUserId("")).toBe(false);
    });
  });

  describe("deletePendingUserIfOrphaned", () => {
    it("skips query and returns false for non-pending user IDs", async () => {
      const result = await deletePendingUserIfOrphaned("user-123");

      expect(result).toBe(false);
      expect(firestoreMock.collection).not.toHaveBeenCalled();
    });

    it("returns false and does not delete users/{memberId} when another group still references it", async () => {
      const limitGetMock = jest.fn().mockResolvedValue({ empty: false });
      const limitMock = jest.fn().mockReturnValue({ get: limitGetMock });
      const whereMock = jest.fn().mockReturnValue({ limit: limitMock });
      const deleteMock = jest.fn();

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "groups") {
          return { where: whereMock };
        }
        if (name === "users") {
          return { doc: jest.fn().mockReturnValue({ delete: deleteMock }) };
        }
        return {};
      });

      const result = await deletePendingUserIfOrphaned("pending_abc");

      expect(result).toBe(false);
      expect(whereMock).toHaveBeenCalledWith("memberIds", "array-contains", "pending_abc");
      expect(limitMock).toHaveBeenCalledWith(1);
      expect(deleteMock).not.toHaveBeenCalled();
    });

    it("deletes users/{memberId} and returns true when no remaining groups reference pending_abc", async () => {
      const limitGetMock = jest.fn().mockResolvedValue({ empty: true });
      const limitMock = jest.fn().mockReturnValue({ get: limitGetMock });
      const whereMock = jest.fn().mockReturnValue({ limit: limitMock });
      const deleteMock = jest.fn().mockResolvedValue(undefined);
      const userDocMock = jest.fn().mockReturnValue({ delete: deleteMock });

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "groups") {
          return { where: whereMock };
        }
        if (name === "users") {
          return { doc: userDocMock };
        }
        return {};
      });

      const result = await deletePendingUserIfOrphaned("pending_abc");

      expect(result).toBe(true);
      expect(whereMock).toHaveBeenCalledWith("memberIds", "array-contains", "pending_abc");
      expect(limitMock).toHaveBeenCalledWith(1);
      expect(userDocMock).toHaveBeenCalledWith("pending_abc");
      expect(deleteMock).toHaveBeenCalledTimes(1);
    });

    it("catches Firestore errors, logs, and returns false without throwing", async () => {
      const limitGetMock = jest.fn().mockRejectedValue(new Error("Firestore error"));
      const limitMock = jest.fn().mockReturnValue({ get: limitGetMock });
      const whereMock = jest.fn().mockReturnValue({ limit: limitMock });

      (firestoreMock.collection as jest.Mock).mockReturnValue({ where: whereMock });

      const result = await deletePendingUserIfOrphaned("pending_abc");

      expect(result).toBe(false);
    });
  });

  describe("isWithinGracePeriod", () => {
    const now = new Date("2026-12-06T12:00:00Z");

    it("returns true for a Firestore Timestamp created 1 hour ago (< 24h)", () => {
      const oneHourAgo = new Date(now.getTime() - 60 * 60 * 1000);
      expect(isWithinGracePeriod({ toDate: () => oneHourAgo }, now)).toBe(true);
    });

    it("returns false for a Firestore Timestamp created exactly 24 hours ago or 25 hours ago (>= 24h)", () => {
      const exactly24hAgo = new Date(now.getTime() - ORPHAN_GRACE_PERIOD_MS);
      const twentyFiveHoursAgo = new Date(now.getTime() - 25 * 60 * 60 * 1000);

      expect(isWithinGracePeriod({ toDate: () => exactly24hAgo }, now)).toBe(false);
      expect(isWithinGracePeriod({ toDate: () => twentyFiveHoursAgo }, now)).toBe(false);
    });

    it("returns true for future or clock-skew timestamps", () => {
      const fiveMinutesInFuture = new Date(now.getTime() + 5 * 60 * 1000);
      expect(isWithinGracePeriod({ toDate: () => fiveMinutesInFuture }, now)).toBe(true);
    });

    it("returns false when timestamp is undefined or null", () => {
      expect(isWithinGracePeriod(undefined, now)).toBe(false);
      expect(isWithinGracePeriod(null, now)).toBe(false);
    });
  });

  describe("sweepOrphanedPendingUsers", () => {
    const now = new Date("2026-12-06T12:00:00Z");
    const oldTs = { toDate: () => new Date(now.getTime() - 48 * 60 * 60 * 1000) };
    const recentTs = { toDate: () => new Date(now.getTime() - 2 * 60 * 60 * 1000) };

    function makePendingDoc(
      id: string,
      data: Record<string, unknown>,
      options?: { createTime?: unknown; deleteImpl?: jest.Mock }
    ) {
      const deleteMock = options?.deleteImpl ?? jest.fn().mockResolvedValue(undefined);
      return {
        id,
        createTime: options?.createTime,
        data: () => data,
        ref: { delete: deleteMock },
        deleteMock,
      };
    }

    it("deletes confirmed orphaned pending user older than 24h with 0 referencing groups", async () => {
      const orphanDoc = makePendingDoc("pending_orphan", { isPending: true, createdAt: oldTs });
      const usersQueryGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 1,
        docs: [orphanDoc],
      });
      const groupsQueryGetMock = jest.fn().mockResolvedValue({ empty: true });

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: usersQueryGetMock,
              }),
            }),
          };
        }
        if (name === "groups") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: groupsQueryGetMock,
              }),
            }),
          };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(result).toEqual({
        scanned: 1,
        skippedGracePeriod: 0,
        skippedActive: 0,
        deleted: 1,
        errors: 0,
      });
      expect(orphanDoc.deleteMock).toHaveBeenCalledTimes(1);
    });

    it("skips newly created (< 24h) pending user even if it has 0 groups", async () => {
      const recentDoc = makePendingDoc("pending_recent", { isPending: true, createdAt: recentTs });
      const usersQueryGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 1,
        docs: [recentDoc],
      });
      const groupsWhereMock = jest.fn();

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: usersQueryGetMock,
              }),
            }),
          };
        }
        if (name === "groups") {
          return { where: groupsWhereMock };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(result).toEqual({
        scanned: 1,
        skippedGracePeriod: 1,
        skippedActive: 0,
        deleted: 0,
        errors: 0,
      });
      expect(groupsWhereMock).not.toHaveBeenCalled();
      expect(recentDoc.deleteMock).not.toHaveBeenCalled();
    });

    it("skips active pending user older than 24h that is still referenced by >= 1 group", async () => {
      const activeDoc = makePendingDoc("pending_active", { isPending: true, createdAt: oldTs });
      const usersQueryGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 1,
        docs: [activeDoc],
      });
      const groupsQueryGetMock = jest.fn().mockResolvedValue({ empty: false });

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: usersQueryGetMock,
              }),
            }),
          };
        }
        if (name === "groups") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: groupsQueryGetMock,
              }),
            }),
          };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(result).toEqual({
        scanned: 1,
        skippedGracePeriod: 0,
        skippedActive: 1,
        deleted: 0,
        errors: 0,
      });
      expect(activeDoc.deleteMock).not.toHaveBeenCalled();
    });

    it("skips document whose ID does not start with pending_ even if isPending === true", async () => {
      const malformedDoc = makePendingDoc("firebase-uid-123", { isPending: true, createdAt: oldTs });
      const usersQueryGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 1,
        docs: [malformedDoc],
      });
      const groupsWhereMock = jest.fn();

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: usersQueryGetMock,
              }),
            }),
          };
        }
        if (name === "groups") {
          return { where: groupsWhereMock };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(result).toEqual({
        scanned: 1,
        skippedGracePeriod: 0,
        skippedActive: 1,
        deleted: 0,
        errors: 0,
      });
      expect(groupsWhereMock).not.toHaveBeenCalled();
      expect(malformedDoc.deleteMock).not.toHaveBeenCalled();
    });

    it("falls back to doc.createTime when createdAt is missing and respects 24h grace period", async () => {
      const recentFallbackDoc = makePendingDoc(
        "pending_fallback",
        { isPending: true },
        { createTime: recentTs }
      );
      const usersQueryGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 1,
        docs: [recentFallbackDoc],
      });

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: usersQueryGetMock,
              }),
            }),
          };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(result).toEqual({
        scanned: 1,
        skippedGracePeriod: 1,
        skippedActive: 0,
        deleted: 0,
        errors: 0,
      });
      expect(recentFallbackDoc.deleteMock).not.toHaveBeenCalled();
    });

    it("paginates across multiple batches using startAfter(lastDoc) when page size is full", async () => {
      const firstPageDocs = Array.from({ length: PENDING_USER_SWEEP_PAGE_SIZE }, (_, idx) =>
        makePendingDoc(`pending_p1_${idx}`, { isPending: true, createdAt: oldTs })
      );
      const secondPageDoc = makePendingDoc("pending_p2_0", { isPending: true, createdAt: oldTs });

      const firstPageGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: PENDING_USER_SWEEP_PAGE_SIZE,
        docs: firstPageDocs,
      });
      const secondPageGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 1,
        docs: [secondPageDoc],
      });
      const startAfterMock = jest.fn().mockReturnValue({ get: secondPageGetMock });
      const limitMock = jest.fn().mockReturnValue({
        get: firstPageGetMock,
        startAfter: startAfterMock,
      });
      const groupsQueryGetMock = jest.fn().mockResolvedValue({ empty: true });

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: limitMock,
            }),
          };
        }
        if (name === "groups") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: groupsQueryGetMock,
              }),
            }),
          };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(startAfterMock).toHaveBeenCalledWith(firstPageDocs[PENDING_USER_SWEEP_PAGE_SIZE - 1]);
      expect(result.scanned).toBe(PENDING_USER_SWEEP_PAGE_SIZE + 1);
      expect(result.deleted).toBe(PENDING_USER_SWEEP_PAGE_SIZE + 1);
      expect(result.errors).toBe(0);
    });

    it("isolates per-document Firestore errors and continues sweeping remaining orphaned docs", async () => {
      const failingDoc = makePendingDoc("pending_fail", { isPending: true, createdAt: oldTs });
      const okDoc = makePendingDoc("pending_ok", { isPending: true, createdAt: oldTs });

      const usersQueryGetMock = jest.fn().mockResolvedValue({
        empty: false,
        size: 2,
        docs: [failingDoc, okDoc],
      });
      const groupsGetMock = jest
        .fn()
        .mockRejectedValueOnce(new Error("Transient error"))
        .mockResolvedValueOnce({ empty: true });

      (firestoreMock.collection as jest.Mock).mockImplementation((name: string) => {
        if (name === "users") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: usersQueryGetMock,
              }),
            }),
          };
        }
        if (name === "groups") {
          return {
            where: jest.fn().mockReturnValue({
              limit: jest.fn().mockReturnValue({
                get: groupsGetMock,
              }),
            }),
          };
        }
        return {};
      });

      const result = await sweepOrphanedPendingUsers(now);

      expect(result).toEqual({
        scanned: 2,
        skippedGracePeriod: 0,
        skippedActive: 0,
        deleted: 1,
        errors: 1,
      });
      expect(failingDoc.deleteMock).not.toHaveBeenCalled();
      expect(okDoc.deleteMock).toHaveBeenCalledTimes(1);
    });
  });
});

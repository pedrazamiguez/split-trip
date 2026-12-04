/**
 * Unit tests for firestore.service.ts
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
  getGroupData,
  getActorDisplayName,
  isPendingUserId,
  deletePendingUserIfOrphaned,
} from "../services/firestore.service";

describe("firestore.service", () => {
  let firestoreMock: ReturnType<typeof admin.firestore>;

  beforeEach(() => {
    jest.clearAllMocks();
    firestoreMock = admin.firestore();
  });

  describe("getGroupData", () => {
    it("returns group data when document exists", async () => {
      const groupData = { groupId: "g1", name: "Trip", currency: "EUR", memberIds: ["u1"] };

      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockResolvedValue({
            exists: true,
            data: () => groupData,
          }),
        }),
      });

      const result = await getGroupData("g1");
      expect(result).toEqual(groupData);
    });

    it("returns null when group document does not exist", async () => {
      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockResolvedValue({
            exists: false,
          }),
        }),
      });

      const result = await getGroupData("missing");
      expect(result).toBeNull();
    });
  });

  describe("getActorDisplayName", () => {
    it("returns displayName when available", async () => {
      const userData = {
        userId: "u1",
        username: "johndoe",
        email: "john@test.com",
        displayName: "John Doe",
      };

      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockResolvedValue({
            exists: true,
            data: () => userData,
          }),
        }),
      });

      const result = await getActorDisplayName("u1");
      expect(result).toBe("John Doe");
    });

    it("falls back to username when displayName is null", async () => {
      const userData = {
        userId: "u1",
        username: "johndoe",
        email: "john@test.com",
        displayName: null,
      };

      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockResolvedValue({
            exists: true,
            data: () => userData,
          }),
        }),
      });

      const result = await getActorDisplayName("u1");
      expect(result).toBe("johndoe");
    });

    it("falls back to email when username is also empty", async () => {
      const userData = {
        userId: "u1",
        username: "",
        email: "john@test.com",
        displayName: null,
      };

      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockResolvedValue({
            exists: true,
            data: () => userData,
          }),
        }),
      });

      const result = await getActorDisplayName("u1");
      expect(result).toBe("john@test.com");
    });

    it("returns 'Someone' when user document does not exist", async () => {
      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockResolvedValue({
            exists: false,
          }),
        }),
      });

      const result = await getActorDisplayName("missing");
      expect(result).toBe("Someone");
    });

    it("returns 'Someone' when Firestore throws", async () => {
      (firestoreMock.collection as jest.Mock).mockReturnValue({
        doc: jest.fn().mockReturnValue({
          get: jest.fn().mockRejectedValue(new Error("Network error")),
        }),
      });

      const result = await getActorDisplayName("u1");
      expect(result).toBe("Someone");
    });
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
});

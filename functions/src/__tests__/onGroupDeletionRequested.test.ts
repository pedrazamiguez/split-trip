/**
 * Unit tests for onGroupDeletionRequested trigger
 */

const groupDeleteMock = jest.fn();
const groupGetMock = jest.fn();
const groupUpdateMock = jest.fn();
const batchDeleteMock = jest.fn();
const batchCommitMock = jest.fn();
const subcollectionGetMock = jest.fn();

jest.mock("firebase-admin", () => {
  const firestoreMock = {
    collection: jest.fn((path: string) => {
      if (path === "groups") {
        return {
          doc: jest.fn(() => ({
            get: groupGetMock,
            update: groupUpdateMock,
            delete: groupDeleteMock,
          })),
        };
      }
      return {
        limit: jest.fn(() => ({
          get: subcollectionGetMock,
        })),
      };
    }),
    batch: jest.fn(() => ({
      delete: batchDeleteMock,
      commit: batchCommitMock,
    })),
  };

  return {
    firestore: jest.fn(() => firestoreMock),
    initializeApp: jest.fn(),
  };
});

jest.mock("../services/firestore.service", () => ({
  getActorDisplayName: jest.fn(),
}));

jest.mock("../services/pendingUser.service", () => ({
  isPendingUserId: jest.fn((userId: string) => userId.startsWith("pending_")),
  deletePendingUserIfOrphaned: jest.fn(),
}));

jest.mock("../services/token.service", () => ({
  getRecipientTokens: jest.fn(),
}));

jest.mock("../services/notification.service", () => ({
  sendDataMessage: jest.fn(),
}));

import { onGroupDeletionRequested } from "../triggers/onGroupDeletionRequested";
import { getActorDisplayName } from "../services/firestore.service";
import { deletePendingUserIfOrphaned } from "../services/pendingUser.service";
import { getRecipientTokens } from "../services/token.service";
import { sendDataMessage } from "../services/notification.service";

describe("onGroupDeletionRequested trigger", () => {
  const getActorDisplayNameMock = getActorDisplayName as jest.Mock;
  const deletePendingUserIfOrphanedMock = deletePendingUserIfOrphaned as jest.Mock;
  const getRecipientTokensMock = getRecipientTokens as jest.Mock;
  const sendDataMessageMock = sendDataMessage as jest.Mock;

  beforeEach(() => {
    jest.clearAllMocks();
    subcollectionGetMock.mockResolvedValue({ empty: true, docs: [], size: 0 });
    groupGetMock.mockResolvedValue({ exists: true, data: () => ({ deletionNotified: false }) });
    groupUpdateMock.mockResolvedValue(undefined);
    groupDeleteMock.mockResolvedValue(undefined);
    batchCommitMock.mockResolvedValue(undefined);
    getActorDisplayNameMock.mockResolvedValue("Alice");
    getRecipientTokensMock.mockResolvedValue([]);
    deletePendingUserIfOrphanedMock.mockResolvedValue(true);
  });

  const invokeTrigger = (
    beforeData: Record<string, unknown>,
    afterData: Record<string, unknown>,
    groupId = "group1"
  ) =>
    (onGroupDeletionRequested as unknown as { run: (event: unknown) => Promise<void> }).run({
      data: {
        before: { data: () => beforeData },
        after: { data: () => afterData },
      },
      params: { groupId },
    });

  it("ignores updates where deletionRequested did not transition from falsy to true", async () => {
    await invokeTrigger(
      { deletionRequested: false, memberIds: ["user1", "pending_a"] },
      { deletionRequested: false, memberIds: ["user1", "pending_a"] }
    );

    expect(groupDeleteMock).not.toHaveBeenCalled();
    expect(deletePendingUserIfOrphanedMock).not.toHaveBeenCalled();

    await invokeTrigger(
      { deletionRequested: true, memberIds: ["user1", "pending_a"] },
      { deletionRequested: true, memberIds: ["user1", "pending_a"] }
    );

    expect(groupDeleteMock).not.toHaveBeenCalled();
    expect(deletePendingUserIfOrphanedMock).not.toHaveBeenCalled();
  });

  it("deletes subcollections, deletes the group document, and invokes deletePendingUserIfOrphaned after group document deletion for each unique pending_* member", async () => {
    const callOrder: string[] = [];
    groupDeleteMock.mockImplementation(async () => {
      callOrder.push("groupDelete");
    });
    deletePendingUserIfOrphanedMock.mockImplementation(async (memberId: string) => {
      callOrder.push(`cleanup:${memberId}`);
      return true;
    });
    subcollectionGetMock.mockResolvedValueOnce({
      empty: false,
      docs: [{ ref: "member-ref-1" }],
      size: 1,
    });
    getRecipientTokensMock.mockResolvedValue(["token-1"]);

    await invokeTrigger(
      { deletionRequested: false, name: "Trip", memberIds: ["user1", "pending_a", "pending_b", "pending_a"] },
      { deletionRequested: true, deletedBy: "user1", name: "Trip", memberIds: ["user1", "pending_a", "pending_b", "pending_a"] }
    );

    expect(batchDeleteMock).toHaveBeenCalledWith("member-ref-1");
    expect(batchCommitMock).toHaveBeenCalled();
    expect(sendDataMessageMock).toHaveBeenCalledTimes(1);
    expect(groupDeleteMock).toHaveBeenCalledTimes(1);
    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledTimes(2);
    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledWith("pending_a");
    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledWith("pending_b");
    expect(deletePendingUserIfOrphanedMock).not.toHaveBeenCalledWith("user1");
    expect(callOrder[0]).toBe("groupDelete");
    expect(callOrder.slice(1)).toEqual(["cleanup:pending_a", "cleanup:pending_b"]);
  });

  it("does not call deletePendingUserIfOrphaned when memberIds contains no pending_* IDs", async () => {
    await invokeTrigger(
      { deletionRequested: false, name: "Trip", memberIds: ["user1", "user2"] },
      { deletionRequested: true, deletedBy: "user1", name: "Trip", memberIds: ["user1", "user2"] }
    );

    expect(groupDeleteMock).toHaveBeenCalledTimes(1);
    expect(deletePendingUserIfOrphanedMock).not.toHaveBeenCalled();
  });
});

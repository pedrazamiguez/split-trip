/**
 * Unit tests for onMemberRemoved trigger
 */

jest.mock("firebase-admin", () => ({
  initializeApp: jest.fn(),
}));

jest.mock("../services/firestore.service", () => ({
  getGroupData: jest.fn(),
  getActorDisplayName: jest.fn(),
}));

jest.mock("../services/pendingUser.service", () => ({
  deletePendingUserIfOrphaned: jest.fn(),
}));

jest.mock("../services/token.service", () => ({
  getRecipientTokens: jest.fn(),
}));

jest.mock("../services/notification.service", () => ({
  sendDataMessage: jest.fn(),
}));

import { onMemberRemoved } from "../triggers/onMemberRemoved";
import {
  getGroupData,
  getActorDisplayName,
} from "../services/firestore.service";
import { deletePendingUserIfOrphaned } from "../services/pendingUser.service";
import { getRecipientTokens } from "../services/token.service";
import { sendDataMessage } from "../services/notification.service";
import { NotificationType, NotificationChannelId } from "../types";

describe("onMemberRemoved trigger", () => {
  const getGroupDataMock = getGroupData as jest.Mock;
  const getActorDisplayNameMock = getActorDisplayName as jest.Mock;
  const deletePendingUserIfOrphanedMock = deletePendingUserIfOrphaned as jest.Mock;
  const getRecipientTokensMock = getRecipientTokens as jest.Mock;
  const sendDataMessageMock = sendDataMessage as jest.Mock;

  beforeEach(() => {
    jest.clearAllMocks();
    getActorDisplayNameMock.mockResolvedValue("Alice");
    deletePendingUserIfOrphanedMock.mockResolvedValue(true);
  });

  const invokeTrigger = (
    memberData: Record<string, unknown>,
    groupId = "group1",
    memberId = "pending_abc"
  ) =>
    (onMemberRemoved as unknown as { run: (event: unknown) => Promise<void> }).run({
      data: {
        data: () => memberData,
      },
      params: { groupId, memberId },
    });

  it("calls deletePendingUserIfOrphaned(removedUserId) for an individual member removal even when getRecipientTokens returns []", async () => {
    getGroupDataMock.mockResolvedValue({
      groupId: "group1",
      name: "Trip",
      currency: "EUR",
      memberIds: ["user1"],
    });
    getRecipientTokensMock.mockResolvedValue([]);

    await invokeTrigger({ userId: "pending_abc", removedBy: "user1" });

    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledTimes(1);
    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledWith("pending_abc");
    expect(sendDataMessageMock).not.toHaveBeenCalled();
  });

  it("calls deletePendingUserIfOrphaned(removedUserId) AND dispatches MEMBER_REMOVED notification when recipient tokens exist", async () => {
    getGroupDataMock.mockResolvedValue({
      groupId: "group1",
      name: "Trip",
      currency: "EUR",
      memberIds: ["user1", "user2"],
    });
    getActorDisplayNameMock.mockResolvedValueOnce("Alice").mockResolvedValueOnce("Pending Bob");
    getRecipientTokensMock.mockResolvedValue(["token-user2"]);

    await invokeTrigger({ userId: "pending_abc", removedBy: "user1" });

    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledTimes(1);
    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledWith("pending_abc");
    expect(sendDataMessageMock).toHaveBeenCalledTimes(1);
    expect(sendDataMessageMock).toHaveBeenCalledWith(
      ["token-user2"],
      expect.objectContaining({
        type: NotificationType.MEMBER_REMOVED,
        groupId: "group1",
        groupName: "Trip",
        actorName: "Alice",
        memberName: "Pending Bob",
      }),
      expect.objectContaining({
        title: "Trip",
        channelId: NotificationChannelId.MEMBERSHIP,
      })
    );
  });

  it("skips deletePendingUserIfOrphaned and notification when groupData.deletionRequested === true", async () => {
    getGroupDataMock.mockResolvedValue({
      groupId: "group1",
      name: "Trip",
      currency: "EUR",
      memberIds: ["user1", "pending_abc"],
      deletionRequested: true,
    });

    await invokeTrigger({ userId: "pending_abc" });

    expect(deletePendingUserIfOrphanedMock).not.toHaveBeenCalled();
    expect(getRecipientTokensMock).not.toHaveBeenCalled();
    expect(sendDataMessageMock).not.toHaveBeenCalled();
  });

  it("calls deletePendingUserIfOrphaned(removedUserId) and skips notification when groupData is null", async () => {
    getGroupDataMock.mockResolvedValue(null);

    await invokeTrigger({ userId: "pending_abc" });

    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledTimes(1);
    expect(deletePendingUserIfOrphanedMock).toHaveBeenCalledWith("pending_abc");
    expect(getRecipientTokensMock).not.toHaveBeenCalled();
    expect(sendDataMessageMock).not.toHaveBeenCalled();
  });

  it("suppresses notification when groupData.deletedMemberIds includes removedUserId", async () => {
    getGroupDataMock.mockResolvedValue({
      groupId: "group1",
      name: "Trip",
      currency: "EUR",
      memberIds: ["user2"],
      deletedMemberIds: ["user1"],
    });

    await invokeTrigger({ userId: "user1" }, "group1", "user1");

    expect(deletePendingUserIfOrphanedMock).not.toHaveBeenCalled();
    expect(getRecipientTokensMock).not.toHaveBeenCalled();
    expect(sendDataMessageMock).not.toHaveBeenCalled();
  });
});

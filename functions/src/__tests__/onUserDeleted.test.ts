/**
 * Unit tests for onUserDeleted trigger
 */

const mockBatchUpdate = jest.fn();
const mockBatchDelete = jest.fn();
const mockBatchSet = jest.fn();
const mockBatchCommit = jest.fn().mockResolvedValue(undefined);
const mockDeleteFiles = jest.fn().mockResolvedValue(undefined);

const mockArrayRemove = jest.fn((val: unknown) => ({ _op: "arrayRemove", val }));
const mockArrayUnion = jest.fn((val: unknown) => ({ _op: "arrayUnion", val }));
const mockServerTimestamp = jest.fn(() => "SERVER_TIMESTAMP");
const mockFromMillis = jest.fn((ms: number) => ({ _timestampMillis: ms }));

const mockCollection = jest.fn();
const mockCollectionGroup = jest.fn();

jest.mock("firebase-admin", () => ({
  initializeApp: jest.fn(),
  firestore: Object.assign(
    jest.fn(() => ({
      collection: mockCollection,
      collectionGroup: mockCollectionGroup,
      batch: jest.fn(() => ({
        update: mockBatchUpdate,
        delete: mockBatchDelete,
        set: mockBatchSet,
        commit: mockBatchCommit,
      })),
    })),
    {
      FieldValue: {
        arrayRemove: mockArrayRemove,
        arrayUnion: mockArrayUnion,
        serverTimestamp: mockServerTimestamp,
      },
      Timestamp: {
        fromMillis: mockFromMillis,
      },
    }
  ),
  storage: jest.fn(() => ({
    bucket: jest.fn(() => ({
      deleteFiles: mockDeleteFiles,
    })),
  })),
}));

jest.mock("../services/pendingUser.service", () => ({
  isPendingUserId: jest.fn((userId: string) => userId.startsWith("pending_")),
}));

import { onUserDeleted } from "../triggers/onUserDeleted";

type MockDoc = {
  id: string;
  data: Record<string, unknown>;
  ref?: Record<string, unknown>;
};

describe("onUserDeleted trigger", () => {
  const uid = "user-deleted";

  let devicesDocs: MockDoc[];
  let userDeleteMock: jest.Mock;
  let memberIdsGroupDocs: MockDoc[];
  let collectionGroupMemberDocs: MockDoc[];
  let groupsById: Record<
    string,
    {
      exists: boolean;
      data?: Record<string, unknown>;
      updateMock: jest.Mock;
      subunits: MockDoc[];
      contributions: MockDoc[];
      withdrawals: MockDoc[];
      nudgesFrom: MockDoc[];
      nudgesTo: MockDoc[];
      members: Record<string, Record<string, unknown>>;
    }
  >;

  beforeEach(() => {
    jest.clearAllMocks();
    devicesDocs = [];
    userDeleteMock = jest.fn().mockResolvedValue(undefined);
    memberIdsGroupDocs = [];
    collectionGroupMemberDocs = [];
    groupsById = {};
    mockDeleteFiles.mockResolvedValue(undefined);
    mockBatchCommit.mockResolvedValue(undefined);

    mockCollection.mockImplementation((name: string) => {
      if (name === "users") {
        return {
          doc: jest.fn(() => ({
            delete: userDeleteMock,
            collection: jest.fn((subName: string) => {
              if (subName === "devices") {
                return {
                  limit: jest.fn(() => ({
                    get: jest.fn().mockResolvedValue({
                      empty: devicesDocs.length === 0,
                      size: devicesDocs.length,
                      docs: devicesDocs.map((d) => ({ id: d.id, ref: d.ref ?? { path: `users/${uid}/devices/${d.id}` } })),
                    }),
                  })),
                };
              }
              return {};
            }),
          })),
        };
      }

      if (name === "groups") {
        return {
          where: jest.fn(() => ({
            get: jest.fn().mockResolvedValue({
              docs: memberIdsGroupDocs.map((d) => ({ id: d.id, data: () => d.data })),
            }),
          })),
          doc: jest.fn((groupId: string) => {
            const state = groupsById[groupId];
            const makeSubcollection = (docs: MockDoc[], prefix: string) => ({
              get: jest.fn().mockResolvedValue({
                docs: docs.map((d) => ({
                  id: d.id,
                  ref: d.ref ?? { path: `groups/${groupId}/${prefix}/${d.id}` },
                  data: () => d.data,
                })),
              }),
              where: jest.fn((field: string) => ({
                get: jest.fn().mockResolvedValue({
                  docs: (prefix === "nudges"
                    ? field === "fromUserId"
                      ? state?.nudgesFrom ?? []
                      : state?.nudgesTo ?? []
                    : docs
                  ).map((d) => ({
                    id: d.id,
                    ref: d.ref ?? { path: `groups/${groupId}/${prefix}/${d.id}` },
                    data: () => d.data,
                  })),
                }),
              })),
              doc: jest.fn((docId: string) => ({
                path: `groups/${groupId}/${prefix}/${docId}`,
              })),
            });

            return {
              id: groupId,
              get: jest.fn().mockResolvedValue({
                exists: state?.exists ?? false,
                data: () => state?.data,
              }),
              update: state?.updateMock ?? jest.fn().mockResolvedValue(undefined),
              collection: jest.fn((subName: string) => {
                if (subName === "subunits") return makeSubcollection(state?.subunits ?? [], "subunits");
                if (subName === "contributions") return makeSubcollection(state?.contributions ?? [], "contributions");
                if (subName === "cash_withdrawals") return makeSubcollection(state?.withdrawals ?? [], "cash_withdrawals");
                if (subName === "nudges") return makeSubcollection([], "nudges");
                if (subName === "members") {
                  return {
                    doc: jest.fn((memberId: string) => ({
                      path: `groups/${groupId}/members/${memberId}`,
                    })),
                  };
                }
                return makeSubcollection([], subName);
              }),
            };
          }),
        };
      }

      return {};
    });

    mockCollectionGroup.mockImplementation((name: string) => {
      if (name === "members") {
        return {
          where: jest.fn(() => ({
            get: jest.fn().mockResolvedValue({
              docs: collectionGroupMemberDocs.map((d) => ({
                id: d.id,
                ref: d.ref,
                data: () => d.data,
              })),
            }),
          })),
        };
      }
      return {};
    });
  });

  const invokeTrigger = (userId = uid) =>
    (onUserDeleted as unknown as { run: (user: { uid: string }) => Promise<void> }).run({ uid: userId });

  it("purges users/{uid}/devices/*, users/{uid}, and avatars/{uid}/ Storage prefix", async () => {
    devicesDocs = [
      { id: "dev-1", data: {}, ref: { path: `users/${uid}/devices/dev-1` } },
      { id: "dev-2", data: {}, ref: { path: `users/${uid}/devices/dev-2` } },
    ];

    await invokeTrigger();

    expect(mockBatchDelete).toHaveBeenCalledTimes(2);
    expect(mockBatchDelete).toHaveBeenCalledWith({ path: `users/${uid}/devices/dev-1` });
    expect(mockBatchDelete).toHaveBeenCalledWith({ path: `users/${uid}/devices/dev-2` });
    expect(userDeleteMock).toHaveBeenCalledTimes(1);
    expect(mockDeleteFiles).toHaveBeenCalledWith({ prefix: `avatars/${uid}/` });
  });

  it("continues Firestore and group cleanup when Storage avatar deletion fails", async () => {
    const soloUpdate = jest.fn().mockResolvedValue(undefined);
    mockDeleteFiles.mockRejectedValueOnce(new Error("Bucket failure"));
    memberIdsGroupDocs = [{ id: "solo-group", data: {} }];
    groupsById["solo-group"] = {
      exists: true,
      data: { groupId: "solo-group", memberIds: [uid], deletionRequested: false },
      updateMock: soloUpdate,
      subunits: [],
      contributions: [],
      withdrawals: [],
      nudgesFrom: [],
      nudgesTo: [],
      members: {},
    };

    await invokeTrigger();

    expect(userDeleteMock).toHaveBeenCalledTimes(1);
    expect(soloUpdate).toHaveBeenCalledWith({
      deletionRequested: true,
      deletedBy: uid,
      deletedAt: "SERVER_TIMESTAMP",
    });
  });

  it("handles solo group by deleting groups/{groupId}/ cover prefix and flagging deletionRequested, skipping already-deleting groups", async () => {
    const soloUpdate = jest.fn().mockResolvedValue(undefined);
    const deletingUpdate = jest.fn().mockResolvedValue(undefined);
    memberIdsGroupDocs = [
      { id: "solo-group", data: {} },
      { id: "already-deleting", data: {} },
    ];
    groupsById["solo-group"] = {
      exists: true,
      data: { groupId: "solo-group", memberIds: [uid], deletionRequested: false },
      updateMock: soloUpdate,
      subunits: [],
      contributions: [],
      withdrawals: [],
      nudgesFrom: [],
      nudgesTo: [],
      members: {},
    };
    groupsById["already-deleting"] = {
      exists: true,
      data: { groupId: "already-deleting", memberIds: [uid], deletionRequested: true },
      updateMock: deletingUpdate,
      subunits: [],
      contributions: [],
      withdrawals: [],
      nudgesFrom: [],
      nudgesTo: [],
      members: {},
    };

    await invokeTrigger();

    expect(mockDeleteFiles).toHaveBeenCalledWith({ prefix: "groups/solo-group/" });
    expect(soloUpdate).toHaveBeenCalledWith({
      deletionRequested: true,
      deletedBy: uid,
      deletedAt: "SERVER_TIMESTAMP",
    });
    expect(deletingUpdate).not.toHaveBeenCalled();
  });

  it("snapshots GROUP and SUBUNIT contributions and withdrawals without overwriting existing snapshots, rescales or tombstones subunits, transfers createdBy to non-pending member, updates group, and deletes nudges", async () => {
    const preMembers = [uid, "pending_1", "user-2", "user-3"];
    memberIdsGroupDocs = [{ id: "shared-group", data: {} }];
    groupsById["shared-group"] = {
      exists: true,
      data: {
        groupId: "shared-group",
        memberIds: preMembers,
        createdBy: uid,
        deletionRequested: false,
      },
      updateMock: jest.fn(),
      subunits: [
        {
          id: "sub-shared",
          ref: { path: "groups/shared-group/subunits/sub-shared" },
          data: {
            subunitId: "sub-shared",
            memberIds: [uid, "user-2", "user-3"],
            memberShares: { [uid]: "0.2", "user-2": "0.5", "user-3": "0.3" },
            isDeleted: false,
          },
        },
        {
          id: "sub-solo",
          ref: { path: "groups/shared-group/subunits/sub-solo" },
          data: {
            subunitId: "sub-solo",
            memberIds: [uid],
            memberShares: { [uid]: "1" },
            isDeleted: false,
          },
        },
      ],
      contributions: [
        {
          id: "c-group",
          ref: { path: "groups/shared-group/contributions/c-group" },
          data: { contributionId: "c-group", contributionScope: "GROUP", isDeleted: false },
        },
        {
          id: "c-existing-snap",
          ref: { path: "groups/shared-group/contributions/c-existing-snap" },
          data: {
            contributionId: "c-existing-snap",
            contributionScope: "GROUP",
            memberSharesSnapshot: { [uid]: "0.5", "user-2": "0.5" },
            isDeleted: false,
          },
        },
        {
          id: "c-user",
          ref: { path: "groups/shared-group/contributions/c-user" },
          data: { contributionId: "c-user", contributionScope: "USER", isDeleted: false },
        },
      ],
      withdrawals: [
        {
          id: "w-sub",
          ref: { path: "groups/shared-group/cash_withdrawals/w-sub" },
          data: {
            withdrawalId: "w-sub",
            withdrawalScope: "SUBUNIT",
            subunitId: "sub-shared",
            isDeleted: false,
          },
        },
      ],
      nudgesFrom: [
        { id: "nudge-1", ref: { path: "groups/shared-group/nudges/nudge-1" }, data: {} },
      ],
      nudgesTo: [
        { id: "nudge-1", ref: { path: "groups/shared-group/nudges/nudge-1" }, data: {} },
        { id: "nudge-2", ref: { path: "groups/shared-group/nudges/nudge-2" }, data: {} },
      ],
      members: {},
    };

    await invokeTrigger();

    expect(mockBatchUpdate).toHaveBeenCalledWith(
      { path: "groups/shared-group/contributions/c-group" },
      expect.objectContaining({
        memberSharesSnapshot: {
          pending_1: "1",
          "user-2": "1",
          "user-3": "1",
          [uid]: "1",
        },
      })
    );
    expect(mockBatchUpdate).not.toHaveBeenCalledWith(
      { path: "groups/shared-group/contributions/c-existing-snap" },
      expect.anything()
    );
    expect(mockBatchUpdate).not.toHaveBeenCalledWith(
      { path: "groups/shared-group/contributions/c-user" },
      expect.anything()
    );
    expect(mockBatchUpdate).toHaveBeenCalledWith(
      { path: "groups/shared-group/cash_withdrawals/w-sub" },
      expect.objectContaining({
        memberSharesSnapshot: { [uid]: "0.2", "user-2": "0.5", "user-3": "0.3" },
      })
    );

    expect(mockBatchUpdate).toHaveBeenCalledWith(
      { path: "groups/shared-group/subunits/sub-shared" },
      expect.objectContaining({
        memberIds: { _op: "arrayRemove", val: uid },
        memberShares: { "user-2": "0.625", "user-3": "0.375" },
      })
    );
    expect(mockBatchUpdate).toHaveBeenCalledWith(
      { path: "groups/shared-group/subunits/sub-solo" },
      expect.objectContaining({
        memberIds: [],
        memberShares: {},
        isDeleted: true,
      })
    );

    expect(mockBatchUpdate).toHaveBeenCalledWith(
      expect.objectContaining({ id: "shared-group" }),
      expect.objectContaining({
        memberIds: { _op: "arrayRemove", val: uid },
        deletedMemberIds: { _op: "arrayUnion", val: uid },
        createdBy: "user-2",
      })
    );
    expect(mockBatchDelete).toHaveBeenCalledWith({
      path: `groups/shared-group/members/${uid}`,
    });
    expect(mockBatchSet).toHaveBeenCalledWith(
      { path: "groups/shared-group/members/user-2" },
      { role: "ADMIN" },
      { merge: true }
    );

    expect(mockBatchDelete).toHaveBeenCalledWith({ path: "groups/shared-group/nudges/nudge-1" });
    expect(mockBatchDelete).toHaveBeenCalledWith({ path: "groups/shared-group/nudges/nudge-2" });
  });

  it("falls back to pending member as successor when all remaining members are pending, and deduplicates groups across memberIds and collectionGroup(members)", async () => {
    const groupUpdate = jest.fn().mockResolvedValue(undefined);
    memberIdsGroupDocs = [{ id: "shared-pending", data: {} }];
    collectionGroupMemberDocs = [
      {
        id: uid,
        data: { userId: uid },
        ref: {
          parent: {
            parent: { id: "shared-pending" },
          },
        },
      },
    ];
    groupsById["shared-pending"] = {
      exists: true,
      data: {
        groupId: "shared-pending",
        memberIds: [uid, "pending_1"],
        createdBy: uid,
        deletionRequested: false,
      },
      updateMock: groupUpdate,
      subunits: [],
      contributions: [],
      withdrawals: [],
      nudgesFrom: [],
      nudgesTo: [],
      members: {},
    };

    await invokeTrigger();

    expect(mockBatchSet).toHaveBeenCalledTimes(1);
    expect(mockBatchSet).toHaveBeenCalledWith(
      { path: "groups/shared-pending/members/pending_1" },
      { role: "ADMIN" },
      { merge: true }
    );
  });
});

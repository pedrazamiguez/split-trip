/**
 * Unit tests for cleanupOrphanedPendingUsers scheduled trigger
 */

jest.mock("firebase-admin", () => ({
  initializeApp: jest.fn(),
}));

jest.mock("../services/pendingUser.service", () => ({
  sweepOrphanedPendingUsers: jest.fn(),
}));

import {
  cleanupOrphanedPendingUsers,
  processOrphanedPendingUsersCleanup,
} from "../triggers/scheduled/cleanupOrphanedPendingUsers";
import { sweepOrphanedPendingUsers } from "../services/pendingUser.service";

describe("cleanupOrphanedPendingUsers trigger", () => {
  const sweepMock = sweepOrphanedPendingUsers as jest.Mock;

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it("processOrphanedPendingUsersCleanup delegates to sweepOrphanedPendingUsers with provided Date and returns result", async () => {
    const fixedNow = new Date("2026-12-06T03:00:00Z");
    const expectedResult = {
      scanned: 5,
      skippedGracePeriod: 2,
      skippedActive: 1,
      deleted: 2,
      errors: 0,
    };
    sweepMock.mockResolvedValue(expectedResult);

    const result = await processOrphanedPendingUsersCleanup(fixedNow);

    expect(sweepMock).toHaveBeenCalledTimes(1);
    expect(sweepMock).toHaveBeenCalledWith(fixedNow);
    expect(result).toEqual(expectedResult);
  });

  it("scheduled trigger handler invokes processOrphanedPendingUsersCleanup", async () => {
    sweepMock.mockResolvedValue({
      scanned: 0,
      skippedGracePeriod: 0,
      skippedActive: 0,
      deleted: 0,
      errors: 0,
    });

    await (
      cleanupOrphanedPendingUsers as unknown as { run: (event: unknown) => Promise<void> }
    ).run({});

    expect(sweepMock).toHaveBeenCalledTimes(1);
    expect(sweepMock.mock.calls[0][0]).toBeInstanceOf(Date);
  });
});

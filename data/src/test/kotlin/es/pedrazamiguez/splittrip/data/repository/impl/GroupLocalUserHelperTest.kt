package es.pedrazamiguez.splittrip.data.repository.impl

import es.pedrazamiguez.splittrip.domain.datasource.local.LocalUserDataSource
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GroupLocalUserHelperTest {

    private lateinit var localUserDataSource: LocalUserDataSource
    private lateinit var helper: GroupLocalUserHelper

    @BeforeEach
    fun setUp() {
        localUserDataSource = mockk(relaxed = true)
        helper = GroupLocalUserHelper(localUserDataSource)
    }

    @Test
    fun `savePendingUsersNonDestructively does nothing when pendingUsers list is empty or has no pending flags`() =
        runTest {
            val regularUser = User(userId = "user-1", email = "user1@example.com", isPending = false)

            helper.savePendingUsersNonDestructively(emptyList())
            helper.savePendingUsersNonDestructively(listOf(regularUser))

            coVerify(exactly = 0) { localUserDataSource.getUsersByIds(any()) }
            coVerify(exactly = 0) { localUserDataSource.saveUsers(any()) }
        }

    @Test
    fun `savePendingUsersNonDestructively saves new pending users directly when not cached locally`() =
        runTest {
            val incoming = User(
                userId = "pending_1",
                email = "bob@example.com",
                displayName = "Bob",
                createdAt = LocalDateTime.of(2026, 1, 1, 10, 0),
                isPending = true
            )
            coEvery { localUserDataSource.getUsersByIds(listOf("pending_1")) } returns emptyList()
            coEvery { localUserDataSource.saveUsers(any()) } just Runs

            helper.savePendingUsersNonDestructively(listOf(incoming))

            coVerify(exactly = 1) { localUserDataSource.saveUsers(listOf(incoming)) }
        }

    @Test
    fun `savePendingUsersNonDestructively preserves existing displayName and createdAt on re-invite`() =
        runTest {
            val oldTs = LocalDateTime.of(2025, 5, 10, 8, 30)
            val existing = User(
                userId = "pending_1",
                email = "bob@example.com",
                displayName = "Bob",
                createdAt = oldTs,
                isPending = false
            )
            val incoming = User(
                userId = "pending_1",
                email = "bob@example.com",
                displayName = null,
                createdAt = null,
                isPending = true
            )
            coEvery { localUserDataSource.getUsersByIds(listOf("pending_1")) } returns listOf(existing)
            coEvery { localUserDataSource.saveUsers(any()) } just Runs

            helper.savePendingUsersNonDestructively(listOf(incoming))

            coVerify(exactly = 1) {
                localUserDataSource.saveUsers(
                    listOf(
                        existing.copy(
                            email = "bob@example.com",
                            displayName = "Bob",
                            createdAt = oldTs,
                            isPending = true
                        )
                    )
                )
            }
        }

    @Test
    fun `savePendingUsersNonDestructively fills missing displayName and createdAt when null locally`() =
        runTest {
            val newTs = LocalDateTime.of(2026, 6, 1, 12, 0)
            val existing = User(
                userId = "pending_1",
                email = "bob@example.com",
                displayName = null,
                createdAt = null,
                isPending = true
            )
            val incoming = User(
                userId = "pending_1",
                email = "bob@example.com",
                displayName = "Bob",
                createdAt = newTs,
                isPending = true
            )
            coEvery { localUserDataSource.getUsersByIds(listOf("pending_1")) } returns listOf(existing)
            coEvery { localUserDataSource.saveUsers(any()) } just Runs

            helper.savePendingUsersNonDestructively(listOf(incoming))

            coVerify(exactly = 1) {
                localUserDataSource.saveUsers(
                    listOf(
                        existing.copy(
                            email = "bob@example.com",
                            displayName = "Bob",
                            createdAt = newTs,
                            isPending = true
                        )
                    )
                )
            }
        }

    @Test
    fun `savePendingUsersNonDestructively deduplicates duplicate pending userIds`() = runTest {
        val first = User(userId = "pending_1", email = "bob@example.com", displayName = "Bob", isPending = true)
        val duplicate = User(userId = "pending_1", email = "bob@example.com", displayName = "Other", isPending = true)
        coEvery { localUserDataSource.getUsersByIds(listOf("pending_1")) } returns emptyList()
        coEvery { localUserDataSource.saveUsers(any()) } just Runs

        helper.savePendingUsersNonDestructively(listOf(first, duplicate))

        coVerify(exactly = 1) { localUserDataSource.saveUsers(listOf(first)) }
    }

    @Test
    fun `anonymizeDeletedMembers saves zero-PII placeholders for distinct deletedMemberIds`() = runTest {
        val groups = listOf(
            Group(id = "g1", name = "G1", deletedMemberIds = listOf("del-1", "del-2")),
            Group(id = "g2", name = "G2", deletedMemberIds = listOf("del-2"))
        )
        coEvery { localUserDataSource.saveUsers(any()) } just Runs

        helper.anonymizeDeletedMembers(groups)

        coVerify(exactly = 1) {
            localUserDataSource.saveUsers(
                match { users ->
                    users.size == 2 &&
                        users.map { it.userId } == listOf("del-1", "del-2") &&
                        users.all { it.isDeleted && !it.isPending && it.email.isEmpty() }
                }
            )
        }
    }

    @Test
    fun `anonymizeDeletedMembers does nothing when groups have no deletedMemberIds`() = runTest {
        val groups = listOf(Group(id = "g1", name = "G1", deletedMemberIds = emptyList()))

        helper.anonymizeDeletedMembers(groups)

        coVerify(exactly = 0) { localUserDataSource.saveUsers(any()) }
    }
}

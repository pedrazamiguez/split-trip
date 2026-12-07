package es.pedrazamiguez.splittrip.domain.usecase.group

import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.usecase.group.impl.AddGroupMembersUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AddGroupMembersUseCaseImplTest {

    private lateinit var groupRepository: GroupRepository
    private lateinit var useCase: AddGroupMembersUseCase

    private val groupId = "group-123"
    private val registeredUser = User(userId = "user-1", email = "alice@example.com", isPending = false)
    private val pendingUser = User(userId = "pending-uid", email = "pending@example.com", isPending = true)

    @BeforeEach
    fun setUp() {
        groupRepository = mockk()
        useCase = AddGroupMembersUseCaseImpl(
            groupRepository = groupRepository
        )
        coEvery { groupRepository.addMembers(any(), any(), any()) } returns Unit
    }

    @Test
    fun `forwards pending users and all member ids to groupRepository addMembers`() = runTest {
        val result = useCase(groupId, listOf(registeredUser, pendingUser))

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            groupRepository.addMembers(groupId, listOf("user-1", "pending-uid"), listOf(pendingUser))
        }
    }

    @Test
    fun `passes empty pending users list when adding only registered users`() = runTest {
        val result = useCase(groupId, listOf(registeredUser))

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            groupRepository.addMembers(groupId, listOf("user-1"), emptyList())
        }
    }

    @Test
    fun `deduplicates pending users by userId`() = runTest {
        val result = useCase(groupId, listOf(pendingUser, pendingUser))

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            groupRepository.addMembers(
                groupId,
                listOf("pending-uid", "pending-uid"),
                listOf(pendingUser)
            )
        }
    }

    @Test
    fun `propagates failure when group repository fails`() = runTest {
        coEvery { groupRepository.addMembers(any(), any(), any()) } throws RuntimeException("Add members failed")

        val result = useCase(groupId, listOf(registeredUser))

        assertTrue(result.isFailure)
    }
}

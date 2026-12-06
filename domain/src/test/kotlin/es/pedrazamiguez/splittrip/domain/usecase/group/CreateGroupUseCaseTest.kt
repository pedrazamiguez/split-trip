package es.pedrazamiguez.splittrip.domain.usecase.group

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.repository.UserPreferenceRepository
import es.pedrazamiguez.splittrip.domain.usecase.group.impl.CreateGroupUseCaseImpl
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import java.time.YearMonth
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CreateGroupUseCaseTest {

    private lateinit var groupRepository: GroupRepository
    private lateinit var userPreferenceRepository: UserPreferenceRepository
    private lateinit var useCase: CreateGroupUseCase

    private val fixedMonth = YearMonth.of(2026, 11)
    private val testGroup = Group(id = "", name = "Trip to Japan", currency = "JPY")
    private val registeredUser = User(userId = "user-1", email = "alice@example.com", isPending = false)
    private val pendingUser = User(userId = "pending-uid", email = "pending@example.com", isPending = true)

    @BeforeEach
    fun setUp() {
        groupRepository = mockk()
        userPreferenceRepository = mockk()
        useCase = CreateGroupUseCaseImpl(
            groupRepository = groupRepository,
            userPreferenceRepository = userPreferenceRepository,
            yearMonthProvider = { fixedMonth }
        )
        coEvery { userPreferenceRepository.incrementMonthlyManualReceiptAttachmentCount(any()) } just Runs
    }

    @Nested
    inner class Invocation {

        @Test
        fun `returns Result success with group id on successful creation`() = runTest {
            // Given
            coEvery { groupRepository.createGroup(testGroup, emptyList()) } returns "generated-id-123"

            // When
            val result = useCase(testGroup, emptyList())

            // Then
            assertTrue(result.isSuccess)
            assertEquals("generated-id-123", result.getOrNull())
            coVerify(exactly = 1) { groupRepository.createGroup(testGroup, emptyList()) }
        }

        @Test
        fun `forwards only deduplicated pending members to groupRepository createGroup`() = runTest {
            // Given
            coEvery { groupRepository.createGroup(testGroup, listOf(pendingUser)) } returns "generated-id-123"

            // When
            val result = useCase(testGroup, listOf(registeredUser, pendingUser, pendingUser))

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { groupRepository.createGroup(testGroup, listOf(pendingUser)) }
        }

        @Test
        fun `wraps repository exception in Result failure`() = runTest {
            // Given
            coEvery { groupRepository.createGroup(testGroup, emptyList()) } throws RuntimeException("Network error")

            // When
            val result = useCase(testGroup, emptyList())

            // Then
            assertTrue(result.isFailure)
            assertEquals("Network error", result.exceptionOrNull()?.message)
        }

        @Test
        fun `delegates to repository with the provided group`() = runTest {
            // Given
            coEvery { groupRepository.createGroup(any(), any()) } returns "id-1"

            // When
            useCase(testGroup, emptyList())

            // Then
            coVerify(exactly = 1) { groupRepository.createGroup(testGroup, emptyList()) }
        }

        @Test
        fun `increments monthly media upload counter when group has cover image`() = runTest {
            val groupWithCover = testGroup.copy(mainImagePath = "/tmp/cover.jpg")
            coEvery { groupRepository.createGroup(groupWithCover, emptyList()) } returns "id-with-cover"

            val result = useCase(groupWithCover, emptyList())

            assertTrue(result.isSuccess)
            coVerify(exactly = 1) {
                userPreferenceRepository.incrementMonthlyManualReceiptAttachmentCount(fixedMonth)
            }
        }

        @Test
        fun `does not increment monthly media upload counter when group has null or blank cover`() = runTest {
            coEvery { groupRepository.createGroup(any(), any()) } returns "id-no-cover"

            useCase(testGroup.copy(mainImagePath = null), emptyList())
            useCase(testGroup.copy(mainImagePath = "   "), emptyList())

            coVerify(exactly = 0) {
                userPreferenceRepository.incrementMonthlyManualReceiptAttachmentCount(any())
            }
        }

        @Test
        fun `does not increment monthly media upload counter when createGroup fails`() = runTest {
            val groupWithCover = testGroup.copy(mainImagePath = "/tmp/cover.jpg")
            coEvery { groupRepository.createGroup(groupWithCover, emptyList()) } throws RuntimeException("DB error")

            val result = useCase(groupWithCover, emptyList())

            assertTrue(result.isFailure)
            coVerify(exactly = 0) {
                userPreferenceRepository.incrementMonthlyManualReceiptAttachmentCount(any())
            }
        }
    }
}

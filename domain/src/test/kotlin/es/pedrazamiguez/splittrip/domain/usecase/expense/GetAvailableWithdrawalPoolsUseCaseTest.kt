package es.pedrazamiguez.splittrip.domain.usecase.expense

import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import es.pedrazamiguez.splittrip.domain.model.WithdrawalPoolOption
import es.pedrazamiguez.splittrip.domain.repository.CashWithdrawalRepository
import es.pedrazamiguez.splittrip.domain.usecase.expense.impl.GetAvailableWithdrawalPoolsUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GetAvailableWithdrawalPoolsUseCaseTest {

    private lateinit var cashWithdrawalRepository: CashWithdrawalRepository
    private lateinit var useCase: GetAvailableWithdrawalPoolsUseCase

    private val groupId = "group-123"
    private val currency = "THB"
    private val userId = "user-456"
    private val subunitId = "subunit-789"

    private val sampleWithdrawal = CashWithdrawal(
        id = "w-1",
        groupId = groupId,
        amountWithdrawn = 100_000L,
        remainingAmount = 100_000L,
        currency = currency,
        deductedBaseAmount = 2700L,
        createdAt = LocalDateTime.of(2026, 1, 10, 12, 0)
    )

    @BeforeEach
    fun setUp() {
        cashWithdrawalRepository = mockk()
        // Default: all exact-scope queries return empty
        coEvery {
            cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(any(), any(), any(), any())
        } returns emptyList()
        useCase = GetAvailableWithdrawalPoolsUseCaseImpl(cashWithdrawalRepository)
    }

    // ── GROUP scope ───────────────────────────────────────────────────────────

    @Nested
    inner class GroupScope {

        @Test
        fun `returns single GROUP option when only GROUP pool has funds and no userId`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP)

            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result.first())
        }

        @Test
        fun `returns empty list when GROUP pool has no funds and no userId`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns emptyList()

            val result = useCase(groupId, currency, PayerType.GROUP)

            assertTrue(result.isEmpty())
        }

        @Test
        fun `GROUP scope without userId skips USER pool probe`() = runTest {
            useCase(groupId, currency, PayerType.GROUP)

            coVerify(exactly = 1) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            }
            coVerify(exactly = 0) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    any(),
                    any(),
                    PayerType.USER,
                    any()
                )
            }
        }

        @Test
        fun `returns both GROUP and USER options when both pools have funds`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId)

            assertEquals(2, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result[0])
            assertEquals(WithdrawalPoolOption(PayerType.USER, userId), result[1])
        }

        @Test
        fun `returns only USER option when GROUP pool is empty but USER pool has funds`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId)

            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.USER, userId), result.first())
        }

        @Test
        fun `returns only GROUP option when USER pool is empty for GROUP payerType`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId)

            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result.first())
        }

        @Test
        fun `returns empty list when both GROUP and USER pools are empty`() = runTest {
            val result = useCase(groupId, currency, PayerType.GROUP, userId)

            assertTrue(result.isEmpty())
        }

        @Test
        fun `GROUP pool is returned first, USER pool second`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId)

            assertEquals(PayerType.GROUP, result[0].scope)
            assertEquals(PayerType.USER, result[1].scope)
        }

        @Test
        fun `GROUP scope with userId queries both GROUP and USER pools`() = runTest {
            useCase(groupId, currency, PayerType.GROUP, userId)

            coVerify(exactly = 1) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            }
            coVerify(exactly = 1) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            }
            coVerify(exactly = 0) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    any(),
                    any(),
                    PayerType.SUBUNIT,
                    any()
                )
            }
        }

        @Test
        fun `GROUP scope probes each provided subunit pool`() = runTest {
            val subunitId2 = "subunit-456"
            useCase(groupId, currency, PayerType.GROUP, userId, subunitIds = listOf(subunitId, subunitId2))

            coVerify(exactly = 1) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.SUBUNIT,
                    subunitId
                )
            }
            coVerify(exactly = 1) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.SUBUNIT,
                    subunitId2
                )
            }
        }

        @Test
        fun `GROUP scope includes SUBUNIT pool when subunit has funds`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.SUBUNIT,
                    subunitId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId, subunitIds = listOf(subunitId))

            assertEquals(2, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result[0])
            assertEquals(WithdrawalPoolOption(PayerType.SUBUNIT, subunitId), result[1])
        }

        @Test
        fun `GROUP scope returns only SUBUNIT when GROUP and USER pools are empty but subunit has funds`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.SUBUNIT,
                    subunitId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId, subunitIds = listOf(subunitId))

            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.SUBUNIT, subunitId), result.first())
        }

        @Test
        fun `GROUP scope with all three pools returns GROUP then USER then SUBUNIT in order`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.SUBUNIT,
                    subunitId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.GROUP, userId, subunitIds = listOf(subunitId))

            assertEquals(3, result.size)
            assertEquals(PayerType.GROUP, result[0].scope)
            assertEquals(PayerType.USER, result[1].scope)
            assertEquals(PayerType.SUBUNIT, result[2].scope)
            assertEquals(subunitId, result[2].ownerId)
        }

        @Test
        fun `GROUP scope with empty subunitIds does not probe any SUBUNIT pool`() = runTest {
            useCase(groupId, currency, PayerType.GROUP, userId, subunitIds = emptyList())

            coVerify(exactly = 0) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    any(),
                    any(),
                    PayerType.SUBUNIT,
                    any()
                )
            }
        }
    }

    // ── USER scope ────────────────────────────────────────────────────────────

    @Nested
    inner class UserScope {

        @Test
        fun `returns both USER and GROUP options when both pools have funds`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.USER, userId)

            assertEquals(2, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.USER, userId), result[0])
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result[1])
        }

        @Test
        fun `returns only USER option when GROUP pool is empty`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.USER, userId)

            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.USER, userId), result.first())
        }

        @Test
        fun `returns only GROUP option when USER pool is empty`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.USER, userId)

            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result.first())
        }

        @Test
        fun `returns empty list when both USER and GROUP pools are empty`() = runTest {
            val result = useCase(groupId, currency, PayerType.USER, userId)

            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns empty list and skips USER probe when payerId is null`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.USER, payerId = null)

            // Only GROUP option returned — USER probe skipped because no payerId
            assertEquals(1, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result.first())
            coVerify(exactly = 0) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    any(),
                    any(),
                    PayerType.USER,
                    any()
                )
            }
        }

        @Test
        fun `returns empty list and skips USER probe when payerId is blank`() = runTest {
            val result = useCase(groupId, currency, PayerType.USER, payerId = "   ")

            assertTrue(result.isEmpty())
            coVerify(exactly = 0) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    any(),
                    any(),
                    PayerType.USER,
                    any()
                )
            }
        }

        @Test
        fun `personal pool is returned first, GROUP pool second`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.USER,
                    userId
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.USER, userId)

            assertEquals(PayerType.USER, result[0].scope)
            assertEquals(PayerType.GROUP, result[1].scope)
        }
    }

    // ── SUBUNIT scope ─────────────────────────────────────────────────────────

    @Nested
    inner class SubunitScope {

        @Test
        fun `returns both SUBUNIT and GROUP options when both pools have funds`() = runTest {
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.SUBUNIT,
                    subunitId
                )
            } returns listOf(sampleWithdrawal)
            coEvery {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    groupId,
                    currency,
                    PayerType.GROUP,
                    null
                )
            } returns listOf(sampleWithdrawal)

            val result = useCase(groupId, currency, PayerType.SUBUNIT, subunitId)

            assertEquals(2, result.size)
            assertEquals(WithdrawalPoolOption(PayerType.SUBUNIT, subunitId), result[0])
            assertEquals(WithdrawalPoolOption(PayerType.GROUP), result[1])
        }

        @Test
        fun `returns empty list and skips SUBUNIT probe when payerId is null`() = runTest {
            val result = useCase(groupId, currency, PayerType.SUBUNIT, payerId = null)

            assertTrue(result.isEmpty())
            coVerify(exactly = 0) {
                cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
                    any(),
                    any(),
                    PayerType.SUBUNIT,
                    any()
                )
            }
        }
    }

    // ── Virtual tranche refund (edit mode) ────────────────────────────────────

    @Nested
    inner class RefundedTranchesEditMode {

        @Test
        fun `when refundedTranches restores a depleted GROUP withdrawal - includes GROUP pool`() = runTest {
            val depletedGroupWithdrawal = sampleWithdrawal.copy(
                id = "w-1",
                withdrawalScope = PayerType.GROUP,
                remainingAmount = 0L
            )
            coEvery {
                cashWithdrawalRepository.getWithdrawalsByIds(listOf("w-1"))
            } returns listOf(depletedGroupWithdrawal)

            val result = useCase(
                groupId = groupId,
                currency = currency,
                payerType = PayerType.GROUP,
                refundedTranches = listOf(CashTranche(withdrawalId = "w-1", amountConsumed = 5000L))
            )

            assertEquals(listOf(WithdrawalPoolOption(PayerType.GROUP, null)), result)
        }

        @Test
        fun `when refundedTranches restores a depleted USER withdrawal - includes USER pool`() = runTest {
            val depletedUserWithdrawal = sampleWithdrawal.copy(
                id = "w-user",
                withdrawalScope = PayerType.USER,
                withdrawnBy = userId,
                remainingAmount = 0L
            )
            coEvery {
                cashWithdrawalRepository.getWithdrawalsByIds(listOf("w-user"))
            } returns listOf(depletedUserWithdrawal)

            val result = useCase(
                groupId = groupId,
                currency = currency,
                payerType = PayerType.USER,
                payerId = userId,
                refundedTranches = listOf(CashTranche(withdrawalId = "w-user", amountConsumed = 5000L))
            )

            assertEquals(listOf(WithdrawalPoolOption(PayerType.USER, userId)), result)
        }
    }
}

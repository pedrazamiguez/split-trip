package es.pedrazamiguez.splittrip.domain.usecase.balance.impl

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.Settlement
import es.pedrazamiguez.splittrip.domain.model.SettlementPocketType
import es.pedrazamiguez.splittrip.domain.model.SettlementRecord
import es.pedrazamiguez.splittrip.domain.model.SettlementStatus
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.repository.SettlementRepository
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ConfirmSettlementUseCaseImplTest {

    private val settlementRepository = mockk<SettlementRepository>()
    private val authenticationService = mockk<AuthenticationService>()
    private val groupRepository = mockk<GroupRepository>()
    private lateinit var useCase: ConfirmSettlementUseCaseImpl

    private val groupId = "group-123"
    private val settlementId = "settlement-1"
    private val payerId = "user-payer"
    private val payeeId = "user-payee"
    private val creatorId = "user-creator"
    private val baseSettlement = Settlement(
        fromUserId = payerId,
        toUserId = payeeId,
        amount = 1000L,
        currency = "EUR",
        sourcePocket = SettlementPocketType.POCKET
    )

    private val baseGroup = Group(
        id = groupId,
        createdBy = creatorId,
        members = listOf(payerId, payeeId, creatorId)
    )

    @BeforeEach
    fun setUp() {
        coEvery { groupRepository.getGroupById(any()) } returns baseGroup
        useCase = ConfirmSettlementUseCaseImpl(
            settlementRepository = settlementRepository,
            authenticationService = authenticationService,
            groupRepository = groupRepository
        )
    }

    private fun createRecord(
        settlement: Settlement = baseSettlement,
        status: SettlementStatus = SettlementStatus.SUGGESTED,
        confirmedByPayerAt: LocalDateTime? = null,
        disputedBy: String? = null,
        disputeReason: String? = null,
        resolvedAt: LocalDateTime? = null
    ): SettlementRecord = SettlementRecord(
        id = settlementId,
        groupId = groupId,
        settlement = settlement,
        status = status,
        createdAt = LocalDateTime.now(),
        confirmedByPayerAt = confirmedByPayerAt,
        disputedBy = disputedBy,
        disputeReason = disputeReason,
        resolvedAt = resolvedAt
    )

    @Test
    fun `payer confirms SUGGESTED settlement transitions to CONFIRMED_BY_PAYER`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = createRecord()
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.CONFIRMED_BY_PAYER, updated.status)
        assertNotNull(updated.confirmedByPayerAt)
        coVerify(exactly = 1) { settlementRepository.updateSettlement(any()) }
    }

    @Test
    fun `payee confirms CONFIRMED_BY_PAYER transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = createRecord(
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `wrong party throws when confirming SUGGESTED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = createRecord()
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `wrong party throws when confirming CONFIRMED_BY_PAYER`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = createRecord(
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `confirming RESOLVED settlement throws`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement,
            status = SettlementStatus.RESOLVED,
            createdAt = LocalDateTime.now(),
            resolvedAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `creditor payee confirms DISPUTED settlement transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement,
            status = SettlementStatus.DISPUTED,
            createdAt = LocalDateTime.now(),
            disputedBy = payerId,
            disputeReason = "Amount incorrect"
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { groupRepository.getGroupById(groupId) } returns baseGroup
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `group creator confirms DISPUTED settlement transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns creatorId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement,
            status = SettlementStatus.DISPUTED,
            createdAt = LocalDateTime.now(),
            disputedBy = payerId,
            disputeReason = "Amount incorrect"
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { groupRepository.getGroupById(groupId) } returns baseGroup
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `unauthorized user confirming DISPUTED settlement throws`() = runTest {
        every { authenticationService.requireUserId() } returns payerId // payer, but not payee (creditor) or creator
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement,
            status = SettlementStatus.DISPUTED,
            createdAt = LocalDateTime.now(),
            disputedBy = payerId,
            disputeReason = "Amount incorrect"
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { groupRepository.getGroupById(groupId) } returns baseGroup

        val result = useCase(groupId, settlementId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `unknown settlementId throws`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        coEvery { settlementRepository.getSettlementById("unknown") } returns null

        val result = useCase(groupId, "unknown")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `payer confirms SUGGESTED when payee is unregistered transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement.copy(toUserId = "pending_payee"),
            status = SettlementStatus.SUGGESTED,
            createdAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayerAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `payee confirms SUGGESTED when payer is unregistered transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement.copy(fromUserId = "pending_payer"),
            status = SettlementStatus.SUGGESTED,
            createdAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `payer confirms CONFIRMED_BY_PAYER when payee is unregistered transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement.copy(toUserId = "pending_payee"),
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            createdAt = LocalDateTime.now(),
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayerAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `payee confirms CONFIRMED_BY_PAYER when payer is unregistered transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = baseSettlement.copy(fromUserId = "pending_payer"),
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            createdAt = LocalDateTime.now(),
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `wrong party confirms SUGGESTED when payee is unregistered throws`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = createRecord(settlement = baseSettlement.copy(toUserId = "pending_payee"))
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `wrong party confirms SUGGESTED when payer is unregistered throws`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = createRecord(settlement = baseSettlement.copy(fromUserId = "pending_payer"))
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `wrong party confirms CONFIRMED_BY_PAYER when payee is unregistered throws`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = createRecord(
            settlement = baseSettlement.copy(toUserId = "pending_payee"),
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `wrong party confirms CONFIRMED_BY_PAYER when payer is unregistered throws`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = createRecord(
            settlement = baseSettlement.copy(fromUserId = "pending_payer"),
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `payee confirms DISPUTED when payer is unregistered transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val record = createRecord(
            settlement = baseSettlement.copy(fromUserId = "pending_payer"),
            status = SettlementStatus.DISPUTED,
            disputedBy = payerId,
            disputeReason = "Amount incorrect"
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)
        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(match { it.status == SettlementStatus.RESOLVED })
        }
    }

    @Test
    fun `confirming RESOLVED when payee is unregistered throws`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        val record = createRecord(
            settlement = baseSettlement.copy(toUserId = "pending_payee"),
            status = SettlementStatus.RESOLVED,
            resolvedAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record

        val result = useCase(groupId, settlementId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `payee confirms CONFIRMED_BY_PAYER for NET settlement transitions to RESOLVED`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId

        val netSettlement = baseSettlement.copy(sourcePocket = SettlementPocketType.NET, amount = 1100L)
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = netSettlement,
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            createdAt = LocalDateTime.now(),
            confirmedByPayerAt = LocalDateTime.now()
        )

        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.RESOLVED, updated.status)
        assertNotNull(updated.confirmedByPayeeAt)
        assertNotNull(updated.resolvedAt)

        coVerify(exactly = 1) {
            settlementRepository.updateSettlement(
                match {
                    it.status == SettlementStatus.RESOLVED &&
                        it.settlement.sourcePocket == SettlementPocketType.NET
                }
            )
        }
    }

    @Test
    fun `resolving CASH settlement throws UnsupportedOperationException`() = runTest {
        every { authenticationService.requireUserId() } returns payeeId
        val cashSettlement = baseSettlement.copy(sourcePocket = SettlementPocketType.CASH)
        val record = SettlementRecord(
            id = settlementId,
            groupId = groupId,
            settlement = cashSettlement,
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            createdAt = LocalDateTime.now(),
            confirmedByPayerAt = LocalDateTime.now()
        )
        coEvery { settlementRepository.getSettlementById(settlementId) } returns record
        coEvery { settlementRepository.updateSettlement(any()) } returns Unit

        val result = useCase(groupId, settlementId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnsupportedOperationException)
    }

    @Test
    fun `confirming ephemeral settlement materializes record directly into CONFIRMED_BY_PAYER`() = runTest {
        every { authenticationService.requireUserId() } returns payerId
        coEvery { settlementRepository.getGroupSettlements(groupId) } returns emptyList()
        coEvery { settlementRepository.addSettlement(any()) } returns Unit

        val ephemeralId = "ephemeral|$payerId|$payeeId|POCKET|EUR|1000"
        val result = useCase(groupId, ephemeralId)

        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(SettlementStatus.CONFIRMED_BY_PAYER, updated.status)
        assertEquals(1000L, updated.settlement.amount)
        coVerify(exactly = 1) {
            settlementRepository.addSettlement(
                match { it.status == SettlementStatus.CONFIRMED_BY_PAYER && it.settlement.amount == 1000L }
            )
        }
    }
}

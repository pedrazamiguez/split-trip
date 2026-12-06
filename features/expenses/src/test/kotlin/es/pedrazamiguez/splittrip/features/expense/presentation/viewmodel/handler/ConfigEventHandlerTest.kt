package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.model.Currency
import es.pedrazamiguez.splittrip.domain.model.ExtractionCapability
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.GroupExpenseConfig
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.ReceiptExtractionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.AiReceiptQuota
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.ManualReceiptQuota
import es.pedrazamiguez.splittrip.domain.service.impl.RemainderDistributionServiceImpl
import es.pedrazamiguez.splittrip.domain.service.split.impl.SplitPreviewServiceImpl
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetGroupExpenseConfigUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedPaymentMethodUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseAddOnUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseOptionsUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseSplitUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AiReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ManualReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.model.LocalAiPackBannerUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.AddExpenseUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseStep
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConfigEventHandlerTest {

    private lateinit var handler: ConfigEventHandler
    private lateinit var getGroupExpenseConfigUseCase: GetGroupExpenseConfigUseCase
    private lateinit var getGroupLastUsedCurrencyUseCase: GetGroupLastUsedCurrencyUseCase
    private lateinit var getGroupLastUsedPaymentMethodUseCase: GetGroupLastUsedPaymentMethodUseCase
    private lateinit var getGroupLastUsedCategoryUseCase: GetGroupLastUsedCategoryUseCase
    private lateinit var getMemberProfilesUseCase: GetMemberProfilesUseCase
    private lateinit var authenticationService: AuthenticationService
    private lateinit var addExpenseUiMapper: AddExpenseUiMapper
    private lateinit var aiReceiptQuotaUiMapper: AiReceiptQuotaUiMapper
    private lateinit var manualReceiptQuotaUiMapper: ManualReceiptQuotaUiMapper
    private lateinit var resourceProvider: ResourceProvider
    private lateinit var receiptExtractionService: ReceiptExtractionService
    private lateinit var featureGateService: FeatureGateService
    private lateinit var userUiMapper: UserUiMapper
    private val capturedActions = mutableListOf<PostConfigAction>()

    private lateinit var uiState: MutableStateFlow<AddExpenseUiState>
    private lateinit var actions: MutableSharedFlow<AddExpenseUiAction>

    private val eurDomain = Currency(code = "EUR", symbol = "€", defaultName = "Euro", decimalDigits = 2)
    private val usdDomain = Currency(code = "USD", symbol = "$", defaultName = "US Dollar", decimalDigits = 2)

    private val testGroup = Group(
        id = "group-1",
        name = "Test Group",
        currency = "EUR",
        members = listOf("user-1", "user-2")
    )

    private val testConfig = GroupExpenseConfig(
        group = testGroup,
        groupCurrency = eurDomain,
        availableCurrencies = listOf(eurDomain, usdDomain),
        subunits = emptyList()
    )

    @BeforeEach
    fun setUp() {
        getGroupExpenseConfigUseCase = mockk()
        getGroupLastUsedCurrencyUseCase = mockk()
        getGroupLastUsedPaymentMethodUseCase = mockk()
        getGroupLastUsedCategoryUseCase = mockk()
        getMemberProfilesUseCase = mockk()
        authenticationService = mockk(relaxed = true)
        capturedActions.clear()

        val localeProvider = mockk<LocaleProvider>()
        resourceProvider = mockk<ResourceProvider>(relaxed = true)
        every { localeProvider.getCurrentLocale() } returns Locale.US

        val splitPreviewService = SplitPreviewServiceImpl()
        val remainderDistributionService = RemainderDistributionServiceImpl()
        val formattingHelper = FormattingHelper(localeProvider)
        val addExpenseSplitMapper = AddExpenseSplitUiMapper(
            localeProvider,
            formattingHelper,
            splitPreviewService,
            EntitySplitFlattenDelegate(splitPreviewService, remainderDistributionService),
            mockk<UserUiMapper>(relaxed = true)
        )
        val addExpenseOptionsMapper = AddExpenseOptionsUiMapper(resourceProvider, mockk(relaxed = true))
        addExpenseUiMapper = AddExpenseUiMapper(
            localeProvider = localeProvider,
            resourceProvider = resourceProvider,
            splitMapper = addExpenseSplitMapper,
            addOnMapper = AddExpenseAddOnUiMapper(),
            splitPreviewService = splitPreviewService,
            addExpenseOptionsUiMapper = addExpenseOptionsMapper,
            remainderDistributionService = remainderDistributionService,
            formattingHelper = formattingHelper
        )
        receiptExtractionService = mockk(relaxed = true)
        aiReceiptQuotaUiMapper = AiReceiptQuotaUiMapper(resourceProvider)
        manualReceiptQuotaUiMapper = ManualReceiptQuotaUiMapper(resourceProvider)
        userUiMapper = UserUiMapper(resourceProvider, localeProvider)
        val aiQuota = AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
        val manualQuota = ManualReceiptQuota(usedAttachments = 0, monthlyFreeLimit = 5, isProTier = true)
        featureGateService = mockk(relaxed = true) {
            every { observeAiReceiptQuota() } returns flowOf(aiQuota)
            every { observeManualReceiptQuota() } returns flowOf(manualQuota)
        }

        handler = createHandler(addExpenseOptionsMapper, addExpenseSplitMapper)
        handler.setPostConfigCallback { capturedActions.add(it) }

        // Default use case stubs
        every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf(null)
        every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(emptyList())
        every { getGroupLastUsedCategoryUseCase(any()) } returns flowOf(emptyList())
        coEvery { getMemberProfilesUseCase(any()) } returns emptyMap()

        uiState = MutableStateFlow(AddExpenseUiState())
        actions = MutableSharedFlow()
    }

    private fun createHandler(
        addExpenseOptionsMapper: AddExpenseOptionsUiMapper,
        addExpenseSplitMapper: AddExpenseSplitUiMapper
    ): ConfigEventHandler = ConfigEventHandler(
        getGroupExpenseConfigUseCase = getGroupExpenseConfigUseCase,
        getGroupLastUsedCurrencyUseCase = getGroupLastUsedCurrencyUseCase,
        getGroupLastUsedPaymentMethodUseCase = getGroupLastUsedPaymentMethodUseCase,
        getGroupLastUsedCategoryUseCase = getGroupLastUsedCategoryUseCase,
        getMemberProfilesUseCase = getMemberProfilesUseCase,
        authenticationService = authenticationService,
        addExpenseOptionsMapper = addExpenseOptionsMapper,
        addExpenseSplitMapper = addExpenseSplitMapper,
        addExpenseUiMapper = addExpenseUiMapper,
        receiptExtractionService = receiptExtractionService,
        featureGateService = featureGateService,
        aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
        manualReceiptQuotaUiMapper = manualReceiptQuotaUiMapper,
        userUiMapper = userUiMapper
    )

    // ── Null / blank groupId ─────────────────────────────────────────────

    @Nested
    inner class NullGroupId {

        @Test
        fun `null groupId is a no-op`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig(null)
            advanceUntilIdle()

            // No network calls; state unchanged
            coVerify(exactly = 0) { getGroupExpenseConfigUseCase(any(), any()) }
            assertFalse(uiState.value.isLoading)
        }
    }

    // ── Skip-reload optimisation ─────────────────────────────────────────

    @Nested
    inner class SkipReload {

        @Test
        fun `does not reload when same group is already loaded`() = runTest {
            // Pre-populate state as if config was already loaded for group-1
            uiState.value = AddExpenseUiState(
                loadedGroupId = "group-1",
                isConfigLoaded = true
            )
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            coVerify(exactly = 0) { getGroupExpenseConfigUseCase(any(), any()) }
        }

        @Test
        fun `reloads when forceRefresh is true even if already loaded`() = runTest {
            uiState.value = AddExpenseUiState(
                loadedGroupId = "group-1",
                isConfigLoaded = true
            )
            coEvery { getGroupExpenseConfigUseCase("group-1", true) } returns Result.success(testConfig)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1", forceRefresh = true)
            advanceUntilIdle()

            coVerify(exactly = 1) { getGroupExpenseConfigUseCase("group-1", true) }
        }

        @Test
        fun `reloads when groupId changes even without forceRefresh`() = runTest {
            uiState.value = AddExpenseUiState(
                loadedGroupId = "group-1",
                isConfigLoaded = true
            )
            coEvery { getGroupExpenseConfigUseCase("group-2", false) } returns Result.success(testConfig)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-2")
            advanceUntilIdle()

            coVerify(exactly = 1) { getGroupExpenseConfigUseCase("group-2", false) }
        }

        @Test
        fun `emits ResetCategorySuggestion when loading a different group`() = runTest {
            uiState.value = AddExpenseUiState(
                loadedGroupId = "group-1",
                isConfigLoaded = true
            )
            coEvery { getGroupExpenseConfigUseCase("group-2", false) } returns Result.success(testConfig)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-2")
            advanceUntilIdle()

            assertTrue(capturedActions.contains(PostConfigAction.ResetCategorySuggestion))
        }

        @Test
        fun `does not emit ResetCategorySuggestion on same-group force refresh`() = runTest {
            uiState.value = AddExpenseUiState(
                loadedGroupId = "group-1",
                isConfigLoaded = true
            )
            coEvery { getGroupExpenseConfigUseCase("group-1", true) } returns Result.success(testConfig)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1", forceRefresh = true)
            advanceUntilIdle()

            assertFalse(capturedActions.contains(PostConfigAction.ResetCategorySuggestion))
        }
    }

    // ── Success path ─────────────────────────────────────────────────────

    @Nested
    inner class Success {

        @BeforeEach
        fun stub() {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(testConfig)
        }

        @Test
        fun `sets isConfigLoaded true and clears isLoading on success`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val state = uiState.value
            assertTrue(state.isConfigLoaded)
            assertFalse(state.isLoading)
            assertFalse(state.configLoadFailed)
        }

        @Test
        fun `suspendLoadGroupConfig sets isConfigLoaded true and clears isLoading on success`() = runTest {
            handler.bind(uiState, actions, this)

            handler.suspendLoadGroupConfig("group-1")

            val state = uiState.value
            assertTrue(state.isConfigLoaded)
            assertFalse(state.isLoading)
            assertFalse(state.configLoadFailed)
        }

        @Test
        fun `suspendLoadGroupConfig preserves isLoading as true on success when in edit mode`() = runTest {
            uiState.value = AddExpenseUiState(isEditMode = true, isLoading = true)
            handler.bind(uiState, actions, this)

            handler.suspendLoadGroupConfig("group-1")

            val state = uiState.value
            assertTrue(state.isConfigLoaded)
            assertTrue(state.isLoading)
            assertFalse(state.configLoadFailed)
        }

        @Test
        fun `populates loadedGroupId and groupName`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals("group-1", uiState.value.loadedGroupId)
            assertEquals("Test Group", uiState.value.groupName)
        }

        @Test
        fun `maps available currencies from config`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val currencies = uiState.value.availableCurrencies
            assertEquals(2, currencies.size)
            assertTrue(currencies.any { it.code == "EUR" })
            assertTrue(currencies.any { it.code == "USD" })
        }

        @Test
        fun `maps payment methods from PaymentMethod entries`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertTrue(uiState.value.paymentMethods.isNotEmpty())
        }

        @Test
        fun `auto-selects group currency when no last-used currency stored`() = runTest {
            every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf(null)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals("EUR", uiState.value.selectedCurrency?.code)
        }

        @Test
        fun `auto-selects last-used currency when stored`() = runTest {
            every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf("USD")
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals("USD", uiState.value.selectedCurrency?.code)
        }

        @Test
        fun `falls back to group currency when last-used currency is not in available list`() = runTest {
            every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf("JPY")
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals("EUR", uiState.value.selectedCurrency?.code)
        }

        @Test
        fun `does not show exchange rate section for same-currency expense`() = runTest {
            // Last-used currency is EUR (same as group currency)
            every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf("EUR")
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertFalse(uiState.value.showExchangeRateSection)
        }

        @Test
        fun `shows exchange rate section for foreign-currency expense`() = runTest {
            every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf("USD")
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertTrue(uiState.value.showExchangeRateSection)
        }

        @Test
        fun `reorders payment methods to put most-recently-used first`() = runTest {
            // CASH is the last-used method (most recently used first)
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns
                flowOf(listOf(PaymentMethod.CASH.name))
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val firstMethod = uiState.value.paymentMethods.firstOrNull()
            assertEquals(PaymentMethod.CASH.name, firstMethod?.id)
        }

        @Test
        fun `initialises split members from group member list`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals(listOf("user-1", "user-2"), uiState.value.memberIds.toList())
            assertEquals("€0.00", uiState.value.splits[0].formattedAmount)
            assertEquals("0.00", uiState.value.splits[0].amountInput)
        }

        @Test
        fun `initialises split members with currency symbol from initial selected currency`() = runTest {
            every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf("USD")
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals("$0.00", uiState.value.splits[0].formattedAmount)
            assertEquals("0.00", uiState.value.splits[0].amountInput)
        }

        @Test
        fun `populates funding sources excluding SUBUNIT`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val fundingSources = uiState.value.fundingSources
            assertTrue(fundingSources.isNotEmpty())
            val ids = fundingSources.map { it.id }
            assertTrue("GROUP" in ids)
            assertTrue("USER" in ids)
            assertTrue("SUBUNIT" !in ids)
        }

        @Test
        fun `selects USER as default funding source when group has no manual pocket contributions`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val selectedFundingSource = uiState.value.selectedFundingSource
            assertNotNull(selectedFundingSource)
            assertEquals("USER", selectedFundingSource!!.id)
            assertEquals(PayerType.USER, uiState.value.contributionScope)
        }

        @Test
        fun `selects GROUP as default funding source when group has manual pocket contributions`() = runTest {
            coEvery {
                getGroupExpenseConfigUseCase("group-1", false)
            } returns Result.success(testConfig.copy(hasManualPocketContributions = true))
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val selectedFundingSource = uiState.value.selectedFundingSource
            assertNotNull(selectedFundingSource)
            assertEquals("GROUP", selectedFundingSource!!.id)
        }

        @Test
        fun `populates currentUserId from authentication service`() = runTest {
            every { authenticationService.currentUserId() } returns "auth-user-42"
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertEquals("auth-user-42", uiState.value.currentUserId)
        }

        @Test
        fun `sets null currentUserId when authentication service returns null`() = runTest {
            every { authenticationService.currentUserId() } returns null
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertNull(uiState.value.currentUserId)
        }

        @Test
        fun `clears error on successful load`() = runTest {
            uiState.value = AddExpenseUiState(
                error = es.pedrazamiguez.splittrip.core.common.presentation.UiText.DynamicString("old error")
            )
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertNull(uiState.value.error)
        }

        @Test
        fun `emits InitEntitySplits post-config action when group has subunits`() = runTest {
            val subunit = Subunit(id = "sub-1", groupId = "group-1", memberIds = listOf("user-1"))
            val configWithSubunit = testConfig.copy(subunits = listOf(subunit))
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(configWithSubunit)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertTrue(capturedActions.any { it is PostConfigAction.InitEntitySplits })
        }

        @Test
        fun `emits ClearEntitySplits post-config action when group has no subunits`() = runTest {
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertTrue(capturedActions.any { it is PostConfigAction.ClearEntitySplits })
        }

        @Test
        fun `resets form to blank state when switching to a different group`() = runTest {
            uiState.value = AddExpenseUiState(
                loadedGroupId = "group-1",
                isConfigLoaded = true,
                expenseTitle = "Old title"
            )
            handler.bind(uiState, actions, this)

            // Load a different group — should reset form
            coEvery { getGroupExpenseConfigUseCase("group-2", false) } returns Result.success(testConfig)
            handler.loadGroupConfig("group-2")
            advanceUntilIdle()

            // After loading the new group the form should be clean (title was reset on group switch)
            assertEquals("", uiState.value.expenseTitle)
        }

        @Test
        fun `auto-selects DEBIT_CARD without FetchCashRate for same-currency when no history`() =
            runTest {
                every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(emptyList())
                handler.bind(uiState, actions, this)

                handler.loadGroupConfig("group-1")
                advanceUntilIdle()

                assertEquals(PaymentMethod.DEBIT_CARD.name, uiState.value.selectedPaymentMethod?.id)
                assertTrue(capturedActions.none { it is PostConfigAction.FetchCashRate })
            }

        @Test
        fun `emits FetchRate instead of FetchCashRate for foreign currency when no history`() =
            runTest {
                every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf("USD")
                every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(emptyList())
                handler.bind(uiState, actions, this)

                handler.loadGroupConfig("group-1")
                advanceUntilIdle()

                assertEquals(PaymentMethod.DEBIT_CARD.name, uiState.value.selectedPaymentMethod?.id)
                assertTrue(capturedActions.any { it is PostConfigAction.FetchRate })
                assertTrue(capturedActions.none { it is PostConfigAction.FetchCashRate })
            }
    }

    // ── Failure path ─────────────────────────────────────────────────────

    @Nested
    inner class Failure {

        @Test
        fun `sets configLoadFailed and error on use case failure`() = runTest {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns
                Result.failure(RuntimeException("network error"))
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val state = uiState.value
            assertTrue(state.configLoadFailed)
            assertFalse(state.isConfigLoaded)
            assertFalse(state.isLoading)
            assertNotNull(state.error)
        }

        @Test
        fun `does not wipe existing state when a retry also fails`() = runTest {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns
                Result.failure(RuntimeException("network error"))
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertTrue(uiState.value.configLoadFailed)
        }
    }

    // ── reorderByRecent (via loadGroupConfig) ─────────────────────────────

    @Nested
    inner class ReorderByRecent {

        @Test
        fun `most-recently-used payment method appears first in reordered list`() = runTest {
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns
                flowOf(listOf(PaymentMethod.DEBIT_CARD.name, PaymentMethod.CASH.name))
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(testConfig)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val firstMethod = uiState.value.paymentMethods.firstOrNull()
            assertEquals(PaymentMethod.DEBIT_CARD.name, firstMethod?.id)
        }

        @Test
        fun `returns original order when recentIds list is empty`() = runTest {
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(emptyList())
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(testConfig)
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            // Payment methods should still be populated (original enum order)
            assertTrue(uiState.value.paymentMethods.isNotEmpty())
        }
    }

    // ── filterSubunitsForCurrentUser ──────────────────────────────────────

    @Nested
    inner class FilterSubunitsForCurrentUser {

        @Test
        fun `returns only subunits that contain the current user`() {
            val subunit1 = Subunit(id = "sub-1", groupId = "g", memberIds = listOf("user-1", "user-2"))
            val subunit2 = Subunit(id = "sub-2", groupId = "g", memberIds = listOf("user-3"))
            val config = testConfig.copy(subunits = listOf(subunit1, subunit2))

            val result = handler.filterSubunitsForCurrentUser("user-1", config)

            assertEquals(1, result.size)
            assertEquals("sub-1", result[0].id)
        }

        @Test
        fun `returns multiple subunits when user belongs to more than one`() {
            val subunit1 = Subunit(id = "sub-1", groupId = "g", memberIds = listOf("user-1"))
            val subunit2 = Subunit(id = "sub-2", groupId = "g", memberIds = listOf("user-1", "user-3"))
            val config = testConfig.copy(subunits = listOf(subunit1, subunit2))

            val result = handler.filterSubunitsForCurrentUser("user-1", config)

            assertEquals(2, result.size)
        }

        @Test
        fun `returns empty list when user belongs to no subunits`() {
            val subunit1 = Subunit(id = "sub-1", groupId = "g", memberIds = listOf("user-3"))
            val config = testConfig.copy(subunits = listOf(subunit1))

            val result = handler.filterSubunitsForCurrentUser("user-1", config)

            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns empty list when no subunits exist`() {
            val result = handler.filterSubunitsForCurrentUser("user-1", testConfig)

            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns empty list when currentUserId is null`() {
            val subunit1 = Subunit(id = "sub-1", groupId = "g", memberIds = listOf("user-1"))
            val config = testConfig.copy(subunits = listOf(subunit1))

            val result = handler.filterSubunitsForCurrentUser(null, config)

            assertTrue(result.isEmpty())
        }

        @Test
        fun `maps subunit id and name correctly to SubunitOptionUiModel`() {
            val subunit = Subunit(
                id = "sub-42",
                groupId = "g",
                name = "Couple A",
                memberIds = listOf("user-1")
            )
            val config = testConfig.copy(subunits = listOf(subunit))

            val result = handler.filterSubunitsForCurrentUser("user-1", config)

            assertEquals(1, result.size)
            assertEquals("sub-42", result[0].id)
            assertEquals("Couple A", result[0].name)
        }

        @Test
        fun `populates contributionSubunitOptions in state after config load`() = runTest {
            val subunit = Subunit(id = "sub-1", groupId = "group-1", memberIds = listOf("user-1"))
            val configWithSubunit = testConfig.copy(subunits = listOf(subunit))
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(configWithSubunit)
            every { authenticationService.currentUserId() } returns "user-1"
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            val options = uiState.value.contributionSubunitOptions
            assertEquals(1, options.size)
            assertEquals("sub-1", options[0].id)
        }

        @Test
        fun `sets empty contributionSubunitOptions when user not in any subunit`() = runTest {
            val subunit = Subunit(id = "sub-1", groupId = "group-1", memberIds = listOf("user-3"))
            val configWithSubunit = testConfig.copy(subunits = listOf(subunit))
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(configWithSubunit)
            every { authenticationService.currentUserId() } returns "user-1"
            handler.bind(uiState, actions, this)

            handler.loadGroupConfig("group-1")
            advanceUntilIdle()

            assertTrue(uiState.value.contributionSubunitOptions.isEmpty())
        }
    }

    @Nested
    inner class ResolveDefaultSelections {

        @Test
        fun `filters mappedPaymentStatuses to exclude SCHEDULED when default payment method is CASH`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = listOf(PaymentMethod.CASH.name),
                recentCategoryIds = emptyList()
            )

            val statusIds = defaults.mappedPaymentStatuses.map { it.id }
            assertTrue("FINISHED" in statusIds)
            assertTrue("REFUNDABLE" in statusIds)
            assertTrue("SCHEDULED" !in statusIds)
        }

        @Test
        fun `includes SCHEDULED in mappedPaymentStatuses when default payment method is non-cash`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = listOf(PaymentMethod.CREDIT_CARD.name),
                recentCategoryIds = emptyList()
            )

            val statusIds = defaults.mappedPaymentStatuses.map { it.id }
            assertTrue("FINISHED" in statusIds)
            assertTrue("REFUNDABLE" in statusIds)
            assertTrue("SCHEDULED" in statusIds)
        }

        @Test
        fun `availableCategories retains canonical ExpenseCategory entries order regardless of recentCategoryIds`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = listOf(
                    ExpenseCategory.SHOPPING.name,
                    ExpenseCategory.ENTERTAINMENT.name
                )
            )

            assertEquals(
                ExpenseCategory.forContext(testConfig.group.context).map { it.name },
                defaults.mappedCategories.map { it.id }
            )
        }

        @Test
        fun `defaultCategory selects most recently used category while keeping canonical list order`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = listOf(
                    ExpenseCategory.SHOPPING.name,
                    ExpenseCategory.FOOD.name
                )
            )

            assertEquals(ExpenseCategory.SHOPPING.name, defaults.defaultCategory?.id)
            assertEquals(
                ExpenseSubcategory.forCategory(ExpenseCategory.SHOPPING, testConfig.group.context),
                defaults.availableSubcategories.map { it.subcategory }
            )
        }

        @Test
        fun `defaultCategory falls back to OTHER when recentCategoryIds is empty`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = emptyList()
            )

            assertEquals(ExpenseCategory.OTHER.name, defaults.defaultCategory?.id)
            assertEquals(
                ExpenseSubcategory.forCategory(ExpenseCategory.OTHER, testConfig.group.context),
                defaults.availableSubcategories.map { it.subcategory }
            )
        }

        @Test
        fun `defaultCategory falls back to OTHER when recentCategoryIds contains unknown category`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = listOf("UNKNOWN_CATEGORY")
            )

            assertEquals(ExpenseCategory.OTHER.name, defaults.defaultCategory?.id)
        }

        @Test
        fun `EVERYDAY group loads everyday categories and ignores travel-only recentCategoryIds`() {
            val everydayConfig = testConfig.copy(
                group = testGroup.copy(context = GroupContext.EVERYDAY)
            )
            val defaults = handler.resolveDefaultSelections(
                config = everydayConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = listOf(ExpenseCategory.LODGING.name)
            )

            assertEquals(
                ExpenseCategory.forContext(GroupContext.EVERYDAY).map { it.name },
                defaults.mappedCategories.map { it.id }
            )
            assertEquals(ExpenseCategory.OTHER.name, defaults.defaultCategory?.id)
            assertEquals(
                ExpenseSubcategory.forCategory(ExpenseCategory.OTHER, GroupContext.EVERYDAY),
                defaults.availableSubcategories.map { it.subcategory }
            )
        }

        @Test
        fun `defaultPaymentMethod selects DEBIT_CARD when empty while keeping canonical order`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = emptyList()
            )

            assertEquals(PaymentMethod.DEBIT_CARD.name, defaults.defaultPaymentMethod?.id)
            assertEquals(PaymentMethod.CASH.name, defaults.reorderedPaymentMethods.firstOrNull()?.id)
            assertTrue("SCHEDULED" in defaults.mappedPaymentStatuses.map { it.id })
        }

        @Test
        fun `defaultPaymentMethod selects DEBIT_CARD when recentPaymentMethodIds contains unknown id`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = listOf("UNKNOWN_METHOD"),
                recentCategoryIds = emptyList()
            )

            assertEquals(PaymentMethod.DEBIT_CARD.name, defaults.defaultPaymentMethod?.id)
        }

        @Test
        fun `defaultPaymentMethod selects CASH when CASH is most recently used`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = listOf(PaymentMethod.CASH.name),
                recentCategoryIds = emptyList()
            )

            assertEquals(PaymentMethod.CASH.name, defaults.defaultPaymentMethod?.id)
            assertEquals(PaymentMethod.CASH.name, defaults.reorderedPaymentMethods.firstOrNull()?.id)
        }

        @Test
        fun `EVERYDAY group prioritizes DIRECT_DEBIT within top 6 payment methods while defaulting to DEBIT_CARD`() {
            val everydayConfig = testConfig.copy(
                group = testGroup.copy(context = GroupContext.EVERYDAY)
            )
            val defaults = handler.resolveDefaultSelections(
                config = everydayConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = emptyList()
            )

            assertTrue(PaymentMethod.DIRECT_DEBIT.name in defaults.reorderedPaymentMethods.take(6).map { it.id })
            assertEquals(PaymentMethod.DEBIT_CARD.name, defaults.defaultPaymentMethod?.id)
        }

        @Test
        fun `TRAVEL group keeps canonical PaymentMethod order with DIRECT_DEBIT after BANK_TRANSFER`() {
            val defaults = handler.resolveDefaultSelections(
                config = testConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = emptyList(),
                recentCategoryIds = emptyList()
            )

            assertEquals(
                PaymentMethod.entries.map { it.name },
                defaults.reorderedPaymentMethods.map { it.id }
            )
        }

        @Test
        fun `MRU preference overrides EVERYDAY base ordering when DIRECT_DEBIT was last used`() {
            val everydayConfig = testConfig.copy(
                group = testGroup.copy(context = GroupContext.EVERYDAY)
            )
            val defaults = handler.resolveDefaultSelections(
                config = everydayConfig,
                lastUsedCode = null,
                recentPaymentMethodIds = listOf(PaymentMethod.DIRECT_DEBIT.name),
                recentCategoryIds = emptyList()
            )

            assertEquals(PaymentMethod.DIRECT_DEBIT.name, defaults.reorderedPaymentMethods.firstOrNull()?.id)
            assertEquals(PaymentMethod.DIRECT_DEBIT.name, defaults.defaultPaymentMethod?.id)
        }
    }

    @Nested
    inner class AiGating {

        @Test
        fun `applyConfig when AI scanning is enabled sets isAiModeActive and starts on RECEIPT step`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
            )

            handler.bind(uiState, actions, this)
            handler.applyConfig("group-1", testConfig)

            assertTrue(uiState.value.isAiCapable)
            assertTrue(uiState.value.isAiModeActive)
            assertFalse(uiState.value.isAiGated)
            assertFalse(uiState.value.isAiProFeature)
            assertNull(uiState.value.aiRemainingScansLabel)
            assertEquals(AddExpenseStep.RECEIPT, uiState.value.currentStep)
        }

        @Test
        fun `applyConfig when AI scanning is gated sets isAiGated and starts on TITLE step`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 0, isProTier = false)
            )

            handler.bind(uiState, actions, this)
            handler.applyConfig("group-1", testConfig)

            assertTrue(uiState.value.isAiCapable)
            assertFalse(uiState.value.isAiModeActive)
            assertTrue(uiState.value.isAiGated)
            assertTrue(uiState.value.isAiProFeature)
            assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
        }

        @Test
        fun `applyConfig for Free user with remaining trial scans enables AI mode and sets remaining scans label`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 1, monthlyLimit = 3, isProTier = false)
                )
                every {
                    resourceProvider.getQuantityString(R.plurals.expense_autofill_free_scans_remaining, 2, 2)
                } returns "2 free scans left this month"

                handler.bind(uiState, actions, this)
                handler.applyConfig("group-1", testConfig)

                assertTrue(uiState.value.isAiModeActive)
                assertFalse(uiState.value.isAiGated)
                assertFalse(uiState.value.isAiProFeature)
                assertEquals("2 free scans left this month", uiState.value.aiRemainingScansLabel)
                assertEquals(AddExpenseStep.RECEIPT, uiState.value.currentStep)
            }

        @Test
        fun `applyConfig for Free user with exhausted quota gates AI mode and starts on TITLE step`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 3, monthlyLimit = 3, isProTier = false)
                )
                every {
                    resourceProvider.getString(R.string.expense_autofill_free_scans_exhausted)
                } returns "0 free scans left this month"

                handler.bind(uiState, actions, this)
                handler.applyConfig("group-1", testConfig)

                assertFalse(uiState.value.isAiModeActive)
                assertTrue(uiState.value.isAiGated)
                assertTrue(uiState.value.isAiProFeature)
                assertEquals("0 free scans left this month", uiState.value.aiRemainingScansLabel)
                assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
            }

        @Test
        fun `applyConfig in edit mode keeps isAiModeActive false even when AI scanning is enabled`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
            )

            uiState.value = AddExpenseUiState(isEditMode = true)
            handler.bind(uiState, actions, this)
            handler.applyConfig("group-1", testConfig)

            assertTrue(uiState.value.isAiCapable)
            assertFalse(uiState.value.isAiModeActive)
            assertFalse(uiState.value.isAiGated)
            assertFalse(uiState.value.isAiProFeature)
            assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
        }

        @Test
        fun `applyConfig when device lacks AI capability keeps isAiModeActive false even when tier is Pro`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
            )

            handler.bind(uiState, actions, this)
            handler.applyConfig("group-1", testConfig)

            assertFalse(uiState.value.isAiCapable)
            assertFalse(uiState.value.isAiModeActive)
            assertFalse(uiState.value.isAiGated)
            assertFalse(uiState.value.isAiProFeature)
            assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
        }

        @Test
        fun `suspendLoadGroupConfig preserves localAiPackBanner set before initial group config load`() = runTest {
            val testBanner = LocalAiPackBannerUiModel(
                title = UiText.DynamicString("Enable receipt scanning"),
                description = UiText.DynamicString("Download model pack"),
                sizeBadge = "328 MB",
                actionLabel = UiText.DynamicString("Download")
            )
            coEvery { getGroupExpenseConfigUseCase("group-1", false) } returns Result.success(testConfig)
            every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 3, isProTier = false)
            )
            uiState.value = AddExpenseUiState(localAiPackBanner = testBanner)

            handler.bind(uiState, actions, this)
            handler.suspendLoadGroupConfig("group-1")

            assertEquals(testBanner, uiState.value.localAiPackBanner)
        }

        @Test
        fun `applyConfig preserves isAiCapable true when already confirmed by local AI pack observer`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 3, isProTier = false)
            )
            uiState.value = AddExpenseUiState(isAiCapable = true)

            handler.bind(uiState, actions, this)
            handler.applyConfig("group-1", testConfig)

            assertTrue(uiState.value.isAiCapable)
            assertTrue(uiState.value.isAiModeActive)
            assertEquals(AddExpenseStep.RECEIPT, uiState.value.currentStep)
        }
    }

    @Nested
    inner class EditModePostConfigSuppression {

        @Test
        fun `suppresses FetchRate in edit mode even when last-used currency is foreign`() = runTest {
            uiState.value = AddExpenseUiState(isEditMode = true)
            every { getGroupLastUsedCurrencyUseCase("group-1") } returns flowOf("USD")
            every { getGroupLastUsedPaymentMethodUseCase("group-1") } returns flowOf(
                listOf(PaymentMethod.DEBIT_CARD.name)
            )
            handler.bind(uiState, actions, this)

            handler.applyConfig("group-1", testConfig)

            assertTrue(
                capturedActions.none {
                    it is PostConfigAction.FetchRate || it is PostConfigAction.FetchCashRate
                }
            )
        }

        @Test
        fun `suppresses FetchCashRate in edit mode when last-used method is CASH (foreign and same-currency)`() =
            runTest {
                every { getGroupLastUsedPaymentMethodUseCase("group-1") } returns flowOf(
                    listOf(PaymentMethod.CASH.name)
                )

                // Foreign currency ("USD")
                uiState.value = AddExpenseUiState(isEditMode = true)
                every { getGroupLastUsedCurrencyUseCase("group-1") } returns flowOf("USD")
                handler.bind(uiState, actions, this)
                handler.applyConfig("group-1", testConfig)
                assertTrue(
                    capturedActions.none {
                        it is PostConfigAction.FetchCashRate || it is PostConfigAction.FetchRate
                    }
                )

                // Same currency ("EUR")
                capturedActions.clear()
                uiState.value = AddExpenseUiState(isEditMode = true)
                every { getGroupLastUsedCurrencyUseCase("group-1") } returns flowOf("EUR")
                handler.applyConfig("group-1", testConfig)
                assertTrue(
                    capturedActions.none {
                        it is PostConfigAction.FetchCashRate || it is PostConfigAction.FetchRate
                    }
                )
            }

        @Test
        fun `still emits InitEntitySplits in edit mode when group has subunits`() = runTest {
            val subunit = Subunit(
                id = "sub-1",
                groupId = "group-1",
                name = "Couple",
                memberIds = listOf("user-1", "user-2")
            )
            val configWithSubunits = testConfig.copy(subunits = listOf(subunit))
            uiState.value = AddExpenseUiState(isEditMode = true)
            handler.bind(uiState, actions, this)

            handler.applyConfig("group-1", configWithSubunits)

            assertTrue(capturedActions.any { it is PostConfigAction.InitEntitySplits })
        }
    }

    @Nested
    inner class PayerMemberAndSubunitCaching {

        @Test
        fun `populates groupMembers from UserUiMapper and defaults selectedPayerMemberId to currentUserId`() =
            runTest {
                every { authenticationService.currentUserId() } returns "user-1"
                coEvery { getMemberProfilesUseCase(listOf("user-1", "user-2")) } returns mapOf(
                    "user-1" to User(userId = "user-1", displayName = "Alice", email = "alice@example.com"),
                    "user-2" to User(userId = "user-2", displayName = "Bob", email = "bob@example.com")
                )
                handler.bind(uiState, actions, this)

                handler.applyConfig("group-1", testConfig)

                assertEquals("user-1", uiState.value.selectedPayerMemberId)
                assertEquals(2, uiState.value.groupMembers.size)
                assertEquals("user-1", uiState.value.groupMembers[0].userId)
                assertTrue(uiState.value.groupMembers[0].isCurrentUser)
                assertEquals("user-2", uiState.value.groupMembers[1].userId)
                assertEquals("Bob", uiState.value.groupMembers[1].displayName)
            }

        @Test
        fun `filterSubunitsForMember returns only subunits containing the specified member from cached subunits`() =
            runTest {
                val sub1 = Subunit(id = "sub-1", groupId = "group-1", name = "Couple", memberIds = listOf("user-1"))
                val sub2 = Subunit(id = "sub-2", groupId = "group-1", name = "Friends", memberIds = listOf("user-2"))
                val configWithSubunits = testConfig.copy(subunits = listOf(sub1, sub2))
                every { authenticationService.currentUserId() } returns "user-1"
                handler.bind(uiState, actions, this)

                handler.applyConfig("group-1", configWithSubunits)

                val user2Subunits = handler.filterSubunitsForMember("user-2")
                assertEquals(1, user2Subunits.size)
                assertEquals("sub-2", user2Subunits.single().id)
                assertTrue(handler.filterSubunitsForMember("user-3").isEmpty())
            }

        @Test
        fun `clears cached subunits when switching to a group with no subunits`() = runTest {
            val sub1 = Subunit(id = "sub-1", groupId = "group-1", name = "Couple", memberIds = listOf("user-1"))
            val group1Config = testConfig.copy(subunits = listOf(sub1))
            val group2Config = testConfig.copy(
                group = testGroup.copy(id = "group-2"),
                subunits = emptyList()
            )
            coEvery { getGroupExpenseConfigUseCase("group-1", any()) } returns Result.success(group1Config)
            coEvery { getGroupExpenseConfigUseCase("group-2", any()) } returns Result.success(group2Config)
            every { authenticationService.currentUserId() } returns "user-1"
            handler.bind(uiState, actions, this)

            handler.suspendLoadGroupConfig("group-1")
            assertEquals(1, handler.filterSubunitsForMember("user-1").size)

            handler.suspendLoadGroupConfig("group-2")
            assertTrue(handler.filterSubunitsForMember("user-1").isEmpty())
        }
    }
}

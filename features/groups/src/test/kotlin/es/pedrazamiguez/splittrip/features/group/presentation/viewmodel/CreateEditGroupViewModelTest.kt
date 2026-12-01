package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewType
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.exception.CannotRemoveMemberException
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.EmailValidationService
import es.pedrazamiguez.splittrip.domain.service.GroupImageStorageService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.GatedLimit
import es.pedrazamiguez.splittrip.domain.service.featuregate.LimitResult
import es.pedrazamiguez.splittrip.domain.service.featuregate.MediaUploadQuota
import es.pedrazamiguez.splittrip.domain.service.impl.EmailValidationServiceImpl
import es.pedrazamiguez.splittrip.domain.usecase.currency.GetSupportedCurrenciesUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.AddGroupMembersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.CreateGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupCurrenciesInUseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetNonRemovableGroupMembersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetUserGroupsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.RemoveGroupMemberUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.UpdateGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetSelectedGroupIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetUserDefaultCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetSelectedGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.SearchUsersByEmailUseCase
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.GroupUiMapper
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.action.CreateEditGroupUiAction
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.CreateEditGroupUiEvent
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupImageEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupMemberEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupNavigationEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupSubmitEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupStep
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.math.BigDecimal
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateEditGroupViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var getGroupByIdUseCase: GetGroupByIdUseCase
    private lateinit var createGroupUseCase: CreateGroupUseCase
    private lateinit var updateGroupUseCase: UpdateGroupUseCase
    private lateinit var addGroupMembersUseCase: AddGroupMembersUseCase
    private lateinit var removeGroupMemberUseCase: RemoveGroupMemberUseCase
    private lateinit var getGroupCurrenciesInUseUseCase: GetGroupCurrenciesInUseUseCase
    private lateinit var getNonRemovableGroupMembersUseCase: GetNonRemovableGroupMembersUseCase
    private lateinit var setSelectedGroupUseCase: SetSelectedGroupUseCase
    private lateinit var getSelectedGroupIdUseCase: GetSelectedGroupIdUseCase
    private lateinit var getUserGroupsFlowUseCase: GetUserGroupsFlowUseCase
    private lateinit var featureGateService: FeatureGateService
    private lateinit var getSupportedCurrenciesUseCase: GetSupportedCurrenciesUseCase
    private lateinit var getUserDefaultCurrencyUseCase: GetUserDefaultCurrencyUseCase
    private lateinit var searchUsersByEmailUseCase: SearchUsersByEmailUseCase
    private lateinit var emailValidationService: EmailValidationService
    private lateinit var getMemberProfilesUseCase: GetMemberProfilesUseCase
    private lateinit var groupUiMapper: GroupUiMapper
    private lateinit var groupImageStorageService: GroupImageStorageService
    private lateinit var telemetryTracker: TelemetryTracker
    private lateinit var appConfigService: AppConfigService
    private lateinit var authenticationService: AuthenticationService
    private lateinit var viewModel: CreateEditGroupViewModel

    private val currentTestUserId = "creator-user-id"
    private val currentTestUserEmail = "creator@example.com"

    private val testUser1 = User(userId = "user-1", email = "alice@example.com", displayName = "Alice")
    private val testUser2 = User(userId = "user-2", email = "bob@example.com", displayName = "Bob")

    private val testGroupId = "group-123"
    private val testGroup = Group(
        id = testGroupId,
        name = "Japan Trip",
        description = "Trip to Japan",
        currency = "JPY",
        extraCurrencies = listOf("USD")
    )
    private val currencyUiModelJPY = CurrencyUiModel("JPY", "JPY - ¥", 0, "Japanese Yen", "Yen")
    private val currencyUiModelUSD = CurrencyUiModel("USD", "USD - $", 2, "US Dollar", "Dolar")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        getGroupByIdUseCase = mockk(relaxed = true)
        createGroupUseCase = mockk(relaxed = true)
        updateGroupUseCase = mockk(relaxed = true)
        addGroupMembersUseCase = mockk(relaxed = true)
        removeGroupMemberUseCase = mockk(relaxed = true)
        getGroupCurrenciesInUseUseCase = mockk(relaxed = true)
        getNonRemovableGroupMembersUseCase = mockk(relaxed = true)
        coEvery { getGroupCurrenciesInUseUseCase(any()) } returns emptySet()
        coEvery { getNonRemovableGroupMembersUseCase(any()) } returns emptyMap()
        setSelectedGroupUseCase = mockk(relaxed = true)
        getSelectedGroupIdUseCase = mockk(relaxed = true) {
            every { this@mockk.invoke() } returns flowOf(null)
        }
        getUserGroupsFlowUseCase = mockk(relaxed = true)
        featureGateService = mockk(relaxed = true)
        getSupportedCurrenciesUseCase = mockk(relaxed = true)
        getUserDefaultCurrencyUseCase = mockk(relaxed = true)
        searchUsersByEmailUseCase = mockk(relaxed = true)
        getMemberProfilesUseCase = mockk(relaxed = true)
        groupUiMapper = mockk(relaxed = true)
        groupImageStorageService = mockk(relaxed = true)
        telemetryTracker = mockk(relaxed = true)
        emailValidationService = EmailValidationServiceImpl()
        appConfigService = mockk(relaxed = true) {
            every { defaultCurrencyCode } returns MutableStateFlow("EUR")
            every { maxMembersPerGroupFree } returns MutableStateFlow(4)
            every { maxMembersPerGroupPro } returns MutableStateFlow(20)
        }
        authenticationService = mockk(relaxed = true)
        every { authenticationService.currentUserId() } returns currentTestUserId
        every { authenticationService.currentUserEmail() } returns currentTestUserEmail

        every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
        every { getUserGroupsFlowUseCase() } returns flowOf(emptyList())
        every { featureGateService.isFeatureEnabled(any(), any()) } returns flowOf(true)
        every { featureGateService.observeMediaUploadQuota() } returns flowOf(
            MediaUploadQuota(usedUploads = 0, monthlyFreeLimit = 5, isProTier = false)
        )
        every { featureGateService.isActingUserPro() } returns flowOf(false)
        coEvery { featureGateService.checkLimit(any(), any(), any()) } returns flowOf(LimitResult.Allowed)
        coEvery { getSupportedCurrenciesUseCase() } returns Result.success(emptyList())
        every { groupUiMapper.toCurrencyUiModels(any()) } returns
            persistentListOf(currencyUiModelJPY, currencyUiModelUSD)
        coEvery { getGroupByIdUseCase(testGroupId) } returns testGroup

        viewModel = createViewModel()
    }

    private fun createViewModel(): CreateEditGroupViewModel {
        val navigationEventHandler = CreateEditGroupNavigationEventHandlerImpl()
        val imageEventHandler = CreateEditGroupImageEventHandlerImpl(
            groupImageStorageService,
            featureGateService,
            telemetryTracker
        )
        val submitEventHandler = CreateEditGroupSubmitEventHandlerImpl(
            createGroupUseCase = createGroupUseCase,
            updateGroupUseCase = updateGroupUseCase,
            getUserGroupsFlowUseCase = getUserGroupsFlowUseCase,
            featureGateService = featureGateService,
            telemetryTracker = telemetryTracker,
            appConfigService = appConfigService,
            addGroupMembersUseCase = addGroupMembersUseCase,
            removeGroupMemberUseCase = removeGroupMemberUseCase,
            getNonRemovableGroupMembersUseCase = getNonRemovableGroupMembersUseCase,
            setSelectedGroupUseCase = setSelectedGroupUseCase,
            getSelectedGroupIdUseCase = getSelectedGroupIdUseCase,
            authenticationService = authenticationService
        )
        val createEditGroupMemberEventHandler = CreateEditGroupMemberEventHandlerImpl(
            searchUsersByEmailUseCase = searchUsersByEmailUseCase,
            emailValidationService = emailValidationService,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            authenticationService = authenticationService,
            telemetryTracker = telemetryTracker
        )
        return CreateEditGroupViewModel(
            navigationEventHandler = navigationEventHandler,
            imageEventHandler = imageEventHandler,
            submitEventHandler = submitEventHandler,
            createEditGroupMemberEventHandler = createEditGroupMemberEventHandler,
            getGroupByIdUseCase = getGroupByIdUseCase,
            getSupportedCurrenciesUseCase = getSupportedCurrenciesUseCase,
            getUserDefaultCurrencyUseCase = getUserDefaultCurrencyUseCase,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            groupUiMapper = groupUiMapper,
            featureGateService = featureGateService,
            appConfigService = appConfigService,
            authenticationService = authenticationService,
            getUserGroupsFlowUseCase = getUserGroupsFlowUseCase,
            getGroupCurrenciesInUseUseCase = getGroupCurrenciesInUseUseCase,
            getNonRemovableGroupMembersUseCase = getNonRemovableGroupMembersUseCase,
            telemetryTracker = telemetryTracker,
            defaultDispatcher = testDispatcher
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun onEvent(event: CreateEditGroupUiEvent) {
        viewModel.onEvent(event) {}
    }

    @Nested
    inner class CreateMode {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `initial state shows create mode steps`() = runTest(testDispatcher) {
            advanceUntilIdle()
            val state = viewModel.uiState.value
            assertFalse(state.isEditMode)
            assertTrue(
                state.steps.contains(
                    CreateEditGroupStep.MEMBERS
                )
            )
        }

        @Test
        fun `MemberSelected adds user to selectedMembers`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser1))
            assertEquals(1, viewModel.uiState.value.selectedMembers.size)
            assertEquals("user-1", viewModel.uiState.value.selectedMembers[0].userId)
        }

        @Test
        fun `passes selected member userIds to CreateGroupUseCase`() = runTest(testDispatcher) {
            val groupSlot = slot<Group>()
            coEvery { createGroupUseCase(capture(groupSlot), any()) } returns Result.success("group-id")

            onEvent(CreateEditGroupUiEvent.NameChanged("Trip"))
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser1))
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser2))

            viewModel.onEvent(CreateEditGroupUiEvent.Submit) {}
            advanceUntilIdle()

            val capturedGroup = groupSlot.captured
            assertTrue("user-1" in capturedGroup.members)
            assertTrue("user-2" in capturedGroup.members)
            assertEquals(2, capturedGroup.members.size)
        }
    }

    @Nested
    inner class EditMode {

        @BeforeEach
        fun initEdit() {
            viewModel.init(testGroupId)
        }

        @Test
        fun `loads group and currency information on initialization`() = runTest(testDispatcher) {
            advanceUntilIdle()
            val state = viewModel.uiState.value
            assertTrue(state.isEditMode)
            assertEquals("Japan Trip", state.groupName)
            assertEquals("Trip to Japan", state.groupDescription)
            assertTrue(
                state.steps.contains(
                    CreateEditGroupStep.MEMBERS
                )
            )
        }

        @Test
        fun `enables cover upload when media upload quota has remaining uploads`() = runTest(testDispatcher) {
            every { featureGateService.observeMediaUploadQuota() } returns flowOf(
                MediaUploadQuota(usedUploads = 4, monthlyFreeLimit = 5, isProTier = false)
            )
            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isCoverUploadEnabled)
        }

        @Test
        fun `disables cover upload when media upload quota is exhausted`() = runTest(testDispatcher) {
            every { featureGateService.observeMediaUploadQuota() } returns flowOf(
                MediaUploadQuota(usedUploads = 5, monthlyFreeLimit = 5, isProTier = false)
            )
            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isCoverUploadEnabled)
        }

        @Test
        fun `dispatches update on save submit`() = runTest(testDispatcher) {
            coEvery { updateGroupUseCase(any()) } returns Result.success(Unit)
            advanceUntilIdle()

            onEvent(CreateEditGroupUiEvent.NameChanged("Updated Trip"))
            viewModel.onEvent(CreateEditGroupUiEvent.Submit) {}
            advanceUntilIdle()

            coVerify(exactly = 1) {
                updateGroupUseCase(
                    match {
                        it.id == testGroupId && it.name == "Updated Trip"
                    }
                )
            }
        }

        @Test
        fun `init in edit mode populates currenciesInUse and nonRemovableMembers`() = runTest(testDispatcher) {
            val nonRemovable = mapOf("user-1" to CannotRemoveMemberException.Reason.NON_ZERO_BALANCE)
            coEvery { getGroupCurrenciesInUseUseCase(testGroupId) } returns setOf("JPY", "USD")
            coEvery { getNonRemovableGroupMembersUseCase(testGroupId) } returns nonRemovable

            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            assertEquals(setOf("JPY", "USD"), vm.uiState.value.currenciesInUse)
            assertEquals(nonRemovable, vm.uiState.value.nonRemovableMembers)
        }

        @Test
        fun `ExtraCurrencyToggled blocks removing currency in use and emits ShowError`() = runTest(testDispatcher) {
            coEvery { getGroupCurrenciesInUseUseCase(testGroupId) } returns setOf("JPY", "USD")

            val vm = createViewModel()
            val actions = mutableListOf<CreateEditGroupUiAction>()
            val job = launch { vm.actions.collect { actions.add(it) } }
            vm.init(testGroupId)
            advanceUntilIdle()

            vm.onEvent(CreateEditGroupUiEvent.ExtraCurrencyToggled("USD")) {}
            advanceUntilIdle()

            assertTrue(vm.uiState.value.extraCurrencies.contains(currencyUiModelUSD))
            assertTrue(
                actions.any {
                    it == CreateEditGroupUiAction.ShowError(
                        UiText.StringResource(R.string.group_remove_currency_error_in_use, "USD")
                    )
                }
            )
            job.cancel()
        }

        @Test
        fun `ExtraCurrencyToggled allows removing unused extra currency in edit mode`() = runTest(testDispatcher) {
            coEvery { getGroupCurrenciesInUseUseCase(testGroupId) } returns setOf("JPY")

            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            vm.onEvent(CreateEditGroupUiEvent.ExtraCurrencyToggled("USD")) {}
            advanceUntilIdle()

            assertFalse(vm.uiState.value.extraCurrencies.contains(currencyUiModelUSD))
        }

        @Test
        fun `CurrencySelected preserves previous default currency in extraCurrencies when in use`() =
            runTest(testDispatcher) {
                coEvery {
                    getGroupByIdUseCase(testGroupId)
                } returns testGroup.copy(currency = "JPY", extraCurrencies = emptyList())
                coEvery { getGroupCurrenciesInUseUseCase(testGroupId) } returns setOf("JPY")

                val vm = createViewModel()
                vm.init(testGroupId)
                advanceUntilIdle()

                vm.onEvent(CreateEditGroupUiEvent.CurrencySelected("USD")) {}
                advanceUntilIdle()

                assertEquals(currencyUiModelUSD, vm.uiState.value.selectedCurrency)
                assertTrue(vm.uiState.value.extraCurrencies.contains(currencyUiModelJPY))
            }

        @Test
        fun `MemberRemoved blocks removing member with NON_ZERO_BALANCE and emits ShowError`() =
            runTest(testDispatcher) {
                coEvery {
                    getGroupByIdUseCase(testGroupId)
                } returns testGroup.copy(members = listOf("user-1", "user-2"))
                coEvery {
                    getMemberProfilesUseCase(listOf("user-1", "user-2"))
                } returns mapOf("user-1" to testUser1, "user-2" to testUser2)
                coEvery {
                    getNonRemovableGroupMembersUseCase(testGroupId)
                } returns mapOf("user-1" to CannotRemoveMemberException.Reason.NON_ZERO_BALANCE)

                val vm = createViewModel()
                val actions = mutableListOf<CreateEditGroupUiAction>()
                val job = launch { vm.actions.collect { actions.add(it) } }
                vm.init(testGroupId)
                advanceUntilIdle()

                vm.onEvent(CreateEditGroupUiEvent.MemberRemoved(testUser1)) {}
                advanceUntilIdle()

                assertTrue(vm.uiState.value.selectedMembers.any { it.userId == "user-1" })
                assertTrue(
                    actions.any {
                        it == CreateEditGroupUiAction.ShowError(
                            UiText.StringResource(R.string.group_remove_member_error_balance)
                        )
                    }
                )
                job.cancel()
            }

        @Test
        fun `MemberRemoved blocks removing creator and emits ShowError`() = runTest(testDispatcher) {
            coEvery {
                getGroupByIdUseCase(testGroupId)
            } returns testGroup.copy(members = listOf("user-1", "user-2"))
            coEvery {
                getMemberProfilesUseCase(listOf("user-1", "user-2"))
            } returns mapOf("user-1" to testUser1, "user-2" to testUser2)
            coEvery {
                getNonRemovableGroupMembersUseCase(testGroupId)
            } returns mapOf("user-1" to CannotRemoveMemberException.Reason.IS_CREATOR)

            val vm = createViewModel()
            val actions = mutableListOf<CreateEditGroupUiAction>()
            val job = launch { vm.actions.collect { actions.add(it) } }
            vm.init(testGroupId)
            advanceUntilIdle()

            vm.onEvent(CreateEditGroupUiEvent.MemberRemoved(testUser1)) {}
            advanceUntilIdle()

            assertTrue(vm.uiState.value.selectedMembers.any { it.userId == "user-1" })
            assertTrue(
                actions.any {
                    it == CreateEditGroupUiAction.ShowError(
                        UiText.StringResource(R.string.group_remove_member_error_admin)
                    )
                }
            )
            job.cancel()
        }

        @Test
        fun `MemberRemoved removes member with zero balance not in nonRemovableMembers`() = runTest(testDispatcher) {
            coEvery {
                getGroupByIdUseCase(testGroupId)
            } returns testGroup.copy(members = listOf("user-1", "user-2"))
            coEvery {
                getMemberProfilesUseCase(listOf("user-1", "user-2"))
            } returns mapOf("user-1" to testUser1, "user-2" to testUser2)
            coEvery {
                getNonRemovableGroupMembersUseCase(testGroupId)
            } returns mapOf("user-1" to CannotRemoveMemberException.Reason.IS_CREATOR)

            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            vm.onEvent(CreateEditGroupUiEvent.MemberRemoved(testUser2)) {}
            advanceUntilIdle()

            assertFalse(vm.uiState.value.selectedMembers.any { it.userId == "user-2" })
            assertTrue(vm.uiState.value.selectedMembers.any { it.userId == "user-1" })
        }

        @Test
        fun `init in edit mode falls back to empty guards when guard use cases fail`() = runTest(testDispatcher) {
            coEvery { getGroupCurrenciesInUseUseCase(testGroupId) } throws RuntimeException("DB error")
            coEvery { getNonRemovableGroupMembersUseCase(testGroupId) } throws RuntimeException("Balance error")

            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isEditMode)
            assertTrue(vm.uiState.value.currenciesInUse.isEmpty())
            assertTrue(vm.uiState.value.nonRemovableMembers.isEmpty())
        }

        @Test
        fun `CurrencySelected does not add previous default currency to extraCurrencies when not in use`() =
            runTest(testDispatcher) {
                coEvery {
                    getGroupByIdUseCase(testGroupId)
                } returns testGroup.copy(currency = "JPY", extraCurrencies = emptyList())
                coEvery { getGroupCurrenciesInUseUseCase(testGroupId) } returns emptySet()

                val vm = createViewModel()
                vm.init(testGroupId)
                advanceUntilIdle()

                vm.onEvent(CreateEditGroupUiEvent.CurrencySelected("USD")) {}
                advanceUntilIdle()

                assertEquals(currencyUiModelUSD, vm.uiState.value.selectedCurrency)
                assertFalse(vm.uiState.value.extraCurrencies.contains(currencyUiModelJPY))
            }

        @Test
        fun `MemberRemoved blocks removing the last remaining member in edit mode and emits ShowError`() =
            runTest(testDispatcher) {
                coEvery {
                    getGroupByIdUseCase(testGroupId)
                } returns testGroup.copy(members = listOf("user-1", "user-2"))
                coEvery {
                    getMemberProfilesUseCase(listOf("user-1", "user-2"))
                } returns mapOf("user-1" to testUser1, "user-2" to testUser2)
                coEvery { getNonRemovableGroupMembersUseCase(testGroupId) } returns emptyMap()

                val vm = createViewModel()
                val actions = mutableListOf<CreateEditGroupUiAction>()
                val job = launch { vm.actions.collect { actions.add(it) } }
                vm.init(testGroupId)
                advanceUntilIdle()

                vm.onEvent(CreateEditGroupUiEvent.MemberRemoved(testUser1)) {}
                vm.onEvent(CreateEditGroupUiEvent.MemberRemoved(testUser2)) {}
                advanceUntilIdle()

                assertEquals(listOf(testUser2), vm.uiState.value.selectedMembers.toList())
                assertTrue(
                    actions.any {
                        it == CreateEditGroupUiAction.ShowError(
                            UiText.StringResource(R.string.group_remove_member_error_last_member)
                        )
                    }
                )
                job.cancel()
            }
    }

    @Nested
    inner class WizardNavigation {

        @BeforeEach
        fun initWizard() {
            viewModel.init(null)
        }

        @Test
        fun `NextStep advances to the next step`() = runTest(testDispatcher) {
            advanceUntilIdle()
            val initialStep = viewModel.uiState.value.currentStep

            onEvent(CreateEditGroupUiEvent.NameChanged("Summer Trip"))
            onEvent(CreateEditGroupUiEvent.NextStep)

            val newStep = viewModel.uiState.value.currentStep
            assertTrue(newStep != initialStep)
            assertEquals(CreateEditGroupStep.CONTEXT, newStep)
        }

        @Test
        fun `NextStep on INFO with blank groupName keeps step at INFO and marks isNameValid false`() =
            runTest(testDispatcher) {
                advanceUntilIdle()
                assertEquals(CreateEditGroupStep.INFO, viewModel.uiState.value.currentStep)
                assertTrue(viewModel.uiState.value.isNameValid)

                onEvent(CreateEditGroupUiEvent.NextStep)

                assertEquals(CreateEditGroupStep.INFO, viewModel.uiState.value.currentStep)
                assertFalse(viewModel.uiState.value.isNameValid)
            }

        @Test
        fun `NextStep advances to CONTEXT after entering a valid groupName following validation failure`() =
            runTest(testDispatcher) {
                advanceUntilIdle()
                onEvent(CreateEditGroupUiEvent.NextStep)
                assertEquals(CreateEditGroupStep.INFO, viewModel.uiState.value.currentStep)
                assertFalse(viewModel.uiState.value.isNameValid)

                onEvent(CreateEditGroupUiEvent.NameChanged("Summer Trip"))
                assertTrue(viewModel.uiState.value.isNameValid)

                onEvent(CreateEditGroupUiEvent.NextStep)
                assertEquals(CreateEditGroupStep.CONTEXT, viewModel.uiState.value.currentStep)
            }

        @Test
        fun `JumpToStep navigates to the target step`() = runTest(testDispatcher) {
            advanceUntilIdle()
            onEvent(CreateEditGroupUiEvent.NameChanged("Summer Trip"))
            onEvent(CreateEditGroupUiEvent.NextStep)
            onEvent(CreateEditGroupUiEvent.NextStep)
            val steps = viewModel.uiState.value.steps
            assertEquals(2, steps.indexOf(viewModel.uiState.value.currentStep))

            onEvent(CreateEditGroupUiEvent.JumpToStep(0))

            assertEquals(steps[0], viewModel.uiState.value.currentStep)
        }

        @Test
        fun `JumpToStep allows forward jump when editing existing group`() = runTest(testDispatcher) {
            val vm = createViewModel()
            vm.init(testGroupId)
            advanceUntilIdle()

            val steps = vm.uiState.value.steps
            assertEquals(CreateEditGroupStep.INFO, vm.uiState.value.currentStep)

            vm.onEvent(CreateEditGroupUiEvent.JumpToStep(steps.lastIndex)) {}

            assertEquals(steps.last(), vm.uiState.value.currentStep)
        }

        @Test
        fun `JumpToStep ignores forward jump when creating a new group`() = runTest(testDispatcher) {
            advanceUntilIdle()
            val initialStep = viewModel.uiState.value.currentStep
            assertEquals(CreateEditGroupStep.INFO, initialStep)

            onEvent(CreateEditGroupUiEvent.JumpToStep(2))

            assertEquals(CreateEditGroupStep.INFO, viewModel.uiState.value.currentStep)
        }
    }

    @Nested
    inner class FieldEditingEvents {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `NameChanged updates groupName in state`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.NameChanged("My Trip"))
            assertEquals("My Trip", viewModel.uiState.value.groupName)
        }

        @Test
        fun `NameChanged with blank name sets isNameValid false`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.NameChanged(""))
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isNameValid)
        }

        @Test
        fun `NameChanged with non-blank name sets isNameValid true`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.NameChanged("Valid"))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isNameValid)
        }

        @Test
        fun `DescriptionChanged updates groupDescription in state`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.DescriptionChanged("A description"))
            assertEquals("A description", viewModel.uiState.value.groupDescription)
        }
    }

    @Nested
    inner class CurrencyEvents {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `CurrencySelected updates selectedCurrency`() = runTest(testDispatcher) {
            advanceUntilIdle()
            onEvent(CreateEditGroupUiEvent.CurrencySelected(currencyUiModelJPY.code))
            assertEquals(currencyUiModelJPY, viewModel.uiState.value.selectedCurrency)
        }

        @Test
        fun `ExtraCurrencyToggled adds a currency to extraCurrencies`() = runTest(testDispatcher) {
            advanceUntilIdle()
            onEvent(CreateEditGroupUiEvent.ExtraCurrencyToggled(currencyUiModelUSD.code))
            assertTrue(viewModel.uiState.value.extraCurrencies.contains(currencyUiModelUSD))
        }

        @Test
        fun `ExtraCurrencyToggled removes already-added currency`() = runTest(testDispatcher) {
            advanceUntilIdle()
            onEvent(CreateEditGroupUiEvent.ExtraCurrencyToggled(currencyUiModelUSD.code))
            onEvent(CreateEditGroupUiEvent.ExtraCurrencyToggled(currencyUiModelUSD.code))
            assertFalse(viewModel.uiState.value.extraCurrencies.contains(currencyUiModelUSD))
        }
    }

    @Nested
    inner class MemberManagement {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `MemberRemoved removes user from selectedMembers`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser1))
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser2))
            assertEquals(2, viewModel.uiState.value.selectedMembers.size)

            onEvent(CreateEditGroupUiEvent.MemberRemoved(testUser1))
            assertEquals(1, viewModel.uiState.value.selectedMembers.size)
            assertEquals("user-2", viewModel.uiState.value.selectedMembers[0].userId)
        }

        @Test
        fun `MemberSelected does not add duplicate members`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser1))
            onEvent(CreateEditGroupUiEvent.MemberSelected(testUser1))
            assertEquals(1, viewModel.uiState.value.selectedMembers.size)
        }

        @Test
        fun `MemberSelected with current user id is ignored and not added`() = runTest(testDispatcher) {
            onEvent(
                CreateEditGroupUiEvent.MemberSelected(
                    User(userId = currentTestUserId, email = "other@example.com")
                )
            )
            assertTrue(viewModel.uiState.value.selectedMembers.isEmpty())
        }

        @Test
        fun `MemberSelected with current user equivalent email is ignored and not added`() = runTest(testDispatcher) {
            onEvent(
                CreateEditGroupUiEvent.MemberSelected(
                    User(userId = "other-id", email = currentTestUserEmail)
                )
            )
            assertTrue(viewModel.uiState.value.selectedMembers.isEmpty())
        }

        @Test
        fun `UnregisteredMemberDisplayNameChanged updates name for pending member`() = runTest(testDispatcher) {
            val pendingUser = User(userId = "p-1", email = "pending@test.com", isPending = true)
            onEvent(CreateEditGroupUiEvent.MemberSelected(pendingUser))
            onEvent(CreateEditGroupUiEvent.UnregisteredMemberDisplayNameChanged("p-1", "John"))
            assertEquals(
                "John",
                viewModel.uiState.value.selectedMembers
                    .find { it.userId == "p-1" }?.displayName
            )
        }
    }

    @Nested
    inner class ImageManagement {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `cleans temp images on init`() = runTest(testDispatcher) {
            advanceUntilIdle()
            coVerify(exactly = 1) { groupImageStorageService.cleanTempGroupImages() }
        }

        @Test
        fun `GroupImagePicked saves temp image and updates state`() = runTest(testDispatcher) {
            val pickedUri = "content://picker/image.jpg"
            val tempUri = "file:///temp/group_temp_123.webp"
            coEvery { groupImageStorageService.saveTempGroupImage(pickedUri) } returns tempUri

            onEvent(CreateEditGroupUiEvent.GroupImagePicked(pickedUri))
            advanceUntilIdle()

            coVerify(exactly = 1) { groupImageStorageService.saveTempGroupImage(pickedUri) }
            assertEquals(tempUri, viewModel.uiState.value.localGroupImagePath)
        }

        @Test
        fun `GroupImageRemoved clears image path`() = runTest(testDispatcher) {
            coEvery { groupImageStorageService.saveTempGroupImage(any()) } returns "file:///temp/img.webp"
            onEvent(CreateEditGroupUiEvent.GroupImagePicked("content://img.jpg"))
            advanceUntilIdle()

            onEvent(CreateEditGroupUiEvent.GroupImageRemoved)
            assertFalse(viewModel.uiState.value.localGroupImagePath?.isNotEmpty() == true)
        }

        @Test
        fun `ShowImageSourceSheet shows and hides the sheet`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.ShowImageSourceSheet(true))
            assertTrue(viewModel.uiState.value.showImageSourceSheet)

            onEvent(CreateEditGroupUiEvent.ShowImageSourceSheet(false))
            assertFalse(viewModel.uiState.value.showImageSourceSheet)
        }
    }

    @Nested
    inner class MemberSearch {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `MemberSearchQueryChanged with invalid email clears search results`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("not-an-email"))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.memberSearchResults.isEmpty())
            coVerify(exactly = 0) { searchUsersByEmailUseCase(any()) }
        }

        @Test
        fun `MemberSearchQueryChanged with valid email calls use case after debounce`() = runTest(testDispatcher) {
            val userList = listOf(testUser1)
            coEvery { searchUsersByEmailUseCase("alice@example.com") } returns Result.success(userList)

            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("alice@example.com"))
            advanceUntilIdle()

            coVerify(atLeast = 1) { searchUsersByEmailUseCase("alice@example.com") }
        }

        @Test
        fun `MemberSearchQueryChanged with empty query clears results`() = runTest(testDispatcher) {
            coEvery { searchUsersByEmailUseCase(any()) } returns Result.success(listOf(testUser1))
            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("alice@example.com"))
            advanceUntilIdle()

            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged(""))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.memberSearchResults.isEmpty())
        }

        @Test
        fun `MemberSearchQueryChanged with matching current user email returns empty list`() = runTest(
            testDispatcher
        ) {
            coEvery { searchUsersByEmailUseCase(currentTestUserEmail) } returns Result.success(emptyList())

            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged(currentTestUserEmail))
            advanceUntilIdle()

            val results = viewModel.uiState.value.memberSearchResults
            assertTrue(results.isEmpty())
        }

        @Test
        fun `MemberSearchQueryChanged with registered current user filters current user out`() = runTest(
            testDispatcher
        ) {
            val registeredCurrentUser = User(userId = currentTestUserId, email = currentTestUserEmail)
            coEvery {
                searchUsersByEmailUseCase(currentTestUserEmail)
            } returns Result.success(listOf(registeredCurrentUser))

            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged(currentTestUserEmail))
            advanceUntilIdle()

            val results = viewModel.uiState.value.memberSearchResults
            assertTrue(results.isEmpty())
        }

        @Test
        fun `MemberSearchQueryChanged with registered user matching current user equivalent email filters user out`() =
            runTest(testDispatcher) {
                every { authenticationService.currentUserEmail() } returns "pedraza.miguez@gmail.com"
                viewModel = createViewModel()
                viewModel.init(null)
                advanceUntilIdle()

                val registeredEquivalentUser = User(userId = "other-id", email = "pedrazamiguez@gmail.com")
                coEvery {
                    searchUsersByEmailUseCase("pedrazamiguez@gmail.com")
                } returns Result.success(listOf(registeredEquivalentUser))

                onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("pedrazamiguez@gmail.com"))
                advanceUntilIdle()

                val results = viewModel.uiState.value.memberSearchResults
                assertTrue(results.isEmpty())
            }

        @Test
        fun `MemberSearchQueryChanged with equivalent Gmail address of current user returns empty list`() = runTest(
            testDispatcher
        ) {
            every { authenticationService.currentUserEmail() } returns "pedraza.miguez@gmail.com"
            viewModel = createViewModel()
            viewModel.init(null)
            advanceUntilIdle()

            coEvery { searchUsersByEmailUseCase("pedrazamiguez@gmail.com") } returns Result.success(emptyList())

            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("pedrazamiguez@gmail.com"))
            advanceUntilIdle()

            val results = viewModel.uiState.value.memberSearchResults
            assertTrue(results.isEmpty())
        }

        @Test
        fun `MemberSearchQueryChanged with valid email but no registered users creates pending user`() = runTest(
            testDispatcher
        ) {
            coEvery { searchUsersByEmailUseCase("new@example.com") } returns Result.success(emptyList())

            onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("new@example.com"))
            advanceUntilIdle()

            val results = viewModel.uiState.value.memberSearchResults
            assertEquals(1, results.size)
            assertTrue(results[0].isPending)
            assertEquals("new@example.com", results[0].email)
        }

        @Test
        fun `MemberSearchQueryChanged with valid email and pending selected returns empty`() =
            runTest(testDispatcher) {
                coEvery { searchUsersByEmailUseCase("new@example.com") } returns Result.success(emptyList())

                val normalizedEmail = User.normalizeEmail("new@example.com")
                val pendingUserId = User.generatePendingUserId(normalizedEmail)
                val pendingUser = User(userId = pendingUserId, email = normalizedEmail, isPending = true)

                // Select it first
                onEvent(CreateEditGroupUiEvent.MemberSelected(pendingUser))

                onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("new@example.com"))
                advanceUntilIdle()

                val results = viewModel.uiState.value.memberSearchResults
                assertTrue(results.isEmpty())
            }

        @Test
        fun `MemberSearchQueryChanged when search fails clears results`() =
            runTest(testDispatcher) {
                coEvery { searchUsersByEmailUseCase("alice@example.com") } returns
                    Result.failure(Exception("Network error"))

                onEvent(CreateEditGroupUiEvent.MemberSearchQueryChanged("alice@example.com"))
                advanceUntilIdle()

                val state = viewModel.uiState.value
                assertTrue(state.memberSearchResults.isEmpty())
                assertFalse(state.isSearchingMembers)
            }
    }

    @Nested
    inner class MemberScanning {

        @BeforeEach
        fun initCreate() {
            viewModel.init(null)
        }

        @Test
        fun `MemberScanned adds partial user immediately`() = runTest(testDispatcher) {
            onEvent(CreateEditGroupUiEvent.MemberScanned("user-scan", "scan@example.com"))

            val selected = viewModel.uiState.value.selectedMembers
            assertEquals(1, selected.size)
            assertEquals("user-scan", selected[0].userId)
            assertEquals("scan@example.com", selected[0].email)
            assertEquals(null, selected[0].displayName)
        }

        @Test
        fun `MemberScanned fetches profile and replaces with full user on success`() =
            runTest(testDispatcher) {
                val fullUser = User(userId = "user-scan", email = "scan@example.com", displayName = "Scanned User")
                coEvery { getMemberProfilesUseCase(listOf("user-scan")) } returns mapOf("user-scan" to fullUser)

                onEvent(CreateEditGroupUiEvent.MemberScanned("user-scan", "scan@example.com"))
                advanceUntilIdle()

                val selected = viewModel.uiState.value.selectedMembers
                assertEquals(1, selected.size)
                assertEquals("user-scan", selected[0].userId)
                assertEquals("Scanned User", selected[0].displayName)
            }

        @Test
        fun `MemberScanned keeps partial user if profile fetch fails`() = runTest(testDispatcher) {
            coEvery { getMemberProfilesUseCase(listOf("user-scan")) } throws Exception("Failed to fetch")

            onEvent(CreateEditGroupUiEvent.MemberScanned("user-scan", "scan@example.com"))
            advanceUntilIdle()

            val selected = viewModel.uiState.value.selectedMembers
            assertEquals(1, selected.size)
            assertEquals("user-scan", selected[0].userId)
            assertEquals(null, selected[0].displayName)
        }

        @Test
        fun `MemberScanned does nothing if user already selected`() = runTest(testDispatcher) {
            val fullUser = User(userId = "user-scan", email = "scan@example.com", displayName = "Scanned User")
            onEvent(CreateEditGroupUiEvent.MemberSelected(fullUser))

            onEvent(CreateEditGroupUiEvent.MemberScanned("user-scan", "scan@example.com"))
            advanceUntilIdle()

            val selected = viewModel.uiState.value.selectedMembers
            assertEquals(1, selected.size)
            assertEquals("Scanned User", selected[0].displayName)
            coVerify(exactly = 0) { getMemberProfilesUseCase(any()) }
        }

        @Test
        fun `MemberScanned with current user id does not add member and emits ShowError`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                onEvent(CreateEditGroupUiEvent.MemberScanned(currentTestUserId, "other@example.com"))
                advanceUntilIdle()

                assertTrue(viewModel.uiState.value.selectedMembers.isEmpty())
                assertTrue(
                    actionsList.any {
                        it is CreateEditGroupUiAction.ShowError &&
                            it.message == UiText.StringResource(R.string.group_error_cannot_add_self)
                    }
                )
                coVerify(exactly = 0) { getMemberProfilesUseCase(any()) }
                job.cancel()
            }

        @Test
        fun `MemberScanned with current user email does not add member and emits ShowError`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                onEvent(CreateEditGroupUiEvent.MemberScanned("other-user-id", currentTestUserEmail))
                advanceUntilIdle()

                assertTrue(viewModel.uiState.value.selectedMembers.isEmpty())
                assertTrue(
                    actionsList.any {
                        it is CreateEditGroupUiAction.ShowError &&
                            it.message == UiText.StringResource(R.string.group_error_cannot_add_self)
                    }
                )
                coVerify(exactly = 0) { getMemberProfilesUseCase(any()) }
                job.cancel()
            }

        @Test
        fun `MemberScanned with equivalent Gmail address of current user does not add member and emits ShowError`() =
            runTest(testDispatcher) {
                every { authenticationService.currentUserEmail() } returns "pedraza.miguez@gmail.com"
                viewModel = createViewModel()
                viewModel.init(null)
                advanceUntilIdle()

                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                onEvent(CreateEditGroupUiEvent.MemberScanned("other-user-id", "pedrazamiguez@gmail.com"))
                advanceUntilIdle()

                assertTrue(viewModel.uiState.value.selectedMembers.isEmpty())
                assertTrue(
                    actionsList.any {
                        it is CreateEditGroupUiAction.ShowError &&
                            it.message == UiText.StringResource(R.string.group_error_cannot_add_self)
                    }
                )
                job.cancel()
            }
    }

    @Nested
    inner class InitErrors {

        @Test
        fun `init in edit mode when group loading fails shows error and exits`() =
            runTest(testDispatcher) {
                coEvery { getGroupByIdUseCase(testGroupId) } returns null
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                viewModel.init(testGroupId)
                advanceUntilIdle()

                assertTrue(actionsList.any { it is CreateEditGroupUiAction.ShowError })
                assertTrue(actionsList.any { it is CreateEditGroupUiAction.NavigateBack })
                job.cancel()
            }

        @Test
        fun `init when currency loading fails shows error`() = runTest(testDispatcher) {
            coEvery { getSupportedCurrenciesUseCase() } returns Result.failure(Exception("Load error"))
            val actionsList = mutableListOf<CreateEditGroupUiAction>()
            val job = launch {
                viewModel.actions.collect { actionsList.add(it) }
            }

            viewModel.init(null)
            advanceUntilIdle()

            assertTrue(actionsList.any { it is CreateEditGroupUiAction.ShowError })
            job.cancel()
        }

        @Test
        fun `init in edit mode when profile fetch fails uses fallback`() =
            runTest(testDispatcher) {
                val groupWithMembers = testGroup.copy(members = listOf("user-1", "user-2"))
                coEvery { getGroupByIdUseCase(testGroupId) } returns groupWithMembers

                // Group has members "user-1" and "user-2"
                // Let's return profile only for "user-1"
                coEvery { getMemberProfilesUseCase(listOf("user-1", "user-2")) } returns mapOf(
                    "user-1" to testUser1
                )

                viewModel.init(testGroupId)
                advanceUntilIdle()

                val selected = viewModel.uiState.value.selectedMembers
                assertEquals(2, selected.size)
                val u1 = selected.find { it.userId == "user-1" }
                val u2 = selected.find { it.userId == "user-2" }
                assertEquals("Alice", u1?.displayName)
                assertEquals("", u2?.email) // fallback email is empty
                assertEquals(null, u2?.displayName) // fallback displayName is null
            }
    }

    @Nested
    inner class ProPreview {

        @Test
        fun `onEvent UpgradeClicked clears prompt and emits NavigateToSubscriptions with entrySource`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                // Default fallback when no prompt is set
                viewModel.onEvent(CreateEditGroupUiEvent.UpgradeClicked) {}
                advanceUntilIdle()

                // GROUP_COVER_UPLOAD attribution
                viewModel.onEvent(CreateEditGroupUiEvent.LockedCoverPhotoClicked) {}
                advanceUntilIdle()
                viewModel.onEvent(CreateEditGroupUiEvent.UpgradeClicked) {}
                advanceUntilIdle()

                // GROUP_MEMBER_LIMIT attribution
                viewModel.onEvent(CreateEditGroupUiEvent.MemberCapacityUpsellClicked) {}
                advanceUntilIdle()
                viewModel.onEvent(CreateEditGroupUiEvent.UpgradeClicked) {}
                advanceUntilIdle()

                assertNull(viewModel.uiState.value.proPreviewPrompt)
                assertEquals(
                    listOf(
                        CreateEditGroupUiAction.NavigateToSubscriptions(
                            MonetizationTelemetry.EntrySource.GROUP_CREATION
                        ),
                        CreateEditGroupUiAction.NavigateToSubscriptions(
                            MonetizationTelemetry.EntrySource.GROUP_COVER_UPLOAD
                        ),
                        CreateEditGroupUiAction.NavigateToSubscriptions(
                            MonetizationTelemetry.EntrySource.GROUP_MEMBER_LIMIT
                        )
                    ),
                    actionsList
                )
                job.cancel()
            }

        @Test
        fun `onEvent DismissProPreview clears proPreviewPrompt`() =
            runTest(testDispatcher) {
                viewModel.onEvent(CreateEditGroupUiEvent.LockedCoverPhotoClicked) {}
                advanceUntilIdle()
                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.GROUP_COVER_PHOTO,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_COVER_UPLOAD
                    ),
                    viewModel.uiState.value.proPreviewPrompt
                )

                viewModel.onEvent(CreateEditGroupUiEvent.DismissProPreview) {}
                advanceUntilIdle()

                assertNull(viewModel.uiState.value.proPreviewPrompt)
            }

        @Test
        fun `onEvent DismissProPreview emits NavigateBack when isCreationBlocked is true`() =
            runTest(testDispatcher) {
                every { authenticationService.currentUserId() } returns "user-1"
                every { getUserGroupsFlowUseCase() } returns flowOf(listOf(testGroup.copy(createdBy = "user-1")))
                coEvery {
                    featureGateService.checkLimit(GatedLimit.MAX_OWNED_GROUPS_COUNT, 1)
                } returns flowOf(LimitResult.Blocked(GatedLimit.MAX_OWNED_GROUPS_COUNT, upgradeRequired = true))

                val customVm = createViewModel()
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    customVm.actions.collect { actionsList.add(it) }
                }

                customVm.init(null)
                advanceUntilIdle()

                assertTrue(customVm.uiState.value.isCreationBlocked)
                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.UNLIMITED_GROUPS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_CREATION
                    ),
                    customVm.uiState.value.proPreviewPrompt
                )

                customVm.onEvent(CreateEditGroupUiEvent.DismissProPreview) {}
                advanceUntilIdle()

                assertNull(customVm.uiState.value.proPreviewPrompt)
                assertEquals(
                    listOf(CreateEditGroupUiAction.NavigateBack),
                    actionsList
                )
                job.cancel()
            }

        @Test
        fun `init with null groupId when owned groups limit reached sets UNLIMITED_GROUPS prompt`() =
            runTest(testDispatcher) {
                every { authenticationService.currentUserId() } returns "user-1"
                every { getUserGroupsFlowUseCase() } returns flowOf(listOf(testGroup.copy(createdBy = "user-1")))
                coEvery {
                    featureGateService.checkLimit(GatedLimit.MAX_OWNED_GROUPS_COUNT, 1)
                } returns flowOf(LimitResult.Blocked(GatedLimit.MAX_OWNED_GROUPS_COUNT, upgradeRequired = true))

                val customVm = createViewModel()
                customVm.init(null)
                advanceUntilIdle()

                assertTrue(customVm.uiState.value.isCreationBlocked)
                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.UNLIMITED_GROUPS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_CREATION
                    ),
                    customVm.uiState.value.proPreviewPrompt
                )
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_owned_groups_count",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.GROUP_CREATE_INIT,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
            }

        @Test
        fun `onEvent LockedCoverPhotoClicked sets GROUP_COVER_PHOTO proPreviewPrompt without navigating immediately`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                viewModel.onEvent(CreateEditGroupUiEvent.LockedCoverPhotoClicked) {}
                advanceUntilIdle()

                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.GROUP_COVER_PHOTO,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_COVER_UPLOAD
                    ),
                    viewModel.uiState.value.proPreviewPrompt
                )
                assertTrue(actionsList.none { it is CreateEditGroupUiAction.NavigateToSubscriptions })
                assertTrue(actionsList.none { it is CreateEditGroupUiAction.ShowError })
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "manual_receipt_monthly_attachments",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.GROUP_COVER_LOCKED_PREVIEW,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
                job.cancel()
            }

        @Test
        fun `onEvent MemberCapacityUpsellClicked sets EXPANDED_GROUP_MEMBERS prompt without navigating`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                viewModel.onEvent(CreateEditGroupUiEvent.MemberCapacityUpsellClicked) {}
                advanceUntilIdle()

                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.EXPANDED_GROUP_MEMBERS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_MEMBER_LIMIT
                    ),
                    viewModel.uiState.value.proPreviewPrompt
                )
                assertTrue(actionsList.none { it is CreateEditGroupUiAction.NavigateToSubscriptions })
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_members_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.GROUP_MEMBER_UPSELL,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
                job.cancel()
            }

        @Test
        fun `handleMemberSelected when limit reached sets EXPANDED_GROUP_MEMBERS proPreviewPrompt and tracks gate`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                viewModel.init(null)
                advanceUntilIdle()

                val members = (1..4).map { idx ->
                    User(userId = "user-$idx", email = "user$idx@example.com")
                }
                members.forEach { user ->
                    viewModel.onEvent(CreateEditGroupUiEvent.MemberSelected(user)) {}
                }
                advanceUntilIdle()

                assertEquals(4, viewModel.uiState.value.selectedMembers.size)

                val fifthUser = User(userId = "user-5", email = "user5@example.com")
                viewModel.onEvent(CreateEditGroupUiEvent.MemberSelected(fifthUser)) {}
                advanceUntilIdle()

                assertEquals(4, viewModel.uiState.value.selectedMembers.size)
                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.EXPANDED_GROUP_MEMBERS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_MEMBER_LIMIT
                    ),
                    viewModel.uiState.value.proPreviewPrompt
                )
                assertTrue(actionsList.none { it is CreateEditGroupUiAction.ShowError })
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_members_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.GROUP_MEMBER_SELECT,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
                job.cancel()
            }

        @Test
        fun `handleMemberScanned when limit reached sets EXPANDED_GROUP_MEMBERS proPreviewPrompt and tracks gate`() =
            runTest(testDispatcher) {
                val actionsList = mutableListOf<CreateEditGroupUiAction>()
                val job = launch {
                    viewModel.actions.collect { actionsList.add(it) }
                }

                viewModel.init(null)
                advanceUntilIdle()

                val members = (1..4).map { idx ->
                    User(userId = "user-$idx", email = "user$idx@example.com")
                }
                members.forEach { user ->
                    viewModel.onEvent(CreateEditGroupUiEvent.MemberSelected(user)) {}
                }
                advanceUntilIdle()

                viewModel.onEvent(CreateEditGroupUiEvent.MemberScanned("user-5", "user5@example.com")) {}
                advanceUntilIdle()

                assertEquals(4, viewModel.uiState.value.selectedMembers.size)
                assertEquals(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.EXPANDED_GROUP_MEMBERS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_MEMBER_LIMIT
                    ),
                    viewModel.uiState.value.proPreviewPrompt
                )
                assertTrue(actionsList.none { it is CreateEditGroupUiAction.ShowError })
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_members_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.GROUP_MEMBER_SCAN,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
                job.cancel()
            }
    }

    @Nested
    inner class StepInfoSheetEvents {

        @Test
        fun `initial state has isStepInfoSheetVisible set to false`() = runTest(testDispatcher) {
            assertFalse(viewModel.uiState.value.isStepInfoSheetVisible)
        }

        @Test
        fun `ToggleStepInfoSheet with visible true updates isStepInfoSheetVisible to true`() =
            runTest(testDispatcher) {
                viewModel.onEvent(CreateEditGroupUiEvent.ToggleStepInfoSheet(visible = true)) {}
                advanceUntilIdle()

                assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)
            }

        @Test
        fun `ToggleStepInfoSheet with visible false updates isStepInfoSheetVisible to false`() =
            runTest(testDispatcher) {
                viewModel.onEvent(CreateEditGroupUiEvent.ToggleStepInfoSheet(visible = true)) {}
                advanceUntilIdle()
                assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)

                viewModel.onEvent(CreateEditGroupUiEvent.ToggleStepInfoSheet(visible = false)) {}
                advanceUntilIdle()

                assertFalse(viewModel.uiState.value.isStepInfoSheetVisible)
            }

        @Test
        fun `ToggleStepInfoSheet does not mark form as dirty`() = runTest(testDispatcher) {
            viewModel.init(null)
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isDirty)

            viewModel.onEvent(CreateEditGroupUiEvent.ToggleStepInfoSheet(visible = true)) {}
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)
            assertFalse(viewModel.uiState.value.isDirty)
        }
    }

    @Nested
    inner class GroupContextEvents {

        @Test
        fun `ContextSelected updates groupContext in uiState`() = runTest(testDispatcher) {
            viewModel.init(null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditGroupUiEvent.ContextSelected(GroupContext.EVERYDAY)) {}
            advanceUntilIdle()

            assertEquals(GroupContext.EVERYDAY, viewModel.uiState.value.groupContext)
        }

        @Test
        fun `edit mode hydrates groupContext from loaded group`() = runTest(testDispatcher) {
            coEvery { getGroupByIdUseCase(testGroupId) } returns testGroup.copy(context = GroupContext.EVERYDAY)

            viewModel.init(testGroupId)
            advanceUntilIdle()

            assertEquals(GroupContext.EVERYDAY, viewModel.uiState.value.groupContext)
        }
    }

    @Nested
    inner class GroupBudgetEvents {

        @Test
        fun `BudgetAmountChanged validates blank valid decimal invalid and sub-atomic values`() =
            runTest(testDispatcher) {
                viewModel.init(null)
                advanceUntilIdle()
                viewModel.onEvent(CreateEditGroupUiEvent.CurrencySelected("USD")) {}

                viewModel.onEvent(CreateEditGroupUiEvent.BudgetAmountChanged("")) {}
                assertTrue(viewModel.uiState.value.isBudgetAmountValid)

                viewModel.onEvent(CreateEditGroupUiEvent.BudgetAmountChanged("250.50")) {}
                assertTrue(viewModel.uiState.value.isBudgetAmountValid)

                viewModel.onEvent(CreateEditGroupUiEvent.BudgetAmountChanged("abc")) {}
                assertFalse(viewModel.uiState.value.isBudgetAmountValid)

                viewModel.onEvent(CreateEditGroupUiEvent.BudgetAmountChanged("0.001")) {}
                assertFalse(viewModel.uiState.value.isBudgetAmountValid)
            }

        @Test
        fun `CurrencySelected revalidates budgetAmountInput against new currency decimalDigits`() =
            runTest(testDispatcher) {
                viewModel.init(null)
                advanceUntilIdle()

                viewModel.onEvent(CreateEditGroupUiEvent.CurrencySelected("USD")) {}
                viewModel.onEvent(CreateEditGroupUiEvent.BudgetAmountChanged("0.25")) {}
                assertTrue(viewModel.uiState.value.isBudgetAmountValid)

                viewModel.onEvent(CreateEditGroupUiEvent.CurrencySelected("JPY")) {}
                assertFalse(viewModel.uiState.value.isBudgetAmountValid)
            }

        @Test
        fun `BudgetCycleSelected and edit pre-fill hydrate budget fields`() = runTest(testDispatcher) {
            val budget = BigDecimal("500.00")
            every { groupUiMapper.formatBudgetAmountForInput(budget) } returns "500"
            coEvery { getGroupByIdUseCase(testGroupId) } returns testGroup.copy(
                budgetAmount = budget,
                budgetCycle = BudgetCycle.MONTHLY
            )

            viewModel.init(testGroupId)
            advanceUntilIdle()

            assertEquals("500", viewModel.uiState.value.budgetAmountInput)
            assertEquals(BudgetCycle.MONTHLY, viewModel.uiState.value.budgetCycle)

            viewModel.onEvent(CreateEditGroupUiEvent.BudgetCycleSelected(BudgetCycle.TOTAL_TRIP)) {}
            assertEquals(BudgetCycle.TOTAL_TRIP, viewModel.uiState.value.budgetCycle)
        }
    }
}

package es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewType
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.SubunitShareDistributionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.GatedLimit
import es.pedrazamiguez.splittrip.domain.service.featuregate.LimitResult
import es.pedrazamiguez.splittrip.domain.service.impl.SubunitShareDistributionServiceImpl
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.CreateSubunitUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.GetGroupSubunitsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.UpdateSubunitUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.features.subunit.R
import es.pedrazamiguez.splittrip.features.subunit.presentation.mapper.SubunitUiMapper
import es.pedrazamiguez.splittrip.features.subunit.presentation.model.MemberUiModel
import es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel.action.CreateEditSubunitUiAction
import es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel.event.CreateEditSubunitUiEvent
import es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel.state.CreateEditSubunitStep
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.math.BigDecimal
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("CreateEditSubunitViewModel")
class CreateEditSubunitViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var createSubunitUseCase: CreateSubunitUseCase
    private lateinit var updateSubunitUseCase: UpdateSubunitUseCase
    private lateinit var getGroupByIdUseCase: GetGroupByIdUseCase
    private lateinit var getGroupSubunitsFlowUseCase: GetGroupSubunitsFlowUseCase
    private lateinit var getMemberProfilesUseCase: GetMemberProfilesUseCase
    private lateinit var subunitUiMapper: SubunitUiMapper
    private lateinit var shareDistributionService: SubunitShareDistributionService
    private lateinit var authenticationService: AuthenticationService
    private lateinit var featureGateService: FeatureGateService
    private lateinit var telemetryTracker: TelemetryTracker
    private lateinit var viewModel: CreateEditSubunitViewModel

    private val testGroup = Group(
        id = "group-1",
        name = "Trip to Paris",
        members = listOf("user-1", "user-2", "user-3")
    )

    private val testSubunit = Subunit(
        id = "sub-1",
        groupId = "group-1",
        name = "Couple",
        memberIds = listOf("user-1", "user-2"),
        memberShares = mapOf("user-1" to BigDecimal("0.5"), "user-2" to BigDecimal("0.5"))
    )

    private val testMemberProfiles = mapOf(
        "user-1" to User(userId = "user-1", email = "alice@test.com", displayName = "Alice"),
        "user-2" to User(userId = "user-2", email = "bob@test.com", displayName = "Bob"),
        "user-3" to User(userId = "user-3", email = "charlie@test.com", displayName = "Charlie")
    )

    private val testMemberUiModels = listOf(
        MemberUiModel(userId = "user-1", displayName = "Alice"),
        MemberUiModel(userId = "user-2", displayName = "Bob"),
        MemberUiModel(userId = "user-3", displayName = "Charlie")
    ).toImmutableList()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        createSubunitUseCase = mockk()
        updateSubunitUseCase = mockk()
        getGroupByIdUseCase = mockk()
        getGroupSubunitsFlowUseCase = mockk()
        getMemberProfilesUseCase = mockk()
        subunitUiMapper = mockk()
        shareDistributionService = SubunitShareDistributionServiceImpl()
        authenticationService = mockk {
            every { currentUserId() } returns "user-1"
        }
        featureGateService = mockk {
            every { checkLimit(GatedLimit.MAX_SUBUNITS_PER_GROUP, any(), any()) } returns flowOf(LimitResult.Allowed)
        }
        telemetryTracker = mockk(relaxed = true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() {
        viewModel = CreateEditSubunitViewModel(
            createSubunitUseCase = createSubunitUseCase,
            updateSubunitUseCase = updateSubunitUseCase,
            getGroupByIdUseCase = getGroupByIdUseCase,
            getGroupSubunitsFlowUseCase = getGroupSubunitsFlowUseCase,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            subunitUiMapper = subunitUiMapper,
            shareDistributionService = shareDistributionService,
            authenticationService = authenticationService,
            featureGateService = featureGateService,
            telemetryTracker = telemetryTracker
        )
    }

    private fun setupDefaultMocks(subunits: List<Subunit> = emptyList()) {
        coEvery { getGroupByIdUseCase("group-1") } returns testGroup
        coEvery { getMemberProfilesUseCase(testGroup.members) } returns testMemberProfiles
        every { getGroupSubunitsFlowUseCase("group-1") } returns flowOf(subunits)
        every {
            subunitUiMapper.toMemberUiModelList(any(), any(), any(), any(), any())
        } returns testMemberUiModels
        // Stub formatShareAsPercentage — called by toggleMember/updateMemberShare/edit-mode pre-fill
        every { subunitUiMapper.formatShareAsPercentage(any()) } answers {
            val share = firstArg<BigDecimal>()
            val percent = share.multiply(BigDecimal("100"))
            if (percent.stripTrailingZeros().scale() <= 0) {
                percent.toLong().toString()
            } else {
                percent.toPlainString()
            }
        }
    }

    @Nested
    @DisplayName("Create Mode")
    inner class CreateMode {

        @Test
        fun `initial state is loading`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val state = viewModel.uiState.value
            assertTrue(state.isLoading)
        }

        @Test
        fun `loads empty form after init in create mode`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertFalse(state.isEditing)
            assertEquals("", state.name)
            assertTrue(state.selectedMemberIds.isEmpty())
            assertEquals(3, state.availableMembers.size)
            assertEquals(CreateEditSubunitStep.NAME, state.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `init emits ShowProFeaturePreview with navigateBackOnDismiss when limit blocked with upgradeRequired`() =
            runTest(testDispatcher) {
                setupDefaultMocks(subunits = listOf(mockk()))
                every {
                    featureGateService.checkLimit(GatedLimit.MAX_SUBUNITS_PER_GROUP, 1, "group-1")
                } returns flowOf(LimitResult.Blocked(GatedLimit.MAX_SUBUNITS_PER_GROUP, upgradeRequired = true))
                createViewModel()

                val actions = mutableListOf<CreateEditSubunitUiAction>()
                val collectJob = backgroundScope.launch { viewModel.actions.collect { actions.add(it) } }

                viewModel.init("group-1", null)
                advanceUntilIdle()

                assertEquals(
                    listOf(
                        CreateEditSubunitUiAction.ShowProFeaturePreview(
                            prompt = ProFeaturePreviewPrompt(
                                previewType = ProFeaturePreviewType.SUBUNIT_CREATION,
                                entrySource = MonetizationTelemetry.EntrySource.SUBUNIT_CREATION
                            ),
                            navigateBackOnDismiss = true
                        )
                    ),
                    actions
                )
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_subunits_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.SUBUNIT_CREATE_INIT,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }

                collectJob.cancel()
            }

        @Test
        fun `init emits ShowError and NavigateBack without preview when blocked with upgradeRequired false`() =
            runTest(testDispatcher) {
                setupDefaultMocks(subunits = listOf(mockk()))
                every {
                    featureGateService.checkLimit(GatedLimit.MAX_SUBUNITS_PER_GROUP, 1, "group-1")
                } returns flowOf(LimitResult.Blocked(GatedLimit.MAX_SUBUNITS_PER_GROUP, upgradeRequired = false))
                createViewModel()

                val actions = mutableListOf<CreateEditSubunitUiAction>()
                val collectJob = backgroundScope.launch { viewModel.actions.collect { actions.add(it) } }

                viewModel.init("group-1", null)
                advanceUntilIdle()

                assertEquals(
                    listOf(
                        CreateEditSubunitUiAction.ShowError(
                            UiText.StringResource(R.string.subunit_error_limit_reached)
                        ),
                        CreateEditSubunitUiAction.NavigateBack
                    ),
                    actions
                )
                assertFalse(actions.any { it is CreateEditSubunitUiAction.ShowProFeaturePreview })
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_subunits_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.SUBUNIT_CREATE_INIT,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to false
                        )
                    )
                }

                collectJob.cancel()
            }

        @Test
        fun `UpdateName updates name and clears error`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Family"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("Family", state.name)
            assertNull(state.nameError)

            collectJob.cancel()
        }

        @Test
        fun `ToggleMember adds and removes members`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Add a member
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            advanceUntilIdle()
            assertEquals(1, viewModel.uiState.value.selectedMemberIds.size)
            assertTrue(viewModel.uiState.value.selectedMemberIds.contains("user-1"))

            // Remove the member
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.selectedMemberIds.isEmpty())

            collectJob.cancel()
        }

        @Test
        fun `ToggleMember distributes shares evenly`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Toggle two members on
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            advanceUntilIdle()
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-2"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(2, state.selectedMemberIds.size)
            assertEquals("50", state.memberShares["user-1"])
            assertEquals("50", state.memberShares["user-2"])

            collectJob.cancel()
        }

        @Test
        fun `UpdateMemberShare redistributes remaining to other members`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Select two members
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-2"))
            advanceUntilIdle()

            // Update user-1's share to 60%
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateMemberShare("user-1", "60"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("60", state.memberShares["user-1"])
            assertEquals("40", state.memberShares["user-2"])

            collectJob.cancel()
        }

        @Test
        fun `Save shows name error when name is blank`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.Save)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNotNull(state.nameError)
            assertTrue(state.nameError is UiText.StringResource)
            assertEquals(
                R.string.subunit_error_name_empty,
                (state.nameError as UiText.StringResource).resId
            )

            collectJob.cancel()
        }

        @Test
        fun `Save shows members error when no members selected`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Family"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.Save)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNotNull(state.membersError)
            assertTrue(state.membersError is UiText.StringResource)
            assertEquals(
                R.string.subunit_error_no_members,
                (state.membersError as UiText.StringResource).resId
            )

            collectJob.cancel()
        }

        @Test
        fun `creates subunit and emits success then navigate back`() = runTest(testDispatcher) {
            setupDefaultMocks()
            coEvery { createSubunitUseCase(any(), any()) } returns Result.success("new-sub-id")
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Family"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-3"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.Save)
            advanceUntilIdle()

            coVerify { createSubunitUseCase("group-1", any()) }
            coVerify(exactly = 1) {
                telemetryTracker.trackEvent(
                    "subunit_created",
                    mapOf("member_count" to "1")
                )
            }
            assertTrue(actions.any { it is CreateEditSubunitUiAction.ShowSuccess })
            assertTrue(actions.any { it is CreateEditSubunitUiAction.NavigateBack })

            collectJob.cancel()
            actionsJob.cancel()
        }

        @Test
        fun `when limit gate blocks subunit creation emits ShowProFeaturePreview and aborts save`() =
            runTest(testDispatcher) {
                setupDefaultMocks(subunits = listOf(mockk()))
                every {
                    featureGateService.checkLimit(GatedLimit.MAX_SUBUNITS_PER_GROUP, 1, "group-1")
                } returns flowOf(LimitResult.Blocked(GatedLimit.MAX_SUBUNITS_PER_GROUP, upgradeRequired = true))
                createViewModel()

                val actions = mutableListOf<CreateEditSubunitUiAction>()
                val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
                val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.actions.collect { actions.add(it) }
                }

                viewModel.init("group-1", null)
                advanceUntilIdle()
                actions.clear()

                viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Family"))
                viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-3"))
                advanceUntilIdle()

                viewModel.onEvent(CreateEditSubunitUiEvent.Save)
                advanceUntilIdle()

                coVerify(exactly = 0) { createSubunitUseCase(any(), any()) }
                assertFalse(viewModel.uiState.value.isSaving)
                assertEquals(
                    listOf(
                        CreateEditSubunitUiAction.ShowProFeaturePreview(
                            prompt = ProFeaturePreviewPrompt(
                                previewType = ProFeaturePreviewType.SUBUNIT_CREATION,
                                entrySource = MonetizationTelemetry.EntrySource.SUBUNIT_CREATION
                            ),
                            navigateBackOnDismiss = false
                        )
                    ),
                    actions
                )
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_subunits_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.SUBUNIT_SUBMIT,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }

                collectJob.cancel()
                actionsJob.cancel()
            }

        @Test
        fun `when creation blocked with upgradeRequired false emits ShowError and no pro preview`() =
            runTest(testDispatcher) {
                setupDefaultMocks(subunits = listOf(mockk()))
                every {
                    featureGateService.checkLimit(GatedLimit.MAX_SUBUNITS_PER_GROUP, 1, "group-1")
                } returns flowOf(LimitResult.Blocked(GatedLimit.MAX_SUBUNITS_PER_GROUP, upgradeRequired = false))
                createViewModel()

                val actions = mutableListOf<CreateEditSubunitUiAction>()
                val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
                val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.actions.collect { actions.add(it) }
                }

                viewModel.init("group-1", null)
                advanceUntilIdle()

                viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Family"))
                viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-3"))
                advanceUntilIdle()

                viewModel.onEvent(CreateEditSubunitUiEvent.Save)
                advanceUntilIdle()

                coVerify(exactly = 0) { createSubunitUseCase(any(), any()) }
                assertFalse(viewModel.uiState.value.isSaving)
                val errorAction = actions.filterIsInstance<CreateEditSubunitUiAction.ShowError>().firstOrNull()
                assertNotNull(errorAction)
                assertEquals(
                    UiText.StringResource(R.string.subunit_error_limit_reached),
                    errorAction?.message
                )
                assertFalse(actions.any { it is CreateEditSubunitUiAction.ShowProFeaturePreview })
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.LIMIT,
                            MonetizationTelemetry.Param.GATE_NAME to "max_subunits_per_group",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.SUBUNIT_SUBMIT,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to false
                        )
                    )
                }

                collectJob.cancel()
                actionsJob.cancel()
            }

        @Test
        fun `emits error action when save fails`() = runTest(testDispatcher) {
            setupDefaultMocks()
            coEvery { createSubunitUseCase(any(), any()) } returns Result.failure(Exception("Network error"))
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Family"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-3"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.Save)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditSubunitUiAction.ShowError })
            assertFalse(actions.any { it is CreateEditSubunitUiAction.NavigateBack })

            collectJob.cancel()
            actionsJob.cancel()
        }
    }

    @Nested
    @DisplayName("Wizard Navigation")
    inner class WizardNavigation {

        @Test
        fun `initial step is NAME`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `NextStep advances from NAME to MEMBERS`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `NextStep stays on NAME and sets nameError when name is blank`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            assertEquals(
                UiText.StringResource(R.string.subunit_error_name_empty),
                viewModel.uiState.value.nameError
            )

            collectJob.cancel()
        }

        @Test
        fun `NextStep stays on NAME and sets nameError when name is whitespace only`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("   "))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            assertEquals(
                UiText.StringResource(R.string.subunit_error_name_empty),
                viewModel.uiState.value.nameError
            )

            collectJob.cancel()
        }

        @Test
        fun `NextStep stays on MEMBERS and sets membersError when no members are selected`() =
            runTest(testDispatcher) {
                setupDefaultMocks()
                createViewModel()

                val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

                viewModel.init("group-1", null)
                advanceUntilIdle()

                viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
                viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
                advanceUntilIdle()
                assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)

                viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
                advanceUntilIdle()

                assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)
                assertEquals(
                    UiText.StringResource(R.string.subunit_error_no_members),
                    viewModel.uiState.value.membersError
                )

                collectJob.cancel()
            }

        @Test
        fun `NextStep advances through all steps`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)

            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.SHARES, viewModel.uiState.value.currentStep)

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.REVIEW, viewModel.uiState.value.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `NextStep does not advance past REVIEW`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Navigate to REVIEW
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.REVIEW, viewModel.uiState.value.currentStep)

            // Try to go past REVIEW
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.REVIEW, viewModel.uiState.value.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `PreviousStep goes back from MEMBERS to NAME`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)

            viewModel.onEvent(CreateEditSubunitUiEvent.PreviousStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `PreviousStep on NAME when clean emits NavigateBack`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.isDirty)

            viewModel.onEvent(CreateEditSubunitUiEvent.PreviousStep)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditSubunitUiAction.NavigateBack })

            collectJob.cancel()
            actionsJob.cancel()
        }

        @Test
        fun `PreviousStep on NAME when dirty emits RequestExitConfirmation`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)

            // Make it dirty
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("New Subunit Name"))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isDirty)

            viewModel.onEvent(CreateEditSubunitUiEvent.PreviousStep)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditSubunitUiAction.RequestExitConfirmation })

            collectJob.cancel()
            actionsJob.cancel()
        }

        @Test
        fun `CloseWizard when clean emits NavigateBack`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isDirty)

            viewModel.onEvent(CreateEditSubunitUiEvent.CloseWizard)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditSubunitUiAction.NavigateBack })

            collectJob.cancel()
            actionsJob.cancel()
        }

        @Test
        fun `CloseWizard when dirty emits RequestExitConfirmation`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Make it dirty
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("New Subunit Name"))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isDirty)

            viewModel.onEvent(CreateEditSubunitUiEvent.CloseWizard)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditSubunitUiAction.RequestExitConfirmation })

            collectJob.cancel()
            actionsJob.cancel()
        }

        @Test
        fun `NextStep clears errors`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Trigger a name error
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.nameError)

            // Providing valid input and advancing clears errors
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.nameError)
            assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)

            collectJob.cancel()
        }

        @Test
        fun `NextStep blocks on SHARES when share exceeds 100 percent`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Enter name, select two members, and navigate to SHARES
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-2"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // NAME → MEMBERS
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // MEMBERS → SHARES
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.SHARES, viewModel.uiState.value.currentStep)

            // Set an out-of-range share (306 %)
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateMemberShare("user-1", "306"))
            advanceUntilIdle()

            // Attempt to advance — should stay on SHARES with error
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.SHARES, viewModel.uiState.value.currentStep)
            assertNotNull(viewModel.uiState.value.sharesError)
            assertTrue(viewModel.uiState.value.sharesError is UiText.StringResource)
            assertEquals(
                R.string.subunit_error_share_out_of_range,
                (viewModel.uiState.value.sharesError as UiText.StringResource).resId
            )

            collectJob.cancel()
        }

        @Test
        fun `NextStep blocks on SHARES when shares do not sum to 100 percent`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Enter name, select two members, and navigate to SHARES
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-2"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // NAME → MEMBERS
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // MEMBERS → SHARES
            advanceUntilIdle()

            // Lock user-2 at 50% before editing user-1 so redistribution
            // returns empty (no unlocked others) and user-2 keeps its value.
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleShareLock("user-2"))
            advanceUntilIdle()

            // Now set user-1 to 30% — user-2 stays locked at 50% → total = 80%
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateMemberShare("user-1", "30"))
            advanceUntilIdle()

            // Attempt to advance — should stay on SHARES with sum error
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.SHARES, viewModel.uiState.value.currentStep)
            assertNotNull(viewModel.uiState.value.sharesError)
            assertTrue(viewModel.uiState.value.sharesError is UiText.StringResource)
            assertEquals(
                R.string.subunit_error_shares_dont_sum,
                (viewModel.uiState.value.sharesError as UiText.StringResource).resId
            )

            collectJob.cancel()
        }

        @Test
        fun `NextStep advances from SHARES when shares are valid`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Enter name and select two members — shares auto-distribute to 50/50
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-2"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // NAME → MEMBERS
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // MEMBERS → SHARES
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.SHARES, viewModel.uiState.value.currentStep)

            // Shares are valid (50/50) — should advance to REVIEW
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.REVIEW, viewModel.uiState.value.currentStep)
            assertNull(viewModel.uiState.value.sharesError)

            collectJob.cancel()
        }

        @Test
        fun `Editing share clears shares error`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Enter name, select two members, navigate to SHARES, enter bad value
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-1"))
            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleMember("user-2"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // NAME → MEMBERS
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep) // MEMBERS → SHARES
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateMemberShare("user-1", "306"))
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.sharesError)

            // Editing a share should clear the error
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateMemberShare("user-1", "60"))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.sharesError)

            collectJob.cancel()
        }
    }

    @Nested
    @DisplayName("JumpToStep")
    inner class JumpToStep {

        @Test
        fun `JumpToStep navigates to the target step`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Advance to MEMBERS
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertEquals(CreateEditSubunitStep.MEMBERS, viewModel.uiState.value.currentStep)

            // When — jump back to step 0 (NAME)
            viewModel.onEvent(CreateEditSubunitUiEvent.JumpToStep(0))
            advanceUntilIdle()

            // Then
            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            collectJob.cancel()
        }

        @Test
        fun `JumpToStep clears all step-level errors`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Trigger a name error
            viewModel.onEvent(CreateEditSubunitUiEvent.Save)
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.nameError)

            // Advance to members step (which clears errors via NextStep) and trigger membersError
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("My Subunit"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.membersError)

            // When — jump back to step 0
            viewModel.onEvent(CreateEditSubunitUiEvent.JumpToStep(0))
            advanceUntilIdle()

            // Then — all errors cleared
            assertNull(viewModel.uiState.value.nameError)
            assertNull(viewModel.uiState.value.membersError)
            assertNull(viewModel.uiState.value.sharesError)
            collectJob.cancel()
        }

        @Test
        fun `JumpToStep is a no-op for out-of-bounds index`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            // Advance one step
            viewModel.onEvent(CreateEditSubunitUiEvent.UpdateName("Couple"))
            viewModel.onEvent(CreateEditSubunitUiEvent.NextStep)
            advanceUntilIdle()
            val stepBefore = viewModel.uiState.value.currentStep

            // When — wildly out of bounds
            viewModel.onEvent(CreateEditSubunitUiEvent.JumpToStep(999))
            advanceUntilIdle()

            // Then — step unchanged
            assertEquals(stepBefore, viewModel.uiState.value.currentStep)
            collectJob.cancel()
        }

        @Test
        fun `JumpToStep allows forward jump when in edit mode`() = runTest(testDispatcher) {
            setupDefaultMocks(subunits = listOf(testSubunit))
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", "sub-1")
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            assertTrue(viewModel.uiState.value.isEditing)

            // When — jump forward to SHARES (index 2)
            viewModel.onEvent(CreateEditSubunitUiEvent.JumpToStep(2))
            advanceUntilIdle()

            // Then
            assertEquals(CreateEditSubunitStep.SHARES, viewModel.uiState.value.currentStep)
            collectJob.cancel()
        }

        @Test
        fun `JumpToStep ignores forward jump when in create mode`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()

            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.isEditing)

            // When — attempt to jump forward to REVIEW (index 3)
            viewModel.onEvent(CreateEditSubunitUiEvent.JumpToStep(3))
            advanceUntilIdle()

            // Then — step unchanged
            assertEquals(CreateEditSubunitStep.NAME, viewModel.uiState.value.currentStep)
            collectJob.cancel()
        }
    }

    @Nested
    @DisplayName("Edit Mode")
    inner class EditMode {

        @Test
        fun `loads pre-filled form in edit mode`() = runTest(testDispatcher) {
            setupDefaultMocks(subunits = listOf(testSubunit))
            createViewModel()

            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", "sub-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertTrue(state.isEditing)
            assertEquals("Couple", state.name)
            assertEquals(2, state.selectedMemberIds.size)
            assertTrue(state.selectedMemberIds.contains("user-1"))
            assertTrue(state.selectedMemberIds.contains("user-2"))

            collectJob.cancel()
        }

        @Test
        fun `updates subunit and emits success then navigate back`() = runTest(testDispatcher) {
            setupDefaultMocks(subunits = listOf(testSubunit))
            coEvery { updateSubunitUseCase(any(), any()) } returns Result.success(Unit)
            createViewModel()

            val actions = mutableListOf<CreateEditSubunitUiAction>()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
            val actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.init("group-1", "sub-1")
            advanceUntilIdle()

            viewModel.onEvent(CreateEditSubunitUiEvent.Save)
            advanceUntilIdle()

            coVerify { updateSubunitUseCase("group-1", any()) }
            assertTrue(actions.any { it is CreateEditSubunitUiAction.ShowSuccess })
            assertTrue(actions.any { it is CreateEditSubunitUiAction.NavigateBack })

            collectJob.cancel()
            actionsJob.cancel()
        }
    }

    @Nested
    inner class StepInfoSheetEvents {

        @Test
        fun `initial state has isStepInfoSheetVisible set to false`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            assertFalse(viewModel.uiState.value.isStepInfoSheetVisible)
            collectJob.cancel()
        }

        @Test
        fun `ToggleStepInfoSheet with visible true updates isStepInfoSheetVisible to true`() =
            runTest(testDispatcher) {
                setupDefaultMocks()
                createViewModel()
                val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

                viewModel.onEvent(CreateEditSubunitUiEvent.ToggleStepInfoSheet(visible = true))
                advanceUntilIdle()

                assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)
                collectJob.cancel()
            }

        @Test
        fun `ToggleStepInfoSheet with visible false updates isStepInfoSheetVisible to false`() =
            runTest(testDispatcher) {
                setupDefaultMocks()
                createViewModel()
                val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

                viewModel.onEvent(CreateEditSubunitUiEvent.ToggleStepInfoSheet(visible = true))
                advanceUntilIdle()
                assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)

                viewModel.onEvent(CreateEditSubunitUiEvent.ToggleStepInfoSheet(visible = false))
                advanceUntilIdle()

                assertFalse(viewModel.uiState.value.isStepInfoSheetVisible)
                collectJob.cancel()
            }

        @Test
        fun `ToggleStepInfoSheet does not mark form as dirty`() = runTest(testDispatcher) {
            setupDefaultMocks()
            createViewModel()
            val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.init("group-1", null)
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isDirty)

            viewModel.onEvent(CreateEditSubunitUiEvent.ToggleStepInfoSheet(visible = true))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)
            assertFalse(viewModel.uiState.value.isDirty)
            collectJob.cancel()
        }
    }
}

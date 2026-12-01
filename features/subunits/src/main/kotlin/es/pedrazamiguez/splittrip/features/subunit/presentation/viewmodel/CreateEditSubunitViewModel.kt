package es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.pedrazamiguez.splittrip.core.common.constant.AppConstants
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewType
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard.WizardNavigator
import es.pedrazamiguez.splittrip.core.designsystem.telemetry.trackLimitGateBlocked
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.converter.CurrencyConverter
import es.pedrazamiguez.splittrip.domain.exception.GroupArchivedException
import es.pedrazamiguez.splittrip.domain.exception.ValidationException
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.SubunitShareDistributionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.GatedLimit
import es.pedrazamiguez.splittrip.domain.service.featuregate.LimitResult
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
import es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel.state.CreateEditSubunitFormSnapshot
import es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel.state.CreateEditSubunitStep
import es.pedrazamiguez.splittrip.features.subunit.presentation.viewmodel.state.CreateEditSubunitUiState
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for the Create/Edit Subunit screen.
 *
 * Loads group members and existing subunits to build the member selection list
 * with assignment awareness. Handles form state for creating or editing a subunit.
 *
 * Delegates share parsing and distribution to [SubunitShareDistributionService]
 * (pure percentage math, no amountCents coupling) and share formatting to
 * [SubunitUiMapper] (locale-aware display).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList", "TooManyFunctions")
class CreateEditSubunitViewModel(
    private val createSubunitUseCase: CreateSubunitUseCase,
    private val updateSubunitUseCase: UpdateSubunitUseCase,
    private val getGroupByIdUseCase: GetGroupByIdUseCase,
    private val getGroupSubunitsFlowUseCase: GetGroupSubunitsFlowUseCase,
    private val getMemberProfilesUseCase: GetMemberProfilesUseCase,
    private val subunitUiMapper: SubunitUiMapper,
    private val shareDistributionService: SubunitShareDistributionService,
    private val authenticationService: AuthenticationService,
    private val featureGateService: FeatureGateService,
    private val telemetryTracker: TelemetryTracker
) : ViewModel() {

    private data class InitParams(val groupId: String, val subunitId: String?)
    private val _initParams = MutableStateFlow<InitParams?>(null)

    private val _formState = MutableStateFlow(FormState())

    // Holds the computed available members from the data layer
    private val _availableMembers = MutableStateFlow<ImmutableList<MemberUiModel>>(persistentListOf())
    private val _dataLoaded = MutableStateFlow(false)

    private val _actions = MutableSharedFlow<CreateEditSubunitUiAction>()
    val actions: SharedFlow<CreateEditSubunitUiAction> = _actions.asSharedFlow()

    private val wizardNavigator = WizardNavigator()

    val uiState: StateFlow<CreateEditSubunitUiState> = combine(
        _dataLoaded,
        _formState,
        _availableMembers
    ) { dataLoaded, form, availableMembers ->
        if (!dataLoaded) {
            CreateEditSubunitUiState(isStepInfoSheetVisible = form.isStepInfoSheetVisible)
        } else {
            val params = _initParams.value
            CreateEditSubunitUiState(
                isLoading = false,
                isSaving = form.isSaving,
                isEditing = params?.subunitId != null,
                name = form.name,
                selectedMemberIds = form.selectedMemberIds.toImmutableList(),
                memberShares = form.memberShares,
                lockedMemberIds = form.lockedMemberIds.toImmutableSet(),
                availableMembers = availableMembers,
                nameError = form.nameError,
                membersError = form.membersError,
                sharesError = form.sharesError,
                currentStep = form.currentStep,
                isStepInfoSheetVisible = form.isStepInfoSheetVisible,
                initialFormSnapshot = form.initialFormSnapshot
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(
            stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
            replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
        ),
        initialValue = CreateEditSubunitUiState()
    )

    init {
        // Observe init params and load data reactively
        viewModelScope.launch {
            _initParams
                .filter { it != null }
                .flatMapLatest { params ->
                    val groupId = params!!.groupId
                    val subunitId = params.subunitId

                    getGroupSubunitsFlowUseCase(groupId)
                        .map { subunits ->
                            val group = getGroupByIdUseCase(groupId)
                            val memberIds = group?.members ?: emptyList()
                            val memberProfiles = getMemberProfilesUseCase(memberIds)

                            // Pre-fill form for edit mode (only on first load)
                            val editingSubunit = subunitId?.let { id -> subunits.find { it.id == id } }
                            if (editingSubunit != null && !_formState.value.initialized) {
                                _formState.update {
                                    FormState(
                                        initialized = true,
                                        name = editingSubunit.name,
                                        selectedMemberIds = editingSubunit.memberIds,
                                        memberShares = editingSubunit.memberShares.mapValues { (_, share) ->
                                            subunitUiMapper.formatShareAsPercentage(share)
                                        }
                                    ).let { updatedState ->
                                        updatedState.copy(
                                            initialFormSnapshot = CreateEditSubunitFormSnapshot(
                                                name = updatedState.name,
                                                selectedMemberIds = updatedState.selectedMemberIds.toImmutableList(),
                                                memberShares = updatedState.memberShares,
                                                lockedMemberIds = updatedState.lockedMemberIds.toImmutableSet()
                                            )
                                        )
                                    }
                                }
                            } else if (!_formState.value.initialized) {
                                _formState.update {
                                    it.copy(initialized = true).let { updatedState ->
                                        updatedState.copy(
                                            initialFormSnapshot = CreateEditSubunitFormSnapshot(
                                                name = updatedState.name,
                                                selectedMemberIds = updatedState.selectedMemberIds.toImmutableList(),
                                                memberShares = updatedState.memberShares,
                                                lockedMemberIds = updatedState.lockedMemberIds.toImmutableSet()
                                            )
                                        )
                                    }
                                }
                            }

                            val currentUserId = authenticationService.currentUserId()
                            subunitUiMapper.toMemberUiModelList(
                                memberIds = memberIds,
                                memberProfiles = memberProfiles,
                                subunits = subunits,
                                excludeSubunitId = subunitId,
                                currentUserId = currentUserId
                            )
                        }
                }
                .collect { availableMembers ->
                    _availableMembers.value = availableMembers
                    _dataLoaded.value = true
                }
        }
    }

    fun init(groupId: String, subunitId: String?) {
        val newParams = InitParams(groupId, subunitId)
        if (newParams == _initParams.value) return
        _initParams.value = newParams
        if (subunitId == null) {
            validateCreationAllowedOnInit(groupId)
        }
    }

    private fun validateCreationAllowedOnInit(groupId: String) {
        viewModelScope.launch {
            checkSubunitCreationLimit(
                groupId = groupId,
                entryPoint = MonetizationTelemetry.GateEntryPoint.SUBUNIT_CREATE_INIT,
                navigateBackOnDismiss = true
            )
        }
    }

    fun onEvent(event: CreateEditSubunitUiEvent) {
        when (event) {
            is CreateEditSubunitUiEvent.UpdateName -> _formState.update { it.copy(name = event.name, nameError = null) }
            is CreateEditSubunitUiEvent.ToggleMember -> toggleMember(event.userId)
            is CreateEditSubunitUiEvent.UpdateMemberShare -> updateMemberShare(event.userId, event.share)
            is CreateEditSubunitUiEvent.ToggleShareLock -> toggleShareLock(event.userId)
            CreateEditSubunitUiEvent.Save -> save()
            CreateEditSubunitUiEvent.NextStep -> handleNextStep()
            CreateEditSubunitUiEvent.PreviousStep -> handlePreviousStep()
            CreateEditSubunitUiEvent.CloseWizard -> {
                if (uiState.value.isDirty) {
                    viewModelScope.launch { _actions.emit(CreateEditSubunitUiAction.RequestExitConfirmation) }
                } else {
                    viewModelScope.launch { _actions.emit(CreateEditSubunitUiAction.NavigateBack) }
                }
            }
            is CreateEditSubunitUiEvent.JumpToStep -> handleJumpToStep(event.stepIndex)
            is CreateEditSubunitUiEvent.ToggleStepInfoSheet ->
                _formState.update { it.copy(isStepInfoSheetVisible = event.visible) }
        }
    }

    private fun handleNextStep() {
        _formState.update { form ->
            val stepError = validateCurrentStep(form)
            val nextStep = wizardNavigator.navigateNext(
                currentStep = form.currentStep,
                applicableSteps = CreateEditSubunitStep.entries,
                isCurrentStepValid = stepError == null
            )
            if (nextStep == null) {
                return@update stepError ?: form
            }
            form.copy(currentStep = nextStep, nameError = null, membersError = null, sharesError = null)
        }
    }

    private fun validateCurrentStep(form: FormState): FormState? = when (form.currentStep) {
        CreateEditSubunitStep.NAME ->
            if (form.name.isBlank()) {
                form.copy(nameError = UiText.StringResource(R.string.subunit_error_name_empty))
            } else {
                null
            }
        CreateEditSubunitStep.MEMBERS ->
            if (form.selectedMemberIds.isEmpty()) {
                form.copy(membersError = UiText.StringResource(R.string.subunit_error_no_members))
            } else {
                null
            }
        CreateEditSubunitStep.SHARES -> validateSharesStep(form)
        CreateEditSubunitStep.REVIEW -> null
    }

    /**
     * Delegates share-text validation to the domain service and maps the result
     * to a presentation-layer error (or `null` when valid).
     */
    private fun validateSharesStep(form: FormState): FormState? {
        val result = shareDistributionService.validateShareTexts(
            selectedMemberIds = form.selectedMemberIds,
            memberShareTexts = form.memberShares
        )
        val error = when (result) {
            SubunitShareDistributionService.ShareTextValidation.Valid -> return null
            SubunitShareDistributionService.ShareTextValidation.Unparseable ->
                UiText.StringResource(R.string.subunit_error_validation_failed)
            SubunitShareDistributionService.ShareTextValidation.OutOfRange ->
                UiText.StringResource(R.string.subunit_error_share_out_of_range)
            SubunitShareDistributionService.ShareTextValidation.SumMismatch ->
                UiText.StringResource(R.string.subunit_error_shares_dont_sum)
        }
        return form.copy(sharesError = error)
    }

    private fun handlePreviousStep() {
        val form = _formState.value
        when (val result = wizardNavigator.navigatePrevious(form.currentStep, null, CreateEditSubunitStep.entries)) {
            is WizardNavigator.NavigationResult.WithStep ->
                _formState.update {
                    it.copy(currentStep = result.step, nameError = null, membersError = null, sharesError = null)
                }

            WizardNavigator.NavigationResult.ExitWizard -> {
                if (form.initialFormSnapshot != null && uiState.value.isDirty) {
                    viewModelScope.launch { _actions.emit(CreateEditSubunitUiAction.RequestExitConfirmation) }
                } else {
                    viewModelScope.launch { _actions.emit(CreateEditSubunitUiAction.NavigateBack) }
                }
            }
        }
    }

    /**
     * Jumps directly to a step at [stepIndex].
     * In edit mode, forward jumps are permitted.
     * Clears all step-level validation errors so the destination renders cleanly,
     * matching the behaviour of [handlePreviousStep].
     */
    private fun handleJumpToStep(stepIndex: Int) {
        val isEditing = _initParams.value?.subunitId != null
        val target = wizardNavigator.jumpToStep(
            currentStep = _formState.value.currentStep,
            targetIndex = stepIndex,
            applicableSteps = CreateEditSubunitStep.entries,
            allowForwardJumps = isEditing
        ) ?: return
        _formState.update {
            it.copy(currentStep = target, nameError = null, membersError = null, sharesError = null)
        }
    }

    private fun toggleMember(userId: String) {
        _formState.update { form ->
            val currentIds = form.selectedMemberIds
            val updatedIds = if (userId in currentIds) {
                currentIds - userId
            } else {
                currentIds + userId
            }

            // Distribute shares evenly among all selected members
            val evenShares = shareDistributionService.distributeEvenly(updatedIds)
            val updatedShares = evenShares.mapValues { (_, share) ->
                subunitUiMapper.formatShareAsPercentage(share)
            }

            form.copy(
                selectedMemberIds = updatedIds,
                memberShares = updatedShares,
                lockedMemberIds = emptySet(),
                membersError = null
            )
        }
    }

    private fun updateMemberShare(userId: String, share: String) {
        _formState.update { form ->
            val updatedShares = form.memberShares.toMutableMap()
            updatedShares[userId] = share

            // Auto-lock the edited member
            val updatedLocks = form.lockedMemberIds + userId

            // Parse the typed value (locale-safe) and redistribute remaining to other selected members
            val normalized = CurrencyConverter.normalizeAmountString(share)
            val parsedValue = normalized.toBigDecimalOrNull()
                ?.divide(BigDecimal("100"), 10, RoundingMode.HALF_UP)
            if (parsedValue != null) {
                // Other locked members (excluding the currently edited one)
                val otherLockedIds = (updatedLocks - userId).filter { it in form.selectedMemberIds }

                // Build locked shares map — unparseable locked shares are treated as 0 budget
                // but still excluded from redistribution (they keep their displayed text)
                val lockedSharesMap = otherLockedIds.associate { lockedId ->
                    val lockedText = updatedShares[lockedId] ?: ""
                    val lockedNorm = CurrencyConverter.normalizeAmountString(lockedText)
                    val lockedVal = lockedNorm.toBigDecimalOrNull()
                        ?.divide(BigDecimal("100"), 10, RoundingMode.HALF_UP)
                        ?: BigDecimal.ZERO
                    lockedId to lockedVal
                }

                // All other selected members — the service handles locked/unlocked
                // separation internally via filteredLockedShares + unlockedIds.
                val allOtherIds = form.selectedMemberIds.filter { it != userId }

                val redistribution = shareDistributionService.redistributeRemaining(
                    editedShare = parsedValue,
                    otherMemberIds = allOtherIds,
                    lockedShares = lockedSharesMap
                )
                redistribution.forEach { (otherId, otherShare) ->
                    updatedShares[otherId] = subunitUiMapper.formatShareAsPercentage(otherShare)
                }
            }

            form.copy(
                memberShares = updatedShares,
                lockedMemberIds = updatedLocks,
                sharesError = null
            )
        }
    }

    private fun toggleShareLock(userId: String) {
        _formState.update { form ->
            val updatedLocks = if (userId in form.lockedMemberIds) {
                form.lockedMemberIds - userId
            } else {
                form.lockedMemberIds + userId
            }
            form.copy(lockedMemberIds = updatedLocks)
        }
    }

    // Sequential save flow: validate → build domain object → persist → handle result
    private fun save() {
        val form = _formState.value
        val params = _initParams.value ?: return

        if (!validateFormForSave(form)) return

        _formState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            if (params.subunitId == null && !checkFeatureGate(params.groupId)) {
                return@launch
            }

            val memberShares = parseAndValidateShares(form) ?: return@launch

            val subunit = Subunit(
                id = params.subunitId ?: "",
                groupId = params.groupId,
                name = form.name.trim(),
                memberIds = form.selectedMemberIds,
                memberShares = memberShares
            )

            val result = if (params.subunitId != null) {
                updateSubunitUseCase(params.groupId, subunit)
                    .map { UiText.StringResource(R.string.subunit_updated_success) }
            } else {
                createSubunitUseCase(params.groupId, subunit)
                    .onSuccess {
                        telemetryTracker.trackEvent(
                            "subunit_created",
                            mapOf("member_count" to subunit.memberIds.size.toString())
                        )
                    }
                    .map { UiText.StringResource(R.string.subunit_created_success) }
            }

            result
                .onSuccess { message ->
                    _actions.emit(CreateEditSubunitUiAction.ShowSuccess(message))
                    _actions.emit(CreateEditSubunitUiAction.NavigateBack)
                }
                .onFailure { error ->
                    handleSaveFailure(error)
                }
        }
    }

    private fun validateFormForSave(form: FormState): Boolean {
        if (form.name.isBlank()) {
            _formState.update {
                it.copy(nameError = UiText.StringResource(R.string.subunit_error_name_empty))
            }
            return false
        }
        if (form.selectedMemberIds.isEmpty()) {
            _formState.update {
                it.copy(membersError = UiText.StringResource(R.string.subunit_error_no_members))
            }
            return false
        }
        return true
    }

    private suspend fun checkFeatureGate(groupId: String): Boolean {
        val allowed = checkSubunitCreationLimit(
            groupId = groupId,
            entryPoint = MonetizationTelemetry.GateEntryPoint.SUBUNIT_SUBMIT,
            navigateBackOnDismiss = false
        )
        if (!allowed) {
            _formState.update { it.copy(isSaving = false) }
        }
        return allowed
    }

    private suspend fun checkSubunitCreationLimit(
        groupId: String,
        entryPoint: String,
        navigateBackOnDismiss: Boolean
    ): Boolean {
        val currentCount = getGroupSubunitsFlowUseCase(groupId).first().size
        val limitResult = featureGateService.checkLimit(
            limit = GatedLimit.MAX_SUBUNITS_PER_GROUP,
            currentCount = currentCount,
            groupId = groupId
        ).first()
        if (limitResult is LimitResult.Allowed) return true

        val blocked = limitResult as LimitResult.Blocked
        telemetryTracker.trackLimitGateBlocked(
            limit = GatedLimit.MAX_SUBUNITS_PER_GROUP,
            entryPoint = entryPoint,
            upgradePrompted = blocked.upgradeRequired
        )
        if (blocked.upgradeRequired) {
            _actions.emit(
                CreateEditSubunitUiAction.ShowProFeaturePreview(
                    prompt = ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.SUBUNIT_CREATION,
                        entrySource = MonetizationTelemetry.EntrySource.SUBUNIT_CREATION
                    ),
                    navigateBackOnDismiss = navigateBackOnDismiss
                )
            )
        } else {
            _actions.emit(
                CreateEditSubunitUiAction.ShowError(
                    UiText.StringResource(R.string.subunit_error_limit_reached)
                )
            )
            if (navigateBackOnDismiss) {
                _actions.emit(CreateEditSubunitUiAction.NavigateBack)
            }
        }
        return false
    }

    private fun parseAndValidateShares(form: FormState): Map<String, BigDecimal>? {
        val memberShares = shareDistributionService.parseShareTexts(
            selectedMemberIds = form.selectedMemberIds,
            memberShareTexts = form.memberShares
        )

        val hasNonBlankShares = form.memberShares.values.any { it.isNotBlank() }
        if (memberShares.isEmpty() && hasNonBlankShares) {
            _formState.update {
                it.copy(
                    isSaving = false,
                    sharesError = UiText.StringResource(R.string.subunit_error_validation_failed)
                )
            }
            return null
        }
        return memberShares
    }

    private suspend fun handleSaveFailure(error: Throwable) {
        Timber.e(error, "Failed to save subunit")
        _formState.update { it.copy(isSaving = false) }

        val errorMessage = when (error) {
            is GroupArchivedException -> {
                UiText.StringResource(
                    DesignSystemR.string.group_error_archived
                )
            }
            is ValidationException -> {
                UiText.StringResource(R.string.subunit_error_validation_failed)
            }
            else -> {
                UiText.StringResource(R.string.subunit_error_save_failed)
            }
        }

        _actions.emit(CreateEditSubunitUiAction.ShowError(errorMessage))
    }

    private data class FormState(
        val initialized: Boolean = false,
        val isSaving: Boolean = false,
        val name: String = "",
        val selectedMemberIds: List<String> = emptyList(),
        val memberShares: Map<String, String> = emptyMap(),
        val lockedMemberIds: Set<String> = emptySet(),
        val nameError: UiText? = null,
        val membersError: UiText? = null,
        val sharesError: UiText? = null,
        val currentStep: CreateEditSubunitStep = CreateEditSubunitStep.NAME,
        val isStepInfoSheetVisible: Boolean = false,
        val initialFormSnapshot: CreateEditSubunitFormSnapshot? = null
    )
}

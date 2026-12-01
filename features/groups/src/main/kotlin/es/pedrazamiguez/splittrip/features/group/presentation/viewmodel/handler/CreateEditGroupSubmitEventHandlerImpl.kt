package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewType
import es.pedrazamiguez.splittrip.core.designsystem.telemetry.trackLimitGateBlocked
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.constant.DomainConstants
import es.pedrazamiguez.splittrip.domain.exception.CannotRemoveCurrencyException
import es.pedrazamiguez.splittrip.domain.exception.CannotRemoveMemberException
import es.pedrazamiguez.splittrip.domain.exception.GroupArchivedException
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.GatedLimit
import es.pedrazamiguez.splittrip.domain.service.featuregate.LimitResult
import es.pedrazamiguez.splittrip.domain.usecase.group.AddGroupMembersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.CreateGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetNonRemovableGroupMembersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetUserGroupsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.RemoveGroupMemberUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.UpdateGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetSelectedGroupIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetSelectedGroupUseCase
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.action.CreateEditGroupUiAction
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupUiState
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.support.isValidOptionalBudgetAmount
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.support.parseOptionalBudgetAmount
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.support.toUiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

@Suppress("LongParameterList")
class CreateEditGroupSubmitEventHandlerImpl(
    private val createGroupUseCase: CreateGroupUseCase,
    private val updateGroupUseCase: UpdateGroupUseCase,
    private val getUserGroupsFlowUseCase: GetUserGroupsFlowUseCase,
    private val featureGateService: FeatureGateService,
    private val telemetryTracker: TelemetryTracker,
    private val appConfigService: AppConfigService,
    private val addGroupMembersUseCase: AddGroupMembersUseCase,
    private val removeGroupMemberUseCase: RemoveGroupMemberUseCase,
    private val getNonRemovableGroupMembersUseCase: GetNonRemovableGroupMembersUseCase,
    private val setSelectedGroupUseCase: SetSelectedGroupUseCase,
    private val getSelectedGroupIdUseCase: GetSelectedGroupIdUseCase,
    private val authenticationService: AuthenticationService
) : CreateEditGroupSubmitEventHandler {
    private lateinit var _uiState: MutableStateFlow<CreateEditGroupUiState>
    private lateinit var _actions: MutableSharedFlow<CreateEditGroupUiAction>
    private lateinit var scope: CoroutineScope
    private var initialGroup: Group? = null

    override fun bind(
        stateFlow: MutableStateFlow<CreateEditGroupUiState>,
        actionsFlow: MutableSharedFlow<CreateEditGroupUiAction>,
        scope: CoroutineScope
    ) {
        _uiState = stateFlow
        _actions = actionsFlow
        this.scope = scope
    }

    override fun setInitialGroup(group: Group) {
        this.initialGroup = group
    }

    override fun handleSubmit(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.groupName.isBlank()) {
            _uiState.update {
                it.copy(isNameValid = false, error = UiText.StringResource(R.string.group_error_name_empty))
            }
            return
        }

        val decimalDigits = state.selectedCurrency?.decimalDigits ?: DomainConstants.DEFAULT_DECIMAL_PLACES
        if (state.budgetAmountInput.isNotBlank() &&
            !isValidOptionalBudgetAmount(state.budgetAmountInput, decimalDigits)
        ) {
            _uiState.update {
                it.copy(
                    isBudgetAmountValid = false,
                    error = UiText.StringResource(R.string.group_budget_amount_error)
                )
            }
            return
        }

        if (state.isEditMode) {
            updateGroup(onSuccess)
        } else {
            checkLimitsAndCreateGroup(onSuccess)
        }
    }

    private fun updateGroup(onSuccess: () -> Unit) {
        val group = initialGroup ?: return
        val state = _uiState.value
        scope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val currentMemberIds = state.selectedMembers.map { it.userId }
            val membersToAdd = state.selectedMembers.filter { it.userId !in group.members }
            val membersToRemove = group.members.filter { it !in currentMemberIds }

            if (isMemberAdditionBlocked(group.id, state, membersToAdd)) {
                return@launch
            }

            if (membersToRemove.isNotEmpty() && !validateMemberRemovals(group, membersToAdd, membersToRemove)) {
                return@launch
            }

            val decimalDigits = state.selectedCurrency?.decimalDigits ?: DomainConstants.DEFAULT_DECIMAL_PLACES
            val parsedBudgetAmount = parseOptionalBudgetAmount(state.budgetAmountInput, decimalDigits)

            val updatedGroup = group.copy(
                name = state.groupName.trim(),
                description = state.groupDescription.trim(),
                currency = state.selectedCurrency?.code ?: "EUR",
                extraCurrencies = state.extraCurrencies.map { it.code },
                mainImagePath = state.localGroupImagePath,
                context = state.groupContext,
                budgetAmount = parsedBudgetAmount,
                budgetCycle = state.budgetCycle
            )

            updateGroupUseCase(updatedGroup)
                .onSuccess {
                    val syncResult = syncMemberChanges(group, membersToAdd, membersToRemove)
                    initialGroup = updatedGroup.copy(members = syncResult.committedMembers)
                    if (!syncResult.hasRemovalFailure) {
                        completeGroupUpdate(group.id, updatedGroup, syncResult.hasAddFailure, onSuccess)
                    }
                }
                .onFailure { e ->
                    emitGroupUpdateFailure(e)
                }
        }
    }

    private suspend fun isMemberAdditionBlocked(
        groupId: String,
        state: CreateEditGroupUiState,
        membersToAdd: List<User>
    ): Boolean {
        if (membersToAdd.isEmpty()) return false
        val memberLimitResult = featureGateService.checkLimit(
            limit = GatedLimit.MAX_MEMBERS_PER_GROUP,
            currentCount = state.selectedMembers.size,
            groupId = groupId
        ).firstOrNull()
        if (memberLimitResult is LimitResult.Blocked) {
            handleMembersLimitBlocked(memberLimitResult)
            return true
        }
        return false
    }

    private suspend fun completeGroupUpdate(
        groupId: String,
        updatedGroup: Group,
        hasAddFailure: Boolean,
        onSuccess: () -> Unit
    ) {
        if (getSelectedGroupIdUseCase().firstOrNull() == groupId) {
            setSelectedGroupUseCase(groupId, updatedGroup.name, updatedGroup.currency)
        }
        telemetryTracker.trackEvent("group_updated", mapOf("group_id" to groupId))
        _uiState.update { it.copy(isLoading = false) }
        val message = if (hasAddFailure) {
            UiText.StringResource(R.string.group_edit_success_saved_with_errors)
        } else {
            UiText.StringResource(R.string.group_edit_success_saved)
        }
        _actions.emit(CreateEditGroupUiAction.ShowSuccess(message))
        onSuccess()
    }

    private suspend fun validateMemberRemovals(
        group: Group,
        membersToAdd: List<User>,
        membersToRemove: List<String>
    ): Boolean {
        if (membersToAdd.isEmpty() && group.members.all { it in membersToRemove }) {
            val errorMessage = CannotRemoveMemberException.Reason.LAST_MEMBER.toUiText()
            _uiState.update { it.copy(isLoading = false, error = errorMessage) }
            _actions.emit(CreateEditGroupUiAction.ShowError(errorMessage))
            return false
        }

        val nonRemovableReasons = try {
            getNonRemovableGroupMembersUseCase(group.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to validate member removals for group ${group.id}")
            val errorMessage = UiText.StringResource(R.string.group_error_remove_member_failed)
            _uiState.update { it.copy(isLoading = false, error = errorMessage) }
            _actions.emit(CreateEditGroupUiAction.ShowError(errorMessage))
            return false
        }

        val blockedReason = membersToRemove.firstNotNullOfOrNull { userId ->
            nonRemovableReasons[userId]
        }
        if (blockedReason != null) {
            val errorMessage = blockedReason.toUiText()
            _uiState.update { it.copy(isLoading = false, error = errorMessage) }
            _actions.emit(CreateEditGroupUiAction.ShowError(errorMessage))
            return false
        }
        return true
    }

    private data class MemberSyncResult(
        val hasAddFailure: Boolean,
        val hasRemovalFailure: Boolean,
        val committedMembers: List<String>
    )

    private suspend fun syncMemberChanges(
        group: Group,
        membersToAdd: List<User>,
        membersToRemove: List<String>
    ): MemberSyncResult {
        var hasAddFailure = false
        var hasRemovalFailure = false
        var committedMembers = group.members
        if (membersToAdd.isNotEmpty()) {
            addGroupMembersUseCase(group.id, membersToAdd)
                .onSuccess {
                    committedMembers = (committedMembers + membersToAdd.map { it.userId }).distinct()
                }
                .onFailure { e ->
                    Timber.e(e, "Failed to add members to group ${group.id}")
                    hasAddFailure = true
                }
        }
        if (membersToRemove.isNotEmpty()) {
            for (userId in membersToRemove) {
                removeGroupMemberUseCase(group.id, userId)
                    .onSuccess {
                        committedMembers = committedMembers.filter { it != userId }
                    }
                    .onFailure { e ->
                        Timber.e(e, "Failed to remove member $userId from group ${group.id}")
                        hasRemovalFailure = true
                        val message = when (e) {
                            is CannotRemoveMemberException -> e.reason.toUiText()
                            is GroupArchivedException ->
                                UiText.StringResource(DesignSystemR.string.group_error_archived)
                            else -> UiText.StringResource(R.string.group_error_remove_member_failed)
                        }
                        _uiState.update { it.copy(isLoading = false, error = message) }
                        _actions.emit(CreateEditGroupUiAction.ShowError(message))
                    }
            }
        }
        return MemberSyncResult(
            hasAddFailure = hasAddFailure,
            hasRemovalFailure = hasRemovalFailure,
            committedMembers = committedMembers
        )
    }

    private suspend fun emitGroupUpdateFailure(e: Throwable) {
        Timber.e(e, "Failed to save group details")
        val errorMessage = when (e) {
            is CannotRemoveCurrencyException ->
                UiText.StringResource(R.string.group_remove_currency_error_in_use, e.currencyCode)
            is GroupArchivedException -> UiText.StringResource(DesignSystemR.string.group_error_archived)
            else -> UiText.StringResource(R.string.group_error_creation_failed)
        }
        _uiState.update {
            it.copy(
                isLoading = false,
                error = errorMessage
            )
        }
        _actions.emit(
            CreateEditGroupUiAction.ShowError(errorMessage)
        )
    }

    private fun checkLimitsAndCreateGroup(onSuccess: () -> Unit) {
        scope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val currentGroups = getUserGroupsFlowUseCase().firstOrNull() ?: emptyList()
            val currentUserId = authenticationService.currentUserId()
            val ownedGroupsCount = currentGroups.count { it.createdBy == currentUserId }
            featureGateService.checkLimit(GatedLimit.MAX_OWNED_GROUPS_COUNT, ownedGroupsCount)
                .collect { limitResult ->
                    when (limitResult) {
                        is LimitResult.Allowed -> checkMemberLimitAndCreateGroup(onSuccess)
                        is LimitResult.Blocked -> handleGroupsLimitBlocked(limitResult)
                    }
                }
        }
    }

    private suspend fun checkMemberLimitAndCreateGroup(onSuccess: () -> Unit) {
        val membersCount = _uiState.value.selectedMembers.size
        featureGateService.checkLimit(GatedLimit.MAX_MEMBERS_PER_GROUP, membersCount, groupId = null)
            .collect { memberLimitResult ->
                when (memberLimitResult) {
                    is LimitResult.Allowed -> createGroup(onSuccess)
                    is LimitResult.Blocked -> handleMembersLimitBlocked(memberLimitResult)
                }
            }
    }

    private suspend fun handleGroupsLimitBlocked(limitResult: LimitResult.Blocked) {
        telemetryTracker.trackLimitGateBlocked(
            limit = GatedLimit.MAX_OWNED_GROUPS_COUNT,
            entryPoint = MonetizationTelemetry.GateEntryPoint.GROUP_SUBMIT,
            upgradePrompted = limitResult.upgradeRequired
        )
        if (limitResult.upgradeRequired) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    proPreviewPrompt = ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.UNLIMITED_GROUPS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_CREATION
                    )
                )
            }
        } else {
            val errorRes = UiText.StringResource(R.string.group_error_limit_groups_exceeded)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = errorRes
                )
            }
            _actions.emit(CreateEditGroupUiAction.ShowError(errorRes))
        }
    }

    private suspend fun handleMembersLimitBlocked(memberLimitResult: LimitResult.Blocked) {
        telemetryTracker.trackLimitGateBlocked(
            limit = GatedLimit.MAX_MEMBERS_PER_GROUP,
            entryPoint = MonetizationTelemetry.GateEntryPoint.GROUP_MEMBER_SUBMIT,
            upgradePrompted = memberLimitResult.upgradeRequired
        )
        if (memberLimitResult.upgradeRequired) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    proPreviewPrompt = ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.EXPANDED_GROUP_MEMBERS,
                        entrySource = MonetizationTelemetry.EntrySource.GROUP_MEMBER_LIMIT
                    )
                )
            }
        } else {
            val errorRes = UiText.StringResource(
                R.string.group_error_limit_members_registered_exceeded,
                appConfigService.maxMembersPerGroup.value
            )
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = errorRes
                )
            }
            _actions.emit(CreateEditGroupUiAction.ShowError(errorRes))
        }
    }

    private fun createGroup(onSuccess: () -> Unit) {
        scope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val state = _uiState.value
            val groupName = state.groupName.trim()
            val decimalDigits = state.selectedCurrency?.decimalDigits ?: DomainConstants.DEFAULT_DECIMAL_PLACES
            val parsedBudgetAmount = parseOptionalBudgetAmount(state.budgetAmountInput, decimalDigits)

            createGroupUseCase(
                Group(
                    name = groupName,
                    description = state.groupDescription.trim(),
                    currency = state.selectedCurrency?.code ?: appConfigService.defaultCurrencyCode.value,
                    extraCurrencies = state.extraCurrencies.map { it.code },
                    members = state.selectedMembers.map { it.userId },
                    mainImagePath = state.localGroupImagePath,
                    context = state.groupContext,
                    budgetAmount = parsedBudgetAmount,
                    budgetCycle = state.budgetCycle
                ),
                state.selectedMembers
            ).onSuccess { groupId ->
                setSelectedGroupUseCase(
                    groupId,
                    state.groupName.trim(),
                    state.selectedCurrency?.code ?: appConfigService.defaultCurrencyCode.value
                )
                _uiState.update { it.copy(isLoading = false) }
                telemetryTracker.trackEvent(
                    "group_created",
                    mapOf(
                        "currency" to (state.selectedCurrency?.code ?: ""),
                        "context" to state.groupContext.name
                    )
                )
                _actions.emit(
                    CreateEditGroupUiAction.ShowSuccess(
                        UiText.StringResource(R.string.group_created_success, groupName)
                    )
                )
                onSuccess()
            }.onFailure { e ->
                Timber.e(e, "Failed to create group")
                _uiState.update {
                    it.copy(isLoading = false, error = UiText.StringResource(R.string.group_error_creation_failed))
                }
                _actions.emit(
                    CreateEditGroupUiAction.ShowError(UiText.StringResource(R.string.group_error_creation_failed))
                )
            }
        }
    }
}

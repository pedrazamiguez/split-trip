package es.pedrazamiguez.splittrip.features.group.di

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.navigation.NavigationProvider
import es.pedrazamiguez.splittrip.core.designsystem.navigation.TabGraphContributor
import es.pedrazamiguez.splittrip.core.designsystem.navigation.UpgradeNavigator
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.screen.ScreenUiProvider
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.DebtSimplificationService
import es.pedrazamiguez.splittrip.domain.service.EmailValidationService
import es.pedrazamiguez.splittrip.domain.service.GroupImageStorageService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.usecase.auth.IsUserAnonymousUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.AreMemberSettlementsResolvedUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetCashWithdrawalsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetGroupContributionsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetGroupSettlementsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetMemberBalancesFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetSettlementSuggestionsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.currency.GetExchangeRateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.currency.GetSupportedCurrenciesUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetGroupExpensesFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.AddGroupMembersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.ArchiveGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.CreateGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.DeleteGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupCurrenciesInUseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetNonRemovableGroupMembersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetUserGroupsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.LeaveGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.ObserveGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.RemoveGroupMemberUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.UpdateGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetSelectedGroupIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetUserDefaultCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetSelectedGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.GetGroupSubunitsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.SearchUsersByEmailUseCase
import es.pedrazamiguez.splittrip.features.group.navigation.impl.GroupsNavigationProviderImpl
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.GroupUiMapper
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.LeaveWizardUiMapper
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.impl.GroupUiMapperImpl
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.impl.LeaveWizardUiMapperImpl
import es.pedrazamiguez.splittrip.features.group.presentation.screen.impl.CreateGroupScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.group.presentation.screen.impl.EditGroupScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.group.presentation.screen.impl.GroupDetailScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.group.presentation.screen.impl.GroupsScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.CreateEditGroupViewModel
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.GroupDetailViewModel
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.GroupsViewModel
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupImageEventHandler
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupImageEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupMemberEventHandler
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupMemberEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupNavigationEventHandler
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupNavigationEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupSubmitEventHandler
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.CreateEditGroupSubmitEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.GroupBudgetEditEventHandler
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.GroupBudgetEditEventHandlerImpl
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.GroupLeaveWizardEventHandler
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler.GroupLeaveWizardEventHandlerImpl
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val groupsUiModule = module {

    single<GroupUiMapper> {
        GroupUiMapperImpl(
            localeProvider = get<LocaleProvider>(),
            resourceProvider = get<ResourceProvider>(),
            userUiMapper = get<UserUiMapper>()
        )
    }

    single<LeaveWizardUiMapper> {
        LeaveWizardUiMapperImpl(
            formattingHelper = get<FormattingHelper>(),
            resourceProvider = get<ResourceProvider>(),
            userUiMapper = get<UserUiMapper>(),
            debtSimplificationService = get<DebtSimplificationService>()
        )
    }

    factory<CreateEditGroupNavigationEventHandler> {
        CreateEditGroupNavigationEventHandlerImpl()
    }

    factory<CreateEditGroupImageEventHandler> {
        val groupImageStorageService = get<GroupImageStorageService>()
        val featureGateService = get<FeatureGateService>()
        val telemetryTracker = get<TelemetryTracker>()
        CreateEditGroupImageEventHandlerImpl(
            groupImageStorageService = groupImageStorageService,
            featureGateService = featureGateService,
            telemetryTracker = telemetryTracker
        )
    }

    factory<CreateEditGroupSubmitEventHandler> {
        val createGroupUseCase = get<CreateGroupUseCase>()
        val updateGroupUseCase = get<UpdateGroupUseCase>()
        val getUserGroupsFlowUseCase = get<GetUserGroupsFlowUseCase>()
        val featureGateService = get<FeatureGateService>()
        val telemetryTracker = get<TelemetryTracker>()
        val appConfigService = get<AppConfigService>()
        val addGroupMembersUseCase = get<AddGroupMembersUseCase>()
        val removeGroupMemberUseCase = get<RemoveGroupMemberUseCase>()
        val getNonRemovableGroupMembersUseCase = get<GetNonRemovableGroupMembersUseCase>()
        val setSelectedGroupUseCase = get<SetSelectedGroupUseCase>()
        val getSelectedGroupIdUseCase = get<GetSelectedGroupIdUseCase>()
        val authenticationService = get<AuthenticationService>()
        CreateEditGroupSubmitEventHandlerImpl(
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
    }

    factory<CreateEditGroupMemberEventHandler> {
        val searchUsersByEmailUseCase = get<SearchUsersByEmailUseCase>()
        val emailValidationService = get<EmailValidationService>()
        val getMemberProfilesUseCase = get<GetMemberProfilesUseCase>()
        val authenticationService = get<AuthenticationService>()
        val telemetryTracker = get<TelemetryTracker>()
        CreateEditGroupMemberEventHandlerImpl(
            searchUsersByEmailUseCase = searchUsersByEmailUseCase,
            emailValidationService = emailValidationService,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            authenticationService = authenticationService,
            telemetryTracker = telemetryTracker
        )
    }

    viewModel {
        val navigationEventHandler = get<CreateEditGroupNavigationEventHandler>()
        val imageEventHandler = get<CreateEditGroupImageEventHandler>()
        val submitEventHandler = get<CreateEditGroupSubmitEventHandler>()
        val createEditGroupMemberEventHandler = get<CreateEditGroupMemberEventHandler>()
        val getGroupByIdUseCase = get<GetGroupByIdUseCase>()
        val getSupportedCurrenciesUseCase = get<GetSupportedCurrenciesUseCase>()
        val getUserDefaultCurrencyUseCase = get<GetUserDefaultCurrencyUseCase>()
        val getMemberProfilesUseCase = get<GetMemberProfilesUseCase>()
        val groupUiMapper = get<GroupUiMapper>()
        val featureGateService = get<FeatureGateService>()
        val appConfigService = get<AppConfigService>()
        val authenticationService = get<AuthenticationService>()
        val getUserGroupsFlowUseCase = get<GetUserGroupsFlowUseCase>()
        val getGroupCurrenciesInUseUseCase = get<GetGroupCurrenciesInUseUseCase>()
        val getNonRemovableGroupMembersUseCase = get<GetNonRemovableGroupMembersUseCase>()
        val telemetryTracker = get<TelemetryTracker>()

        CreateEditGroupViewModel(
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
            telemetryTracker = telemetryTracker
        )
    }

    viewModel {
        val getUserGroupsFlowUseCase = get<GetUserGroupsFlowUseCase>()
        val deleteGroupUseCase = get<DeleteGroupUseCase>()
        val getMemberProfilesUseCase = get<GetMemberProfilesUseCase>()
        val groupUiMapper = get<GroupUiMapper>()
        val isUserAnonymousUseCase = get<IsUserAnonymousUseCase>()
        val authenticationService = get<AuthenticationService>()
        val archiveGroupUseCase = get<ArchiveGroupUseCase>()
        val groupLeaveWizardEventHandler = get<GroupLeaveWizardEventHandler>()
        val groupBudgetEditEventHandler = get<GroupBudgetEditEventHandler>()
        val telemetryTracker = get<TelemetryTracker>()
        GroupsViewModel(
            getUserGroupsFlowUseCase = getUserGroupsFlowUseCase,
            deleteGroupUseCase = deleteGroupUseCase,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            groupUiMapper = groupUiMapper,
            isUserAnonymousUseCase = isUserAnonymousUseCase,
            authenticationService = authenticationService,
            archiveGroupUseCase = archiveGroupUseCase,
            leaveWizardEventHandler = groupLeaveWizardEventHandler,
            budgetEditEventHandler = groupBudgetEditEventHandler,
            telemetryTracker = telemetryTracker
        )
    }

    factory<GroupLeaveWizardEventHandler> {
        val authenticationService = get<AuthenticationService>()
        val observeGroupUseCase = get<ObserveGroupUseCase>()
        val getGroupExpensesFlowUseCase = get<GetGroupExpensesFlowUseCase>()
        val getGroupContributionsFlowUseCase = get<GetGroupContributionsFlowUseCase>()
        val getCashWithdrawalsFlowUseCase = get<GetCashWithdrawalsFlowUseCase>()
        val getGroupSubunitsFlowUseCase = get<GetGroupSubunitsFlowUseCase>()
        val getMemberBalancesFlowUseCase = get<GetMemberBalancesFlowUseCase>()
        val getSettlementSuggestionsUseCase = get<GetSettlementSuggestionsUseCase>()
        val areMemberSettlementsResolvedUseCase = get<AreMemberSettlementsResolvedUseCase>()
        val getMemberProfilesUseCase = get<GetMemberProfilesUseCase>()
        val leaveGroupUseCase = get<LeaveGroupUseCase>()
        val leaveWizardUiMapper = get<LeaveWizardUiMapper>()
        val getGroupSettlementsFlowUseCase = get<GetGroupSettlementsFlowUseCase>()

        GroupLeaveWizardEventHandlerImpl(
            authenticationService = authenticationService,
            observeGroupUseCase = observeGroupUseCase,
            getGroupExpensesFlowUseCase = getGroupExpensesFlowUseCase,
            getGroupContributionsFlowUseCase = getGroupContributionsFlowUseCase,
            getCashWithdrawalsFlowUseCase = getCashWithdrawalsFlowUseCase,
            getGroupSubunitsFlowUseCase = getGroupSubunitsFlowUseCase,
            getMemberBalancesFlowUseCase = getMemberBalancesFlowUseCase,
            getSettlementSuggestionsUseCase = getSettlementSuggestionsUseCase,
            areMemberSettlementsResolvedUseCase = areMemberSettlementsResolvedUseCase,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            leaveGroupUseCase = leaveGroupUseCase,
            leaveWizardUiMapper = leaveWizardUiMapper,
            getGroupSettlementsFlowUseCase = getGroupSettlementsFlowUseCase
        )
    }

    factory<GroupBudgetEditEventHandler> {
        val getGroupByIdUseCase = get<GetGroupByIdUseCase>()
        val updateGroupUseCase = get<UpdateGroupUseCase>()
        val groupUiMapper = get<GroupUiMapper>()

        GroupBudgetEditEventHandlerImpl(
            getGroupByIdUseCase = getGroupByIdUseCase,
            updateGroupUseCase = updateGroupUseCase,
            groupUiMapper = groupUiMapper
        )
    }

    viewModel {
        val observeGroupUseCase = get<ObserveGroupUseCase>()
        val getGroupSubunitsFlowUseCase = get<GetGroupSubunitsFlowUseCase>()
        val getUserGroupsFlowUseCase = get<GetUserGroupsFlowUseCase>()
        val getMemberProfilesUseCase = get<GetMemberProfilesUseCase>()
        val groupUiMapper = get<GroupUiMapper>()
        val authenticationService = get<AuthenticationService>()
        val deleteGroupUseCase = get<DeleteGroupUseCase>()
        val getGroupSettlementsFlowUseCase = get<GetGroupSettlementsFlowUseCase>()
        val groupLeaveWizardEventHandler =
            get<GroupLeaveWizardEventHandler>()
        val groupBudgetEditEventHandler = get<GroupBudgetEditEventHandler>()
        val getExchangeRateUseCase = get<GetExchangeRateUseCase>()

        GroupDetailViewModel(
            observeGroupUseCase = observeGroupUseCase,
            getGroupSubunitsFlowUseCase = getGroupSubunitsFlowUseCase,
            getUserGroupsFlowUseCase = getUserGroupsFlowUseCase,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            groupUiMapper = groupUiMapper,
            authenticationService = authenticationService,
            deleteGroupUseCase = deleteGroupUseCase,
            getGroupSettlementsFlowUseCase = getGroupSettlementsFlowUseCase,
            leaveWizardEventHandler = groupLeaveWizardEventHandler,
            budgetEditEventHandler = groupBudgetEditEventHandler,
            getExchangeRateUseCase = getExchangeRateUseCase
        )
    }

    factory {
        GroupsNavigationProviderImpl(
            graphContributors = getAll<TabGraphContributor>()
        )
    } bind NavigationProvider::class

    single {
        val getUserGroupsFlowUseCase = get<GetUserGroupsFlowUseCase>()
        val authenticationService = get<AuthenticationService>()
        val featureGateService = get<FeatureGateService>()
        val upgradeNavigator = get<UpgradeNavigator>()
        val telemetryTracker = get<TelemetryTracker>()
        GroupsScreenUiProviderImpl(
            getUserGroupsFlowUseCase = getUserGroupsFlowUseCase,
            authenticationService = authenticationService,
            featureGateService = featureGateService,
            upgradeNavigator = upgradeNavigator,
            telemetryTracker = telemetryTracker
        )
    } bind ScreenUiProvider::class
    single { CreateGroupScreenUiProviderImpl() } bind ScreenUiProvider::class
    single { GroupDetailScreenUiProviderImpl() } bind ScreenUiProvider::class
    single { EditGroupScreenUiProviderImpl() } bind ScreenUiProvider::class
}

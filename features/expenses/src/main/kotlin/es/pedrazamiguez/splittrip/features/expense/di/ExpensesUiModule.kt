package es.pedrazamiguez.splittrip.features.expense.di

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.navigation.NavigationProvider
import es.pedrazamiguez.splittrip.core.designsystem.navigation.Routes
import es.pedrazamiguez.splittrip.core.designsystem.navigation.TabGraphContributor
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.screen.ScreenUiProvider
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.service.AddOnCalculationService
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.ExchangeRateCalculationService
import es.pedrazamiguez.splittrip.domain.service.ExpenseCalculatorService
import es.pedrazamiguez.splittrip.domain.service.ExpenseFilterService
import es.pedrazamiguez.splittrip.domain.service.ExpenseValidationService
import es.pedrazamiguez.splittrip.domain.service.ReceiptExtractionService
import es.pedrazamiguez.splittrip.domain.service.RemainderDistributionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.split.ExpenseSplitCalculatorFactory
import es.pedrazamiguez.splittrip.domain.service.split.SplitPreviewService
import es.pedrazamiguez.splittrip.domain.service.split.SubunitAwareSplitService
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetCashWithdrawalsByIdsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetContributionByExpenseIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetGroupContributionsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.currency.GetExchangeRateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.AddExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.AttachReceiptUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.DeleteExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.DownloadReceiptUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.ExtractReceiptFieldsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetAvailableWithdrawalPoolsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetExpenseByIdFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetExpenseByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetGroupExpenseConfigUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetGroupExpensesFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.MaterializeRecurringExpensesUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.PreviewCashExchangeRateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.StopExpenseRecurrenceUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.SuggestExpenseCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.UpdateExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdLocalUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.ObserveGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.ObserveSelectedGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedPaymentMethodUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ObserveLocalAiModelPackStateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetGroupLastUsedCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetGroupLastUsedCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetGroupLastUsedPaymentMethodUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.GetGroupSubunitsFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.GetGroupSubunitsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.features.expense.navigation.impl.ExpenseDetailTabGraphContributorImpl
import es.pedrazamiguez.splittrip.features.expense.navigation.impl.ExpensesNavigationProviderImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseAddOnUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseOptionsUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseSplitUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AiReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ExpenseDetailUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ExpensesFilterUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.LocalAiPackBannerUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ManualReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.PaymentStatusBadgeUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ReceiptAutoFillErrorUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.screen.impl.AddExpenseScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.screen.impl.ExpenseDetailScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.screen.impl.ExpensesFilterScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.screen.impl.ExpensesScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.screen.impl.ReceiptViewerScreenUiProviderImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.AddExpenseViewModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.ExpenseDetailViewModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.ExpensesFilterViewModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.ExpensesUseCases
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.ExpensesViewModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.AddOnCrudDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.AddOnEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.AddOnExchangeRateDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.CashRateDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.CategorySuggestionEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.ConfigEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.CurrencyEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.EntitySplitFlattenDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.FormEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.IntraSubunitSplitDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.ReceiptAutoFillEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SaveLastUsedPreferencesBundle
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SplitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SplitRowMappingDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubmitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubmitResultDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubunitSplitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.WithdrawalPoolSelectionDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.strategy.ExpenseFlowStrategyFactory
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val expensesUiModule = module {

    factory {
        PaymentStatusBadgeUiMapper(
            formattingHelper = get<FormattingHelper>(),
            resourceProvider = get<ResourceProvider>()
        )
    }

    single {
        val entitySplitFlattenDelegate = EntitySplitFlattenDelegate(
            splitPreviewService = get<SplitPreviewService>(),
            remainderDistributionService = get<RemainderDistributionService>()
        )

        AddExpenseSplitUiMapper(
            localeProvider = get<LocaleProvider>(),
            formattingHelper = get<FormattingHelper>(),
            splitPreviewService = get<SplitPreviewService>(),
            entitySplitFlattenDelegate = entitySplitFlattenDelegate,
            userUiMapper = get<UserUiMapper>()
        )
    }

    single {
        AddExpenseOptionsUiMapper(
            resourceProvider = get<ResourceProvider>(),
            formattingHelper = get<FormattingHelper>()
        )
    }

    single { AddExpenseAddOnUiMapper() }

    single {
        AiReceiptQuotaUiMapper(
            resourceProvider = get<ResourceProvider>()
        )
    }

    single {
        ManualReceiptQuotaUiMapper(
            resourceProvider = get<ResourceProvider>()
        )
    }

    single {
        LocalAiPackBannerUiMapper(
            localeProvider = get<LocaleProvider>()
        )
    }

    single { ReceiptAutoFillErrorUiMapper() }

    single {
        AddExpenseUiMapper(
            localeProvider = get<LocaleProvider>(),
            resourceProvider = get<ResourceProvider>(),
            splitMapper = get<AddExpenseSplitUiMapper>(),
            addOnMapper = get<AddExpenseAddOnUiMapper>(),
            splitPreviewService = get<SplitPreviewService>(),
            addExpenseOptionsUiMapper = get<AddExpenseOptionsUiMapper>(),
            remainderDistributionService = get<RemainderDistributionService>(),
            formattingHelper = get<FormattingHelper>()
        )
    }

    single {
        ExpenseUiMapper(
            localeProvider = get<LocaleProvider>(),
            resourceProvider = get<ResourceProvider>(),
            paymentStatusBadgeUiMapper = get<PaymentStatusBadgeUiMapper>(),
            userUiMapper = get<UserUiMapper>()
        )
    }

    viewModel {
        val expensesUseCases = ExpensesUseCases(
            getGroupExpensesFlowUseCase = get<GetGroupExpensesFlowUseCase>(),
            deleteExpenseUseCase = get<DeleteExpenseUseCase>(),
            getGroupByIdUseCase = get<GetGroupByIdUseCase>(),
            getMemberProfilesUseCase = get<GetMemberProfilesUseCase>(),
            getGroupContributionsFlowUseCase = get<GetGroupContributionsFlowUseCase>(),
            getGroupSubunitsFlowUseCase = get<GetGroupSubunitsFlowUseCase>(),
            getExpenseByIdFlowUseCase = get<GetExpenseByIdFlowUseCase>(),
            updateExpenseUseCase = get<UpdateExpenseUseCase>(),
            materializeRecurringExpensesUseCase = get<MaterializeRecurringExpensesUseCase>(),
            stopExpenseRecurrenceUseCase = get<StopExpenseRecurrenceUseCase>()
        )

        ExpensesViewModel(
            useCases = expensesUseCases,
            expenseUiMapper = get<ExpenseUiMapper>(),
            authenticationService = get<AuthenticationService>(),
            observeGroupUseCase = get<ObserveGroupUseCase>(),
            expenseFilterService = get<ExpenseFilterService>(),
            telemetryTracker = get<TelemetryTracker>()
        )
    }

    // ── AddExpense ViewModel with co-created handlers ───────────────────
    // Handlers are created inside the viewModel block so the SAME instances
    // are shared between the ViewModel and cross-handler references
    // (e.g., ConfigEventHandler calls CurrencyEventHandler.fetchRate()).

    viewModel { params ->
        val expenseId = params.getOrNull<String>()
        val addExpenseUiMapper = get<AddExpenseUiMapper>()
        val addExpenseOptionsUiMapper = get<AddExpenseOptionsUiMapper>()
        val addExpenseSplitUiMapper = get<AddExpenseSplitUiMapper>()
        val formattingHelper = get<FormattingHelper>()
        val appConfigService = get<AppConfigService>()

        val splitRowMappingDelegate = SplitRowMappingDelegate(
            splitCalculatorFactory = get<ExpenseSplitCalculatorFactory>(),
            splitPreviewService = get<SplitPreviewService>(),
            formattingHelper = formattingHelper
        )

        val splitEventHandler = SplitEventHandler(
            splitCalculatorFactory = get<ExpenseSplitCalculatorFactory>(),
            splitPreviewService = get<SplitPreviewService>(),
            formattingHelper = formattingHelper,
            splitRowMappingDelegate = splitRowMappingDelegate,
            appConfigService = appConfigService
        )

        val intraSubunitSplitDelegate = IntraSubunitSplitDelegate(
            splitCalculatorFactory = get<ExpenseSplitCalculatorFactory>(),
            splitPreviewService = get<SplitPreviewService>(),
            subunitAwareSplitService = get<SubunitAwareSplitService>(),
            remainderDistributionService = get<RemainderDistributionService>(),
            formattingHelper = formattingHelper
        )

        val subunitSplitEventHandler = SubunitSplitEventHandler(
            splitPreviewService = get<SplitPreviewService>(),
            addExpenseSplitMapper = addExpenseSplitUiMapper,
            intraSubunitSplitDelegate = intraSubunitSplitDelegate,
            splitRowMappingDelegate = splitRowMappingDelegate,
            appConfigService = appConfigService
        )

        val withdrawalPoolSelectionDelegate = WithdrawalPoolSelectionDelegate(
            getAvailableWithdrawalPoolsUseCase = get<GetAvailableWithdrawalPoolsUseCase>(),
            addExpenseOptionsMapper = addExpenseOptionsUiMapper
        )

        val cashRateDelegate = CashRateDelegate(
            previewCashExchangeRateUseCase = get<PreviewCashExchangeRateUseCase>(),
            expenseCalculatorService = get<ExpenseCalculatorService>(),
            splitPreviewService = get<SplitPreviewService>(),
            addExpenseOptionsMapper = addExpenseOptionsUiMapper
        )

        val currencyEventHandler = CurrencyEventHandler(
            getExchangeRateUseCase = get<GetExchangeRateUseCase>(),
            exchangeRateCalculationService = get<ExchangeRateCalculationService>(),
            addExpenseOptionsMapper = addExpenseOptionsUiMapper,
            withdrawalPoolSelectionDelegate = withdrawalPoolSelectionDelegate,
            cashRateDelegate = cashRateDelegate
        )

        val featureGateService = get<FeatureGateService>()
        val aiReceiptQuotaUiMapper = get<AiReceiptQuotaUiMapper>()
        val manualReceiptQuotaUiMapper = get<ManualReceiptQuotaUiMapper>()

        val configEventHandler = ConfigEventHandler(
            getGroupExpenseConfigUseCase = get<GetGroupExpenseConfigUseCase>(),
            getGroupLastUsedCurrencyUseCase = get<GetGroupLastUsedCurrencyUseCase>(),
            getGroupLastUsedPaymentMethodUseCase = get<GetGroupLastUsedPaymentMethodUseCase>(),
            getGroupLastUsedCategoryUseCase = get<GetGroupLastUsedCategoryUseCase>(),
            getMemberProfilesUseCase = get<GetMemberProfilesUseCase>(),
            authenticationService = get<AuthenticationService>(),
            addExpenseOptionsMapper = addExpenseOptionsUiMapper,
            addExpenseSplitMapper = addExpenseSplitUiMapper,
            addExpenseUiMapper = addExpenseUiMapper,
            receiptExtractionService = get<ReceiptExtractionService>(),
            featureGateService = featureGateService,
            aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
            manualReceiptQuotaUiMapper = manualReceiptQuotaUiMapper,
            userUiMapper = get<UserUiMapper>()
        )

        val submitResultDelegate = SubmitResultDelegate(
            saveLastUsedPreferences = SaveLastUsedPreferencesBundle(
                setGroupLastUsedCurrencyUseCase = get<SetGroupLastUsedCurrencyUseCase>(),
                setGroupLastUsedPaymentMethodUseCase = get<SetGroupLastUsedPaymentMethodUseCase>(),
                setGroupLastUsedCategoryUseCase = get<SetGroupLastUsedCategoryUseCase>()
            ),
            formattingHelper = formattingHelper,
            telemetryTracker = get<TelemetryTracker>()
        )

        val submitEventHandler = SubmitEventHandler(
            expenseValidationService = get<ExpenseValidationService>(),
            addOnCalculationService = get<AddOnCalculationService>(),
            expenseCalculatorService = get<ExpenseCalculatorService>(),
            remainderDistributionService = get<RemainderDistributionService>(),
            addExpenseUiMapper = addExpenseUiMapper,
            submitResultDelegate = submitResultDelegate,
            telemetryTracker = get<TelemetryTracker>()
        )

        val addOnExchangeRateDelegate = AddOnExchangeRateDelegate(
            exchangeRateCalculationService = get<ExchangeRateCalculationService>(),
            expenseCalculatorService = get<ExpenseCalculatorService>(),
            splitPreviewService = get<SplitPreviewService>(),
            getExchangeRateUseCase = get<GetExchangeRateUseCase>(),
            previewCashExchangeRateUseCase = get<PreviewCashExchangeRateUseCase>()
        )

        val addOnCrudDelegate = AddOnCrudDelegate(
            addExpenseOptionsMapper = addExpenseOptionsUiMapper,
            exchangeRateDelegate = addOnExchangeRateDelegate
        )

        val addOnEventHandler = AddOnEventHandler(
            addOnCalculationService = get<AddOnCalculationService>(),
            exchangeRateCalculationService = get<ExchangeRateCalculationService>(),
            expenseCalculatorService = get<ExpenseCalculatorService>(),
            splitPreviewService = get<SplitPreviewService>(),
            formattingHelper = formattingHelper,
            exchangeRateDelegate = addOnExchangeRateDelegate,
            addOnCrudDelegate = addOnCrudDelegate
        )

        val formEventHandler = FormEventHandler(
            addExpenseUiMapper = addExpenseUiMapper,
            addExpenseOptionsUiMapper = addExpenseOptionsUiMapper,
            attachReceiptUseCase = get<AttachReceiptUseCase>(),
            featureGateService = featureGateService,
            manualReceiptQuotaUiMapper = manualReceiptQuotaUiMapper,
            telemetryTracker = get<TelemetryTracker>()
        )

        val observeLocalAiModelPackStateUseCase = get<ObserveLocalAiModelPackStateUseCase>()
        val localAiPackBannerUiMapper = get<LocalAiPackBannerUiMapper>()
        val receiptAutoFillErrorUiMapper = get<ReceiptAutoFillErrorUiMapper>()
        val receiptAutoFillEventHandler = ReceiptAutoFillEventHandler(
            extractReceiptFieldsUseCase = get<ExtractReceiptFieldsUseCase>(),
            receiptExtractionService = get<ReceiptExtractionService>(),
            formattingHelper = formattingHelper,
            addExpenseUiMapper = addExpenseUiMapper,
            featureGateService = featureGateService,
            aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
            telemetryTracker = get<TelemetryTracker>(),
            observeLocalAiModelPackStateUseCase = observeLocalAiModelPackStateUseCase,
            localAiPackBannerUiMapper = localAiPackBannerUiMapper,
            receiptAutoFillErrorUiMapper = receiptAutoFillErrorUiMapper
        )

        val categorySuggestionEventHandler = CategorySuggestionEventHandler(
            suggestExpenseCategoryUseCase = get<SuggestExpenseCategoryUseCase>(),
            addExpenseOptionsUiMapper = addExpenseOptionsUiMapper
        )

        val expenseFlowStrategyFactory = ExpenseFlowStrategyFactory(
            configEventHandler = configEventHandler,
            addExpenseUseCase = get<AddExpenseUseCase>(),
            updateExpenseUseCase = get<UpdateExpenseUseCase>(),
            getExpenseByIdUseCase = get<GetExpenseByIdUseCase>(),
            getContributionByExpenseIdUseCase = get<GetContributionByExpenseIdUseCase>(),
            addExpenseUiMapper = addExpenseUiMapper,
            getMemberProfilesUseCase = get<GetMemberProfilesUseCase>(),
            getGroupSubunitsUseCase = get<GetGroupSubunitsUseCase>(),
            addOnEventHandler = addOnEventHandler,
            currencyEventHandler = currencyEventHandler
        )

        AddExpenseViewModel(
            expenseId = expenseId,
            configEventHandler = configEventHandler,
            currencyEventHandler = currencyEventHandler,
            splitEventHandler = splitEventHandler,
            subunitSplitEventHandler = subunitSplitEventHandler,
            addOnEventHandler = addOnEventHandler,
            submitEventHandler = submitEventHandler,
            formEventHandler = formEventHandler,
            receiptAutoFillEventHandler = receiptAutoFillEventHandler,
            categorySuggestionEventHandler = categorySuggestionEventHandler,
            strategyFactory = expenseFlowStrategyFactory
        )
    }

    factory {
        ExpensesNavigationProviderImpl(
            graphContributors = listOfNotNull(
                getOrNull<TabGraphContributor>(named(Routes.SPENDING_INSIGHTS_CONTRIBUTOR_QUALIFIER))
            )
        )
    } bind NavigationProvider::class
    factory { ExpenseDetailTabGraphContributorImpl() } bind TabGraphContributor::class

    single {
        ExpensesScreenUiProviderImpl(
            observeSelectedGroupUseCase = get<ObserveSelectedGroupUseCase>()
        )
    } bind ScreenUiProvider::class
    single(named("addExpenseProvider")) { AddExpenseScreenUiProviderImpl(Routes.ADD_EXPENSE) } bind
        ScreenUiProvider::class
    single(named("editExpenseProvider")) { AddExpenseScreenUiProviderImpl(Routes.EDIT_EXPENSE) } bind
        ScreenUiProvider::class
    single { ExpenseDetailScreenUiProviderImpl() } bind ScreenUiProvider::class
    single { ExpensesFilterScreenUiProviderImpl() } bind ScreenUiProvider::class
    single { ReceiptViewerScreenUiProviderImpl() } bind ScreenUiProvider::class

    single {
        ExpenseDetailUiMapper(
            formattingHelper = get<FormattingHelper>(),
            resourceProvider = get<ResourceProvider>(),
            expenseCalculatorService = get<ExpenseCalculatorService>(),
            addOnCalculationService = get<AddOnCalculationService>(),
            paymentStatusBadgeUiMapper = get<PaymentStatusBadgeUiMapper>(),
            userUiMapper = get<UserUiMapper>(),
            localeProvider = get<LocaleProvider>()
        )
    }

    factory {
        ExpensesFilterUiMapper(
            formattingHelper = get<FormattingHelper>(),
            userUiMapper = get<UserUiMapper>(),
            expenseFilterService = get<ExpenseFilterService>()
        )
    }

    viewModel {
        ExpenseDetailViewModel(
            getExpenseByIdFlowUseCase = get<GetExpenseByIdFlowUseCase>(),
            getMemberProfilesUseCase = get<GetMemberProfilesUseCase>(),
            getCashWithdrawalsByIdsUseCase = get<GetCashWithdrawalsByIdsUseCase>(),
            getGroupSubunitsUseCase = get<GetGroupSubunitsUseCase>(),
            deleteExpenseUseCase = get<DeleteExpenseUseCase>(),
            downloadReceiptUseCase = get<DownloadReceiptUseCase>(),
            updateExpenseUseCase = get<UpdateExpenseUseCase>(),
            stopExpenseRecurrenceUseCase = get<StopExpenseRecurrenceUseCase>(),
            authenticationService = get<AuthenticationService>(),
            expenseDetailUiMapper = get<ExpenseDetailUiMapper>(),
            getGroupByIdLocalUseCase = get<GetGroupByIdLocalUseCase>(),
            exchangeRateCalculationService = get<ExchangeRateCalculationService>(),
            remainderDistributionService = get<RemainderDistributionService>()
        )
    }

    viewModel {
        ExpensesFilterViewModel(
            getGroupExpensesFlowUseCase = get<GetGroupExpensesFlowUseCase>(),
            expenseFilterService = get<ExpenseFilterService>(),
            observeGroupUseCase = get<ObserveGroupUseCase>(),
            getMemberProfilesUseCase = get<GetMemberProfilesUseCase>(),
            authenticationService = get<AuthenticationService>(),
            expensesFilterUiMapper = get<ExpensesFilterUiMapper>()
        )
    }
}

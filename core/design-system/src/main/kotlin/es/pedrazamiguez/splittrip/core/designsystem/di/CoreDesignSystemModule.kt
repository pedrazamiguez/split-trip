package es.pedrazamiguez.splittrip.core.designsystem.di

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.ad.InterstitialAdManager
import es.pedrazamiguez.splittrip.core.designsystem.navigation.UpgradeNavigator
import es.pedrazamiguez.splittrip.core.designsystem.navigation.UpgradeNavigatorImpl
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.BudgetPacingUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.viewmodel.SharedViewModel
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.repository.AppConfigRepository
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.usecase.ad.ShouldShowAdsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.ObserveGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.ObserveSelectedGroupUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetSelectedGroupCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetSelectedGroupIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetSelectedGroupNameUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetSelectedGroupUseCase
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val coreDesignSystemModule = module {

    single {
        UserUiMapper(
            resourceProvider = get<ResourceProvider>(),
            localeProvider = get<LocaleProvider>()
        )
    }

    single {
        FormattingHelper(
            localeProvider = get<LocaleProvider>(),
            appConfigService = get<AppConfigService>()
        )
    }

    single {
        BudgetPacingUiMapper(
            formattingHelper = get<FormattingHelper>(),
            resourceProvider = get<ResourceProvider>()
        )
    }

    single {
        InterstitialAdManager(
            appConfigRepository = get<AppConfigRepository>(),
            shouldShowAdsUseCase = get<ShouldShowAdsUseCase>(),
            telemetryTracker = get<TelemetryTracker>()
        )
    }

    single<UpgradeNavigator> {
        UpgradeNavigatorImpl(
            authenticationService = get<AuthenticationService>(),
            telemetryTracker = get<TelemetryTracker>()
        )
    }

    viewModel {
        SharedViewModel(
            getSelectedGroupIdUseCase = get<GetSelectedGroupIdUseCase>(),
            getSelectedGroupNameUseCase = get<GetSelectedGroupNameUseCase>(),
            getSelectedGroupCurrencyUseCase = get<GetSelectedGroupCurrencyUseCase>(),
            setSelectedGroupUseCase = get<SetSelectedGroupUseCase>(),
            observeSelectedGroupUseCase = get<ObserveSelectedGroupUseCase>(),
            observeGroupUseCase = get<ObserveGroupUseCase>()
        )
    }
}

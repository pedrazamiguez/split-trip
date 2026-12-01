package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel

import es.pedrazamiguez.splittrip.domain.usecase.auth.IsUserAnonymousUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignOutUseCase
import es.pedrazamiguez.splittrip.domain.usecase.diagnostic.GetDiagnosticLogsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ConsumeLanguagePillUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetAppLanguageUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetAppThemeUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetShouldShowLanguagePillUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetUserDefaultCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ObserveDeveloperAccessUseCase

data class SettingsUseCases(
    val signOutUseCase: SignOutUseCase,
    val getUserDefaultCurrencyUseCase: GetUserDefaultCurrencyUseCase,
    val getAppLanguageUseCase: GetAppLanguageUseCase,
    val getShouldShowLanguagePillUseCase: GetShouldShowLanguagePillUseCase,
    val consumeLanguagePillUseCase: ConsumeLanguagePillUseCase,
    val getAppThemeUseCase: GetAppThemeUseCase,
    val isUserAnonymousUseCase: IsUserAnonymousUseCase,
    val getDiagnosticLogsUseCase: GetDiagnosticLogsUseCase,
    val observeDeveloperAccessUseCase: ObserveDeveloperAccessUseCase
)

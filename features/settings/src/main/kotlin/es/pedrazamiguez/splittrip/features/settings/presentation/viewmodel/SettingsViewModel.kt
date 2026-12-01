package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.pedrazamiguez.splittrip.core.common.constant.AppConstants
import es.pedrazamiguez.splittrip.domain.enums.AppLanguage
import es.pedrazamiguez.splittrip.domain.enums.AppTheme
import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.SettingsCurrencyUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber

class SettingsViewModel(
    private val settingsUseCases: SettingsUseCases,
    private val settingsCurrencyUiMapper: SettingsCurrencyUiMapper
) : ViewModel() {

    val isAnonymous: StateFlow<Boolean> = settingsUseCases.isUserAnonymousUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(
            stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
            replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
        ),
        initialValue = false
    )

    val isDeveloperModeEnabled: StateFlow<Boolean> =
        settingsUseCases.observeDeveloperAccessUseCase().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
                replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
            ),
            initialValue = false
        )

    val currentCurrency: StateFlow<SettingsCurrencyUiModel?> = combine(
        settingsUseCases.getUserDefaultCurrencyUseCase(),
        settingsUseCases.getAppLanguageUseCase()
    ) { code, _ ->
        val currency = try {
            Currency.fromString(code)
        } catch (_: Exception) {
            Currency.EUR // Fallback to EUR if parsing fails
        }
        settingsCurrencyUiMapper.toUiModel(currency)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(
            stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
            replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
        ),
        initialValue = null
    )

    val currentLanguageCode: StateFlow<String> =
        settingsUseCases.getAppLanguageUseCase().map { langCode ->
            AppLanguage.fromCode(langCode).code
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
                replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
            ),
            initialValue = AppLanguage.fromCode(null).code
        )

    val currentThemeCode: StateFlow<String> =
        settingsUseCases.getAppThemeUseCase().map { themeCode ->
            AppTheme.fromCode(themeCode).code
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
                replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
            ),
            initialValue = AppTheme.fromCode(null).code
        )

    val shouldShowLanguagePill: StateFlow<Boolean> =
        settingsUseCases.getShouldShowLanguagePillUseCase().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
                replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
            ),
            initialValue = false
        )

    fun consumeLanguagePill() {
        viewModelScope.launch {
            settingsUseCases.consumeLanguagePillUseCase()
        }
    }

    private val _hasNotificationPermission = MutableStateFlow(false)
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    fun updateNotificationPermission(hasPermission: Boolean) {
        _hasNotificationPermission.value = hasPermission
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            settingsUseCases.signOutUseCase()
                .onSuccess { onSignedOut() }
                .onFailure { Timber.e(it, "Sign-out failed") }
        }
    }

    fun getDiagnosticLogs(): String = settingsUseCases.getDiagnosticLogsUseCase()
}

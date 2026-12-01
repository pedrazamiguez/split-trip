package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.designsystem.extension.getNameRes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.domain.usecase.auth.IsUserAnonymousUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignOutUseCase
import es.pedrazamiguez.splittrip.domain.usecase.diagnostic.GetDiagnosticLogsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ConsumeLanguagePillUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetAppLanguageUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetAppThemeUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetShouldShowLanguagePillUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetUserDefaultCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ObserveDeveloperAccessUseCase
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.SettingsCurrencyUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl.SettingsCurrencyUiMapperImpl
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.util.Locale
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
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("SettingsViewModel")
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var signOutUseCase: SignOutUseCase
    private lateinit var isUserAnonymousUseCase: IsUserAnonymousUseCase
    private lateinit var getUserDefaultCurrencyUseCase: GetUserDefaultCurrencyUseCase
    private lateinit var getAppLanguageUseCase: GetAppLanguageUseCase
    private lateinit var getShouldShowLanguagePillUseCase: GetShouldShowLanguagePillUseCase
    private lateinit var consumeLanguagePillUseCase: ConsumeLanguagePillUseCase
    private lateinit var getAppThemeUseCase: GetAppThemeUseCase
    private lateinit var getDiagnosticLogsUseCase: GetDiagnosticLogsUseCase
    private lateinit var observeDeveloperAccessUseCase: ObserveDeveloperAccessUseCase
    private lateinit var localeProvider: LocaleProvider
    private lateinit var settingsCurrencyUiMapper: SettingsCurrencyUiMapper

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        signOutUseCase = mockk()
        isUserAnonymousUseCase = mockk()
        getUserDefaultCurrencyUseCase = mockk()
        getAppLanguageUseCase = mockk()
        getShouldShowLanguagePillUseCase = mockk()
        consumeLanguagePillUseCase = mockk()
        getAppThemeUseCase = mockk()
        getDiagnosticLogsUseCase = mockk()
        observeDeveloperAccessUseCase = mockk()
        localeProvider = mockk()

        every { isUserAnonymousUseCase() } returns flowOf(false)
        every { getAppLanguageUseCase() } returns flowOf(null)
        every { getShouldShowLanguagePillUseCase() } returns flowOf(false)
        every { getAppThemeUseCase() } returns flowOf("system")
        every { getDiagnosticLogsUseCase() } returns "mock logs"
        every { observeDeveloperAccessUseCase() } returns flowOf(false)
        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        settingsCurrencyUiMapper = SettingsCurrencyUiMapperImpl(
            formattingHelper = FormattingHelper(localeProvider = localeProvider)
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        mapper: SettingsCurrencyUiMapper = settingsCurrencyUiMapper
    ): SettingsViewModel = SettingsViewModel(
        settingsUseCases = SettingsUseCases(
            signOutUseCase = signOutUseCase,
            getUserDefaultCurrencyUseCase = getUserDefaultCurrencyUseCase,
            getAppLanguageUseCase = getAppLanguageUseCase,
            getShouldShowLanguagePillUseCase = getShouldShowLanguagePillUseCase,
            consumeLanguagePillUseCase = consumeLanguagePillUseCase,
            getAppThemeUseCase = getAppThemeUseCase,
            isUserAnonymousUseCase = isUserAnonymousUseCase,
            getDiagnosticLogsUseCase = getDiagnosticLogsUseCase,
            observeDeveloperAccessUseCase = observeDeveloperAccessUseCase
        ),
        settingsCurrencyUiMapper = mapper
    )

    // ── currentCurrency StateFlow ───────────────────────────────────────────

    @Nested
    @DisplayName("currentCurrency")
    inner class CurrentCurrency {

        @Test
        fun `emits mapped SettingsCurrencyUiModel with disambiguated symbol from use case flow`() =
            runTest(testDispatcher) {
                every { getUserDefaultCurrencyUseCase() } returns flowOf("ARS")

                val viewModel = createViewModel()

                val collectJob = launch { viewModel.currentCurrency.collect {} }
                advanceUntilIdle()

                assertEquals(
                    SettingsCurrencyUiModel(
                        code = "ARS",
                        nameRes = Currency.ARS.getNameRes(),
                        symbol = "AR$",
                        codeWithSymbol = "ARS (AR$)"
                    ),
                    viewModel.currentCurrency.value
                )
                collectJob.cancel()
            }

        @Test
        fun `invalid code falls back to mapped EUR model`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("INVALID_CODE")

            val viewModel = createViewModel()

            val collectJob = launch { viewModel.currentCurrency.collect {} }
            advanceUntilIdle()

            assertEquals(
                SettingsCurrencyUiModel(
                    code = "EUR",
                    nameRes = Currency.EUR.getNameRes(),
                    symbol = "€",
                    codeWithSymbol = "EUR (€)"
                ),
                viewModel.currentCurrency.value
            )
            collectJob.cancel()
        }

        @Test
        fun `initial value is null before flow emits`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")

            val viewModel = createViewModel()
            // Don't advance — check initial value
            assertNull(viewModel.currentCurrency.value)
        }

        @Test
        fun `re-maps currentCurrency when app language changes`() = runTest(testDispatcher) {
            val languageFlow = MutableStateFlow<String?>("en")
            every { localeProvider.getCurrentLocale() } returns Locale.US
            every { getUserDefaultCurrencyUseCase() } returns flowOf("USD")
            every { getAppLanguageUseCase() } returns languageFlow

            val viewModel = createViewModel()
            val collectJob = launch { viewModel.currentCurrency.collect {} }
            advanceUntilIdle()

            assertEquals("$", viewModel.currentCurrency.value?.symbol)

            every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
            languageFlow.value = "es"
            advanceUntilIdle()

            assertEquals("US$", viewModel.currentCurrency.value?.symbol)
            collectJob.cancel()
        }
    }

    // ── updateNotificationPermission ────────────────────────────────────────

    @Nested
    @DisplayName("updateNotificationPermission")
    inner class UpdateNotificationPermission {

        @Test
        fun `updates hasNotificationPermission state`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            val viewModel = createViewModel()

            assertFalse(viewModel.hasNotificationPermission.value)

            viewModel.updateNotificationPermission(true)

            assertTrue(viewModel.hasNotificationPermission.value)
        }
    }

    // ── signOut ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("signOut")
    inner class SignOut {

        @Test
        fun `success calls onSignedOut`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            coEvery { signOutUseCase() } returns Result.success(Unit)

            val viewModel = createViewModel()

            var signedOutCalled = false
            viewModel.signOut { signedOutCalled = true }
            advanceUntilIdle()

            assertTrue(signedOutCalled)
        }

        @Test
        fun `failure does not call onSignedOut`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            coEvery { signOutUseCase() } returns Result.failure(RuntimeException("Error"))

            val viewModel = createViewModel()

            var signedOutCalled = false
            viewModel.signOut { signedOutCalled = true }
            advanceUntilIdle()

            assertFalse(signedOutCalled)
        }
    }

    // ── currentLanguageCode StateFlow ───────────────────────────────────────

    @Nested
    @DisplayName("currentLanguageCode")
    inner class CurrentLanguageCode {

        @Test
        fun `emits Language from use case flow`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getAppLanguageUseCase() } returns flowOf("es")

            val viewModel = createViewModel()

            val collectJob = launch { viewModel.currentLanguageCode.collect {} }
            advanceUntilIdle()

            assertEquals("es", viewModel.currentLanguageCode.value)
            collectJob.cancel()
        }

        @Test
        fun `null language falls back to system locale`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getAppLanguageUseCase() } returns flowOf(null)

            val viewModel = createViewModel()

            val collectJob = launch { viewModel.currentLanguageCode.collect {} }
            advanceUntilIdle()

            val expected = if (Locale.getDefault().language == "es") "es" else "en"
            assertEquals(expected, viewModel.currentLanguageCode.value)
            collectJob.cancel()
        }
    }

    // ── currentThemeCode StateFlow ──────────────────────────────────────────

    @Nested
    @DisplayName("currentThemeCode")
    inner class CurrentThemeCode {

        @Test
        fun `emits Theme from use case flow`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getAppThemeUseCase() } returns flowOf("dark")

            val viewModel = createViewModel()

            val collectJob = launch { viewModel.currentThemeCode.collect {} }
            advanceUntilIdle()

            assertEquals("dark", viewModel.currentThemeCode.value)
            collectJob.cancel()
        }

        @Test
        fun `null theme code maps to system theme code`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getAppThemeUseCase() } returns flowOf(null)

            val viewModel = createViewModel()

            val collectJob = launch { viewModel.currentThemeCode.collect {} }
            advanceUntilIdle()

            assertEquals("system", viewModel.currentThemeCode.value)
            collectJob.cancel()
        }

        @Test
        fun `initial value is system before flow emits`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getAppThemeUseCase() } returns flowOf("dark")

            val viewModel = createViewModel()
            assertEquals("system", viewModel.currentThemeCode.value)
        }
    }

    // ── shouldShowLanguagePill StateFlow ────────────────────────────────────

    @Nested
    @DisplayName("shouldShowLanguagePill")
    inner class ShouldShowLanguagePill {

        @Test
        fun `emits value from use case flow`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getShouldShowLanguagePillUseCase() } returns flowOf(true)

            val viewModel = createViewModel()

            val collectJob = launch { viewModel.shouldShowLanguagePill.collect {} }
            advanceUntilIdle()

            assertTrue(viewModel.shouldShowLanguagePill.value)
            collectJob.cancel()
        }
    }

    // ── consumeLanguagePill ─────────────────────────────────────────────────

    @Nested
    @DisplayName("consumeLanguagePill")
    inner class ConsumeLanguagePill {

        @Test
        fun `calls ConsumeLanguagePillUseCase`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            coJustRun { consumeLanguagePillUseCase() }

            val viewModel = createViewModel()
            viewModel.consumeLanguagePill()
            advanceUntilIdle()

            coVerify(exactly = 1) { consumeLanguagePillUseCase() }
        }
    }

    // ── getDiagnosticLogs ───────────────────────────────────────────────────

    @Nested
    @DisplayName("getDiagnosticLogs")
    inner class GetDiagnosticLogs {

        @Test
        fun `delegates to GetDiagnosticLogsUseCase`() {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { getDiagnosticLogsUseCase() } returns "system logs"

            val viewModel = createViewModel()
            val result = viewModel.getDiagnosticLogs()

            assertEquals("system logs", result)
        }
    }

    // ── isDeveloperModeEnabled StateFlow ────────────────────────────────────

    @Nested
    @DisplayName("isDeveloperModeEnabled")
    inner class IsDeveloperModeEnabled {

        @Test
        fun `isDeveloperModeEnabled defaults to false before flow emits`() = runTest(testDispatcher) {
            every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
            every { observeDeveloperAccessUseCase() } returns flowOf(true)

            val viewModel = createViewModel()

            assertFalse(viewModel.isDeveloperModeEnabled.value)
        }

        @Test
        fun `isDeveloperModeEnabled emits true when ObserveDeveloperAccessUseCase emits true`() =
            runTest(testDispatcher) {
                every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
                every { observeDeveloperAccessUseCase() } returns flowOf(true)

                val viewModel = createViewModel()
                val collectJob = launch { viewModel.isDeveloperModeEnabled.collect {} }
                advanceUntilIdle()

                assertTrue(viewModel.isDeveloperModeEnabled.value)
                collectJob.cancel()
            }

        @Test
        fun `isDeveloperModeEnabled emits false when ObserveDeveloperAccessUseCase emits false`() =
            runTest(testDispatcher) {
                every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
                every { observeDeveloperAccessUseCase() } returns flowOf(false)

                val viewModel = createViewModel()
                val collectJob = launch { viewModel.isDeveloperModeEnabled.collect {} }
                advanceUntilIdle()

                assertFalse(viewModel.isDeveloperModeEnabled.value)
                collectJob.cancel()
            }

        @Test
        fun `isDeveloperModeEnabled updates reactively when ObserveDeveloperAccessUseCase changes`() =
            runTest(testDispatcher) {
                val accessFlow = MutableStateFlow(false)
                every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
                every { observeDeveloperAccessUseCase() } returns accessFlow

                val viewModel = createViewModel()
                val collectJob = launch { viewModel.isDeveloperModeEnabled.collect {} }
                advanceUntilIdle()
                assertFalse(viewModel.isDeveloperModeEnabled.value)

                accessFlow.value = true
                advanceUntilIdle()
                assertTrue(viewModel.isDeveloperModeEnabled.value)

                accessFlow.value = false
                advanceUntilIdle()
                assertFalse(viewModel.isDeveloperModeEnabled.value)

                collectJob.cancel()
            }
    }
}

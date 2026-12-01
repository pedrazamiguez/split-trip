package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel

import es.pedrazamiguez.splittrip.core.designsystem.extension.getNameRes
import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetUserDefaultCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetUserDefaultCurrencyUseCase
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.SettingsCurrencyUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultCurrencyViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var getUserDefaultCurrencyUseCase: GetUserDefaultCurrencyUseCase
    private lateinit var setUserDefaultCurrencyUseCase: SetUserDefaultCurrencyUseCase
    private lateinit var settingsCurrencyUiMapper: SettingsCurrencyUiMapper
    private lateinit var viewModel: DefaultCurrencyViewModel

    private val mappedCurrencies = persistentListOf(
        SettingsCurrencyUiModel(
            code = "EUR",
            nameRes = Currency.EUR.getNameRes(),
            symbol = "€",
            codeWithSymbol = "EUR (€)"
        ),
        SettingsCurrencyUiModel(
            code = "ARS",
            nameRes = Currency.ARS.getNameRes(),
            symbol = "AR$",
            codeWithSymbol = "ARS (AR$)"
        )
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        getUserDefaultCurrencyUseCase = mockk()
        setUserDefaultCurrencyUseCase = mockk(relaxed = true)
        settingsCurrencyUiMapper = mockk()
        every { getUserDefaultCurrencyUseCase() } returns flowOf("EUR")
        every { settingsCurrencyUiMapper.toUiModels(Currency.entries) } returns mappedCurrencies
        viewModel = DefaultCurrencyViewModel(
            getUserDefaultCurrencyUseCase = getUserDefaultCurrencyUseCase,
            setUserDefaultCurrencyUseCase = setUserDefaultCurrencyUseCase,
            settingsCurrencyUiMapper = settingsCurrencyUiMapper
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Nested
    inner class SelectedCurrencyCode {

        @Test
        fun `initial value is null before flow emits`() {
            assertNull(viewModel.selectedCurrencyCode.value)
        }

        @Test
        fun `emits currency code from use case flow`() = runTest(testDispatcher) {
            val collectJob = launch { viewModel.selectedCurrencyCode.collect {} }
            advanceUntilIdle()

            assertEquals("EUR", viewModel.selectedCurrencyCode.value)
            collectJob.cancel()
        }
    }

    @Nested
    inner class AvailableCurrencies {

        @Test
        fun `exposes mapped SettingsCurrencyUiModel entries`() {
            assertTrue(viewModel.availableCurrencies.isNotEmpty())
            assertEquals(mappedCurrencies, viewModel.availableCurrencies)
        }
    }

    @Nested
    inner class OnCurrencySelected {

        @Test
        fun `delegates to set use case`() = runTest(testDispatcher) {
            viewModel.onCurrencySelected("USD")
            advanceUntilIdle()

            coVerify { setUserDefaultCurrencyUseCase("USD") }
        }
    }
}

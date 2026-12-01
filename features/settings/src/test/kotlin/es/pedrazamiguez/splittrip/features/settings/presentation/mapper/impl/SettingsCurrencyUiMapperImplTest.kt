package es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.designsystem.extension.getNameRes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.domain.enums.Currency
import io.mockk.every
import io.mockk.mockk
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SettingsCurrencyUiMapperImplTest {

    @Nested
    inner class SpanishLocale {

        private lateinit var mapper: SettingsCurrencyUiMapperImpl

        @BeforeEach
        fun setUp() {
            val localeProvider = mockk<LocaleProvider>()
            every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
            mapper = SettingsCurrencyUiMapperImpl(
                formattingHelper = FormattingHelper(localeProvider = localeProvider)
            )
        }

        @Test
        fun `maps disambiguated dollar and peso currencies with distinct symbols and subtitles`() {
            assertMapped(Currency.USD, expectedSymbol = "US$", expectedCodeWithSymbol = "USD (US$)")
            assertMapped(Currency.MXN, expectedSymbol = "MX$", expectedCodeWithSymbol = "MXN (MX$)")
            assertMapped(Currency.ARS, expectedSymbol = "AR$", expectedCodeWithSymbol = "ARS (AR$)")
            assertMapped(Currency.COP, expectedSymbol = "CO$", expectedCodeWithSymbol = "COP (CO$)")
            assertMapped(Currency.CLP, expectedSymbol = "CL$", expectedCodeWithSymbol = "CLP (CL$)")
            assertMapped(Currency.CAD, expectedSymbol = "CA$", expectedCodeWithSymbol = "CAD (CA$)")
            assertMapped(Currency.AUD, expectedSymbol = "AU$", expectedCodeWithSymbol = "AUD (AU$)")
            assertMapped(Currency.NZD, expectedSymbol = "NZ$", expectedCodeWithSymbol = "NZD (NZ$)")
        }

        @Test
        fun `maps EUR and GBP with single-character symbols and subtitles`() {
            assertMapped(Currency.EUR, expectedSymbol = "€", expectedCodeWithSymbol = "EUR (€)")
            assertMapped(Currency.GBP, expectedSymbol = "£", expectedCodeWithSymbol = "GBP (£)")
        }

        @Test
        fun `falls back to 3-letter ISO code without parenthetical duplication for CHF`() {
            assertMapped(Currency.CHF, expectedSymbol = "CHF", expectedCodeWithSymbol = "CHF")
        }

        @Test
        fun `preserves localized nameRes for mapped currencies`() {
            Currency.entries.forEach { currency ->
                val result = mapper.toUiModel(currency)
                assertEquals(currency.getNameRes(), result.nameRes)
            }
        }

        @Test
        fun `maps full Currency enum list preserving entry order`() {
            val result = mapper.toUiModels(Currency.entries)

            assertEquals(Currency.entries.size, result.size)
            assertEquals(Currency.entries.map { it.name }, result.map { it.code })
            assertTrue(result.all { it.symbol.isNotBlank() })
        }

        private fun assertMapped(
            currency: Currency,
            expectedSymbol: String,
            expectedCodeWithSymbol: String
        ) {
            val result = mapper.toUiModel(currency)
            assertEquals(currency.name, result.code)
            assertEquals(expectedSymbol, result.symbol)
            assertEquals(expectedCodeWithSymbol, result.codeWithSymbol)
        }
    }

    @Nested
    inner class UsLocale {

        private lateinit var mapper: SettingsCurrencyUiMapperImpl

        @BeforeEach
        fun setUp() {
            val localeProvider = mockk<LocaleProvider>()
            every { localeProvider.getCurrentLocale() } returns Locale.US
            mapper = SettingsCurrencyUiMapperImpl(
                formattingHelper = FormattingHelper(localeProvider = localeProvider)
            )
        }

        @Test
        fun `disambiguates non-local dollar and peso currencies in US locale`() {
            assertMapped(Currency.ARS, expectedSymbol = "AR$", expectedCodeWithSymbol = "ARS (AR$)")
            assertMapped(Currency.COP, expectedSymbol = "CO$", expectedCodeWithSymbol = "COP (CO$)")
            assertMapped(Currency.CLP, expectedSymbol = "CL$", expectedCodeWithSymbol = "CLP (CL$)")
            assertMapped(Currency.MXN, expectedSymbol = "MX$", expectedCodeWithSymbol = "MXN (MX$)")
            assertMapped(Currency.NZD, expectedSymbol = "NZ$", expectedCodeWithSymbol = "NZD (NZ$)")
            assertMapped(Currency.CAD, expectedSymbol = "CA$", expectedCodeWithSymbol = "CAD (CA$)")
            assertMapped(Currency.CHF, expectedSymbol = "CHF", expectedCodeWithSymbol = "CHF")
        }

        @Test
        fun `resolves local USD symbol in US locale`() {
            assertMapped(Currency.USD, expectedSymbol = "$", expectedCodeWithSymbol = "USD ($)")
        }

        private fun assertMapped(
            currency: Currency,
            expectedSymbol: String,
            expectedCodeWithSymbol: String
        ) {
            val result = mapper.toUiModel(currency)
            assertEquals(currency.name, result.code)
            assertEquals(expectedSymbol, result.symbol)
            assertEquals(expectedCodeWithSymbol, result.codeWithSymbol)
        }
    }

    @Nested
    inner class BlankFallback {

        @Test
        fun `falls back to ISO code when formatting helper returns blank symbol`() {
            val formattingHelper = mockk<FormattingHelper>()
            every { formattingHelper.resolveCurrencySymbol("EUR") } returns ""
            val mapper = SettingsCurrencyUiMapperImpl(formattingHelper = formattingHelper)

            val result = mapper.toUiModel(Currency.EUR)

            assertEquals("EUR", result.symbol)
            assertEquals("EUR", result.codeWithSymbol)
        }
    }
}

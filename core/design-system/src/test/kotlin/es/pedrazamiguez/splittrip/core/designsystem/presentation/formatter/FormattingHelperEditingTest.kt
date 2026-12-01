package es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("FormattingHelper Editing")
class FormattingHelperEditingTest {

    private val localeProvider: LocaleProvider = mockk()
    private val formattingHelper = FormattingHelper(localeProvider = localeProvider)

    @Test
    fun `formatForEditing(String) delegates to locale without grouping`() {
        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        assertEquals("1234,5", formattingHelper.formatForEditing("1234.5"))

        every { localeProvider.getCurrentLocale() } returns Locale.US
        assertEquals("1234.5", formattingHelper.formatForEditing("1234.5"))
    }

    @Test
    fun `formatForEditing(BigDecimal) delegates to locale without grouping`() {
        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        assertEquals(
            "1234,5",
            formattingHelper.formatForEditing(BigDecimal("1234.50"), maxDecimalPlaces = 2, minDecimalPlaces = 0)
        )

        every { localeProvider.getCurrentLocale() } returns Locale.US
        assertEquals(
            "1234.5",
            formattingHelper.formatForEditing(BigDecimal("1234.50"), maxDecimalPlaces = 2, minDecimalPlaces = 0)
        )
    }

    @Test
    fun `formatCentsValue omits grouping separators for large amounts in Spanish and US locales`() {
        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        assertEquals("1234,56", formattingHelper.formatCentsValue(123456L, decimalDigits = 2))
        assertEquals("3000", formattingHelper.formatCentsValue(3000L, decimalDigits = 0))

        every { localeProvider.getCurrentLocale() } returns Locale.US
        assertEquals("1234.56", formattingHelper.formatCentsValue(123456L, decimalDigits = 2))
        assertEquals("3000", formattingHelper.formatCentsValue(3000L, decimalDigits = 0))
    }
}

package es.pedrazamiguez.splittrip.features.expense.presentation.component.filter

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AmountFilterSectionTest {

    private val spanishLocale: Locale = Locale.forLanguageTag("es-ES")
    private val usLocale: Locale = Locale.US

    @Test
    fun `formatSmallestUnitToInputString_spanishLocale_formatsWithCommaAndNoGrouping`() {
        assertEquals("10,5", formatSmallestUnitToInputString(1050L, "EUR", spanishLocale))
        assertEquals("1234,5", formatSmallestUnitToInputString(123450L, "EUR", spanishLocale))
        assertEquals("50", formatSmallestUnitToInputString(5000L, "EUR", spanishLocale))
    }

    @Test
    fun `formatSmallestUnitToInputString_usLocale_formatsWithDotAndNoGrouping`() {
        assertEquals("10.5", formatSmallestUnitToInputString(1050L, "EUR", usLocale))
        assertEquals("1234.5", formatSmallestUnitToInputString(123450L, "EUR", usLocale))
    }

    @Test
    fun `formatSmallestUnitToInputString_zeroDecimalCurrency_formatsInteger`() {
        assertEquals("1500", formatSmallestUnitToInputString(1500L, "JPY", spanishLocale))
    }

    @Test
    fun `formatSmallestUnitToInputString_nullAmount_returnsEmptyString`() {
        assertEquals("", formatSmallestUnitToInputString(null, "EUR", spanishLocale))
    }

    @Test
    fun `syncAmountText_preservesTrailingSeparatorWhileValueMatches`() {
        assertEquals("10,", syncAmountText("10,", 1000L, "EUR", spanishLocale))
    }

    @Test
    fun `syncAmountText_reformatsWhenAmountChangesExternally`() {
        assertEquals("10,5", syncAmountText("", 1050L, "EUR", spanishLocale))
    }
}

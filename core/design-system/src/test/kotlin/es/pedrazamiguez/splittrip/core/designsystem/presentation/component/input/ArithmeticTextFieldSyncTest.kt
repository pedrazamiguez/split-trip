package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input

import es.pedrazamiguez.splittrip.domain.service.calculator.impl.ExpressionCalculatorServiceImpl
import java.math.BigDecimal
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ArithmeticTextFieldSyncTest {

    private val evaluator = ExpressionCalculatorServiceImpl()

    @Test
    fun resolveFocusedSyncValue_dotDecimal_returnsCanonicalPlainString() {
        val result = resolveFocusedSyncValue(evaluator.evaluate("12.34"), maxDecimalPlaces = 2)

        assertEquals("12.34", result)
    }

    @Test
    fun resolveFocusedSyncValue_commaDecimal_returnsNormalizedDotString() {
        val result = resolveFocusedSyncValue(evaluator.evaluate("12,34"), maxDecimalPlaces = 2)

        assertEquals("12.34", result)
    }

    @Test
    fun resolveFocusedSyncValue_trailingZeros_stripsTrailingZeros() {
        assertEquals("12.3", resolveFocusedSyncValue(evaluator.evaluate("12.30"), maxDecimalPlaces = 2))
        assertEquals("12", resolveFocusedSyncValue(evaluator.evaluate("12.00"), maxDecimalPlaces = 2))
        assertEquals("0", resolveFocusedSyncValue(evaluator.evaluate("0.00"), maxDecimalPlaces = 2))
    }

    @Test
    fun resolveFocusedSyncValue_exceedingDecimalPlaces_roundsHalfUp() {
        assertEquals("12.35", resolveFocusedSyncValue(evaluator.evaluate("12.345"), maxDecimalPlaces = 2))
        assertEquals("13", resolveFocusedSyncValue(evaluator.evaluate("12.6"), maxDecimalPlaces = 0))
    }

    @Test
    fun resolveFocusedSyncValue_arithmeticExpression_returnsEvaluatedResult() {
        assertEquals("12", resolveFocusedSyncValue(evaluator.evaluate("10+2"), maxDecimalPlaces = 2))
        assertEquals("32.3", resolveFocusedSyncValue(evaluator.evaluate("16.15×2"), maxDecimalPlaces = 2))
        assertEquals("12", resolveFocusedSyncValue(evaluator.evaluate("10,5+1,5"), maxDecimalPlaces = 2))
    }

    @Test
    fun resolveFocusedSyncValue_trailingDecimalSeparator_returnsIntegerValue() {
        assertEquals("12", resolveFocusedSyncValue(evaluator.evaluate("12."), maxDecimalPlaces = 2))
        assertEquals("12", resolveFocusedSyncValue(evaluator.evaluate("12,"), maxDecimalPlaces = 2))
    }

    @Test
    fun resolveFocusedSyncValue_zeroAndNegativeValues_returnsCanonicalString() {
        assertEquals("0", resolveFocusedSyncValue(evaluator.evaluate("0"), maxDecimalPlaces = 2))
        assertEquals("0", resolveFocusedSyncValue(evaluator.evaluate("5-5"), maxDecimalPlaces = 2))
        assertEquals("-5", resolveFocusedSyncValue(evaluator.evaluate("-5"), maxDecimalPlaces = 2))
    }

    @Test
    fun resolveFocusedSyncValue_emptyOrBlankExpression_returnsEmptyString() {
        assertEquals("", resolveFocusedSyncValue(evaluator.evaluate(""), maxDecimalPlaces = 2))
        assertEquals("", resolveFocusedSyncValue(evaluator.evaluate("   "), maxDecimalPlaces = 2))
    }

    @Test
    fun resolveFocusedSyncValue_malformedExpression_returnsEmptyString() {
        assertEquals("", resolveFocusedSyncValue(evaluator.evaluate("10+"), maxDecimalPlaces = 2))
        assertEquals("", resolveFocusedSyncValue(evaluator.evaluate("abc"), maxDecimalPlaces = 2))
        assertEquals("", resolveFocusedSyncValue(evaluator.evaluate("."), maxDecimalPlaces = 2))
    }

    @Test
    fun resolveFocusedSyncValue_divisionByZero_returnsEmptyString() {
        assertEquals("", resolveFocusedSyncValue(evaluator.evaluate("10÷0"), maxDecimalPlaces = 2))
    }

    @Test
    fun formatEvaluatedValue_largeRoundNumber_avoidsScientificNotation() {
        val result = formatEvaluatedValue(BigDecimal("10000.00"), maxDecimalPlaces = 2)

        assertEquals("10000", result)
    }

    @Test
    fun resolveEditableValue_spanishLocale_formatsCanonicalDotDecimalWithCommaAndNoGrouping() {
        val spanish = Locale.forLanguageTag("es-ES")
        assertEquals("0,3", resolveEditableValue("0.3", spanish, maxDecimalPlaces = 2))
        assertEquals("1234,5", resolveEditableValue("1234.5", spanish, maxDecimalPlaces = 2))
        assertEquals("10000", resolveEditableValue("10000", spanish, maxDecimalPlaces = 2))
    }

    @Test
    fun resolveEditableValue_usLocale_preservesDotDecimalWithNoGrouping() {
        assertEquals("0.3", resolveEditableValue("0.3", Locale.US, maxDecimalPlaces = 2))
        assertEquals("1234.5", resolveEditableValue("1234.5", Locale.US, maxDecimalPlaces = 2))
    }

    @Test
    fun resolveEditableValue_blankOrExpressionOrPlaceholder_returnsOriginalString() {
        val spanish = Locale.forLanguageTag("es-ES")
        assertEquals("", resolveEditableValue("", spanish, maxDecimalPlaces = 2))
        assertEquals("10,5+2,5", resolveEditableValue("10,5+2,5", spanish, maxDecimalPlaces = 2))
        assertEquals("—", resolveEditableValue("—", spanish, maxDecimalPlaces = 2))
    }

    @Test
    fun resolveEditableValue_localeFormattedInput_normalizesAndFormatsForTargetLocale() {
        val spanish = Locale.forLanguageTag("es-ES")
        assertEquals("12,5", resolveEditableValue("12,50", spanish, maxDecimalPlaces = 2))
        assertEquals("12.5", resolveEditableValue("12,50", Locale.US, maxDecimalPlaces = 2))
    }

    @Test
    fun formatCommittedEditableValue_spanishLocale_formatsWithCommaAndNoGrouping() {
        val spanish = Locale.forLanguageTag("es-ES")
        assertEquals("13,3", formatCommittedEditableValue(BigDecimal("13.30"), spanish, maxDecimalPlaces = 2))
        assertEquals("10450,5", formatCommittedEditableValue(BigDecimal("10450.5"), spanish, maxDecimalPlaces = 2))
    }

    @Test
    fun formatCommittedEditableValue_usLocale_formatsWithDotAndNoGrouping() {
        assertEquals("13.3", formatCommittedEditableValue(BigDecimal("13.30"), Locale.US, maxDecimalPlaces = 2))
    }

    @Test
    fun resolveDisplayValue_spanishLocale_formatsCanonicalAndCommaInputWithGrouping() {
        val spanish = Locale.forLanguageTag("es-ES")
        assertEquals(
            "1.234,50",
            resolveDisplayValue(
                value = "1234.5",
                displayValue = null,
                locale = spanish,
                maxDecimalPlaces = 2,
                minDecimalPlaces = 2
            )
        )
        assertEquals(
            "12,50",
            resolveDisplayValue(
                value = "12,50",
                displayValue = null,
                locale = spanish,
                maxDecimalPlaces = 2,
                minDecimalPlaces = 2
            )
        )
        assertEquals(
            "0,3",
            resolveDisplayValue(
                value = "0.3",
                displayValue = null,
                locale = spanish,
                maxDecimalPlaces = 2,
                minDecimalPlaces = 0
            )
        )
    }

    @Test
    fun resolveFocusedSyncValue_leadingCommaDecimal_returnsCanonicalZeroPointDecimal() {
        assertEquals("0.3", resolveFocusedSyncValue(evaluator.evaluate(",3"), maxDecimalPlaces = 2))
    }
}

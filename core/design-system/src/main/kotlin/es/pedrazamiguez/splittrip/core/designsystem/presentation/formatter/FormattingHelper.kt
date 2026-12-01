package es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.designsystem.constant.UiConstants
import es.pedrazamiguez.splittrip.domain.model.CategoryClassifierRuleConfig
import es.pedrazamiguez.splittrip.domain.model.Currency
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private object DefaultAppConfigService : AppConfigService {
    override val defaultCurrencyCode: StateFlow<String> = MutableStateFlow("EUR")
    override val balanceComputationDebounceMs: StateFlow<Long> = MutableStateFlow(300L)
    override val maxMembersPerGroup: StateFlow<Int> = MutableStateFlow(20)
    override val subscriptionGatingEnabled: StateFlow<Boolean> = MutableStateFlow(true)
    override val billingSimulationEnabled: StateFlow<Boolean> = MutableStateFlow(false)
    override val maxOwnedGroupsFree: StateFlow<Int> = MutableStateFlow(1)
    override val maxOwnedGroupsPro: StateFlow<Int> = MutableStateFlow(-1)
    override val maxMembersPerGroupFree: StateFlow<Int> = MutableStateFlow(4)
    override val maxMembersPerGroupPro: StateFlow<Int> = MutableStateFlow(20)
    override val aiReceiptMonthlyLimitFree: StateFlow<Int> = MutableStateFlow(0)
    override val aiReceiptMonthlyLimitPro: StateFlow<Int> = MutableStateFlow(-1)
    override val manualReceiptMonthlyLimitFree: StateFlow<Int> = MutableStateFlow(5)
    override val reportExportMonthlyLimitFree: StateFlow<Int> = MutableStateFlow(1)
    override val maxSubunitsPerGroupFree: StateFlow<Int> = MutableStateFlow(1)
    override val maxSubunitsPerGroupPro: StateFlow<Int> = MutableStateFlow(-1)
    override val extractedDateMaxFutureDays: StateFlow<Int> = MutableStateFlow(30)
    override val supportEmailAddress: StateFlow<String> = MutableStateFlow("support@splittrip.eu")
    override val settlementNudgeRateLimitHours: StateFlow<Long> = MutableStateFlow(24L)
    override val developerAllowlistEmailHashes: StateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val proAllowlistEmailHashes: StateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val inAppUpdatesEnabled: StateFlow<Boolean> = MutableStateFlow(true)
    override val minSupportedVersionCode: StateFlow<Long> = MutableStateFlow(0L)
    override val autoForcePatchUpdates: StateFlow<Boolean> = MutableStateFlow(true)
    override val optionalUpdateVersionCodes: StateFlow<Set<Long>> = MutableStateFlow(emptySet())
    override val optionalUpdateCooldownHours: StateFlow<Long> = MutableStateFlow(24L)
    override val isInitialFetchSettled: StateFlow<Boolean> = MutableStateFlow(true)
    override val categoryClassifierRules: StateFlow<CategoryClassifierRuleConfig> =
        MutableStateFlow(CategoryClassifierRuleConfig.EMPTY)
}

/**
 * Shared formatting helper that wraps [LocaleProvider] and provides locale-aware
 * formatting methods for amounts, rates, cents, and percentages.
 *
 * Injected into feature mappers to eliminate copy-paste formatting wrappers.
 * Delegates to the existing top-level extension functions in `:core:design-system`.
 */
class FormattingHelper(
    private val localeProvider: LocaleProvider,
    private val appConfigService: AppConfigService = DefaultAppConfigService
) {

    /**
     * Formats an internal number string (dot decimal) to locale-aware display format.
     *
     * @param internalValue    The number in internal format (e.g., "37.22").
     * @param maxDecimalPlaces Maximum decimal places to show.
     * @param minDecimalPlaces Minimum decimal places to show (pads with zeros if needed).
     * @return The formatted string in locale format (e.g., "37,22" for Spanish).
     */
    fun formatForDisplay(internalValue: String, maxDecimalPlaces: Int, minDecimalPlaces: Int = 0): String =
        internalValue.formatNumberForDisplay(
            locale = localeProvider.getCurrentLocale(),
            maxDecimalPlaces = maxDecimalPlaces,
            minDecimalPlaces = minDecimalPlaces
        )

    /**
     * Formats an internal number string (dot decimal) to an ungrouped, locale-aware string
     * suitable for editable text fields.
     */
    fun formatForEditing(
        internalValue: String,
        maxDecimalPlaces: Int = UiConstants.DEFAULT_MAX_DECIMAL_PLACES,
        minDecimalPlaces: Int = 0
    ): String = internalValue.formatNumberForEditing(
        locale = localeProvider.getCurrentLocale(),
        maxDecimalPlaces = maxDecimalPlaces,
        minDecimalPlaces = minDecimalPlaces
    )

    /**
     * Formats a [BigDecimal] to an ungrouped, locale-aware string suitable for editable text fields.
     */
    fun formatForEditing(
        value: BigDecimal,
        maxDecimalPlaces: Int = 2,
        minDecimalPlaces: Int = 0
    ): String = value.formatForEditing(
        locale = localeProvider.getCurrentLocale(),
        maxDecimalPlaces = maxDecimalPlaces,
        minDecimalPlaces = minDecimalPlaces
    )

    /**
     * Formats an exchange rate for display using locale-aware formatting.
     *
     * @param internalValue The rate in internal format (e.g., "37.22").
     * @return Locale-formatted string (e.g., "37,22" for Spanish).
     */
    fun formatRateForDisplay(internalValue: String): String =
        internalValue.formatRateForDisplay(locale = localeProvider.getCurrentLocale())

    /**
     * Converts a raw cents value to a locale-aware, symbol-correct display string.
     *
     * @param cents        The amount in the smallest currency unit.
     * @param currencyCode ISO 4217 currency code.
     * @return Formatted currency string (e.g., "16,67\u00A0€" for Spanish locale).
     */
    fun formatCentsWithCurrency(cents: Long, currencyCode: String): String =
        formatCurrencyAmount(
            amount = cents,
            currencyCode = currencyCode,
            locale = localeProvider.getCurrentLocale(),
            defaultCurrencyCode = appConfigService.defaultCurrencyCode.value
        )

    /**
     * Formats cents to a plain decimal string for input fields.
     *
     * @param cents         The amount in the smallest currency unit.
     * @param decimalDigits Number of decimal places for the currency (default 2).
     * @return Locale-formatted plain number string (e.g., "16,67" for Spanish).
     */
    fun formatCentsValue(cents: Long, decimalDigits: Int = 2): String {
        val amount = BigDecimal(cents).movePointLeft(decimalDigits)
        return amount.formatForEditing(
            locale = localeProvider.getCurrentLocale(),
            maxDecimalPlaces = decimalDigits,
            minDecimalPlaces = decimalDigits
        )
    }

    /**
     * Formats a BigDecimal percentage for display (e.g., 33.33 → "33,33" in Spanish).
     *
     * @param percentage The percentage as BigDecimal.
     * @return Locale-formatted percentage string.
     */
    fun formatPercentageForDisplay(percentage: BigDecimal): String =
        percentage.toPlainString().formatNumberForDisplay(
            locale = localeProvider.getCurrentLocale(),
            maxDecimalPlaces = 2,
            minDecimalPlaces = 0
        )

    /**
     * Formats a [LocalDateTime] to a short human-readable date (e.g., "10 Jan" or "10 Jan 2025").
     *
     * Formats as "d MMM" if the date falls in [referenceYear], or "d MMM yyyy" if outside.
     *
     * @param date The date to format. Returns an empty string if null.
     * @param referenceYear The reference calendar year to compare against (defaults to current year).
     * @return Locale-aware short date string.
     */
    fun formatShortDate(
        date: LocalDateTime?,
        referenceYear: Int = LocalDate.now().year
    ): String =
        date?.formatShortDate(locale = localeProvider.getCurrentLocale(), referenceYear = referenceYear) ?: ""

    /**
     * Formats a [LocalDate] to a short human-readable date (e.g., "10 Jan" or "10 Jan 2025").
     *
     * Formats as "d MMM" if the date falls in [referenceYear], or "d MMM yyyy" if outside.
     *
     * @param date The date to format. Returns an empty string if null.
     * @param referenceYear The reference calendar year to compare against (defaults to current year).
     * @return Locale-aware short date string.
     */
    fun formatShortDate(
        date: LocalDate?,
        referenceYear: Int = LocalDate.now().year
    ): String =
        date?.formatShortDate(locale = localeProvider.getCurrentLocale(), referenceYear = referenceYear) ?: ""

    /**
     * Formats a [LocalDateTime] to a short human-readable date and localized time
     * (e.g., "21 oct, 14:30" or "21 Oct, 2:30 PM" in [referenceYear], and
     * "21 oct 2025, 14:30" or "21 Oct 2025, 2:30 PM" outside [referenceYear]).
     *
     * Expects a [LocalDateTime] already converted to the target display timezone
     * (e.g., via `utcToSystemLocalDateTime(zoneId)`).
     *
     * @param date The local date-time to format. Returns an empty string if null.
     * @param referenceYear The reference calendar year to compare against (defaults to current year).
     * @return Locale-aware short date-time string.
     */
    fun formatShortDateTime(
        date: LocalDateTime?,
        referenceYear: Int = LocalDate.now().year
    ): String =
        date?.formatShortDateTime(locale = localeProvider.getCurrentLocale(), referenceYear = referenceYear) ?: ""

    /**
     * Formats a [LocalDate] to a medium human-readable date (e.g., "January 2026").
     *
     * @param date The date to format. Returns an empty string if null.
     * @return Locale-aware medium date string.
     */
    fun formatMediumDate(date: LocalDate?): String =
        date?.formatMediumDate(locale = localeProvider.getCurrentLocale()) ?: ""

    /**
     * Resolves the currency symbol for [currencyCode] using the current locale,
     * falling back to the 3-letter ISO code when no distinct symbol exists.
     */
    fun resolveCurrencySymbol(currencyCode: String): String {
        if (currencyCode.isBlank()) return ""
        return resolveCurrencySymbol(currencyCode, localeProvider.getCurrentLocale())
            .ifBlank { currencyCode }
    }

    /**
     * Resolves the display symbol for a domain [Currency] using the current locale,
     * preferring the currency symbol and falling back to the 3-letter ISO code when unavailable.
     */
    fun resolveCurrencySymbol(currency: Currency): String =
        currency.resolveDisplaySymbol(locale = localeProvider.getCurrentLocale())
}

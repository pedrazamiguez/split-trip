package es.pedrazamiguez.splittrip.features.group.presentation.mapper.impl

import es.pedrazamiguez.splittrip.core.common.enums.SelfIdentificationContextEnum
import es.pedrazamiguez.splittrip.core.common.extensions.localeAwareComparator
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.extension.resolveLocalizedName
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatCurrencyAmount
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatDisplay
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatForDisplay
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatForEditing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatShortDate
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.parseAmountToSmallestUnit
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.resolveCurrencySymbol
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.resolveDisplaySymbol
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.model.Currency
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.GroupUiMapper
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupCurrencyRateUiModel
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupMemberUiModel
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupUiModel
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupUiModel.Companion.MAX_DIRECT_EXTRA_CURRENCIES
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupUiModel.Companion.MAX_VISIBLE_AVATARS
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupUiModel.Companion.MAX_VISIBLE_EXTRA_CURRENCIES
import java.math.BigDecimal
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

class GroupUiMapperImpl(
    private val localeProvider: LocaleProvider,
    private val resourceProvider: ResourceProvider,
    private val userUiMapper: UserUiMapper
) : GroupUiMapper {

    override fun toGroupUiModel(
        group: Group,
        memberProfiles: Map<String, User>,
        currentUserId: String?
    ): GroupUiModel =
        with(group) {
            val currentLocale = localeProvider.getCurrentLocale()
            val memberCount = members.size
            val memberUiModels = buildGroupMemberUiModels(group, memberProfiles, currentUserId)

            val avatarUrls = memberUiModels
                .mapNotNull { it.avatarUrl }
                .take(MAX_VISIBLE_AVATARS)
            // Overflow = members not represented by any avatar circle.
            // When no avatars are shown at all (nobody has a profile image),
            // overflow stays 0 — the member-count text already conveys the number.
            val overflowCount = if (avatarUrls.isEmpty()) 0 else maxOf(0, memberCount - avatarUrls.size)

            val (visibleExtraCurrencies, extraCurrenciesOverflowText) = when {
                extraCurrencies.size <= MAX_DIRECT_EXTRA_CURRENCIES -> {
                    extraCurrencies.toImmutableList() to null
                }
                else -> {
                    val visible = extraCurrencies.take(MAX_VISIBLE_EXTRA_CURRENCIES).toImmutableList()
                    val overflow = extraCurrencies.size - MAX_VISIBLE_EXTRA_CURRENCIES
                    val overflowText = resourceProvider.getString(R.string.group_extra_currencies_overflow, overflow)
                    visible to overflowText
                }
            }

            val formattedBudget = budgetAmount
                ?.takeIf { it > BigDecimal.ZERO }
                ?.let { amount ->
                    val amountCents = parseAmountToSmallestUnit(amount.toPlainString(), currency)
                    val formattedAmount = formatCurrencyAmount(
                        amount = amountCents,
                        currencyCode = currency,
                        locale = currentLocale
                    )
                    val stringRes = when (budgetCycle) {
                        BudgetCycle.TOTAL_TRIP -> R.string.group_budget_display_total
                        BudgetCycle.MONTHLY -> R.string.group_budget_display_monthly
                    }
                    resourceProvider.getString(stringRes, formattedAmount)
                }

            GroupUiModel(
                id = id,
                name = name,
                description = description,
                currency = currency,
                extraCurrencies = visibleExtraCurrencies,
                extraCurrenciesOverflowText = extraCurrenciesOverflowText,
                membersCountText = resourceProvider.getQuantityString(
                    R.plurals.group_members_count,
                    memberCount,
                    memberCount
                ),
                dateText = createdAt?.formatShortDate(currentLocale) ?: "",
                lastUpdatedText = lastUpdatedAt?.formatShortDate(currentLocale) ?: "",
                syncStatus = syncStatus,
                imageUrl = mainImagePath?.takeIf { it.isNotBlank() },
                memberAvatarUrls = avatarUrls.toImmutableList(),
                memberOverflowCount = overflowCount,
                members = memberUiModels,
                status = status,
                createdBy = createdBy,
                context = context,
                formattedBudget = formattedBudget
            )
        }

    override fun toGroupUiModelList(
        groups: List<Group>,
        memberProfiles: Map<String, User>
    ): ImmutableList<GroupUiModel> =
        groups.map { toGroupUiModel(it, memberProfiles) }.toImmutableList()

    override fun toCurrencyUiModel(currency: Currency): CurrencyUiModel = CurrencyUiModel(
        code = currency.code,
        displayText = currency.formatDisplay(),
        decimalDigits = currency.decimalDigits,
        defaultName = currency.defaultName,
        localizedName = currency.resolveLocalizedName(resourceProvider),
        symbol = currency.resolveDisplaySymbol(localeProvider.getCurrentLocale())
    )

    override fun toCurrencyUiModels(currencies: List<Currency>): ImmutableList<CurrencyUiModel> =
        currencies.map { toCurrencyUiModel(it) }.toImmutableList()

    override fun mapCurrencyExchangeRates(
        baseCurrency: String,
        rates: Map<String, BigDecimal?>
    ): ImmutableList<GroupCurrencyRateUiModel> {
        val locale = localeProvider.getCurrentLocale()
        return rates.map { (targetCurrency, rate) ->
            val formattedRate = rate?.let {
                val formattedNumber = it.formatForDisplay(locale, maxDecimalPlaces = 4)
                resourceProvider.getString(
                    R.string.group_detail_exchange_rate_format,
                    baseCurrency,
                    formattedNumber,
                    targetCurrency
                )
            }
            GroupCurrencyRateUiModel(
                currency = targetCurrency,
                formattedRate = formattedRate
            )
        }.toImmutableList()
    }

    override fun formatBudgetAmountForInput(budgetAmount: BigDecimal?): String {
        if (budgetAmount == null || budgetAmount <= BigDecimal.ZERO) return ""
        val maxDecimals = budgetAmount.stripTrailingZeros().scale().coerceAtLeast(0)
        return budgetAmount.formatForEditing(
            locale = localeProvider.getCurrentLocale(),
            maxDecimalPlaces = maxDecimals,
            minDecimalPlaces = 0
        )
    }

    override fun resolveCurrencySymbol(currencyCode: String): String =
        resolveCurrencySymbol(currencyCode, localeProvider.getCurrentLocale()).ifBlank { currencyCode }

    private fun buildGroupMemberUiModels(
        group: Group,
        memberProfiles: Map<String, User>,
        currentUserId: String?
    ): ImmutableList<GroupMemberUiModel> {
        val currentLocale = localeProvider.getCurrentLocale()
        val localeComparator = localeAwareComparator<GroupMemberUiModel>(currentLocale) { it.displayName }
        return group.members.map { userId ->
            val profile = memberProfiles[userId]
            val isCreator = userId == group.createdBy
            val roleBadgeText = resourceProvider.getString(
                if (isCreator) R.string.group_member_role_creator else R.string.group_member_role_member
            )
            GroupMemberUiModel(
                userId = userId,
                displayName = userUiMapper.mapToDisplayName(
                    user = profile,
                    fallbackUserId = userId,
                    currentUserId = currentUserId,
                    selfIdentificationContext = if (currentUserId != null) {
                        SelfIdentificationContextEnum.NOMINATIVE
                    } else {
                        null
                    }
                ),
                avatarUrl = profile?.profileImagePath,
                isCreator = isCreator,
                roleBadgeText = roleBadgeText
            )
        }.sortedWith(
            compareByDescending<GroupMemberUiModel> { it.userId == currentUserId }
                .thenComparing(localeComparator)
        ).toImmutableList()
    }
}

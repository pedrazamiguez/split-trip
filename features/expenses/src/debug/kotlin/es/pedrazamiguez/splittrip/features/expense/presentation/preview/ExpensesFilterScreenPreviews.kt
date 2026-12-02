package es.pedrazamiguez.splittrip.features.expense.presentation.preview

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewNarrowThemes
import es.pedrazamiguez.splittrip.domain.enums.ExpenseAttribute
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.model.ExpenseFilterCriteria
import es.pedrazamiguez.splittrip.features.expense.presentation.screen.ExpensesFilterScreen
import java.time.LocalDate
import kotlinx.collections.immutable.persistentListOf

@PreviewComplete
@Composable
private fun ExpensesFilterScreenDefaultPreview() {
    ExpensesFilterPreviewHelper { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenSingleCategoryPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedCategories = setOf(ExpenseCategory.FOOD)
        ),
        matchingExpensesCount = 4
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenMultipleCategoriesPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedCategories = setOf(ExpenseCategory.FOOD, ExpenseCategory.TRANSPORT),
            selectedSubcategories = setOf(
                ExpenseSubcategory.RESTAURANT,
                ExpenseSubcategory.TAXI_RIDESHARE
            )
        ),
        matchingExpensesCount = 2
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenMemberFilterPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedMemberIds = setOf("user-1", "user-2")
        ),
        matchingExpensesCount = 3
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenDateRangePreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            startDate = LocalDate.of(2026, 6, 1),
            endDate = LocalDate.of(2026, 6, 15)
        ),
        matchingExpensesCount = 5
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenPresetDatePreview() {
    val today = LocalDate.now()
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            startDate = today,
            endDate = today
        ),
        matchingExpensesCount = 3,
        today = today
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenPaymentMethodPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedPaymentMethods = setOf(PaymentMethod.ALIPAY, PaymentMethod.CASH)
        ),
        matchingExpensesCount = 2
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenPaymentStatusPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedPaymentStatuses = setOf(PaymentStatus.SCHEDULED, PaymentStatus.REFUNDABLE)
        ),
        matchingExpensesCount = 2
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenAttributesPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedAttributes = setOf(ExpenseAttribute.HAS_RECEIPT, ExpenseAttribute.HAS_NOTE)
        ),
        matchingExpensesCount = 2
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenAmountRangePreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            minAmount = 1000L,
            maxAmount = 5000L
        ),
        matchingExpensesCount = 3
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenCurrencyFilterPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            filterCurrency = "USD",
            minAmount = 2500L
        ),
        groupCurrencies = persistentListOf("EUR", "USD", "GBP"),
        matchingExpensesCount = 2
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewNarrowThemes
@Composable
private fun ExpensesFilterScreenMultipleCategoriesNarrowPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedCategories = setOf(ExpenseCategory.FOOD, ExpenseCategory.TRANSPORT),
            selectedSubcategories = setOf(
                ExpenseSubcategory.RESTAURANT,
                ExpenseSubcategory.TAXI_RIDESHARE,
                ExpenseSubcategory.TRAIN
            )
        ),
        matchingExpensesCount = 2
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenMinimalOptionsPreview() {
    ExpensesFilterPreviewHelper(
        availablePaymentMethods = persistentListOf(PaymentMethod.CASH),
        availablePaymentStatuses = persistentListOf(PaymentStatus.FINISHED),
        availableAttributes = persistentListOf(),
        matchingExpensesCount = 1,
        totalExpensesCount = 1
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

@PreviewComplete
@Composable
private fun ExpensesFilterScreenPreSelectedMissingOptionsPreview() {
    ExpensesFilterPreviewHelper(
        draftCriteria = ExpenseFilterCriteria(
            selectedPaymentMethods = setOf(PaymentMethod.PAYPAL),
            selectedAttributes = setOf(ExpenseAttribute.HAS_RECEIPT)
        ),
        availablePaymentMethods = persistentListOf(PaymentMethod.CASH),
        availablePaymentStatuses = persistentListOf(PaymentStatus.FINISHED),
        availableAttributes = persistentListOf(),
        matchingExpensesCount = 0
    ) { uiState ->
        ExpensesFilterScreen(uiState = uiState)
    }
}

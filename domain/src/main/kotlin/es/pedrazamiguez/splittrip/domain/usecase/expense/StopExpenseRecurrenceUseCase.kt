package es.pedrazamiguez.splittrip.domain.usecase.expense

import es.pedrazamiguez.splittrip.domain.usecase.UseCase

interface StopExpenseRecurrenceUseCase : UseCase {
    suspend operator fun invoke(groupId: String, expenseId: String): Result<Unit>
}

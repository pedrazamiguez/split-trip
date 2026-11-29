package es.pedrazamiguez.splittrip.domain.usecase.expense

import es.pedrazamiguez.splittrip.domain.usecase.UseCase
import java.time.LocalDate

interface MaterializeRecurringExpensesUseCase : UseCase {
    suspend operator fun invoke(
        groupId: String,
        today: LocalDate = LocalDate.now()
    ): Result<Int>
}

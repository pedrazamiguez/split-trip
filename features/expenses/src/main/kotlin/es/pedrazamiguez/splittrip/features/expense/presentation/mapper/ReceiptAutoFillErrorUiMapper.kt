package es.pedrazamiguez.splittrip.features.expense.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.exception.AiCoreBusyException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInferenceException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInsufficientStorageException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreModelUnavailableException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreServiceDisconnectedException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreUpdateRequiredException
import es.pedrazamiguez.splittrip.features.expense.R

class ReceiptAutoFillErrorUiMapper {
    fun mapErrorToMessage(error: Throwable): UiText {
        val aiCoreError = error.findAiCoreException()
        return when (aiCoreError) {
            is AiCoreModelUnavailableException ->
                UiText.StringResource(R.string.expense_autofill_aicore_model_unavailable)
            is AiCoreInsufficientStorageException ->
                UiText.StringResource(R.string.expense_autofill_aicore_insufficient_storage)
            is AiCoreUpdateRequiredException ->
                UiText.StringResource(R.string.expense_autofill_aicore_update_required)
            is AiCoreBusyException ->
                UiText.StringResource(R.string.expense_autofill_aicore_busy)
            is AiCoreServiceDisconnectedException ->
                UiText.StringResource(R.string.expense_autofill_aicore_service_disconnected)
            is AiCoreInferenceException,
            null ->
                UiText.StringResource(R.string.expense_autofill_failed)
        }
    }

    private fun Throwable.findAiCoreException(): AiCoreException? {
        return generateSequence(this) { it.cause }
            .take(MAX_CAUSE_CHAIN_DEPTH)
            .filterIsInstance<AiCoreException>()
            .firstOrNull()
    }

    private companion object {
        private const val MAX_CAUSE_CHAIN_DEPTH = 5
    }
}

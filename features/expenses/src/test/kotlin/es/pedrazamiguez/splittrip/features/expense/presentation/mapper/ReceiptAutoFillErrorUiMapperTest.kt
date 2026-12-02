package es.pedrazamiguez.splittrip.features.expense.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.exception.AiCoreBusyException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInferenceException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInsufficientStorageException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreModelUnavailableException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreServiceDisconnectedException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreUpdateRequiredException
import es.pedrazamiguez.splittrip.features.expense.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReceiptAutoFillErrorUiMapperTest {

    private val mapper = ReceiptAutoFillErrorUiMapper()

    @Test
    fun `maps AiCoreModelUnavailableException to expense_autofill_aicore_model_unavailable`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_aicore_model_unavailable),
            mapper.mapErrorToMessage(AiCoreModelUnavailableException())
        )
    }

    @Test
    fun `maps AiCoreInsufficientStorageException to expense_autofill_aicore_insufficient_storage`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_aicore_insufficient_storage),
            mapper.mapErrorToMessage(AiCoreInsufficientStorageException())
        )
    }

    @Test
    fun `maps AiCoreUpdateRequiredException to expense_autofill_aicore_update_required`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_aicore_update_required),
            mapper.mapErrorToMessage(AiCoreUpdateRequiredException())
        )
    }

    @Test
    fun `maps AiCoreBusyException to expense_autofill_aicore_busy`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_aicore_busy),
            mapper.mapErrorToMessage(AiCoreBusyException())
        )
    }

    @Test
    fun `maps AiCoreServiceDisconnectedException to expense_autofill_aicore_service_disconnected`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_aicore_service_disconnected),
            mapper.mapErrorToMessage(AiCoreServiceDisconnectedException())
        )
    }

    @Test
    fun `maps AiCoreInferenceException to expense_autofill_failed`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_failed),
            mapper.mapErrorToMessage(AiCoreInferenceException())
        )
    }

    @Test
    fun `maps generic RuntimeException to expense_autofill_failed`() {
        assertEquals(
            UiText.StringResource(R.string.expense_autofill_failed),
            mapper.mapErrorToMessage(RuntimeException("boom"))
        )
    }

    @Test
    fun `unwraps nested AiCoreInsufficientStorageException cause to expense_autofill_aicore_insufficient_storage`() {
        val wrapped = IllegalStateException("outer", AiCoreInsufficientStorageException())

        assertEquals(
            UiText.StringResource(R.string.expense_autofill_aicore_insufficient_storage),
            mapper.mapErrorToMessage(wrapped)
        )
    }
}

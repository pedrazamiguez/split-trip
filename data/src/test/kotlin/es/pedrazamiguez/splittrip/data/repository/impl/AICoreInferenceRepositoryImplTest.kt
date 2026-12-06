package es.pedrazamiguez.splittrip.data.repository.impl

import com.google.ai.edge.aicore.GenerateContentResponse
import com.google.ai.edge.aicore.GenerativeAIException.ErrorCode
import com.google.ai.edge.aicore.GenerativeModel
import es.pedrazamiguez.splittrip.data.aicore.AICoreDownloadStateTracker
import es.pedrazamiguez.splittrip.data.aicore.connectionException
import es.pedrazamiguez.splittrip.data.aicore.downloadException
import es.pedrazamiguez.splittrip.data.aicore.inferenceException
import es.pedrazamiguez.splittrip.data.aicore.preparationException
import es.pedrazamiguez.splittrip.domain.enums.AiEngineType
import es.pedrazamiguez.splittrip.domain.exception.AiCoreBusyException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInferenceException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInsufficientStorageException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreModelUnavailableException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreServiceDisconnectedException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreUpdateRequiredException
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AICoreInferenceRepositoryImplTest {

    private lateinit var generativeModel: GenerativeModel
    private lateinit var downloadStateTracker: AICoreDownloadStateTracker
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: AICoreInferenceRepositoryImpl

    @BeforeEach
    fun setUp() {
        generativeModel = mockk(relaxed = true)
        downloadStateTracker = AICoreDownloadStateTracker()
        repository = AICoreInferenceRepositoryImpl(
            generativeModel = generativeModel,
            downloadStateTracker = downloadStateTracker,
            defaultDispatcher = testDispatcher
        )
    }

    @AfterEach
    fun tearDown() {
        clearAllMocks()
        unmockkAll()
    }

    @Test
    fun `getEngineType returns AI_CORE_GEMMA_4`() {
        assertEquals(AiEngineType.AI_CORE_GEMMA_4, repository.getEngineType())
    }

    @Test
    fun `generateContent prepares engine and returns text`() = runTest(testDispatcher) {
        val mockResponse = mockk<GenerateContentResponse>()
        every { mockResponse.text } returns "Hello World"
        coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse

        val result = repository.generateContent("prompt")

        assertTrue(result.isSuccess)
        assertEquals("Hello World", result.getOrThrow())
        coVerify(exactly = 1) { generativeModel.prepareInferenceEngine() }
        coVerify(exactly = 1) { generativeModel.generateContent("prompt") }
    }

    @Test
    fun `generateContent returns failure when exception is thrown`() = runTest(testDispatcher) {
        val exception = RuntimeException("inference error")
        coEvery { generativeModel.generateContent(any<String>()) } throws exception

        val result = repository.generateContent("prompt")

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }

    @Test
    fun `generateContent prepares engine only once across consecutive successful calls`() = runTest(testDispatcher) {
        val mockResponse = mockk<GenerateContentResponse>()
        every { mockResponse.text } returns "ok"
        coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse

        assertTrue(repository.generateContent("prompt1").isSuccess)
        assertTrue(repository.generateContent("prompt2").isSuccess)

        coVerify(exactly = 1) { generativeModel.prepareInferenceEngine() }
    }

    @Test
    fun `generateContent resets enginePrepared on SERVICE_DISCONNECTED and re-prepares on next call`() =
        runTest(testDispatcher) {
            val mockResponse = mockk<GenerateContentResponse>()
            every { mockResponse.text } returns "ok"
            coEvery { generativeModel.generateContent(any<String>()) } returnsMany listOf(
                mockResponse
            ) andThenThrows connectionException(
                "disconnected",
                null,
                ErrorCode.SERVICE_DISCONNECTED
            ) andThen mockResponse

            assertTrue(repository.generateContent("p1").isSuccess)

            val failedResult = repository.generateContent("p2")
            assertTrue(failedResult.isFailure)
            assertTrue(failedResult.exceptionOrNull() is AiCoreServiceDisconnectedException)

            assertTrue(repository.generateContent("p3").isSuccess)
            coVerify(exactly = 2) { generativeModel.prepareInferenceEngine() }
        }

    @Test
    fun `generateContent resets enginePrepared on BINDING_DIED and NOT_AVAILABLE and re-prepares on next call`() =
        runTest(testDispatcher) {
            val mockResponse = mockk<GenerateContentResponse>()
            every { mockResponse.text } returns "ok"

            coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse
            assertTrue(repository.generateContent("p1").isSuccess)

            coEvery {
                generativeModel.generateContent(any<String>())
            } throws connectionException("binding died", null, ErrorCode.BINDING_DIED)
            val bindingResult = repository.generateContent("p2")
            assertTrue(bindingResult.exceptionOrNull() is AiCoreServiceDisconnectedException)

            coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse
            assertTrue(repository.generateContent("p3").isSuccess)

            coEvery {
                generativeModel.generateContent(any<String>())
            } throws preparationException("unavailable", null, ErrorCode.NOT_AVAILABLE)
            val unavailableResult = repository.generateContent("p4")
            assertTrue(unavailableResult.exceptionOrNull() is AiCoreModelUnavailableException)

            coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse
            assertTrue(repository.generateContent("p5").isSuccess)

            coVerify(exactly = 3) { generativeModel.prepareInferenceEngine() }
        }

    @Test
    fun `generateContent does NOT reset enginePrepared on BUSY or REQUEST_TOO_LARGE`() = runTest(testDispatcher) {
        val mockResponse = mockk<GenerateContentResponse>()
        every { mockResponse.text } returns "ok"

        coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse
        assertTrue(repository.generateContent("p1").isSuccess)

        coEvery {
            generativeModel.generateContent(any<String>())
        } throws inferenceException("busy", null, ErrorCode.BUSY)
        val busyResult = repository.generateContent("p2")
        assertTrue(busyResult.exceptionOrNull() is AiCoreBusyException)

        coEvery {
            generativeModel.generateContent(any<String>())
        } throws inferenceException("too large", null, ErrorCode.REQUEST_TOO_LARGE)
        val tooLargeResult = repository.generateContent("p3")
        assertTrue(tooLargeResult.exceptionOrNull() is AiCoreInferenceException)

        coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse
        assertTrue(repository.generateContent("p4").isSuccess)

        coVerify(exactly = 1) { generativeModel.prepareInferenceEngine() }
    }

    @Test
    fun `generateContent maps NOT_ENOUGH_DISK_SPACE from prepare to storage error and allows retry`() =
        runTest(testDispatcher) {
            val mockResponse = mockk<GenerateContentResponse>()
            every { mockResponse.text } returns "ok"
            coEvery {
                generativeModel.prepareInferenceEngine()
            } throws downloadException("disk", null, ErrorCode.NOT_ENOUGH_DISK_SPACE) andThen null
            coEvery { generativeModel.generateContent(any<String>()) } returns mockResponse

            val failedResult = repository.generateContent("p1")
            assertTrue(failedResult.isFailure)
            assertTrue(failedResult.exceptionOrNull() is AiCoreInsufficientStorageException)

            val successResult = repository.generateContent("p2")
            assertTrue(successResult.isSuccess)
            coVerify(exactly = 2) { generativeModel.prepareInferenceEngine() }
        }

    @Test
    fun `generateContent maps NEEDS_SYSTEM_UPDATE to AiCoreUpdateRequiredException`() = runTest(testDispatcher) {
        coEvery {
            generativeModel.prepareInferenceEngine()
        } throws preparationException("update", null, ErrorCode.NEEDS_SYSTEM_UPDATE)

        val result = repository.generateContent("p1")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AiCoreUpdateRequiredException)
    }

    @Test
    fun `generateContent uses tracker NOT_ENOUGH_DISK_SPACE status when SDK throws UNKNOWN`() =
        runTest(testDispatcher) {
            coEvery { generativeModel.prepareInferenceEngine() } coAnswers {
                downloadStateTracker.onDownloadFailed(
                    AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE,
                    downloadException("disk", null, ErrorCode.UNKNOWN)
                )
                throw downloadException("disk", null, ErrorCode.UNKNOWN)
            }

            val result = repository.generateContent("p1")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AiCoreInsufficientStorageException)
        }

    @Test
    fun `generateContent clears stale download failure state before next preparation attempt`() =
        runTest(testDispatcher) {
            downloadStateTracker.onDownloadFailed(
                AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE,
                downloadException("disk", null, ErrorCode.UNKNOWN)
            )
            coEvery {
                generativeModel.generateContent(any<String>())
            } throws inferenceException("too large", null, ErrorCode.REQUEST_TOO_LARGE)

            val result = repository.generateContent("p1")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AiCoreInferenceException)
        }

    @Test
    fun `generateContent rethrows CancellationException without swallowing`() = runTest(testDispatcher) {
        coEvery { generativeModel.generateContent(any<String>()) } throws CancellationException("cancelled")

        try {
            repository.generateContent("prompt")
            fail("Expected CancellationException to be rethrown")
        } catch (e: CancellationException) {
            assertEquals("cancelled", e.message)
        }
    }

    @Test
    fun `generateStructuredOutput prepends jsonSchema instruction to prompt and sanitizes fenced JSON output`() =
        runTest(testDispatcher) {
            val promptSlot = slot<String>()
            val mockResponse = mockk<GenerateContentResponse>()
            every { mockResponse.text } returns "Here is the JSON:\n```json\n{\"amount\":\"12.50\"}\n```"
            coEvery { generativeModel.generateContent(capture(promptSlot)) } returns mockResponse

            val result = repository.generateStructuredOutput("Extract receipt", """{"type":"object"}""")

            assertTrue(result.isSuccess)
            assertTrue(promptSlot.captured.contains("""{"type":"object"}"""))
            assertTrue(promptSlot.captured.endsWith("Extract receipt"))
            assertEquals("""{"amount":"12.50"}""", result.getOrThrow())
        }

    @Test
    fun `generateStructuredOutput omits schema section when jsonSchema is blank and sanitizes output`() =
        runTest(testDispatcher) {
            val promptSlot = slot<String>()
            val mockResponse = mockk<GenerateContentResponse>()
            every { mockResponse.text } returns "```json\n{\"ok\":true}\n```"
            coEvery { generativeModel.generateContent(capture(promptSlot)) } returns mockResponse

            val result = repository.generateStructuredOutput("Extract receipt", "   ")

            assertTrue(result.isSuccess)
            assertEquals("Extract receipt", promptSlot.captured)
            assertEquals("""{"ok":true}""", result.getOrThrow())
        }

    @Test
    fun `generateStructuredOutput maps AICore SDK errors and resets enginePrepared when required`() =
        runTest(testDispatcher) {
            val mockResponse = mockk<GenerateContentResponse>()
            every { mockResponse.text } returns """{"ok":true}"""
            coEvery {
                generativeModel.generateContent(any<String>())
            } throws connectionException("disconnected", null, ErrorCode.SERVICE_DISCONNECTED) andThen mockResponse

            val failedResult = repository.generateStructuredOutput("Extract receipt", """{"type":"object"}""")
            val secondResult = repository.generateStructuredOutput("Extract receipt", """{"type":"object"}""")

            assertTrue(failedResult.isFailure)
            assertTrue(failedResult.exceptionOrNull() is AiCoreServiceDisconnectedException)
            assertTrue(secondResult.isSuccess)
            coVerify(exactly = 2) { generativeModel.prepareInferenceEngine() }
        }
}

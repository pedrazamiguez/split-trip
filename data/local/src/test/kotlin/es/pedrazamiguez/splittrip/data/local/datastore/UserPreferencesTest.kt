package es.pedrazamiguez.splittrip.data.local.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import es.pedrazamiguez.splittrip.domain.model.OptionalUpdateDismissal
import es.pedrazamiguez.splittrip.domain.repository.AppConfigRepository
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import io.mockk.every
import io.mockk.mockk
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class UserPreferencesTest {

    private lateinit var context: Context
    private lateinit var authenticationService: AuthenticationService
    private lateinit var appConfigRepository: AppConfigRepository

    private companion object {
        private const val USER_A_ID = "user-a-123"
        private const val USER_B_ID = "user-b-456"
        private const val TEST_GROUP_ID = "group-001"
    }

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        authenticationService = mockk()
        appConfigRepository = mockk(relaxed = true) {
            every { defaultCurrencyCode } returns MutableStateFlow("EUR")
        }
        context.dataStore.edit { it.clear() }
    }

    @After
    fun tearDown() = runTest {
        // Clear the entire DataStore after each test to prevent cross-test pollution
        context.dataStore.edit { it.clear() }
    }

    private fun createUserPreferences(userId: String? = USER_A_ID): UserPreferences {
        every { authenticationService.currentUserId() } returns userId
        every { authenticationService.authState } returns flowOf(userId != null)
        return UserPreferences(context, authenticationService, appConfigRepository)
    }

    // ── User Isolation Tests ─────────────────────────────────────────────

    @Test
    fun `selectedGroupId is isolated per user`() = runTest {
        // Given — User A sets a selected group
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setSelectedGroup("groupA", "Group A Name", "EUR")

        // When — User B reads selectedGroupId
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.selectedGroupId.first()

        // Then — User B sees null (no cross-user leakage)
        assertNull(result)
    }

    @Test
    fun `selectedGroupName is isolated per user`() = runTest {
        // Given — User A sets a selected group
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setSelectedGroup("groupA", "Group A Name", "EUR")

        // When — User B reads selectedGroupName
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.selectedGroupName.first()

        // Then — User B sees null
        assertNull(result)
    }

    @Test
    fun `selectedGroupCurrency is isolated per user`() = runTest {
        // Given — User A sets a selected group with currency
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setSelectedGroup("groupA", "Group A Name", "EUR")

        // When — User B reads selectedGroupCurrency
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.selectedGroupCurrency.first()

        // Then — User B sees null
        assertNull(result)
    }

    @Test
    fun `defaultCurrency is isolated per user`() = runTest {
        // Given — User A sets default currency to USD
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setDefaultCurrency("USD")

        // When — User B reads default currency
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.defaultCurrency.first()

        // Then — User B gets the fallback, NOT User A's currency
        assertEquals("EUR", result)
    }

    @Test
    fun `same user reads back their own selectedGroup`() = runTest {
        // Given — User A sets a selected group
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setSelectedGroup("groupA", "Group A Name", "USD")

        // When — Same user reads it back
        val groupId = prefs.selectedGroupId.first()
        val groupName = prefs.selectedGroupName.first()
        val groupCurrency = prefs.selectedGroupCurrency.first()

        // Then
        assertEquals("groupA", groupId)
        assertEquals("Group A Name", groupName)
        assertEquals("USD", groupCurrency)
    }

    @Test
    fun `same user reads back their own defaultCurrency`() = runTest {
        // Given
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setDefaultCurrency("JPY")

        // When
        val result = prefs.defaultCurrency.first()

        // Then
        assertEquals("JPY", result)
    }

    // ── Per-Group Key Isolation ──────────────────────────────────────────

    @Test
    fun `groupLastUsedCurrency is isolated per user`() = runTest {
        // Given — User A sets last used currency for a group
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setGroupLastUsedCurrency(TEST_GROUP_ID, "USD")

        // When — User B reads the same group's last used currency
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.getGroupLastUsedCurrency(TEST_GROUP_ID).first()

        // Then — User B sees null
        assertNull(result)
    }

    @Test
    fun `groupLastUsedPaymentMethod is isolated per user`() = runTest {
        // Given — User A sets last used payment method for a group
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setGroupLastUsedPaymentMethod(TEST_GROUP_ID, "CREDIT_CARD")

        // When — User B reads the same group's last used payment method
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.getGroupLastUsedPaymentMethod(TEST_GROUP_ID).first()

        // Then — User B sees empty list
        assertTrue(result.isEmpty())
    }

    @Test
    fun `groupLastUsedCategory is isolated per user`() = runTest {
        // Given — User A sets last used category for a group
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setGroupLastUsedCategory(TEST_GROUP_ID, "food")

        // When — User B reads the same group's last used category
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.getGroupLastUsedCategory(TEST_GROUP_ID).first()

        // Then — User B sees empty list
        assertTrue(result.isEmpty())
    }

    @Test
    fun `lastSeenBalance is isolated per user`() = runTest {
        // Given — User A sets last seen balance for a group
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setLastSeenBalance(TEST_GROUP_ID, "€150.00")

        // When — User B reads the same group's last seen balance
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.getLastSeenBalance(TEST_GROUP_ID).first()

        // Then — User B sees null
        assertNull(result)
    }

    // ── Onboarding (Device-scoped — SHARED across users) ─────────────────

    @Test
    fun `onboardingComplete is shared across users (device-scoped)`() = runTest {
        // Given — User A completes onboarding
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setOnboardingComplete()

        // When — User B reads onboarding status
        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.isOnboardingComplete.first()

        // Then — User B also sees onboarding as complete (device-level concern)
        assertTrue(result)
    }

    @Test
    fun `onboardingComplete defaults to false`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val result = prefs.isOnboardingComplete.first()
        assertFalse(result)
    }

    // ── clearAll() Selective Removal ─────────────────────────────────────

    @Test
    fun `clearAll only removes current user keys`() = runTest {
        // Use a single instance — the userId is resolved dynamically via the mock
        every { authenticationService.authState } returns flowOf(true)
        val prefs = UserPreferences(context, authenticationService, appConfigRepository)

        // Given — User A writes preferences
        every { authenticationService.currentUserId() } returns USER_A_ID
        prefs.setSelectedGroup("groupA", "Group A", "EUR")
        prefs.setDefaultCurrency("USD")
        prefs.setGroupLastUsedCurrency(TEST_GROUP_ID, "USD")

        // Given — User B writes preferences
        every { authenticationService.currentUserId() } returns USER_B_ID
        prefs.setSelectedGroup("groupB", "Group B", "GBP")
        prefs.setDefaultCurrency("GBP")

        // When — User A clears their preferences
        every { authenticationService.currentUserId() } returns USER_A_ID
        prefs.clearAll()

        // Then — User A's data is gone
        assertNull(prefs.selectedGroupId.first())
        assertNull(prefs.selectedGroupName.first())
        assertNull(prefs.selectedGroupCurrency.first())
        assertEquals("EUR", prefs.defaultCurrency.first())

        // Then — User B's data is still intact
        every { authenticationService.currentUserId() } returns USER_B_ID
        assertEquals("groupB", prefs.selectedGroupId.first())
        assertEquals("Group B", prefs.selectedGroupName.first())
        assertEquals("GBP", prefs.selectedGroupCurrency.first())
        assertEquals("GBP", prefs.defaultCurrency.first())
    }

    @Test
    fun `clearAll preserves device-scoped onboarding key`() = runTest {
        // Given — Onboarding completed and user has preferences
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setOnboardingComplete()
        prefs.setSelectedGroup("groupA", "Group A", "EUR")

        // When — User clears their preferences
        prefs.clearAll()

        // Then — Onboarding stays complete (device-scoped)
        assertTrue(prefs.isOnboardingComplete.first())
        // But user-scoped data is gone
        assertNull(prefs.selectedGroupId.first())
    }

    // ── Anonymous Fallback ───────────────────────────────────────────────

    @Test
    fun `uses anonymous prefix when userId is null`() = runTest {
        // Given — No user authenticated
        val prefs = createUserPreferences(userId = null)
        prefs.setDefaultCurrency("CHF")

        // When — Reading as anonymous
        val result = prefs.defaultCurrency.first()

        // Then — Value is stored under anonymous prefix and readable
        assertEquals("CHF", result)
    }

    @Test
    fun `anonymous preferences are isolated from authenticated user`() = runTest {
        // Given — Anonymous user sets a preference
        val prefsAnon = createUserPreferences(userId = null)
        prefsAnon.setDefaultCurrency("CHF")

        // When — Authenticated user reads the same preference
        val prefsAuth = createUserPreferences(USER_A_ID)
        val result = prefsAuth.defaultCurrency.first()

        // Then — Authenticated user gets the default, not the anonymous value
        assertEquals("EUR", result)
    }

    // ── setSelectedGroup null handling ────────────────────────────────────

    @Test
    fun `setSelectedGroup with null values removes the keys`() = runTest {
        // Given — User has a selected group
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setSelectedGroup("groupA", "Group A", "EUR")

        // When — Setting to null
        prefs.setSelectedGroup(null, null, null)

        // Then — Keys are removed
        assertNull(prefs.selectedGroupId.first())
        assertNull(prefs.selectedGroupName.first())
        assertNull(prefs.selectedGroupCurrency.first())
    }

    @Test
    fun `setSelectedGroup with null currency removes only currency key`() = runTest {
        // Given — User has a selected group with currency
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setSelectedGroup("groupA", "Group A", "EUR")

        // When — Setting group with null currency
        prefs.setSelectedGroup("groupA", "Group A", null)

        // Then — Group ID and name preserved, currency removed
        assertEquals("groupA", prefs.selectedGroupId.first())
        assertEquals("Group A", prefs.selectedGroupName.first())
        assertNull(prefs.selectedGroupCurrency.first())
    }

    // ── MRU List Behavior ────────────────────────────────────────────────

    @Test
    fun `MRU list limits to 3 items`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)

        // Add 4 payment methods
        prefs.setGroupLastUsedPaymentMethod(TEST_GROUP_ID, "CASH")
        prefs.setGroupLastUsedPaymentMethod(TEST_GROUP_ID, "CREDIT_CARD")
        prefs.setGroupLastUsedPaymentMethod(TEST_GROUP_ID, "DEBIT_CARD")
        prefs.setGroupLastUsedPaymentMethod(TEST_GROUP_ID, "BANK_TRANSFER")

        val result = prefs.getGroupLastUsedPaymentMethod(TEST_GROUP_ID).first()

        // Only the 3 most recent
        assertEquals(3, result.size)
        assertEquals("BANK_TRANSFER", result[0])
        assertEquals("DEBIT_CARD", result[1])
        assertEquals("CREDIT_CARD", result[2])
    }

    @Test
    fun `MRU list deduplicates entries`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)

        prefs.setGroupLastUsedCategory(TEST_GROUP_ID, "food")
        prefs.setGroupLastUsedCategory(TEST_GROUP_ID, "transport")
        prefs.setGroupLastUsedCategory(TEST_GROUP_ID, "food") // re-add food

        val result = prefs.getGroupLastUsedCategory(TEST_GROUP_ID).first()

        assertEquals(2, result.size)
        assertEquals("food", result[0]) // most recent
        assertEquals("transport", result[1])
    }

    // ── Active AI Model Settings ─────────────────────────────────────────

    @Test
    fun `activeAiModel is isolated per user`() = runTest {
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setActiveAiModel("LITE_RT_LM")

        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.activeAiModel.first()

        assertNull(result)
    }

    @Test
    fun `same user reads back their own activeAiModel`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setActiveAiModel("AI_CORE_GEMMA_4")

        val result = prefs.activeAiModel.first()

        assertEquals("AI_CORE_GEMMA_4", result)
    }

    // ── User Reconciliation Status (User-scoped) ──────────────────────────

    @Test
    fun `isReconciled defaults to false`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val result = prefs.isReconciled.first()
        assertFalse(result)
    }

    @Test
    fun `isReconciled is isolated per user`() = runTest {
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setIsReconciled(true)

        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.isReconciled.first()

        assertFalse(result)
    }

    @Test
    fun `same user reads back their own isReconciled`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        prefs.setIsReconciled(true)

        val result = prefs.isReconciled.first()

        assertTrue(result)
    }

    // ── App Language & Language Changed Pill (Device-scoped) ─────────────

    @Test
    fun `appLanguage is shared across users (device-scoped)`() = runTest {
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setAppLanguage("es")

        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.appLanguage.first()

        assertEquals("es", result)
    }

    @Test
    fun `appLanguage defaults to null`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val result = prefs.appLanguage.first()
        assertNull(result)
    }

    @Test
    fun `shouldShowLanguagePill is shared across users (device-scoped)`() = runTest {
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setShouldShowLanguagePill(true)

        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.shouldShowLanguagePill.first()

        assertTrue(result)
    }

    @Test
    fun `shouldShowLanguagePill defaults to false`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val result = prefs.shouldShowLanguagePill.first()
        assertFalse(result)
    }

    // ── App Theme (Device-scoped) ────────────────────────────────────────

    @Test
    fun `appTheme is shared across users (device-scoped)`() = runTest {
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setAppTheme("dark")

        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.appTheme.first()

        assertEquals("dark", result)
    }

    @Test
    fun `appTheme defaults to null`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val result = prefs.appTheme.first()
        assertNull(result)
    }

    // ── Biometric App Lock (Device-scoped) ───────────────────────────────

    @Test
    fun `isBiometricLockEnabled defaults to false`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val result = prefs.isBiometricLockEnabled.first()
        assertFalse(result)
    }

    @Test
    fun `setBiometricLockEnabled persists boolean value on device`() = runTest {
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.setBiometricLockEnabled(true)

        val prefsB = createUserPreferences(USER_B_ID)
        val result = prefsB.isBiometricLockEnabled.first()

        assertTrue(result)
    }

    // ── Optional App Update Dismissal (Device-scoped) ────────────────────

    @Test
    fun `getOptionalUpdateDismissal returns null when no dismissal recorded`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)

        assertNull(prefs.getOptionalUpdateDismissal())
    }

    @Test
    fun `recordOptionalUpdateDismissal persists versionCode and timestampMs atomically and is shared across users`() =
        runTest {
            val prefsA = createUserPreferences(USER_A_ID)
            prefsA.recordOptionalUpdateDismissal(versionCode = 1_001_000L, timestampMs = 1_700_000_000_000L)

            val prefsB = createUserPreferences(USER_B_ID)
            val result = prefsB.getOptionalUpdateDismissal()

            assertEquals(
                OptionalUpdateDismissal(
                    versionCode = 1_001_000L,
                    dismissedAtTimestampMs = 1_700_000_000_000L
                ),
                result
            )
        }

    @Test
    fun `clearAll preserves device-scoped optional update dismissal`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        prefs.recordOptionalUpdateDismissal(versionCode = 1_002_000L, timestampMs = 1_700_000_100_000L)
        prefs.setSelectedGroup("groupA", "Group A", "EUR")

        prefs.clearAll()

        assertEquals(
            OptionalUpdateDismissal(
                versionCode = 1_002_000L,
                dismissedAtTimestampMs = 1_700_000_100_000L
            ),
            prefs.getOptionalUpdateDismissal()
        )
        assertNull(prefs.selectedGroupId.first())
    }

    // ── Monthly AI Receipt Scan Count Tests ──────────────────────────────

    @Test
    fun `monthlyAiReceiptScanCount defaults to zero for new month`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)

        val count = prefs.getMonthlyAiReceiptScanCount(YearMonth.of(2026, 11)).first()

        assertEquals(0, count)
    }

    @Test
    fun `incrementMonthlyAiReceiptScanCount increments count sequentially for same month`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val november = YearMonth.of(2026, 11)

        prefs.incrementMonthlyAiReceiptScanCount(november)
        prefs.incrementMonthlyAiReceiptScanCount(november)

        assertEquals(2, prefs.getMonthlyAiReceiptScanCount(november).first())
    }

    @Test
    fun `monthlyAiReceiptScanCount resets across different calendar months`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val november = YearMonth.of(2026, 11)
        val december = YearMonth.of(2026, 12)

        prefs.incrementMonthlyAiReceiptScanCount(november)

        assertEquals(1, prefs.getMonthlyAiReceiptScanCount(november).first())
        assertEquals(0, prefs.getMonthlyAiReceiptScanCount(december).first())
    }

    @Test
    fun `monthlyAiReceiptScanCount is isolated per user and cleared on clearAll`() = runTest {
        val november = YearMonth.of(2026, 11)
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.incrementMonthlyAiReceiptScanCount(november)

        val prefsB = createUserPreferences(USER_B_ID)
        assertEquals(0, prefsB.getMonthlyAiReceiptScanCount(november).first())

        val prefsAForClear = createUserPreferences(USER_A_ID)
        prefsAForClear.clearAll()

        assertEquals(0, prefsAForClear.getMonthlyAiReceiptScanCount(november).first())
    }

    @Test
    fun `monthlyManualReceiptAttachmentCount defaults to zero for new month`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)

        val count = prefs.getMonthlyManualReceiptAttachmentCount(YearMonth.of(2026, 11)).first()

        assertEquals(0, count)
    }

    @Test
    fun `incrementMonthlyManualReceiptAttachmentCount increments count sequentially for same month`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val november = YearMonth.of(2026, 11)

        prefs.incrementMonthlyManualReceiptAttachmentCount(november)
        prefs.incrementMonthlyManualReceiptAttachmentCount(november)

        assertEquals(2, prefs.getMonthlyManualReceiptAttachmentCount(november).first())
    }

    @Test
    fun `monthlyManualReceiptAttachmentCount resets across different calendar months`() = runTest {
        val prefs = createUserPreferences(USER_A_ID)
        val november = YearMonth.of(2026, 11)
        val december = YearMonth.of(2026, 12)

        prefs.incrementMonthlyManualReceiptAttachmentCount(november)

        assertEquals(1, prefs.getMonthlyManualReceiptAttachmentCount(november).first())
        assertEquals(0, prefs.getMonthlyManualReceiptAttachmentCount(december).first())
    }

    @Test
    fun `monthlyManualReceiptAttachmentCount is isolated per user and cleared on clearAll`() = runTest {
        val november = YearMonth.of(2026, 11)
        val prefsA = createUserPreferences(USER_A_ID)
        prefsA.incrementMonthlyManualReceiptAttachmentCount(november)

        val prefsB = createUserPreferences(USER_B_ID)
        assertEquals(0, prefsB.getMonthlyManualReceiptAttachmentCount(november).first())

        val prefsAForClear = createUserPreferences(USER_A_ID)
        prefsAForClear.clearAll()

        assertEquals(0, prefsAForClear.getMonthlyManualReceiptAttachmentCount(november).first())
    }

    @Test
    fun `monthlyReportExportCount increments per month resets across months and isolates per user`() = runTest {
        val november = YearMonth.of(2026, 11)
        val december = YearMonth.of(2026, 12)
        val prefsA = createUserPreferences(USER_A_ID)

        assertEquals(0, prefsA.getMonthlyReportExportCount(november).first())
        prefsA.incrementMonthlyReportExportCount(november)
        assertEquals(1, prefsA.getMonthlyReportExportCount(november).first())
        assertEquals(0, prefsA.getMonthlyReportExportCount(december).first())

        val prefsB = createUserPreferences(USER_B_ID)
        assertEquals(0, prefsB.getMonthlyReportExportCount(november).first())

        val prefsAForClear = createUserPreferences(USER_A_ID)
        prefsAForClear.clearAll()
        assertEquals(0, prefsAForClear.getMonthlyReportExportCount(november).first())
    }

    @Test
    fun `clearForUser removes only target user keys when currentUserId is null`() = runTest {
        every { authenticationService.authState } returns flowOf(true)
        val prefs = UserPreferences(context, authenticationService, appConfigRepository)

        every { authenticationService.currentUserId() } returns USER_A_ID
        prefs.setOnboardingComplete()
        prefs.setSelectedGroup("groupA", "Group A", "EUR")
        prefs.setDefaultCurrency("USD")

        every { authenticationService.currentUserId() } returns USER_B_ID
        prefs.setSelectedGroup("groupB", "Group B", "GBP")
        prefs.setDefaultCurrency("GBP")

        every { authenticationService.currentUserId() } returns null
        prefs.clearForUser(USER_A_ID)

        assertTrue(prefs.isOnboardingComplete.first())

        every { authenticationService.currentUserId() } returns USER_A_ID
        assertNull(prefs.selectedGroupId.first())
        assertEquals("EUR", prefs.defaultCurrency.first())

        every { authenticationService.currentUserId() } returns USER_B_ID
        assertEquals("groupB", prefs.selectedGroupId.first())
        assertEquals("GBP", prefs.defaultCurrency.first())
    }
}

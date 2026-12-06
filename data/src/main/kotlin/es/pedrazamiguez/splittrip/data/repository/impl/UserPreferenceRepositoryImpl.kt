package es.pedrazamiguez.splittrip.data.repository.impl

import es.pedrazamiguez.splittrip.data.local.datastore.UserPreferences
import es.pedrazamiguez.splittrip.domain.enums.AiEngineType
import es.pedrazamiguez.splittrip.domain.model.OptionalUpdateDismissal
import es.pedrazamiguez.splittrip.domain.repository.UserPreferenceRepository
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
class UserPreferenceRepositoryImpl(
    private val userPreferences: UserPreferences
) : UserPreferenceRepository {

    override fun getUserDefaultCurrency(): Flow<String> = userPreferences.defaultCurrency

    override suspend fun setUserDefaultCurrency(currencyCode: String) {
        userPreferences.setDefaultCurrency(currencyCode)
    }

    override fun getActiveAiEngine(): Flow<AiEngineType> = userPreferences.activeAiEngine

    override suspend fun setActiveAiEngine(engineType: AiEngineType) {
        userPreferences.setActiveAiEngine(engineType)
    }

    override fun getAppLanguage(): Flow<String?> = userPreferences.appLanguage

    override suspend fun setAppLanguage(languageCode: String) {
        userPreferences.setAppLanguage(languageCode)
    }

    override fun getShouldShowLanguagePill(): Flow<Boolean> = userPreferences.shouldShowLanguagePill

    override suspend fun setShouldShowLanguagePill(show: Boolean) {
        userPreferences.setShouldShowLanguagePill(show)
    }

    override fun getAppTheme(): Flow<String?> = userPreferences.appTheme

    override suspend fun setAppTheme(themeCode: String) {
        userPreferences.setAppTheme(themeCode)
    }

    override fun getHasSignedOut(): Flow<Boolean> = userPreferences.hasSignedOut

    override suspend fun setHasSignedOut(signedOut: Boolean) {
        userPreferences.setHasSignedOut(signedOut)
    }

    override fun getIsReconciled(): Flow<Boolean> = userPreferences.isReconciled

    override suspend fun setIsReconciled(reconciled: Boolean) {
        userPreferences.setIsReconciled(reconciled)
    }

    override fun getBiometricLockEnabled(): Flow<Boolean> = userPreferences.isBiometricLockEnabled

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        userPreferences.setBiometricLockEnabled(enabled)
    }

    override suspend fun getOptionalUpdateDismissal(): OptionalUpdateDismissal? =
        userPreferences.getOptionalUpdateDismissal()

    override suspend fun recordOptionalUpdateDismissal(versionCode: Long, timestampMs: Long) {
        userPreferences.recordOptionalUpdateDismissal(versionCode, timestampMs)
    }

    override fun getMonthlyAiReceiptScanCount(yearMonth: YearMonth): Flow<Int> =
        userPreferences.getMonthlyAiReceiptScanCount(yearMonth)

    override suspend fun incrementMonthlyAiReceiptScanCount(yearMonth: YearMonth) {
        userPreferences.incrementMonthlyAiReceiptScanCount(yearMonth)
    }

    override fun getMonthlyManualReceiptAttachmentCount(yearMonth: YearMonth): Flow<Int> =
        userPreferences.getMonthlyManualReceiptAttachmentCount(yearMonth)

    override suspend fun incrementMonthlyManualReceiptAttachmentCount(yearMonth: YearMonth) {
        userPreferences.incrementMonthlyManualReceiptAttachmentCount(yearMonth)
    }

    override fun getMonthlyReportExportCount(yearMonth: YearMonth): Flow<Int> =
        userPreferences.getMonthlyReportExportCount(yearMonth)

    override suspend fun incrementMonthlyReportExportCount(yearMonth: YearMonth) {
        userPreferences.incrementMonthlyReportExportCount(yearMonth)
    }

    override suspend fun clearAll() {
        userPreferences.clearAll()
    }

    override suspend fun clearForUser(userId: String) {
        userPreferences.clearForUser(userId)
    }
}

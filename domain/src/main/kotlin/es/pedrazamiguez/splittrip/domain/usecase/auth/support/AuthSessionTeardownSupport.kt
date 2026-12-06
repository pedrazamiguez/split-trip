package es.pedrazamiguez.splittrip.domain.usecase.auth.support

import es.pedrazamiguez.splittrip.domain.repository.UserPreferenceRepository
import es.pedrazamiguez.splittrip.domain.service.LocalDatabaseCleanerService
import es.pedrazamiguez.splittrip.domain.service.SyncTeardownService
import es.pedrazamiguez.splittrip.domain.usecase.notification.UnregisterDeviceTokenUseCase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal suspend fun executeAuthTeardown(
    unregisterDeviceTokenUseCase: UnregisterDeviceTokenUseCase,
    localDatabaseCleaner: LocalDatabaseCleanerService,
    userPreferenceRepository: UserPreferenceRepository,
    syncTeardownService: SyncTeardownService,
    teardownListenersBeforeTokenUnregister: Boolean,
    abortOnSignOutFailure: Boolean,
    signOutAction: suspend () -> Result<Unit>,
    unregisterDeviceTokenBeforeSignOut: Boolean = true,
    clearUserPreferencesForUserId: String? = null,
    onAfterSignOut: (suspend () -> Unit)? = null
): Result<Unit> {
    if (teardownListenersBeforeTokenUnregister) {
        syncTeardownService.teardownAll()
    }

    if (unregisterDeviceTokenBeforeSignOut) {
        // Best-effort device token unregistration — failure must not block teardown
        runCatching { unregisterDeviceTokenUseCase() }
    }

    val signOutResult = signOutAction()
    if (abortOnSignOutFailure && signOutResult.isFailure) {
        return signOutResult
    }

    return withContext(NonCancellable) {
        if (!clearUserPreferencesForUserId.isNullOrBlank()) {
            runCatching { userPreferenceRepository.clearForUser(clearUserPreferencesForUserId) }
        }

        // Preserve user preferences on normal sign-out; account deletion clears them explicitly above.
        userPreferenceRepository.setHasSignedOut(true)
        if (!teardownListenersBeforeTokenUnregister) {
            syncTeardownService.teardownAll()
        }
        if (onAfterSignOut != null) {
            runCatching { onAfterSignOut() }
        }

        runCatching { localDatabaseCleaner.clearAll() }
    }
}

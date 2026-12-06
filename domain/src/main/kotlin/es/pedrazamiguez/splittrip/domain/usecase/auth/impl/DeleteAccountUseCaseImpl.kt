package es.pedrazamiguez.splittrip.domain.usecase.auth.impl

import es.pedrazamiguez.splittrip.domain.repository.UserPreferenceRepository
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.LocalDatabaseCleanerService
import es.pedrazamiguez.splittrip.domain.service.ProfileImageStorageService
import es.pedrazamiguez.splittrip.domain.service.SyncTeardownService
import es.pedrazamiguez.splittrip.domain.usecase.auth.DeleteAccountUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.support.executeAuthTeardown
import es.pedrazamiguez.splittrip.domain.usecase.notification.UnregisterDeviceTokenUseCase

class DeleteAccountUseCaseImpl(
    private val unregisterDeviceTokenUseCase: UnregisterDeviceTokenUseCase,
    private val localDatabaseCleaner: LocalDatabaseCleanerService,
    private val authenticationService: AuthenticationService,
    private val userPreferenceRepository: UserPreferenceRepository,
    private val syncTeardownService: SyncTeardownService,
    private val profileImageStorageService: ProfileImageStorageService
) : DeleteAccountUseCase {

    override suspend operator fun invoke(): Result<Unit> {
        // Capture before deleteAccount() clears the active Firebase user so user-scoped local
        // preferences and cached avatar files can still be purged afterwards.
        val userId = authenticationService.currentUserId()
        return executeAuthTeardown(
            unregisterDeviceTokenUseCase = unregisterDeviceTokenUseCase,
            localDatabaseCleaner = localDatabaseCleaner,
            userPreferenceRepository = userPreferenceRepository,
            syncTeardownService = syncTeardownService,
            teardownListenersBeforeTokenUnregister = false,
            abortOnSignOutFailure = true,
            signOutAction = { authenticationService.deleteAccount() },
            unregisterDeviceTokenBeforeSignOut = false,
            clearUserPreferencesForUserId = userId,
            onAfterSignOut = {
                if (!userId.isNullOrBlank()) {
                    profileImageStorageService.deleteLocalAvatar(userId)
                }
            }
        )
    }
}

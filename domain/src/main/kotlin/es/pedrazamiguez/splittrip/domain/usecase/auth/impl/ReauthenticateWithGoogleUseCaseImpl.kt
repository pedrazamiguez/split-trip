package es.pedrazamiguez.splittrip.domain.usecase.auth.impl

import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.usecase.auth.ReauthenticateWithGoogleUseCase

class ReauthenticateWithGoogleUseCaseImpl(
    private val authenticationService: AuthenticationService
) : ReauthenticateWithGoogleUseCase {

    override suspend operator fun invoke(idToken: String): Result<Unit> {
        return authenticationService.reauthenticateWithGoogle(idToken)
    }
}

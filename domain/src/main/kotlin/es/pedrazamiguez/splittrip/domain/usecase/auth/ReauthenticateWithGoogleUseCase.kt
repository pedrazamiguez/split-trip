package es.pedrazamiguez.splittrip.domain.usecase.auth

interface ReauthenticateWithGoogleUseCase {
    suspend operator fun invoke(idToken: String): Result<Unit>
}

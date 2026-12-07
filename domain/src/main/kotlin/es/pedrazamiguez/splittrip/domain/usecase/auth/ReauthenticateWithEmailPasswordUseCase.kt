package es.pedrazamiguez.splittrip.domain.usecase.auth

interface ReauthenticateWithEmailPasswordUseCase {
    suspend operator fun invoke(email: String, password: String): Result<Unit>
}

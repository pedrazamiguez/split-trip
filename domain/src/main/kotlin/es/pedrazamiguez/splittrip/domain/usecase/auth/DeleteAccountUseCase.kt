package es.pedrazamiguez.splittrip.domain.usecase.auth

interface DeleteAccountUseCase {
    suspend operator fun invoke(): Result<Unit>
}

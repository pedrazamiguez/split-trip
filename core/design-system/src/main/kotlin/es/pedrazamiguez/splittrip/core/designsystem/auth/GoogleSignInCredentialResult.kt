package es.pedrazamiguez.splittrip.core.designsystem.auth

sealed interface GoogleSignInCredentialResult {
    data class Success(val idToken: String) : GoogleSignInCredentialResult
    data object UserCancelled : GoogleSignInCredentialResult
    data class Failure(val throwable: Throwable) : GoogleSignInCredentialResult
}

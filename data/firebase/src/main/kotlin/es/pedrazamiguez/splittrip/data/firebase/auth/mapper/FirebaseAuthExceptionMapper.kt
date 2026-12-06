package es.pedrazamiguez.splittrip.data.firebase.auth.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AccountNotFoundException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.CredentialAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.EmailAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.ProviderAlreadyLinkedException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException

private const val ERROR_ADMIN_RESTRICTED_OPERATION = "ERROR_ADMIN_RESTRICTED_OPERATION"
private const val ERROR_USER_DISABLED = "ERROR_USER_DISABLED"
private const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
private const val ERROR_INVALID_CREDENTIAL = "ERROR_INVALID_CREDENTIAL"
private const val ERROR_WRONG_PASSWORD = "ERROR_WRONG_PASSWORD"
private const val ERROR_INVALID_EMAIL = "ERROR_INVALID_EMAIL"
private const val ERROR_TOO_MANY_REQUESTS = "ERROR_TOO_MANY_REQUESTS"
private const val ERROR_NETWORK_REQUEST_FAILED = "ERROR_NETWORK_REQUEST_FAILED"
private const val ERROR_CREDENTIAL_ALREADY_IN_USE = "ERROR_CREDENTIAL_ALREADY_IN_USE"
private const val ERROR_EMAIL_ALREADY_IN_USE = "ERROR_EMAIL_ALREADY_IN_USE"
private const val ERROR_PROVIDER_ALREADY_LINKED = "ERROR_PROVIDER_ALREADY_LINKED"
private const val ERROR_REQUIRES_RECENT_LOGIN = "ERROR_REQUIRES_RECENT_LOGIN"
private const val ERROR_USER_MISMATCH = "ERROR_USER_MISMATCH"

internal fun Throwable.toDomainAuthException(): Throwable = when (this) {
    is FirebaseTooManyRequestsException -> TooManyAuthAttemptsException(this)
    is FirebaseNetworkException -> AuthNetworkException(this)
    is FirebaseAuthInvalidUserException -> mapInvalidUserException(this)
    is FirebaseAuthUserCollisionException -> mapUserCollisionException(this)
    is FirebaseAuthRecentLoginRequiredException -> RecentLoginRequiredException(this)
    is FirebaseAuthInvalidCredentialsException -> mapInvalidCredentialsException(this)
    is FirebaseAuthException -> mapFirebaseAuthErrorCode(this)
    else -> this
}

internal fun <T> Result<T>.mapAuthFailure(): Result<T> = fold(
    onSuccess = { Result.success(it) },
    onFailure = { Result.failure(it.toDomainAuthException()) }
)

private fun mapInvalidUserException(exception: FirebaseAuthInvalidUserException): Throwable =
    when (exception.errorCode) {
        ERROR_USER_DISABLED -> AccountDisabledException(exception)
        else -> AccountNotFoundException(exception)
    }

private fun mapUserCollisionException(exception: FirebaseAuthUserCollisionException): Throwable =
    when (exception.errorCode) {
        ERROR_EMAIL_ALREADY_IN_USE -> EmailAlreadyInUseException(exception)
        else -> CredentialAlreadyInUseException(exception)
    }

private fun mapInvalidCredentialsException(exception: FirebaseAuthInvalidCredentialsException): Throwable =
    when (exception.errorCode) {
        ERROR_USER_MISMATCH -> UserMismatchException(exception)
        else -> InvalidCredentialsException(exception)
    }

private fun mapFirebaseAuthErrorCode(exception: FirebaseAuthException): Throwable =
    when (exception.errorCode) {
        ERROR_ADMIN_RESTRICTED_OPERATION -> AdminRestrictedOperationException(exception)
        ERROR_USER_DISABLED -> AccountDisabledException(exception)
        ERROR_USER_NOT_FOUND -> AccountNotFoundException(exception)
        ERROR_INVALID_CREDENTIAL,
        ERROR_WRONG_PASSWORD,
        ERROR_INVALID_EMAIL -> InvalidCredentialsException(exception)
        ERROR_TOO_MANY_REQUESTS -> TooManyAuthAttemptsException(exception)
        ERROR_NETWORK_REQUEST_FAILED -> AuthNetworkException(exception)
        ERROR_EMAIL_ALREADY_IN_USE -> EmailAlreadyInUseException(exception)
        ERROR_CREDENTIAL_ALREADY_IN_USE -> CredentialAlreadyInUseException(exception)
        ERROR_PROVIDER_ALREADY_LINKED -> ProviderAlreadyLinkedException(exception)
        ERROR_REQUIRES_RECENT_LOGIN -> RecentLoginRequiredException(exception)
        ERROR_USER_MISMATCH -> UserMismatchException(exception)
        else -> exception
    }

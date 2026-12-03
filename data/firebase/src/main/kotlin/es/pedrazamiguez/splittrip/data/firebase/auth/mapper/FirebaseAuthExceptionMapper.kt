package es.pedrazamiguez.splittrip.data.firebase.auth.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AccountNotFoundException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException

private const val ERROR_ADMIN_RESTRICTED_OPERATION = "ERROR_ADMIN_RESTRICTED_OPERATION"
private const val ERROR_USER_DISABLED = "ERROR_USER_DISABLED"
private const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
private const val ERROR_INVALID_CREDENTIAL = "ERROR_INVALID_CREDENTIAL"
private const val ERROR_WRONG_PASSWORD = "ERROR_WRONG_PASSWORD"
private const val ERROR_INVALID_EMAIL = "ERROR_INVALID_EMAIL"
private const val ERROR_TOO_MANY_REQUESTS = "ERROR_TOO_MANY_REQUESTS"
private const val ERROR_NETWORK_REQUEST_FAILED = "ERROR_NETWORK_REQUEST_FAILED"

internal fun Throwable.toDomainAuthException(): Throwable = when (this) {
    is FirebaseTooManyRequestsException -> TooManyAuthAttemptsException(this)
    is FirebaseNetworkException -> AuthNetworkException(this)
    is FirebaseAuthInvalidUserException -> mapInvalidUserException(this)
    is FirebaseAuthInvalidCredentialsException -> InvalidCredentialsException(this)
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
        else -> exception
    }

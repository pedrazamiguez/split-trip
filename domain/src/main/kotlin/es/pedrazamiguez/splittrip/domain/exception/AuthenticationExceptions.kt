package es.pedrazamiguez.splittrip.domain.exception

sealed class AuthenticationException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class InvalidCredentialsException(
    cause: Throwable? = null
) : AuthenticationException("Invalid email or password.", cause)

class AccountNotFoundException(
    cause: Throwable? = null
) : AuthenticationException("No account found for the provided email.", cause)

class AccountDisabledException(
    cause: Throwable? = null
) : AuthenticationException("This account has been disabled.", cause)

class TooManyAuthAttemptsException(
    cause: Throwable? = null
) : AuthenticationException("Too many authentication attempts. Please try again later.", cause)

class AuthNetworkException(
    cause: Throwable? = null
) : AuthenticationException("Network error during authentication.", cause)

class CredentialAlreadyInUseException(
    cause: Throwable? = null
) : AuthenticationException("This credential is already associated with another account.", cause)

class EmailAlreadyInUseException(
    cause: Throwable? = null
) : AuthenticationException("This email address is already associated with another account.", cause)

class ProviderAlreadyLinkedException(
    cause: Throwable? = null
) : AuthenticationException("This sign-in provider is already linked to the account.", cause)

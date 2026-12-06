package es.pedrazamiguez.splittrip.core.designsystem.auth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import kotlinx.coroutines.CancellationException
import timber.log.Timber

object GoogleSignInCredentialHelper {

    const val STAGE_LOGIN_CREDENTIAL = "get_credential"
    const val STAGE_LINK_CREDENTIAL = "link_google_credential"
    const val STAGE_REAUTH_CREDENTIAL = "reauth_google_credential"
    const val STAGE_WEB_CLIENT_ID_RESOLUTION = "web_client_id_resolution"

    private const val AUTH_PROVIDER_GOOGLE = "google"
    private const val KEY_AUTH_PROVIDER = "auth_provider"
    private const val KEY_CREDENTIAL_STAGE = "credential_stage"
    private const val KEY_CANCELLATION_CLASSIFICATION = "cancellation_classified_as"
    private const val CLASSIFICATION_NON_USER_ABORT = "non_user_abort"
    private const val DEFAULT_WEB_CLIENT_ID_RESOURCE = "default_web_client_id"

    internal var idTokenFetcher: suspend (Activity, String) -> String =
        ::fetchGoogleIdTokenFromCredentialManager

    internal fun resetDefaults() {
        idTokenFetcher = ::fetchGoogleIdTokenFromCredentialManager
    }

    fun resolveWebClientId(activity: Activity?): String? {
        if (activity == null) return null
        val resId = activity.resources.getIdentifier(
            DEFAULT_WEB_CLIENT_ID_RESOURCE,
            "string",
            activity.packageName
        )
        return if (resId != 0) activity.getString(resId) else null
    }

    @Suppress("TooGenericExceptionCaught")
    suspend fun acquireGoogleIdToken(
        activity: Activity,
        webClientId: String?,
        credentialStage: String
    ): GoogleSignInCredentialResult {
        if (webClientId.isNullOrBlank()) {
            val error = IllegalStateException(
                "Google Sign-In webClientId (default_web_client_id) is missing or blank"
            )
            Timber.e(error, "Google credential request clicked but webClientId is unavailable")
            recordDiagnosticException(
                throwable = error,
                customKeys = mapOf(
                    KEY_AUTH_PROVIDER to AUTH_PROVIDER_GOOGLE,
                    KEY_CREDENTIAL_STAGE to STAGE_WEB_CLIENT_ID_RESOLUTION
                )
            )
            return GoogleSignInCredentialResult.Failure(error)
        }

        return try {
            val idToken = idTokenFetcher(activity, webClientId)
            GoogleSignInCredentialResult.Success(idToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            handleCancellationException(e, credentialStage)
        } catch (e: NoCredentialException) {
            Timber.w(e, "No Google accounts available ($credentialStage): message=${e.message}")
            recordDiagnosticException(
                throwable = e,
                customKeys = mapOf(
                    KEY_AUTH_PROVIDER to AUTH_PROVIDER_GOOGLE,
                    KEY_CREDENTIAL_STAGE to credentialStage
                )
            )
            GoogleSignInCredentialResult.Failure(e)
        } catch (e: Exception) {
            Timber.e(
                e,
                "Google credential request failed ($credentialStage): " +
                    "type=${e.javaClass.simpleName}, message=${e.message}"
            )
            recordDiagnosticException(
                throwable = e,
                customKeys = mapOf(
                    KEY_AUTH_PROVIDER to AUTH_PROVIDER_GOOGLE,
                    KEY_CREDENTIAL_STAGE to credentialStage
                )
            )
            GoogleSignInCredentialResult.Failure(e)
        }
    }

    private fun handleCancellationException(
        exception: GetCredentialCancellationException,
        credentialStage: String
    ): GoogleSignInCredentialResult {
        if (GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception)) {
            Timber.w(
                exception,
                "Google credential request cancelled by user ($credentialStage): " +
                    "type=${exception.type}, message=${exception.message}"
            )
            return GoogleSignInCredentialResult.UserCancelled
        }

        Timber.e(
            exception,
            "Google credential request aborted by platform/Play Services ($credentialStage): " +
                "type=${exception.type}, message=${exception.message}"
        )
        recordDiagnosticException(
            throwable = exception,
            customKeys = mapOf(
                KEY_AUTH_PROVIDER to AUTH_PROVIDER_GOOGLE,
                KEY_CREDENTIAL_STAGE to credentialStage,
                KEY_CANCELLATION_CLASSIFICATION to CLASSIFICATION_NON_USER_ABORT
            )
        )
        return GoogleSignInCredentialResult.Failure(exception)
    }

    private suspend fun fetchGoogleIdTokenFromCredentialManager(
        activity: Activity,
        webClientId: String
    ): String {
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        val credentialManager = CredentialManager.create(activity)
        val result = credentialManager.getCredential(
            request = request,
            context = activity
        )

        return GoogleIdTokenCredential.createFrom(result.credential.data).idToken
    }
}

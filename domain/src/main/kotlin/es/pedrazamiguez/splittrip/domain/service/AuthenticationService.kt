package es.pedrazamiguez.splittrip.domain.service

import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.model.User
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface AuthenticationService {

    fun currentUserId(): String?

    fun requireUserId(): String

    val authState: Flow<Boolean>

    suspend fun signIn(email: String, password: String): Result<String>

    suspend fun signUp(email: String, displayName: String, password: String): Result<String>

    suspend fun signOut(): Result<Unit>

    /**
     * Returns `true` if the current signed-out transition was initiated explicitly via [signOut]
     * or by an internal authentication rollback (such as a Google collision rollback),
     * rather than an unexpected session revocation or expiration.
     */
    fun isExplicitSignOut(): Boolean

    suspend fun signInWithGoogle(idToken: String): Result<User>

    suspend fun sendPasswordResetEmail(email: String): Result<Unit>

    suspend fun linkGoogleAccount(idToken: String): Result<Unit>

    suspend fun linkEmailPassword(email: String, password: String): Result<Unit>

    suspend fun unlinkProvider(providerType: AuthProviderType): Result<Unit>

    suspend fun deleteAccount(): Result<Unit>

    suspend fun reauthenticateWithEmailPassword(email: String, password: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(idToken: String): Result<Unit>

    suspend fun getLinkedProviders(): Result<List<AuthProviderType>>

    fun getCurrentUserCreationTimestamp(): Long?

    suspend fun signInAnonymously(): Result<String>

    fun currentUserEmail(): String?

    fun currentUserDisplayName(): String?

    fun currentUserPhotoUrl(): String?

    fun isAnonymous(): Boolean
}

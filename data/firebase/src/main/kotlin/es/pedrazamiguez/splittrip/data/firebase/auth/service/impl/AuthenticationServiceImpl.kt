package es.pedrazamiguez.splittrip.data.firebase.auth.service.impl

import android.util.Base64
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import es.pedrazamiguez.splittrip.core.common.extensions.toLocalDateTimeUtc
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.logging.LogTag
import es.pedrazamiguez.splittrip.core.performance.PerformanceMonitor
import es.pedrazamiguez.splittrip.core.performance.PerformanceTraces
import es.pedrazamiguez.splittrip.data.firebase.auth.mapper.mapAuthFailure
import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudUserDataSource
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.exception.EmailCollisionException
import es.pedrazamiguez.splittrip.domain.exception.GoogleCollisionWithEmailPasswordException
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber

@Suppress("TooManyFunctions")
class AuthenticationServiceImpl(
    private val firebaseAuth: FirebaseAuth,
    private val cloudUserDataSource: CloudUserDataSource,
    private val performanceMonitor: PerformanceMonitor,
    private val localeProvider: LocaleProvider
) : AuthenticationService {

    companion object {
        private val EMAIL_REGEX = Regex("\"email\"\\s*:\\s*\"([^\"]+)\"")
    }

    private val authEventTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @Volatile
    private var explicitSignOut: Boolean = false

    @Volatile
    private var isInternalAuthRollback: Boolean = false

    @Volatile
    private var isAccountDeletionInProgress: Boolean = false

    override fun isExplicitSignOut(): Boolean =
        explicitSignOut || isInternalAuthRollback || isAccountDeletionInProgress

    override fun currentUserId(): String? = firebaseAuth.currentUser?.uid

    override fun getCurrentUserCreationTimestamp(): Long? =
        firebaseAuth.currentUser?.metadata?.creationTimestamp

    override fun requireUserId(): String = currentUserId() ?: error("User not logged in")

    private fun evaluateLoggedInState(auth: FirebaseAuth): Boolean {
        val loggedIn = auth.currentUser != null
        if (loggedIn) {
            explicitSignOut = false
        }
        return loggedIn
    }

    override val authState: Flow<Boolean> = callbackFlow {
        val authListener = FirebaseAuth.AuthStateListener { auth ->
            trySend(evaluateLoggedInState(auth))
        }
        val idTokenListener = FirebaseAuth.IdTokenListener { auth ->
            trySend(evaluateLoggedInState(auth))
        }
        val triggerJob = launch {
            authEventTrigger.collect {
                trySend(evaluateLoggedInState(firebaseAuth))
            }
        }
        firebaseAuth.addAuthStateListener(authListener)
        firebaseAuth.addIdTokenListener(idTokenListener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(authListener)
            firebaseAuth.removeIdTokenListener(idTokenListener)
            triggerJob.cancel()
        }
    }

    override suspend fun signIn(email: String, password: String): Result<String> = runCatching {
        performanceMonitor.traceAsync(PerformanceTraces.AUTH_SIGN_IN_EMAIL) {
            val cleanEmail = email.trim().lowercase()
            val uid = try {
                firebaseAuth
                    .signInWithEmailAndPassword(
                        cleanEmail,
                        password
                    )
                    .await().user?.uid ?: ""
            } catch (e: Exception) {
                val canonicalEmail = User.canonicalizeEmail(cleanEmail)
                if (cleanEmail != canonicalEmail) {
                    firebaseAuth
                        .signInWithEmailAndPassword(
                            canonicalEmail,
                            password
                        )
                        .await().user?.uid ?: ""
                } else {
                    throw e
                }
            }
            explicitSignOut = false
            uid
        }
    }.mapAuthFailure()

    override suspend fun signUp(email: String, displayName: String, password: String): Result<String> = runCatching {
        performanceMonitor.traceAsync(PerformanceTraces.AUTH_SIGN_UP) {
            try {
                val authResult = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = authResult.user ?: error("Sign-up succeeded but Firebase user is null")

                // Update Firebase Auth profile with display name
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName)
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()

                // Populate domain User object
                val user = User(
                    userId = firebaseUser.uid,
                    email = email.trim().lowercase(),
                    displayName = displayName,
                    profileImagePath = null,
                    createdAt = firebaseUser.metadata?.creationTimestamp?.toLocalDateTimeUtc()
                        ?: LocalDateTime.now(ZoneOffset.UTC)
                )

                // Persist user document to Firestore in a NonCancellable block to ensure it completes even if the coroutine is cancelled
                withContext(NonCancellable) {
                    cloudUserDataSource.saveUser(user)
                }

                explicitSignOut = false
                firebaseUser.uid
            } catch (e: FirebaseAuthUserCollisionException) {
                throw EmailCollisionException(email, e)
            }
        }
    }.mapAuthFailure()

    override suspend fun signOut(): Result<Unit> = runCatching {
        if (firebaseAuth.currentUser != null) {
            explicitSignOut = true
            var completed = false
            try {
                firebaseAuth.signOut()
                completed = true
            } finally {
                if (!completed) {
                    explicitSignOut = false
                }
            }
        }
    }

    override suspend fun signInWithGoogle(idToken: String): Result<User> = runCatching {
        performanceMonitor.traceAsync(PerformanceTraces.AUTH_SIGN_IN_GOOGLE) {
            val googleEmail = extractEmailFromIdToken(idToken)?.let(User::normalizeEmail)
            val canonicalEmail = googleEmail?.let(User::canonicalizeEmail)

            checkPreSignInGoogleCollision(canonicalEmail, googleEmail, idToken)

            try {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = firebaseAuth.signInWithCredential(credential).await()
                val firebaseUser = authResult.user
                    ?: error("Google sign-in succeeded but Firebase user is null")

                val resolvedEmail = resolveFirebaseUserEmail(firebaseUser)?.let(User::normalizeEmail)
                    ?: googleEmail
                    ?: ""
                val postSignInCanonicalEmail = resolvedEmail
                    .takeIf(String::isNotBlank)
                    ?.let(User::canonicalizeEmail)
                    ?: canonicalEmail

                val isNewUser = authResult.additionalUserInfo?.isNewUser == true
                checkPostSignInGoogleCollision(
                    canonicalEmail = postSignInCanonicalEmail,
                    resolvedEmail = resolvedEmail,
                    firebaseUser = firebaseUser,
                    isNewUser = isNewUser,
                    idToken = idToken
                )

                val user = User(
                    userId = firebaseUser.uid,
                    email = resolvedEmail,
                    displayName = firebaseUser.displayName,
                    profileImagePath = firebaseUser.photoUrl?.toString(),
                    createdAt = firebaseUser.metadata?.creationTimestamp?.toLocalDateTimeUtc()
                )

                // Persist user document before returning.
                // This MUST happen here (not in the UseCase) because Firebase Auth's
                // AuthStateListener fires immediately after signInWithCredential completes,
                // which triggers navigation away from Login and cancels the ViewModel's
                // coroutine scope — any work after this call in the UseCase may never execute.
                // NonCancellable ensures the write survives scope cancellation.
                withContext(NonCancellable) {
                    cloudUserDataSource.saveUser(user)
                }

                explicitSignOut = false
                user
            } catch (e: FirebaseAuthUserCollisionException) {
                val email = e.email ?: extractEmailFromIdToken(idToken)
                if (email.isNullOrEmpty()) {
                    throw e
                }
                throw GoogleCollisionWithEmailPasswordException(email, idToken, e)
            }
        }
    }.mapAuthFailure()

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = runCatching {
        firebaseAuth.setLanguageCode(localeProvider.getCurrentLocale().language)
        val cleanEmail = email.trim().lowercase()
        try {
            firebaseAuth.sendPasswordResetEmail(cleanEmail).await()
        } catch (e: Exception) {
            val canonicalEmail = User.canonicalizeEmail(cleanEmail)
            if (cleanEmail != canonicalEmail) {
                firebaseAuth.sendPasswordResetEmail(canonicalEmail).await()
            } else {
                throw e
            }
        }
        Unit
    }.mapAuthFailure()

    override suspend fun linkGoogleAccount(idToken: String): Result<Unit> = runCatching {
        val user = requireCurrentUser()
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        user.linkWithCredential(credential).await()
        authEventTrigger.tryEmit(Unit)
        Unit
    }.mapAuthFailure()

    override suspend fun linkEmailPassword(email: String, password: String): Result<Unit> = runCatching {
        val user = requireCurrentUser()
        val credential = EmailAuthProvider.getCredential(email.trim().lowercase(), password)
        user.linkWithCredential(credential).await()
        authEventTrigger.tryEmit(Unit)
        Unit
    }.mapAuthFailure()

    override suspend fun unlinkProvider(providerType: AuthProviderType): Result<Unit> = runCatching {
        val user = requireCurrentUser()
        val providerId = when (providerType) {
            AuthProviderType.EMAIL_PASSWORD -> EmailAuthProvider.PROVIDER_ID
            AuthProviderType.GOOGLE -> GoogleAuthProvider.PROVIDER_ID
        }
        val currentProviders = user.providerData.map { it.providerId }
        val signInProviders = currentProviders.filter {
            it == EmailAuthProvider.PROVIDER_ID || it == GoogleAuthProvider.PROVIDER_ID
        }
        if (signInProviders.size <= 1 && signInProviders.contains(providerId)) {
            error("Cannot unlink the last remaining sign-in provider")
        }
        user.unlink(providerId).await()
        authEventTrigger.tryEmit(Unit)
        Unit
    }.mapAuthFailure()

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        val user = requireCurrentUser()
        // Keep deletion flagged across delete().await() so delayed AuthStateListener(currentUser != null)
        // emissions cannot clear explicitSignOut before the resulting null-user transition arrives.
        isAccountDeletionInProgress = true
        var deleted = false
        try {
            user.delete().await()
            deleted = true
            explicitSignOut = true
        } finally {
            isAccountDeletionInProgress = false
            if (!deleted) {
                explicitSignOut = false
            }
        }
    }.mapAuthFailure()

    override suspend fun reauthenticateWithEmailPassword(email: String, password: String): Result<Unit> =
        runCatching {
            val user = requireCurrentUser()
            val cleanEmail = email.trim().lowercase()
            try {
                val credential = EmailAuthProvider.getCredential(cleanEmail, password)
                user.reauthenticate(credential).await()
            } catch (e: Exception) {
                val canonicalEmail = User.canonicalizeEmail(cleanEmail)
                if (cleanEmail != canonicalEmail) {
                    val canonicalCredential = EmailAuthProvider.getCredential(canonicalEmail, password)
                    user.reauthenticate(canonicalCredential).await()
                } else {
                    throw e
                }
            }
            Unit
        }.mapAuthFailure()

    override suspend fun reauthenticateWithGoogle(idToken: String): Result<Unit> = runCatching {
        val user = requireCurrentUser()
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        user.reauthenticate(credential).await()
        Unit
    }.mapAuthFailure()

    override suspend fun getLinkedProviders(): Result<List<AuthProviderType>> = runCatching {
        val user = firebaseAuth.currentUser ?: return@runCatching emptyList()
        user.providerData.mapNotNull { userInfo ->
            when (userInfo.providerId) {
                EmailAuthProvider.PROVIDER_ID -> AuthProviderType.EMAIL_PASSWORD
                GoogleAuthProvider.PROVIDER_ID -> AuthProviderType.GOOGLE
                else -> null
            }
        }.distinct()
    }

    override suspend fun signInAnonymously(): Result<String> = runCatching {
        val uid = firebaseAuth.signInAnonymously().await().user?.uid ?: ""
        explicitSignOut = false
        uid
    }.mapAuthFailure()

    override fun currentUserEmail(): String? =
        firebaseAuth.currentUser?.let(::resolveFirebaseUserEmail)

    private fun resolveFirebaseUserEmail(firebaseUser: FirebaseUser): String? =
        firebaseUser.email?.takeIf(String::isNotBlank)
            ?: firebaseUser.providerData.firstNotNullOfOrNull { it.email?.takeIf(String::isNotBlank) }

    override fun currentUserDisplayName(): String? = firebaseAuth.currentUser?.displayName

    override fun currentUserPhotoUrl(): String? = firebaseAuth.currentUser?.photoUrl?.toString()

    override fun isAnonymous(): Boolean = firebaseAuth.currentUser?.isAnonymous == true

    private fun requireCurrentUser(): FirebaseUser =
        firebaseAuth.currentUser ?: error("No active user")

    private fun extractEmailFromIdToken(idToken: String): String? {
        return runCatching {
            val parts = idToken.split(".")
            if (parts.size > 1) {
                val decodedBytes = Base64.decode(
                    parts[1],
                    Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
                )
                val payload = String(decodedBytes, Charsets.UTF_8)
                EMAIL_REGEX.find(payload)?.groupValues?.get(1)
            } else {
                null
            }
        }.getOrNull()
    }

    private suspend fun checkPreSignInGoogleCollision(
        canonicalEmail: String?,
        googleEmail: String?,
        idToken: String
    ) {
        if (canonicalEmail == null || canonicalEmail == googleEmail) return
        val signInMethods = runCatching {
            firebaseAuth.fetchSignInMethodsForEmail(canonicalEmail).await().signInMethods
        }.getOrNull()
        if (signInMethods?.contains(EmailAuthProvider.PROVIDER_ID) == true) {
            throw GoogleCollisionWithEmailPasswordException(canonicalEmail, idToken)
        }
    }

    private suspend fun checkPostSignInGoogleCollision(
        canonicalEmail: String?,
        resolvedEmail: String,
        firebaseUser: FirebaseUser,
        isNewUser: Boolean,
        idToken: String
    ) {
        // Firebase Auth enforces exact-email uniqueness; a separate Firestore doc for the exact same
        // email after signInWithCredential() can only be an orphaned document, not a live Auth account.
        if (canonicalEmail == null || canonicalEmail == resolvedEmail) return
        val registeredCollisions = cloudUserDataSource.searchUsersByEmail(
            canonicalEmail,
            excludeUserId = firebaseUser.uid
        ).filterNot(User::isPendingUser)
        if (registeredCollisions.isEmpty()) return

        val collisionUser = registeredCollisions.first()
        Timber.tag(LogTag.SERVICE).w(
            "Rolling back Google sign-in due to canonical email collision " +
                "(isNewUser=%s, registeredCollisionCount=%d)",
            isNewUser,
            registeredCollisions.size
        )
        if (!isNewUser) {
            runCatching { cloudUserDataSource.deleteUser(firebaseUser.uid) }
        }
        // Keep rollback flagged across delete().await() so delayed AuthStateListener(currentUser != null)
        // emissions cannot clear the guard before the resulting null-user transition arrives.
        isInternalAuthRollback = true
        var deleted = false
        try {
            firebaseUser.delete().await()
            deleted = true
            explicitSignOut = true
        } finally {
            isInternalAuthRollback = false
            if (!deleted) {
                explicitSignOut = false
            }
        }
        throw GoogleCollisionWithEmailPasswordException(collisionUser.email, idToken)
    }
}

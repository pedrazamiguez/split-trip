package es.pedrazamiguez.splittrip.data.firebase.auth.service.impl

import android.util.Base64
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AdditionalUserInfo
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.SignInMethodQueryResult
import com.google.firebase.auth.UserInfo
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.logging.LogTag
import es.pedrazamiguez.splittrip.core.performance.PerformanceMonitor
import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudUserDataSource
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.CredentialAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.EmailAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.GoogleCollisionWithEmailPasswordException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException
import es.pedrazamiguez.splittrip.domain.model.User
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import java.util.Base64 as JavaBase64
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
class AuthenticationServiceImplTest {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var cloudUserDataSource: CloudUserDataSource
    private lateinit var performanceMonitor: PerformanceMonitor
    private lateinit var localeProvider: LocaleProvider
    private lateinit var service: AuthenticationServiceImpl

    private val testIdToken = "google-id-token"
    private val testUserId = "firebase-uid-123"
    private val testEmail = "user@example.com"
    private val testDisplayName = "Test User"

    private data class LoggedWarning(
        val tag: String?,
        val message: String,
        val throwable: Throwable?
    )

    private val loggedWarnings = mutableListOf<LoggedWarning>()
    private val testTree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == Log.WARN) {
                loggedWarnings.add(LoggedWarning(tag, message, t))
            }
        }
    }

    private fun createTestIdToken(email: String): String {
        val payload = "{\"email\":\"$email\"}"
        val encoded = JavaBase64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray(Charsets.UTF_8))
        return "header.$encoded.signature"
    }

    @BeforeEach
    fun setUp() {
        Timber.plant(testTree)
        firebaseAuth = mockk(relaxed = true)
        cloudUserDataSource = mockk(relaxed = true)
        performanceMonitor = mockk(relaxed = true) {
            every { trace<Any?>(any(), any()) } answers { secondArg<() -> Any?>().invoke() }
            coEvery { traceAsync<Any?>(any(), any()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }
        }
        localeProvider = mockk(relaxed = true) {
            every { getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        }

        mockkStatic(GoogleAuthProvider::class)
        mockkStatic(EmailAuthProvider::class)
        mockkStatic(Base64::class)
        every { Base64.decode(any<String>(), any<Int>()) } answers {
            val input = firstArg<String>()
            JavaBase64.getUrlDecoder().decode(input)
        }

        val defaultSignInResult = mockk<SignInMethodQueryResult> {
            every { signInMethods } returns null
        }
        every { firebaseAuth.fetchSignInMethodsForEmail(any()) } returns Tasks.forResult(defaultSignInResult)

        service = AuthenticationServiceImpl(
            firebaseAuth = firebaseAuth,
            cloudUserDataSource = cloudUserDataSource,
            performanceMonitor = performanceMonitor,
            localeProvider = localeProvider
        )
    }

    @AfterEach
    fun tearDown() {
        Timber.uproot(testTree)
        loggedWarnings.clear()
        unmockkStatic(GoogleAuthProvider::class)
        unmockkStatic(EmailAuthProvider::class)
        unmockkStatic(Base64::class)
    }

    @Nested
    inner class SignInWithGoogle {

        private fun mockSuccessfulGoogleSignIn(): FirebaseUser {
            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(testIdToken, null) } returns credential

            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.uid } returns testUserId
            every { firebaseUser.email } returns testEmail
            every { firebaseUser.displayName } returns testDisplayName
            // android.net.Uri is a final Android framework class that cannot be mocked
            // in JVM unit tests. Using null to test the nullable photoUrl path.
            every { firebaseUser.photoUrl } returns null
            every { firebaseUser.metadata } returns null

            val authResult = mockk<AuthResult>(relaxed = true)
            every { authResult.user } returns firebaseUser
            every { firebaseAuth.signInWithCredential(credential) } returns Tasks.forResult(authResult)

            return firebaseUser
        }

        @Test
        fun `returns User on successful sign-in`() = runTest {
            // Given
            mockSuccessfulGoogleSignIn()
            coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

            // When
            val result = service.signInWithGoogle(testIdToken)

            // Then
            assertTrue(result.isSuccess)
            val user = result.getOrNull()!!
            assertEquals(testUserId, user.userId)
            assertEquals(testEmail, user.email)
            assertEquals(testDisplayName, user.displayName)
            assertNull(user.profileImagePath)
        }

        @Test
        fun `saves user document before returning`() = runTest {
            // Given
            mockSuccessfulGoogleSignIn()
            coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

            // When
            service.signInWithGoogle(testIdToken)

            // Then
            coVerify(exactly = 1) {
                cloudUserDataSource.saveUser(
                    User(
                        userId = testUserId,
                        email = testEmail,
                        displayName = testDisplayName,
                        profileImagePath = null
                    )
                )
            }
        }

        @Test
        fun `fails when user document save fails`() = runTest {
            // Given
            mockSuccessfulGoogleSignIn()
            coEvery { cloudUserDataSource.saveUser(any()) } throws RuntimeException("Firestore write failed")

            // When
            val result = service.signInWithGoogle(testIdToken)

            // Then
            assertTrue(result.isFailure)
            assertEquals("Firestore write failed", result.exceptionOrNull()?.message)
        }

        @Test
        fun `fails when Firebase user is null`() = runTest {
            // Given
            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(testIdToken, null) } returns credential

            val authResult = mockk<AuthResult>()
            every { authResult.user } returns null
            every { firebaseAuth.signInWithCredential(credential) } returns Tasks.forResult(authResult)

            // When
            val result = service.signInWithGoogle(testIdToken)

            // Then
            assertTrue(result.isFailure)
            assertEquals(
                "Google sign-in succeeded but Firebase user is null",
                result.exceptionOrNull()?.message
            )
            coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
        }

        @Test
        fun `fails when signInWithCredential fails`() = runTest {
            // Given
            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(testIdToken, null) } returns credential
            every {
                firebaseAuth.signInWithCredential(credential)
            } returns Tasks.forException(RuntimeException("Auth error"))

            // When
            val result = service.signInWithGoogle(testIdToken)

            // Then
            assertTrue(result.isFailure)
            coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
        }

        @Test
        fun `signInWithGoogle throws collision when canonical email has password provider`() = runTest {
            // Given
            val token = createTestIdToken("pedraza.miguez@gmail.com")
            val canonicalEmail = "pedrazamiguez@gmail.com"
            val queryResult = mockk<SignInMethodQueryResult>()
            every { queryResult.signInMethods } returns listOf(EmailAuthProvider.PROVIDER_ID)
            every { firebaseAuth.fetchSignInMethodsForEmail(canonicalEmail) } returns Tasks.forResult(queryResult)

            // When
            val result = service.signInWithGoogle(token)

            // Then
            assertTrue(result.isFailure)
            val exception = result.exceptionOrNull()
            assertTrue(exception is GoogleCollisionWithEmailPasswordException)
            assertEquals(canonicalEmail, (exception as GoogleCollisionWithEmailPasswordException).email)
            assertEquals(token, exception.idToken)
            coVerify(exactly = 0) { firebaseAuth.signInWithCredential(any()) }
        }

        @Test
        fun `signInWithGoogle deletes duplicate user when Firestore has canonical account`() = runTest {
            // Given
            val token = createTestIdToken("pedraza.miguez@gmail.com")
            val canonicalEmail = "pedrazamiguez@gmail.com"

            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(token, null) } returns credential

            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            every { firebaseUser.uid } returns "new-duplicate-uid"
            every { firebaseUser.delete() } returns Tasks.forResult(null)

            val additionalUserInfo = mockk<AdditionalUserInfo>()
            every { additionalUserInfo.isNewUser } returns true

            val authResult = mockk<AuthResult>()
            every { authResult.user } returns firebaseUser
            every { authResult.additionalUserInfo } returns additionalUserInfo
            every { firebaseAuth.signInWithCredential(credential) } returns Tasks.forResult(authResult)

            val existingUser = User(userId = "original-uid", email = canonicalEmail)
            coEvery {
                cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-duplicate-uid")
            } returns listOf(existingUser)

            // When
            val result = service.signInWithGoogle(token)

            // Then
            assertTrue(result.isFailure)
            val exception = result.exceptionOrNull()
            assertTrue(exception is GoogleCollisionWithEmailPasswordException)
            assertEquals(canonicalEmail, (exception as GoogleCollisionWithEmailPasswordException).email)
            assertEquals(token, exception.idToken)
            coVerify(exactly = 1) { firebaseUser.delete() }
            coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
        }

        @Test
        fun `signInWithGoogle recovers orphaned duplicate user and routes to collision`() = runTest {
            // Given
            val token = createTestIdToken("pedraza.miguez@gmail.com")
            val canonicalEmail = "pedrazamiguez@gmail.com"

            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(token, null) } returns credential

            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            every { firebaseUser.uid } returns "orphaned-duplicate-uid"
            every { firebaseUser.delete() } returns Tasks.forResult(null)

            val additionalUserInfo = mockk<AdditionalUserInfo>()
            every { additionalUserInfo.isNewUser } returns false

            val authResult = mockk<AuthResult>()
            every { authResult.user } returns firebaseUser
            every { authResult.additionalUserInfo } returns additionalUserInfo
            every { firebaseAuth.signInWithCredential(credential) } returns Tasks.forResult(authResult)

            val existingUser = User(userId = "original-uid", email = canonicalEmail)
            coEvery {
                cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "orphaned-duplicate-uid")
            } returns listOf(existingUser)
            coEvery { cloudUserDataSource.deleteUser("orphaned-duplicate-uid") } returns Unit

            // When
            val result = service.signInWithGoogle(token)

            // Then
            assertTrue(result.isFailure)
            val exception = result.exceptionOrNull()
            assertTrue(exception is GoogleCollisionWithEmailPasswordException)
            assertEquals(canonicalEmail, (exception as GoogleCollisionWithEmailPasswordException).email)
            assertEquals(token, exception.idToken)
            coVerify(exactly = 1) { cloudUserDataSource.deleteUser("orphaned-duplicate-uid") }
            coVerify(exactly = 1) { firebaseUser.delete() }
            coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
        }

        @Test
        fun `falls back to providerData email when firebaseUser email is null`() = runTest {
            // Given
            val firebaseUser = mockSuccessfulGoogleSignIn()
            val providerInfo = mockk<UserInfo>()
            every { providerInfo.email } returns "provider@example.com"
            every { firebaseUser.email } returns null
            every { firebaseUser.providerData } returns listOf(providerInfo)
            coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

            // When
            val result = service.signInWithGoogle(testIdToken)

            // Then
            assertTrue(result.isSuccess)
            val user = result.getOrNull()!!
            assertEquals("provider@example.com", user.email)
            coVerify(exactly = 1) {
                cloudUserDataSource.saveUser(
                    User(
                        userId = testUserId,
                        email = "provider@example.com",
                        displayName = testDisplayName,
                        profileImagePath = null
                    )
                )
            }
        }

        @Test
        fun `falls back to idToken email when firebaseUser and providerData emails are blank`() = runTest {
            // Given
            val token = createTestIdToken("  Token@Example.COM ")
            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(token, null) } returns credential

            val providerInfo = mockk<UserInfo>()
            every { providerInfo.email } returns null

            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.uid } returns testUserId
            every { firebaseUser.email } returns ""
            every { firebaseUser.providerData } returns listOf(providerInfo)
            every { firebaseUser.displayName } returns testDisplayName
            every { firebaseUser.photoUrl } returns null
            every { firebaseUser.metadata } returns null

            val authResult = mockk<AuthResult>(relaxed = true)
            every { authResult.user } returns firebaseUser
            every { firebaseAuth.signInWithCredential(credential) } returns Tasks.forResult(authResult)
            coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

            // When
            val result = service.signInWithGoogle(token)

            // Then
            assertTrue(result.isSuccess)
            val user = result.getOrNull()!!
            assertEquals("token@example.com", user.email)
            coVerify(exactly = 1) {
                cloudUserDataSource.saveUser(
                    User(
                        userId = testUserId,
                        email = "token@example.com",
                        displayName = testDisplayName,
                        profileImagePath = null
                    )
                )
            }
        }
    }

    @Nested
    inner class SignInWithGoogleCollision {

        private fun mockGoogleSignIn(
            token: String,
            uid: String,
            email: String?,
            isNewUser: Boolean,
            displayName: String = "Test User"
        ): FirebaseUser {
            val credential = mockk<AuthCredential>()
            every { GoogleAuthProvider.getCredential(token, null) } returns credential

            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            every { firebaseUser.uid } returns uid
            every { firebaseUser.email } returns email
            every { firebaseUser.displayName } returns displayName
            every { firebaseUser.photoUrl } returns null
            every { firebaseUser.metadata } returns null

            val additionalUserInfo = mockk<AdditionalUserInfo>()
            every { additionalUserInfo.isNewUser } returns isNewUser

            val authResult = mockk<AuthResult>()
            every { authResult.user } returns firebaseUser
            every { authResult.additionalUserInfo } returns additionalUserInfo
            every { firebaseAuth.signInWithCredential(credential) } returns Tasks.forResult(authResult)

            return firebaseUser
        }

        @Test
        fun `signInWithGoogle succeeds when Firestore only has pending user with isPending true`() =
            runTest {
                val email = "invited@gmail.com"
                val token = createTestIdToken(email)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = email,
                    isNewUser = true,
                    displayName = "Invited User"
                )

                val pendingUser = User(
                    userId = User.generatePendingUserId(email),
                    email = email,
                    isPending = true
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(email, excludeUserId = "new-google-uid")
                } returns listOf(pendingUser)
                coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

                val result = service.signInWithGoogle(token)

                assertTrue(result.isSuccess)
                coVerify(exactly = 0) { firebaseUser.delete() }
                coVerify(exactly = 1) { cloudUserDataSource.saveUser(any()) }
                assertFalse(service.isExplicitSignOut())
            }

        @Test
        fun `signInWithGoogle succeeds when Firestore only has legacy pending_ user with isPending false`() =
            runTest {
                val email = "legacy@gmail.com"
                val token = createTestIdToken(email)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = email,
                    isNewUser = true,
                    displayName = "Legacy Pending"
                )

                val legacyPendingUser = User(
                    userId = "pending_09e0b295",
                    email = email,
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(email, excludeUserId = "new-google-uid")
                } returns listOf(legacyPendingUser)
                coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

                val result = service.signInWithGoogle(token)

                assertTrue(result.isSuccess)
                coVerify(exactly = 0) { firebaseUser.delete() }
                coVerify(exactly = 1) { cloudUserDataSource.saveUser(any()) }
            }

        @Test
        fun `signInWithGoogle still detects collision when Firestore has both pending user and registered user`() =
            runTest {
                val googleEmail = "col.lision@gmail.com"
                val canonicalEmail = "collision@gmail.com"
                val token = createTestIdToken(googleEmail)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = googleEmail,
                    isNewUser = true
                )
                every { firebaseUser.delete() } returns Tasks.forResult(null)

                val pendingUser = User(
                    userId = User.generatePendingUserId(canonicalEmail),
                    email = canonicalEmail,
                    isPending = true
                )
                val registeredUser = User(
                    userId = "registered-uid",
                    email = canonicalEmail,
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                } returns listOf(pendingUser, registeredUser)

                val result = service.signInWithGoogle(token)

                assertTrue(result.isFailure)
                val exception = result.exceptionOrNull()
                assertTrue(exception is GoogleCollisionWithEmailPasswordException)
                assertEquals(canonicalEmail, (exception as GoogleCollisionWithEmailPasswordException).email)
                coVerify(exactly = 1) { firebaseUser.delete() }
                coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
                assertEquals(1, loggedWarnings.size)
                assertEquals(LogTag.SERVICE, loggedWarnings.single().tag)
                assertNull(loggedWarnings.single().throwable)
            }

        @Test
        fun `signInWithGoogle marks explicitSignOut true during and after collision rollback deletion`() =
            runTest {
                val googleEmail = "col.lision@gmail.com"
                val canonicalEmail = "collision@gmail.com"
                val token = createTestIdToken(googleEmail)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = googleEmail,
                    isNewUser = true
                )
                every { firebaseUser.delete() } answers {
                    assertTrue(service.isExplicitSignOut())
                    Tasks.forResult(null)
                }

                val registeredUser = User(userId = "registered-uid", email = canonicalEmail, isPending = false)
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                } returns listOf(registeredUser)

                val result = service.signInWithGoogle(token)

                assertTrue(result.isFailure)
                assertTrue(service.isExplicitSignOut())
            }

        @Test
        fun `signInWithGoogle resets explicitSignOut to false if collision rollback deletion throws`() =
            runTest {
                val googleEmail = "col.lision@gmail.com"
                val canonicalEmail = "collision@gmail.com"
                val token = createTestIdToken(googleEmail)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = googleEmail,
                    isNewUser = true
                )
                every { firebaseUser.delete() } returns Tasks.forException(RuntimeException("Delete failed"))

                val registeredUser = User(userId = "registered-uid", email = canonicalEmail, isPending = false)
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                } returns listOf(registeredUser)

                val result = service.signInWithGoogle(token)

                assertTrue(result.isFailure)
                assertFalse(service.isExplicitSignOut())
                assertEquals(1, loggedWarnings.size)
                assertEquals(LogTag.SERVICE, loggedWarnings.single().tag)
                assertNull(loggedWarnings.single().throwable)
            }

        @Test
        fun `signInWithGoogle succeeds when Firestore has only isPending true user for dot-variant Gmail`() =
            runTest {
                val googleEmail = "invited.user@gmail.com"
                val canonicalEmail = "inviteduser@gmail.com"
                val token = createTestIdToken(googleEmail)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = googleEmail,
                    isNewUser = true,
                    displayName = "Invited User"
                )

                val pendingUser = User(
                    userId = User.generatePendingUserId(canonicalEmail),
                    email = canonicalEmail,
                    isPending = true
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                } returns listOf(pendingUser)
                coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

                val result = service.signInWithGoogle(token)

                assertTrue(result.isSuccess)
                coVerify(exactly = 1) {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                }
                coVerify(exactly = 0) { firebaseUser.delete() }
                coVerify(exactly = 1) { cloudUserDataSource.saveUser(any()) }
                assertFalse(service.isExplicitSignOut())
                assertTrue(loggedWarnings.isEmpty())
            }

        @Test
        fun `signInWithGoogle succeeds when Firestore has only legacy pending_ user for dot-variant Gmail`() =
            runTest {
                val googleEmail = "legacy.user@gmail.com"
                val canonicalEmail = "legacyuser@gmail.com"
                val token = createTestIdToken(googleEmail)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = googleEmail,
                    isNewUser = true,
                    displayName = "Legacy Pending"
                )

                val legacyPendingUser = User(
                    userId = "pending_09e0b295",
                    email = canonicalEmail,
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                } returns listOf(legacyPendingUser)
                coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

                val result = service.signInWithGoogle(token)

                assertTrue(result.isSuccess)
                coVerify(exactly = 1) {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-google-uid")
                }
                coVerify(exactly = 0) { firebaseUser.delete() }
                coVerify(exactly = 1) { cloudUserDataSource.saveUser(any()) }
                assertTrue(loggedWarnings.isEmpty())
            }

        @Test
        fun `signInWithGoogle succeeds when exact email matches orphaned non-pending Firestore doc`() =
            runTest {
                val email = "salmorejodivino@gmail.com"
                val token = createTestIdToken(email)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-google-uid",
                    email = email,
                    isNewUser = true,
                    displayName = "Salmorejo"
                )

                val orphanedUser = User(
                    userId = "YNV1QzvyE3P1ZJTYfqhsl6w4qJk1",
                    email = email,
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(email, excludeUserId = "new-google-uid")
                } returns listOf(orphanedUser)
                coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

                val result = service.signInWithGoogle(token)

                assertTrue(result.isSuccess)
                val user = result.getOrNull()!!
                assertEquals("new-google-uid", user.userId)
                assertEquals(email, user.email)
                coVerify(exactly = 0) { cloudUserDataSource.searchUsersByEmail(any(), any()) }
                coVerify(exactly = 0) { firebaseUser.delete() }
                coVerify(exactly = 0) { cloudUserDataSource.deleteUser(any()) }
                coVerify(exactly = 1) { cloudUserDataSource.saveUser(any()) }
                assertFalse(service.isExplicitSignOut())
                assertTrue(loggedWarnings.isEmpty())
            }

        @Test
        fun `signInWithGoogle skips rollback for existing exact-email user with orphaned Firestore doc`() =
            runTest {
                val email = "salmorejodivino@gmail.com"
                val token = createTestIdToken(email)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "existing-google-uid",
                    email = email,
                    isNewUser = false,
                    displayName = "Salmorejo"
                )

                val orphanedUser = User(
                    userId = "YNV1QzvyE3P1ZJTYfqhsl6w4qJk1",
                    email = email,
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(email, excludeUserId = "existing-google-uid")
                } returns listOf(orphanedUser)
                coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

                val result = service.signInWithGoogle(token)

                assertTrue(result.isSuccess)
                coVerify(exactly = 0) { cloudUserDataSource.searchUsersByEmail(any(), any()) }
                coVerify(exactly = 0) { cloudUserDataSource.deleteUser(any()) }
                coVerify(exactly = 0) { firebaseUser.delete() }
                coVerify(exactly = 1) { cloudUserDataSource.saveUser(any()) }
                assertTrue(loggedWarnings.isEmpty())
            }

        @Test
        fun `signInWithGoogle detects dot-variant collision via firebaseUser email without idToken claim`() =
            runTest {
                val firebaseUser = mockGoogleSignIn(
                    token = testIdToken,
                    uid = "new-duplicate-uid",
                    email = "pedraza.miguez@gmail.com",
                    isNewUser = true
                )
                every { firebaseUser.delete() } returns Tasks.forResult(null)

                val existingUser = User(
                    userId = "original-uid",
                    email = "pedrazamiguez@gmail.com",
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(
                        "pedrazamiguez@gmail.com",
                        excludeUserId = "new-duplicate-uid"
                    )
                } returns listOf(existingUser)

                val result = service.signInWithGoogle(testIdToken)

                assertTrue(result.isFailure)
                val exception = result.exceptionOrNull()
                assertTrue(exception is GoogleCollisionWithEmailPasswordException)
                assertEquals(
                    "pedrazamiguez@gmail.com",
                    (exception as GoogleCollisionWithEmailPasswordException).email
                )
                coVerify(exactly = 1) { firebaseUser.delete() }
                coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
                assertEquals(1, loggedWarnings.size)
            }

        @Test
        fun `signInWithGoogle emits non-PII warning log on post-sign-in collision rollback`() =
            runTest {
                val googleEmail = "pedraza.miguez@gmail.com"
                val canonicalEmail = "pedrazamiguez@gmail.com"
                val token = createTestIdToken(googleEmail)
                val firebaseUser = mockGoogleSignIn(
                    token = token,
                    uid = "new-duplicate-uid",
                    email = googleEmail,
                    isNewUser = true
                )
                every { firebaseUser.delete() } returns Tasks.forResult(null)

                val existingUser = User(
                    userId = "original-uid",
                    email = canonicalEmail,
                    isPending = false
                )
                coEvery {
                    cloudUserDataSource.searchUsersByEmail(canonicalEmail, excludeUserId = "new-duplicate-uid")
                } returns listOf(existingUser)

                val result = service.signInWithGoogle(token)

                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is GoogleCollisionWithEmailPasswordException)
                assertEquals(1, loggedWarnings.size)
                val warning = loggedWarnings.single()
                assertEquals(LogTag.SERVICE, warning.tag)
                assertNull(warning.throwable)
                assertTrue(warning.message.contains("isNewUser=true"))
                assertTrue(warning.message.contains("registeredCollisionCount=1"))
                assertFalse(warning.message.contains(googleEmail))
                assertFalse(warning.message.contains(canonicalEmail))
                assertFalse(warning.message.contains(token))
                assertFalse(warning.message.contains("new-duplicate-uid"))
                assertFalse(warning.message.contains("original-uid"))
            }
    }

    @Nested
    inner class CurrentUserEmail {

        @Test
        fun `returns top-level email when non-blank`() {
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.email } returns "top@example.com"
            every { firebaseUser.providerData } returns emptyList()
            every { firebaseAuth.currentUser } returns firebaseUser

            assertEquals("top@example.com", service.currentUserEmail())
        }

        @Test
        fun `falls back to providerData email when top-level email is null`() {
            val providerInfo = mockk<UserInfo>()
            every { providerInfo.email } returns "provider@example.com"
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.email } returns null
            every { firebaseUser.providerData } returns listOf(providerInfo)
            every { firebaseAuth.currentUser } returns firebaseUser

            assertEquals("provider@example.com", service.currentUserEmail())
        }

        @Test
        fun `falls back to providerData email when top-level email is blank`() {
            val blankProvider = mockk<UserInfo>()
            every { blankProvider.email } returns null
            val emailProvider = mockk<UserInfo>()
            every { emailProvider.email } returns "provider@example.com"
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.email } returns "   "
            every { firebaseUser.providerData } returns listOf(blankProvider, emailProvider)
            every { firebaseAuth.currentUser } returns firebaseUser

            assertEquals("provider@example.com", service.currentUserEmail())
        }

        @Test
        fun `returns null when currentUser is null or both top-level and providerData emails are blank`() {
            every { firebaseAuth.currentUser } returns null
            assertNull(service.currentUserEmail())

            val blankProvider = mockk<UserInfo>()
            every { blankProvider.email } returns "   "
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.email } returns ""
            every { firebaseUser.providerData } returns listOf(blankProvider)
            every { firebaseAuth.currentUser } returns firebaseUser

            assertNull(service.currentUserEmail())
        }
    }

    @Nested
    inner class SignIn {

        @Test
        fun `signIn succeeds with original email without fallback`() = runTest {
            val email = "user@example.com"
            val password = "password123"
            val authResult = mockk<AuthResult>()
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.uid } returns testUserId
            every { authResult.user } returns firebaseUser
            every { firebaseAuth.signInWithEmailAndPassword(email, password) } returns Tasks.forResult(authResult)

            val result = service.signIn(email, password)

            assertTrue(result.isSuccess)
            assertEquals(testUserId, result.getOrNull())
            coVerify(exactly = 1) { firebaseAuth.signInWithEmailAndPassword(email, password) }
        }

        @Test
        fun `signIn falls back to canonical email when dotted email fails`() = runTest {
            val dottedEmail = "pedraza.miguez@gmail.com"
            val canonicalEmail = "pedrazamiguez@gmail.com"
            val password = "password123"
            val authResult = mockk<AuthResult>()
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.uid } returns testUserId
            every { authResult.user } returns firebaseUser

            every {
                firebaseAuth.signInWithEmailAndPassword(dottedEmail, password)
            } returns Tasks.forException(RuntimeException("User not found"))
            every {
                firebaseAuth.signInWithEmailAndPassword(canonicalEmail, password)
            } returns Tasks.forResult(authResult)

            val result = service.signIn(dottedEmail, password)

            assertTrue(result.isSuccess)
            assertEquals(testUserId, result.getOrNull())
            coVerify(exactly = 1) { firebaseAuth.signInWithEmailAndPassword(dottedEmail, password) }
            coVerify(exactly = 1) { firebaseAuth.signInWithEmailAndPassword(canonicalEmail, password) }
        }

        @Test
        fun `signIn maps FirebaseAuthInvalidCredentialsException to InvalidCredentialsException`() = runTest {
            val firebaseException = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true)
            every {
                firebaseAuth.signInWithEmailAndPassword(testEmail, "wrong-password")
            } returns Tasks.forException(firebaseException)

            val result = service.signIn(testEmail, "wrong-password")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is InvalidCredentialsException)
        }

        @Test
        fun `signIn maps FirebaseNetworkException to AuthNetworkException`() = runTest {
            val firebaseException = mockk<FirebaseNetworkException>(relaxed = true)
            every {
                firebaseAuth.signInWithEmailAndPassword(testEmail, "password123")
            } returns Tasks.forException(firebaseException)

            val result = service.signIn(testEmail, "password123")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AuthNetworkException)
        }
    }

    @Nested
    inner class SignUp {

        @BeforeEach
        fun setUpSignUp() {
            mockkStatic(android.text.TextUtils::class)
            every { android.text.TextUtils.isEmpty(any()) } answers {
                val arg = firstArg<CharSequence?>()
                arg == null || arg.isEmpty()
            }
        }

        @AfterEach
        fun tearDownSignUp() {
            unmockkStatic(android.text.TextUtils::class)
        }

        private fun mockSuccessfulSignUp(
            email: String = "newuser@example.com",
            displayName: String = "New User",
            password: String = "password123",
            userId: String = "firebase-uid-999"
        ): FirebaseUser {
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            every { firebaseUser.uid } returns userId
            every { firebaseUser.email } returns email
            every { firebaseUser.displayName } returns displayName
            every { firebaseUser.updateProfile(any()) } returns Tasks.forResult(null)

            val authResult = mockk<AuthResult>()
            every { authResult.user } returns firebaseUser
            every { firebaseAuth.createUserWithEmailAndPassword(email, password) } returns Tasks.forResult(authResult)

            return firebaseUser
        }

        @Test
        fun `returns userId on successful sign-up`() = runTest {
            // Given
            mockSuccessfulSignUp()
            coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

            // When
            val result = service.signUp("newuser@example.com", "New User", "password123")

            // Then
            assertTrue(result.isSuccess)
            assertEquals("firebase-uid-999", result.getOrNull())
        }

        @Test
        fun `updates profile display name and saves user document to Firestore`() = runTest {
            // Given
            mockSuccessfulSignUp()
            coEvery { cloudUserDataSource.saveUser(any()) } returns Unit

            // When
            service.signUp("newuser@example.com", "New User", "password123")

            // Then
            coVerify(exactly = 1) {
                cloudUserDataSource.saveUser(
                    match { user ->
                        user.userId == "firebase-uid-999" &&
                            user.email == "newuser@example.com" &&
                            user.displayName == "New User" &&
                            user.profileImagePath == null
                    }
                )
            }
        }

        @Test
        fun `fails when Firebase user is null`() = runTest {
            // Given
            val authResult = mockk<AuthResult>()
            every { authResult.user } returns null
            every { firebaseAuth.createUserWithEmailAndPassword(any(), any()) } returns Tasks.forResult(authResult)

            // When
            val result = service.signUp("newuser@example.com", "New User", "password123")

            // Then
            assertTrue(result.isFailure)
            coVerify(exactly = 0) { cloudUserDataSource.saveUser(any()) }
        }

        @Test
        fun `fails when Firestore save fails`() = runTest {
            // Given
            mockSuccessfulSignUp()
            coEvery { cloudUserDataSource.saveUser(any()) } throws RuntimeException("Firestore write failed")

            // When
            val result = service.signUp("newuser@example.com", "New User", "password123")

            // Then
            assertTrue(result.isFailure)
            assertEquals("Firestore write failed", result.exceptionOrNull()?.message)
        }
    }

    @Nested
    inner class SendPasswordResetEmail {

        @Test
        fun `sendPasswordResetEmail sets languageCode on firebaseAuth from localeProvider before sending email`() =
            runTest {
                // Given
                val email = "user@example.com"
                every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
                every { firebaseAuth.sendPasswordResetEmail(email) } returns Tasks.forResult(null)

                // When
                val result = service.sendPasswordResetEmail(email)

                // Then
                assertTrue(result.isSuccess)
                coVerify(exactly = 1) { firebaseAuth.setLanguageCode("es") }
                coVerify(exactly = 1) { firebaseAuth.sendPasswordResetEmail(email) }
            }

        @Test
        fun `sendPasswordResetEmail sets English language code when localeProvider returns English`() =
            runTest {
                // Given
                val email = "user@example.com"
                every { localeProvider.getCurrentLocale() } returns Locale.ENGLISH
                every { firebaseAuth.sendPasswordResetEmail(email) } returns Tasks.forResult(null)

                // When
                val result = service.sendPasswordResetEmail(email)

                // Then
                assertTrue(result.isSuccess)
                coVerify(exactly = 1) { firebaseAuth.setLanguageCode("en") }
                coVerify(exactly = 1) { firebaseAuth.sendPasswordResetEmail(email) }
            }

        @Test
        fun `sendPasswordResetEmail success calls firebaseAuth and returns success`() = runTest {
            // Given
            val email = "user@example.com"
            every { firebaseAuth.sendPasswordResetEmail(email) } returns Tasks.forResult(null)

            // When
            val result = service.sendPasswordResetEmail(email)

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { firebaseAuth.setLanguageCode("es") }
            coVerify(exactly = 1) { firebaseAuth.sendPasswordResetEmail(email) }
        }

        @Test
        fun `sendPasswordResetEmail failure propagates exception from firebaseAuth`() = runTest {
            // Given
            val email = "user@example.com"
            val exception = RuntimeException("Firebase error")
            every { firebaseAuth.sendPasswordResetEmail(email) } returns Tasks.forException(exception)

            // When
            val result = service.sendPasswordResetEmail(email)

            // Then
            assertTrue(result.isFailure)
            assertEquals("Firebase error", result.exceptionOrNull()?.message)
            coVerify(exactly = 1) { firebaseAuth.setLanguageCode("es") }
            coVerify(exactly = 1) { firebaseAuth.sendPasswordResetEmail(email) }
        }

        @Test
        fun `sendPasswordResetEmail falls back to canonical email when dotted email fails`() = runTest {
            val dottedEmail = "pedraza.miguez@gmail.com"
            val canonicalEmail = "pedrazamiguez@gmail.com"

            every {
                firebaseAuth.sendPasswordResetEmail(dottedEmail)
            } returns Tasks.forException(RuntimeException("User not found"))
            every {
                firebaseAuth.sendPasswordResetEmail(canonicalEmail)
            } returns Tasks.forResult(null)

            val result = service.sendPasswordResetEmail(dottedEmail)

            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { firebaseAuth.setLanguageCode("es") }
            coVerify(exactly = 1) { firebaseAuth.sendPasswordResetEmail(dottedEmail) }
            coVerify(exactly = 1) { firebaseAuth.sendPasswordResetEmail(canonicalEmail) }
        }

        @Test
        fun `sendPasswordResetEmail maps FirebaseTooManyRequestsException to TooManyAuthAttemptsException`() = runTest {
            val firebaseException = mockk<FirebaseTooManyRequestsException>(relaxed = true)
            every {
                firebaseAuth.sendPasswordResetEmail(testEmail)
            } returns Tasks.forException(firebaseException)

            val result = service.sendPasswordResetEmail(testEmail)

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is TooManyAuthAttemptsException)
        }
    }

    @Nested
    inner class LinkGoogleAccount {

        @Test
        fun `linkGoogleAccount calls linkWithCredential on firebaseAuth currentUser`() = runTest {
            // Given
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(any()) } returns Tasks.forResult(mockk())

            // When
            val result = service.linkGoogleAccount("google-token")

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { firebaseUser.linkWithCredential(any()) }
        }

        @Test
        fun `linkGoogleAccount maps FirebaseAuthUserCollisionException to CredentialAlreadyInUseException`() =
            runTest {
                val firebaseUser = mockk<FirebaseUser>(relaxed = true)
                val collisionException = mockk<FirebaseAuthUserCollisionException>(relaxed = true)
                every { collisionException.errorCode } returns "ERROR_CREDENTIAL_ALREADY_IN_USE"
                every { firebaseAuth.currentUser } returns firebaseUser
                every { firebaseUser.linkWithCredential(any()) } returns Tasks.forException(collisionException)

                val result = service.linkGoogleAccount("google-token")

                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is CredentialAlreadyInUseException)
            }

        @Test
        fun `linkGoogleAccount maps FirebaseNetworkException to AuthNetworkException`() = runTest {
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val networkException = mockk<FirebaseNetworkException>(relaxed = true)
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(any()) } returns Tasks.forException(networkException)

            val result = service.linkGoogleAccount("google-token")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AuthNetworkException)
        }
    }

    @Nested
    inner class LinkEmailPassword {

        @Test
        fun `linkEmailPassword calls linkWithCredential on firebaseAuth currentUser`() = runTest {
            // Given
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val credential = mockk<AuthCredential>()
            every { EmailAuthProvider.getCredential("email@test.com", "password123") } returns credential
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(credential) } returns Tasks.forResult(mockk())

            // When
            val result = service.linkEmailPassword("email@test.com", "password123")

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { firebaseUser.linkWithCredential(credential) }
        }

        @Test
        fun `linkEmailPassword preserves dots in credential`() = runTest {
            val dottedEmail = "pedraza.miguez@gmail.com"
            val password = "password123"
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val credential = mockk<AuthCredential>()
            every { EmailAuthProvider.getCredential(dottedEmail, password) } returns credential
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(credential) } returns Tasks.forResult(mockk())

            val result = service.linkEmailPassword(dottedEmail, password)

            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { EmailAuthProvider.getCredential(dottedEmail, password) }
            coVerify(exactly = 1) { firebaseUser.linkWithCredential(credential) }
        }

        @Test
        fun `linkEmailPassword maps ERROR_EMAIL_ALREADY_IN_USE to EmailAlreadyInUseException`() =
            runTest {
                val firebaseUser = mockk<FirebaseUser>(relaxed = true)
                val credential = mockk<AuthCredential>()
                val collisionException = mockk<FirebaseAuthUserCollisionException>(relaxed = true)
                every { collisionException.errorCode } returns "ERROR_EMAIL_ALREADY_IN_USE"
                every { EmailAuthProvider.getCredential("email@test.com", "password123") } returns credential
                every { firebaseAuth.currentUser } returns firebaseUser
                every { firebaseUser.linkWithCredential(credential) } returns Tasks.forException(collisionException)

                val result = service.linkEmailPassword("email@test.com", "password123")

                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is EmailAlreadyInUseException)
            }

        @Test
        fun `linkEmailPassword maps ERROR_CREDENTIAL_ALREADY_IN_USE to CredentialAlreadyInUseException`() =
            runTest {
                val firebaseUser = mockk<FirebaseUser>(relaxed = true)
                val credential = mockk<AuthCredential>()
                val collisionException = mockk<FirebaseAuthUserCollisionException>(relaxed = true)
                every { collisionException.errorCode } returns "ERROR_CREDENTIAL_ALREADY_IN_USE"
                every { EmailAuthProvider.getCredential("email@test.com", "password123") } returns credential
                every { firebaseAuth.currentUser } returns firebaseUser
                every { firebaseUser.linkWithCredential(credential) } returns Tasks.forException(collisionException)

                val result = service.linkEmailPassword("email@test.com", "password123")

                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is CredentialAlreadyInUseException)
            }

        @Test
        fun `linkEmailPassword maps FirebaseNetworkException to AuthNetworkException`() = runTest {
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val credential = mockk<AuthCredential>()
            val networkException = mockk<FirebaseNetworkException>(relaxed = true)
            every { EmailAuthProvider.getCredential("email@test.com", "password123") } returns credential
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(credential) } returns Tasks.forException(networkException)

            val result = service.linkEmailPassword("email@test.com", "password123")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AuthNetworkException)
        }
    }

    @Nested
    inner class UnlinkProvider {

        @Test
        fun `unlinkProvider unlinks when multiple providers exist`() = runTest {
            // Given
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val providerInfo1 = mockk<UserInfo>()
            val providerInfo2 = mockk<UserInfo>()
            every { providerInfo1.providerId } returns "password"
            every { providerInfo2.providerId } returns "google.com"

            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.providerData } returns listOf(providerInfo1, providerInfo2)
            every { firebaseUser.unlink("google.com") } returns Tasks.forResult(mockk())

            // When
            val result = service.unlinkProvider(AuthProviderType.GOOGLE)

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { firebaseUser.unlink("google.com") }
        }

        @Test
        fun `unlinkProvider fails when it is the last remaining provider`() = runTest {
            // Given
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val providerInfo = mockk<UserInfo>()
            every { providerInfo.providerId } returns "password"

            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.providerData } returns listOf(providerInfo)

            // When
            val result = service.unlinkProvider(AuthProviderType.EMAIL_PASSWORD)

            // Then
            assertTrue(result.isFailure)
            assertEquals("Cannot unlink the last remaining sign-in provider", result.exceptionOrNull()?.message)
            coVerify(exactly = 0) { firebaseUser.unlink(any()) }
        }

        @Test
        fun `unlinkProvider maps FirebaseNetworkException to AuthNetworkException`() = runTest {
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val providerInfo1 = mockk<UserInfo>()
            val providerInfo2 = mockk<UserInfo>()
            val networkException = mockk<FirebaseNetworkException>(relaxed = true)
            every { providerInfo1.providerId } returns "password"
            every { providerInfo2.providerId } returns "google.com"

            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.providerData } returns listOf(providerInfo1, providerInfo2)
            every { firebaseUser.unlink("google.com") } returns Tasks.forException(networkException)

            val result = service.unlinkProvider(AuthProviderType.GOOGLE)

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AuthNetworkException)
        }
    }

    @Nested
    inner class GetLinkedProviders {

        @Test
        fun `getLinkedProviders returns mapped AuthProviderType list`() = runTest {
            // Given
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val providerInfo1 = mockk<UserInfo>()
            val providerInfo2 = mockk<UserInfo>()
            every { providerInfo1.providerId } returns "password"
            every { providerInfo2.providerId } returns "google.com"

            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.providerData } returns listOf(providerInfo1, providerInfo2)

            // When
            val result = service.getLinkedProviders()

            // Then
            assertTrue(result.isSuccess)
            val providers = result.getOrNull()!!
            assertEquals(2, providers.size)
            assertTrue(providers.contains(AuthProviderType.EMAIL_PASSWORD))
            assertTrue(providers.contains(AuthProviderType.GOOGLE))
        }
    }

    @Nested
    inner class SignInAnonymously {

        @Test
        fun `signInAnonymously returns uid on success`() = runTest {
            // Given
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.uid } returns testUserId
            val authResult = mockk<AuthResult>()
            every { authResult.user } returns firebaseUser
            every { firebaseAuth.signInAnonymously() } returns Tasks.forResult(authResult)

            // When
            val result = service.signInAnonymously()

            // Then
            assertTrue(result.isSuccess)
            assertEquals(testUserId, result.getOrNull())
        }

        @Test
        fun `signInAnonymously throws AdminRestrictedOperationException on restriction`() =
            runTest {
                // Given
                val firebaseException = mockk<FirebaseAuthException>()
                every { firebaseException.errorCode } returns "ERROR_ADMIN_RESTRICTED_OPERATION"
                every { firebaseAuth.signInAnonymously() } returns Tasks.forException(firebaseException)

                // When
                val result = service.signInAnonymously()

                // Then
                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is AdminRestrictedOperationException)
            }

        @Test
        fun `signInAnonymously propagates other FirebaseAuthException errors`() = runTest {
            // Given
            val firebaseException = mockk<FirebaseAuthException>()
            every { firebaseException.errorCode } returns "ERROR_OTHER"
            every { firebaseAuth.signInAnonymously() } returns Tasks.forException(firebaseException)

            // When
            val result = service.signInAnonymously()

            // Then
            assertTrue(result.isFailure)
            assertEquals(firebaseException, result.exceptionOrNull())
        }

        @Test
        fun `signInAnonymously maps FirebaseNetworkException to AuthNetworkException`() = runTest {
            val firebaseException = mockk<FirebaseNetworkException>(relaxed = true)
            every { firebaseAuth.signInAnonymously() } returns Tasks.forException(firebaseException)

            val result = service.signInAnonymously()

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is AuthNetworkException)
        }
    }

    @Nested
    inner class AuthState {

        @Test
        fun `authState emits when authStateListener triggers`() = runTest {
            val listenerSlot = slot<FirebaseAuth.AuthStateListener>()
            every { firebaseAuth.addAuthStateListener(capture(listenerSlot)) } answers { }
            val emissions = mutableListOf<Boolean>()
            val job = launch {
                service.authState.toList(emissions)
            }
            runCurrent()

            val mockUser = mockk<FirebaseUser>()
            val authWithUser = mockk<FirebaseAuth> { every { currentUser } returns mockUser }
            listenerSlot.captured.onAuthStateChanged(authWithUser)
            runCurrent()

            val authWithoutUser = mockk<FirebaseAuth> { every { currentUser } returns null }
            listenerSlot.captured.onAuthStateChanged(authWithoutUser)
            runCurrent()

            job.cancel()
            assertEquals(listOf(true, false), emissions)
        }

        @Test
        fun `authState emits when idTokenListener triggers`() = runTest {
            val listenerSlot = slot<FirebaseAuth.IdTokenListener>()
            every { firebaseAuth.addIdTokenListener(capture(listenerSlot)) } answers { }
            val emissions = mutableListOf<Boolean>()
            val job = launch {
                service.authState.toList(emissions)
            }
            runCurrent()

            val mockUser = mockk<FirebaseUser>()
            val authWithUser = mockk<FirebaseAuth> { every { currentUser } returns mockUser }
            listenerSlot.captured.onIdTokenChanged(authWithUser)
            runCurrent()

            job.cancel()
            assertEquals(listOf(true), emissions)
        }

        @Test
        fun `linkGoogleAccount triggers authState emission`() = runTest {
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(any()) } returns Tasks.forResult(mockk())

            val emissions = mutableListOf<Boolean>()
            val job = launch {
                service.authState.toList(emissions)
            }
            runCurrent()

            service.linkGoogleAccount("google-token")
            runCurrent()

            job.cancel()
            assertTrue(emissions.isNotEmpty())
            assertTrue(emissions.last())
        }

        @Test
        fun `linkEmailPassword triggers authState emission`() = runTest {
            val firebaseUser = mockk<FirebaseUser>(relaxed = true)
            val credential = mockk<AuthCredential>()
            every { EmailAuthProvider.getCredential("email@test.com", "password123") } returns credential
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.linkWithCredential(credential) } returns Tasks.forResult(mockk())

            val emissions = mutableListOf<Boolean>()
            val job = launch {
                service.authState.toList(emissions)
            }
            runCurrent()

            service.linkEmailPassword("email@test.com", "password123")
            runCurrent()

            job.cancel()
            assertTrue(emissions.isNotEmpty())
            assertTrue(emissions.last())
        }
    }

    @Nested
    inner class SignOut {

        @Test
        fun `signOut calls firebaseAuth signOut and marks explicit sign-out when currentUser is non-null`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseAuth.currentUser } returns firebaseUser

            val result = service.signOut()

            assertTrue(result.isSuccess)
            verify(exactly = 1) { firebaseAuth.signOut() }
            assertTrue(service.isExplicitSignOut())
        }

        @Test
        fun `signOut skips firebaseAuth signOut and does not mark explicit sign-out when currentUser is null`() =
            runTest {
                every { firebaseAuth.currentUser } returns null

                val result = service.signOut()

                assertTrue(result.isSuccess)
                verify(exactly = 0) { firebaseAuth.signOut() }
                assertFalse(service.isExplicitSignOut())
            }

        @Test
        fun `isExplicitSignOut resets to false when authState emits logged in`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseAuth.currentUser } returns firebaseUser
            service.signOut()
            assertTrue(service.isExplicitSignOut())

            val listenerSlot = slot<FirebaseAuth.AuthStateListener>()
            every { firebaseAuth.addAuthStateListener(capture(listenerSlot)) } answers { }
            val emissions = mutableListOf<Boolean>()
            val job = launch {
                service.authState.toList(emissions)
            }
            runCurrent()

            val authWithUser = mockk<FirebaseAuth> { every { currentUser } returns firebaseUser }
            listenerSlot.captured.onAuthStateChanged(authWithUser)
            runCurrent()

            job.cancel()
            assertFalse(service.isExplicitSignOut())
        }

        @Test
        fun `isExplicitSignOut resets to false after signIn succeeds`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            every { firebaseUser.uid } returns testUserId
            every { firebaseAuth.currentUser } returns firebaseUser
            service.signOut()
            assertTrue(service.isExplicitSignOut())

            val authResult = mockk<AuthResult>()
            every { authResult.user } returns firebaseUser
            every {
                firebaseAuth.signInWithEmailAndPassword(testEmail, "password123")
            } returns Tasks.forResult(authResult)

            val result = service.signIn(testEmail, "password123")

            assertTrue(result.isSuccess)
            assertFalse(service.isExplicitSignOut())
        }
    }

    @Nested
    inner class DeleteAccount {

        @Test
        fun `deleteAccount deletes current FirebaseUser and sets explicitSignOut true during and after deletion`() =
            runTest {
                val firebaseUser = mockk<FirebaseUser>()
                every { firebaseAuth.currentUser } returns firebaseUser
                every { firebaseUser.delete() } answers {
                    assertTrue(service.isExplicitSignOut())
                    Tasks.forResult(null)
                }

                val result = service.deleteAccount()

                assertTrue(result.isSuccess)
                assertTrue(service.isExplicitSignOut())
                verify(exactly = 1) { firebaseUser.delete() }
            }

        @Test
        fun `deleteAccount resets explicitSignOut and maps RecentLoginRequiredException on failure`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            val recentLoginException = mockk<FirebaseAuthRecentLoginRequiredException>(relaxed = true)
            every { firebaseAuth.currentUser } returns firebaseUser
            every { firebaseUser.delete() } returns Tasks.forException(recentLoginException)

            val result = service.deleteAccount()

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is RecentLoginRequiredException)
            assertFalse(service.isExplicitSignOut())
        }

        @Test
        fun `deleteAccount returns failure when no active user exists`() = runTest {
            every { firebaseAuth.currentUser } returns null

            val result = service.deleteAccount()

            assertTrue(result.isFailure)
            assertFalse(service.isExplicitSignOut())
        }
    }

    @Nested
    inner class ReauthenticateWithEmailPassword {

        @Test
        fun `reauthenticateWithEmailPassword reauthenticates current user with trimmed lowercase email`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            val credential = mockk<AuthCredential>()
            every { firebaseAuth.currentUser } returns firebaseUser
            every { EmailAuthProvider.getCredential("alice@example.com", "secret123") } returns credential
            every { firebaseUser.reauthenticate(credential) } returns Tasks.forResult(null)

            val result = service.reauthenticateWithEmailPassword("  Alice@Example.COM ", "secret123")

            assertTrue(result.isSuccess)
            verify(exactly = 1) { firebaseUser.reauthenticate(credential) }
        }

        @Test
        fun `reauthenticateWithEmailPassword retries with canonical Gmail address on failure`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            val dottedCredential = mockk<AuthCredential>()
            val canonicalCredential = mockk<AuthCredential>()
            every { firebaseAuth.currentUser } returns firebaseUser
            every { EmailAuthProvider.getCredential("a.lice@gmail.com", "secret123") } returns dottedCredential
            every { EmailAuthProvider.getCredential("alice@gmail.com", "secret123") } returns canonicalCredential
            every {
                firebaseUser.reauthenticate(dottedCredential)
            } returns Tasks.forException(mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true))
            every { firebaseUser.reauthenticate(canonicalCredential) } returns Tasks.forResult(null)

            val result = service.reauthenticateWithEmailPassword("a.lice@gmail.com", "secret123")

            assertTrue(result.isSuccess)
            verify(exactly = 1) { firebaseUser.reauthenticate(dottedCredential) }
            verify(exactly = 1) { firebaseUser.reauthenticate(canonicalCredential) }
        }

        @Test
        fun `reauthenticateWithEmailPassword maps invalid credentials to InvalidCredentialsException`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            val credential = mockk<AuthCredential>()
            val invalidCreds = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true)
            every { firebaseAuth.currentUser } returns firebaseUser
            every { EmailAuthProvider.getCredential("alice@example.com", "wrong") } returns credential
            every { firebaseUser.reauthenticate(credential) } returns Tasks.forException(invalidCreds)

            val result = service.reauthenticateWithEmailPassword("alice@example.com", "wrong")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is InvalidCredentialsException)
        }
    }

    @Nested
    inner class ReauthenticateWithGoogle {

        @Test
        fun `reauthenticateWithGoogle reauthenticates current user with GoogleAuthProvider credential`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            val credential = mockk<AuthCredential>()
            every { firebaseAuth.currentUser } returns firebaseUser
            every { GoogleAuthProvider.getCredential(testIdToken, null) } returns credential
            every { firebaseUser.reauthenticate(credential) } returns Tasks.forResult(null)

            val result = service.reauthenticateWithGoogle(testIdToken)

            assertTrue(result.isSuccess)
            verify(exactly = 1) { firebaseUser.reauthenticate(credential) }
        }

        @Test
        fun `reauthenticateWithGoogle maps ERROR_USER_MISMATCH to UserMismatchException`() = runTest {
            val firebaseUser = mockk<FirebaseUser>()
            val credential = mockk<AuthCredential>()
            val mismatchException = mockk<FirebaseAuthException>(relaxed = true) {
                every { errorCode } returns "ERROR_USER_MISMATCH"
            }
            every { firebaseAuth.currentUser } returns firebaseUser
            every { GoogleAuthProvider.getCredential(testIdToken, null) } returns credential
            every { firebaseUser.reauthenticate(credential) } returns Tasks.forException(mismatchException)

            val result = service.reauthenticateWithGoogle(testIdToken)

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is UserMismatchException)
        }
    }
}

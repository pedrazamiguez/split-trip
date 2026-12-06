package es.pedrazamiguez.splittrip.data.firebase.firestore.datasource.impl

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import es.pedrazamiguez.splittrip.data.firebase.firestore.document.UserDocument
import es.pedrazamiguez.splittrip.data.firebase.firestore.mapper.toTimestampUtc
import es.pedrazamiguez.splittrip.domain.model.User
import java.util.Date
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.tasks.await
import timber.log.Timber

data class PreparedPendingUserWrite(
    val docRef: DocumentReference,
    val payload: Map<String, Any>
)

class FirestorePendingUserBatchWriter(
    private val firestore: FirebaseFirestore,
    private val nowProvider: () -> Timestamp = { Timestamp(Date()) }
) {

    suspend fun preparePayloads(pendingUsers: List<User>): List<PreparedPendingUserWrite> {
        val eligibleUsers = pendingUsers
            .filter { it.isPending && User.isPendingUserId(it.userId) }
            .distinctBy { it.userId }
        if (eligibleUsers.isEmpty()) return emptyList()

        val usersCollection = firestore.collection(UserDocument.COLLECTION_PATH)
        val now = nowProvider()

        return eligibleUsers.map { pendingUser ->
            val docRef = usersCollection.document(pendingUser.userId)
            val existingDoc = fetchExistingSnapshotBestEffort(docRef, pendingUser.userId)
            PreparedPendingUserWrite(
                docRef = docRef,
                payload = buildMergePayload(pendingUser, existingDoc, now)
            )
        }
    }

    fun enqueuePrepared(batch: WriteBatch, writes: List<PreparedPendingUserWrite>) {
        writes.forEach { write ->
            batch.set(write.docRef, write.payload, SetOptions.merge())
        }
    }

    internal fun buildMergePayload(
        pendingUser: User,
        existingDoc: DocumentSnapshot?,
        now: Timestamp
    ): Map<String, Any> {
        val data = mutableMapOf<String, Any>(
            "userId" to pendingUser.userId,
            "isPending" to true,
            "lastUpdatedBy" to pendingUser.userId,
            "lastUpdatedAt" to now
        )

        val normalizedEmail = User.normalizeEmail(pendingUser.email)
        val incomingDisplayName = pendingUser.displayName?.trim()?.takeIf { it.isNotBlank() }

        if (existingDoc != null && existingDoc.exists()) {
            populateExistingDocMergeFields(
                data = data,
                pendingUser = pendingUser,
                existingDoc = existingDoc,
                normalizedEmail = normalizedEmail,
                incomingDisplayName = incomingDisplayName,
                now = now
            )
        } else {
            populateNewDocFields(
                data = data,
                pendingUser = pendingUser,
                normalizedEmail = normalizedEmail,
                incomingDisplayName = incomingDisplayName,
                now = now
            )
        }

        return data
    }

    private fun populateExistingDocMergeFields(
        data: MutableMap<String, Any>,
        pendingUser: User,
        existingDoc: DocumentSnapshot,
        normalizedEmail: String,
        incomingDisplayName: String?,
        now: Timestamp
    ) {
        if (normalizedEmail.isNotBlank() || existingDoc.getString("email").isNullOrBlank()) {
            data["email"] = normalizedEmail
        }
        if (existingDoc.getString("displayName").isNullOrBlank() && incomingDisplayName != null) {
            data["displayName"] = incomingDisplayName
        }
        if (existingDoc.get("createdAt") == null) {
            data["createdAt"] = pendingUser.createdAt.toTimestampUtc() ?: now
        }
        if (existingDoc.getString("createdBy").isNullOrBlank()) {
            data["createdBy"] = pendingUser.userId
        }
        if (existingDoc.getString("tier").isNullOrBlank()) {
            data["tier"] = pendingUser.tier.name
        }
    }

    private fun populateNewDocFields(
        data: MutableMap<String, Any>,
        pendingUser: User,
        normalizedEmail: String,
        incomingDisplayName: String?,
        now: Timestamp
    ) {
        data["email"] = normalizedEmail
        incomingDisplayName?.let { data["displayName"] = it }
        pendingUser.profileImagePath?.takeIf { it.isNotBlank() }?.let { data["profileImagePath"] = it }
        pendingUser.bio?.takeIf { it.isNotBlank() }?.let { data["bio"] = it }
        data["tier"] = pendingUser.tier.name
        data["createdBy"] = pendingUser.userId
        data["createdAt"] = pendingUser.createdAt.toTimestampUtc() ?: now
    }

    private suspend fun fetchExistingSnapshotBestEffort(
        docRef: DocumentReference,
        userId: String
    ): DocumentSnapshot? {
        return try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Could not pre-read pending user $userId before batch merge; proceeding with merge defaults")
            null
        }
    }
}

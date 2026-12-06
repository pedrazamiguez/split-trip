package es.pedrazamiguez.splittrip.data.firebase.firestore.datasource.impl

import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import es.pedrazamiguez.splittrip.data.firebase.firestore.document.UserDocument
import es.pedrazamiguez.splittrip.domain.enums.SubscriptionTier
import es.pedrazamiguez.splittrip.domain.model.User
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class FirestorePendingUserBatchWriterTest {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var usersCollection: CollectionReference
    private lateinit var writer: FirestorePendingUserBatchWriter

    private val fixedTimestamp = Timestamp(Date(1_700_000_000_000L))

    @BeforeEach
    fun setUp() {
        firestore = mockk(relaxed = true)
        usersCollection = mockk(relaxed = true)
        every { firestore.collection(UserDocument.COLLECTION_PATH) } returns usersCollection
        writer = FirestorePendingUserBatchWriter(
            firestore = firestore,
            nowProvider = { fixedTimestamp }
        )
    }

    @Test
    fun `preparePayloads filters out non-pending users and users without pending_ prefix`() = runTest {
        val nonPending = User(
            userId = "pending_123",
            email = "a@example.com",
            isPending = false
        )
        val nonPrefix = User(
            userId = "firebase-uid-123",
            email = "b@example.com",
            isPending = true
        )

        val result = writer.preparePayloads(listOf(nonPending, nonPrefix))

        assertTrue(result.isEmpty())
        verify(exactly = 0) { firestore.collection(UserDocument.COLLECTION_PATH) }
    }

    @Test
    fun `preparePayloads builds full initial merge payload when document does not exist`() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val snapshot = mockk<DocumentSnapshot>(relaxed = true)
        every { usersCollection.document("pending_abc") } returns docRef
        every { docRef.get() } returns Tasks.forResult(snapshot)
        every { snapshot.exists() } returns false

        val createdAt = LocalDateTime.of(2026, 1, 15, 10, 30)
        val pendingUser = User(
            userId = "pending_abc",
            email = "  Alice@Example.COM ",
            displayName = "  Alice  ",
            profileImagePath = "https://cdn.example/avatar.webp",
            bio = "Traveler",
            createdAt = createdAt,
            isPending = true,
            tier = SubscriptionTier.FREE
        )

        val prepared = writer.preparePayloads(listOf(pendingUser))

        assertEquals(1, prepared.size)
        val payload = prepared.single().payload
        assertEquals("pending_abc", payload["userId"])
        assertEquals(true, payload["isPending"])
        assertEquals("alice@example.com", payload["email"])
        assertEquals("Alice", payload["displayName"])
        assertEquals("https://cdn.example/avatar.webp", payload["profileImagePath"])
        assertEquals("Traveler", payload["bio"])
        assertEquals("FREE", payload["tier"])
        assertEquals("pending_abc", payload["createdBy"])
        assertEquals(
            Timestamp(createdAt.toInstant(ZoneOffset.UTC).epochSecond, createdAt.toInstant(ZoneOffset.UTC).nano),
            payload["createdAt"]
        )
        assertEquals("pending_abc", payload["lastUpdatedBy"])
        assertEquals(fixedTimestamp, payload["lastUpdatedAt"])
    }

    @Test
    fun `preparePayloads omits blank or null displayName when creating new pending user`() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val snapshot = mockk<DocumentSnapshot>(relaxed = true)
        every { usersCollection.document("pending_blank") } returns docRef
        every { docRef.get() } returns Tasks.forResult(snapshot)
        every { snapshot.exists() } returns false

        val pendingUser = User(
            userId = "pending_blank",
            email = "blank@example.com",
            displayName = "   ",
            isPending = true
        )

        val prepared = writer.preparePayloads(listOf(pendingUser))

        val payload = prepared.single().payload
        assertFalse(payload.containsKey("displayName"))
        assertEquals(true, payload["isPending"])
        assertEquals(fixedTimestamp, payload["createdAt"])
    }

    @Test
    fun `preparePayloads preserves existing non-blank displayName and createdAt when pending user already exists`() =
        runTest {
            val docRef = mockk<DocumentReference>(relaxed = true)
            val snapshot = mockk<DocumentSnapshot>(relaxed = true)
            val existingTs = Timestamp(Date(1_600_000_000_000L))
            every { usersCollection.document("pending_existing") } returns docRef
            every { docRef.get() } returns Tasks.forResult(snapshot)
            every { snapshot.exists() } returns true
            every { snapshot.getString("email") } returns "bob@example.com"
            every { snapshot.getString("displayName") } returns "Bob"
            every { snapshot.get("createdAt") } returns existingTs
            every { snapshot.getString("createdBy") } returns "pending_existing"
            every { snapshot.getString("tier") } returns "FREE"

            val pendingUser = User(
                userId = "pending_existing",
                email = "bob@example.com",
                displayName = "Robert",
                createdAt = LocalDateTime.of(2026, 5, 1, 12, 0),
                isPending = true
            )

            val prepared = writer.preparePayloads(listOf(pendingUser))

            val payload = prepared.single().payload
            assertEquals("pending_existing", payload["userId"])
            assertEquals(true, payload["isPending"])
            assertEquals(fixedTimestamp, payload["lastUpdatedAt"])
            assertFalse(payload.containsKey("displayName"))
            assertFalse(payload.containsKey("createdAt"))
            assertFalse(payload.containsKey("createdBy"))
            assertFalse(payload.containsKey("tier"))
        }

    @Test
    fun `preparePayloads backfills blank displayName and null createdAt on existing doc`() =
        runTest {
            val docRef = mockk<DocumentReference>(relaxed = true)
            val snapshot = mockk<DocumentSnapshot>(relaxed = true)
            every { usersCollection.document("pending_backfill") } returns docRef
            every { docRef.get() } returns Tasks.forResult(snapshot)
            every { snapshot.exists() } returns true
            every { snapshot.getString("email") } returns ""
            every { snapshot.getString("displayName") } returns ""
            every { snapshot.get("createdAt") } returns null
            every { snapshot.getString("createdBy") } returns ""
            every { snapshot.getString("tier") } returns null

            val createdAt = LocalDateTime.of(2026, 2, 10, 9, 0)
            val pendingUser = User(
                userId = "pending_backfill",
                email = "backfill@example.com",
                displayName = "Backfill Name",
                createdAt = createdAt,
                isPending = true
            )

            val prepared = writer.preparePayloads(listOf(pendingUser))

            val payload = prepared.single().payload
            assertEquals("Backfill Name", payload["displayName"])
            assertEquals(
                Timestamp(createdAt.toInstant(ZoneOffset.UTC).epochSecond, createdAt.toInstant(ZoneOffset.UTC).nano),
                payload["createdAt"]
            )
            assertEquals("pending_backfill", payload["createdBy"])
            assertEquals("FREE", payload["tier"])
            assertEquals("backfill@example.com", payload["email"])
        }

    @Test
    fun `preparePayloads falls back cleanly when pre-read throws offline exception`() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        every { usersCollection.document("pending_offline") } returns docRef
        every { docRef.get() } returns Tasks.forException(RuntimeException("UNAVAILABLE"))

        val pendingUser = User(
            userId = "pending_offline",
            email = "offline@example.com",
            displayName = "",
            isPending = true
        )

        val prepared = writer.preparePayloads(listOf(pendingUser))

        assertEquals(1, prepared.size)
        val payload = prepared.single().payload
        assertEquals(true, payload["isPending"])
        assertEquals("offline@example.com", payload["email"])
        assertEquals(fixedTimestamp, payload["createdAt"])
        assertFalse(payload.containsKey("displayName"))
    }

    @Test
    fun `enqueuePrepared calls batch set with SetOptions merge for every prepared write`() {
        val batch = mockk<WriteBatch>(relaxed = true)
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payload = mapOf<String, Any>("userId" to "pending_abc", "isPending" to true)
        every { batch.set(any(), any(), any()) } returns batch

        writer.enqueuePrepared(batch, listOf(PreparedPendingUserWrite(docRef, payload)))

        verify(exactly = 1) { batch.set(docRef, payload, SetOptions.merge()) }
    }
}

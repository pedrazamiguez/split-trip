package es.pedrazamiguez.splittrip.data.firebase.firestore.document

import com.google.firebase.firestore.PropertyName
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Verifies that [UserDocument] `@PropertyName` annotation is correctly
 * placed on the getter and setter for `isPending`, ensuring Firestore's
 * `CustomClassMapper` maps the `isPending` field without data loss.
 */
class UserDocumentTest {

    private val clazz = UserDocument::class.java

    @Nested
    inner class GetterAnnotation {

        @Test
        fun `getter has PropertyName annotation mapping isPending to isPending`() {
            val getter = clazz.methods.firstOrNull { method ->
                method.parameterCount == 0 &&
                    method.getAnnotation(PropertyName::class.java)?.value == "isPending"
            }
            assertNotNull(
                getter,
                "Missing @PropertyName(\"isPending\") on getter for 'isPending'"
            )
        }
    }

    @Nested
    inner class SetterAnnotation {

        @Test
        fun `setter has PropertyName annotation mapping isPending to isPending`() {
            val setter = clazz.methods.firstOrNull { method ->
                method.parameterCount == 1 &&
                    method.getAnnotation(PropertyName::class.java)?.value == "isPending"
            }
            assertNotNull(
                setter,
                "Missing @PropertyName(\"isPending\") on setter for 'isPending'"
            )
        }
    }

    @Nested
    inner class RoundTrip {

        @Test
        fun `isPending defaults to false`() {
            val doc = UserDocument()
            assertFalse(doc.isPending)
        }

        @Test
        fun `isPending survives round-trip through setter`() {
            val doc = UserDocument()
            doc.isPending = true
            assertTrue(doc.isPending)
        }
    }
}

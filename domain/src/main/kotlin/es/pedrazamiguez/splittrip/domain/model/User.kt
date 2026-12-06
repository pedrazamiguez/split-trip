package es.pedrazamiguez.splittrip.domain.model

import es.pedrazamiguez.splittrip.domain.enums.SubscriptionTier
import es.pedrazamiguez.splittrip.domain.enums.SyncStatus
import java.security.MessageDigest
import java.time.LocalDateTime

data class User(
    val userId: String,
    val email: String,
    val displayName: String? = null,
    val profileImagePath: String? = null,
    val bio: String? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val createdAt: LocalDateTime? = null,
    val isPending: Boolean = false,
    val timezone: String? = null,
    val preferredReminderTime: String? = null,
    val tier: SubscriptionTier = SubscriptionTier.FREE,
    val isDeleted: Boolean = false
) {
    val isPro: Boolean get() = tier == SubscriptionTier.PRO

    val isPendingUser: Boolean
        get() = isPending || isPendingUserId(userId)

    companion object {
        const val PENDING_USER_ID_PREFIX = "pending_"

        fun isPendingUserId(userId: String): Boolean = userId.startsWith(PENDING_USER_ID_PREFIX)

        fun normalizeEmail(email: String): String = email.trim().lowercase()

        fun canonicalizeEmail(email: String): String {
            val cleanEmail = email.trim().lowercase()
            val parts = cleanEmail.split("@")
            if (parts.size != 2) return cleanEmail
            val localPart = parts[0]
            val domain = parts[1]

            if (domain == "gmail.com" || domain == "googlemail.com") {
                val baseLocal = localPart.substringBefore("+").replace(".", "")
                return "$baseLocal@gmail.com"
            }
            return cleanEmail
        }

        fun areEmailsEquivalent(first: String, second: String): Boolean {
            return canonicalizeEmail(first) == canonicalizeEmail(second)
        }

        fun hashEmail(email: String): String {
            val normalized = normalizeEmail(email)
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(normalized.toByteArray(Charsets.UTF_8))
            return hash.joinToString("") { "%02x".format(it) }
        }

        fun generatePendingUserId(email: String): String = "$PENDING_USER_ID_PREFIX${hashEmail(email)}"

        fun generateCandidatePendingUserIds(email: String): List<String> {
            val exactPendingUserId = generatePendingUserId(email)
            val canonicalPendingUserId = generatePendingUserId(canonicalizeEmail(email))
            return if (canonicalPendingUserId != exactPendingUserId) {
                listOf(exactPendingUserId, canonicalPendingUserId)
            } else {
                listOf(exactPendingUserId)
            }
        }

        fun isEmailInAllowlist(email: String?, allowlistHashes: Set<String>): Boolean {
            if (email.isNullOrBlank() || allowlistHashes.isEmpty()) return false
            return hashEmail(email) in allowlistHashes
        }
    }
}

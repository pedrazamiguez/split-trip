package es.pedrazamiguez.splittrip.core.designsystem.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Locale

object GoogleCredentialCancellationClassifier {

    private const val MAX_CAUSE_DEPTH = 8

    private val NON_USER_ABORT_TOKENS: List<String> = listOf(
        "reauth",
        "failed",
        "blocked",
        "too many",
        "error",
        "unable",
        "cannot",
        "denied",
        "restricted",
        "disabled",
        "invalid",
        "expired",
        "timeout",
        "timed out",
        "network",
        "connection",
        "unavailable",
        "not found",
        "missing"
    )

    private val USER_CANCELLATION_PATTERNS: List<Regex> = listOf(
        Regex("""\buser\s+cancell?ed\b"""),
        Regex("""\bcancell?ed\s+by\s+(?:the\s+)?user\b"""),
        Regex("""\bthe\s+user\s+(?:has\s+)?cancell?ed\b"""),
        Regex("""\buser_cancell?ed\b"""),
        Regex("""\buser\s+dismissed\b"""),
        Regex("""\bdismissed\s+by\s+(?:the\s+)?user\b"""),
        Regex("""\bselector\s+cancell?ed\b""")
    )

    private val BARE_STATUS_16_PREFIX_REGEX = Regex("""^(?:\[16]|16\s*:)\s*""")
    private val BARE_CANCELED_TOKEN_REGEX = Regex("""^cancell?ed\.?$""")

    fun isUserInitiatedCancellation(exception: GetCredentialCancellationException): Boolean {
        val messages = collectMessages(exception)
        if (messages.any(::containsNonUserAbortToken)) {
            return false
        }
        if (messages.isEmpty()) {
            return true
        }
        return messages.any(::isBareOrUserCancellation)
    }

    private fun collectMessages(throwable: Throwable): List<String> {
        val visited = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
        val messages = mutableListOf<String>()
        var current: Throwable? = throwable
        var depth = 0

        while (current != null && depth < MAX_CAUSE_DEPTH && visited.add(current)) {
            if (current is GetCredentialException) {
                current.errorMessage?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(messages::add)
            }
            current.message?.trim()?.takeIf { it.isNotEmpty() }?.let(messages::add)
            current = current.cause
            depth++
        }

        return messages.distinct()
    }

    private fun containsNonUserAbortToken(message: String): Boolean {
        val normalized = message.lowercase(Locale.ROOT)
        return NON_USER_ABORT_TOKENS.any { token -> normalized.contains(token) }
    }

    private fun isBareOrUserCancellation(rawMessage: String): Boolean {
        val normalized = rawMessage.trim().lowercase(Locale.ROOT)
        if (USER_CANCELLATION_PATTERNS.any { it.containsMatchIn(normalized) }) {
            return true
        }
        if (!BARE_STATUS_16_PREFIX_REGEX.containsMatchIn(normalized)) {
            return false
        }
        val remainder = normalized.replaceFirst(BARE_STATUS_16_PREFIX_REGEX, "").trim()
        return remainder.isEmpty() ||
            BARE_CANCELED_TOKEN_REGEX.matches(remainder) ||
            USER_CANCELLATION_PATTERNS.any { it.containsMatchIn(remainder) }
    }
}

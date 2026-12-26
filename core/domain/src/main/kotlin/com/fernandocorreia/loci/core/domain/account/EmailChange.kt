package com.fernandocorreia.loci.core.domain.account

import java.util.Locale

/** Moving the account to another address. iOS: `AuthEdges`. */
public object EmailChange {
    public enum class Problem {
        NoPassword,
        NotAnAddress,
    }

    /** Null when it can be sent. */
    public fun problem(password: String, newEmail: String): Problem? =
        when {
            password.isEmpty() -> Problem.NoPassword
            !isEmail(normalise(newEmail)) -> Problem.NotAnAddress
            else -> null
        }

    public fun normalise(email: String): String = email.trim().lowercase(Locale.ROOT)

    /** Something@something.tld; the server does the real check. */
    private fun isEmail(value: String): Boolean {
        val parts = value.split("@")
        val domain = parts.last()
        return parts.size == 2 &&
            parts.first().isNotEmpty() &&
            '.' in domain &&
            !domain.startsWith(".") &&
            !domain.endsWith(".")
    }
}

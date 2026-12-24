package com.fernandocorreia.loci.core.domain

/** What is wrong with a new password typed twice. The rules are the web's. */
public enum class NewPasswordProblem {
    Missing,
    TooShort,
    Different;

    public companion object {
        private const val SHORTEST = 8

        /** Null when the password will do. */
        public fun of(password: String, confirm: String): NewPasswordProblem? =
            when {
                password.isEmpty() -> Missing
                password.length < SHORTEST -> TooShort
                password != confirm -> Different
                else -> null
            }
    }
}

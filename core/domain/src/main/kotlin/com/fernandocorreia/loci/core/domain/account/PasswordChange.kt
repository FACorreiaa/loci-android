package com.fernandocorreia.loci.core.domain.account

import com.fernandocorreia.loci.core.domain.NewPasswordProblem

/** The rules of the web's form. Which letters a password needs, the server says. */
public object PasswordChange {
    public enum class Problem {
        NoCurrent,
        TooShort,
        Same,
        Different,
    }

    /** Null when it can be sent. */
    public fun problem(current: String, password: String, repeated: String): Problem? {
        val new = NewPasswordProblem.of(password, repeated)
        return when {
            current.isEmpty() -> Problem.NoCurrent
            new == NewPasswordProblem.Missing || new == NewPasswordProblem.TooShort -> Problem.TooShort
            password == current -> Problem.Same
            new == NewPasswordProblem.Different -> Problem.Different
            else -> null
        }
    }
}

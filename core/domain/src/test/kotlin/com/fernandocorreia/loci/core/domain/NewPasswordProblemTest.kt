package com.fernandocorreia.loci.core.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** iOS: `AuthEdgesTests.newPasswordRulesMatchWeb`. */
class NewPasswordProblemTest {
    @Test
    fun rulesMatchWeb() {
        assertEquals(NewPasswordProblem.Missing, NewPasswordProblem.of("", ""))
        assertEquals(NewPasswordProblem.TooShort, NewPasswordProblem.of("short", "short"))
        assertEquals(NewPasswordProblem.Different, NewPasswordProblem.of("longenough", "different"))
        assertNull(NewPasswordProblem.of("longenough", "longenough"))
    }
}

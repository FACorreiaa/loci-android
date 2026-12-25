package com.fernandocorreia.loci.core.domain.account

import com.fernandocorreia.loci.core.domain.account.PasswordChange.Problem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PasswordChangeTest {
    @Test
    fun rulesMatchWeb() {
        assertEquals(Problem.NoCurrent, PasswordChange.problem("", "longenough", "longenough"))
        assertEquals(Problem.TooShort, PasswordChange.problem("old-one-1", "", ""))
        assertEquals(Problem.TooShort, PasswordChange.problem("old-one-1", "short", "short"))
        assertEquals(Problem.Same, PasswordChange.problem("old-one-1", "old-one-1", "old-one-1"))
        assertEquals(Problem.Different, PasswordChange.problem("old-one-1", "longenough", "different"))
        assertNull(PasswordChange.problem("old-one-1", "longenough", "longenough"))
    }
}

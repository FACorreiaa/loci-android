package com.fernandocorreia.loci.core.domain.account

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EmailChangeTest {
    /** iOS: `AuthEdgesTests.emailChangeRulesAndRequest`. */
    @Test
    fun emailChangeRules() {
        assertEquals(EmailChange.Problem.NoPassword, EmailChange.problem("", "a@b.co"))
        assertEquals(EmailChange.Problem.NotAnAddress, EmailChange.problem("secret12", "nope"))
        assertNull(EmailChange.problem("secret12", " New@Example.com "))
        assertEquals("new@example.com", EmailChange.normalise(" New@Example.com "))
    }

    @Test
    fun onlyAddressesWithADomain() {
        listOf("@b.co", "a@b", "a@.co", "a@b.", "a@b@c.co", "a").forEach {
            assertEquals(EmailChange.Problem.NotAnAddress, EmailChange.problem("secret12", it), it)
        }
    }
}

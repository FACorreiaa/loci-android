package com.fernandocorreia.loci.core.domain.account

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** iOS: `SettingsPayloadTests`, its profile case. */
class ProfileEditsTest {
    private val stored = mapOf(ProfileField.DisplayName to "Ana", ProfileField.City to "Lisbon")

    @Test
    fun omitsUnchangedAndEmptyFields() {
        val typed =
            mapOf(
                ProfileField.DisplayName to "Ana",
                ProfileField.City to "  Porto ",
                ProfileField.Phone to "",
                ProfileField.Username to "   ",
            )
        assertEquals(mapOf(ProfileField.City to "Porto"), ProfileEdits.changes(stored, typed))
        assertEquals(emptyMap<ProfileField, String>(), ProfileEdits.changes(stored, mapOf(ProfileField.City to "")))
    }

    @Test
    fun aPhoneNumberIsSentWithoutItsSeparators() {
        val typed = mapOf(ProfileField.Phone to "+351 (912) 345-678")
        assertEquals("+351912345678", ProfileEdits.changes(stored, typed)[ProfileField.Phone])
        val same = stored + (ProfileField.Phone to "+351912345678")
        assertEquals(emptyMap<ProfileField, String>(), ProfileEdits.changes(same, typed))
    }

    @Test
    fun namesTheFieldTheServerWouldRefuse() {
        assertEquals(ProfileField.Username, ProfileEdits.problem(mapOf(ProfileField.Username to "ana maria")))
        assertEquals(ProfileField.Phone, ProfileEdits.problem(mapOf(ProfileField.Phone to "0912345678")))
        assertEquals(ProfileField.Phone, ProfileEdits.problem(mapOf(ProfileField.Phone to "call me")))
        val fine = mapOf(ProfileField.Username to "ana-maria_1", ProfileField.Phone to "+351912345678")
        assertNull(ProfileEdits.problem(fine + (ProfileField.City to "São Paulo")))
    }
}

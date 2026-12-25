package com.fernandocorreia.loci.core.domain.account

/** A field of the account's profile that the person can change. The server refuses more than [maxLength] letters. */
public enum class ProfileField(public val maxLength: Int) {
    DisplayName(maxLength = 150),
    FirstName(maxLength = 100),
    LastName(maxLength = 100),
    Username(maxLength = 100),
    Phone(maxLength = 50),
    City(maxLength = 200),
    Country(maxLength = 100),
    AboutYou(maxLength = 1000),
}

public object ProfileEdits {
    private val SEPARATORS = Regex("[\\s().\\-]")
    private val PHONE = Regex("^\\+?[1-9]\\d{1,14}$")
    private val USERNAME = Regex("^[a-zA-Z0-9_-]+$")

    /**
     * What to send: only fields that changed and are not empty. Each is optional with a minimum length of 1, so an
     * empty one would be refused, and a field cannot be cleared.
     */
    public fun changes(
        stored: Map<ProfileField, String>,
        typed: Map<ProfileField, String>,
    ): Map<ProfileField, String> =
        typed
            .mapValues { (field, value) -> clean(field, value) }
            .filter { (field, value) -> value.isNotEmpty() && value != stored[field] }

    /** The first of the [changes] the server would refuse: it answers those two in words for programmers. */
    public fun problem(changes: Map<ProfileField, String>): ProfileField? =
        changes.entries
            .firstOrNull { (field, value) ->
                when (field) {
                    ProfileField.Phone -> !PHONE.matches(value)
                    ProfileField.Username -> !USERNAME.matches(value)
                    else -> false
                }
            }
            ?.key

    private fun clean(field: ProfileField, value: String): String =
        if (field == ProfileField.Phone) value.replace(SEPARATORS, "") else value.trim()
}

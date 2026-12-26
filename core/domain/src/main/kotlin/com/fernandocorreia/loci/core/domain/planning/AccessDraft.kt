package com.fernandocorreia.loci.core.domain.planning

/** What a save does to the stored needs. */
public sealed interface AccessChange {
    /** They are not mentioned, so the server leaves them as they are. */
    public data object None : AccessChange

    /** [withConsent] when it was given in this form; without it the stored consent stands. */
    public data class Save(val needs: AccessNeeds, val withConsent: Boolean) : AccessChange

    /** The needs and the consent. */
    public data object Delete : AccessChange
}

/** The needs in the form of a travel profile, locked until the person agrees that they are stored. */
public data class AccessDraft(
    val needs: AccessNeeds = AccessNeeds(),
    /** What the server has, with consent. Null when it has none. */
    val stored: AccessNeeds? = null,
    val hasConsent: Boolean = false,
    val isDeleted: Boolean = false,
) {
    /** After a delete they lock again until the person agrees anew. */
    public val canEdit: Boolean
        get() = hasConsent || (stored != null && !isDeleted)

    /** Forgotten in the form now, and on the server when it is saved. */
    public fun delete(): AccessDraft = AccessDraft(stored = stored, isDeleted = stored != null)

    /** The server lets a delete win over needs, so it never gets both. */
    public val change: AccessChange
        get() =
            when {
                hasConsent && needs.isActive -> AccessChange.Save(needs.cleaned, withConsent = true)
                stored == null -> AccessChange.None
                isDeleted || !needs.isActive -> AccessChange.Delete
                needs == stored -> AccessChange.None
                else -> AccessChange.Save(needs.cleaned, withConsent = false)
            }

    public companion object {
        public fun of(stored: AccessNeeds?): AccessDraft = AccessDraft(stored ?: AccessNeeds(), stored)
    }
}

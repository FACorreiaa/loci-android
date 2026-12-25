package com.fernandocorreia.loci.core.domain.link

/** Any link the app opens. */
public sealed interface OpenedLink {
    /** A search session. */
    public data class Results(val link: SessionLink) : OpenedLink

    public data class Page(val link: AppLink) : OpenedLink

    public companion object {
        /** A result link is tried first, so it keeps its meaning. Null for a link that is not ours. */
        public fun parse(link: String): OpenedLink? =
            SessionLink.parse(link)?.let(::Results) ?: AppLink.parse(link)?.let(::Page)
    }
}

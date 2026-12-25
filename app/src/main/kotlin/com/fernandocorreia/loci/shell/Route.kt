package com.fernandocorreia.loci.shell

import androidx.navigation3.runtime.NavKey
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.core.domain.link.SessionLink
import kotlinx.serialization.Serializable

/**
 * A screen on a tab's back stack. A page from a link carries the number of its [Page.opening], so the same link opened
 * again is a new page with a state of its own.
 */
@Serializable
internal sealed interface Route : NavKey {
    /** What its state is kept under. Never `toString()`: the email links leave their token out of it. */
    val contentKey: String

    /** A tab's first page. */
    @Serializable
    data class Root(val tab: AppTab) : Route {
        override val contentKey: String
            get() = "root-${tab.name}"
    }

    @Serializable
    data class Page(val link: AppLink, val opening: Int) : Route {
        override val contentKey: String
            get() = "page-$opening"
    }

    @Serializable
    data class Results(val link: SessionLink, val opening: Int) : Route {
        override val contentKey: String
            get() = "results-$opening"
    }
}

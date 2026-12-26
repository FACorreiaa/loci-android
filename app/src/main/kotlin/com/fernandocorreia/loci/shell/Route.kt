package com.fernandocorreia.loci.shell

import androidx.navigation3.runtime.NavKey
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.core.domain.link.SessionLink
import com.fernandocorreia.loci.feature.settings.SecurityForm
import com.fernandocorreia.loci.feature.settings.SettingsPage
import com.fernandocorreia.loci.feature.settings.YouSection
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

    /** A page of the "You" hub. */
    @Serializable
    data class Section(val section: YouSection) : Route {
        override val contentKey: String
            get() = "you-${section.name}"
    }

    /** The list of settings pages. */
    @Serializable
    data object Settings : Route {
        override val contentKey: String
            get() = "settings"
    }

    @Serializable
    data class Setting(val page: SettingsPage) : Route {
        override val contentKey: String
            get() = "settings-${page.name}"
    }

    /** A form of Settings › Security. */
    @Serializable
    data class Security(val form: SecurityForm) : Route {
        override val contentKey: String
            get() = "security-${form.name}"
    }

    /** The form of a travel profile; with [id] null, of a new one. */
    @Serializable
    data class TravelProfile(val id: String?) : Route {
        override val contentKey: String
            get() = "travel-profile-${id.orEmpty()}"
    }
}

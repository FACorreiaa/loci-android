package com.fernandocorreia.loci.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The selected tab, and each tab's own back stack. */
@Stable
internal class ShellState private constructor(saved: Snapshot) {
    constructor() : this(Snapshot())

    private var current by mutableStateOf(saved)

    val selected: AppTab
        get() = current.selected

    fun stack(tab: AppTab): List<Route> = listOf(Route.Root(tab)) + current.pages[tab].orEmpty()

    /** A tap on the tab bar: the selected tab goes back to its first page. */
    fun select(tab: AppTab) {
        current = if (tab == selected) current.with(tab, emptyList()) else current.copy(selected = tab)
    }

    /** Selects the tab that owns [link] and shows its page over the tab's first one, in place of what was there. */
    fun open(link: OpenedLink) {
        val opening = current.openings + 1
        val opened = current.copy(openings = opening)
        current =
            when (link) {
                is OpenedLink.Results ->
                    opened
                        .with(AppTab.Assistant, listOf(Route.Results(link.link, opening)))
                        .copy(selected = AppTab.Assistant)
                is OpenedLink.Page -> {
                    // Discover fills in its composer for a plan, and pushes nothing.
                    val pages = if (link.link is AppLink.Plan) emptyList() else listOf(Route.Page(link.link, opening))
                    opened.with(link.link.tab, pages).copy(selected = link.link.tab)
                }
            }
    }

    /** Opens [to] over [from]. A second tap, while [from] is already leaving, does nothing. */
    fun push(from: Route, to: Route) {
        if (stack(selected).last() == from) current = current.with(selected, current.pages[selected].orEmpty() + to)
    }

    /** Back, from a button or an answer of [route]. Nothing happens once the person has left it. */
    fun close(route: Route) {
        if (stack(selected).last() == route) back()
    }

    /** One page back, then to Discover. From there the system leaves the app. */
    fun back() {
        val pages = current.pages[selected].orEmpty()
        current =
            if (pages.isEmpty()) current.copy(selected = AppTab.Discover) else current.with(selected, pages.dropLast(1))
    }

    @Serializable
    private data class Snapshot(
        val selected: AppTab = AppTab.Discover,
        val pages: Map<AppTab, List<Route>> = emptyMap(),
        val openings: Int = 0,
    ) {
        fun with(tab: AppTab, routes: List<Route>) = copy(pages = pages + (tab to routes))

        /** The system writes the state to disk, and an email link holds a secret. */
        fun withoutSecrets() =
            copy(pages = pages.mapValues { (_, routes) -> routes.filterNot { it is Route.Page && it.link.isAuthEdge } })
    }

    companion object {
        /** What another version of the app wrote may not read: then every tab starts on its first page. */
        val Saver: Saver<ShellState, String> =
            Saver(
                save = { Json.encodeToString(it.current.withoutSecrets()) },
                restore = {
                    try {
                        ShellState(Json.decodeFromString<Snapshot>(it))
                    } catch (expected: SerializationException) {
                        null
                    }
                },
            )
    }
}

/**
 * A rotation keeps the state itself, with the page of an email link and what was typed there. Only after the system
 * closed the app does it come from what was written down.
 */
@Composable
internal fun rememberShellState(alive: LiveShellState = viewModel { LiveShellState() }): ShellState {
    val saver =
        Saver<ShellState, String>(
            save = { with(ShellState.Saver) { save(it) } },
            restore = { alive.state ?: ShellState.Saver.restore(it) },
        )
    val state = rememberSaveable(saver = saver) { alive.state ?: ShellState() }
    SideEffect { alive.state = state }
    return state
}

/** Holds the state through a rotation, in the view model store of the signed-in account. */
internal class LiveShellState : ViewModel() {
    var state: ShellState? = null
}

package com.fernandocorreia.loci.shell

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.fernandocorreia.loci.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.link.AppTab

/** From here the tabs stand beside the page instead of under it. */
private val WIDE = 600.dp

/** Five names just fit across a phone. Any larger and they are cut to "Assi…", which is harder to read than small. */
private const val MAX_LABEL_SCALE = 1f

/** The five tabs and the page the selected one shows. [page] draws a [Route]. */
@Composable
internal fun Shell(state: ShellState, modifier: Modifier = Modifier, page: @Composable (Route) -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Turning a phone changes this, so both layouts call Pages from one place: from two, every page would lose its
        // state each time.
        val isWide = maxWidth >= WIDE
        // The keyboard covers the tabs too, so a page moves up only by what is left of it.
        var barHeight by remember { mutableIntStateOf(0) }
        val used =
            if (isWide) WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
            else WindowInsets.navigationBars.union(WindowInsets(bottom = barHeight))
        Row {
            if (isWide) TabRail(state.selected, state::select)
            Column(Modifier.weight(1f)) {
                Pages(state, Modifier.weight(1f).consumeWindowInsets(used), page)
                if (!isWide) TabBar(state.selected, state::select, Modifier.onSizeChanged { barHeight = it.height })
            }
        }
    }
}

/**
 * Every tab's entries stay remembered, so a tab that is not shown keeps its state, and a page that leaves its stack
 * loses it wherever the person is. Discover lies under every other tab: Back goes there before it leaves the app.
 */
@Composable
private fun Pages(state: ShellState, modifier: Modifier = Modifier, page: @Composable (Route) -> Unit) {
    val entries =
        AppTab.entries.associateWith { tab ->
            key(tab) {
                rememberDecoratedNavEntries(
                    backStack = state.stack(tab),
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                    entryProvider = { route -> NavEntry(route, contentKey = route.contentKey) { page(it) } },
                )
            }
        }
    val shown = listOf(AppTab.Discover, state.selected).distinct().flatMap(entries::getValue)
    NavDisplay(entries = shown, modifier = modifier, onBack = state::back)
}

@Composable
private fun TabBar(selected: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(modifier, containerColor = LociTheme.colors.card) {
        AppTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { TabIcon(tab, tab == selected) },
                label = { TabLabel(tab) },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = LociTheme.colors.primary,
                        selectedTextColor = LociTheme.colors.primary,
                        indicatorColor = LociTheme.colors.muted,
                        unselectedIconColor = LociTheme.colors.mutedForeground,
                        unselectedTextColor = LociTheme.colors.mutedForeground,
                    ),
            )
        }
    }
}

@Composable
private fun TabRail(selected: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationRail(containerColor = LociTheme.colors.card) {
        // A phone on its side is too short for five: they scroll, or the last would cover the one before.
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.xs),
        ) {
            AppTab.entries.forEach { tab ->
                NavigationRailItem(
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    icon = { TabIcon(tab, tab == selected) },
                    label = { TabLabel(tab) },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = LociTheme.colors.primary,
                            selectedTextColor = LociTheme.colors.primary,
                            indicatorColor = LociTheme.colors.muted,
                            unselectedIconColor = LociTheme.colors.mutedForeground,
                            unselectedTextColor = LociTheme.colors.mutedForeground,
                        ),
                )
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, isSelected: Boolean) {
    Icon(painterResource(if (isSelected) tab.selectedIcon else tab.icon), contentDescription = null)
}

@Composable
private fun TabLabel(tab: AppTab) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_SCALE))
    CompositionLocalProvider(LocalDensity provides capped) {
        Text(stringResource(tab.title), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@get:StringRes
internal val AppTab.title: Int
    get() =
        when (this) {
            AppTab.Discover -> R.string.tab_discover
            AppTab.Calendar -> R.string.tab_calendar
            AppTab.Assistant -> R.string.tab_assistant
            AppTab.Saved -> R.string.tab_saved
            AppTab.Profile -> R.string.tab_profile
        }

@get:DrawableRes
private val AppTab.icon: Int
    get() =
        when (this) {
            AppTab.Discover -> R.drawable.ic_search
            AppTab.Calendar -> R.drawable.ic_calendar_month
            AppTab.Assistant -> R.drawable.ic_forum
            AppTab.Saved -> R.drawable.ic_bookmark
            AppTab.Profile -> R.drawable.ic_person
        }

@get:DrawableRes
private val AppTab.selectedIcon: Int
    get() =
        when (this) {
            AppTab.Discover -> R.drawable.ic_search
            AppTab.Calendar -> R.drawable.ic_calendar_month_filled
            AppTab.Assistant -> R.drawable.ic_forum_filled
            AppTab.Saved -> R.drawable.ic_bookmark_filled
            AppTab.Profile -> R.drawable.ic_person_filled
        }

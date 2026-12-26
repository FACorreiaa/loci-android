package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.Mascot
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.account.Entitlements
import com.fernandocorreia.proto.loci.gamification.FieldProfile
import com.fernandocorreia.proto.loci.gamification.FieldRank
import java.text.NumberFormat

/** Profile: who is signed in, the pages without a tab, Settings, and the way out. */
@Composable
public fun HubScreen(
    username: String,
    version: String,
    onOpen: (YouSection) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HubRoute(username, version, onOpen, onOpenSettings, onSignOut, modifier)
}

@Composable
private fun HubRoute(
    username: String,
    version: String,
    onOpen: (YouSection) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HubViewModel = hiltViewModel(),
) {
    val plan by viewModel.plan.collectAsStateWithLifecycle()
    val rank by viewModel.rank.collectAsStateWithLifecycle()
    var showsInvite by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel) { viewModel.refresh() }
    HubContent(
        username,
        version,
        plan,
        rank,
        onOpen,
        onInvite = { showsInvite = true },
        onOpenSettings = onOpenSettings,
        onSignOut = onSignOut,
        modifier = modifier,
    )
    if (showsInvite) InviteSheet(onDismiss = { showsInvite = false })
}

@Composable
internal fun HubContent(
    username: String,
    version: String,
    plan: Entitlements?,
    rank: FieldProfile?,
    onOpen: (YouSection) -> Unit,
    onInvite: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LociPage(stringResource(R.string.profile), modifier) { padding ->
        PageColumn(padding) {
            Header(username, rank)
            LociGroup(title = stringResource(R.string.you)) {
                if (plan != null) LociRow(stringResource(R.string.plan), subtitle = plan.text())
                YouSection.entries.forEach { section ->
                    LociRow(stringResource(section.title), icon = section.icon, onClick = { onOpen(section) })
                }
                LociRow(stringResource(R.string.invite), icon = R.drawable.ic_share, onClick = onInvite)
            }
            LociGroup {
                LociRow(stringResource(R.string.settings), icon = R.drawable.ic_settings, onClick = onOpenSettings)
            }
            About(version)
            SignOut(onSignOut)
        }
    }
}

@Composable
private fun Header(username: String, rank: FieldProfile?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(LociTheme.colors.secondary),
            contentAlignment = Alignment.Center,
        ) {
            Mascot(width = 48.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.xs)) {
            Text(username, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            RankLine(rank)
        }
    }
}

@Composable
private fun RankLine(rank: FieldProfile?) {
    val style = MaterialTheme.typography.bodyMedium
    val color = LociTheme.colors.primary
    if (rank == null) {
        Text(stringResource(R.string.rank_none), style = style, color = color)
        return
    }
    val score = NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(rank.lifetimeScore)
    val weeks = rank.weekStreak.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.rank_and_score, stringResource(rank.overallRank.title), score),
            style = style,
            color = color,
        )
        if (weeks > 0) {
            val spoken = stringResource(R.string.streak_spoken, weeks)
            Row(
                Modifier.clearAndSetSemantics { contentDescription = spoken },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_local_fire_department), null, Modifier.size(18.dp), tint = color)
                Text(stringResource(R.string.streak, weeks), style = style, color = color)
            }
        }
    }
}

@Composable
private fun About(version: String) {
    val browser = LocalUriHandler.current
    val links = TextLinkStyles(SpanStyle(LociTheme.colors.primary, textDecoration = TextDecoration.Underline))
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.sm)) {
        LociGroup(title = stringResource(R.string.about)) {
            LociRow(stringResource(R.string.version)) {
                Text(version, style = MaterialTheme.typography.bodyMedium, color = LociTheme.colors.mutedForeground)
            }
            listOf(R.string.web to R.string.web_url, R.string.discord to R.string.discord_url).forEach { (title, url) ->
                val address = stringResource(url)
                LociRow(
                    stringResource(title),
                    onClick = {
                        try {
                            browser.openUri(address)
                        } catch (expected: IllegalArgumentException) {
                            // A phone without a browser: there is nowhere to go.
                        }
                    },
                ) {
                    Icon(
                        painterResource(R.drawable.ic_open_in_new),
                        null,
                        Modifier.size(20.dp),
                        tint = LociTheme.colors.mutedForeground,
                    )
                }
            }
        }
        Text(
            AnnotatedString.fromHtml(stringResource(R.string.place_names_credit), linkStyles = links),
            Modifier.padding(horizontal = LociTheme.spacing.lg),
            style = MaterialTheme.typography.bodySmall,
            color = LociTheme.colors.mutedForeground,
        )
    }
}

@Composable
private fun SignOut(onSignOut: () -> Unit) {
    // Telling the server can take a few seconds, and then this page goes away.
    var isSigningOut by remember { mutableStateOf(false) }
    LociButton(
        stringResource(R.string.sign_out),
        onClick = {
            isSigningOut = true
            onSignOut()
        },
        modifier = Modifier.fillMaxWidth(),
        style = LociButtonStyle.Secondary,
        isLoading = isSigningOut,
    )
}

/** "Pro", or "Free · 3/5 lists · 12/50 places" with only the counters that have a limit. */
@Composable
internal fun Entitlements.text(): String {
    if (isPro) return stringResource(R.string.plan_pro)
    val name = if (plan.isEmpty()) stringResource(R.string.plan_free) else plan.replaceFirstChar { it.titlecase() }
    val lists = if (listsLimit < 0) null else stringResource(R.string.plan_lists, listsUsed, listsLimit)
    val places = if (placesLimit < 0) null else stringResource(R.string.plan_places, placesSaved, placesLimit)
    return listOfNotNull(name, lists, places).joinToString(" · ")
}

@get:StringRes
private val FieldRank.title: Int
    get() =
        when (this) {
            FieldRank.FIELD_RANK_WALKER -> R.string.rank_walker
            FieldRank.FIELD_RANK_GUIDE -> R.string.rank_guide
            FieldRank.FIELD_RANK_LOCAL -> R.string.rank_local
            FieldRank.FIELD_RANK_KEEPER -> R.string.rank_keeper
            else -> R.string.rank_scout
        }

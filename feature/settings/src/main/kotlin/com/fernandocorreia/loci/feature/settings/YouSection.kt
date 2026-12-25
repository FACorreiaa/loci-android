package com.fernandocorreia.loci.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** The signed-in pages the tab bar has no room for, in the hub's order. */
public enum class YouSection(@get:StringRes public val title: Int, @get:DrawableRes internal val icon: Int) {
    People(R.string.you_people, R.drawable.ic_group),
    Achievements(R.string.you_achievements, R.drawable.ic_military_tech),
    Leaderboard(R.string.you_leaderboard, R.drawable.ic_trophy),
    Progress(R.string.you_progress, R.drawable.ic_trending_up),
    Boards(R.string.you_boards, R.drawable.ic_forum),
    Recents(R.string.you_recents, R.drawable.ic_history),
    TravelHistory(R.string.you_travel_history, R.drawable.ic_public),
    VisitedPlaces(R.string.you_visited_places, R.drawable.ic_directions_walk),
    Lists(R.string.you_lists, R.drawable.ic_list_alt),
    Reviews(R.string.you_reviews, R.drawable.ic_reviews),
    Contribute(R.string.you_contribute, R.drawable.ic_verified),
}

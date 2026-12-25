package com.fernandocorreia.loci.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.fernandocorreia.loci.core.designsystem.R as DesignR

/** A page under Profile › Settings, in its group's order. */
public enum class SettingsPage(
    @get:StringRes public val title: Int,
    @get:DrawableRes internal val icon: Int,
    @get:StringRes internal val group: Int,
    @get:StringRes internal val hint: Int? = null,
) {
    Profile(R.string.profile, DesignR.drawable.ic_person, R.string.group_account),
    Region(R.string.page_region, R.drawable.ic_language, R.string.group_account),
    Security(R.string.page_security, R.drawable.ic_shield_lock, R.string.group_account),
    Data(R.string.page_data, R.drawable.ic_download, R.string.group_account),
    TravelProfiles(R.string.page_travel_profiles, R.drawable.ic_luggage, R.string.group_planning),
    Interests(R.string.page_interests, R.drawable.ic_favorite, R.string.group_planning),
    Tags(R.string.page_tags, R.drawable.ic_sell, R.string.group_planning),
    Taste(R.string.page_taste, R.drawable.ic_auto_awesome, R.string.group_personalisation),
    Memory(R.string.page_memory, R.drawable.ic_psychology, R.string.group_personalisation),
    StandingTasks(R.string.page_standing_tasks, R.drawable.ic_schedule, R.string.group_personalisation),
    Connections(
        R.string.page_connections,
        R.drawable.ic_hub,
        R.string.group_connections,
        R.string.page_connections_hint,
    ),
    Calendars(R.string.page_calendars, R.drawable.ic_calendar_month, R.string.group_connections),
    Notifications(R.string.page_notifications, R.drawable.ic_notifications, R.string.group_app),
}

package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.core.data.planning.TravelLabel
import com.fernandocorreia.loci.core.designsystem.component.ChipGrid
import com.fernandocorreia.loci.core.designsystem.component.LociChoiceRow
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociStepperRow
import com.fernandocorreia.loci.core.designsystem.component.LociSwitchRow
import com.fernandocorreia.loci.core.domain.planning.ActivityChoices
import com.fernandocorreia.loci.core.domain.planning.DayTime
import com.fernandocorreia.loci.core.domain.planning.DiningChoices
import com.fernandocorreia.loci.core.domain.planning.HotelChoices
import com.fernandocorreia.loci.core.domain.planning.Pace
import com.fernandocorreia.loci.core.domain.planning.PlanningChoices
import com.fernandocorreia.loci.core.domain.planning.SearchChoices
import com.fernandocorreia.loci.core.domain.planning.Transport
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.loci.core.domain.planning.TravelProfileOptions
import com.fernandocorreia.loci.feature.settings.R

private const val NIGHT_STEP = 10.0
private const val MEAL_STEP = 5.0

@Composable
internal fun BasicSection(
    state: TravelProfileState,
    draft: TravelProfileDraft,
    onEdit: ((TravelProfileDraft) -> TravelProfileDraft) -> Unit,
) {
    val search = draft.search
    val onSearch: (SearchChoices) -> Unit = { new -> onEdit { it.copy(search = new) } }
    Sections {
        LociGroup(footer = if (state.isDefaultLocked) stringResource(R.string.profile_default_locked) else null) {
            LociSwitchRow(
                stringResource(R.string.profile_is_default),
                draft.isDefault,
                onChange = { isOn -> onEdit { it.copy(isDefault = isOn) } },
                enabled = !state.isDefaultLocked,
            )
        }
        SearchGroup(search, onSearch)
        LociGroup {
            SwitchRow(R.string.search_accessible, search.accessible) { onSearch(search.copy(accessible = it)) }
            SwitchRow(R.string.search_outdoor_seating, search.outdoorSeating) {
                onSearch(search.copy(outdoorSeating = it))
            }
            SwitchRow(R.string.search_dog_friendly, search.dogFriendly) { onSearch(search.copy(dogFriendly = it)) }
        }
        if (state.interests.isNotEmpty()) {
            LociGroup(title = stringResource(R.string.page_interests)) {
                ChipGrid(state.interests.options(), search.interestIds, { onSearch(search.copy(interestIds = it)) })
            }
        }
        if (state.tags.isNotEmpty()) {
            LociGroup(
                title = stringResource(R.string.page_tags),
                footer = stringResource(R.string.profile_tags_hint),
            ) {
                ChipGrid(state.tags.options(), search.tagIds, { onSearch(search.copy(tagIds = it)) })
            }
        }
    }
}

@Composable
private fun SearchGroup(search: SearchChoices, onEdit: (SearchChoices) -> Unit) {
    LociGroup(title = stringResource(R.string.group_search)) {
        val radius = TravelProfileOptions.RADIUS_KM
        NumberRow(R.string.search_radius, search.radiusKm, radius, step = 1.0) { onEdit(search.copy(radiusKm = it)) }
        LociStepperRow(
            stringResource(R.string.search_budget, euros(search.budget)),
            canDecrease = search.budget > 1,
            canIncrease = search.budget < TravelProfileOptions.MAX_BUDGET,
            onStep = { onEdit(search.copy(budget = search.budget + it)) },
        )
        LociChoiceRow(
            stringResource(R.string.search_day_time),
            DayTime.entries,
            search.dayTime,
            onSelect = { onEdit(search.copy(dayTime = it)) },
        ) {
            stringResource(it.label)
        }
        LociChoiceRow(
            stringResource(R.string.search_pace),
            Pace.entries,
            search.pace,
            onSelect = { onEdit(search.copy(pace = it)) },
        ) {
            stringResource(it.label)
        }
        LociChoiceRow(
            stringResource(R.string.search_transport),
            Transport.entries,
            search.transport,
            onSelect = { onEdit(search.copy(transport = it)) },
        ) {
            stringResource(it.label)
        }
    }
}

@Composable
internal fun HotelSection(hotels: HotelChoices, onEdit: (HotelChoices) -> Unit) {
    Sections {
        OptionGroup(R.string.group_accommodation, TravelProfileOptions.ACCOMMODATION, hotels.types) {
            onEdit(hotels.copy(types = it))
        }
        LociGroup(title = stringResource(R.string.group_stars_and_price)) {
            SpanRows(R.string.stars_from, R.string.stars_to, hotels.stars, TravelProfileOptions.STARS, step = 1.0) {
                onEdit(hotels.copy(stars = it))
            }
            val prices = TravelProfileOptions.NIGHTLY_PRICE
            SpanRows(R.string.night_from, R.string.night_to, hotels.nightlyPrice, prices, NIGHT_STEP) {
                onEdit(hotels.copy(nightlyPrice = it))
            }
        }
        OptionGroup(R.string.group_amenities, TravelProfileOptions.AMENITIES, hotels.amenities) {
            onEdit(hotels.copy(amenities = it))
        }
    }
}

@Composable
internal fun DiningSection(dining: DiningChoices, onEdit: (DiningChoices) -> Unit) {
    Sections {
        OptionGroup(R.string.group_cuisines, TravelProfileOptions.CUISINES, dining.cuisines) {
            onEdit(dining.copy(cuisines = it))
        }
        OptionGroup(R.string.group_service, TravelProfileOptions.SERVICE, dining.service) {
            onEdit(dining.copy(service = it))
        }
        LociGroup(title = stringResource(R.string.group_meal_price)) {
            val prices = TravelProfileOptions.MEAL_PRICE
            SpanRows(R.string.meal_from, R.string.meal_to, dining.price, prices, MEAL_STEP) {
                onEdit(dining.copy(price = it))
            }
        }
        LociGroup {
            OptionRow(R.string.dining_chains, TravelProfileOptions.CHAINS, dining.chains) {
                onEdit(dining.copy(chains = it))
            }
            SwitchRow(R.string.dining_michelin, dining.michelin) { onEdit(dining.copy(michelin = it)) }
            SwitchRow(R.string.dining_local, dining.localTips) { onEdit(dining.copy(localTips = it)) }
            SwitchRow(R.string.dining_organic, dining.organic) { onEdit(dining.copy(organic = it)) }
        }
    }
}

@Composable
internal fun ActivitySection(activities: ActivityChoices, onEdit: (ActivityChoices) -> Unit) {
    Sections {
        OptionGroup(R.string.group_categories, TravelProfileOptions.ACTIVITIES, activities.categories) {
            onEdit(activities.copy(categories = it))
        }
        LociGroup {
            OptionRow(R.string.activity_effort, TravelProfileOptions.EFFORT, activities.effort) {
                onEdit(activities.copy(effort = it))
            }
            OptionRow(R.string.activity_place, TravelProfileOptions.PLACE, activities.place) {
                onEdit(activities.copy(place = it))
            }
            SwitchRow(R.string.activity_educational, activities.educational) {
                onEdit(activities.copy(educational = it))
            }
            SwitchRow(R.string.activity_photo, activities.photography) { onEdit(activities.copy(photography = it)) }
            SwitchRow(R.string.activity_crowds, activities.avoidsCrowds) { onEdit(activities.copy(avoidsCrowds = it)) }
        }
    }
}

@Composable
internal fun PlanningSection(planning: PlanningChoices, onEdit: (PlanningChoices) -> Unit) {
    Sections {
        LociGroup {
            OptionRow(R.string.planning_style, TravelProfileOptions.PLANNING, planning.style) {
                onEdit(planning.copy(style = it))
            }
            OptionRow(R.string.planning_time, TravelProfileOptions.TIMING, planning.timing) {
                onEdit(planning.copy(timing = it))
            }
            SwitchRow(R.string.planning_peak, planning.avoidsPeakSeason) {
                onEdit(planning.copy(avoidsPeakSeason = it))
            }
        }
        OptionGroup(R.string.group_seasons, TravelProfileOptions.SEASONS, planning.seasons) {
            onEdit(planning.copy(seasons = it))
        }
    }
}

private fun List<TravelLabel>.options() = map { it.id to it.name }

@get:StringRes
private val DayTime.label: Int
    get() =
        when (this) {
            DayTime.Any -> R.string.day_any
            DayTime.Daytime -> R.string.day_daytime
            DayTime.Evening -> R.string.day_evening
        }

@get:StringRes
private val Transport.label: Int
    get() =
        when (this) {
            Transport.Any -> R.string.any
            Transport.Walking -> R.string.transport_walking
            Transport.Public -> R.string.transport_public
            Transport.Car -> R.string.transport_car
        }

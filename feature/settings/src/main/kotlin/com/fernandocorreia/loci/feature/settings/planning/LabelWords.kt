package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.feature.settings.R

/** What the one page for interests and tags calls the things on it. */
internal enum class LabelWords(
    @get:StringRes val page: Int,
    @get:StringRes val empty: Int,
    @get:StringRes val new: Int,
    @get:StringRes val edit: Int,
    @get:StringRes val loadFailed: Int,
    @get:StringRes val createFailed: Int,
    @get:StringRes val saveFailed: Int,
    @get:StringRes val deleteFailed: Int,
) {
    Interest(
        R.string.page_interests,
        R.string.interests_empty,
        R.string.interest_new,
        R.string.interest_edit,
        R.string.interests_load_failed,
        R.string.interest_create_failed,
        R.string.interest_save_failed,
        R.string.interest_delete_failed,
    ),
    Tag(
        R.string.page_tags,
        R.string.tags_empty,
        R.string.tag_new,
        R.string.tag_edit,
        R.string.tags_load_failed,
        R.string.tag_create_failed,
        R.string.tag_save_failed,
        R.string.tag_delete_failed,
    );

    companion object {
        fun of(kind: LabelKind): LabelWords =
            when (kind) {
                LabelKind.Interest -> Interest
                LabelKind.Tag -> Tag
            }
    }
}

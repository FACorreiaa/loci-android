package com.fernandocorreia.loci.feature.settings

import android.content.ClipData
import android.os.PersistableBundle
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.toClipEntry

/** The system then shows no preview of [secret], and keyboards leave it out of what they suggest. */
internal suspend fun Clipboard.setSecret(secret: String) {
    val clip = ClipData.newPlainText("", secret)
    // The name of `ClipDescription.EXTRA_IS_SENSITIVE`, which Android 12 and older do not have.
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    setClipEntry(clip.toClipEntry())
}

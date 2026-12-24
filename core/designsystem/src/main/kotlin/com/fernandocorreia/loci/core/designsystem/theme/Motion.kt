package com.fernandocorreia.loci.core.designsystem.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** The motion table of NATIVE_DESIGN.md, section 4. */
@Suppress("MagicNumber")
public object Motion {
    /** iOS's `spring(response: 0.35, dampingFraction: 0.86)`: stiffness is (2π / response)². */
    public fun <T> selection(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.86f, stiffness = 322f)

    /** Streamed results arriving. */
    public fun <T> resultArrive(): FiniteAnimationSpec<T> = tween(400, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))

    /** The list and the map settling on the same place. */
    public fun <T> selectionSettle(): FiniteAnimationSpec<T> =
        tween(250, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))

    /** What everything falls back to when the phone's animations are off. */
    public fun <T> reducedFade(): FiniteAnimationSpec<T> = tween(200, easing = EaseOut)

    /** [spec], or the short fade when [reduceMotion]. */
    public fun <T> unlessReduced(reduceMotion: Boolean, spec: AnimationSpec<T>): AnimationSpec<T> =
        if (reduceMotion) reducedFade() else spec
}

private fun animationsOff(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Follows the phone's "Remove animations" setting while the app is open. */
@Composable
internal fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    var off by remember(context) { mutableStateOf(animationsOff(context)) }
    DisposableEffect(context) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    off = animationsOff(context)
                }
            }
        val setting = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        context.contentResolver.registerContentObserver(setting, false, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return off
}

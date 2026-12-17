package com.eyadmkv.mawja.core.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Whether the phone has animations turned off.
 *
 * docs/DESIGN_SYSTEM.md: "When system animations are off, replace movement with an instant change
 * or a fade." Reading the scale here rather than relying on the motion scheme keeps that rule true
 * for every animation the app starts, not only the ones Compose animates for us.
 */
@Composable
fun rememberMotionReduced(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        scale == 0f
    }
}

package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity

/**
 * Whether the phone is set to large text.
 *
 * The app is drawn at 1x and approved at 1x, so nothing may change at normal scale. Above this
 * threshold the layout is allowed to do the things it must to stay readable: rows grow past their
 * fixed height, a title takes a second line instead of being cut, and the tightest rows in the app
 * get vertical padding they do not need at 1x.
 *
 * 1.3 is where a one-line title of ordinary length stops fitting the rows this app draws; the
 * renders at 200% are what proved it.
 */
@Composable
fun rememberLargeText(): Boolean {
    val fontScale = LocalDensity.current.fontScale
    return remember(fontScale) { fontScale >= 1.3f }
}

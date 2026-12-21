package com.eyadmkv.mawja.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Flips a glyph that points the way the app reads, in the direction the app is reading.
 *
 * The back arrow and the page chevron are drawn pointing left, which is where back and forward sit
 * in a left-to-right layout. An Arabic layout reads the other way, so the same glyph has to be
 * mirrored there and only there: the direction comes from the resolved locale, never from a flag
 * the app sets for itself.
 */
@Composable
fun mirroredInRtl(): Modifier =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        Modifier.graphicsLayer { scaleX = -1f }
    } else {
        Modifier
    }

/** The direction a page chevron turns for "leads onward": right in LTR, left in RTL. */
@Composable
fun forwardChevronRotation(): Float =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) 90f else -90f

package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Radii from docs/DESIGN_SYSTEM.md. Composables take shapes from MaterialTheme.shapes. */
internal val MawjaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** The play button, which morphs from this circle to a rounded square while playing. */
internal val MawjaFullShape: Shape = CircleShape

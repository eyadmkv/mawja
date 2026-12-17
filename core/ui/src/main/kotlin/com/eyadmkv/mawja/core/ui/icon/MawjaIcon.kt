package com.eyadmkv.mawja.core.ui.icon

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.theme.LocalMawjaAccent

/**
 * One glyph from the Mawja icon set, drawn at 24dp.
 *
 * The drawables carry no colour of their own: the body is tinted from the current content colour
 * (so it follows the theme, dynamic colour and AMOLED), and the accent parts, where a glyph has
 * them, are tinted with [LocalMawjaAccent]. Two-tone glyphs therefore need two files,
 * `<name>.xml` and `<name>_accent.xml`, drawn on top of each other.
 */
@Composable
fun MawjaIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @DrawableRes accent: Int? = null,
    tint: Color = LocalContentColor.current,
    accentTint: Color = LocalMawjaAccent.current,
) {
    Box(modifier = modifier.size(24.dp)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            tint = tint,
        )
        if (accent != null) {
            Icon(
                painter = painterResource(accent),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                tint = accentTint,
            )
        }
    }
}

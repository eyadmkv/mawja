package com.eyadmkv.mawja.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon

/** One destination in the bottom bar: a label the caller owns and one of the app's own icons. */
@Immutable
data class MawjaNavItem(
    val label: String,
    @DrawableRes val icon: Int,
)

/**
 * The app's bottom bar: M3's short navigation bar, as `docs/DESIGN_SYSTEM.md` specifies.
 *
 * It shows the top-level places and nothing else, so it is only on a tab root: a pushed screen
 * (search, settings, now playing) covers it rather than sitting inside it. The caller decides which
 * tab is current; this only draws them.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MawjaNavigationBar(
    items: List<MawjaNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ShortNavigationBar(modifier = modifier) {
        items.forEachIndexed { index, item ->
            ShortNavigationBarItem(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                icon = { MawjaIcon(icon = item.icon, contentDescription = null) },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        // One line, never wrapped: four labels share the width, and a wrapped label
                        // is a bar that grows by a line it was never designed for.
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

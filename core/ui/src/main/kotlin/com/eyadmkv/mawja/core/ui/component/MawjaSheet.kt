package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.eyadmkv.mawja.core.ui.theme.Containers

/**
 * The one bottom sheet in the app.
 *
 * Five screens used to open Material3's sheet themselves and each repeat the same choices: the
 * container colour, a sheet state, and whether a half-open stop was wanted. Those choices are made
 * here once, so a sheet added later cannot quietly come out looking like a different app.
 *
 * What stays Material3's is deliberate: the handle, the insets, the shape, the drag and the
 * animation are the platform's own behaviour, and copying them in here would only make a second
 * place to keep them right. This owns the policy; the platform owns the pixels.
 *
 * [skipPartiallyExpanded] is the one choice a caller keeps. A short sheet of three rows has nothing
 * to gain from a half stop; a long list does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MawjaSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipPartiallyExpanded: Boolean = true,
    /**
     * Only for a caller that has to drive the sheet itself, such as hiding it after a choice so it
     * slides away instead of vanishing. Everyone else leaves it out and the sheet owns its state.
     */
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        // Same plane as every other sheet and every list row.
        containerColor = Containers.listFill(),
        modifier = modifier,
        content = content,
    )
}

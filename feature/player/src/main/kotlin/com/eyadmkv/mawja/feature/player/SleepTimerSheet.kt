package com.eyadmkv.mawja.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.component.SleepDial
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing
import com.eyadmkv.mawja.core.ui.theme.Containers

/**
 * The sleep timer: a dial for the duration, the four presets as one-tap chips under it, and the two
 * buttons that finish the job. Turning the dial while a timer runs changes it rather than
 * cancelling it, which is why the sheet shows the remaining time while it runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    remaining: String?,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Containers.listFill(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = MawjaSpacing.xLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.sleep_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MawjaSpacing.xLarge, vertical = MawjaSpacing.small),
            )
            if (remaining != null) {
                Text(
                    text = "${stringResource(R.string.sleep_running)} $remaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MawjaSpacing.xLarge),
                )
            }
            SleepDial(
                minutes = minutes,
                onMinutesChange = onMinutesChange,
                modifier = Modifier.padding(vertical = MawjaSpacing.small),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MawjaSpacing.xLarge, vertical = MawjaSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(MawjaSpacing.small, Alignment.CenterHorizontally),
            ) {
                listOf(15, 30, 45, 60).forEach { preset ->
                    val selected = preset == minutes
                    // The drawing stays a chip; the touch area is a full 48dp tall.
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            // A chip inside a sheet: the sheet is already the list fill, so the
                            // chip takes the control treatment, fill plus a hairline.
                            .then(
                                if (selected) {
                                    Modifier.background(MaterialTheme.colorScheme.primary)
                                } else {
                                    Modifier
                                        .background(Containers.controlFill())
                                        .border(Containers.controlBorder(), RoundedCornerShape(50))
                                },
                            )
                            .clickable { onMinutesChange(preset) }
                            .padding(horizontal = MawjaSpacing.large),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_minutes_chip, preset),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MawjaSpacing.xLarge, vertical = MawjaSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(MawjaSpacing.medium),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onStart),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sleep_start),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Containers.controlFill())
                        .border(Containers.controlBorder(), RoundedCornerShape(50))
                        .clickable(onClick = if (remaining != null) onStop else onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(if (remaining != null) R.string.sleep_stop else R.string.sleep_cancel),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

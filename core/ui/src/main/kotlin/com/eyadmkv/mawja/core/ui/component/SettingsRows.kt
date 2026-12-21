package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.eyadmkv.mawja.core.ui.R
import com.eyadmkv.mawja.core.ui.forwardChevronRotation
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.Containers
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/**
 * The three shapes a settings screen is made of, shared so a second screen of settings cannot
 * invent a fourth.
 *
 * [SettingsSection] is a heading over one container, because related settings read as one thing
 * rather than a stack of cards. [SettingsSwitchRow] is one toggle: the whole row is the switch, to
 * the thumb and to TalkBack alike, instead of a row and a switch announced separately.
 * [SettingsRow] is the plain row that leads somewhere, reports a value, or does neither.
 */

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = MawjaSpacing.large)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = MawjaSpacing.large, vertical = MawjaSpacing.small)
                .semantics { heading() },
        )
        // One container per group: related settings read as one thing rather than a stack of cards.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MawjaSpacing.large)
                .clip(MaterialTheme.shapes.large)
                .background(Containers.listFill()),
        ) {
            content()
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // The whole row is the switch, to the thumb and to TalkBack alike: one control that
            // says what it is and whether it is on, not a row and a switch announced separately.
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = MawjaSpacing.large, vertical = MawjaSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.padding(start = MawjaSpacing.medium),
        )
    }
}

@Composable
fun SettingsRow(
    title: String,
    value: String = "",
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    // Read here, in composition: the chevron's turn follows the layout direction.
    val chevronRotation = forwardChevronRotation()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = MawjaSpacing.large, vertical = MawjaSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (leading != null) {
            leading()
        }
        // A row with nothing to report (the backup actions) has no value, so no gap is left for one.
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = MawjaSpacing.medium),
            )
        }
        if (onClick != null) {
            MawjaIcon(
                icon = R.drawable.ic_chevron_down,
                contentDescription = null,
                // points the way the app reads: right in an LTR layout, left in an RTL one
                modifier = Modifier
                    .padding(start = MawjaSpacing.small)
                    .graphicsLayer { rotationZ = chevronRotation },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

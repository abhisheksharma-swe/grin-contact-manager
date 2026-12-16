package com.grin.contactmanager.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.ThemeMode

@Composable
fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.selectableGroup()) {
        ThemeMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val (title, body) = when (mode) {
                ThemeMode.LIGHT -> R.string.theme_light to R.string.theme_light_body
                ThemeMode.DARK -> R.string.theme_dark to R.string.theme_dark_body
                ThemeMode.SYSTEM -> R.string.theme_system to R.string.theme_system_body
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(mode) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    ThemePreview(mode)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(stringResource(title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(stringResource(body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RadioButton(selected = isSelected, onClick = null)
                }
            }
        }
    }
}

private val Indigo = Color(0xFF5145CD)
private val LightScreen = Color(0xFFFFFFFF)
private val LightLine = Color(0xFFEDEBFF)
private val DarkScreen = Color(0xFF17172B)
private val DarkLine = Color(0xFF34344F)

@Composable
private fun ThemePreview(mode: ThemeMode) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .size(width = 64.dp, height = 84.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        when (mode) {
            ThemeMode.LIGHT -> MiniScreen(LightScreen, LightLine)
            ThemeMode.DARK -> MiniScreen(DarkScreen, DarkLine)
            ThemeMode.SYSTEM -> {
                Box(Modifier.width(32.dp).fillMaxHeight()) { MiniScreen(LightScreen, LightLine) }
                Box(Modifier.width(32.dp).fillMaxHeight()) { MiniScreen(DarkScreen, DarkLine) }
            }
        }
    }
}

@Composable
private fun MiniScreen(screen: Color, line: Color) {
    Column(Modifier.fillMaxSize().background(screen)) {
        Box(Modifier.fillMaxWidth().height(22.dp).background(Indigo))
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(line))
                    Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(line))
                }
            }
        }
    }
}

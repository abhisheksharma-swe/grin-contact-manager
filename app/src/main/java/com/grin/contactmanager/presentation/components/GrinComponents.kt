package com.grin.contactmanager.presentation.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.theme.Dimensions
import com.grin.contactmanager.presentation.theme.GrinColors

/**
 * For screens whose purple header scrolls with the content: keeps the status bar area filled once
 * scrolling starts, so content does not slide under the clock and battery icons.
 */
@Composable
fun Modifier.statusBarScrim(scroll: ScrollState, overHero: Boolean): Modifier {
    val height = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    val background = MaterialTheme.colorScheme.background
    return drawWithContent {
        drawContent()
        if (scroll.value > 0) {
            val area = Size(size.width, height)
            if (overHero) {
                drawRect(Brush.horizontalGradient(listOf(GrinColors.heroStart, GrinColors.heroEnd)), size = area)
            } else {
                drawRect(background, size = area)
            }
        }
    }
}

@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(MaterialTheme.colorScheme.primary),
    ) {
        Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(size * 0.62f))
    }
}

@Composable
fun BlobBackground(bottom: Boolean, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    Canvas(modifier.fillMaxSize()) {
        drawCircle(color, radius = size.minDimension * 0.34f, center = Offset(size.width * 0.98f, size.height * 0.02f))
        if (bottom) {
            drawCircle(color, radius = size.minDimension * 0.55f, center = Offset(-size.width * 0.12f, size.height * 0.04f))
            drawCircle(color, radius = size.minDimension * 0.95f, center = Offset(size.width * 0.15f, size.height * 1.08f))
            drawCircle(color, radius = size.minDimension * 0.65f, center = Offset(size.width * 1.05f, size.height * 1.02f))
        }
    }
}

@Composable
fun WaveBackground(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.74f)
            cubicTo(w * 0.72f, h * 0.62f, w * 0.55f, h * 1.02f, w * 0.28f, h * 0.98f)
            cubicTo(w * 0.15f, h * 0.96f, w * 0.06f, h * 0.90f, 0f, h * 0.84f)
            close()
        }
        drawPath(path, Brush.linearGradient(listOf(GrinColors.heroStart, GrinColors.heroEnd)))
        drawCircle(Color.White.copy(alpha = 0.10f), radius = w * 0.22f, center = Offset(w * 0.42f, -h * 0.12f))
    }
}

/** A raised white card. The shadow is tinted with the brand colour so it reads as depth, not grime. */
@Composable
fun GrinCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        border = BorderStroke(Dimensions.BorderWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dark) 1f else 0.6f)),
        modifier = modifier.shadow(
            elevation = if (dark) 0.dp else Dimensions.CardElevation,
            shape = shape,
            ambientColor = GrinColors.heroStart.copy(alpha = 0.10f),
            spotColor = GrinColors.heroStart.copy(alpha = 0.16f),
        ),
    ) {
        Column(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier, content = content)
    }
}

@Composable
fun IconBubble(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary, size: Dp = 40.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.18f), tint.copy(alpha = 0.08f)))),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun MetricCard(
    icon: ImageVector,
    top: String,
    bottom: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    emphasizeTop: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    GrinCard(modifier, onClick = onClick) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 10.dp),
        ) {
            IconBubble(icon, tint = tint, size = 48.dp)
            Text(
                top,
                style = if (emphasizeTop) MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
                color = if (emphasizeTop) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(bottom, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false) {
    val accent = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.10f)),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        }
        Text(label, style = MaterialTheme.typography.titleSmall, color = if (danger) accent else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
    }
}

@Composable
fun GrinButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, danger: Boolean = false, enabled: Boolean = true) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(Dimensions.BorderWidth, color.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = color.copy(alpha = 0.07f), contentColor = color),
        modifier = modifier,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit, destructive: Boolean = true) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(if (destructive) GrinColors.star else MaterialTheme.colorScheme.primary),
                ) { Icon(Icons.Outlined.PriorityHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 20.dp)) {
                    SoftButton(stringResource(R.string.action_cancel), onDismiss, Modifier.weight(1f))
                    Button(
                        onClick = onConfirm,
                        shape = MaterialTheme.shapes.medium,
                        colors = if (destructive) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError) else ButtonDefaults.buttonColors(),
                        modifier = Modifier.weight(1f),
                    ) { Text(confirmLabel, style = MaterialTheme.typography.titleSmall) }
                }
            }
        }
    }
}

package com.grin.contactmanager.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun ContactAvatar(name: String, modifier: Modifier = Modifier, size: Dp = Dimensions.AvatarSize) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initialsOf(name),
                style = if (size > Dimensions.AvatarSize) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
            )
        }
    }
}

/** "Ada Lovelace" -> "AL", "madonna" -> "M", "" -> "?". */
fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].first().uppercase()
        else -> (parts.first().first().toString() + parts.last().first()).uppercase()
    }
}

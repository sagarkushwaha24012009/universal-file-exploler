package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStudioTokens

@Composable
fun MemphisCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalStudioTokens.current.cardSurface,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = LocalStudioTokens.current.borderWidth,
    showShadow: Boolean = false,
    shadowOffset: Dp = LocalStudioTokens.current.shadowOffset,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalStudioTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        if (showShadow) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(tokens.shadowColor, shape)
            )
        }
        val surfaceModifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor, shape)
            .border(BorderStroke(borderWidth, tokens.borderColor), shape)
            .let { mod ->
                if (onClick != null) {
                    mod
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onClick)
                } else {
                    mod
                }
            }
            .padding(contentPadding)
        Box(modifier = surfaceModifier, content = content)
    }
}

@Composable
fun MemphisButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalStudioTokens.current.coral,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    showShadow: Boolean = true,
    testTag: String? = null
) {
    val tokens = LocalStudioTokens.current
    val shape = RoundedCornerShape(10.dp)
    val effectiveContainer = if (enabled) containerColor else tokens.elevatedSurface
    val effectiveContent = if (enabled) contentColor else tokens.mutedText
    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(modifier = taggedModifier) {
        if (showShadow && enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .background(tokens.shadowColor, shape)
            )
        }
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = effectiveContainer,
            contentColor = effectiveContent,
            border = BorderStroke(tokens.borderWidth, tokens.borderColor),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MemphisCompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalStudioTokens.current.cardSurface,
    contentColor: Color = LocalStudioTokens.current.ink,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val tokens = LocalStudioTokens.current
    val shape = RoundedCornerShape(10.dp)
    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (enabled) containerColor else tokens.elevatedSurface,
        contentColor = if (enabled) contentColor else tokens.mutedText,
        border = BorderStroke(tokens.borderWidth, tokens.borderColor),
        modifier = taggedModifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MemphisChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = LocalStudioTokens.current.coral,
    selectedTextColor: Color = Color.White,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val tokens = LocalStudioTokens.current
    val shape = RoundedCornerShape(10.dp)
    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) selectedColor else tokens.cardSurface,
        contentColor = if (selected) selectedTextColor else tokens.ink,
        border = BorderStroke(tokens.borderWidth, tokens.borderColor),
        modifier = taggedModifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MemphisBadge(
    text: String,
    containerColor: Color,
    contentColor: Color = LocalStudioTokens.current.ink,
    modifier: Modifier = Modifier,
    monospace: Boolean = false
) {
    val tokens = LocalStudioTokens.current
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .background(containerColor, shape)
            .border(BorderStroke(1.5.dp, tokens.borderColor), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = contentColor,
            style = if (monospace) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MemphisSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = LocalStudioTokens.current.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalStudioTokens.current.mutedText
                )
            }
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}

@Composable
fun MemphisIconBox(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color = LocalStudioTokens.current.ink,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    Box(
        modifier = modifier
            .size(size)
            .background(containerColor, RoundedCornerShape(10.dp))
            .border(BorderStroke(tokens.borderWidth, tokens.borderColor), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MemphisEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = tokens.cardSurface,
        showShadow = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MemphisIconBox(
                icon = icon,
                containerColor = tokens.yellow,
                size = 56.dp,
                iconSize = 28.dp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.mutedText
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                MemphisButton(
                    text = actionLabel,
                    onClick = onAction,
                    containerColor = tokens.coral,
                    modifier = Modifier.fillMaxWidth(0.75f),
                    testTag = "empty_state_action"
                )
            }
        }
    }
}

@Composable
fun MemphisLoadingCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = tokens.tealSoft
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = tokens.ink,
                strokeWidth = 3.dp
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.ink
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
        }
    }
}

@Composable
fun MemphisErrorCard(
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = tokens.coralSoft
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "Error",
                    tint = tokens.ink,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Action failed",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.ink
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.ink
            )
            if (retryLabel != null && onRetry != null) {
                Spacer(Modifier.height(12.dp))
                MemphisCompactButton(
                    text = retryLabel,
                    onClick = onRetry,
                    containerColor = tokens.coral,
                    contentColor = Color.White,
                    testTag = "error_retry_button"
                )
            }
        }
    }
}

@Composable
fun MemphisUnsupportedBanner(
    title: String,
    explanation: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = tokens.yellowSoft
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Notice",
                tint = tokens.ink,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.ink
                )
            }
        }
    }
}

/**
 * Crisp Neo-Brutalist geometric artwork rendered with Compose Canvas (zero gradients, zero blur).
 */
@Composable
fun MemphisHeroEmblem(
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 3.dp.toPx())

        // Background geometric dots
        drawCircle(
            color = tokens.yellow,
            radius = w * 0.11f,
            center = Offset(w * 0.84f, h * 0.22f)
        )
        drawCircle(
            color = tokens.borderColor,
            radius = w * 0.11f,
            center = Offset(w * 0.84f, h * 0.22f),
            style = stroke
        )
        drawCircle(
            color = tokens.coral,
            radius = w * 0.06f,
            center = Offset(w * 0.14f, h * 0.2f)
        )
        // Shadow folder
        val fLeft = w * 0.20f
        val fTop = h * 0.28f
        val fW = w * 0.58f
        val fH = h * 0.52f
        val offset = 4.dp.toPx()
        drawRoundRect(
            color = tokens.shadowColor,
            topLeft = Offset(fLeft + offset, fTop + offset),
            size = Size(fW, fH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        // Folder back
        drawRoundRect(
            color = tokens.coral,
            topLeft = Offset(fLeft, fTop),
            size = Size(fW, fH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            color = tokens.borderColor,
            topLeft = Offset(fLeft, fTop),
            size = Size(fW, fH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = stroke
        )
        // Peeking white card
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(fLeft + fW * 0.14f, fTop - h * 0.08f),
            size = Size(fW * 0.72f, fH * 0.55f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = tokens.borderColor,
            topLeft = Offset(fLeft + fW * 0.14f, fTop - h * 0.08f),
            size = Size(fW * 0.72f, fH * 0.55f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = stroke
        )
        // Front teal flap
        val flapTop = fTop + fH * 0.34f
        drawRoundRect(
            color = tokens.teal,
            topLeft = Offset(fLeft - 2.dp.toPx(), flapTop),
            size = Size(fW + 4.dp.toPx(), fH * 0.66f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            color = tokens.borderColor,
            topLeft = Offset(fLeft - 2.dp.toPx(), flapTop),
            size = Size(fW + 4.dp.toPx(), fH * 0.66f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = stroke
        )
        // Diamond prism inside flap
        val cx = fLeft + fW * 0.5f
        val cy = flapTop + fH * 0.33f
        val dr = h * 0.10f
        val diamond = Path().apply {
            moveTo(cx, cy - dr)
            lineTo(cx + dr, cy)
            lineTo(cx, cy + dr)
            lineTo(cx - dr, cy)
            close()
        }
        drawPath(diamond, color = tokens.yellow)
        drawPath(diamond, color = tokens.borderColor, style = stroke)
    }
}

@Composable
fun UserAvatarDot(
    initial: String,
    modifier: Modifier = Modifier,
    color: Color = LocalStudioTokens.current.teal
) {
    val tokens = LocalStudioTokens.current
    Box(
        modifier = modifier
            .size(36.dp)
            .background(color, CircleShape)
            .border(BorderStroke(2.dp, tokens.borderColor), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.take(1).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = tokens.ink
        )
    }
}

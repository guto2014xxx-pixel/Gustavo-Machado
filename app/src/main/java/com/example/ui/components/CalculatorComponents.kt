package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.NumberSystem
import com.example.engine.NumberSystemFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.numberSystemColors
import kotlin.math.roundToInt

enum class CalcKeyRole {
    DIGIT,
    OPERATOR,
    SCIENTIFIC,
    PRIMARY_ACTION,
    CLEAR,
}

@Composable
fun RoundedCalcKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: CalcKeyRole = CalcKeyRole.DIGIT,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentDescriptionText: String = label,
    testTagName: String = "key_$label",
    minHeight: Dp = 52.dp,
    fontSizeSp: Int = 18,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "keyScale",
    )

    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        role == CalcKeyRole.PRIMARY_ACTION -> accentColor
        role == CalcKeyRole.OPERATOR -> accentColor.copy(alpha = 0.16f)
        role == CalcKeyRole.CLEAR -> MaterialTheme.colorScheme.errorContainer
        role == CalcKeyRole.SCIENTIFIC -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }

    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        role == CalcKeyRole.PRIMARY_ACTION -> MaterialTheme.colorScheme.onPrimary
        role == CalcKeyRole.OPERATOR -> accentColor
        role == CalcKeyRole.CLEAR -> MaterialTheme.colorScheme.onErrorContainer
        role == CalcKeyRole.SCIENTIFIC -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    val borderStroke = if (role == CalcKeyRole.DIGIT && enabled) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    } else null

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = borderStroke,
        tonalElevation = if (role == CalcKeyRole.DIGIT && enabled) 2.dp else 0.dp,
        modifier = modifier
            .scale(scale)
            .heightIn(min = minHeight)
            .semantics { contentDescription = contentDescriptionText }
            .testTag(testTagName),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = fontSizeSp.sp,
                fontWeight = if (role == CalcKeyRole.PRIMARY_ACTION || role == CalcKeyRole.OPERATOR) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NumberSystemBadge(
    system: NumberSystem,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val dark = LocalIsDarkTheme.current
    val palette = numberSystemColors(system.family, dark)
    val bg by animateColorAsState(palette.container, label = "badgeBg")
    val fg by animateColorAsState(palette.onContainer, label = "badgeFg")

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(50),
            color = bg,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
            modifier = modifier.heightIn(min = 48.dp),
        ) {
            BadgeContent(system = system, accent = palette.accent, fg = fg)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(50),
            color = bg,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
            modifier = modifier,
        ) {
            BadgeContent(system = system, accent = palette.accent, fg = fg)
        }
    }
}

@Composable
private fun BadgeContent(
    system: NumberSystem,
    accent: Color,
    fg: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = accent,
            modifier = Modifier.size(10.dp),
        ) {}
        Text(
            text = system.label,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BaseSelectorSlider(
    title: String,
    base: Int,
    onBaseChange: (Int) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    quickBases: List<Int> = listOf(2, 8, 10, 16, 26, 36),
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.16f),
            ) {
                Text(
                    text = "Base $base",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Slider(
            value = base.toFloat(),
            onValueChange = { onBaseChange(it.roundToInt().coerceIn(2, 36)) },
            valueRange = 2f..36f,
            steps = 33,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
            ),
            modifier = Modifier.testTag("slider_${title.lowercase().replace(" ", "_")}"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            quickBases.forEach { preset ->
                val selected = preset == base
                Surface(
                    onClick = { onBaseChange(preset) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_base_$preset"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                        Text(
                            text = "B$preset",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConversionResultRow(
    title: String,
    badge: String,
    value: String,
    family: NumberSystemFamily,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    onSelect: (() -> Unit)? = null,
) {
    val dark = LocalIsDarkTheme.current
    val colors = numberSystemColors(family, dark)

    Surface(
        onClick = { onSelect?.invoke() },
        enabled = onSelect != null,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.container,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("copy_$badge"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy $title value",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun SectionHeaderCard(
    title: String,
    subtitle: String,
    family: NumberSystemFamily,
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current
    val colors = numberSystemColors(family, dark)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.container.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(PaddingValues(horizontal = 16.dp, vertical = 14.dp)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onContainer,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

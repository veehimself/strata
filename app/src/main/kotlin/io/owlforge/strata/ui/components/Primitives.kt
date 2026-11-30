package io.owlforge.strata.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.owlforge.strata.ui.theme.Strata

@Composable
fun StrataText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Strata.type.body,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(text = text, modifier = modifier, style = style, maxLines = maxLines, overflow = overflow)
}

@Composable
fun StrataText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Strata.type.body,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(text = text, modifier = modifier, style = style, maxLines = maxLines, overflow = overflow)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.tap(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    return this
        .graphicsLayer { alpha = if (pressed) 0.55f else 1f }
        .combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onLongClick = onLongClick?.let { handler ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    handler()
                }
            },
            onClick = onClick,
        )
}

@Composable
fun StrataIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Strata.colors.text,
    size: Dp = 22.dp,
) {
    Image(
        imageVector = icon,
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

@Composable
fun IconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Strata.colors.text,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .tap(onClick = onClick)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        StrataIcon(icon = icon, tint = tint)
    }
}

@Composable
fun HRule(modifier: Modifier = Modifier, thick: Boolean = false) {
    val c = Strata.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(if (thick) 1.5.dp else 1.dp)
            .background(if (thick) c.rule else c.hairline),
    )
}

@Composable
fun VRule(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxHeight()
            .width(1.5.dp)
            .background(Strata.colors.rule),
    )
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}

@Composable
fun ChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = Strata.colors
    val shape = RoundedCornerShape(4.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.signal else Color.Transparent,
        animationSpec = tween(140),
        label = "chip-bg",
    )
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) c.signal else c.textFaint, shape)
            .tap(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        StrataText(
            text = "[ ${label.uppercase()} ]",
            style = Strata.type.label.copy(color = if (selected) c.onSignal else c.textDim),
            maxLines = 1,
        )
    }
}

/** Outlined bracket label, used for tags in the editor. */
@Composable
fun Stamp(text: String, modifier: Modifier = Modifier, color: Color = Strata.colors.signal) {
    Box(
        modifier
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        StrataText(
            text = "[ ${text.uppercase()} ]",
            style = Strata.type.label.copy(color = color),
            maxLines = 1,
        )
    }
}

@Composable
fun EmptyState(
    headline: String,
    hint: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val c = Strata.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StrataText(
            text = "00",
            style = Strata.type.numeral.copy(
                fontSize = 120.sp,
                lineHeight = 120.sp,
                color = c.textFaint,
                drawStyle = Stroke(width = 3f),
            ),
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        StrataText(
            text = headline,
            style = Strata.type.title.copy(fontSize = 26.sp, lineHeight = 30.sp),
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        StrataText(
            text = hint,
            style = Strata.type.mono.copy(color = c.textDim, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(20.dp))
        content()
    }
}

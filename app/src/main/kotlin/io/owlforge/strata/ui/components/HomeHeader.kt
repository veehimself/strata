package io.owlforge.strata.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.owlforge.strata.ui.theme.Strata

enum class SyncStatus(val label: String) {
    LOCAL("LOCAL"),
    SYNCING("SYNCING"),
    SYNCED("SYNCED"),
    OFFLINE("OFFLINE"),
    ERROR("ERROR"),
}

@Composable
fun HomeHeader(
    count: Int,
    scope: String?,
    explorerOpen: Boolean,
    sync: SyncStatus,
    onToggleExplorer: () -> Unit,
    onClearScope: () -> Unit,
    onSync: () -> Unit,
) {
    val c = Strata.colors
    val caret = if (explorerOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown

    Column(Modifier.fillMaxWidth().background(c.bg)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .tap(onClick = onToggleExplorer)
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StrataText(
                    text = count.toString().padStart(2, '0'),
                    style = Strata.type.numeral,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    if (scope == null) {
                        StrataText("TOTAL /", style = Strata.type.headerLabel, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StrataText("NOTES", style = Strata.type.headerLabel, maxLines = 1)
                            StrataIcon(icon = caret, size = 20.dp)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StrataText("IN", style = Strata.type.headerLabel, maxLines = 1)
                            StrataIcon(icon = caret, size = 20.dp)
                        }
                        StrataText(scope.uppercase(), style = Strata.type.headerLabel, maxLines = 1)
                    }
                }
                if (scope != null) {
                    IconAction(Icons.Default.Close, "Clear folder", onClearScope)
                }
            }
            VRule()
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .tap(onClick = onSync)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dot = when (sync) {
                    SyncStatus.LOCAL -> c.textDim
                    SyncStatus.SYNCING -> c.signal
                    SyncStatus.SYNCED -> c.ok
                    SyncStatus.OFFLINE -> c.warn
                    SyncStatus.ERROR -> c.danger
                }
                StrataText("[", style = Strata.type.headerLabel)
                Spacer(Modifier.width(8.dp))
                StatusDot(dot)
                Spacer(Modifier.width(8.dp))
                StrataText(sync.label, style = Strata.type.headerLabel, maxLines = 1)
                Spacer(Modifier.width(8.dp))
                StrataText("]", style = Strata.type.headerLabel)
            }
        }
        HRule(thick = true)
    }
}

/** Replaces the home header while notes are being selected. */
@Composable
fun SelectionHeader(count: Int, onCancel: () -> Unit) {
    val c = Strata.colors
    Column(Modifier.fillMaxWidth().background(c.bg)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StrataText(
                    text = count.toString().padStart(2, '0'),
                    style = Strata.type.numeral,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.width(10.dp))
                StrataText("SELECTED", style = Strata.type.headerLabel, maxLines = 1)
            }
            VRule()
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .tap(onClick = onCancel)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StrataIcon(icon = Icons.Default.Close, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                StrataText("CANCEL", style = Strata.type.headerLabel, maxLines = 1)
            }
        }
        HRule(thick = true)
    }
}

@Composable
fun BottomBar(
    onSearch: () -> Unit,
    onNew: () -> Unit,
    onSettings: () -> Unit,
) {
    val c = Strata.colors
    Column(Modifier.fillMaxWidth().background(c.bg).navigationBarsPadding()) {
        HRule(thick = true)
        Row(Modifier.fillMaxWidth().height(56.dp)) {
            BarCell("SEARCH", Icons.Default.Search, c.text, onSearch, Modifier.weight(1f))
            VRule()
            BarCell("+ NEW", null, c.signal, onNew, Modifier.weight(1f))
            VRule()
            BarCell("SETTINGS", Icons.Default.Settings, c.text, onSettings, Modifier.weight(1f))
        }
    }
}

/** Replaces the bottom bar while notes are being selected. */
@Composable
fun SelectionBar(
    pinLabel: String,
    onSelectAll: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = Strata.colors
    Column(Modifier.fillMaxWidth().background(c.bg).navigationBarsPadding()) {
        HRule(thick = true)
        Row(Modifier.fillMaxWidth().height(56.dp)) {
            BarCell("ALL", null, c.text, onSelectAll, Modifier.weight(1f))
            VRule()
            BarCell(pinLabel, null, c.text, onPin, Modifier.weight(1f))
            VRule()
            BarCell("DELETE", null, c.danger, onDelete, Modifier.weight(1f))
        }
    }
}

@Composable
fun UndoBar(message: String, onUndo: () -> Unit) {
    val c = Strata.colors
    Column(Modifier.fillMaxWidth().background(c.panel)) {
        HRule(thick = true)
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrataText(
                text = message,
                style = Strata.type.label.copy(color = c.text),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Box(
                modifier = Modifier.fillMaxHeight().tap(onClick = onUndo).padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                StrataText(
                    text = "UNDO",
                    style = Strata.type.headerLabel.copy(color = c.signal, fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun BarCell(
    label: String,
    icon: ImageVector?,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier.fillMaxHeight().tap(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            StrataIcon(icon = icon, tint = color, size = 20.dp)
            Spacer(Modifier.width(8.dp))
        }
        StrataText(
            text = label,
            style = Strata.type.title.copy(fontSize = 16.sp, lineHeight = 20.sp, color = color),
            maxLines = 1,
        )
    }
}

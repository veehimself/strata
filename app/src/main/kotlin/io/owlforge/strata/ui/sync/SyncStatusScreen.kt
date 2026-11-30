package io.owlforge.strata.ui.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.IconAction
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.VRule
import io.owlforge.strata.ui.theme.Strata
import io.owlforge.strata.ui.theme.StrataColors

private val CELL_WIDTH = 56.dp

@Composable
fun SyncStatusScreen(vm: SyncStatusViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val c = Strata.colors

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
            StrataText(
                text = "SYNC",
                style = Strata.type.headerLabel.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        HRule(thick = true)

        LazyColumn(Modifier.weight(1f)) {
            item(key = "status") { StatusBlock(state) }

            item(key = "devices-label") { Section("DEVICES") }
            items(state.devices, key = { "device-${it.name}-${it.label}" }) { DeviceRow(it) }

            item(key = "versions-label") { Section("NOTE VERSIONS") }
            item(key = "versions-head") { VersionHeader(state.devices.map { it.label }) }
            items(state.rows, key = { it.noteId }) { VersionRowView(it) }
        }

        SyncNowBar()
    }
}

@Composable
private fun StatusBlock(state: SyncUiState) {
    Column {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Row(
                modifier = Modifier.weight(1f).padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StrataText(
                    text = state.deviceCount.toString().padStart(2, '0'),
                    style = Strata.type.numeral,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.width(10.dp))
                StrataText(
                    text = if (state.deviceCount == 1) "DEVICE" else "DEVICES",
                    style = Strata.type.headerLabel,
                    maxLines = 1,
                )
            }
            VRule()
            Box(
                modifier = Modifier.fillMaxHeight().padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                StrataText(
                    text = "[ ${state.headline} ]",
                    style = Strata.type.headerLabel,
                    maxLines = 1,
                )
            }
        }
        HRule(thick = true)
        StrataText(
            text = state.detail,
            style = Strata.type.mono.copy(color = Strata.colors.textDim),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun Section(text: String) {
    Column {
        StrataText(
            text = text,
            style = Strata.type.label.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        )
        HRule(thick = true)
    }
}

@Composable
private fun DeviceRow(info: DeviceInfo) {
    val c = Strata.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                StrataText(
                    text = info.name.uppercase(),
                    style = Strata.type.title.copy(fontSize = 16.sp, lineHeight = 20.sp),
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                StrataText(
                    text = info.subtitle,
                    style = Strata.type.label.copy(color = c.textFaint),
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StrataText(
                    text = info.status,
                    style = Strata.type.label.copy(
                        color = toneColor(info.statusTone, c),
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                StrataText(
                    text = "${info.noteCount} NOTES",
                    style = Strata.type.label.copy(color = c.textFaint),
                    maxLines = 1,
                )
            }
        }
        HRule()
    }
}

@Composable
private fun VersionHeader(labels: List<String>) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrataText(
                text = "NOTE",
                style = Strata.type.label.copy(color = Strata.colors.textFaint),
                modifier = Modifier.weight(1f),
            )
            labels.forEach { label ->
                StrataText(
                    text = label,
                    style = Strata.type.label.copy(textAlign = TextAlign.Center),
                    modifier = Modifier.width(CELL_WIDTH),
                    maxLines = 1,
                )
            }
        }
        HRule()
    }
}

@Composable
private fun VersionRowView(row: VersionRow) {
    val c = Strata.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrataText(
                text = row.title,
                style = Strata.type.body.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
            )
            row.cells.forEach { cell ->
                StrataText(
                    text = cell.text,
                    style = Strata.type.mono.copy(
                        color = toneColor(cell.tone, c),
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.width(CELL_WIDTH),
                    maxLines = 1,
                )
            }
        }
        HRule()
    }
}

@Composable
private fun SyncNowBar() {
    val c = Strata.colors
    val shape = RoundedCornerShape(4.dp)
    Column(Modifier.fillMaxWidth().background(c.bg)) {
        HRule(thick = true)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .border(1.5.dp, c.textFaint, shape)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            StrataText(
                text = "SYNC NOW \u00B7 NOT AVAILABLE YET",
                style = Strata.type.mono.copy(fontWeight = FontWeight.Bold, color = c.textFaint),
                maxLines = 1,
            )
        }
    }
}

private fun toneColor(tone: Tone?, c: StrataColors): Color = when (tone) {
    Tone.OK -> c.ok
    Tone.BEHIND -> c.warn
    Tone.MISSING -> c.danger
    Tone.AHEAD -> c.signal
    null -> c.textDim
}

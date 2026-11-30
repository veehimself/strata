package io.owlforge.strata.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.owlforge.strata.domain.ExplorerRow
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.tap
import io.owlforge.strata.ui.theme.Strata

/** The tag tree, shown as folders. Opened by tapping the "TOTAL NOTES" count in the header. */
@Composable
fun ExplorerView(
    rows: List<ExplorerRow>,
    total: Int,
    scope: String?,
    onSelect: (String?) -> Unit,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "all") {
            ExplorerLine(
                name = "ALL NOTES",
                count = total,
                depth = 0,
                selected = scope == null,
                hasChildren = false,
                expanded = false,
                onClick = { onSelect(null) },
                onToggle = {},
            )
        }
        items(rows, key = { it.path }) { row ->
            ExplorerLine(
                name = row.name,
                count = row.count,
                depth = row.depth,
                selected = scope == row.path,
                hasChildren = row.hasChildren,
                expanded = row.expanded,
                onClick = { onSelect(row.path) },
                onToggle = { onToggle(row.path) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun ExplorerLine(
    name: String,
    count: Int,
    depth: Int,
    selected: Boolean,
    hasChildren: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Strata.colors
    val color = if (selected) c.signal else c.text

    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .tap(onClick = onClick)
                .drawBehind {
                    if (selected) {
                        drawRect(color = c.signal, size = Size(3.dp.toPx(), size.height))
                    }
                    for (d in 0 until depth) {
                        val x = 16.dp.toPx() + 12.dp.toPx() + d * 24.dp.toPx()
                        drawLine(
                            color = c.hairline,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
                .padding(start = 16.dp + (24 * depth).dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(24.dp).tap(enabled = hasChildren, onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                if (hasChildren) {
                    StrataText(
                        text = if (expanded) "-" else "+",
                        style = Strata.type.mono.copy(fontWeight = FontWeight.Bold, color = c.textDim),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StrataText(
                text = name.uppercase(),
                style = Strata.type.title.copy(fontSize = 18.sp, lineHeight = 22.sp, color = color),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            StrataText(
                text = count.toString().padStart(2, '0'),
                style = Strata.type.mono.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) c.signal else c.textDim,
                ),
                maxLines = 1,
            )
        }
        HRule()
    }
}

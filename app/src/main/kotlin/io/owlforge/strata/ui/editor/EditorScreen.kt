package io.owlforge.strata.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.owlforge.strata.domain.TagParser
import io.owlforge.strata.domain.TimeFormat
import io.owlforge.strata.domain.WikiLink
import io.owlforge.strata.domain.WikiLinks
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.IconAction
import io.owlforge.strata.ui.components.Stamp
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.tap
import io.owlforge.strata.ui.theme.Strata
import kotlinx.coroutines.launch

/** What the link bar shows after tapping a wikilink. [noteId] is null when no such note exists. */
private data class LinkBarState(val target: String, val noteId: String?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    vm: EditorViewModel,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val c = Strata.colors
    val scope = rememberCoroutineScope()
    val knownTitles by vm.knownTitles.collectAsStateWithLifecycle()

    var loaded by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var editedAt by rememberSaveable { mutableStateOf(0L) }
    var menuOpen by remember { mutableStateOf(false) }
    var linkBar by remember { mutableStateOf<LinkBarState?>(null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var bodyFocused by remember { mutableStateOf(false) }

    val titleFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    val imeVisible = WindowInsets.isImeVisible

    val cursorLine = remember(body.text, body.selection.start) {
        MarkdownStyler.lineIndexAt(body.text, body.selection.start)
    }
    val transformation = remember(c, knownTitles, cursorLine) {
        MarkdownTransformation(c, knownTitles, cursorLine)
    }
    val rules = remember(body.text) { MarkdownStyler.ruleLines(body.text) }

    LaunchedEffect(Unit) {
        if (!loaded) {
            vm.load()?.let { note ->
                title = note.title
                body = TextFieldValue(note.body, selection = TextRange(note.body.length))
                pinned = note.pinned
                editedAt = note.updatedAt
            }
            loaded = true
        }
        val bodyBlank = TagParser.isBlankIgnoringTags(body.text)
        if (title.isBlank() && bodyBlank) {
            runCatching { titleFocus.requestFocus() }
        } else if (bodyBlank) {
            runCatching { bodyFocus.requestFocus() }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.saveNow() }

    val onTitle: (String) -> Unit = { raw ->
        if (raw.contains('\n')) {
            val cleaned = raw.replace("\n", " ").trim()
            title = cleaned
            vm.onEdited(cleaned, body.text)
            runCatching { bodyFocus.requestFocus() }
        } else {
            title = raw
            vm.onEdited(raw, body.text)
        }
        editedAt = System.currentTimeMillis()
    }

    val onBody: (TextFieldValue) -> Unit = { value ->
        val changed = value.text != body.text
        body = value
        if (changed) {
            linkBar = null
            vm.onEdited(title, value.text)
            editedAt = System.currentTimeMillis()
        }
    }

    val onLinkTap: (Offset) -> Unit = { position ->
        val current = layout
        val link = if (current == null) null else linkAt(current, body.text, position)
        if (link == null) {
            linkBar = null
        } else {
            scope.launch {
                linkBar = LinkBarState(link.target, vm.findNoteId(link.target))
            }
        }
    }
    val currentLinkTap by rememberUpdatedState(onLinkTap)

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        EditorTopBar(
            pinned = pinned,
            menuOpen = menuOpen,
            onMenu = { menuOpen = it },
            onBack = onBack,
            onTogglePin = {
                pinned = !pinned
                vm.setPinned(pinned)
            },
            onTrash = { vm.trash(onBack) },
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            BasicTextField(
                value = title,
                onValueChange = onTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocus)
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp),
                textStyle = Strata.type.editorTitle,
                cursorBrush = SolidColor(c.signal),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) {
                            StrataText(
                                text = "Untitled",
                                style = Strata.type.editorTitle.copy(color = c.textFaint),
                            )
                        }
                        inner()
                    }
                },
            )

            val tags = remember(body.text) { TagParser.extract(body.text).toList() }
            if (tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tags.forEach { Stamp(it) }
                }
            }

            if (editedAt > 0L) {
                val words = remember(body.text) { countWords(body.text) }
                StrataText(
                    text = "EDITED ${TimeFormat.ago(editedAt)} \u00B7 $words WORDS",
                    style = Strata.type.label.copy(color = c.textFaint),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            HRule(modifier = Modifier.padding(top = 12.dp))

            BasicTextField(
                value = body,
                onValueChange = onBody,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp)
                    .onFocusChanged { bodyFocused = it.isFocused }
                    .focusRequester(bodyFocus)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    // Both modifiers below sit after the padding, so their coordinates match the text layout.
                    .drawBehind { drawRules(layout, rules, cursorLine, c.textFaint) }
                    .pointerInput(Unit) { detectTaps { position -> currentLinkTap(position) } },
                textStyle = Strata.type.editorBody,
                cursorBrush = SolidColor(c.signal),
                visualTransformation = transformation,
                onTextLayout = { layout = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { inner ->
                    Box {
                        if (body.text.isEmpty()) {
                            StrataText(
                                text = "Start writing. Use #tags, [[links]] and fenced code.",
                                style = Strata.type.editorBody.copy(color = c.textFaint),
                            )
                        }
                        inner()
                    }
                },
            )
        }

        AnimatedVisibility(
            visible = linkBar != null,
            enter = fadeIn(tween(120)) + expandVertically(tween(160)),
            exit = fadeOut(tween(80)) + shrinkVertically(tween(120)),
        ) {
            linkBar?.let { bar ->
                LinkBar(
                    state = bar,
                    onOpen = {
                        bar.noteId?.let { id ->
                            vm.saveNow()
                            onOpenNote(id)
                        }
                    },
                    onCreate = {
                        vm.createLinked(bar.target) { id -> onOpenNote(id) }
                    },
                    onDismiss = { linkBar = null },
                )
            }
        }

        // The formatting bar belongs to the note body: it stays hidden while the title is being typed.
        AnimatedVisibility(
            visible = imeVisible && bodyFocused,
            enter = fadeIn(tween(120)) + expandVertically(tween(160)),
            exit = fadeOut(tween(80)) + shrinkVertically(tween(120)),
        ) {
            FormatBar(onAction = { action -> onBody(EditorActions.apply(action, body)) })
        }
    }
}

private fun countWords(text: String): Int =
    text.split(Regex("\\s+")).count { it.isNotEmpty() }

/** Finds the wikilink under [position], or null. Checks the glyph box so taps beside a link do not count. */
private fun linkAt(layout: TextLayoutResult, text: String, position: Offset): WikiLink? {
    val length = layout.layoutInput.text.length
    if (length != text.length) return null // layout is one frame behind the text
    val links = WikiLinks.find(text)
    if (links.isEmpty()) return null
    val offset = layout.getOffsetForPosition(position)
    for (index in intArrayOf(offset - 1, offset)) {
        if (index !in 0 until length) continue
        if (!layout.getBoundingBox(index).contains(position)) continue
        val hit = links.firstOrNull { index in it.range }
        if (hit != null) return hit
    }
    return null
}

/** Draws a real horizontal line for every "---" line, except the one being edited. */
private fun DrawScope.drawRules(
    layout: TextLayoutResult?,
    rules: List<RuleLine>,
    cursorLine: Int,
    color: Color,
) {
    val current = layout ?: return
    val length = current.layoutInput.text.length
    for (rule in rules) {
        if (rule.line == cursorLine || rule.offset >= length) continue
        val box = current.getBoundingBox(rule.offset)
        val y = (box.top + box.bottom) / 2f
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.5.dp.toPx(),
        )
    }
}

/** Reports short taps without consuming anything, so cursor placement and selection keep working. */
private suspend fun PointerInputScope.detectTaps(onTap: (Offset) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
        if (up != null &&
            (up.position - down.position).getDistance() < viewConfiguration.touchSlop &&
            up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
        ) {
            onTap(up.position)
        }
    }
}

@Composable
private fun LinkBar(
    state: LinkBarState,
    onOpen: () -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Strata.colors
    val exists = state.noteId != null
    val shape = RoundedCornerShape(4.dp)

    Column(Modifier.fillMaxWidth().background(c.bg)) {
        HRule(thick = true)
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                StrataText(
                    text = if (exists) "LINKED NOTE" else "NOTE NOT FOUND",
                    style = Strata.type.label.copy(color = if (exists) c.textDim else c.warn),
                    maxLines = 1,
                )
                StrataText(
                    text = state.target,
                    style = Strata.type.mono.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(shape)
                    .border(1.5.dp, c.signal, shape)
                    .tap(onClick = if (exists) onOpen else onCreate)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                StrataText(
                    text = if (exists) "OPEN" else "+ CREATE",
                    style = Strata.type.mono.copy(fontWeight = FontWeight.Bold, color = c.signal),
                    maxLines = 1,
                )
            }
            IconAction(Icons.Default.Close, "Dismiss link", onDismiss)
        }
    }
}

@Composable
private fun EditorTopBar(
    pinned: Boolean,
    menuOpen: Boolean,
    onMenu: (Boolean) -> Unit,
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onTrash: () -> Unit,
) {
    val c = Strata.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(4.dp)

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
            Spacer(Modifier.weight(1f))
            Box {
                IconAction(Icons.Default.MoreVert, "More options", { onMenu(true) })
                if (menuOpen) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, with(density) { 48.dp.roundToPx() }),
                        onDismissRequest = { onMenu(false) },
                        properties = PopupProperties(focusable = true),
                    ) {
                        Column(
                            Modifier
                                .width(180.dp)
                                .clip(shape)
                                .background(c.panel)
                                .border(1.5.dp, c.rule, shape),
                        ) {
                            MenuRow(text = if (pinned) "UNPIN" else "PIN", color = c.text) {
                                onMenu(false)
                                onTogglePin()
                            }
                            HRule()
                            MenuRow(text = "DELETE", color = c.danger) {
                                onMenu(false)
                                onTrash()
                            }
                        }
                    }
                }
            }
        }
        HRule()
    }
}

@Composable
private fun MenuRow(text: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .tap(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        StrataText(
            text = text,
            style = Strata.type.mono.copy(fontWeight = FontWeight.Bold, color = color),
        )
    }
}

@Composable
private fun FormatBar(onAction: (FormatAction) -> Unit) {
    val c = Strata.colors
    Column(Modifier.fillMaxWidth().background(c.bg)) {
        HRule(thick = true)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatAction.entries.forEach { action ->
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .widthIn(min = 44.dp)
                        .tap { onAction(action) }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    StrataText(
                        text = action.label,
                        style = Strata.type.mono.copy(fontWeight = FontWeight.Bold, color = c.textDim),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

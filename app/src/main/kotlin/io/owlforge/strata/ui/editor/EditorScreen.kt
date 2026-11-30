package io.owlforge.strata.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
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
import io.owlforge.strata.domain.TagParser
import io.owlforge.strata.domain.TimeFormat
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.IconAction
import io.owlforge.strata.ui.components.Stamp
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.tap
import io.owlforge.strata.ui.theme.Strata

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(vm: EditorViewModel, onBack: () -> Unit) {
    val c = Strata.colors

    var loaded by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var editedAt by rememberSaveable { mutableStateOf(0L) }
    var menuOpen by remember { mutableStateOf(false) }

    val titleFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    val transformation = remember(c) { MarkdownTransformation(c) }
    val imeVisible = WindowInsets.isImeVisible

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
        if (title.isBlank() && TagParser.isBlankIgnoringTags(body.text)) {
            runCatching { titleFocus.requestFocus() }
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
            vm.onEdited(title, value.text)
            editedAt = System.currentTimeMillis()
        }
    }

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
                    .focusRequester(bodyFocus)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                textStyle = Strata.type.editorBody,
                cursorBrush = SolidColor(c.signal),
                visualTransformation = transformation,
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
            visible = imeVisible,
            enter = fadeIn(tween(120)) + expandVertically(tween(160)),
            exit = fadeOut(tween(80)) + shrinkVertically(tween(120)),
        ) {
            FormatBar(onAction = { action -> onBody(EditorActions.apply(action, body)) })
        }
    }
}

private fun countWords(text: String): Int =
    text.split(Regex("\\s+")).count { it.isNotEmpty() }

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

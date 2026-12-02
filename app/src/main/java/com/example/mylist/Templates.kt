package com.example.mylist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ==========================================
// КОНТЕЙНЕР ОТКРЫТОГО СПИСКА
// ==========================================

@Composable
fun OpenedListContainer(
    modifier: Modifier = Modifier,
    appList: AppList,
    isSearchActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    activeCategoryFilter: String,
    activeColorFilter: CinemaCellColor?,
    onResetAllFilters: () -> Unit,
    isNoteEditMode: Boolean,
    showClearNoteDialog: Boolean,
    onDismissClearNoteDialog: () -> Unit,
    isChecklistDeleteMode: Boolean,
    onExitChecklistDeleteMode: () -> Unit,
    showUncheckAllDialog: Boolean,
    onDismissUncheckAllDialog: () -> Unit,
    availableCinemaCategories: List<String>,
    availablePasswordCategories: List<String>,
    onUpdateList: (AppList) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = appList.template.supportsFilterAndSearch && isSearchActive,
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                SearchFilterBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClose = onCloseSearch
                )
                Spacer(modifier = Modifier.height(UiSkeletonTokens.SearchBarBottomSpacing))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (appList.template) {
                ListTemplate.NOTE -> {
                    NoteTemplateScreen(
                        noteContent = appList.noteContent,
                        isEditMode = isNoteEditMode,
                        showClearDialog = showClearNoteDialog,
                        onDismissClearDialog = onDismissClearNoteDialog,
                        onNoteChange = { updatedNote ->
                            onUpdateList(appList.copy(noteContent = updatedNote))
                        }
                    )
                }

                ListTemplate.CINEMA -> {
                    CinemaTemplateScreen(
                        entries = appList.cinemaEntries,
                        activeCategoryFilter = activeCategoryFilter,
                        activeColorFilter = activeColorFilter,
                        searchQuery = searchQuery,
                        onResetFilters = onResetAllFilters,
                        availableCategories = availableCinemaCategories,
                        onEntriesChange = { updatedEntries ->
                            onUpdateList(appList.copy(cinemaEntries = updatedEntries))
                        }
                    )
                }

                ListTemplate.PASSWORDS -> {
                    PasswordsTemplateScreen(
                        entries = appList.passwordEntries,
                        activeCategoryFilter = activeCategoryFilter,
                        searchQuery = searchQuery,
                        onResetFilters = onResetAllFilters,
                        availableCategories = availablePasswordCategories,
                        onEntriesChange = { updatedEntries ->
                            onUpdateList(appList.copy(passwordEntries = updatedEntries))
                        }
                    )
                }

                ListTemplate.CHECKLIST -> {
                    ChecklistTemplateScreen(
                        entries = appList.checklistEntries,
                        isDeleteMode = isChecklistDeleteMode,
                        onExitDeleteMode = onExitChecklistDeleteMode,
                        showUncheckAllDialog = showUncheckAllDialog,
                        onDismissUncheckAllDialog = onDismissUncheckAllDialog,
                        onEntriesChange = { updatedEntries ->
                            onUpdateList(appList.copy(checklistEntries = updatedEntries))
                        }
                    )
                }
            }
        }
    }
}

// ==========================================
// ШАБЛОН 1: «ЗАМЕТКА» (Режим чтения по умолчанию + режим редактирования по кнопке)
// ==========================================

@Composable
fun NoteTemplateScreen(
    noteContent: NoteContent,
    isEditMode: Boolean,
    showClearDialog: Boolean,
    onDismissClearDialog: () -> Unit,
    onNoteChange: (NoteContent) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = noteContent.text,
                selection = TextRange(noteContent.text.length)
            )
        )
    }
    var charFormats by remember {
        mutableStateOf(
            if (noteContent.charFormats.size == noteContent.text.length) {
                noteContent.charFormats
            } else {
                List(noteContent.text.length) { CharFormat() }
            }
        )
    }

    var undoStack by remember { mutableStateOf<List<NoteContent>>(emptyList()) }
    fun pushUndoSnapshot() {
        val currentSnap = NoteContent(textFieldValue.text, charFormats)
        if (undoStack.lastOrNull() != currentSnap) {
            undoStack = (undoStack + currentSnap).takeLast(35)
        }
    }

    var activeFormat by remember { mutableStateOf(CharFormat()) }
    var fontMenuExpanded by remember { mutableStateOf(false) }
    var sizeMenuExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val showScrollDownBtn = rememberNoteScrollDownTrigger(scrollState)

    var noteLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var readOnlyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isEditMode) {
        if (!isEditMode) {
            fontMenuExpanded = false
            sizeMenuExpanded = false
            focusManager.clearFocus()
            keyboardController?.hide()
        } else if (textFieldValue.text.isEmpty()) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(isEditMode, textFieldValue.selection, noteLayoutResult, viewportHeightPx) {
        if (!isEditMode) return@LaunchedEffect
        val layout = noteLayoutResult ?: return@LaunchedEffect
        if (viewportHeightPx <= 0f) return@LaunchedEffect
        val targetOffset = textFieldValue.selection.end.coerceIn(0, textFieldValue.text.length)
        val cursorRect = runCatching { layout.getCursorRect(targetOffset) }.getOrNull() ?: return@LaunchedEffect

        val edgePaddingPx = with(density) { 56.dp.toPx() }
        val visibleTop = scrollState.value.toFloat()
        val visibleBottom = visibleTop + viewportHeightPx

        if (cursorRect.bottom > visibleBottom - edgePaddingPx) {
            val targetScroll = (cursorRect.bottom - viewportHeightPx + edgePaddingPx).toInt()
                .coerceIn(0, scrollState.maxValue)
            scrollState.scrollTo(targetScroll)
        } else if (cursorRect.top < visibleTop + edgePaddingPx && scrollState.value > 0) {
            val targetScroll = (cursorRect.top - edgePaddingPx).toInt().coerceAtLeast(0)
            scrollState.scrollTo(targetScroll)
        }
    }

    val selection = textFieldValue.selection
    val hasSelection = !selection.collapsed

    fun currentDisplayFormat(): CharFormat {
        return if (hasSelection) {
            val start = selection.min.coerceIn(0, charFormats.size)
            val end = selection.max.coerceIn(0, charFormats.size)
            if (start < end) {
                val slice = charFormats.subList(start, end)
                CharFormat(
                    bold = slice.all { it.bold },
                    italic = slice.all { it.italic },
                    underline = slice.all { it.underline },
                    fontOption = slice.first().fontOption,
                    fontSizeSp = slice.first().fontSizeSp
                )
            } else activeFormat
        } else activeFormat
    }

    fun applyFormatTransform(transform: (CharFormat) -> CharFormat) {
        if (hasSelection) {
            val start = selection.min.coerceIn(0, charFormats.size)
            val end = selection.max.coerceIn(0, charFormats.size)
            if (start < end) {
                pushUndoSnapshot()
                val updated = charFormats.toMutableList()
                for (i in start until end) {
                    updated[i] = transform(updated[i])
                }
                charFormats = updated
                onNoteChange(NoteContent(textFieldValue.text, updated))
            }
        } else {
            activeFormat = transform(activeFormat)
        }
    }

    val currentFmt = currentDisplayFormat()
    val detectedLinks = remember(textFieldValue.text) { detectUrlsInText(textFieldValue.text) }
    val linkColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = isEditMode,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(UiSkeletonTokens.NoteToolbarCornerRadius),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        border = BorderStroke(
                            UiSkeletonTokens.BorderWidthStandard,
                            MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FormatToggleButton(
                                label = "Ж",
                                isActive = currentFmt.bold,
                                fontWeight = FontWeight.Bold,
                                onClick = {
                                    val target = !currentFmt.bold
                                    applyFormatTransform { it.copy(bold = target) }
                                }
                            )
                            FormatToggleButton(
                                label = "К",
                                isActive = currentFmt.italic,
                                fontStyle = FontStyle.Italic,
                                skewX = -0.24f,
                                onClick = {
                                    val target = !currentFmt.italic
                                    applyFormatTransform { it.copy(italic = target) }
                                }
                            )
                            FormatToggleButton(
                                label = "Ч",
                                isActive = currentFmt.underline,
                                textDecoration = TextDecoration.Underline,
                                onClick = {
                                    val target = !currentFmt.underline
                                    applyFormatTransform { it.copy(underline = target) }
                                }
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    onClick = { fontMenuExpanded = true },
                                    shape = RoundedCornerShape(UiSkeletonTokens.NoteToolbarButtonCornerRadius),
                                    color = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(
                                        UiSkeletonTokens.BorderWidthStandard,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(UiSkeletonTokens.NoteToolbarButtonHeight)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = currentFmt.fontOption.label,
                                            fontSize = 12.sp,
                                            fontFamily = currentFmt.fontOption.fontFamily,
                                            fontWeight = currentFmt.fontOption.baseWeight,
                                            fontStyle = if (currentFmt.fontOption.forceItalicGlyphs) FontStyle.Italic else FontStyle.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = if (fontMenuExpanded) "▲" else "▼",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (fontMenuExpanded) {
                                    DropdownMenu(
                                        expanded = true,
                                        onDismissRequest = { fontMenuExpanded = false },
                                        offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                                        shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                                        modifier = Modifier.width(UiSkeletonTokens.FontDropdownWidth)
                                    ) {
                                        NoteFontOption.entries.forEach { option ->
                                            val isSelected = option == currentFmt.fontOption
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = option.label,
                                                            fontFamily = option.fontFamily,
                                                            fontWeight = option.baseWeight,
                                                            fontStyle = if (option.forceItalicGlyphs) FontStyle.Italic else FontStyle.Normal,
                                                            fontSize = 15.sp,
                                                            letterSpacing = option.letterSpacingSp.sp,
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            },
                                                            style = TextStyle(
                                                                textGeometricTransform = TextGeometricTransform(
                                                                    scaleX = option.baseScaleX,
                                                                    skewX = if (option.forceItalicGlyphs) -0.14f else 0f
                                                                )
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (isSelected) {
                                                            Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    fontMenuExpanded = false
                                                    applyFormatTransform { it.copy(fontOption = option) }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Box {
                                Surface(
                                    onClick = { sizeMenuExpanded = true },
                                    shape = RoundedCornerShape(UiSkeletonTokens.NoteToolbarButtonCornerRadius),
                                    color = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(
                                        UiSkeletonTokens.BorderWidthStandard,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.height(UiSkeletonTokens.NoteToolbarButtonHeight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${currentFmt.fontSizeSp}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (sizeMenuExpanded) "▲" else "▼",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (sizeMenuExpanded) {
                                    DropdownMenu(
                                        expanded = true,
                                        onDismissRequest = { sizeMenuExpanded = false },
                                        offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                                        shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                                        modifier = Modifier.width(UiSkeletonTokens.SizeDropdownWidth)
                                    ) {
                                        NOTE_FONT_SIZES.forEach { sizeSp ->
                                            val isSelected = sizeSp == currentFmt.fontSizeSp
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "$sizeSp пт",
                                                            fontSize = sizeSp.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                        )
                                                        if (isSelected) {
                                                            Text("✓", color = MaterialTheme.colorScheme.primary)
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    sizeMenuExpanded = false
                                                    applyFormatTransform { it.copy(fontSizeSp = sizeSp) }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            val canUndo = undoStack.isNotEmpty()
                            Surface(
                                onClick = {
                                    if (canUndo) {
                                        val previous = undoStack.last()
                                        undoStack = undoStack.dropLast(1)
                                        textFieldValue = TextFieldValue(
                                            text = previous.text,
                                            selection = TextRange(previous.text.length)
                                        )
                                        charFormats = previous.charFormats
                                        onNoteChange(previous)
                                    }
                                },
                                enabled = canUndo,
                                shape = RoundedCornerShape(UiSkeletonTokens.NoteToolbarButtonCornerRadius),
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = if (canUndo) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    UiSkeletonTokens.BorderWidthStandard,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(UiSkeletonTokens.NoteToolbarButtonHeight)
                                    .bounceClick()
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text("↶", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            AnimatedVisibility(visible = detectedLinks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    detectedLinks.take(3).forEach { linkSpan ->
                        Surface(
                            onClick = { openWebLink(context, linkSpan.url) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.bounceClick()
                        ) {
                            Text(
                                text = "🔗 ${linkSpan.url}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textDecoration = TextDecoration.Underline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 160.dp)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val halfScreenHeight = maxHeight * 0.5f
                viewportHeightPx = with(density) { maxHeight.toPx() }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(UiSkeletonTokens.MainTileCornerRadius),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    border = BorderStroke(
                        width = if (isEditMode) UiSkeletonTokens.BorderWidthActive else UiSkeletonTokens.BorderWidthStandard,
                        color = if (isEditMode) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(18.dp)
                    ) {
                        if (isEditMode) {
                            BasicTextField(
                                value = textFieldValue,
                                onTextLayout = { noteLayoutResult = it },
                                onValueChange = { newValue ->
                                    val oldText = textFieldValue.text
                                    val newText = newValue.text

                                    if (newText != oldText) {
                                        pushUndoSnapshot()
                                        var prefix = 0
                                        val minLen = minOf(oldText.length, newText.length)
                                        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
                                            prefix++
                                        }

                                        var suffix = 0
                                        while (
                                            suffix < (minLen - prefix) &&
                                            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
                                        ) {
                                            suffix++
                                        }

                                        val insertedCount = newText.length - prefix - suffix
                                        val updatedFormats = buildList(newText.length) {
                                            for (i in 0 until prefix) {
                                                add(charFormats.getOrElse(i) { CharFormat() })
                                            }
                                            repeat(insertedCount) {
                                                add(activeFormat)
                                            }
                                            for (i in (oldText.length - suffix) until oldText.length) {
                                                add(charFormats.getOrElse(i) { CharFormat() })
                                            }
                                        }

                                        charFormats = updatedFormats
                                        textFieldValue = newValue
                                        onNoteChange(NoteContent(newText, updatedFormats))
                                    } else {
                                        val cursorMoved = newValue.selection != textFieldValue.selection
                                        textFieldValue = newValue
                                        if (cursorMoved && newValue.selection.collapsed) {
                                            val cursorIndex = newValue.selection.start
                                            if (cursorIndex > 0 && cursorIndex <= charFormats.size) {
                                                activeFormat = charFormats[cursorIndex - 1]
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = halfScreenHeight)
                                    .focusRequester(focusRequester),
                                textStyle = TextStyle(
                                    fontSize = 16.sp,
                                    lineHeight = 26.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                visualTransformation = remember(charFormats, linkColor) {
                                    RichTextVisualTransformation(charFormats, linkColor)
                                },
                                decorationBox = { innerTextField ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (textFieldValue.text.isEmpty()) {
                                            Text(
                                                text = "Начните вводить текст заметки...",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                fontSize = 16.sp
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(halfScreenHeight))
                        } else {
                            if (textFieldValue.text.isEmpty()) {
                                Text(
                                    text = "Заметка пуста. Нажмите на значок карандаша сверху, чтобы начать запись.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp
                                )
                            } else {
                                val formattedAnnotated = remember(textFieldValue.text, charFormats, linkColor) {
                                    buildFormattedNoteAnnotatedString(
                                        rawText = textFieldValue.text,
                                        charFormats = charFormats,
                                        linkColor = linkColor
                                    )
                                }

                                Text(
                                    text = formattedAnnotated,
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        lineHeight = 26.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    onTextLayout = { readOnlyLayoutResult = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pointerInput(formattedAnnotated) {
                                            detectTapGestures { pos ->
                                                val layout = readOnlyLayoutResult ?: return@detectTapGestures
                                                val offset = layout.getOffsetForPosition(pos)
                                                val hit = formattedAnnotated
                                                    .getStringAnnotations(tag = "URL", start = offset, end = offset)
                                                    .firstOrNull()
                                                if (hit != null) {
                                                    openWebLink(context, hit.item)
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        ScrollToBottomFab(
            visible = showScrollDownBtn,
            onClick = {
                coroutineScope.launch {
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }

    if (showClearDialog) {
        var clearConfirmed by remember { mutableStateOf(false) }

        AnimatedGlassDialog(onDismissRequest = onDismissClearDialog) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Очистить заметку?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Весь текст на странице заметки будет полностью удалён.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { clearConfirmed = !clearConfirmed }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = clearConfirmed,
                        onCheckedChange = { clearConfirmed = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Точно хочу очистить",
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        enabled = clearConfirmed,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            if (clearConfirmed) {
                                pushUndoSnapshot()
                                textFieldValue = TextFieldValue("")
                                charFormats = emptyList()
                                onNoteChange(NoteContent("", emptyList()))
                                onDismissClearDialog()
                            }
                        }
                    ) {
                        Text("Очистить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismissClearDialog) {
                        Text("Отмена")
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatToggleButton(
    label: String,
    isActive: Boolean,
    fontWeight: FontWeight = FontWeight.Normal,
    fontStyle: FontStyle = FontStyle.Normal,
    skewX: Float = 0f,
    textDecoration: TextDecoration = TextDecoration.None,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(UiSkeletonTokens.NoteToolbarButtonCornerRadius),
        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = UiSkeletonTokens.BorderWidthStandard,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .size(UiSkeletonTokens.NoteToolbarButtonHeight)
            .bounceClick()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                textDecoration = textDecoration,
                color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = TextStyle(
                    textGeometricTransform = TextGeometricTransform(skewX = skewX)
                )
            )
        }
    }
}

private fun buildFormattedNoteAnnotatedString(
    rawText: String,
    charFormats: List<CharFormat>,
    linkColor: Color
): AnnotatedString {
    return buildAnnotatedString {
        append(rawText)
        val limit = minOf(rawText.length, charFormats.size)
        var i = 0
        while (i < limit) {
            val fmt = charFormats[i]
            var j = i + 1
            while (j < limit && charFormats[j] == fmt) {
                j++
            }
            val resolvedWeight = if (fmt.bold) FontWeight.Black else fmt.fontOption.baseWeight
            val useItalicGlyph = fmt.italic || fmt.fontOption.forceItalicGlyphs
            val resolvedSkew = when {
                fmt.italic && fmt.fontOption.forceItalicGlyphs -> -0.28f
                fmt.italic -> -0.24f
                fmt.fontOption.forceItalicGlyphs -> -0.14f
                else -> 0f
            }
            addStyle(
                style = SpanStyle(
                    fontWeight = resolvedWeight,
                    fontStyle = if (useItalicGlyph) FontStyle.Italic else FontStyle.Normal,
                    textGeometricTransform = TextGeometricTransform(
                        scaleX = fmt.fontOption.baseScaleX,
                        skewX = resolvedSkew
                    ),
                    letterSpacing = fmt.fontOption.letterSpacingSp.sp,
                    textDecoration = if (fmt.underline) TextDecoration.Underline else TextDecoration.None,
                    fontFamily = fmt.fontOption.fontFamily,
                    fontSize = fmt.fontSizeSp.sp
                ),
                start = i,
                end = j
            )
            i = j
        }

        detectUrlsInText(rawText).forEach { span ->
            addStyle(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                ),
                start = span.start,
                end = span.end
            )
            addStringAnnotation(
                tag = "URL",
                annotation = span.url,
                start = span.start,
                end = span.end
            )
        }
    }
}

private class RichTextVisualTransformation(
    private val charFormats: List<CharFormat>,
    private val linkColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val annotated = buildFormattedNoteAnnotatedString(
            rawText = text.text,
            charFormats = charFormats,
            linkColor = linkColor
        )
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

// ==========================================
// ШАБЛОН 2: «КИНЕМАТОГРАФ»
// ==========================================

@Composable
fun CinemaTemplateScreen(
    entries: List<CinemaEntry>,
    activeCategoryFilter: String,
    activeColorFilter: CinemaCellColor?,
    searchQuery: String,
    onResetFilters: () -> Unit,
    availableCategories: List<String>,
    onEntriesChange: (List<CinemaEntry>) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val showScrollDownBtn = rememberScrollDownTrigger(listState)

    var openedEntry by remember { mutableStateOf<CinemaEntry?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var entryPendingDelete by remember { mutableStateOf<CinemaEntry?>(null) }

    val listDragState = rememberLazyListDragAndDropState(listState) { fromId, toId ->
        AppHaptics.tick(context)
        onEntriesChange(entries.swapByIds(fromId, toId) { it.id })
    }

    val filteredEntries = remember(entries, activeCategoryFilter, activeColorFilter, searchQuery) {
        entries.filter { entry ->
            val categoryMatch = activeCategoryFilter == ALL_CATEGORIES_FILTER ||
                    entry.category == activeCategoryFilter
            val colorMatch = activeColorFilter == null || entry.color == activeColorFilter
            val searchMatch = matchesSearchQuery(entry.title, searchQuery)
            categoryMatch && colorMatch && searchMatch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.ListCellSpacing),
            contentPadding = PaddingValues(bottom = UiSkeletonTokens.ListBottomPadding)
        ) {
            if (entries.isNotEmpty() && filteredEntries.isEmpty()) {
                item(key = "empty-cinema-filter") {
                    EmptyFilterResultCard(onResetFilters = onResetFilters)
                }
            }

            items(filteredEntries, key = { it.id }) { entry ->
                val isDraggingThis = listDragState.draggedKey == entry.id
                CinemaCellItem(
                    entry = entry,
                    dragState = listDragState,
                    onClick = {
                        isCreatingNew = false
                        openedEntry = entry
                    },
                    onDeleteRequest = { entryPendingDelete = entry },
                    modifier = Modifier
                        .zIndex(if (isDraggingThis) 25f else 0f)
                        .then(if (!isDraggingThis) Modifier.animateItem() else Modifier)
                )
            }

            item(key = "add-cinema-cell") {
                val defaultCat = if (activeCategoryFilter != ALL_CATEGORIES_FILTER) {
                    activeCategoryFilter
                } else {
                    NO_CATEGORY
                }
                Box(modifier = Modifier.animateItem()) {
                    AddFixedCellButton(
                        onClick = {
                            isCreatingNew = true
                            openedEntry = CinemaEntry(
                                id = 0,
                                title = "",
                                comment = "",
                                color = activeColorFilter ?: CinemaCellColor.RED,
                                category = defaultCat,
                                rating = 0
                            )
                        }
                    )
                }
            }
        }

        ScrollToBottomFab(
            visible = showScrollDownBtn,
            onClick = {
                coroutineScope.launch {
                    val total = listState.layoutInfo.totalItemsCount
                    if (total > 0) listState.animateScrollToItem(total - 1)
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }

    val activeEntry = openedEntry
    if (activeEntry != null) {
        CinemaEntryPopupDialog(
            entry = activeEntry,
            isNew = isCreatingNew,
            availableCategories = availableCategories,
            onDismiss = { openedEntry = null },
            onQuickRatingChange = { newRating ->
                AppHaptics.tick(context)
                val updated = activeEntry.copy(rating = newRating)
                openedEntry = updated
                if (!isCreatingNew) {
                    onEntriesChange(entries.map { if (it.id == activeEntry.id) updated else it })
                }
            },
            onSave = { title, comment, chosenCategory, chosenColor, chosenRating ->
                val cleanTitle = title.trim()
                if (cleanTitle.isNotEmpty()) {
                    if (isCreatingNew) {
                        val nextId = (entries.maxOfOrNull { it.id } ?: 0) + 1
                        onEntriesChange(
                            entries + CinemaEntry(
                                id = nextId,
                                title = cleanTitle,
                                comment = comment.trim(),
                                color = chosenColor,
                                category = chosenCategory,
                                rating = chosenRating
                            )
                        )
                    } else {
                        onEntriesChange(
                            entries.map {
                                if (it.id == activeEntry.id) {
                                    it.copy(
                                        title = cleanTitle,
                                        comment = comment.trim(),
                                        color = chosenColor,
                                        category = chosenCategory,
                                        rating = chosenRating
                                    )
                                } else it
                            }
                        )
                    }
                    openedEntry = null
                }
            }
        )
    }

    val targetDelete = entryPendingDelete
    if (targetDelete != null) {
        AnimatedGlassDialog(onDismissRequest = { entryPendingDelete = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Удалить запись?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Запись «${targetDelete.title}» будет удалена.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            onEntriesChange(entries.filterNot { it.id == targetDelete.id })
                            entryPendingDelete = null
                        }
                    ) {
                        Text("Удалить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { entryPendingDelete = null }) {
                        Text("Отмена")
                    }
                }
            }
        }
    }
}

@Composable
fun CinemaCellItem(
    entry: CinemaEntry,
    dragState: LazyListDragAndDropState,
    onClick: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showContextMenu by remember { mutableStateOf(false) }
    val isDraggingThis = dragState.draggedKey == entry.id

    val dragScale by animateFloatAsState(
        targetValue = if (isDraggingThis) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cinemaDragScale"
    )

    val animatedAccentColor by animateColorAsState(
        targetValue = entry.color.backgroundColor,
        animationSpec = tween(320),
        label = "cinemaArcColor"
    )

    val accentPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val trans = dragState.currentTranslationFor(entry.id)
                translationX = trans.x
                translationY = trans.y
                scaleX = dragScale
                scaleY = dragScale
                shadowElevation = if (isDraggingThis) 18.dp.toPx() else 0f
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(UiSkeletonTokens.ListCellHeight)
                .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
                .freeDragAndHoldGesture(
                    key = entry.id,
                    onClick = onClick,
                    onLongPressMenu = { showContextMenu = true },
                    onDismissMenu = { showContextMenu = false },
                    onStartDrag = { dragState.startDrag(entry.id) },
                    onDrag = { delta -> dragState.onDrag(delta) },
                    onEndDrag = { dragState.endDrag() }
                ),
            shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
            color = if (isDraggingThis) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(
                width = if (isDraggingThis) 2.2.dp else UiSkeletonTokens.BorderWidthStandard,
                color = if (isDraggingThis) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val topStartThickness = 2.6.dp.toPx()
                    val topPreCurveThickness = 5.5.dp.toPx()
                    val rightCapWidth = 34.dp.toPx()
                    val curveSpan = 30.dp.toPx()
                    val curveStartX = (w - rightCapWidth - curveSpan).coerceAtLeast(0f)

                    accentPath.reset()
                    accentPath.moveTo(0f, 0f)
                    accentPath.lineTo(w, 0f)
                    accentPath.lineTo(w, h)
                    accentPath.lineTo(w - rightCapWidth, h)
                    accentPath.cubicTo(
                        w - rightCapWidth, h * 0.34f,
                        curveStartX + curveSpan * 0.45f, topPreCurveThickness,
                        curveStartX, topPreCurveThickness
                    )
                    accentPath.lineTo(0f, topStartThickness)
                    accentPath.close()

                    drawPath(
                        path = accentPath,
                        color = animatedAccentColor
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = UiSkeletonTokens.ListCellHorizontalPadding, end = 68.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = entry.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (showContextMenu) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { showContextMenu = false },
                offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                properties = PopupProperties(focusable = false),
                shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                modifier = Modifier.widthIn(min = UiSkeletonTokens.ContextMenuMinWidth)
            ) {
                DropdownMenuItem(
                    text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showContextMenu = false
                        onDeleteRequest()
                    }
                )
            }
        }
    }
}

@Composable
fun CinemaEntryPopupDialog(
    entry: CinemaEntry,
    isNew: Boolean,
    availableCategories: List<String>,
    onDismiss: () -> Unit,
    onQuickRatingChange: (Int) -> Unit,
    onSave: (String, String, String, CinemaCellColor, Int) -> Unit
) {
    val context = LocalContext.current
    var isEditing by remember(entry.id, isNew) { mutableStateOf(isNew) }
    var titleField by remember(entry.id, isNew) {
        mutableStateOf(
            TextFieldValue(
                text = entry.title,
                selection = TextRange(entry.title.length)
            )
        )
    }
    var commentText by remember(entry.id, isNew) { mutableStateOf(entry.comment) }
    var selectedCategory by remember(entry.id, isNew) { mutableStateOf(entry.category) }
    var selectedColor by remember(entry.id, isNew) { mutableStateOf(entry.color) }
    var currentRating by remember(entry.id, isNew, entry.rating) { mutableIntStateOf(entry.rating) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isEditing) {
        if (isEditing) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    AnimatedGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (isEditing) {
                        OutlinedTextField(
                            value = titleField,
                            onValueChange = { titleField = it },
                            label = { Text("Название") },
                            textStyle = TextStyle(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    } else {
                        Text(
                            text = titleField.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (titleField.text.isNotBlank()) {
                    Surface(
                        onClick = { openYandexMovieSearch(context, titleField.text) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(
                            UiSkeletonTokens.BorderWidthStandard,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .size(36.dp)
                            .bounceClick(0.90f)
                            .semantics { contentDescription = "Найти в Яндексе" }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            SearchGlyph(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TenStarRatingRow(
                rating = currentRating,
                onRatingChange = { newRating ->
                    val toggled = if (currentRating == newRating) 0 else newRating
                    currentRating = toggled
                    onQuickRatingChange(toggled)
                }
            )

            if (isEditing) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Цвет индикатора:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CinemaCellColor.entries.forEach { cellColor ->
                            val isSelected = selectedColor == cellColor
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(cellColor.backgroundColor)
                                    .border(
                                        width = if (isSelected) 2.6.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            Color.Gray.copy(alpha = 0.45f)
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = cellColor }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                InlineCategoryDropdownSelector(
                    selectedCategory = selectedCategory,
                    availableCategories = availableCategories,
                    onCategorySelected = { selectedCategory = it }
                )
            } else if (selectedCategory.isNotBlank() && selectedCategory != NO_CATEGORY) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = selectedCategory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                thickness = UiSkeletonTokens.BorderWidthStandard,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (isEditing) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        label = { Text("Комментарий") },
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        minLines = 3,
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    if (commentText.isNotBlank()) {
                        ClickableLinksText(
                            text = commentText,
                            fontSize = 15,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            linkColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Комментарий отсутствует",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isNew) {
                    Button(
                        enabled = titleField.text.isNotBlank(),
                        onClick = {
                            onSave(titleField.text, commentText, selectedCategory, selectedColor, currentRating)
                        }
                    ) {
                        Text("Добавить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Отмена")
                    }
                } else if (isEditing) {
                    Button(
                        enabled = titleField.text.isNotBlank(),
                        onClick = {
                            onSave(titleField.text, commentText, selectedCategory, selectedColor, currentRating)
                        }
                    ) {
                        Text("Сохранить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Закрыть")
                    }
                } else {
                    Button(
                        onClick = {
                            titleField = TextFieldValue(
                                text = titleField.text,
                                selection = TextRange(titleField.text.length)
                            )
                            isEditing = true
                        }
                    ) {
                        Text("Изменить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}

@Composable
fun TenStarRatingRow(
    rating: Int,
    onRatingChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (starIndex in 1..10) {
                val isFilled = starIndex <= rating
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onRatingChange(starIndex) },
                    contentAlignment = Alignment.Center
                ) {
                    StarGlyph(
                        filled = isFilled,
                        color = if (isFilled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (rating > 0) {
            Text(
                text = "$rating/10",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

// ==========================================
// ШАБЛОН 3: «ПАРОЛИ»
// ==========================================

@Composable
fun PasswordsTemplateScreen(
    entries: List<PasswordEntry>,
    activeCategoryFilter: String,
    searchQuery: String,
    onResetFilters: () -> Unit,
    availableCategories: List<String>,
    onEntriesChange: (List<PasswordEntry>) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val showScrollDownBtn = rememberScrollDownTrigger(listState)

    var openedEntry by remember { mutableStateOf<PasswordEntry?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var entryPendingDelete by remember { mutableStateOf<PasswordEntry?>(null) }

    val listDragState = rememberLazyListDragAndDropState(listState) { fromId, toId ->
        AppHaptics.tick(context)
        onEntriesChange(entries.swapByIds(fromId, toId) { it.id })
    }

    val filteredEntries = remember(entries, activeCategoryFilter, searchQuery) {
        entries.filter { entry ->
            val categoryMatch = activeCategoryFilter == ALL_CATEGORIES_FILTER ||
                    entry.category == activeCategoryFilter
            val searchMatch = matchesSearchQuery(entry.title, searchQuery)
            categoryMatch && searchMatch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.ListCellSpacing),
            contentPadding = PaddingValues(bottom = UiSkeletonTokens.ListBottomPadding)
        ) {
            if (entries.isNotEmpty() && filteredEntries.isEmpty()) {
                item(key = "empty-passwords-filter") {
                    EmptyFilterResultCard(onResetFilters = onResetFilters)
                }
            }

            items(filteredEntries, key = { it.id }) { entry ->
                val isDraggingThis = listDragState.draggedKey == entry.id
                PasswordCellItem(
                    entry = entry,
                    dragState = listDragState,
                    onClick = {
                        isCreatingNew = false
                        openedEntry = entry
                    },
                    onDeleteRequest = { entryPendingDelete = entry },
                    modifier = Modifier
                        .zIndex(if (isDraggingThis) 25f else 0f)
                        .then(if (!isDraggingThis) Modifier.animateItem() else Modifier)
                )
            }

            item(key = "add-password-cell") {
                val defaultCat = if (activeCategoryFilter != ALL_CATEGORIES_FILTER) {
                    activeCategoryFilter
                } else {
                    NO_CATEGORY
                }
                Box(modifier = Modifier.animateItem()) {
                    AddFixedCellButton(
                        onClick = {
                            isCreatingNew = true
                            openedEntry = PasswordEntry(id = 0, title = "", category = defaultCat)
                        }
                    )
                }
            }
        }

        ScrollToBottomFab(
            visible = showScrollDownBtn,
            onClick = {
                coroutineScope.launch {
                    val total = listState.layoutInfo.totalItemsCount
                    if (total > 0) listState.animateScrollToItem(total - 1)
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }

    val activeEntry = openedEntry
    if (activeEntry != null) {
        PasswordEntryPopupDialog(
            entry = activeEntry,
            isNew = isCreatingNew,
            availableCategories = availableCategories,
            onDismiss = { openedEntry = null },
            onSave = { updated ->
                val cleanTitle = updated.title.trim()
                if (cleanTitle.isNotEmpty()) {
                    if (isCreatingNew) {
                        val nextId = (entries.maxOfOrNull { it.id } ?: 0) + 1
                        onEntriesChange(entries + updated.copy(id = nextId, title = cleanTitle))
                    } else {
                        onEntriesChange(
                            entries.map { if (it.id == activeEntry.id) updated.copy(title = cleanTitle) else it }
                        )
                    }
                    openedEntry = null
                }
            }
        )
    }

    val targetDelete = entryPendingDelete
    if (targetDelete != null) {
        AnimatedGlassDialog(onDismissRequest = { entryPendingDelete = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Удалить запись?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Запись «${targetDelete.title}» будет удалена.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            onEntriesChange(entries.filterNot { it.id == targetDelete.id })
                            entryPendingDelete = null
                        }
                    ) {
                        Text("Удалить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { entryPendingDelete = null }) {
                        Text("Отмена")
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordCellItem(
    entry: PasswordEntry,
    dragState: LazyListDragAndDropState,
    onClick: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showContextMenu by remember { mutableStateOf(false) }
    val isDraggingThis = dragState.draggedKey == entry.id

    val dragScale by animateFloatAsState(
        targetValue = if (isDraggingThis) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "passwordDragScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val trans = dragState.currentTranslationFor(entry.id)
                translationX = trans.x
                translationY = trans.y
                scaleX = dragScale
                scaleY = dragScale
                shadowElevation = if (isDraggingThis) 18.dp.toPx() else 0f
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(UiSkeletonTokens.ListCellHeight)
                .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
                .freeDragAndHoldGesture(
                    key = entry.id,
                    onClick = onClick,
                    onLongPressMenu = { showContextMenu = true },
                    onDismissMenu = { showContextMenu = false },
                    onStartDrag = { dragState.startDrag(entry.id) },
                    onDrag = { delta -> dragState.onDrag(delta) },
                    onEndDrag = { dragState.endDrag() }
                ),
            shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
            color = if (isDraggingThis) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(
                width = if (isDraggingThis) 2.2.dp else UiSkeletonTokens.BorderWidthStandard,
                color = if (isDraggingThis) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = UiSkeletonTokens.ListCellHorizontalPadding),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = entry.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showContextMenu) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { showContextMenu = false },
                offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                properties = PopupProperties(focusable = false),
                shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                modifier = Modifier.widthIn(min = UiSkeletonTokens.ContextMenuMinWidth)
            ) {
                DropdownMenuItem(
                    text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showContextMenu = false
                        onDeleteRequest()
                    }
                )
            }
        }
    }
}

private data class PasswordFieldDisplayItem(
    val label: String,
    val value: String,
    val isSecret: Boolean
)

@Composable
fun PasswordEntryPopupDialog(
    entry: PasswordEntry,
    isNew: Boolean,
    availableCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (PasswordEntry) -> Unit
) {
    var isEditing by remember(entry.id, isNew) { mutableStateOf(isNew) }

    var titleField by remember(entry.id, isNew) {
        mutableStateOf(
            TextFieldValue(
                text = entry.title,
                selection = TextRange(entry.title.length)
            )
        )
    }
    var selectedCategory by remember(entry.id, isNew) { mutableStateOf(entry.category) }

    var login by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedLogin))
    }
    var email by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedEmail))
    }
    var password by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedPassword))
    }
    var secretPhrase by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedSecretPhrase))
    }
    var phone by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedPhone))
    }
    var website by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedWebsite))
    }
    var twoFactorCode by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedTwoFactorCode))
    }
    var secretQuestion by remember(entry.id, isNew) {
        mutableStateOf(PasswordCryptoManager.decrypt(entry.encryptedSecretQuestion))
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isEditing) {
        if (isEditing) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    AnimatedGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isEditing) {
                OutlinedTextField(
                    value = titleField,
                    onValueChange = { titleField = it },
                    label = { Text("Название сервиса / аккаунта") },
                    textStyle = TextStyle(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            } else {
                Text(
                    text = titleField.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isEditing) {
                Spacer(modifier = Modifier.height(10.dp))
                InlineCategoryDropdownSelector(
                    selectedCategory = selectedCategory,
                    availableCategories = availableCategories,
                    onCategorySelected = { selectedCategory = it }
                )
            } else if (selectedCategory.isNotBlank() && selectedCategory != NO_CATEGORY) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = selectedCategory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                thickness = UiSkeletonTokens.BorderWidthStandard,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.FieldSpacing)
            ) {
                if (isEditing) {
                    AuthEditableField("Логин", login) { login = it }
                    AuthEditableField("Почта", email) { email = it }
                    AuthEditableField("Пароль", password, isSecret = true) { password = it }
                    AuthEditableField("Секретная фраза / слово", secretPhrase, isSecret = true) { secretPhrase = it }
                    AuthEditableField("Номер телефона", phone) { phone = it }
                    AuthEditableField("Сайт / Ссылка", website) { website = it }
                    AuthEditableField("2FA / Резервный код", twoFactorCode, isSecret = true) { twoFactorCode = it }
                    AuthEditableField("Секретный вопрос / Заметка", secretQuestion) { secretQuestion = it }
                } else {
                    val filledFields = listOf(
                        PasswordFieldDisplayItem("Логин", login.trim(), false),
                        PasswordFieldDisplayItem("Почта", email.trim(), false),
                        PasswordFieldDisplayItem("Пароль", password.trim(), true),
                        PasswordFieldDisplayItem("Секретная фраза / слово", secretPhrase.trim(), true),
                        PasswordFieldDisplayItem("Номер телефона", phone.trim(), false),
                        PasswordFieldDisplayItem("Сайт / Ссылка", website.trim(), false),
                        PasswordFieldDisplayItem("2FA / Резервный код", twoFactorCode.trim(), true),
                        PasswordFieldDisplayItem("Секретный вопрос / Заметка", secretQuestion.trim(), false)
                    ).filter { it.value.isNotEmpty() }

                    if (filledFields.isEmpty()) {
                        Text(
                            text = "Нет заполненных данных. Нажмите «Изменить», чтобы добавить поля.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filledFields.forEach { item ->
                            AuthReadOnlyField(
                                label = item.label,
                                value = item.value,
                                isSecret = item.isSecret
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val saveCurrent = {
                    onSave(
                        entry.copy(
                            title = titleField.text,
                            category = selectedCategory,
                            encryptedLogin = PasswordCryptoManager.encrypt(login.trim()),
                            encryptedEmail = PasswordCryptoManager.encrypt(email.trim()),
                            encryptedPassword = PasswordCryptoManager.encrypt(password.trim()),
                            encryptedSecretPhrase = PasswordCryptoManager.encrypt(secretPhrase.trim()),
                            encryptedPhone = PasswordCryptoManager.encrypt(phone.trim()),
                            encryptedWebsite = PasswordCryptoManager.encrypt(website.trim()),
                            encryptedTwoFactorCode = PasswordCryptoManager.encrypt(twoFactorCode.trim()),
                            encryptedSecretQuestion = PasswordCryptoManager.encrypt(secretQuestion.trim())
                        )
                    )
                }

                if (isNew) {
                    Button(
                        enabled = titleField.text.isNotBlank(),
                        onClick = saveCurrent
                    ) {
                        Text("Добавить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Отмена")
                    }
                } else if (isEditing) {
                    Button(
                        enabled = titleField.text.isNotBlank(),
                        onClick = saveCurrent
                    ) {
                        Text("Сохранить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Закрыть")
                    }
                } else {
                    Button(
                        onClick = {
                            titleField = TextFieldValue(
                                text = titleField.text,
                                selection = TextRange(titleField.text.length)
                            )
                            isEditing = true
                        }
                    ) {
                        Text("Изменить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthEditableField(
    label: String,
    value: String,
    isSecret: Boolean = false,
    onValueChange: (String) -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
        visualTransformation = if (isSecret && !isVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        trailingIcon = if (isSecret) {
            {
                SmallEyeButton(
                    isVisible = isVisible,
                    onClick = { isVisible = !isVisible }
                )
            }
        } else null,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AuthReadOnlyField(
    label: String,
    value: String,
    isSecret: Boolean = false
) {
    val context = LocalContext.current
    var isVisible by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (isSecret && !isVisible) {
                    Text(
                        text = "••••••••••••",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    val isWebsiteField = label.contains("Сайт", ignoreCase = true)
                    val displayValue = if (isWebsiteField && detectUrlsInText(value).isEmpty() && value.contains('.')) {
                        "https://$value"
                    } else value

                    ClickableLinksText(
                        text = displayValue,
                        fontSize = 15,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        linkColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSecret) {
                    SmallEyeButton(
                        isVisible = isVisible,
                        onClick = { isVisible = !isVisible }
                    )
                }

                SmallCopyButton(
                    onClick = {
                        AppHaptics.heavy(context)
                        copyToClipboard(context, label, value)
                    }
                )
            }
        }
    }
}

@Composable
private fun SmallEyeButton(
    isVisible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            UiSkeletonTokens.BorderWidthStandard,
            MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .size(32.dp)
            .bounceClick()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            EyeGlyph(
                isOpen = isVisible,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SmallCopyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            UiSkeletonTokens.BorderWidthStandard,
            MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .size(32.dp)
            .bounceClick()
            .semantics { contentDescription = "Скопировать" }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CopyGlyph(color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

// ==========================================
// ШАБЛОН 4: «СПИСОК»
// ==========================================

@Composable
fun ChecklistTemplateScreen(
    entries: List<ChecklistEntry>,
    isDeleteMode: Boolean,
    onExitDeleteMode: () -> Unit,
    showUncheckAllDialog: Boolean,
    onDismissUncheckAllDialog: () -> Unit,
    onEntriesChange: (List<ChecklistEntry>) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val listState = rememberLazyListState()
    val showScrollDownBtn = rememberScrollDownTrigger(listState)

    var editingEntryId by remember { mutableStateOf<Int?>(null) }
    var selectedForDeleteIds by remember(isDeleteMode) { mutableStateOf(setOf<Int>()) }
    var showConfirmMultiDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isDeleteMode) {
        if (isDeleteMode) {
            editingEntryId = null
        }
    }

    val listDragState = rememberLazyListDragAndDropState(listState) { fromId, toId ->
        if (!isDeleteMode) {
            AppHaptics.tick(context)
            onEntriesChange(entries.swapByIds(fromId, toId) { it.id })
        }
    }

    fun sortChecklist(list: List<ChecklistEntry>): List<ChecklistEntry> {
        return list.sortedWith(
            compareBy<ChecklistEntry> { it.isChecked }
                .thenByDescending { it.isImportant }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = isDeleteMode,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Режим удаления",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Выбрано: ${selectedForDeleteIds.size}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                enabled = selectedForDeleteIds.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                onClick = { showConfirmMultiDeleteDialog = true }
                            ) {
                                Text("Удалить")
                            }

                            TextButton(onClick = onExitDeleteMode) {
                                Text("Отмена")
                            }
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(UiSkeletonTokens.ListCellSpacing),
                contentPadding = PaddingValues(bottom = UiSkeletonTokens.ListBottomPadding)
            ) {
                items(entries, key = { it.id }) { entry ->
                    val isDraggingThis = listDragState.draggedKey == entry.id
                    val isSelectedForDelete = entry.id in selectedForDeleteIds

                    ChecklistCellItem(
                        entry = entry,
                        isEditing = !isDeleteMode && editingEntryId == entry.id,
                        isDeleteMode = isDeleteMode,
                        isSelectedForDelete = isSelectedForDelete,
                        dragState = listDragState,
                        onToggleCheck = { checked ->
                            AppHaptics.tick(context)
                            if (isDeleteMode) {
                                selectedForDeleteIds = if (isSelectedForDelete) {
                                    selectedForDeleteIds - entry.id
                                } else {
                                    selectedForDeleteIds + entry.id
                                }
                            } else {
                                val updated = entries.map {
                                    if (it.id == entry.id) it.copy(isChecked = checked) else it
                                }
                                onEntriesChange(sortChecklist(updated))
                            }
                        },
                        onToggleImportant = { important ->
                            if (isDeleteMode) {
                                AppHaptics.tick(context)
                                selectedForDeleteIds = if (isSelectedForDelete) {
                                    selectedForDeleteIds - entry.id
                                } else {
                                    selectedForDeleteIds + entry.id
                                }
                            } else {
                                val updated = entries.map {
                                    if (it.id == entry.id) it.copy(isImportant = important) else it
                                }
                                onEntriesChange(sortChecklist(updated))
                            }
                        },
                        onStartEdit = {
                            if (!isDeleteMode) {
                                editingEntryId = entry.id
                            }
                        },
                        onSaveEdit = { newText, isImportant ->
                            val trimmed = newText.trim()
                            if (trimmed.isEmpty()) {
                                onEntriesChange(entries.filterNot { it.id == entry.id })
                            } else {
                                val updated = entries.map {
                                    if (it.id == entry.id) {
                                        it.copy(text = trimmed, isImportant = isImportant)
                                    } else it
                                }
                                onEntriesChange(sortChecklist(updated))
                            }
                            editingEntryId = null
                        },
                        onSaveAndCreateNext = { newText, isImportant ->
                            val trimmed = newText.trim()
                            if (trimmed.isEmpty()) {
                                onEntriesChange(entries.filterNot { it.id == entry.id })
                                editingEntryId = null
                            } else {
                                val nextId = (entries.maxOfOrNull { it.id } ?: 0) + 1
                                val updatedCurrent = entries.map {
                                    if (it.id == entry.id) {
                                        it.copy(text = trimmed, isImportant = isImportant)
                                    } else it
                                }
                                val nextEntry = ChecklistEntry(
                                    id = nextId,
                                    text = "",
                                    isChecked = false,
                                    isImportant = false
                                )
                                onEntriesChange(sortChecklist(updatedCurrent) + nextEntry)
                                editingEntryId = nextId
                            }
                        },
                        onDelete = {
                            onEntriesChange(entries.filterNot { it.id == entry.id })
                            editingEntryId = null
                        },
                        modifier = Modifier
                            .zIndex(if (isDraggingThis) 25f else 0f)
                            .then(if (!isDraggingThis) Modifier.animateItem() else Modifier)
                    )
                }

                if (!isDeleteMode) {
                    item(key = "add-checklist-cell") {
                        Box(modifier = Modifier.animateItem()) {
                            AddFixedCellButton(
                                onClick = {
                                    val nextId = (entries.maxOfOrNull { it.id } ?: 0) + 1
                                    val created = ChecklistEntry(id = nextId, text = "", isChecked = false)
                                    onEntriesChange(entries + created)
                                    editingEntryId = nextId
                                }
                            )
                        }
                    }
                }
            }
        }

        // Убираем FAB из композиции сразу при редактировании или открытии клавиатуры.
        // Одного visible = false недостаточно: AnimatedVisibility ещё выполняет exit-анимацию.
        if (editingEntryId == null && !isImeVisible) {
            ScrollToBottomFab(
                visible = showScrollDownBtn,
                onClick = {
                    coroutineScope.launch {
                        val total = listState.layoutInfo.totalItemsCount
                        if (total > 0) listState.animateScrollToItem(total - 1)
                    }
                },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    if (showConfirmMultiDeleteDialog) {
        AnimatedGlassDialog(onDismissRequest = { showConfirmMultiDeleteDialog = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Удалить выбранные пункты?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Будет удалено записей: ${selectedForDeleteIds.size}.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            onEntriesChange(entries.filterNot { it.id in selectedForDeleteIds })
                            showConfirmMultiDeleteDialog = false
                            onExitDeleteMode()
                        }
                    ) {
                        Text("Удалить")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { showConfirmMultiDeleteDialog = false }) {
                        Text("Отмена")
                    }
                }
            }
        }
    }

    if (showUncheckAllDialog) {
        AnimatedGlassDialog(onDismissRequest = onDismissUncheckAllDialog) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Снять все отметки?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Все отмеченные галочками пункты в этом списке снова станут невыполненными.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            val unchecked = entries.map { it.copy(isChecked = false) }
                            onEntriesChange(sortChecklist(unchecked))
                            onDismissUncheckAllDialog()
                        }
                    ) {
                        Text("Снять отметки")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDismissUncheckAllDialog) {
                        Text("Отмена")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChecklistCellItem(
    entry: ChecklistEntry,
    isEditing: Boolean,
    isDeleteMode: Boolean,
    isSelectedForDelete: Boolean,
    dragState: LazyListDragAndDropState,
    onToggleCheck: (Boolean) -> Unit,
    onToggleImportant: (Boolean) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: (String, Boolean) -> Unit,
    onSaveAndCreateNext: (String, Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDraggingThis = dragState.draggedKey == entry.id
    val sideZoneWidth = 56.dp

    val dragScale by animateFloatAsState(
        targetValue = if (isDraggingThis) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checklistDragScale"
    )

    var draftField by remember(entry.id, isEditing) {
        mutableStateOf(
            TextFieldValue(
                text = entry.text,
                selection = TextRange(entry.text.length)
            )
        )
    }
    var draftImportant by remember(entry.id, isEditing, entry.isImportant) {
        mutableStateOf(entry.isImportant)
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val wholeCardBringIntoViewRequester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    // Высоту IME читаем в @Composable-контексте. При изменении inset значение
    // обновляется, а LaunchedEffect ниже перезапускается.
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isEditing) {
        if (isEditing) {
            delay(80)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    // Каждый кадр изменения высоты клавиатуры перезапускает эффект.
    // Запрос прокрутки выполнится только после стабилизации IME.
    LaunchedEffect(isEditing, imeBottomPx) {
        if (isEditing && imeBottomPx > 0) {
            delay(160)
            wholeCardBringIntoViewRequester.bringIntoView()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val trans = dragState.currentTranslationFor(entry.id)
                translationX = trans.x
                translationY = trans.y
                scaleX = dragScale
                scaleY = dragScale
                shadowElevation = if (isDraggingThis) 18.dp.toPx() else 0f
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = UiSkeletonTokens.ListCellHeight)
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                .bringIntoViewRequester(wholeCardBringIntoViewRequester)
                .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
                .then(
                    if (!isEditing) {
                        Modifier.freeDragAndHoldGesture(
                            key = entry.id to isDeleteMode,
                            rightEdgeZoneWidth = sideZoneWidth,
                            onRightEdgeClick = { onToggleImportant(!entry.isImportant) },
                            onClick = { onToggleCheck(!entry.isChecked) },
                            onLongPressMenu = {
                                if (!isDeleteMode) onStartEdit()
                            },
                            onDismissMenu = {},
                            onStartDrag = {
                                if (!isDeleteMode) dragState.startDrag(entry.id) else false
                            },
                            onDrag = { delta -> dragState.onDrag(delta) },
                            onEndDrag = { dragState.endDrag() }
                        )
                    } else Modifier
                ),
            shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
            color = when {
                isSelectedForDelete -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                isDraggingThis -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(
                width = if (isEditing || isDraggingThis || isSelectedForDelete || (entry.isImportant && !entry.isChecked)) {
                    UiSkeletonTokens.BorderWidthActive
                } else {
                    UiSkeletonTokens.BorderWidthStandard
                },
                color = when {
                    isSelectedForDelete -> MaterialTheme.colorScheme.error
                    isEditing || isDraggingThis -> MaterialTheme.colorScheme.primary
                    entry.isImportant && !entry.isChecked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            if (isEditing) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftField,
                        onValueChange = { input ->
                            if (input.text.contains('\n')) {
                                val cleanText = input.text.replace("\n", "")
                                onSaveAndCreateNext(cleanText, draftImportant)
                            } else {
                                draftField = input
                            }
                        },
                        placeholder = { Text("Введите текст пункта...") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                onSaveAndCreateNext(draftField.text, draftImportant)
                            }
                        ),
                        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { draftImportant = !draftImportant },
                            shape = RoundedCornerShape(10.dp),
                            color = if (draftImportant) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            contentColor = if (draftImportant) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (draftImportant) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Важное",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onDelete) {
                                Text("Удалить", color = MaterialTheme.colorScheme.error)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(onClick = { onSaveEdit(draftField.text, draftImportant) }) {
                                Text("Добавить")
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(sideZoneWidth)
                            .background(
                                when {
                                    isSelectedForDelete -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                    entry.isChecked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else -> Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CheckboxGlyph(
                            checked = if (isDeleteMode) isSelectedForDelete else entry.isChecked,
                            color = when {
                                isSelectedForDelete -> MaterialTheme.colorScheme.error
                                entry.isChecked -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            }
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight(0.6f)
                                .width(1.dp)
                                .background(
                                    when {
                                        isSelectedForDelete -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                        entry.isChecked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    }
                                )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        ClickableLinksText(
                            text = entry.text,
                            fontSize = 16,
                            fontWeight = if (entry.isImportant && !entry.isChecked) FontWeight.SemiBold else FontWeight.Normal,
                            textColor = if (entry.isChecked && !isDeleteMode) {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.50f)
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            linkColor = MaterialTheme.colorScheme.primary,
                            textDecoration = if (entry.isChecked && !isDeleteMode) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            },
                            onNonLinkClick = { onToggleCheck(!entry.isChecked) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(sideZoneWidth)
                            .background(
                                if (entry.isImportant && !entry.isChecked) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                } else {
                                    Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight(0.6f)
                                .width(1.dp)
                                .background(
                                    if (entry.isImportant && !entry.isChecked) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    }
                                )
                        )

                        ImportantGlyph(
                            isActive = entry.isImportant,
                            color = if (entry.isImportant) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            }
                        )
                    }
                }
            }
        }
    }
}
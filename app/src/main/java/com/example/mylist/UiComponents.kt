package com.example.mylist

import androidx.compose.ui.layout.LayoutCoordinates
import android.graphics.Typeface
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ==========================================
// ДВИЖОК СВОБОДНОГО ПЕРЕТАСКИВАНИЯ (БЕЗ ВЫЛЕТА ЗА ВЕРХНИЙ КРАЙ)
// ==========================================

@Composable
fun Modifier.bounceClick(scaleDown: Float = 0.95f): Modifier {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    isPressed = event.changes.any { it.pressed }
                }
            }
        }
}

class LazyGridDragAndDropState(
    val gridState: LazyGridState,
    private val onMove: (fromId: Int, toId: Int) -> Unit
) {
    var draggedKey by mutableStateOf<Any?>(null)
        private set
    var dragStartItemOffsetX by mutableFloatStateOf(0f)
        private set
    var dragStartItemOffsetY by mutableFloatStateOf(0f)
        private set
    var desiredVisualX by mutableFloatStateOf(0f)
        private set
    var desiredVisualY by mutableFloatStateOf(0f)
        private set
    var draggedItemSize by mutableStateOf(IntSize.Zero)
        private set
    var pendingRestoreIndex by mutableStateOf<Int?>(null)
        private set
    var pendingRestoreOffset by mutableIntStateOf(0)
        private set
    private var lastSwapTimeMs = 0L

    fun startDrag(key: Any): Boolean {
        val itemInfo = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
            ?: return false
        draggedKey = key
        dragStartItemOffsetX = itemInfo.offset.x.toFloat()
        dragStartItemOffsetY = itemInfo.offset.y.toFloat()
        desiredVisualX = dragStartItemOffsetX
        desiredVisualY = dragStartItemOffsetY
        draggedItemSize = itemInfo.size
        lastSwapTimeMs = 0L
        return true
    }

    fun onDrag(totalDeltaFromStart: Offset) {
        if (draggedKey == null) return
        desiredVisualX = dragStartItemOffsetX + totalDeltaFromStart.x
        desiredVisualY = dragStartItemOffsetY + totalDeltaFromStart.y
        checkForSwap()
    }

    fun applyPendingScrollRestore() {
        val idx = pendingRestoreIndex
        if (idx != null) {
            val off = pendingRestoreOffset
            pendingRestoreIndex = null
            pendingRestoreOffset = 0
            gridState.requestScrollToItem(idx, off)
        }
    }

    private fun currentVisualOffsetFor(key: Any): Offset {
        if (draggedKey != key) return Offset.Zero
        val viewportWidth = gridState.layoutInfo.viewportSize.width.toFloat()
        val viewportHeight = gridState.layoutInfo.viewportEndOffset.toFloat()
        val maxX = (viewportWidth - draggedItemSize.width).coerceAtLeast(0f)
        val maxY = (viewportHeight - draggedItemSize.height).coerceAtLeast(0f)
        return Offset(
            x = desiredVisualX.coerceIn(0f, maxX),
            y = desiredVisualY.coerceIn(0f, maxY)
        )
    }

    fun checkForSwap() {
        val currentKey = draggedKey as? Int ?: return
        val now = System.currentTimeMillis()
        if (now - lastSwapTimeMs < 65L) return

        val visibleItems = gridState.layoutInfo.visibleItemsInfo
        val currentInfo = visibleItems.firstOrNull { it.key == currentKey } ?: return
        val visual = currentVisualOffsetFor(currentKey)
        val centerX = visual.x + draggedItemSize.width / 2f
        val probeY = if (desiredVisualY <= 0f) {
            draggedItemSize.height * 0.25f
        } else {
            visual.y + draggedItemSize.height / 2f
        }

        val targetItem = visibleItems.firstOrNull { item ->
            val itemKey = item.key as? Int
            val inColumn = centerX >= item.offset.x && centerX <= item.offset.x + item.size.width
            val inRow = probeY >= item.offset.y && probeY <= item.offset.y + item.size.height
            val validDirection = if (desiredVisualY <= 0f) {
                item.index < currentInfo.index && item.offset.y + item.size.height * 0.55f >= 0f
            } else {
                true
            }
            itemKey != null && itemKey != currentKey && inColumn && inRow && validDirection
        }

        if (targetItem != null) {
            val targetKey = targetItem.key as Int
            val firstIndex = gridState.firstVisibleItemIndex
            val firstOffset = gridState.firstVisibleItemScrollOffset
            if (currentInfo.index <= firstIndex + 1 || targetItem.index <= firstIndex + 1) {
                pendingRestoreIndex = firstIndex
                pendingRestoreOffset = firstOffset.coerceAtMost((draggedItemSize.height * 0.4f).toInt())
            }
            lastSwapTimeMs = now
            onMove(currentKey, targetKey)
        }
    }

    fun endDrag() {
        draggedKey = null
        desiredVisualX = 0f
        desiredVisualY = 0f
        pendingRestoreIndex = null
        pendingRestoreOffset = 0
    }

    fun currentTranslationFor(key: Any): Offset {
        if (draggedKey != key) return Offset.Zero
        val currentInfo = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
            ?: return Offset.Zero
        val visual = currentVisualOffsetFor(key)
        return Offset(
            x = visual.x - currentInfo.offset.x,
            y = visual.y - currentInfo.offset.y
        )
    }
}

@Composable
fun rememberLazyGridDragAndDropState(
    gridState: LazyGridState,
    onMove: (fromId: Int, toId: Int) -> Unit
): LazyGridDragAndDropState {
    val currentOnMove by rememberUpdatedState(onMove)
    val state = remember(gridState) {
        LazyGridDragAndDropState(gridState) { fromId, toId ->
            currentOnMove(fromId, toId)
        }
    }

    val restoreIdx = state.pendingRestoreIndex
    SideEffect {
        if (restoreIdx != null) {
            state.applyPendingScrollRestore()
        }
    }

    LaunchedEffect(state.draggedKey) {
        if (state.draggedKey == null) return@LaunchedEffect
        while (state.draggedKey != null) {
            val viewportHeight = gridState.layoutInfo.viewportEndOffset.toFloat()
            val rawCenterY = state.desiredVisualY + state.draggedItemSize.height / 2f
            val edgeZone = 130f
            val scrollStep = when {
                rawCenterY < edgeZone && gridState.canScrollBackward -> {
                    val intensity = ((edgeZone - rawCenterY) / edgeZone).coerceIn(0.15f, 1.4f)
                    -(intensity * 20f)
                }
                rawCenterY > viewportHeight - edgeZone && gridState.canScrollForward -> {
                    val intensity = ((rawCenterY - (viewportHeight - edgeZone)) / edgeZone).coerceIn(0.15f, 1.4f)
                    intensity * 20f
                }
                else -> 0f
            }
            if (scrollStep != 0f) {
                gridState.scrollBy(scrollStep)
                state.checkForSwap()
            }
            delay(16)
        }
    }

    return state
}

class LazyListDragAndDropState(
    val listState: LazyListState,
    private val onMove: (fromId: Int, toId: Int) -> Unit
) {
    var draggedKey by mutableStateOf<Any?>(null)
        private set
    var dragStartItemOffsetY by mutableFloatStateOf(0f)
        private set
    var desiredVisualX by mutableFloatStateOf(0f)
        private set
    var desiredVisualY by mutableFloatStateOf(0f)
        private set
    var draggedItemSizeY by mutableIntStateOf(0)
        private set
    var pendingRestoreIndex by mutableStateOf<Int?>(null)
        private set
    var pendingRestoreOffset by mutableIntStateOf(0)
        private set
    private var lastSwapTimeMs = 0L

    fun startDrag(key: Any): Boolean {
        val itemInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
            ?: return false
        draggedKey = key
        dragStartItemOffsetY = itemInfo.offset.toFloat()
        desiredVisualX = 0f
        desiredVisualY = dragStartItemOffsetY
        draggedItemSizeY = itemInfo.size
        lastSwapTimeMs = 0L
        return true
    }

    fun onDrag(totalDeltaFromStart: Offset) {
        if (draggedKey == null) return
        desiredVisualX = totalDeltaFromStart.x
        desiredVisualY = dragStartItemOffsetY + totalDeltaFromStart.y
        checkForSwap()
    }

    fun applyPendingScrollRestore() {
        val idx = pendingRestoreIndex
        if (idx != null) {
            val off = pendingRestoreOffset
            pendingRestoreIndex = null
            pendingRestoreOffset = 0
            listState.requestScrollToItem(idx, off)
        }
    }

    private fun currentVisualOffsetFor(key: Any): Offset {
        if (draggedKey != key) return Offset.Zero
        val viewportHeight = listState.layoutInfo.viewportEndOffset.toFloat()
        val maxTop = (viewportHeight - draggedItemSizeY).coerceAtLeast(0f)
        return Offset(
            x = desiredVisualX,
            y = desiredVisualY.coerceIn(0f, maxTop)
        )
    }

    fun checkForSwap() {
        val currentKey = draggedKey as? Int ?: return
        val now = System.currentTimeMillis()
        if (now - lastSwapTimeMs < 60L) return

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val currentInfo = visibleItems.firstOrNull { it.key == currentKey } ?: return
        val rawCenterY = desiredVisualY + draggedItemSizeY / 2f

        val targetItem = if (desiredVisualY <= 0f || rawCenterY < currentInfo.offset + currentInfo.size / 2f) {
            visibleItems
                .filter { item ->
                    val itemKey = item.key as? Int
                    itemKey != null &&
                            item.index < currentInfo.index &&
                            item.offset + item.size * 0.55f >= 0f &&
                            (desiredVisualY <= 0f || rawCenterY <= item.offset + item.size * 0.65f)
                }
                .minByOrNull { it.index }
        } else {
            visibleItems
                .filter { item ->
                    val itemKey = item.key as? Int
                    itemKey != null &&
                            item.index > currentInfo.index &&
                            rawCenterY >= item.offset + item.size * 0.35f
                }
                .maxByOrNull { it.index }
        }

        if (targetItem != null) {
            val targetKey = targetItem.key as Int
            val firstIndex = listState.firstVisibleItemIndex
            val firstOffset = listState.firstVisibleItemScrollOffset
            if (currentInfo.index == firstIndex || targetItem.index == firstIndex) {
                pendingRestoreIndex = firstIndex
                pendingRestoreOffset = firstOffset.coerceAtMost((draggedItemSizeY * 0.4f).toInt())
            }
            lastSwapTimeMs = now
            onMove(currentKey, targetKey)
        }
    }

    fun endDrag() {
        draggedKey = null
        desiredVisualX = 0f
        desiredVisualY = 0f
        pendingRestoreIndex = null
        pendingRestoreOffset = 0
    }

    fun currentTranslationFor(key: Any): Offset {
        if (draggedKey != key) return Offset.Zero
        val currentInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
            ?: return Offset.Zero
        val visual = currentVisualOffsetFor(key)
        return Offset(
            x = visual.x,
            y = visual.y - currentInfo.offset
        )
    }
}

@Composable
fun rememberLazyListDragAndDropState(
    listState: LazyListState,
    onMove: (fromId: Int, toId: Int) -> Unit
): LazyListDragAndDropState {
    val currentOnMove by rememberUpdatedState(onMove)
    val state = remember(listState) {
        LazyListDragAndDropState(listState) { fromId, toId ->
            currentOnMove(fromId, toId)
        }
    }

    val restoreIdx = state.pendingRestoreIndex
    SideEffect {
        if (restoreIdx != null) {
            state.applyPendingScrollRestore()
        }
    }

    LaunchedEffect(state.draggedKey) {
        if (state.draggedKey == null) return@LaunchedEffect
        while (state.draggedKey != null) {
            val viewportHeight = listState.layoutInfo.viewportEndOffset.toFloat()
            val rawCenterY = state.desiredVisualY + state.draggedItemSizeY / 2f
            val edgeZone = 130f
            val scrollStep = when {
                rawCenterY < edgeZone && listState.canScrollBackward -> {
                    val intensity = ((edgeZone - rawCenterY) / edgeZone).coerceIn(0.15f, 1.4f)
                    -(intensity * 22f)
                }
                rawCenterY > viewportHeight - edgeZone && listState.canScrollForward -> {
                    val intensity = ((rawCenterY - (viewportHeight - edgeZone)) / edgeZone).coerceIn(0.15f, 1.4f)
                    intensity * 22f
                }
                else -> 0f
            }
            if (scrollStep != 0f) {
                listState.scrollBy(scrollStep)
                state.checkForSwap()
            }
            delay(16)
        }
    }

    return state
}

@Composable
fun Modifier.freeDragAndHoldGesture(
    key: Any,
    rightEdgeZoneWidth: Dp = 0.dp,
    onRightEdgeClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongPressMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onStartDrag: () -> Boolean,
    onDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit
): Modifier {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnRightEdgeClick by rememberUpdatedState(onRightEdgeClick)
    val currentOnMenu by rememberUpdatedState(onLongPressMenu)
    val currentOnDismissMenu by rememberUpdatedState(onDismissMenu)
    val currentOnStartDrag by rememberUpdatedState(onStartDrag)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnEndDrag by rememberUpdatedState(onEndDrag)

    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    return this
        .onGloballyPositioned { itemCoords = it }
        .pointerInput(key, rightEdgeZoneWidth) {
            val touchSlop = viewConfiguration.touchSlop
            val rightZonePx = rightEdgeZoneWidth.toPx()

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val startRootPos = itemCoords?.takeIf { it.isAttached }?.localToRoot(down.position)
                    ?: down.position
                var isScrolledBeforeHold = false
                var isPickedUp = false
                var hasDragged = false
                var menuOpened = false

                val holdJob = scope.launch {
                    delay(280)
                    if (!isScrolledBeforeHold) {
                        isPickedUp = currentOnStartDrag()
                        if (isPickedUp) {
                            AppHaptics.heavy(context)
                        }
                        delay(260)
                        if (isPickedUp && !hasDragged) {
                            menuOpened = true
                            currentOnMenu()
                        }
                    }
                }

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break

                        if (!change.pressed) {
                            holdJob.cancel()
                            if (!isPickedUp && !isScrolledBeforeHold) {
                                if (currentOnRightEdgeClick != null &&
                                    rightZonePx > 0f &&
                                    down.position.x >= size.width - rightZonePx
                                ) {
                                    AppHaptics.tick(context)
                                    currentOnRightEdgeClick?.invoke()
                                } else {
                                    currentOnClick()
                                }
                            } else if (isPickedUp) {
                                if (!hasDragged && !menuOpened) {
                                    currentOnMenu()
                                }
                                currentOnEndDrag()
                            }
                            break
                        }

                        val currentRootPos = itemCoords?.takeIf { it.isAttached }?.localToRoot(change.position)
                            ?: change.position
                        val totalDeltaFromStart = currentRootPos - startRootPos

                        if (!isPickedUp) {
                            if (totalDeltaFromStart.getDistance() > touchSlop) {
                                isScrolledBeforeHold = true
                                holdJob.cancel()
                            }
                        } else {
                            change.consume()
                            if (!hasDragged) {
                                if (totalDeltaFromStart.getDistance() > touchSlop * 0.45f) {
                                    hasDragged = true
                                    if (menuOpened) {
                                        menuOpened = false
                                        currentOnDismissMenu()
                                    }
                                    currentOnDrag(totalDeltaFromStart)
                                }
                            } else {
                                currentOnDrag(totalDeltaFromStart)
                            }
                        }
                    }
                } finally {
                    holdJob.cancel()
                    if (isPickedUp) {
                        currentOnEndDrag()
                    }
                }
            }
        }
}

// ==========================================
// ТЕКСТ С ПОДСВЕТКОЙ И ОТКРЫТИЕМ ИНТЕРНЕТ-ССЫЛОК
// ==========================================

@Composable
fun ClickableLinksText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: Int = 15,
    fontWeight: FontWeight = FontWeight.Normal,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    maxLines: Int = Int.MAX_VALUE,
    textDecoration: TextDecoration = TextDecoration.None,
    onNonLinkClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val urlSpans = remember(text) { detectUrlsInText(text) }

    val annotated = remember(text, urlSpans, textColor, linkColor, textDecoration) {
        buildAnnotatedString {
            append(text)
            addStyle(
                style = SpanStyle(
                    color = textColor,
                    fontWeight = fontWeight,
                    textDecoration = textDecoration
                ),
                start = 0,
                end = text.length
            )
            urlSpans.forEach { span ->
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

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = annotated,
        fontSize = fontSize.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layoutResult = it },
        modifier = modifier.pointerInput(annotated, onNonLinkClick) {
            detectTapGestures { pos ->
                val layout = layoutResult ?: return@detectTapGestures
                val offset = layout.getOffsetForPosition(pos)
                val hit = annotated.getStringAnnotations(tag = "URL", start = offset, end = offset)
                    .firstOrNull()
                if (hit != null) {
                    openWebLink(context, hit.item)
                } else {
                    onNonLinkClick?.invoke()
                }
            }
        }
    )
}

// ==========================================
// ПЛАВАЮЩАЯ КНОПКА ПРОКРУТКИ В САМЫЙ НИЗ СПИСКА
// ==========================================

@Composable
fun rememberScrollDownTrigger(listState: LazyListState): Boolean {
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }

    val firstIndex = listState.firstVisibleItemIndex
    val firstOffset = listState.firstVisibleItemScrollOffset
    val canForward = listState.canScrollForward

    LaunchedEffect(firstIndex, firstOffset, canForward) {
        if (!canForward) {
            visible = false
        } else {
            val movedDown = firstIndex > prevIndex ||
                    (firstIndex == prevIndex && firstOffset > prevOffset + 10)
            val movedUp = firstIndex < prevIndex ||
                    (firstIndex == prevIndex && firstOffset < prevOffset - 10)

            if (movedDown) {
                visible = true
            } else if (movedUp) {
                visible = false
            }
        }
        prevIndex = firstIndex
        prevOffset = firstOffset
    }

    return visible && canForward
}

@Composable
fun rememberGridScrollDownTrigger(gridState: LazyGridState): Boolean {
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }

    val firstIndex = gridState.firstVisibleItemIndex
    val firstOffset = gridState.firstVisibleItemScrollOffset
    val canForward = gridState.canScrollForward

    LaunchedEffect(firstIndex, firstOffset, canForward) {
        if (!canForward) {
            visible = false
        } else {
            val movedDown = firstIndex > prevIndex ||
                    (firstIndex == prevIndex && firstOffset > prevOffset + 10)
            val movedUp = firstIndex < prevIndex ||
                    (firstIndex == prevIndex && firstOffset < prevOffset - 10)

            if (movedDown) {
                visible = true
            } else if (movedUp) {
                visible = false
            }
        }
        prevIndex = firstIndex
        prevOffset = firstOffset
    }

    return visible && canForward
}

@Composable
fun rememberNoteScrollDownTrigger(scrollState: ScrollState): Boolean {
    var prevValue by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }

    val current = scrollState.value
    val canForward = scrollState.canScrollForward

    LaunchedEffect(current, canForward) {
        if (!canForward) {
            visible = false
        } else {
            if (current > prevValue + 12) {
                visible = true
            } else if (current < prevValue - 12) {
                visible = false
            }
        }
        prevValue = current
    }

    return visible && canForward
}

@Composable
fun ScrollToBottomFab(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
        exit = scaleOut() + fadeOut()
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            tonalElevation = 8.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)),
            modifier = Modifier
                .padding(bottom = 18.dp, end = 6.dp)
                .size(48.dp)
                .bounceClick(0.90f)
                .semantics { contentDescription = "Прокрутить в самый низ" }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                DownArrowGlyph(color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

// ==========================================
// ОПТИМИЗИРОВАННЫЙ ГЕНЕРАТОР 6 ДИНАМИЧЕСКИХ ФОНОВ
// ==========================================

@Composable
fun DynamicAppBackground(
    style: DynamicBackgroundStyle,
    palette: AppAccentPalette,
    isDark: Boolean
) {
    val primaryAccent = if (isDark) palette.primaryDark else palette.primaryLight
    val secondaryAccent = if (isDark) palette.secondaryDark else palette.secondaryLight
    val glowAccent = if (isDark) palette.glowDark else palette.glowLight

    if (style == DynamicBackgroundStyle.MINIMAL) {
        val alphaMul = if (isDark) 0.14f else 0.10f
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = alphaMul),
                        Color.Transparent,
                        secondaryAccent.copy(alpha = alphaMul * 0.6f)
                    )
                )
            )
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "bgTransition")
    val phaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val secondaryPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "secondaryPhase"
    )

    val reusableWavePath = remember { Path() }
    val nodeX = remember { FloatArray(14) }
    val nodeY = remember { FloatArray(14) }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val phase = phaseState.value
        val secondaryPhase = secondaryPhaseState.value
        val w = size.width
        val h = size.height

        when (style) {
            DynamicBackgroundStyle.AURORA -> {
                val orb1 = Offset(
                    x = w * (0.25f + 0.22f * cos(phase)),
                    y = h * (0.22f + 0.14f * sin(phase))
                )
                val orb2 = Offset(
                    x = w * (0.78f + 0.18f * sin(secondaryPhase)),
                    y = h * (0.52f + 0.18f * cos(secondaryPhase))
                )
                val orb3 = Offset(
                    x = w * (0.35f + 0.25f * sin(phase + 1.4f)),
                    y = h * (0.82f + 0.12f * cos(secondaryPhase + 0.9f))
                )

                val alphaMul = if (isDark) 0.24f else 0.18f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryAccent.copy(alpha = alphaMul), Color.Transparent),
                        center = orb1,
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = orb1
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryAccent.copy(alpha = alphaMul * 0.85f), Color.Transparent),
                        center = orb2,
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = orb2
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowAccent.copy(alpha = alphaMul * 0.9f), Color.Transparent),
                        center = orb3,
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = orb3
                )
            }

            DynamicBackgroundStyle.CONSTELLATION -> {
                val nodeCount = 14
                for (idx in 0 until nodeCount) {
                    val seed = idx * 1.37f
                    nodeX[idx] = w * (0.1f + 0.8f * ((sin(phase * 0.7f + seed) + 1f) / 2f))
                    nodeY[idx] = h * (0.08f + 0.84f * ((cos(secondaryPhase * 0.8f + seed * 1.7f) + 1f) / 2f))
                }

                val maxDist = w * 0.42f
                val baseAlpha = if (isDark) 0.26f else 0.20f

                for (i in 0 until nodeCount) {
                    for (j in i + 1 until nodeCount) {
                        val dx = nodeX[i] - nodeX[j]
                        val dy = nodeY[i] - nodeY[j]
                        val dist = hypot(dx, dy)
                        if (dist < maxDist) {
                            val lineAlpha = (1f - dist / maxDist) * baseAlpha
                            drawLine(
                                color = primaryAccent.copy(alpha = lineAlpha),
                                start = Offset(nodeX[i], nodeY[i]),
                                end = Offset(nodeX[j], nodeY[j]),
                                strokeWidth = 1.5f
                            )
                        }
                    }
                }

                for (idx in 0 until nodeCount) {
                    val pt = Offset(nodeX[idx], nodeY[idx])
                    val dotColor = if (idx % 2 == 0) primaryAccent else secondaryAccent
                    drawCircle(
                        color = dotColor.copy(alpha = baseAlpha * 1.4f),
                        radius = 4.5f,
                        center = pt
                    )
                    drawCircle(
                        color = dotColor.copy(alpha = baseAlpha * 0.4f),
                        radius = 12f,
                        center = pt
                    )
                }
            }

            DynamicBackgroundStyle.WAVES -> {
                val waveCount = 5
                val baseAlpha = if (isDark) 0.18f else 0.14f

                for (i in 0 until waveCount) {
                    reusableWavePath.reset()
                    val yOffset = h * (0.18f + i * 0.16f)
                    val amplitude = h * (0.035f + i * 0.006f)
                    val freq = 1.6f + i * 0.35f
                    val waveShift = phase + i * 0.8f

                    val steps = 36
                    for (s in 0..steps) {
                        val ratio = s.toFloat() / steps
                        val x = w * ratio
                        val y = yOffset + sin(ratio * freq * PI.toFloat() + waveShift) * amplitude
                        if (s == 0) reusableWavePath.moveTo(x, y) else reusableWavePath.lineTo(x, y)
                    }

                    val strokeColor = if (i % 2 == 0) primaryAccent else secondaryAccent
                    drawPath(
                        path = reusableWavePath,
                        color = strokeColor.copy(alpha = baseAlpha),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    )
                }
            }

            DynamicBackgroundStyle.CYBER_PULSE -> {
                val baseAlpha = if (isDark) 0.22f else 0.16f
                val center = Offset(
                    x = w * (0.5f + 0.08f * cos(secondaryPhase)),
                    y = h * (0.45f + 0.08f * sin(secondaryPhase))
                )
                val maxRadius = hypot(w, h) * 0.65f
                val ringCount = 5
                val progress = (phase / (2f * PI.toFloat())).coerceIn(0f, 1f)

                for (r in 0 until ringCount) {
                    val ringProgress = (progress + r.toFloat() / ringCount) % 1f
                    val radius = maxRadius * ringProgress
                    val alpha = (1f - ringProgress) * baseAlpha
                    val color = if (r % 2 == 0) primaryAccent else secondaryAccent
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.2f)
                    )
                }

                val scanY = h * ((sin(phase) + 1f) / 2f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            secondaryAccent.copy(alpha = baseAlpha * 1.2f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, scanY),
                    end = Offset(w, scanY),
                    strokeWidth = 3f
                )
            }

            DynamicBackgroundStyle.STARDUST -> {
                val baseAlpha = if (isDark) 0.28f else 0.20f
                val particleCount = 18
                val normPhase = phase / (2f * PI.toFloat())

                for (i in 0 until particleCount) {
                    val seed = i * 0.618f
                    val t = (normPhase * (1.2f + (i % 3) * 0.4f) + seed) % 1f
                    val startX = ((i * 97) % 100) / 100f * w
                    val x = (startX + t * w * 0.45f) % w
                    val y = t * h
                    val tailLen = 38f + (i % 4) * 18f
                    val color = when (i % 3) {
                        0 -> primaryAccent
                        1 -> secondaryAccent
                        else -> glowAccent
                    }

                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(color.copy(alpha = baseAlpha), Color.Transparent),
                            start = Offset(x, y),
                            end = Offset(x - tailLen * 0.45f, y - tailLen)
                        ),
                        start = Offset(x, y),
                        end = Offset(x - tailLen * 0.45f, y - tailLen),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = color.copy(alpha = baseAlpha * 1.3f),
                        radius = 3.2f,
                        center = Offset(x, y)
                    )
                }
            }

            DynamicBackgroundStyle.MINIMAL -> {}
        }
    }
}

// ==========================================
// КАСТОМНОЕ АНИМИРОВАННОЕ ДИАЛОГОВОЕ ОКНО
// ==========================================

@Composable
fun AnimatedGlassDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val enterScale = remember { Animatable(0.86f) }
    val enterAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enterAlpha.animateTo(1f, animationSpec = tween(180))
    }
    LaunchedEffect(Unit) {
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                    alpha = enterAlpha.value
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = UiSkeletonTokens.DialogMaxHeight),
                shape = RoundedCornerShape(UiSkeletonTokens.DialogCornerRadius),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 10.dp,
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    )
                )
            ) {
                Box(modifier = Modifier.padding(UiSkeletonTokens.DialogPadding)) {
                    content()
                }
            }
        }
    }
}

// ==========================================
// ОБЩИЕ ЭЛЕМЕНТЫ СПИСКОВ И НАВИГАЦИИ
// ==========================================

@Composable
fun SearchFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiSkeletonTokens.SearchBarHeight),
        shape = RoundedCornerShape(UiSkeletonTokens.SearchBarCornerRadius),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(
            UiSkeletonTokens.BorderWidthActive,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SearchGlyph(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Поиск по названию...",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            if (query.isNotEmpty()) {
                Surface(
                    onClick = { onQueryChange("") },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("✕", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            } else {
                TextButton(
                    onClick = onClose,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("Скрыть", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun EmptyFilterResultCard(onResetFilters: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(
            UiSkeletonTokens.BorderWidthStandard,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Ничего не найдено",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "По выбранному фильтру или поисковому запросу нет записей.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = onResetFilters) {
                Text("Сбросить фильтры", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun InlineCategoryDropdownSelector(
    selectedCategory: String,
    availableCategories: List<String>,
    onCategorySelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    var boxWidthPx by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { boxWidthPx = it.size.width }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
                .clickable { expanded = true },
            shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                UiSkeletonTokens.BorderWidthStandard,
                MaterialTheme.colorScheme.outline
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Категория",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedCategory,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (expanded) "▲" else "▼",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (expanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { expanded = false },
                offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                modifier = if (boxWidthPx > 0) {
                    Modifier
                        .width(with(density) { boxWidthPx.toDp() })
                        .heightIn(max = 260.dp)
                } else {
                    Modifier.heightIn(max = 260.dp)
                }
            ) {
                availableCategories.forEach { cat ->
                    val isSelected = cat == selectedCategory
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cat,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (isSelected) {
                                    Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        },
                        onClick = {
                            onCategorySelected(cat)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CategorySelectionDialog(
    currentCategory: String,
    categories: List<String>,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedGlassDialog(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Выберите категорию",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            LazyColumn(
                modifier = Modifier.heightIn(max = UiSkeletonTokens.DropdownMaxHeight),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(categories) { category ->
                    val isSelected = category == currentCategory
                    Surface(
                        onClick = { onSelectCategory(category) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = category,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (isSelected) {
                                Text(
                                    text = "✓",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Отмена")
                }
            }
        }
    }
}

@Composable
fun AddFixedCellButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiSkeletonTokens.ListCellHeight)
            .bounceClick(0.96f)
            .clip(RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(UiSkeletonTokens.ListCellCornerRadius),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.primary,
        border = BorderStroke(
            UiSkeletonTokens.BorderWidthActive,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            PlusGlyph(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
                strokeFactor = 3.4f
            )
        }
    }
}

@Composable
fun TopNavigationBar(
    title: String,
    isBrandTitle: Boolean,
    isSettingsOpen: Boolean,
    showFilterAndSearch: Boolean,
    showColorFilter: Boolean,
    isSearchActive: Boolean,
    onToggleSearch: () -> Unit,
    activeFilter: String,
    activeColorFilter: CinemaCellColor?,
    filterOptions: List<String>,
    onSelectFilter: (String) -> Unit,
    onSelectColorFilter: (CinemaCellColor?) -> Unit,
    showNoteEditButton: Boolean = false,
    isNoteEditActive: Boolean = false,
    onToggleNoteEdit: () -> Unit = {},
    showTrashButton: Boolean = false,
    isTrashHighlighted: Boolean = false,
    onTrashClick: () -> Unit = {},
    showUncheckAllButton: Boolean = false,
    onUncheckAllClick: () -> Unit = {},
    onHomeClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }

    val gearRotation by animateFloatAsState(
        targetValue = if (isSettingsOpen || showMenu) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gearRotation"
    )

    val strictBrandFont = remember {
        FontFamily(Typeface.create("sans-serif-black", Typeface.BOLD))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiSkeletonTokens.TopBarHeight)
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            horizontalArrangement = Arrangement.spacedBy(UiSkeletonTokens.NavButtonSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularNavigationButton(
                contentDescription = "Домой",
                onClick = onHomeClick
            ) {
                HomeGlyph(color = MaterialTheme.colorScheme.onSurface)
            }

            AnimatedVisibility(
                visible = showNoteEditButton,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                CircularNavigationButton(
                    contentDescription = "Редактировать заметку",
                    isHighlighted = isNoteEditActive,
                    onClick = onToggleNoteEdit
                ) {
                    EditGlyph(
                        color = if (isNoteEditActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showFilterAndSearch,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                CircularNavigationButton(
                    contentDescription = "Поиск по списку",
                    isHighlighted = isSearchActive,
                    onClick = onToggleSearch
                ) {
                    SearchGlyph(
                        color = if (isSearchActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showUncheckAllButton,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                CircularNavigationButton(
                    contentDescription = "Снять все отметки",
                    onClick = onUncheckAllClick
                ) {
                    UncheckAllGlyph(color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        AnimatedContent(
            targetState = title to isBrandTitle,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 104.dp),
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 1.05f))
            },
            label = "topBarTitleAnim"
        ) { (currentTitle, brandMode) ->
            if (brandMode) {
                Text(
                    text = currentTitle,
                    fontFamily = strictBrandFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 21.sp,
                    letterSpacing = 4.2.sp,
                    style = TextStyle(
                        textGeometricTransform = TextGeometricTransform(scaleX = 1.12f)
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = currentTitle,
                    fontFamily = strictBrandFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(UiSkeletonTokens.NavButtonSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = showTrashButton,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                CircularNavigationButton(
                    contentDescription = "Очистить или удалить",
                    isHighlighted = isTrashHighlighted,
                    onClick = onTrashClick
                ) {
                    TrashGlyph(
                        color = if (isTrashHighlighted) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showFilterAndSearch,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                val isFiltered = activeFilter != ALL_CATEGORIES_FILTER || activeColorFilter != null
                Box {
                    CircularNavigationButton(
                        contentDescription = "Фильтр",
                        isHighlighted = isFiltered,
                        onClick = { showFilterMenu = true }
                    ) {
                        FilterGlyph(
                            color = if (isFiltered) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }

                    if (showFilterMenu) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { showFilterMenu = false },
                            offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                            shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                            modifier = Modifier
                                .width(UiSkeletonTokens.FilterDropdownWidth)
                                .heightIn(max = UiSkeletonTokens.DropdownMaxHeight)
                        ) {
                            if (showColorFilter) {
                                Text(
                                    text = "Фильтр по цвету",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val allColorsSelected = activeColorFilter == null
                                    Surface(
                                        onClick = {
                                            onSelectColorFilter(null)
                                            showFilterMenu = false
                                        },
                                        shape = CircleShape,
                                        color = if (allColorsSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = BorderStroke(
                                            width = if (allColorsSelected) 2.dp else 1.dp,
                                            color = if (allColorsSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Все",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    CinemaCellColor.entries.forEach { cellColor ->
                                        val isColorSelected = activeColorFilter == cellColor
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(cellColor.backgroundColor)
                                                .border(
                                                    width = if (isColorSelected) 2.5.dp else 1.dp,
                                                    color = if (isColorSelected) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        Color.Gray.copy(alpha = 0.5f)
                                                    },
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    onSelectColorFilter(
                                                        if (isColorSelected) null else cellColor
                                                    )
                                                    showFilterMenu = false
                                                }
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }

                            Text(
                                text = "Фильтр по категории",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            filterOptions.forEach { category ->
                                val isSelected = category == activeFilter
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = category,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSelected) {
                                                Text(
                                                    text = "✓",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showFilterMenu = false
                                        onSelectFilter(category)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Box {
                CircularNavigationButton(
                    contentDescription = "Меню и настройки",
                    isHighlighted = isSettingsOpen,
                    onClick = { showMenu = true }
                ) {
                    Box(modifier = Modifier.graphicsLayer { rotationZ = gearRotation }) {
                        SettingsGlyph(
                            color = if (isSettingsOpen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                if (showMenu) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { showMenu = false },
                        offset = DpOffset(0.dp, UiSkeletonTokens.DropdownVerticalOffset),
                        shape = RoundedCornerShape(UiSkeletonTokens.DropdownCornerRadius),
                        modifier = Modifier.widthIn(min = UiSkeletonTokens.ContextMenuMinWidth)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Настройки", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showMenu = false
                                onSettingsClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("О приложении", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showMenu = false
                                onAboutClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CircularNavigationButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(UiSkeletonTokens.NavButtonSize)
            .bounceClick(0.90f)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (isHighlighted) UiSkeletonTokens.BorderWidthActive else UiSkeletonTokens.BorderWidthStandard,
            color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

// ==========================================
// ВЕКТОРНЫЕ ИКОНКИ (Canvas)
// ==========================================

@Composable
fun HomeGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit

        val roof = Path().apply {
            moveTo(3f * unit, 11f * unit)
            lineTo(12f * unit, 3.5f * unit)
            lineTo(21f * unit, 11f * unit)
        }
        val body = Path().apply {
            moveTo(6f * unit, 9.5f * unit)
            lineTo(6f * unit, 20.5f * unit)
            lineTo(18f * unit, 20.5f * unit)
            lineTo(18f * unit, 9.5f * unit)
        }
        val door = Path().apply {
            moveTo(10f * unit, 20.5f * unit)
            lineTo(10f * unit, 14.5f * unit)
            lineTo(14f * unit, 14.5f * unit)
            lineTo(14f * unit, 20.5f * unit)
        }

        drawPath(
            path = roof,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = body,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = door,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun DownArrowGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 2.2f * unit

        drawLine(
            color = color,
            start = Offset(12f * unit, 4.5f * unit),
            end = Offset(12f * unit, 17.5f * unit),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val chevron = Path().apply {
            moveTo(6.5f * unit, 12.5f * unit)
            lineTo(12f * unit, 18f * unit)
            lineTo(17.5f * unit, 12.5f * unit)
        }
        drawPath(
            path = chevron,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawLine(
            color = color,
            start = Offset(6.5f * unit, 20.5f * unit),
            end = Offset(17.5f * unit, 20.5f * unit),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ImportantGlyph(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val unit = size.minDimension / 24f
        val strokeWidth = if (isActive) 2.2f * unit else 1.8f * unit

        val diamond = Path().apply {
            moveTo(12f * unit, 2.2f * unit)
            lineTo(21.8f * unit, 12f * unit)
            lineTo(12f * unit, 21.8f * unit)
            lineTo(2.2f * unit, 12f * unit)
            close()
        }

        if (isActive) {
            drawPath(
                path = diamond,
                color = color.copy(alpha = 0.18f),
                style = Fill
            )
        }

        drawPath(
            path = diamond,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawLine(
            color = color,
            start = Offset(12f * unit, 7.2f * unit),
            end = Offset(12f * unit, 13.2f * unit),
            strokeWidth = strokeWidth * 1.1f,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = color,
            radius = 1.35f * unit,
            center = Offset(12f * unit, 16.6f * unit)
        )
    }
}

@Composable
fun StarGlyph(
    filled: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerRadius = size.minDimension * 0.46f
        val innerRadius = outerRadius * 0.42f

        val path = Path()
        for (i in 0 until 10) {
            val angle = -PI / 2.0 + i * PI / 5.0
            val r = if (i % 2 == 0) outerRadius else innerRadius
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        if (filled) {
            drawPath(path = path, color = color, style = Fill)
        } else {
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = size.minDimension * 0.09f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
fun CopyGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit

        drawRoundRect(
            color = color,
            topLeft = Offset(8.5f * unit, 8.5f * unit),
            size = Size(11f * unit, 12f * unit),
            cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit),
            style = Stroke(width = strokeWidth)
        )

        val backSheet = Path().apply {
            moveTo(15.5f * unit, 8.5f * unit)
            lineTo(15.5f * unit, 5.5f * unit)
            lineTo(5f * unit, 5.5f * unit)
            lineTo(5f * unit, 16.5f * unit)
            lineTo(8.5f * unit, 16.5f * unit)
        }
        drawPath(
            path = backSheet,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun PlusGlyph(
    color: Color,
    modifier: Modifier = Modifier,
    strokeFactor: Float = 3.4f
) {
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 24f
        val strokeWidth = strokeFactor * unit
        val center = size.minDimension / 2f
        val arm = 6.8f * unit

        drawLine(
            color = color,
            start = Offset(center - arm, center),
            end = Offset(center + arm, center),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(center, center - arm),
            end = Offset(center, center + arm),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SearchGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit

        drawCircle(
            color = color,
            radius = 6.5f * unit,
            center = Offset(10.5f * unit, 10.5f * unit),
            style = Stroke(width = strokeWidth)
        )

        drawLine(
            color = color,
            start = Offset(15.3f * unit, 15.3f * unit),
            end = Offset(20.2f * unit, 20.2f * unit),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun FilterGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit

        val funnel = Path().apply {
            moveTo(3.5f * unit, 5f * unit)
            lineTo(20.5f * unit, 5f * unit)
            lineTo(14f * unit, 12.5f * unit)
            lineTo(14f * unit, 19.5f * unit)
            lineTo(10f * unit, 17.5f * unit)
            lineTo(10f * unit, 12.5f * unit)
            close()
        }

        drawPath(
            path = funnel,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun SettingsGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val center = Offset(size.width / 2f, size.height / 2f)
        val strokeWidth = 1.8f * unit

        for (index in 0 until 8) {
            val angle = index * Math.PI / 4.0
            val innerRadius = 7.2f * unit
            val outerRadius = 10f * unit
            val start = Offset(
                x = center.x + cos(angle).toFloat() * innerRadius,
                y = center.y + sin(angle).toFloat() * innerRadius
            )
            val end = Offset(
                x = center.x + cos(angle).toFloat() * outerRadius,
                y = center.y + sin(angle).toFloat() * outerRadius
            )
            drawLine(
                color = color,
                start = start,
                end = end,
                strokeWidth = 2.5f * unit,
                cap = StrokeCap.Round
            )
        }

        drawCircle(
            color = color,
            radius = 6.8f * unit,
            center = center,
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = color,
            radius = 2.5f * unit,
            center = center,
            style = Stroke(width = strokeWidth)
        )
    }
}

@Composable
fun EyeGlyph(
    isOpen: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit
        val center = Offset(size.width / 2f, size.height / 2f)

        val eyePath = Path().apply {
            moveTo(2f * unit, 12f * unit)
            cubicTo(
                6f * unit, 5f * unit,
                18f * unit, 5f * unit,
                22f * unit, 12f * unit
            )
            cubicTo(
                18f * unit, 19f * unit,
                6f * unit, 19f * unit,
                2f * unit, 12f * unit
            )
            close()
        }

        drawPath(
            path = eyePath,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawCircle(
            color = color,
            radius = 3.5f * unit,
            center = center,
            style = if (isOpen) Fill else Stroke(width = strokeWidth)
        )

        if (!isOpen) {
            drawLine(
                color = color,
                start = Offset(4f * unit, 4f * unit),
                end = Offset(20f * unit, 20f * unit),
                strokeWidth = strokeWidth * 1.1f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun TrashGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit

        drawLine(
            color = color,
            start = Offset(4.5f * unit, 6.5f * unit),
            end = Offset(19.5f * unit, 6.5f * unit),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val handle = Path().apply {
            moveTo(9.5f * unit, 6.5f * unit)
            lineTo(9.5f * unit, 4.2f * unit)
            lineTo(14.5f * unit, 4.2f * unit)
            lineTo(14.5f * unit, 6.5f * unit)
        }
        drawPath(
            path = handle,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val body = Path().apply {
            moveTo(6.5f * unit, 6.5f * unit)
            lineTo(7.5f * unit, 20f * unit)
            lineTo(16.5f * unit, 20f * unit)
            lineTo(17.5f * unit, 6.5f * unit)
        }
        drawPath(
            path = body,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawLine(
            color = color,
            start = Offset(10.2f * unit, 10.2f * unit),
            end = Offset(10.5f * unit, 16.5f * unit),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(13.8f * unit, 10.2f * unit),
            end = Offset(13.5f * unit, 16.5f * unit),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

/** Минималистичная векторная иконка карандаша (режим редактирования в Заметках). */
@Composable
fun EditGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.9f * unit

        val body = Path().apply {
            moveTo(14.5f * unit, 4.5f * unit)
            lineTo(19.5f * unit, 9.5f * unit)
            lineTo(8.5f * unit, 20.5f * unit)
            lineTo(4.2f * unit, 20.8f * unit)
            lineTo(4.5f * unit, 16.5f * unit)
            close()
        }
        drawPath(
            path = body,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawLine(
            color = color,
            start = Offset(12.8f * unit, 6.2f * unit),
            end = Offset(17.8f * unit, 11.2f * unit),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

/** Минималистичный знак × в круглом стиле навигационной панели (снятие всех отметок в Списке). */
@Composable
fun UncheckAllGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(UiSkeletonTokens.NavIconSize)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 2.1f * unit
        val pad = 6.2f * unit

        drawLine(
            color = color,
            start = Offset(pad, pad),
            end = Offset(24f * unit - pad, 24f * unit - pad),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(24f * unit - pad, pad),
            end = Offset(pad, 24f * unit - pad),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CheckboxGlyph(
    checked: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val unit = size.minDimension / 24f
        val strokeWidth = if (checked) 2.2f * unit else 1.8f * unit

        if (checked) {
            drawRoundRect(
                color = color.copy(alpha = 0.18f),
                topLeft = Offset(3f * unit, 3f * unit),
                size = Size(18f * unit, 18f * unit),
                cornerRadius = CornerRadius(5f * unit, 5f * unit),
                style = Fill
            )
        }

        drawRoundRect(
            color = color,
            topLeft = Offset(3f * unit, 3f * unit),
            size = Size(18f * unit, 18f * unit),
            cornerRadius = CornerRadius(5f * unit, 5f * unit),
            style = Stroke(width = strokeWidth)
        )

        if (checked) {
            val checkPath = Path().apply {
                moveTo(7.2f * unit, 12.2f * unit)
                lineTo(10.6f * unit, 15.6f * unit)
                lineTo(16.8f * unit, 8.6f * unit)
            }
            drawPath(
                path = checkPath,
                color = color,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// ==========================================
// ПЛИТКИ ГЛАВНОГО ЭКРАНА
// ==========================================

@Composable
fun ListTile(
    appList: AppList,
    dragState: LazyGridDragAndDropState,
    onOpen: () -> Unit,
    onRename: (AppList) -> Unit,
    onDuplicate: (AppList) -> Unit,
    onRequestDelete: (AppList) -> Unit,
    modifier: Modifier = Modifier
) {
    var showContextMenu by remember(appList.id) { mutableStateOf(false) }
    val tileShape = RoundedCornerShape(UiSkeletonTokens.MainTileCornerRadius)
    val isDraggingThis = dragState.draggedKey == appList.id

    val dragScale by animateFloatAsState(
        targetValue = if (isDraggingThis) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tileDragScale"
    )

    Box(
        modifier = modifier.graphicsLayer {
            val trans = dragState.currentTranslationFor(appList.id)
            translationX = trans.x
            translationY = trans.y
            scaleX = dragScale
            scaleY = dragScale
            shadowElevation = if (isDraggingThis) 20.dp.toPx() else 0f
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(UiSkeletonTokens.MainTileHeight)
                .clip(tileShape)
                .freeDragAndHoldGesture(
                    key = appList.id,
                    onClick = onOpen,
                    onLongPressMenu = { showContextMenu = true },
                    onDismissMenu = { showContextMenu = false },
                    onStartDrag = { dragState.startDrag(appList.id) },
                    onDrag = { delta -> dragState.onDrag(delta) },
                    onEndDrag = { dragState.endDrag() }
                ),
            shape = tileShape,
            color = if (isDraggingThis) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(
                width = if (isDraggingThis) 2.2.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    colors = if (isDraggingThis) {
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                            MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(UiSkeletonTokens.MainTileInternalPadding)
            ) {
                Text(
                    text = appList.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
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
                    text = { Text("Переименовать", color = MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        showContextMenu = false
                        onRename(appList)
                    }
                )

                DropdownMenuItem(
                    text = { Text("Создать копию", color = MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        showContextMenu = false
                        onDuplicate(appList)
                    }
                )

                DropdownMenuItem(
                    text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showContextMenu = false
                        onRequestDelete(appList)
                    }
                )
            }
        }
    }
}

@Composable
fun CreateListTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(UiSkeletonTokens.MainTileCornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(UiSkeletonTokens.MainTileHeight)
            .bounceClick(0.95f)
            .clip(tileShape)
            .clickable(onClick = onClick),
        shape = tileShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.primary,
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                    MaterialTheme.colorScheme.outlineVariant
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PlusGlyph(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
                strokeFactor = 3.4f
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Создать список",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
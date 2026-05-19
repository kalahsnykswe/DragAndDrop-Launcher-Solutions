package com.launcher.dad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineStops
import androidx.compose.material.icons.filled.CommentBank
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MultiScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                MultiScreenDragAndDrop(modifier = Modifier.padding(innerPadding))
            }
        }
    }
}

// Data class to represent items inside the grid cells
data class DraggableItem(val id: String, val label: String, val icon: ImageVector)

// Location coordinates inside the hierarchical layout structure
data class ItemPosition(val page: Int, val container: Int, val cellIndex: Int)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MultiScreenDragAndDrop(modifier: Modifier = Modifier) {
    // 2 Screens available: page 0 (dual container layout), page 1 (full-screen single grid layout)
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    // Get screen width in pixels to accurately calculate the 10% edge swipe thresholds
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val edgeThresholdPx = screenWidthPx * 0.1f

    // Holds the items state mapped to their positions across multiple pages and containers
    val itemsMap = remember {
        mutableStateMapOf<ItemPosition, DraggableItem>().apply {
            put(
                ItemPosition(page = 0, container = 0, cellIndex = 0),
                DraggableItem("settings", "Settings", Icons.Default.Settings)
            )
            put(
                ItemPosition(page = 0, container = 0, cellIndex = 1),
                DraggableItem("youtube", "YouTube", Icons.Default.PlayArrow)
            )
            put(
                ItemPosition(page = 0, container = 0, cellIndex = 2),
                DraggableItem("telegram", "Telegram", Icons.Default.AirlineStops)
            )
            put(
                ItemPosition(page = 0, container = 0, cellIndex = 3),
                DraggableItem("mono", "Mono", Icons.Default.CommentBank)
            )
        }
    }

    // Active drag tracking states
    var draggingItem by remember { mutableStateOf<DraggableItem?>(null) }
    var sourcePosition by remember { mutableStateOf<ItemPosition?>(null) }

    // FIX: Track the absolute, pure global finger position directly from pointer changes
    var globalFingerPosition by remember { mutableStateOf(Offset.Zero) }
    // Separate tracking offset to draw the overlay icon relative to its original spawning root Box
    var dragOffsetForOverlay by remember { mutableStateOf(Offset.Zero) }
    var initialIconWindowPosition by remember { mutableStateOf(Offset.Zero) }

    // Dictionary tracking real-time window coordinates of grid cells across all pages
    val cellsCoordinates = remember { mutableStateMapOf<ItemPosition, LayoutCoordinates>() }
    var activeHoveredContainer by remember { mutableIntStateOf(-1) }
    var isPage1Hovered by remember { mutableStateOf(false) }

    // FIX: Moved animated background highlights HERE (before they are used in lambdas)
    val topBgColor by animateColorAsState(
        targetValue = if (activeHoveredContainer == 0 && pagerState.currentPage == 0) Color.LightGray.copy(alpha = 0.4f) else Color.White,
        label = "TopBg"
    )
    val bottomBgColor by animateColorAsState(
        targetValue = if (activeHoveredContainer == 1 && pagerState.currentPage == 0) Color.LightGray.copy(alpha = 0.4f) else Color.White,
        label = "BottomBg"
    )
    val page1BgColor by animateColorAsState(
        targetValue = if (isPage1Hovered && pagerState.currentPage == 1) Color.LightGray.copy(alpha = 0.4f) else Color(0xFFE3F2FD),
        label = "Page1Bg"
    )

    // Helper function to resolve grid cell target under the finger location for a SPECIFIC page
    val findTargetCellForPage: (Offset, Int) -> ItemPosition? = { windowOffset, targetPage ->
        var match: ItemPosition? = null
        cellsCoordinates.forEach { (position, coords) ->
            if (position.page == targetPage && coords.isPositionInsideLocal(windowOffset)) {
                match = position
            }
        }
        match
    }

    // Shared drag logic reusable for any icon on any page
    val handleOnDrag: (Offset) -> Unit = { fingerPos ->
        // EDGE SWIPE DETECTION (10% zones check using true global screen coordinates)
        if (fingerPos.x < edgeThresholdPx && pagerState.currentPage > 0 && !pagerState.isScrollInProgress) {
            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (fingerPos.x > (screenWidthPx - edgeThresholdPx) && pagerState.currentPage < pagerState.pageCount - 1 && !pagerState.isScrollInProgress) {
            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        }

        // Real-time hover updates matching the local screen bounds accurately
        val target = findTargetCellForPage(fingerPos, pagerState.currentPage)
        if (target != null) {
            if (target.page == 0) {
                activeHoveredContainer = target.container
                isPage1Hovered = false
            } else if (target.page == 1) {
                activeHoveredContainer = -1
                isPage1Hovered = true
            }
        } else {
            if (pagerState.currentPage == 0) {
                isPage1Hovered = false
            } else if (pagerState.currentPage == 1) {
                activeHoveredContainer = -1
                isPage1Hovered = true
            }
        }
    }

    // Shared drag end logic executed strictly when user lifts their finger up
    val handleOnDragEnd: () -> Unit = {
        // Execute lookup using the last tracked exact global finger position
        val target = findTargetCellForPage(globalFingerPosition, pagerState.currentPage)

        if (target != null && sourcePosition != null) {
            val dynamicItem = itemsMap.remove(sourcePosition!!)
            if (dynamicItem != null) {
                itemsMap[target] = dynamicItem
            }
        }
        // Reset everything safely
        draggingItem = null
        sourcePosition = null
        dragOffsetForOverlay = Offset.Zero
        activeHoveredContainer = -1
        isPage1Hovered = false
    }

    // --- ROOT WRAPPER ---
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startOffset ->
                        val rootCoordinates = fallbackCopyOfLayoutCoordinates ?: return@detectDragGesturesAfterLongPress
                        // Convert local touch to window coordinates on start using root container baseline
                        val initialGlobalPoint = rootCoordinates.localToWindow(startOffset)
                        globalFingerPosition = initialGlobalPoint

                        var foundPosition: ItemPosition? = null
                        cellsCoordinates.forEach { (pos, coords) ->
                            if (pos.page == pagerState.currentPage && coords.isPositionInsideLocal(initialGlobalPoint)) {
                                foundPosition = pos
                            }
                        }

                        val itemToDrag = foundPosition?.let { itemsMap[it] }
                        if (itemToDrag != null) {
                            val coords = cellsCoordinates[foundPosition!!]
                            if (coords != null) {
                                initialIconWindowPosition = coords.positionInWindow()
                                draggingItem = itemToDrag
                                sourcePosition = foundPosition
                                activeHoveredContainer = foundPosition!!.container
                                isPage1Hovered = foundPosition!!.page == 1
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (draggingItem == null) return@detectDragGesturesAfterLongPress
                        change.consume()

                        dragOffsetForOverlay += dragAmount

                        // FIX: Convert current local pointer position to window coordinates using root baseline
                        val rootCoordinates = fallbackCopyOfLayoutCoordinates
                        if (rootCoordinates != null) {
                            globalFingerPosition = rootCoordinates.localToWindow(change.position)
                        }

                        handleOnDrag(globalFingerPosition)
                    },
                    onDragEnd = handleOnDragEnd,
                    onDragCancel = handleOnDragEnd
                )
            }
            // Capture reference layout coordinates of the root container wrapper safely
            .onGloballyPositioned { fallbackCopyOfLayoutCoordinates = it }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = draggingItem == null // Block manual swipes during an item drift
        ) { pageIndex ->

            if (pageIndex == 1) {
                // --- PAGE 1: FULL SCREEN GRID CONTAINER ---
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(page1BgColor)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(15) { index ->
                            val cellPos = ItemPosition(pageIndex, container = 0, cellIndex = index)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .drawCellCorners(show = isPage1Hovered && pagerState.currentPage == pageIndex)
                                    .onGloballyPositioned { cellsCoordinates[cellPos] = it },
                                contentAlignment = Alignment.Center
                            ) {
                                val item = itemsMap[cellPos]
                                if (item != null) {
                                    val isThisItemDragging = draggingItem?.id == item.id
                                    BaseDraggableIcon(
                                        item = item,
                                        modifier = Modifier.alpha(if (isThisItemDragging) 0f else 1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // --- PAGE 0: TWO-CONTAINER DRAG AND DROP SCREEN ---
                Column(modifier = Modifier.fillMaxSize()) {
                    // --- TOP CONTAINER (ID = 0) ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(topBgColor)
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(9) { index ->
                                val cellPos = ItemPosition(pageIndex, container = 0, cellIndex = index)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .drawCellCorners(show = activeHoveredContainer == 0 && pagerState.currentPage == pageIndex)
                                        .onGloballyPositioned { cellsCoordinates[cellPos] = it },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val item = itemsMap[cellPos]
                                    if (item != null) {
                                        val isThisItemDragging = draggingItem?.id == item.id
                                        BaseDraggableIcon(
                                            item = item,
                                            modifier = Modifier.alpha(if (isThisItemDragging) 0f else 1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Divider line between splits
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color.Gray)
                    )

                    // --- BOTTOM CONTAINER (ID = 1) ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(bottomBgColor)
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(9) { index ->
                                val cellPos = ItemPosition(pageIndex, container = 1, cellIndex = index)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .drawCellCorners(show = activeHoveredContainer == 1 && pagerState.currentPage == pageIndex)
                                        .onGloballyPositioned { cellsCoordinates[cellPos] = it },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val item = itemsMap[cellPos]
                                    if (item != null) {
                                        val isThisItemDragging = draggingItem?.id == item.id
                                        BaseDraggableIcon(
                                            item = item,
                                            modifier = Modifier.alpha(if (isThisItemDragging) 0f else 1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- GLOBAL OVERLAY DRAG ICON LAYER ---
        if (draggingItem != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (initialIconWindowPosition.x + dragOffsetForOverlay.x).roundToInt(),
                            y = (initialIconWindowPosition.y + dragOffsetForOverlay.y).roundToInt()
                        )
                    }
            ) {
                BaseDraggableIcon(item = draggingItem!!)
            }
        }
    }
}

// Global reference storage to seamlessly resolve initial screen click bounding boxes
private var fallbackCopyOfLayoutCoordinates: LayoutCoordinates? = null

// Robust coordinates lookup using the pure system localOffset mapping pipeline
fun LayoutCoordinates.isPositionInsideLocal(windowOffset: Offset): Boolean {
    if (!this.isAttached) return false
    val localOffset = this.windowToLocal(windowOffset)
    val size = this.size
    return localOffset.x >= 0f &&
            localOffset.x <= size.width.toFloat() &&
            localOffset.y >= 0f &&
            localOffset.y <= size.height.toFloat()
}

@Composable
fun BaseDraggableIcon(item: DraggableItem, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White, shape = RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            modifier = Modifier.size(36.dp),
            tint = if (item.id == "youtube") Color.Red else Color.DarkGray
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = item.label, fontSize = 16.sp, color = Color.Black)
    }
}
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

//    // State to track dragging process
//    var isDragging by remember { mutableStateOf(false) }

    // 2 Screens available in the horizontal pager layout
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    // Get screen width in pixels to accurately calculate the 20% edge swipe thresholds
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val edgeThresholdPx = screenWidthPx * 0.20f

    // Holds the items state mapped to their positions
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
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var initialIconWindowPosition by remember { mutableStateOf(Offset.Zero) }

    // Dictionary tracking real-time window coordinates of grid cells
    val cellsCoordinates = remember { mutableStateMapOf<ItemPosition, LayoutCoordinates>() }
    var activeHoveredContainer by remember { mutableIntStateOf(-1) }

    // Helper function to resolve grid cell target under the finger global location
    val findTargetCell: (Offset) -> ItemPosition? = { windowOffset ->
        var match: ItemPosition? = null
        cellsCoordinates.forEach { (position, coords) ->
            // Only evaluate lookups for cells belonging to the visually active viewpager screen
            if (position.page == pagerState.currentPage && coords.isPositionInside(windowOffset)) {
                match = position
            }
        }
        match
    }

    Box(modifier = modifier.fillMaxSize()) {
        // --- HORIZONTAL PAGE VIEWER WRAPPER ---
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = draggingItem == null // Lock swipe manual gestures while dragging items
        ) { pageIndex ->

            val topBgColor by animateColorAsState(
                targetValue = if (activeHoveredContainer == 0 && pagerState.currentPage == pageIndex) Color.LightGray.copy(alpha = 0.4f) else Color.White,
                label = "TopBg"
            )
            val bottomBgColor by animateColorAsState(
                targetValue = if (activeHoveredContainer == 1 && pagerState.currentPage == pageIndex) Color.LightGray.copy(alpha = 0.4f) else Color.White,
                label = "BottomBg"
            )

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
                            val cellPos = ItemPosition(pageIndex, 0, index)

                            // FIX: Individual state for each cell slot to track its icon coordinates locally
                            var localStaticPosition by remember { mutableStateOf(Offset.Zero) }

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
                                        modifier = Modifier
                                            .alpha(if (isThisItemDragging) 0f else 1f)
                                            .onGloballyPositioned {
                                                // Save the coordinates locally for this specific instance only
                                                if (!isThisItemDragging) {
                                                    localStaticPosition = it.positionInWindow()
                                                }
                                            }
                                            .pointerInput(item.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        // Capture the correct local coordinates at the exact moment drag initiates
                                                        initialIconWindowPosition = localStaticPosition
                                                        draggingItem = item
                                                        sourcePosition = cellPos
                                                        activeHoveredContainer = 0
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffset += dragAmount

                                                        val fingerPos = initialIconWindowPosition + dragOffset

                                                        // EDGE SWIPE DETECTION (7% zones check)
                                                        if (fingerPos.x < edgeThresholdPx && pagerState.currentPage > 0 && !pagerState.isScrollInProgress) {
                                                            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                                        } else if (fingerPos.x > (screenWidthPx - edgeThresholdPx) && pagerState.currentPage < pagerState.pageCount - 1 && !pagerState.isScrollInProgress) {
                                                            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                                        }

                                                        val target = findTargetCell(fingerPos)
                                                        if (target != null) {
                                                            activeHoveredContainer = target.container
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val fingerPos = initialIconWindowPosition + dragOffset
                                                        val target = findTargetCell(fingerPos)
                                                        if (target != null && sourcePosition != null) {
                                                            val dynamicItem = itemsMap.remove(sourcePosition!!)
                                                            if (dynamicItem != null) {
                                                                itemsMap[target] = dynamicItem
                                                            }
                                                        }
                                                        draggingItem = null
                                                        sourcePosition = null
                                                        dragOffset = Offset.Zero
                                                        activeHoveredContainer = -1
                                                    },
                                                    onDragCancel = {
                                                        draggingItem = null
                                                        sourcePosition = null
                                                        dragOffset = Offset.Zero
                                                        activeHoveredContainer = -1
                                                    }
                                                )
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // Divider line between layout splits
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
                            val cellPos = ItemPosition(pageIndex, 1, index)

                            // FIX: Individual state for each cell slot to track its icon coordinates locally
                            var localStaticPosition by remember { mutableStateOf(Offset.Zero) }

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
                                        modifier = Modifier
                                            .alpha(if (isThisItemDragging) 0f else 1f)
                                            .onGloballyPositioned {
                                                if (!isThisItemDragging) {
                                                    localStaticPosition = it.positionInWindow()
                                                }
                                            }
                                            .pointerInput(item.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        initialIconWindowPosition = localStaticPosition
                                                        draggingItem = item
                                                        sourcePosition = cellPos
                                                        activeHoveredContainer = 1
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffset += dragAmount

                                                        val fingerPos = initialIconWindowPosition + dragOffset

                                                        // EDGE SWIPE DETECTION (7% zones check)
                                                        if (fingerPos.x < edgeThresholdPx && pagerState.currentPage > 0 && !pagerState.isScrollInProgress) {
                                                            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                                        } else if (fingerPos.x > (screenWidthPx - edgeThresholdPx) && pagerState.currentPage < pagerState.pageCount - 1 && !pagerState.isScrollInProgress) {
                                                            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                                        }

                                                        val target = findTargetCell(fingerPos)
                                                        if (target != null) {
                                                            activeHoveredContainer = target.container
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val fingerPos = initialIconWindowPosition + dragOffset
                                                        val target = findTargetCell(fingerPos)
                                                        if (target != null && sourcePosition != null) {
                                                            val dynamicItem = itemsMap.remove(sourcePosition!!)
                                                            if (dynamicItem != null) {
                                                                itemsMap[target] = dynamicItem
                                                            }
                                                        }
                                                        draggingItem = null
                                                        sourcePosition = null
                                                        dragOffset = Offset.Zero
                                                        activeHoveredContainer = -1
                                                    },
                                                    onDragCancel = {
                                                        draggingItem = null
                                                        sourcePosition = null
                                                        dragOffset = Offset.Zero
                                                        activeHoveredContainer = -1
                                                    }
                                                )
                                            }
                                    )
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
                            x = (initialIconWindowPosition.x + dragOffset.x).roundToInt(),
                            y = (initialIconWindowPosition.y + dragOffset.y).roundToInt()
                        )
                    }
            ) {
                BaseDraggableIcon(item = draggingItem!!)
            }
        }
    }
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
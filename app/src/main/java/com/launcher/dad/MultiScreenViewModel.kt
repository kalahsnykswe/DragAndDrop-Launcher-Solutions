package com.launcher.dad

import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineStops
import androidx.compose.material.icons.filled.CommentBank
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.lifecycle.ViewModel
import com.launcher.dad.ui.multi_screen.DraggableItem
import com.launcher.dad.ui.multi_screen.ItemPosition
import com.launcher.dad.ui.multi_screen.isPositionInsideLocal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Global reference storage to seamlessly resolve initial screen click bounding boxes
var fallbackCopyOfLayoutCoordinates: LayoutCoordinates? = null

class MultiScreenViewModel : ViewModel() {

    // Core structural items map preserved within Architecture Components lifecycle
    val items = mutableStateMapOf<ItemPosition, DraggableItem>().apply {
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

    var draggingItem by mutableStateOf<DraggableItem?>(null)
        private set
    var sourcePosition by mutableStateOf<ItemPosition?>(null)
        private set
    var dragOffsetForOverlay by mutableStateOf(Offset.Zero)
        private set
    var initialIconWindowPosition by mutableStateOf(Offset.Zero)
        private set
    var activeHoveredContainer by mutableIntStateOf(-1)
    var isPage1Hovered by mutableStateOf(false)

    // Tracks layout coordinates mappings indirectly via a standard map reference inside ViewModel safely
    val cellsCoordinates = mutableStateMapOf<ItemPosition, LayoutCoordinates>()
    private var globalFingerPosition = Offset.Zero

    fun findTargetCellForPage(windowOffset: Offset, targetPage: Int): ItemPosition? {
        var match: ItemPosition? = null
        cellsCoordinates.forEach { (position, coords) ->
            if (position.page == targetPage && coords.isPositionInsideLocal(windowOffset)) {
                match = position
            }
        }
        return match
    }

    fun handleOnDragStart(startOffset: Offset, currentPage: Int) {
        val rootCoordinates = fallbackCopyOfLayoutCoordinates ?: return
        val initialGlobalPoint = rootCoordinates.localToWindow(startOffset)
        globalFingerPosition = initialGlobalPoint

        var foundPosition: ItemPosition? = null
        cellsCoordinates.forEach { (pos, coords) ->
            if (pos.page == currentPage && coords.isPositionInsideLocal(initialGlobalPoint)) {
                foundPosition = pos
            }
        }

        val itemToDrag = foundPosition?.let { items[it] }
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
    }

    fun handleOnDrag(
        localFingerPos: Offset,
        rootCoordinates: LayoutCoordinates,
        pagerState: PagerState,
        coroutineScope: CoroutineScope,
        screenWidthPx: Float,
        edgeThresholdPx: Float
    ) {
        if (draggingItem == null) return

        val fingerPos = rootCoordinates.localToWindow(localFingerPos)
        globalFingerPosition = fingerPos

        // Edge swipe evaluation matching updated screen parameters
        if (fingerPos.x < edgeThresholdPx && pagerState.currentPage > 0 && !pagerState.isScrollInProgress) {
            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (fingerPos.x > (screenWidthPx - edgeThresholdPx) && pagerState.currentPage < pagerState.pageCount - 1 && !pagerState.isScrollInProgress) {
            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        }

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

    fun updateDragOffset(amount: Offset) {
        if (draggingItem != null) {
            dragOffsetForOverlay += amount
        }
    }

    fun handleOnDragEnd(currentPage: Int) {
        if (draggingItem == null) return
        val target = findTargetCellForPage(globalFingerPosition, currentPage)

        if (target != null && sourcePosition != null) {
            val dynamicItem = items.remove(sourcePosition!!)
            if (dynamicItem != null) {
                items[target] = dynamicItem
            }
        }
        resetTrackingEngine()
    }

    fun handleOnDragCancel() {
        resetTrackingEngine()
    }

    private fun resetTrackingEngine() {
        draggingItem = null
        sourcePosition = null
        dragOffsetForOverlay = Offset.Zero
        activeHoveredContainer = -1
        isPage1Hovered = false
        globalFingerPosition = Offset.Zero
    }
}
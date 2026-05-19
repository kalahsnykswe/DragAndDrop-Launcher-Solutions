package com.launcher.dad.ui.multi_screen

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.launcher.dad.MultiScreenViewModel
import com.launcher.dad.fallbackCopyOfLayoutCoordinates
import kotlin.math.roundToInt

// --- CLEAN DECLARATIVE VIEW LAYER ---
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MultiScreenDragAndDrop(
    modifier: Modifier = Modifier,
    viewModel: MultiScreenViewModel = viewModel() // Inject architecture component viewmodel here
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    // Screen dimension processing logic
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val edgeThresholdPx = screenWidthPx * 0.16f

    val topBgColor by animateColorAsState(
        targetValue =
            if (viewModel.activeHoveredContainer == 0
                && pagerState.currentPage == 0
            ) Color.LightGray.copy(alpha = 0.4f)
            else Color.White,
        label = "TopBg"
    )
    val bottomBgColor by animateColorAsState(
        targetValue =
            if (viewModel.activeHoveredContainer == 1
                && pagerState.currentPage == 0
            ) Color.LightGray.copy(alpha = 0.4f)
            else Color.White,
        label = "BottomBg"
    )
    val page1BgColor by animateColorAsState(
        targetValue =
            if (viewModel.isPage1Hovered
                && pagerState.currentPage == 1
            ) Color.LightGray.copy(alpha = 0.4f)
            else Color(0xFFE3F2FD),
        label = "Page1Bg"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startOffset ->
                        viewModel.handleOnDragStart(
                            startOffset,
                            pagerState.currentPage
                        )
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        viewModel.updateDragOffset(dragAmount)
                        fallbackCopyOfLayoutCoordinates?.let { rootCoords ->
                            // Dynamically forwarding UI/screen parameter primitives directly inside stream execution
                            viewModel.handleOnDrag(
                                localFingerPos = change.position,
                                rootCoordinates = rootCoords,
                                pagerState = pagerState,
                                coroutineScope = coroutineScope,
                                screenWidthPx = screenWidthPx,
                                edgeThresholdPx = edgeThresholdPx
                            )
                        }
                    },
                    onDragEnd = { viewModel.handleOnDragEnd(pagerState.currentPage) },
                    onDragCancel = { viewModel.handleOnDragCancel() }
                )
            }
            .onGloballyPositioned { fallbackCopyOfLayoutCoordinates = it }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = viewModel.draggingItem == null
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
                                    .drawCellCorners(show = viewModel.isPage1Hovered && pagerState.currentPage == pageIndex)
                                    .onGloballyPositioned {
                                        viewModel.cellsCoordinates[cellPos] = it
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                val item = viewModel.items[cellPos]
                                if (item != null) {
                                    val isThisItemDragging = viewModel.draggingItem?.id == item.id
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
                                val cellPos =
                                    ItemPosition(pageIndex, container = 0, cellIndex = index)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .drawCellCorners(show = viewModel.activeHoveredContainer == 0 && pagerState.currentPage == pageIndex)
                                        .onGloballyPositioned {
                                            viewModel.cellsCoordinates[cellPos] = it
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val item = viewModel.items[cellPos]
                                    if (item != null) {
                                        val isThisItemDragging =
                                            viewModel.draggingItem?.id == item.id
                                        BaseDraggableIcon(
                                            item = item,
                                            modifier = Modifier.alpha(if (isThisItemDragging) 0f else 1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                                val cellPos =
                                    ItemPosition(pageIndex, container = 1, cellIndex = index)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .drawCellCorners(show = viewModel.activeHoveredContainer == 1 && pagerState.currentPage == pageIndex)
                                        .onGloballyPositioned {
                                            viewModel.cellsCoordinates[cellPos] = it
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val item = viewModel.items[cellPos]
                                    if (item != null) {
                                        val isThisItemDragging =
                                            viewModel.draggingItem?.id == item.id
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
        if (viewModel.draggingItem != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (viewModel.initialIconWindowPosition.x + viewModel.dragOffsetForOverlay.x).roundToInt(),
                            y = (viewModel.initialIconWindowPosition.y + viewModel.dragOffsetForOverlay.y).roundToInt()
                        )
                    }
            ) {
                BaseDraggableIcon(item = viewModel.draggingItem!!)
            }
        }
    }
}

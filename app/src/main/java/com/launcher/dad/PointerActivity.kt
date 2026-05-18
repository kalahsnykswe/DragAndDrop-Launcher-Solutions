package com.launcher.dad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

class PointerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                CustomDragAndDropScreen(modifier = Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
fun CustomDragAndDropScreen(modifier: Modifier = Modifier) {
    // Current layout position of the icon: 0 for Top, 1 for Bottom container
    var currentContainer by remember { mutableIntStateOf(0) }
    var currentCellIndex by remember { mutableIntStateOf(0) }

    // State to track dragging process
    var isDragging by remember { mutableStateOf(false) }
    // Cumulative drag offset during the gesture execution
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    // Global coordinates of the icon layout fixed ONLY when drag initiates
    var initialIconWindowPosition by remember { mutableStateOf(Offset.Zero) }
    // Dynamic coordinator variable to temporarily capture position updates before drag starts
    var currentStaticPosition by remember { mutableStateOf(Offset.Zero) }

    // Maps to track absolute window bounds of all available grid cells dynamically
    val topCellsCoordinates = remember { mutableStateMapOf<Int, LayoutCoordinates>() }
    val bottomCellsCoordinates = remember { mutableStateMapOf<Int, LayoutCoordinates>() }

    // Exclusively active container index being hovered (-1 = none, 0 = top, 1 = bottom)
    var activeHoveredContainer by remember { mutableIntStateOf(-1) }

    // Animated background highlights based on tracking state
    val topBgColor by animateColorAsState(
        targetValue = if (activeHoveredContainer == 0) Color.LightGray.copy(alpha = 0.4f) else Color.White,
        label = "TopBg"
    )
    val bottomBgColor by animateColorAsState(
        targetValue = if (activeHoveredContainer == 1) Color.LightGray.copy(alpha = 0.4f) else Color.White,
        label = "BottomBg"
    )

    // Helper lambda to find which specific cell bounds contain the given window coordinate point
    val findTargetCell: (Offset) -> Pair<Int, Int>? = { windowOffset ->
        var match: Pair<Int, Int>? = null
        topCellsCoordinates.forEach { (index, coords) ->
            if (coords.isPositionInside(windowOffset)) match = Pair(0, index)
        }
        bottomCellsCoordinates.forEach { (index, coords) ->
            if (coords.isPositionInside(windowOffset)) match = Pair(1, index)
        }
        match
    }

    Box(modifier = modifier.fillMaxSize()) {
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .drawCellCorners(show = activeHoveredContainer == 0)
                                .onGloballyPositioned { topCellsCoordinates[index] = it },
                            contentAlignment = Alignment.Center
                        ) {
                            if (currentContainer == 0 && currentCellIndex == index) {
                                BaseSettingsIcon(
                                    modifier = Modifier
                                        .alpha(if (isDragging) 0f else 1f)
                                        .onGloballyPositioned {
                                            if (!isDragging) {
                                                currentStaticPosition = it.positionInWindow()
                                            }
                                        }
                                        .pointerInput(Unit) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    initialIconWindowPosition =
                                                        currentStaticPosition
                                                    isDragging = true
                                                    activeHoveredContainer = currentContainer
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount

                                                    // Continuous pixel-perfect target matching inside the drag stream
                                                    val currentFingerPosition =
                                                        initialIconWindowPosition + dragOffset
                                                    val target =
                                                        findTargetCell(currentFingerPosition)
                                                    if (target != null) {
                                                        activeHoveredContainer = target.first
                                                    }
                                                },
                                                onDragEnd = {
                                                    val currentFingerPosition =
                                                        initialIconWindowPosition + dragOffset
                                                    val target =
                                                        findTargetCell(currentFingerPosition)
                                                    if (target != null) {
                                                        currentContainer = target.first
                                                        currentCellIndex = target.second
                                                    }
                                                    isDragging = false
                                                    dragOffset = Offset.Zero
                                                    activeHoveredContainer = -1
                                                },
                                                onDragCancel = {
                                                    isDragging = false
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

            // Divider line between areas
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .drawCellCorners(show = activeHoveredContainer == 1)
                                .onGloballyPositioned { bottomCellsCoordinates[index] = it },
                            contentAlignment = Alignment.Center
                        ) {
                            if (currentContainer == 1 && currentCellIndex == index) {
                                BaseSettingsIcon(
                                    modifier = Modifier
                                        .alpha(if (isDragging) 0f else 1f)
                                        .onGloballyPositioned {
                                            if (!isDragging) {
                                                currentStaticPosition = it.positionInWindow()
                                            }
                                        }
                                        .pointerInput(Unit) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    initialIconWindowPosition =
                                                        currentStaticPosition
                                                    isDragging = true
                                                    activeHoveredContainer = currentContainer
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount

                                                    val currentFingerPosition =
                                                        initialIconWindowPosition + dragOffset
                                                    val target =
                                                        findTargetCell(currentFingerPosition)
                                                    if (target != null) {
                                                        activeHoveredContainer = target.first
                                                    }
                                                },
                                                onDragEnd = {
                                                    val currentFingerPosition =
                                                        initialIconWindowPosition + dragOffset
                                                    val target =
                                                        findTargetCell(currentFingerPosition)
                                                    if (target != null) {
                                                        currentContainer = target.first
                                                        currentCellIndex = target.second
                                                    }
                                                    isDragging = false
                                                    dragOffset = Offset.Zero
                                                    activeHoveredContainer = -1
                                                },
                                                onDragCancel = {
                                                    isDragging = false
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

        // --- GLOBAL OVERLAY DRAG ICON ---
        if (isDragging) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (initialIconWindowPosition.x + dragOffset.x).roundToInt(),
                            y = (initialIconWindowPosition.y + dragOffset.y).roundToInt()
                        )
                    }
            ) {
                BaseSettingsIcon()
            }
        }
    }
}

// Extension function to verify if a global screen point resides inside specific layout dimensions
fun LayoutCoordinates.isPositionInside(windowOffset: Offset): Boolean {
    if (!this.isAttached) return false
    val position = this.positionInWindow()
    val size = this.size
    return windowOffset.x >= position.x &&
            windowOffset.x <= position.x + size.width &&
            windowOffset.y >= position.y &&
            windowOffset.y <= position.y + size.height
}

@Composable
fun BaseSettingsIcon(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White, shape = RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Settings",
            modifier = Modifier.size(36.dp),
            tint = Color.DarkGray
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "Settings", fontSize = 16.sp, color = Color.Black)
    }
}

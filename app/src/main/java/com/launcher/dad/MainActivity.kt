package com.launcher.dad

import android.content.ClipData
import android.content.ClipDescription
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                DragAndDropScreen(modifier = Modifier.padding(innerPadding))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DragAndDropScreen(modifier: Modifier = Modifier) {
    // Current container index: 0 for Top, 1 for Bottom
    var currentContainer by remember { mutableIntStateOf(0) }
    // Current grid cell index (0 to 8)
    var currentCellIndex by remember { mutableIntStateOf(0) }

    // Flags to tracks where the user's finger is right now (exclusive highlight)
    var activeHoveredContainer by remember { mutableIntStateOf(-1) } // -1 = none, 0 = top, 1 = bottom

    // Highlighting colors: only lights up if activeHoveredContainer matches
    val topContainerBgColor by animateColorAsState(
        targetValue = if (activeHoveredContainer == 0) Color.LightGray.copy(alpha = 0.4f) else Color.White,
        label = "TopContainerBg"
    )
    val bottomContainerBgColor by animateColorAsState(
        targetValue = if (activeHoveredContainer == 1) Color.LightGray.copy(alpha = 0.4f) else Color.White,
        label = "BottomContainerBg"
    )

    // Factory function to create a DragAndDropTarget for each cell
    @Composable
    fun rememberCellDndTarget(
        containerId: Int,
        cellIndex: Int
    ): DragAndDropTarget {
        return remember(containerId, cellIndex) {
            object : DragAndDropTarget {
                override fun onStarted(event: DragAndDropEvent) {}

                override fun onEntered(event: DragAndDropEvent) {
                    // Set current container as exclusively active, disabling others
                    activeHoveredContainer = containerId
                }

                override fun onExited(event: DragAndDropEvent) {
                    // Clear only if we are moving out entirely (handled cleanly via next container's onEntered)
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    currentContainer = containerId
                    currentCellIndex = cellIndex
                    activeHoveredContainer = -1
                    return true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    activeHoveredContainer = -1 // Reset after drag finishes
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {

        // --- TOP CONTAINER (ID = 0) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(topContainerBgColor)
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
                            .background(Color.Transparent)
                            // Draw subtle L-shaped corners if this container is being hovered
                            .drawCellCorners(show = activeHoveredContainer == 0)
                            .dragAndDropTarget(
                                shouldStartDragAndDrop = { event ->
                                    event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                                },
                                target = rememberCellDndTarget(containerId = 0, cellIndex = index)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentContainer == 0 && currentCellIndex == index) {
                            DraggableSettingsIcon(onDragStarted = {
                                // Assume we start hovering the container we are dragging from
                                activeHoveredContainer = 0
                            })
                        }
                    }
                }
            }
        }

        // Divider line between containers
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
                .background(bottomContainerBgColor)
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
                            .background(Color.Transparent)
                            // Draw subtle L-shaped corners if this container is being hovered
                            .drawCellCorners(show = activeHoveredContainer == 1)
                            .dragAndDropTarget(
                                shouldStartDragAndDrop = { event ->
                                    event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                                },
                                target = rememberCellDndTarget(containerId = 1, cellIndex = index)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentContainer == 1 && currentCellIndex == index) {
                            DraggableSettingsIcon(onDragStarted = {
                                // Assume we start hovering the container we are dragging from
                                activeHoveredContainer = 1
                            })
                        }
                    }
                }
            }
        }
    }
}

// Custom modifier extension to draw subtle structural corners inside cells with custom inner padding
fun Modifier.drawCellCorners(show: Boolean): Modifier = this.drawBehind {
    if (!show) return@drawBehind

    val cornerColor = Color.Gray.copy(alpha = 0.4f)
    val strokeWidth = 1.5.dp.toPx()
    val cornerLength = 12.dp.toPx() // Length of the L-shaped lines

    // Convert 12 dp padding into pixels to offset the corner drawing bounds
    val innerPadding = 12.dp.toPx()

    // Calculate the drawing boundaries inside the cell
    val left = innerPadding
    val top = innerPadding
    val right = size.width - innerPadding
    val bottom = size.height - innerPadding

    // 1. Top-Left Corner
    drawLine(
        color = cornerColor,
        start = Offset(left, top),
        end = Offset(left + cornerLength, top),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = cornerColor,
        start = Offset(left, top),
        end = Offset(left, top + cornerLength),
        strokeWidth = strokeWidth
    )

    // 2. Top-Right Corner
    drawLine(
        color = cornerColor,
        start = Offset(right, top),
        end = Offset(right - cornerLength, top),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = cornerColor,
        start = Offset(right, top),
        end = Offset(right, top + cornerLength),
        strokeWidth = strokeWidth
    )

    // 3. Bottom-Left Corner
    drawLine(
        color = cornerColor,
        start = Offset(left, bottom),
        end = Offset(left + cornerLength, bottom),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = cornerColor,
        start = Offset(left, bottom),
        end = Offset(left, bottom - cornerLength),
        strokeWidth = strokeWidth
    )

    // 4. Bottom-Right Corner
    drawLine(
        color = cornerColor,
        start = Offset(right, bottom),
        end = Offset(right - cornerLength, bottom),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = cornerColor,
        start = Offset(right, bottom),
        end = Offset(right, bottom - cornerLength),
        strokeWidth = strokeWidth
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DraggableSettingsIcon(
    onDragStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.White, shape = RoundedCornerShape(8.dp))
            .padding(8.dp)
            .dragAndDropSource { _ ->
                onDragStarted()
                DragAndDropTransferData(
                    clipData = ClipData.newPlainText("action", "settings"),
                    flags = 0
                )
            },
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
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
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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

    // Stores the index of the cell currently being hovered over (-1 if none)
    var hoveredTopCellIndex by remember { mutableIntStateOf(-1) }
    var hoveredBottomCellIndex by remember { mutableIntStateOf(-1) }

    // Factory function to create a unique DragAndDropTarget for each specific cell
    @Composable
    fun rememberCellDndTarget(
        containerId: Int,
        cellIndex: Int,
        onHoverChanged: (Int) -> Unit
    ): DragAndDropTarget {
        return remember(containerId, cellIndex) {
            object : DragAndDropTarget {
                override fun onStarted(event: DragAndDropEvent) {}

                override fun onEntered(event: DragAndDropEvent) {
                    onHoverChanged(cellIndex) // Highlight this specific cell
                }

                override fun onExited(event: DragAndDropEvent) {
                    onHoverChanged(-1) // Clear highlight when leaving the cell area
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    currentContainer = containerId
                    currentCellIndex = cellIndex
                    onHoverChanged(-1)
                    return true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    onHoverChanged(-1)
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
                .background(Color.White)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(12) { index ->
                    val isHovered = hoveredTopCellIndex == index
                    val cellBgColor by animateColorAsState(
                        targetValue = if (isHovered) Color.LightGray.copy(alpha = 0.6f) else Color.Transparent,
                        label = "TopCellBg"
                    )

                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .background(cellBgColor, shape = RoundedCornerShape(8.dp))
                            .border(
                                width = if (isHovered) 2.dp else 0.dp,
                                color = if (isHovered) Color.Gray else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .dragAndDropTarget(
                                shouldStartDragAndDrop = { event ->
                                    event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                                },
                                target = rememberCellDndTarget(0, index) {
                                    hoveredTopCellIndex = it
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentContainer == 0 && currentCellIndex == index) {
                            DraggableSettingsIcon(onDragStarted = {})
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
                .background(Color.White)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(12) { index ->
                    val isHovered = hoveredBottomCellIndex == index
                    val cellBgColor by animateColorAsState(
                        targetValue = if (isHovered) Color.LightGray.copy(alpha = 0.6f) else Color.Transparent,
                        label = "BottomCellBg"
                    )

                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .background(cellBgColor, shape = RoundedCornerShape(8.dp))
                            .border(
                                width = if (isHovered) 2.dp else 0.dp,
                                color = if (isHovered) Color.Gray else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .dragAndDropTarget(
                                shouldStartDragAndDrop = { event ->
                                    event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                                },
                                target = rememberCellDndTarget(1, index) {
                                    hoveredBottomCellIndex = it
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentContainer == 1 && currentCellIndex == index) {
                            DraggableSettingsIcon(onDragStarted = {})
                        }
                    }
                }
            }
        }
    }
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
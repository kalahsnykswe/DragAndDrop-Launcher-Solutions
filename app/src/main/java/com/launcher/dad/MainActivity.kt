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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableStateOf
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
    var isItemInTopContainer by remember { mutableStateOf(true) }
    var isBottomTargetActive by remember { mutableStateOf(false) }

    val bottomBgColor by animateColorAsState(
        targetValue = if (isBottomTargetActive) Color.LightGray.copy(alpha = 0.5f) else Color.Transparent,
        label = "BgAnimation"
    )

    Column(modifier = modifier.fillMaxSize()) {

        // --- Upper Container ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White)
        ) {
            if (isItemInTopContainer) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp) // Исправлено здесь
                ) {
                    item {
                        DraggableSettingsIcon(onDragStarted = {})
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

        // --- Down Container (Target) ---
        val dndTarget = remember {
            object : DragAndDropTarget {
                override fun onStarted(event: DragAndDropEvent) {}

                override fun onEntered(event: DragAndDropEvent) {
                    isBottomTargetActive = true
                }

                override fun onExited(event: DragAndDropEvent) {
                    isBottomTargetActive = false
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    isItemInTopContainer = false
                    isBottomTargetActive = false
                    return true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    isBottomTargetActive = false
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(bottomBgColor)
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                    },
                    target = dndTarget
                )
        ) {
            if (!isItemInTopContainer) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp) // Исправлено здесь
                ) {
                    item {
                        DraggableSettingsIcon(onDragStarted = {})
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Перетащи сюда", color = Color.Gray, fontSize = 14.sp)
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
    Row(
        modifier = modifier
            .background(Color.White, shape = RoundedCornerShape(8.dp))
            .padding(8.dp)
            .dragAndDropSource { offset ->
                onDragStarted()
                DragAndDropTransferData(
                    clipData = ClipData.newPlainText("action", "settings"),
                    flags = 0
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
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

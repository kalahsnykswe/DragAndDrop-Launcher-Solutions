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
    // В каком контейнере иконка: 0 — верхний, 1 — нижний
    var currentContainer by remember { mutableIntStateOf(0) }

    // Индекс ячейки внутри контейнера (всего в сетке 3x3 будет 9 ячеек, от 0 до 8)
    var currentCellIndex by remember { mutableIntStateOf(0) }

    // Состояния подсветки для каждого контейнера
    var isTopTargetActive by remember { mutableStateOf(false) }
    var isBottomTargetActive by remember { mutableStateOf(false) }

    // Анимация цвета фона для верхнего и нижнего контейнеров
    val topBgColor by animateColorAsState(
        targetValue = if (isTopTargetActive) Color.LightGray.copy(alpha = 0.5f) else Color.White,
        label = "TopBgAnim"
    )
    val bottomBgColor by animateColorAsState(
        targetValue = if (isBottomTargetActive) Color.LightGray.copy(alpha = 0.5f) else Color.White,
        label = "BottomBgAnim"
    )

    // Функция создания таргета для контейнера
    @Composable
    fun rememberDndTarget(
        containerId: Int,
        onActiveChanged: (Boolean) -> Unit
    ): DragAndDropTarget {
        return remember {
            object : DragAndDropTarget {
                override fun onStarted(event: DragAndDropEvent) {}
                override fun onEntered(event: DragAndDropEvent) { onActiveChanged(true) }
                override fun onExited(event: DragAndDropEvent) { onActiveChanged(false) }
                override fun onEnded(event: DragAndDropEvent) { onActiveChanged(false) }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    if (currentContainer == containerId) {
                        // Если бросили в тот же контейнер — меняем ячейку (например, с 0 на 8 или обратно)
                        currentCellIndex = if (currentCellIndex == 0) 8 else 0
                    } else {
                        // Если перетянули в другой контейнер — меняем контейнер и сбрасываем в начальную ячейку
                        currentContainer = containerId
                        currentCellIndex = 0
                    }
                    onActiveChanged(false)
                    return true
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {

        // --- Upper Container (ID = 0) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(topBgColor)
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                    },
                    target = rememberDndTarget(containerId = 0) { active -> isTopTargetActive = active }
                )
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Grid 3x3
                items(9) { index ->
                    if (currentContainer == 0 && currentCellIndex == index) {
                        DraggableSettingsIcon(onDragStarted = {})
                    } else {
                        Box(modifier = Modifier.size(50.dp))
                    }
                }
            }
            if (currentContainer != 0) {
                Text(
                    text = "Перетащи сюда",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.Gray)
        )

        // --- Down container (ID = 1) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(bottomBgColor)
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                    },
                    target = rememberDndTarget(containerId = 1) { active -> isBottomTargetActive = active }
                )
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Grid 3x3
                items(9) { index ->
                    if (currentContainer == 1 && currentCellIndex == index) {
                        DraggableSettingsIcon(onDragStarted = {})
                    } else {
                        Box(modifier = Modifier.size(50.dp))
                    }
                }
            }
            if (currentContainer != 1) {
                Text(
                    text = "Перетащи сюда",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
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
    Column (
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
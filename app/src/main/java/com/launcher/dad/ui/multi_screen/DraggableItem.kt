package com.launcher.dad.ui.multi_screen

import androidx.compose.ui.graphics.vector.ImageVector

// Data class to represent items inside the grid cells
data class DraggableItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

package com.launcher.dad.ui.multi_screen

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.dp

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

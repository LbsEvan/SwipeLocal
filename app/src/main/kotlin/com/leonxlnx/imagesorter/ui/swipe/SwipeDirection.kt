package com.leonxlnx.imagesorter.ui.swipe

import kotlin.math.abs

enum class SwipeDirection { Left, Right, Up, Down }

internal fun swipeDirection(dx: Float, dy: Float, threshold: Float): SwipeDirection? = when {
    abs(dx) < threshold && abs(dy) < threshold -> null
    abs(dx) >= abs(dy) -> if (dx > 0) SwipeDirection.Right else SwipeDirection.Left
    else -> if (dy > 0) SwipeDirection.Down else SwipeDirection.Up
}

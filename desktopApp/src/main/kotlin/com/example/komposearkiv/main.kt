package com.example.komposearkiv

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.komposearkiv.ui.icons.rememberArkivWindowIconPainter
import java.awt.Rectangle
import java.awt.Toolkit
import kotlin.math.abs

fun main() = application {
    val windowState = rememberWindowState(
        width = 1360.dp,
        height = 820.dp,
    )
    val windowIcon = rememberArkivWindowIconPainter()

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Kompose-Arkiv",
        icon = windowIcon,
        undecorated = true,
    ) {
        var isMaximized by remember { mutableStateOf(false) }
        var savedFloatingBounds by remember { mutableStateOf<Rectangle?>(null) }

        App(
            onMinimize = { windowState.isMinimized = true },
            onMaximize = {
                val gc = window.graphicsConfiguration
                val screenBounds = gc.bounds
                val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
                val usableBounds = Rectangle(
                    screenBounds.x + insets.left,
                    screenBounds.y + insets.top,
                    screenBounds.width - insets.left - insets.right,
                    screenBounds.height - insets.top - insets.bottom,
                )

                val atMaximizedBounds =
                    abs(window.x - usableBounds.x) <= 12 &&
                        abs(window.y - usableBounds.y) <= 12 &&
                        abs(window.width - usableBounds.width) <= 12 &&
                        abs(window.height - usableBounds.height) <= 12

                if (isMaximized && atMaximizedBounds) {
                    val restore = savedFloatingBounds ?: Rectangle(
                        usableBounds.x + (usableBounds.width - 1220) / 2,
                        usableBounds.y + (usableBounds.height - 690) / 2,
                        1220,
                        690,
                    )
                    window.bounds = restore
                    isMaximized = false
                } else {
                    if (!isMaximized) {
                        savedFloatingBounds = Rectangle(window.bounds)
                    }
                    window.bounds = usableBounds
                    isMaximized = true
                }
            },
            onClose = ::exitApplication,
            titleBarWrapper = { content ->
                WindowDraggableArea {
                    content()
                }
            },
        )
    }
}

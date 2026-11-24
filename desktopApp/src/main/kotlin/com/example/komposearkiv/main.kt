package com.example.komposearkiv

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    val windowState = rememberWindowState(
        width = 1220.dp,
        height = 690.dp,
    )

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Outlook",
        undecorated = true,
    ) {
        App(
            onMinimize = { windowState.isMinimized = true },
            onMaximize = {
                windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                    WindowPlacement.Floating
                } else {
                    WindowPlacement.Maximized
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

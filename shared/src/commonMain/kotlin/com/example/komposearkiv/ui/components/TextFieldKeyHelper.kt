package com.example.komposearkiv.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Computes deterministic forward deletion (`Supr` / [Key.Delete]) on [tfv]:
 * - If a selection range is active, removes the selected range and places the caret at `selection.min`.
 * - If the caret is collapsed before the end of [tfv.text], deletes the character (or surrogate pair,
 *   or forward word when [ctrlPressed] is true) immediately ahead of the caret while keeping the caret anchored.
 * - If the caret is already at the end of [tfv.text], returns [tfv] unchanged.
 */
fun applyForwardDelete(tfv: TextFieldValue, ctrlPressed: Boolean = false): TextFieldValue {
    val text = tfv.text
    val sel = tfv.selection
    if (!sel.collapsed) {
        val minIdx = sel.min.coerceIn(0, text.length)
        val maxIdx = sel.max.coerceIn(0, text.length)
        val updated = text.removeRange(minIdx, maxIdx)
        return tfv.copy(text = updated, selection = TextRange(minIdx))
    }

    val caret = sel.start.coerceIn(0, text.length)
    if (caret >= text.length) {
        return tfv
    }

    val deleteEnd = if (ctrlPressed) {
        var idx = caret
        while (idx < text.length && text[idx].isWhitespace()) idx++
        while (idx < text.length && !text[idx].isWhitespace()) idx++
        idx
    } else if (
        caret + 1 < text.length &&
        text[caret].isHighSurrogate() &&
        text[caret + 1].isLowSurrogate()
    ) {
        caret + 2
    } else {
        caret + 1
    }

    val updated = text.removeRange(caret, deleteEnd.coerceAtMost(text.length))
    return tfv.copy(text = updated, selection = TextRange(caret))
}

/**
 * Ensures [Key.Delete] (`Supr`) performs forward character/selection deletion inside desktop
 * `BasicTextField` components and never leaks upward to canvas element deletion shortcuts.
 */
fun Modifier.desktopTextFieldDeleteSupport(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onEnter: (() -> Unit)? = null,
    onEscape: (() -> Unit)? = null,
): Modifier = this
    .onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type == KeyEventType.KeyDown) {
            when {
                keyEvent.key == Key.Enter && onEnter != null && !keyEvent.isShiftPressed -> {
                    onEnter()
                    true
                }
                keyEvent.key == Key.Escape && onEscape != null -> {
                    onEscape()
                    true
                }
                keyEvent.key == Key.Delete && !keyEvent.isShiftPressed && !keyEvent.isAltPressed -> {
                    val next = applyForwardDelete(value, ctrlPressed = keyEvent.isCtrlPressed)
                    if (next != value) {
                        onValueChange(next)
                    }
                    true
                }
                else -> false
            }
        } else {
            keyEvent.key == Key.Delete
        }
    }
    .onKeyEvent { keyEvent ->
        // Prevent Backspace / Delete / Arrow navigation keys inside text fields from bubbling to canvas shortcuts
        when (keyEvent.key) {
            Key.Delete,
            Key.Backspace,
            Key.DirectionLeft,
            Key.DirectionRight,
            Key.MoveHome,
            Key.MoveEnd,
            -> true
            else -> false
        }
    }

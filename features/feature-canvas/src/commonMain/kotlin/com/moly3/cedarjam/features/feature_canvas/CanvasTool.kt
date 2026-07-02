package com.moly3.cedarjam.features.feature_canvas

/**
 * Active interaction tool on the canvas board.
 *
 * [Select] lets the user pan, move, resize and connect shapes.
 * [Draw] turns the canvas into a freehand drawing surface (uses the current
 * brush color and size from [State]).
 */
enum class CanvasTool {
    Select,
    Draw
}

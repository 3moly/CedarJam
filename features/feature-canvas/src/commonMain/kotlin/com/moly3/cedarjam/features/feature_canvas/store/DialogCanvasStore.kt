package com.moly3.cedarjam.features.feature_canvas.store

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.arkivanov.mvikotlin.core.store.Store
import com.moly3.cedarjam.core.domain.model.canvas.ShapeImpl
import com.moly3.cedarjam.features.feature_canvas.CanvasTool
import com.moly3.cedarjam.features.feature_canvas.Intent
import com.moly3.cedarjam.features.feature_canvas.State
import com.moly3.dataviz.core.whiteboard.model.ShapeConnection
import com.moly3.dataviz.core.whiteboard.model.StylusPath
import kotlinx.collections.immutable.ImmutableList

internal interface DialogCanvasStore : Store<Intent, State, Unit> {

    sealed interface Msg {
        data class SetShapes(val value: ImmutableList<ShapeImpl>) : Msg
        data class SetConnections(val value: ImmutableList<ShapeConnection<Long>>) : Msg
        data class SetDrawing(val value: ImmutableList<StylusPath>) : Msg
        data class SetZoom(val value: Float) : Msg
        data class SetWorkspaceFullpath(val value: String) : Msg
        data class SetUserCoordinate(val value: Offset) : Msg
        data class SetIsShowContent(val value: Boolean) : Msg
        data class SetTool(val value: CanvasTool) : Msg
        data class SetBrushSize(val value: Float) : Msg
        data class SetDrawColor(val value: Color) : Msg
    }
}
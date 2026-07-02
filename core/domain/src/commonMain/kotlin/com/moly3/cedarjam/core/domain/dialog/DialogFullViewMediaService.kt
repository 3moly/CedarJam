package com.moly3.cedarjam.core.domain.dialog

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.moly3.cedarjam.core.domain.model.config.GraphPartConfig

@Stable
class DialogFullViewMediaService(register: IDialogRegister) :
    GlobalDialog<DialogFullViewMediaService.Input, Unit>(
        isGenericDialog = false,
        closeValue = Unit,
        register = register
    ) {
    @Stable
    sealed class Input {
        data class Image(val value: ImageBitmap) : Input()
    }
}

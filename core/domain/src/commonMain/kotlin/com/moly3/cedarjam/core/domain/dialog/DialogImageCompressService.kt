package com.moly3.cedarjam.core.domain.dialog

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import com.moly3.cedarjam.core.domain.service.IImageTransform

@Stable
class DialogImageCompressService(
    register: IDialogRegister,
    val fullViewDialog: DialogFullViewMediaService,
    val imageTransform: IImageTransform
) : GlobalDialog<ImageBitmap, ByteArray?>(closeValue = null, register = register)
package com.moly3.cedarjam.shared.ui.dialog

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.dialog.DialogFullViewMediaService
import com.moly3.cedarjam.core.domain.dialog.DialogImageCompressService
import com.moly3.cedarjam.core.domain.func.formatFileSize
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.flatClickable
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.cancel
import com.moly3.cedarjam.ui.compress
import com.moly3.cedarjam.ui.select
import org.jetbrains.compose.resources.stringResource
import com.moly3.cedarjam.core.ui.uikit.CJSlider
import com.moly3.cedarjam.core.ui.uikit.CJText
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DialogImageCompressUI(dialog: DialogImageCompressService, input: ImageBitmap) {
    val compressedImageState = remember { mutableStateOf<ImageBitmap>(ImageBitmap(1, 1)) }
    val compressedImageBytesState = remember { mutableStateOf<ByteArray>(ByteArray(0)) }
    val originalImageSize = remember { mutableStateOf(0L) }
    val compressedImageSize = remember { mutableStateOf(0L) }
    val qualityState = remember { mutableStateOf(50) }
    val scope = rememberCoroutineScope()
    val leftButton = remember { FocusRequester() }
    val rightButton = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        rightButton.requestFocus()
    }
    // Compute original size once (encode at max quality, or use your own source bytes if available)
    LaunchedEffect(input) {
        withContext(io) {
            try {
                val originalBytes = dialog.imageTransform.convertToWebp(
                    imageBitmap = input,
                    quality = 100
                )
                originalImageSize.value = originalBytes?.size?.toLong() ?: 0L
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(qualityState.value) {
        withContext(io) {
            try {
                val bytes = dialog.imageTransform.convertToWebp(
                    imageBitmap = input,
                    quality = qualityState.value
                )
                if (bytes != null) {
                    compressedImageSize.value = bytes.size.toLong()
                    compressedImageBytesState.value = bytes
                    compressedImageState.value = dialog.imageTransform.decodeToImageBitmap(bytes)
                }
            } catch (_: Exception) {
            }
        }
    }


    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        CJText(text = stringResource(Res.string.compress), fontSize = 24.sp)
        Image(
            bitmap = input,
            modifier = Modifier.fillMaxWidth().weight(1f).flatClickable {
                scope.launch {
                    dialog.fullViewDialog.open(DialogFullViewMediaService.Input.Image(input))
                }
            },
            contentDescription = null
        )
        CJText(
            text = formatFileSize(originalImageSize.value),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        CJSlider(
            modifier = Modifier.fillMaxWidth(),
            value = qualityState.value.toFloat(),
            valueRange = 1f..99f,
            onValueChange = {
                qualityState.value = it.toInt()
            }
        )
        Image(
            bitmap = compressedImageState.value,
            modifier = Modifier.fillMaxWidth().weight(1f).flatClickable {
                scope.launch {
                    dialog.fullViewDialog.open(
                        DialogFullViewMediaService.Input.Image(
                            compressedImageState.value
                        )
                    )
                }
            },
            contentDescription = null
        )
        CJText(
            text = formatFileSize(compressedImageSize.value),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CJButton(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(leftButton)
                    .focusProperties {
                        right = rightButton
                    },
                text = stringResource(Res.string.select),
                backColor = LocalAppTheme.current.primaryColor,
                onClick = {
                    scope.launch {
                        dialog.setResult(compressedImageBytesState.value)
                    }
                })
            CJButton(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(rightButton)
                    .focusProperties {
                        left = leftButton
                    },
                text = stringResource(Res.string.cancel),
                onClick = {
                    scope.launch {
                        dialog.requestClose(null)
                    }
                })
        }
    }
}
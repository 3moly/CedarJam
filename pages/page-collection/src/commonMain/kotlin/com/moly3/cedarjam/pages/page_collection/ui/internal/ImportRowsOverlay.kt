package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.service.ImportParser
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.cancel
import com.moly3.cedarjam.ui.import_action
import com.moly3.cedarjam.ui.import_paste_hint
import com.moly3.cedarjam.ui.import_rows
import org.jetbrains.compose.resources.stringResource

/** Paste/CSV bulk-import overlay (E3.2): one item per line, columns by Tab/`;`/`,`. */
@Composable
internal fun ImportRowsOverlay(
    onImport: (String) -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalAppTheme.current
    var text by remember { mutableStateOf("") }
    val count = remember(text) { ImportParser.parse(text).size }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.colors.backgroundSecondary)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CJText(text = stringResource(Res.string.import_rows), fontSize = 18.sp, color = theme.colors.primaryFont)
                CJText(
                    text = "✕",
                    modifier = Modifier.clickable { onClose() },
                    color = theme.colors.secondaryFont,
                    fontSize = 16.sp,
                )
            }
            CJText(
                text = stringResource(Res.string.import_paste_hint),
                fontSize = 12.sp,
                color = theme.colors.secondaryFont,
            )
            NeumorphicShape(
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 320.dp),
                isPressed = true,
                buttonShape = RoundedCornerShape(8.dp),
                content = { _ ->
                    CJTextField(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        value = text,
                        singleLine = false,
                        onValueChange = { text = it },
                    )
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CJButton(text = stringResource(Res.string.cancel)) { onClose() }
                CJButton(text = if (count > 0) "${stringResource(Res.string.import_action)} $count" else stringResource(Res.string.import_action)) {
                    if (count > 0) onImport(text)
                }
            }
        }
    }
}

package com.moly3.cedarjam.pages.page_select_workspace.ui.internal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape

/** A workspace that exists on the server but not locally. Tapping it links + syncs it down. */
@Composable
internal fun ServerWorkspaceItem(
    name: String,
    onAdd: () -> Unit
) {
    NeumorphicShape(
        modifier = Modifier.padding(vertical = 4.dp),
        buttonShape = RoundedCornerShape(8.dp),
        onClick = onAdd,
        content = {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CJText(text = "↓", color = Color(0xFF2F88FF), fontSize = 16.sp)
                Column(
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CJText(text = name, fontSize = 16.sp)
                    CJText(
                        text = "Tap to add & sync from server",
                        fontSize = 12.sp,
                        color = LocalAppTheme.current.colors.secondaryFont
                    )
                }
            }
        }
    )
}

package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.pages.page_collection.Intent
import com.moly3.cedarjam.pages.page_collection.State
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.save_view
import org.jetbrains.compose.resources.stringResource

/**
 * Saved named filter views (E4.3). Each chip applies its stored
 * (search + completion + tag) combo; the ✕ deletes it. "Save view" opens an
 * inline name field that captures the current filters.
 */
@Composable
internal fun SavedViewsBar(
    state: State,
    onIntent: (Intent) -> Unit,
) {
    val theme = LocalAppTheme.current
    var naming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.savedViews.forEach { view ->
            Row(
                modifier = Modifier
                    .background(theme.colors.backgroundSecondary, RoundedCornerShape(12.dp))
                    .clickable { onIntent(Intent.ApplyView(view)) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CJText(text = view.name, fontSize = 13.sp, color = theme.colors.primaryFont)
                CJText(
                    text = "✕",
                    fontSize = 13.sp,
                    color = theme.colors.secondaryFont,
                    modifier = Modifier.clickable { onIntent(Intent.DeleteView(view)) },
                )
            }
        }

        if (naming) {
            CJTextField(
                modifier = Modifier.padding(start = 4.dp),
                value = name,
                singleLine = true,
                imeAction = ImeAction.Done,
                onAnyAction = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onIntent(Intent.SaveCurrentView(trimmed))
                    }
                    name = ""
                    naming = false
                },
                onValueChange = { name = it },
            )
        } else {
            CJButton(text = "+ " + stringResource(Res.string.save_view)) { naming = true }
        }
    }
}

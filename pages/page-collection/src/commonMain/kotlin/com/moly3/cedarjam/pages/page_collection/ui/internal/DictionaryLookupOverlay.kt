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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.dict_add
import com.moly3.cedarjam.ui.dict_lookup
import com.moly3.cedarjam.ui.dict_not_found
import com.moly3.cedarjam.ui.dict_search
import org.jetbrains.compose.resources.stringResource

/**
 * Dictionary lookup overlay (L8): type a word, search the free dictionary (in the collection's
 * language), preview the definition + phonetic, and add it as a card.
 */
@Composable
internal fun DictionaryLookupOverlay(
    result: DictionaryEntry?,
    isLoading: Boolean,
    onSearch: (String) -> Unit,
    onAdd: (DictionaryEntry) -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalAppTheme.current
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.colors.backgroundSecondary)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CJText(text = stringResource(Res.string.dict_lookup), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                CJText(
                    text = "✕",
                    modifier = Modifier.clickable { onClose() }.padding(horizontal = 8.dp),
                    color = theme.colors.secondaryFont,
                    fontSize = 16.sp,
                )
            }

            NeumorphicShape(
                modifier = Modifier.fillMaxWidth(),
                isPressed = true,
                buttonShape = RoundedCornerShape(12.dp),
                content = { _ ->
                    CJTextField(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        value = query,
                        onValueChange = { query = it },
                    )
                },
            )
            CJButton(text = stringResource(Res.string.dict_search)) {
                if (query.isNotBlank()) {
                    searched = true
                    onSearch(query.trim())
                }
            }

            when {
                isLoading -> CJText(text = "…", color = theme.colors.secondaryFont)
                result != null -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CJText(text = result.word, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    result.phonetic?.takeIf { it.isNotBlank() }?.let {
                        CJText(text = it, fontSize = 15.sp, color = theme.colors.secondaryFont)
                    }
                    result.definition?.takeIf { it.isNotBlank() }?.let {
                        CJText(text = it, fontSize = 14.sp)
                    }
                    CJButton(text = stringResource(Res.string.dict_add)) { onAdd(result) }
                }

                searched -> CJText(text = stringResource(Res.string.dict_not_found), color = theme.colors.secondaryFont)
            }
        }
    }
}

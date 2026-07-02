package com.moly3.cedarjam.pages.page_collection_row.ui.internal

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.request.EditRowFields
import com.moly3.cedarjam.core.ui.compositions.LocalTextStyle
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.service.TtsState
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.pages.page_collection_row.Intent

@Composable
internal fun NameField(
    collection: CollectionDTO?,
    collectionRow: CollectionRowDTO,
    scrollState: ScrollState,
    onIntent: (Intent) -> Unit
) {
    val startSize = 12f
    val textNameState = remember {
        mutableStateOf(TextFieldValue(collectionRow.name))
    }

    LaunchedEffect(collectionRow.name) {
        if (textNameState.value.text != collectionRow.name) {
            textNameState.value = textNameState.value.copy(text = collectionRow.name)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CJText(
                "Collections",
                color = LocalAppTheme.current.colors.secondaryFont,
                fontSize = startSize.sp,
                modifier = Modifier.clickable {
                    onIntent(Intent.OpenCollection)
                }
            )
            CJText("›", color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.5f), fontSize = (startSize + 2).sp)
            CJText(
                "${collection?.name}",
                color = LocalAppTheme.current.colors.secondaryFont,
                fontSize = startSize.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable {
                    onIntent(Intent.OpenCollection)
                }
            )
            CJText("›", color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.5f), fontSize = (startSize + 2).sp)
            CJText(
                "${collection?.viewType}",
                color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.7f),
                fontSize = startSize.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CJTextField(
                modifier = Modifier.weight(1f),
                textStyle = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Start,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalAppTheme.current.colors.primaryFont
                ),
                value = textNameState.value,
                singleLine = true,
                maxLines = 1,
                imeAction = ImeAction.Done,
                onValueChange = { textNameState.value = it },
                onAnyAction = {
                    if (textNameState.value.text.isNotEmpty()) {
                        onIntent(
                            Intent.Rename(
                                EditRowFields(
                                    name = textNameState.value.text
                                )
                            )
                        )
                    }
                }
            )
            val lang = collection?.language ?: "en"
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(LocalAppTheme.current.colors.backgroundSecondary)
                    .clickable { TtsState.speak(textNameState.value.text, lang) },
                contentAlignment = Alignment.Center
            ) {
                CJText(
                    text = "🔊",
                    fontSize = 18.sp
                )
            }
        }
    }
}
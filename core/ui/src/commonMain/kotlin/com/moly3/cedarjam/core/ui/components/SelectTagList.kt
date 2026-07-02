package com.moly3.cedarjam.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.moly3.cedarjam.core.ui.uikit.LocalBottomSheetScrollController
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJSearchTextField
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.no_tags_found
import com.moly3.cedarjam.ui.search_tags
import org.jetbrains.compose.resources.stringResource

@Composable
fun SelectTagList(
    modifier: Modifier = Modifier,
    tags: List<TagDTO>,
    tagLinksCountMap: Map<TagId, Int> = emptyMap(),
    currentTag: TagDTO?,
    currentTag2: TagDTO?,
    onSelectTag: (TagDTO) -> Unit
) {
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }

    val filteredTags = remember(tags, searchQuery.text) {
        tags.filter { it.name.contains(searchQuery.text, ignoreCase = true) }
    }

    val scrollController = LocalBottomSheetScrollController.current
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState.value) {
        scrollController?.invoke(scrollState.value == 0)
    }

    Column(
        modifier = modifier
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CJSearchTextField(
            modifier = Modifier.fillMaxWidth(),
            isSearchIcon = true,
            placeholderText = stringResource(Res.string.search_tags),
            value = searchQuery,
            onValueChange = { searchQuery = it }
        )

        Column(
            modifier = Modifier
                .height(300.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (filteredTags.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CJText(
                        text = stringResource(Res.string.no_tags_found),
                        color = LocalAppTheme.current.colors.secondaryFont,
                        fontSize = 13.sp
                    )
                }
            } else {
                for (tag in filteredTags) {
                    val isSelected = currentTag?.id == tag.id || currentTag2?.id == tag.id
                    val linkCount = tagLinksCountMap[tag.id] ?: 0

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) {
                                    LocalAppTheme.current.primaryColor.copy(alpha = 0.15f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) LocalAppTheme.current.primaryColor else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                onSelectTag(tag)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(tag.color, shape = CircleShape)
                        )

                        CJText(
                            text = tag.name,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = LocalAppTheme.current.colors.primaryFont,
                            fontSize = 13.sp
                        )

                        if (linkCount > 0) {
                            CJText(
                                text = "$linkCount",
                                color = LocalAppTheme.current.colors.secondaryFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
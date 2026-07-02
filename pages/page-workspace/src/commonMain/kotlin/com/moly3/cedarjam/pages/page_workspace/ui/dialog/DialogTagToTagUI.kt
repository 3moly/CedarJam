package com.moly3.cedarjam.pages.page_workspace.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.dialog.DialogTagToTagService
import com.moly3.cedarjam.core.domain.dialog.model.DialogTagToTagServiceData
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.components.SelectTagList
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.connect
import com.moly3.cedarjam.ui.connect_tags
import com.moly3.cedarjam.ui.first_tag
import com.moly3.cedarjam.ui.second_tag
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

@Composable
fun DialogTagToTagUI(workspaceSession: WorkspaceSession, dialog: DialogTagToTagService) {
    val scope = rememberCoroutineScope()

    val tags = workspaceSession.tagsFlow.collectAsState(listOf()).value
    val tagLinks = workspaceSession.tagLinksFlow.collectAsState(listOf()).value
    val tagAnnotations = workspaceSession.tagAnnotationsFlow.collectAsState(listOf()).value
    val tagCollectionRows = workspaceSession.tagCollectionRowsFlow.collectAsState(listOf()).value
    val tagToTags = workspaceSession.tagToTagsFlow.collectAsState(listOf()).value

    val tagLinksCountMap = remember(tagLinks, tagAnnotations, tagCollectionRows, tagToTags) {
        val map = mutableMapOf<TagId, Int>()
        tagLinks.forEach { map[it.tagId] = (map[it.tagId] ?: 0) + 1 }
        tagAnnotations.forEach { map[it.tagId] = (map[it.tagId] ?: 0) + 1 }
        tagCollectionRows.forEach { map[it.tagId] = (map[it.tagId] ?: 0) + 1 }
        tagToTags.forEach { 
            map[it.firstTagId] = (map[it.firstTagId] ?: 0) + 1
            map[it.secondTagId] = (map[it.secondTagId] ?: 0) + 1
        }
        map
    }

    val selectedTag1 = remember { mutableStateOf<TagDTO?>(null) }
    val selectedTag2 = remember { mutableStateOf<TagDTO?>(null) }
    val theme = LocalAppTheme.current

    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CJText(
            text = stringResource(Res.string.connect_tags),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = theme.colors.primaryFont
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CJText(
                    text = stringResource(Res.string.first_tag),
                    fontSize = 14.sp,
                    color = theme.colors.secondaryFont,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                SelectTagList(
                    modifier = Modifier.fillMaxWidth(),
                    tags = tags,
                    tagLinksCountMap = tagLinksCountMap,
                    currentTag = selectedTag1.value,
                    currentTag2 = selectedTag2.value,
                    onSelectTag = {
                        selectedTag1.value = it
                    }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CJText(
                    text = stringResource(Res.string.second_tag),
                    fontSize = 14.sp,
                    color = theme.colors.secondaryFont,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                SelectTagList(
                    modifier = Modifier.fillMaxWidth(),
                    tags = tags,
                    tagLinksCountMap = tagLinksCountMap,
                    currentTag = selectedTag2.value,
                    currentTag2 = selectedTag1.value,
                    onSelectTag = {
                        selectedTag2.value = it
                    }
                )
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            CJButton(
                text = stringResource(Res.string.connect),
                backColor = theme.primaryColor,
                fontColor = Color.White
            ) {
                scope.launch {
                    val tag1 = selectedTag1.value
                    val tag2 = selectedTag2.value

                    if (tag1 == null)
                        return@launch
                    if (tag2 == null)
                        return@launch

                    dialog.setResult(
                        DialogTagToTagServiceData(
                            firstTag = tag1,
                            secondTag = tag2
                        )
                    )
                }
            }
        }
    }
}
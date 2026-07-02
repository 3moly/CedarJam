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
import com.moly3.cedarjam.core.domain.dialog.DialogSelectTagService
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.components.SelectTagList
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.select
import com.moly3.cedarjam.ui.select_tag
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

@Composable
fun DialogSelectTagUI(
    dialog: DialogSelectTagService,
    workspaceSession: WorkspaceSession
) {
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

    val selectedTag = remember { mutableStateOf<TagDTO?>(null) }
    val theme = LocalAppTheme.current

    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CJText(
            text = stringResource(Res.string.select_tag),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = theme.colors.primaryFont
        )

        SelectTagList(
            modifier = Modifier.fillMaxWidth(),
            tags = tags,
            tagLinksCountMap = tagLinksCountMap,
            currentTag = selectedTag.value,
            currentTag2 = null,
            onSelectTag = {
                selectedTag.value = it
            }
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            CJButton(
                text = stringResource(Res.string.select),
                backColor = theme.primaryColor,
                fontColor = Color.White
            ) {
                scope.launch {
                    val tag1 = selectedTag.value

                    if (tag1 == null)
                        return@launch

                    dialog.setResult(
                        tag1
                    )
                }
            }
        }
    }
}
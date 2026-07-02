package com.moly3.cedarjam.pages.page_graph.ui.internal.settingsPanel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.config.GraphPartConfig
import com.moly3.cedarjam.core.domain.model.config.GroupLogic
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.flatClickable
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJButtonIcon
import com.moly3.cedarjam.core.ui.uikit.CJIOSwitch
import com.moly3.cedarjam.core.ui.uikit.CJSearchTextField
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.pages.page_graph.Intent
import com.moly3.cedarjam.pages.page_graph.ui.internal.SettingsSection
import vector.Settings

@Composable
fun EnableOption(text: String, value: Boolean, onClick: () -> Unit) {
    NeumorphicShape(
        isPressed = value,
        onClick = onClick,
        pressedIconColor = LocalAppTheme.current.colors.primaryFont,
        unpressedIconColor = LocalAppTheme.current.colors.secondaryFont,
        content = { color ->
            Box(
                Modifier.padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                CJText(modifier = Modifier, text = text, color = color)
            }
        }
    )
}

/** A compact icon toggle for node icons + image previews (same look as the mini-graph). */
@Composable
private fun ImagePreviewToggle(enabled: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) theme.primaryColor.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = rememberVectorPainter(vector.Image02),
            contentDescription = "Toggle node icons & image previews",
            modifier = Modifier.size(16.dp),
            colorFilter = ColorFilter.tint(if (enabled) theme.primaryColor else theme.colors.icon),
        )
    }
}

@Composable
fun BoxScope.SettingsPanel(
    zoom: Float,
    isShowSettings: Boolean,
    nodesCount: Int,
    partConfig: GraphPartConfig,
    onIntent: (Intent) -> Unit
) {
    val filterSearch = remember {
        mutableStateOf(TextFieldValue(partConfig.filter.search))
    }
    Column(
        modifier = Modifier
            .wstatusBarsPaddingCJ()
            .navigationBarsPaddingCJ()
            .padding(16.dp)
            .align(Alignment.TopEnd)
            .clip(RoundedCornerShape(8.dp))
            .background(LocalAppTheme.current.colors.backgroundSecondary)
            .verticalScroll(rememberScrollState())
    ) {
        val isFullSettingsState = remember { mutableStateOf(false) }
        val settingsWidth by animateDpAsState(
            targetValue = if (isShowSettings) 250.dp else 48.dp,
            label = "settingsWidth"
        )
        val isFullDef = remember(isFullSettingsState.value, isShowSettings) {
            isShowSettings && isFullSettingsState.value
        }
        Column(
            modifier = Modifier.let {
                if (isFullDef)
                    it.fillMaxWidth()
                else
                    it.width(settingsWidth)
            }.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isShowSettings) {
                    CJButtonIcon(imageVector = vector.ArrowLeft, onClick = {
                        isFullSettingsState.value = !isFullSettingsState.value
                    })
                    CJText(text = "Nodes: ${nodesCount}", modifier = Modifier.weight(1f))
                    // Quick toggle for node icons + image previews, right beside the
                    // gear that opens the full settings (mirrors the mini-graph toggle).
                    ImagePreviewToggle(
                        enabled = partConfig.filter.isShowImages,
                        onClick = {
                            onIntent(
                                Intent.SetFilter(
                                    partConfig.filter.copy(isShowImages = !partConfig.filter.isShowImages)
                                )
                            )
                        }
                    )
                }
                CJButtonIcon(imageVector = Settings, onClick = {
                    onIntent(Intent.SetIsShowSettings(!isShowSettings))
                })
            }
            if (isShowSettings) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CJButton(text = "Configs", onClick = {
                        onIntent(Intent.OpenConfigs)
                    })
                }
            }

            AnimatedVisibility(
                visible = isShowSettings,
                // 2. Explicitly define the enter/exit transitions to fade and scale vertically
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
            ) {
                Column {
                    Column(
                        modifier = Modifier
//                            .requiredWidth(234.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            CJText(text = "is moving nodes:", modifier = Modifier.weight(1f))
                            CJIOSwitch(
                                modifier = Modifier,
                                height = 24,
                                checked = partConfig.config.isMoving,
                                onCheckedChange = {
                                    onIntent(
                                        Intent.SetGraphSettings(
                                            partConfig.config.copy(isMoving = !partConfig.config.isMoving)
                                        )
                                    )
                                })
                        }

                        CJSearchTextField(
                            modifier = Modifier
                                .fillMaxWidth(),
                            isSearchIcon = true,
                            placeholderText = "Search...",
                            value = filterSearch.value,
                            onValueChange = {
                                filterSearch.value = it
                                onIntent(Intent.SetFilter(partConfig.filter.copy(search = it.text)))
                            }
                        )

                        SettingsSection(
                            title = "Filter"
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                EnableOption(
                                    text = "directories",
                                    value = partConfig.filter.isShowDirectories,
                                    onClick = {
                                        onIntent(
                                            Intent.SetFilter(
                                                partConfig.filter.copy(
                                                    isShowDirectories = !partConfig.filter.isShowDirectories
                                                )
                                            )
                                        )
                                    }
                                )
                                EnableOption(
                                    text = "tags",
                                    value = partConfig.filter.isTags,

                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isTags = !partConfig.filter.isTags)))
                                    }
                                )
                                EnableOption(
                                    text = "orphans",
                                    value = partConfig.filter.isOrphans,

                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isOrphans = !partConfig.filter.isOrphans)))
                                    }
                                )
                                EnableOption(
                                    text = "mastery",
                                    value = partConfig.filter.isColorByMastery,
                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isColorByMastery = !partConfig.filter.isColorByMastery)))
                                    }
                                )
                                EnableOption(
                                    text = "annotations",
                                    value = partConfig.filter.isAnnotations,
                                    onClick = {
                                        onIntent(
                                            Intent.SetFilter(
                                                partConfig.filter.copy(
                                                    isAnnotations = !partConfig.filter.isAnnotations
                                                )
                                            )
                                        )
                                    }
                                )
                                EnableOption(
                                    text = "collections",
                                    value = partConfig.filter.isCollections,
                                    onClick = {
                                        onIntent(
                                            Intent.SetFilter(
                                                partConfig.filter.copy(
                                                    isCollections = !partConfig.filter.isCollections
                                                )
                                            )
                                        )
                                    }
                                )
                                EnableOption(
                                    text = "rows",
                                    value = partConfig.filter.isRows,
                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isRows = !partConfig.filter.isRows)))
                                    }
                                )
                                EnableOption(
                                    text = "real files only",
                                    value = partConfig.filter.isRealFiles,
                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isRealFiles = !partConfig.filter.isRealFiles)))
                                    }
                                )
                                EnableOption(
                                    text = "images",
                                    value = partConfig.filter.isShowImages,
                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isShowImages = !partConfig.filter.isShowImages)))
                                    }
                                )
                                EnableOption(
                                    text = "index file content",
                                    value = partConfig.filter.isIndexFileContent,
                                    onClick = {
                                        onIntent(Intent.SetFilter(partConfig.filter.copy(isIndexFileContent = !partConfig.filter.isIndexFileContent)))
                                    }
                                )
                                EnableOption(
                                    text = "gradations",
                                    value = partConfig.filter.isGradations,
                                    onClick = {
                                        onIntent(
                                            Intent.SetFilter(
                                                partConfig.filter.copy(
                                                    isGradations = !partConfig.filter.isGradations
                                                )
                                            )
                                        )
                                    }
                                )
                            }
                        }
                        SettingsSection(
                            title = "Groups ${partConfig.groups.size}",
                            menuContent = {
                                CJIOSwitch(
                                    modifier = Modifier,
                                    height = 24,
                                    checked = partConfig.config.groupSettings.enabled,
                                    onCheckedChange = {
                                        val groups =
                                            partConfig.config.groupSettings.copy(enabled = !partConfig.config.groupSettings.enabled)
                                        onIntent(
                                            Intent.SetGraphSettings(
                                                partConfig.config.copy(
                                                    groupSettings = groups
                                                )
                                            )
                                        )
                                    })
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for ((index, group) in partConfig.groups.withIndex()) {
                                    fun changeGroup(change: (GroupLogic) -> GroupLogic) {
                                        onIntent(
                                            Intent.SetGroups(
                                                partConfig.groups.mapIndexed { i, g ->
                                                    if (i == index) change(g) else g
                                                }
                                            )
                                        )
                                    }

                                    // key the remembered state to index so it doesn't bind to the wrong row
                                    val groupSearch = remember(index) {
                                        mutableStateOf(TextFieldValue(group.name))
                                    }
                                    val filterGroupSearch = remember(index) {
                                        mutableStateOf(TextFieldValue(group.filter))
                                    }

                                    SettingsSection(
                                        title = group.name,
                                        accentColor = group.color,
                                        menuContent = {
                                            CJIOSwitch(
                                                modifier = Modifier,
                                                height = 24,
                                                checked = group.isVisible,
                                                onCheckedChange = {
                                                    changeGroup {
                                                        group.copy(isVisible = !group.isVisible)
                                                    }
                                                })
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier.border(
                                                1.dp,
                                                Color.White,
                                                shape = RoundedCornerShape(8.dp)
                                            ).padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {

                                            CJSearchTextField(
                                                modifier = Modifier.fillMaxWidth(),
                                                isSearchIcon = false,
                                                placeholderText = "Group name...",
                                                value = groupSearch.value,
                                                onValueChange = {
                                                    groupSearch.value = it
                                                    changeGroup {
                                                        group.copy(name = groupSearch.value.text)
                                                    }
                                                }
                                            )
                                            CJSearchTextField(
                                                modifier = Modifier.fillMaxWidth(),
                                                isSearchIcon = false,
                                                placeholderText = "Group name...",
                                                value = filterGroupSearch.value,
                                                onValueChange = {
                                                    filterGroupSearch.value = it
                                                    changeGroup {
                                                        group.copy(filter = filterGroupSearch.value.text)
                                                    }
                                                }
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CJText(
                                                    text = "Is Land:",
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CJIOSwitch(
                                                    modifier = Modifier,
                                                    height = 24,
                                                    checked = group.isLand,
                                                    onCheckedChange = {
                                                        changeGroup {
                                                            group.copy(isLand = !group.isLand)
                                                        }
                                                    })
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CJButtonIcon(
                                                    modifier = Modifier,
                                                    imageVector = vector.TrashCan,
                                                    onClick = {
                                                        onIntent(Intent.DeleteGroup(groupName = group.name))
                                                    }
                                                )
                                                Box(Modifier.weight(1f))
                                                Box(
                                                    Modifier.size(24.dp).background(
                                                        group.color,
                                                        shape = RoundedCornerShape(24.dp)
                                                    ).flatClickable {
                                                        onIntent(
                                                            Intent.SetGroupColor(
                                                                groupName = group.name,
                                                                color = group.color
                                                            )
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                CJButton(
                                    modifier = Modifier,
                                    text = "Add group"
                                ) {
                                    val groups = partConfig.groups.toMutableList()
                                    val uniqueName = ""
                                    groups.add(
                                        GroupLogic(
                                            isLand = true,
                                            name = "hoho",
                                            filter = "type:tag",
                                            color = Color.Yellow,
                                            isVisible = true
                                        )
                                    )
                                    onIntent(Intent.SetGroups(groups))
                                }
                            }

//
                        }

                        GraphViewSettingsSection(zoom = zoom, settings = partConfig.config, onIntent = onIntent)
                        GraphEdgeSettingsSection(settings = partConfig.config, onIntent = onIntent)
                        GraphTextSettingsSection(settings = partConfig.config, onIntent = onIntent)
                        GraphSelectionSettingsSection(settings = partConfig.config, onIntent = onIntent)
                        GraphZoomSettingsSection(settings = partConfig.config, onIntent = onIntent)
                        GraphWatchSettingsSection(settings = partConfig.config, onIntent = onIntent)
                        GraphThemeSettingsSection(settings = partConfig.config, onIntent = onIntent)

                        if (partConfig.config.groupSettings.enabled) {
                            GraphGroupSettingsSection(settings = partConfig.config, onIntent = onIntent)
                        }
                    }
                }
            }
        }
    }
}
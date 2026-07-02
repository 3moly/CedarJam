package com.moly3.cedarjam.pages.page_tab

import androidx.compose.runtime.Immutable
import com.moly3.cedarjam.navigation.NavigationComponent
import com.moly3.cedarjam.pages.page_collection.CollectionComponent
import com.moly3.cedarjam.pages.page_collection_row.CollectionRowComponent
import com.moly3.cedarjam.pages.page_file.FileComponent
import com.moly3.cedarjam.pages.page_graph.GraphComponent
import com.moly3.cedarjam.pages.page_home.HomeComponent
import com.moly3.cedarjam.pages.page_stats.StatsComponent
import com.moly3.cedarjam.pages.page_annotations.AnnotationsComponent
import com.moly3.cedarjam.pages.page_training.TrainingComponent
import com.moly3.cedarjam.ui.pages.tag.TagComponent
import com.moly3.cedarjam.ui.pages.tags.TagsComponent
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.navigation.NavigationInstance
import com.moly3.cedarjam.navigation.NavigationParent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Immutable
interface TabComponent : NavigationComponent<TabComponent.Child>, NavigationParent {
    val nameFlow: Flow<PageNameData?>
    val state: StateFlow<State>
    fun onIntent(intent: Intent)
    val labels: Flow<Label>

    sealed class Child : NavigationInstance {

        class Home(override val component: HomeComponent) : Child()
        class Graph(override val component: GraphComponent) : Child()
        class Stats(override val component: StatsComponent) : Child()
        class Annotations(override val component: AnnotationsComponent) : Child()
        class Training(override val component: TrainingComponent) : Child()
        class File(override val component: FileComponent) : Child()
        class Collection(override val component: CollectionComponent) : Child()
        class CollectionRow(override val component: CollectionRowComponent) : Child()
        class Tags(override val component: TagsComponent) : Child()
        class Tag(override val component: TagComponent) : Child()
    }
}
package com.moly3.cedarjam.pages.page_stats

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.WorkspaceStats
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionPageInput
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.Route
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedInject
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

private const val HISTORY_LIMIT = 100

@OptIn(ExperimentalCoroutinesApi::class)
@AssistedInject
class StatsComponentImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted private val workspaceSession: WorkspaceSession,
    private val navigator: Navigator,
) : StatsComponent,
    ComponentContext by componentContext {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        lifecycle.doOnDestroy { scope.cancel() }
    }

    override fun openCollection(id: CollectionId) {
        navigator.navigate(Route.Collection(CollectionPageInput(collectionId = id)))
    }

    private val now = nowInMs()

    private val statsFlow = workspaceSession.workspaceEnvStateFlow.flatMapLatest { env ->
        env.getWorkspaceStatsFlow(now = now, since = now - 7 * DAY_MS)
    }

    override val state: StateFlow<StatsState> =
        combine(
            workspaceSession.collectionRowsFlow,
            workspaceSession.collectionsFlow,
            statsFlow
        ) { rows, collections, stats ->
            computeState(rows, collections, stats)
        }
            .flowOn(io)
            .stateIn(scope, SharingStarted.Eagerly, StatsState())

    private fun computeState(
        rows: List<CollectionRowDTO>,
        collections: List<CollectionDTO>,
        stats: WorkspaceStats
    ): StatsState {
        val collectionNames = collections.associate { it.id to it.name }

        // "Active" = due-now cards (never-scheduled new cards or those past their review
        // time) within SRS-enabled collections only — i.e. exactly what Study would offer.
        val rowsByCollection = rows.groupBy { it.collectionId }
        val activeByCollection = collections
            .filter { it.srsEnabled }
            .map { col ->
                val active = rowsByCollection[col.id].orEmpty().count { row ->
                    val next = row.nextReviewTime
                    next == null || next <= now
                }
                CollectionActiveCount(collectionId = col.id, name = col.name, activeCount = active)
            }
            .sortedByDescending { it.activeCount }
            .toPersistentList()
        val activeCardsTotal = activeByCollection.sumOf { it.activeCount }

        var newCount = 0
        var matureCount = 0
        var reviewedCount = 0
        var totalReviews = 0L
        val reviewsByDay = HashMap<Long, Int>()
        val addedByDay = HashMap<Long, Int>()

        for (row in rows) {
            val reviews = row.reviewCount ?: 0L
            totalReviews += reviews
            val isReviewed = row.lastReviewedTime != null || reviews > 0L
            if (!isReviewed) newCount++ else reviewedCount++
            if ((row.intervalDays ?: 0.0) >= 21.0) matureCount++

            row.lastReviewedTime?.let { t ->
                val day = t / DAY_MS
                reviewsByDay[day] = (reviewsByDay[day] ?: 0) + 1
            }
            val createdDay = row.createdTime / DAY_MS
            addedByDay[createdDay] = (addedByDay[createdDay] ?: 0) + 1
        }
        val learningCount = (reviewedCount - matureCount).coerceAtLeast(0)

        val history = rows.asSequence()
            .filter { it.lastReviewedTime != null }
            .sortedByDescending { it.lastReviewedTime }
            .take(HISTORY_LIMIT)
            .map { row ->
                ReviewHistoryEntry(
                    rowId = row.id,
                    collectionId = row.collectionId,
                    word = row.name,
                    collectionName = collectionNames[row.collectionId] ?: "",
                    reviewedTime = row.lastReviewedTime ?: 0L,
                    reviewCount = row.reviewCount ?: 0L,
                    outcome = row.reviewOutcome(),
                )
            }
            .toList()
            .toPersistentList()

        return StatsState(
            stats = stats,
            newCount = newCount,
            learningCount = learningCount,
            matureCount = matureCount,
            reviewedCount = reviewedCount,
            totalReviews = totalReviews,
            streakDays = computeStreak(reviewsByDay, now / DAY_MS),
            reviewsByDay = reviewsByDay.toPersistentMap(),
            addedByDay = addedByDay.toPersistentMap(),
            history = history,
            activeCardsTotal = activeCardsTotal,
            activeByCollection = activeByCollection,
        )
    }

    /** Consecutive active days counting back from today (today optional, yesterday onward required). */
    private fun computeStreak(byDay: Map<Long, Int>, today: Long): Int {
        if (byDay.isEmpty()) return 0
        var streak = 0
        var day = if ((byDay[today] ?: 0) > 0) today else today - 1
        while ((byDay[day] ?: 0) > 0) {
            streak++
            day--
        }
        return streak
    }
}

package com.moly3.cedarjam.pages.page_stats

import androidx.compose.runtime.Immutable
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.WorkspaceStats
import com.moly3.cedarjam.core.domain.service.ReviewScheduler
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

/** One UTC day == this many milliseconds; used to bucket review activity. */
const val DAY_MS: Long = 86_400_000L

/**
 * How well a card is retained, derived from its SM-2 ease/lapse state (the raw
 * Again/Hard/Good/Easy grade isn't stored). Drives the history colour:
 * Easy → green … Again → red.
 */
enum class ReviewOutcome { Again, Hard, Good, Easy }

/** Derive the outcome from the card's current spaced-repetition state. */
fun CollectionRowDTO.reviewOutcome(): ReviewOutcome {
    val reviewed = (reviewCount ?: 0L) > 0
    // A graduated card knocked back to "due now" (interval 0) is currently failing.
    if (reviewed && (intervalDays ?: 0.0) <= 0.0) return ReviewOutcome.Again
    val ease = easeFactor ?: ReviewScheduler.DEFAULT_EASE
    return when {
        ease >= 2.60 -> ReviewOutcome.Easy
        ease >= 2.45 -> ReviewOutcome.Good
        ease >= 2.10 -> ReviewOutcome.Hard
        else -> ReviewOutcome.Again
    }
}

/** Active (due-now) card count for one SRS-enabled collection. */
@Immutable
data class CollectionActiveCount(
    val collectionId: CollectionId,
    val name: String,
    val activeCount: Int,
)

@Immutable
data class ReviewHistoryEntry(
    val rowId: RowId,
    val collectionId: CollectionId,
    val word: String,
    val collectionName: String,
    val reviewedTime: Long,
    val reviewCount: Long,
    val outcome: ReviewOutcome,
)

@Immutable
data class StatsState(
    val stats: WorkspaceStats = WorkspaceStats(),
    /** Never reviewed yet. */
    val newCount: Int = 0,
    /** Reviewed at least once but interval still short. */
    val learningCount: Int = 0,
    /** Interval >= 21 days — well retained. */
    val matureCount: Int = 0,
    /** Reviewed at least once. */
    val reviewedCount: Int = 0,
    val totalReviews: Long = 0,
    /** Consecutive days (ending today/yesterday) that had review activity. */
    val streakDays: Int = 0,
    /** dayIndex (epochMs / DAY_MS) -> number of cards reviewed that day. */
    val reviewsByDay: ImmutableMap<Long, Int> = persistentMapOf(),
    /** dayIndex -> number of cards created that day. */
    val addedByDay: ImmutableMap<Long, Int> = persistentMapOf(),
    /** Most recently reviewed words first. */
    val history: ImmutableList<ReviewHistoryEntry> = persistentListOf(),
    /** Total due-now cards across all SRS-enabled collections. */
    val activeCardsTotal: Int = 0,
    /** Per-collection due-now counts (SRS-enabled collections only), most active first. */
    val activeByCollection: ImmutableList<CollectionActiveCount> = persistentListOf(),
)

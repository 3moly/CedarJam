package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import kotlin.math.roundToLong

/** How well the user recalled a card during review (Anki-style four-button grade). */
enum class ReviewRating { Again, Hard, Good, Easy }

/** The spaced-repetition state of a card, decoupled from storage. */
data class CardState(
    val intervalDays: Double?,
    val easeFactor: Double?,
    val reviewCount: Long?,
    val lapses: Long?,
)

/** The next state of a card after grading it. */
data class ScheduledCard(
    val intervalDays: Double,
    val easeFactor: Double,
    val reviewCount: Long,
    val lapses: Long,
    val nextReviewTime: Long,
)

fun CollectionRowDTO.toCardState(): CardState =
    CardState(intervalDays, easeFactor, reviewCount, lapses)

fun NoteReviewDTO.toCardState(): CardState =
    CardState(intervalDays, easeFactor, reviewCount, lapses)

/**
 * A small, pure SM-2 / Anki-style spaced-repetition scheduler (E2.2).
 *
 * Intervals are whole days. A card with `reviewCount == 0` (or no interval) is
 * "new"; `Again` always sends a card back to "due now" (interval 0) and, for a
 * card that had graduated, counts a lapse and drops the ease.
 */
object ReviewScheduler {
    const val MIN_EASE = 1.3
    const val DEFAULT_EASE = 2.5
    const val EASY_BONUS = 1.3
    const val HARD_MULTIPLIER = 1.2
    private const val MS_PER_DAY = 86_400_000L

    fun schedule(state: CardState, rating: ReviewRating, now: Long): ScheduledCard {
        val isNew = (state.reviewCount ?: 0L) <= 0L || state.intervalDays == null
        val ease = state.easeFactor ?: DEFAULT_EASE
        val interval = state.intervalDays ?: 0.0
        val lapses = state.lapses ?: 0L

        var newEase = ease
        var newLapses = lapses
        val newInterval: Double

        if (isNew) {
            newInterval = when (rating) {
                ReviewRating.Again -> 0.0
                ReviewRating.Hard -> 1.0
                ReviewRating.Good -> 1.0
                ReviewRating.Easy -> 4.0
            }
        } else {
            when (rating) {
                ReviewRating.Again -> {
                    newInterval = 0.0
                    newEase = ease - 0.20
                    newLapses = lapses + 1
                }

                ReviewRating.Hard -> {
                    newInterval = interval * HARD_MULTIPLIER
                    newEase = ease - 0.15
                }

                ReviewRating.Good -> newInterval = interval * ease

                ReviewRating.Easy -> {
                    newInterval = interval * ease * EASY_BONUS
                    newEase = ease + 0.15
                }
            }
        }

        newEase = newEase.coerceAtLeast(MIN_EASE)
        // Whole-day intervals; a graduating card waits at least a day, while
        // `Again` (interval 0) stays due in the current session.
        val roundedInterval =
            if (newInterval <= 0.0) 0.0 else newInterval.roundToLong().coerceAtLeast(1L).toDouble()
        val nextReviewTime = now + (roundedInterval * MS_PER_DAY).toLong()

        return ScheduledCard(
            intervalDays = roundedInterval,
            easeFactor = newEase,
            reviewCount = (state.reviewCount ?: 0L) + 1,
            lapses = newLapses,
            nextReviewTime = nextReviewTime,
        )
    }
}

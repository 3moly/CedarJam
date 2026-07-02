import com.moly3.cedarjam.core.domain.service.CardState
import com.moly3.cedarjam.core.domain.service.ReviewRating
import com.moly3.cedarjam.core.domain.service.ReviewScheduler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReviewSchedulerTest {

    private val now = 1_000_000_000_000L
    private val day = 86_400_000L

    private fun newCard() = CardState(null, null, null, null)
    private fun review(intervalDays: Double, ease: Double, count: Long, lapses: Long = 0) =
        CardState(intervalDays, ease, count, lapses)

    @Test
    fun newCardGoodGraduatesToOneDay() {
        val r = ReviewScheduler.schedule(newCard(), ReviewRating.Good, now)
        assertEquals(1.0, r.intervalDays)
        assertEquals(1L, r.reviewCount)
        assertEquals(ReviewScheduler.DEFAULT_EASE, r.easeFactor)
        assertEquals(now + day, r.nextReviewTime)
    }

    @Test
    fun newCardEasyJumpsToFourDays() {
        val r = ReviewScheduler.schedule(newCard(), ReviewRating.Easy, now)
        assertEquals(4.0, r.intervalDays)
        assertEquals(now + 4 * day, r.nextReviewTime)
    }

    @Test
    fun newCardAgainStaysDueNow() {
        val r = ReviewScheduler.schedule(newCard(), ReviewRating.Again, now)
        assertEquals(0.0, r.intervalDays)
        assertEquals(now, r.nextReviewTime)
    }

    @Test
    fun reviewGoodMultipliesByEase() {
        val r = ReviewScheduler.schedule(review(10.0, 2.5, count = 3), ReviewRating.Good, now)
        assertEquals(25.0, r.intervalDays) // 10 * 2.5
        assertEquals(4L, r.reviewCount)
    }

    @Test
    fun reviewAgainCausesLapseAndLowersEase() {
        val r = ReviewScheduler.schedule(review(20.0, 2.5, count = 5, lapses = 1), ReviewRating.Again, now)
        assertEquals(0.0, r.intervalDays)
        assertEquals(2L, r.lapses)
        assertTrue(r.easeFactor < 2.5)
    }

    @Test
    fun reviewEasyRaisesEaseAndAddsBonus() {
        val r = ReviewScheduler.schedule(review(10.0, 2.5, count = 3), ReviewRating.Easy, now)
        // 10 * 2.5 * 1.3 = 32.5 -> rounds to 33
        assertEquals(33.0, r.intervalDays)
        assertTrue(r.easeFactor > 2.5)
    }

    @Test
    fun easeNeverDropsBelowFloor() {
        var state = review(5.0, ReviewScheduler.MIN_EASE, count = 4)
        // Hammer Hard repeatedly; ease must clamp at the floor.
        repeat(5) {
            val r = ReviewScheduler.schedule(state, ReviewRating.Hard, now)
            state = CardState(r.intervalDays, r.easeFactor, r.reviewCount, r.lapses)
        }
        assertEquals(ReviewScheduler.MIN_EASE, state.easeFactor)
    }

    @Test
    fun intervalsAreWholeDays() {
        val r = ReviewScheduler.schedule(review(3.0, 2.3, count = 2), ReviewRating.Good, now)
        assertEquals(r.intervalDays, r.intervalDays.toLong().toDouble()) // 3 * 2.3 = 6.9 -> 7
        assertEquals(7.0, r.intervalDays)
    }
}

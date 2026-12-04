package gomeng.dev.stashplayer.feature.performers

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.PerformerCardModel
import gomeng.dev.stashplayer.core.model.PerformerDetailModel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PerformerInfoTest {
    private val card = PerformerCardModel(id = "1", name = "Jo")

    @Test
    fun factsShowAgeAndSkipBlanks() {
        val detail = PerformerDetailModel(card = card, birthdate = "1995-06-15", country = " ", heightCm = 168, eyeColor = "Green")
        val facts = performerFacts(detail, today = LocalDate.of(2026, 12, 4))
        assertEquals(
            listOf(R.string.performer_info_born to "1995-06-15 · 31", R.string.performer_info_height to "168 cm", R.string.performer_info_eyes to "Green"),
            facts,
        )
    }

    @Test
    fun anUnreadableBirthdateStaysAsIs() {
        val facts = performerFacts(PerformerDetailModel(card = card, birthdate = "1990"), today = LocalDate.of(2026, 1, 1))
        assertEquals(listOf(R.string.performer_info_born to "1990"), facts)
    }
}

package app.homelibrary

import app.homelibrary.domain.RatingRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingRulesTest {
    @Test
    fun hiddenCriterionIsNeverShown() {
        assertFalse(RatingRules.visible(hidden = true, hideForNew = false, score = 4))
        assertFalse(RatingRules.visible(hidden = true, hideForNew = true, score = null))
    }

    @Test
    fun hideForNewKeepsExistingScores() {
        assertFalse(RatingRules.visible(hidden = false, hideForNew = true, score = null))
        assertTrue(RatingRules.visible(hidden = false, hideForNew = true, score = 3))
        assertTrue(RatingRules.visible(hidden = false, hideForNew = false, score = null))
    }

    @Test
    fun onlyCustomCriteriaCanBeDeleted() {
        assertFalse(RatingRules.canDelete(builtIn = true))
        assertTrue(RatingRules.canDelete(builtIn = false))
        assertTrue(RatingRules.needsDeleteConfirm(hasRatings = true))
        assertFalse(RatingRules.needsDeleteConfirm(hasRatings = false))
    }
}

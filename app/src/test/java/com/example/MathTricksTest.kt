package com.example

import com.example.data.FactMasteryEntity
import com.example.data.MasteryTier
import com.example.data.MathTricks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathTricksTest {

    @Test
    fun allTables12To19HaveValidBreakdownsAndDistractors() {
        for (table in 12..19) {
            val secret = MathTricks.tableSecret(table)
            assertTrue(secret.formulaHint.isNotBlank())
            for (m in 1..10) {
                val product = table * m
                val breakdown = MathTricks.stepBreakdown(table, m)
                assertTrue("Breakdown should end with product $product", breakdown.endsWith("= $product"))

                val distractors = MathTricks.generateDistractors(table, m, count = 3)
                assertEquals(3, distractors.size)
                assertFalse(product in distractors)
                assertEquals(3, distractors.distinct().size)
            }
        }
    }

    @Test
    fun spacedRepetitionPromotesAndDemotesCorrectly() {
        var fact = FactMasteryEntity(
            factKey = "17_8",
            tableNum = 17,
            multiplier = 8
        )
        assertEquals(MasteryTier.NEW, fact.tier)

        val now = 1_700_000_000_000L
        repeat(4) { idx ->
            fact = MathTricks.applySpacedRepetition(fact, isCorrect = true, responseMs = 1800L, nowMillis = now + idx * 1000L)
        }
        assertEquals(MasteryTier.MASTERED, fact.tier)
        assertTrue(fact.intervalDays >= 3)

        val missed = MathTricks.applySpacedRepetition(fact, isCorrect = false, responseMs = 6000L, nowMillis = now + 10_000L)
        assertEquals(0, missed.streak)
        assertEquals(0, missed.intervalDays)
        assertEquals(MasteryTier.LEARNING, missed.tier)
    }
}

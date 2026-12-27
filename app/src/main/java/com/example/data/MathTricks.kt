package com.example.data

import kotlin.math.abs
import kotlin.random.Random

data class TableTrickInfo(
    val tableNum: Int,
    val title: String,
    val formulaHint: String,
    val patternTip: String
)

object MathTricks {
    val tablesRange: IntRange = 12..19
    val multipliersRange: IntRange = 1..10

    fun factKey(tableNum: Int, multiplier: Int): String = "${tableNum}_${multiplier}"

    fun tableSecret(tableNum: Int): TableTrickInfo = when (tableNum) {
        12 -> TableTrickInfo(
            tableNum = 12,
            title = "Ten + Double",
            formulaHint = "12 × n = (10 × n) + (2 × n)",
            patternTip = "Last digits cycle in even pairs: 2, 4, 6, 8, 0 — easy to double-check!"
        )
        13 -> TableTrickInfo(
            tableNum = 13,
            title = "Ten + Triple",
            formulaHint = "13 × n = (10 × n) + (3 × n)",
            patternTip = "Think of 13 × n as shifting n left by a zero, then adding triple n."
        )
        14 -> TableTrickInfo(
            tableNum = 14,
            title = "Double the Seven",
            formulaHint = "14 × n = 2 × (7 × n) or 10n + 4n",
            patternTip = "Every answer is even! Double your 7s table, or add 10n + 4n."
        )
        15 -> TableTrickInfo(
            tableNum = 15,
            title = "Add Half of 10×n",
            formulaHint = "15 × n = (10 × n) + (5 × n)",
            patternTip = "Multiply by 10, then add half of that number! Even multipliers always end in 0; odd end in 5."
        )
        16 -> TableTrickInfo(
            tableNum = 16,
            title = "Ten + Six (or Double 8)",
            formulaHint = "16 × n = (10 × n) + (6 × n)",
            patternTip = "Every product ends in 6, 2, 8, 4, 0 repeating. Double the 8s table for instant recall."
        )
        17 -> TableTrickInfo(
            tableNum = 17,
            title = "Ten + Seven",
            formulaHint = "17 × n = (10 × n) + (7 × n)",
            patternTip = "Break 17 into 10 + 7. For n ≥ 6, try (20 × n) − (3 × n) as a shortcut!"
        )
        18 -> TableTrickInfo(
            tableNum = 18,
            title = "Twenty Minus Double",
            formulaHint = "18 × n = (20 × n) − (2 × n)",
            patternTip = "Multiply by 20 first, then subtract 2 × n. Unit digits step down by 2: 8, 6, 4, 2, 0."
        )
        19 -> TableTrickInfo(
            tableNum = 19,
            title = "Twenty Minus One",
            formulaHint = "19 × n = (20 × n) − n",
            patternTip = "Tens digits go up by odd numbers (1, 3, 5, 7, 9, 11, 13, 15, 17, 19) while ones count down 9→0!"
        )
        else -> TableTrickInfo(
            tableNum = tableNum,
            title = "Split Tens & Ones",
            formulaHint = "$tableNum × n = (10 × n) + (${tableNum - 10} × n)",
            patternTip = "Break the teen number into 10 and its ones digit."
        )
    }

    fun stepBreakdown(tableNum: Int, multiplier: Int): String {
        val product = tableNum * multiplier
        return when (tableNum) {
            15 -> {
                val tenX = 10 * multiplier
                val half = tenX / 2
                "10×$multiplier ($tenX) + half ($half) = $product"
            }
            18 -> {
                val twentyX = 20 * multiplier
                val twoX = 2 * multiplier
                "20×$multiplier ($twentyX) − 2×$multiplier ($twoX) = $product"
            }
            19 -> {
                val twentyX = 20 * multiplier
                "20×$multiplier ($twentyX) − $multiplier = $product"
            }
            else -> {
                val ones = tableNum - 10
                val tenX = 10 * multiplier
                val onesX = ones * multiplier
                "10×$multiplier ($tenX) + $ones×$multiplier ($onesX) = $product"
            }
        }
    }

    /**
     * Generates plausible near-miss distractors (off by ±10, ±2, ±tableNum, or swapped unit digits)
     * so dodging questions actually sharpen precision rather than offering obvious wrong answers.
     */
    fun generateDistractors(tableNum: Int, multiplier: Int, count: Int = 3): List<Int> {
        val answer = tableNum * multiplier
        val candidates = linkedSetOf<Int>()
        val offsets = listOf(
            tableNum, -tableNum,
            10, -10,
            multiplier, -multiplier,
            2, -2,
            4, -4,
            10 - tableNum, tableNum - 10,
            20, -20
        ).shuffled()

        for (delta in offsets) {
            val candidate = answer + delta
            if (candidate > 10 && candidate != answer && candidate !in candidates) {
                candidates.add(candidate)
            }
            if (candidates.size >= count + 2) break
        }
        while (candidates.size < count) {
            val randomDelta = Random.nextInt(-18, 19)
            val candidate = answer + randomDelta
            if (candidate > 10 && candidate != answer && abs(candidate - answer) <= 35) {
                candidates.add(candidate)
            }
        }
        return candidates.take(count).shuffled()
    }

    fun generateMissingFactorDistractors(correctMultiplier: Int, count: Int = 3): List<Int> {
        val pool = (1..12).filter { it != correctMultiplier }.shuffled()
        return pool.take(count)
    }

    fun applySpacedRepetition(
        existing: FactMasteryEntity,
        isCorrect: Boolean,
        responseMs: Long,
        nowMillis: Long
    ): FactMasteryEntity {
        val newAttempts = existing.attempts + 1
        val newCorrect = if (isCorrect) existing.correctCount + 1 else existing.correctCount
        val newStreak = if (isCorrect) existing.streak + 1 else 0
        val newAvgMs = if (existing.attempts == 0) {
            responseMs
        } else {
            ((existing.avgResponseMs * existing.attempts) + responseMs) / newAttempts
        }

        val quality = when {
            !isCorrect -> 1
            responseMs <= 2500L -> 5
            responseMs <= 5000L -> 4
            else -> 3
        }

        val updatedEase = (existing.easeFactor + (0.1f - (5 - quality) * (0.08f + (5 - quality) * 0.02f)))
            .coerceIn(1.3f, 2.8f)

        val nextIntervalDays = if (!isCorrect) {
            0
        } else {
            when (newStreak) {
                1 -> 1
                2 -> 3
                else -> (existing.intervalDays.coerceAtLeast(3) * updatedEase).toInt().coerceIn(1, 45)
            }
        }

        val nextReviewMillis = if (!isCorrect) {
            nowMillis + 5 * 60_000L // Re-surface missed facts in 5 minutes
        } else {
            nowMillis + nextIntervalDays * 86_400_000L
        }

        return existing.copy(
            attempts = newAttempts,
            correctCount = newCorrect,
            streak = newStreak,
            avgResponseMs = newAvgMs,
            easeFactor = updatedEase,
            intervalDays = nextIntervalDays,
            nextReviewAtMillis = nextReviewMillis,
            lastPracticedAtMillis = nowMillis
        )
    }
}

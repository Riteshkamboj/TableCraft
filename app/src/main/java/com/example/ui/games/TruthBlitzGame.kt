package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.MathTricks
import com.example.ui.screens.ArcadeGameId
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class TruthPrompt(
    val tableNum: Int,
    val multiplier: Int,
    val shownProduct: Int,
    val isTrue: Boolean
)

@Composable
fun TruthBlitzGameScreen(
    selectedTables: Set<Int>,
    onFactResult: (Int, Int, Boolean, Long) -> Unit,
    onGameComplete: (score: Int, correct: Int, total: Int, bestStreak: Int, durationSec: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    fun nextPrompt(): TruthPrompt {
        val tables = selectedTables.ifEmpty { (12..19).toSet() }.toList()
        val t = tables[Random.nextInt(tables.size)]
        val m = Random.nextInt(2, 10)
        val actual = t * m
        val isTrue = Random.nextBoolean()
        val shown = if (isTrue) {
            actual
        } else {
            MathTricks.generateDistractors(t, m, count = 1).firstOrNull() ?: (actual + 10)
        }
        return TruthPrompt(t, m, shown, isTrue)
    }

    var prompt by remember { mutableStateOf(nextPrompt()) }
    var promptStartedMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var secondsLeft by remember { mutableIntStateOf(60) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var totalAnswered by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var feedbackCorrect by remember { mutableStateOf<Boolean?>(null) }
    var correctionText by remember { mutableStateOf<String?>(null) }
    var isFinished by remember { mutableStateOf(false) }

    LaunchedEffect(isFinished) {
        if (isFinished) return@LaunchedEffect
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        isFinished = true
        onGameComplete(score, correctCount, totalAnswered, bestStreak, 60)
    }

    fun restart() {
        secondsLeft = 60
        score = 0
        correctCount = 0
        totalAnswered = 0
        streak = 0
        bestStreak = 0
        feedbackCorrect = null
        correctionText = null
        prompt = nextPrompt()
        promptStartedMs = System.currentTimeMillis()
        isFinished = false
    }

    fun answer(claimedTrue: Boolean) {
        if (isFinished || feedbackCorrect != null) return
        val responseMs = (System.currentTimeMillis() - promptStartedMs).coerceIn(250L, 15_000L)
        val isRight = claimedTrue == prompt.isTrue
        haptics.performHapticFeedback(
            if (isRight) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
        )
        onFactResult(prompt.tableNum, prompt.multiplier, isRight, responseMs)

        totalAnswered += 1
        if (isRight) {
            correctCount += 1
            streak += 1
            bestStreak = maxOf(bestStreak, streak)
            val multiplierBonus = (1 + streak / 4).coerceAtMost(4)
            score += 20 * multiplierBonus
            correctionText = null
        } else {
            streak = 0
            correctionText = "${prompt.tableNum} × ${prompt.multiplier} = ${prompt.tableNum * prompt.multiplier} (${MathTricks.stepBreakdown(prompt.tableNum, prompt.multiplier)})"
        }
        feedbackCorrect = isRight
        scope.launch {
            delay(if (isRight) 320L else 1100L)
            if (!isFinished) {
                feedbackCorrect = null
                correctionText = null
                prompt = nextPrompt()
                promptStartedMs = System.currentTimeMillis()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onExit) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Close game")
            }
            Text(
                text = ArcadeGameId.TRUTH_BLITZ.title,
                style = MaterialTheme.typography.titleLarge
            )
            Surface(
                color = if (secondsLeft <= 10) CoralSoft else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = "Seconds remaining",
                        tint = if (secondsLeft <= 10) CoralTertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${secondsLeft}s", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        LinearProgressIndicator(
            progress = { secondsLeft / 60f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp))
        )

        if (isFinished) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Time up",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Time's Up!", style = MaterialTheme.typography.headlineLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Score: $score • $correctCount/$totalAnswered accurate • Best Streak: $bestStreak",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExit,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Arcade") }
                        Button(
                            onClick = { restart() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Play Again") }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Combo",
                            tint = Color(0xFFEA580C),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Streak $streak (${(1 + streak / 4).coerceAtMost(4)}×)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Score: $score",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (feedbackCorrect) {
                        true -> EmeraldSoft
                        false -> CoralSoft
                        null -> MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = when (feedbackCorrect) {
                        true -> EmeraldSuccess
                        false -> CoralTertiary
                        null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "IS THIS EQUATION TRUE?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${prompt.tableNum} × ${prompt.multiplier} = ${prompt.shownProduct}",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    AnimatedVisibility(visible = correctionText != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            Text(
                                text = correctionText ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { answer(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralTertiary),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .testTag("truth_false_button")
                ) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "FALSE", style = MaterialTheme.typography.titleLarge)
                }
                Button(
                    onClick = { answer(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .testTag("truth_true_button")
                ) {
                    Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "TRUE", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

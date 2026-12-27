package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.MathTricks
import com.example.ui.components.TactileNumberPad
import com.example.ui.screens.ArcadeGameId
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.CoralTertiary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private data class FallingMeteor(
    val id: Int,
    val tableNum: Int,
    val multiplier: Int,
    val xFraction: Float,
    val yFraction: Float,
    val speedPerSec: Float,
    val spawnedAtMs: Long
) {
    val product: Int get() = tableNum * multiplier
}

@Composable
fun MeteorMathGameScreen(
    selectedTables: Set<Int>,
    onFactResult: (Int, Int, Boolean, Long) -> Unit,
    onGameComplete: (score: Int, correct: Int, total: Int, bestStreak: Int, durationSec: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }
    val haptics = LocalHapticFeedback.current

    var nextMeteorId by remember { mutableIntStateOf(1) }
    var meteors by remember { mutableStateOf<List<FallingMeteor>>(emptyList()) }
    var targetId by remember { mutableStateOf<Int?>(null) }
    var typedInput by remember { mutableStateOf("") }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var destroyedCount by remember { mutableIntStateOf(0) }
    var missedCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var lastImpactHint by remember { mutableStateOf<String?>(null) }
    var startedAtMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isGameOver by remember { mutableStateOf(false) }

    fun spawnMeteor(currentList: List<FallingMeteor>, destroyed: Int): FallingMeteor {
        val tables = selectedTables.ifEmpty { (12..19).toSet() }.toList()
        val t = tables[Random.nextInt(tables.size)]
        val m = Random.nextInt(2, 10)
        val lane = listOf(0.14f, 0.38f, 0.62f, 0.82f)
            .filter { x -> currentList.none { kotlin.math.abs(it.xFraction - x) < 0.15f && it.yFraction < 0.35f } }
            .ifEmpty { listOf(0.2f, 0.5f, 0.8f) }
            .random()
        val speed = (0.075f + (destroyed * 0.003f)).coerceAtMost(0.16f)
        val id = nextMeteorId++
        return FallingMeteor(
            id = id,
            tableNum = t,
            multiplier = m,
            xFraction = lane,
            yFraction = 0.02f,
            speedPerSec = speed,
            spawnedAtMs = System.currentTimeMillis()
        )
    }

    fun restart() {
        meteors = emptyList()
        targetId = null
        typedInput = ""
        lives = 3
        score = 0
        destroyedCount = 0
        missedCount = 0
        streak = 0
        bestStreak = 0
        lastImpactHint = null
        startedAtMs = System.currentTimeMillis()
        isGameOver = false
        val first = spawnMeteor(emptyList(), 0)
        meteors = listOf(first)
        targetId = first.id
    }

    LaunchedEffect(Unit) {
        restart()
    }

    // Main 30fps meteor simulation loop
    LaunchedEffect(isGameOver) {
        if (isGameOver) return@LaunchedEffect
        var lastTick = System.currentTimeMillis()
        var lastSpawnCheck = lastTick
        while (!isGameOver) {
            delay(33L)
            val now = System.currentTimeMillis()
            val dt = ((now - lastTick) / 1000f).coerceIn(0.01f, 0.1f)
            lastTick = now

            val updated = meteors.map { it.copy(yFraction = it.yFraction + it.speedPerSec * dt) }
            val hitGround = updated.filter { it.yFraction >= 0.86f }
            var remaining = updated.filter { it.yFraction < 0.86f }

            if (hitGround.isNotEmpty()) {
                for (m in hitGround) {
                    onFactResult(m.tableNum, m.multiplier, false, 10_000L)
                    lastImpactHint = "Missed ${m.tableNum} × ${m.multiplier} = ${m.product}"
                    missedCount += 1
                }
                streak = 0
                lives = (lives - hitGround.size).coerceAtLeast(0)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (lives <= 0) {
                    isGameOver = true
                    val dur = ((now - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
                    onGameComplete(score, destroyedCount, destroyedCount + missedCount, bestStreak, dur)
                    break
                }
            }

            val maxActive = (2 + destroyedCount / 8).coerceAtMost(3)
            if (remaining.isEmpty() || (remaining.size < maxActive && now - lastSpawnCheck > 2600L)) {
                lastSpawnCheck = now
                remaining = remaining + spawnMeteor(remaining, destroyedCount)
            }

            meteors = remaining
            if (targetId == null || remaining.none { it.id == targetId }) {
                targetId = remaining.maxByOrNull { it.yFraction }?.id
                typedInput = ""
            }
        }
    }

    fun tryDestroyTarget(input: String, explicitSubmit: Boolean) {
        val value = input.toIntOrNull() ?: return
        val activeTarget = meteors.find { it.id == targetId } ?: meteors.maxByOrNull { it.yFraction }
        val matchingMeteor = if (activeTarget?.product == value) {
            activeTarget
        } else if (explicitSubmit) {
            meteors.find { it.product == value }
        } else {
            null
        }

        if (matchingMeteor != null) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val responseMs = (System.currentTimeMillis() - matchingMeteor.spawnedAtMs).coerceIn(300L, 15_000L)
            onFactResult(matchingMeteor.tableNum, matchingMeteor.multiplier, true, responseMs)
            destroyedCount += 1
            streak += 1
            bestStreak = maxOf(bestStreak, streak)
            score += 25 + streak * 5
            lastImpactHint = null
            val remaining = meteors.filterNot { it.id == matchingMeteor.id }
            meteors = remaining
            targetId = remaining.maxByOrNull { it.yFraction }?.id
            typedInput = ""
        } else if (explicitSubmit) {
            streak = 0
            typedInput = ""
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onExit) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Exit Meteor Defense")
            }
            Text(text = ArcadeGameId.METEOR_MATH.title, style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (i in 1..3) {
                    Icon(
                        imageVector = if (i <= lives) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Life $i",
                        tint = CoralTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "$score", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (isGameOver) {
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
                        contentDescription = "Game Over",
                        tint = AmberGold,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Shields Down!", style = MaterialTheme.typography.headlineLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Score: $score • $destroyedCount meteors blasted • Best Streak: $bestStreak",
                        style = MaterialTheme.typography.titleMedium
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
            // Space playfield
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF0E1733), Color(0xFF1A2854))
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                val fieldWidthPx = constraints.maxWidth.toFloat()
                val fieldHeightPx = constraints.maxHeight.toFloat()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val starOffsets = listOf(
                        0.12f to 0.14f, 0.28f to 0.26f, 0.48f to 0.10f,
                        0.72f to 0.22f, 0.88f to 0.12f, 0.18f to 0.56f,
                        0.58f to 0.48f, 0.82f to 0.64f, 0.35f to 0.72f
                    )
                    for ((sx, sy) in starOffsets) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = 3f,
                            center = Offset(size.width * sx, size.height * sy)
                        )
                    }
                    // Shield baseline
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(0f, size.height * 0.90f),
                        end = Offset(size.width, size.height * 0.90f),
                        strokeWidth = 5f
                    )
                }

                for (meteor in meteors) {
                    val isTargeted = meteor.id == targetId
                    val xPx = ((meteor.xFraction * fieldWidthPx) - 110f)
                        .coerceIn(12f, (fieldWidthPx - 220f).coerceAtLeast(12f))
                    val yPx = (meteor.yFraction * fieldHeightPx).coerceAtLeast(8f)

                    Surface(
                        onClick = { targetId = meteor.id },
                        color = if (isTargeted) CoralTertiary else Color(0xFF283A6E),
                        border = BorderStroke(
                            width = if (isTargeted) 2.5.dp else 1.dp,
                            color = if (isTargeted) AmberGold else Color(0xFF6078B8)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                            .testTag("meteor_${meteor.id}")
                    ) {
                        Text(
                            text = "${meteor.tableNum} × ${meteor.multiplier}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                if (lastImpactHint != null) {
                    Surface(
                        color = CoralSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = lastImpactHint ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF7F1D1D),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Answer Input Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val active = meteors.find { it.id == targetId }
                    Text(
                        text = if (active != null) "Target: ${active.tableNum} × ${active.multiplier} =" else "Target:",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = typedInput.ifEmpty { "___" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            TactileNumberPad(
                onDigit = { digit ->
                    if (typedInput.length < 3) {
                        val next = typedInput + digit.toString()
                        typedInput = next
                        tryDestroyTarget(next, explicitSubmit = false)
                    }
                },
                onBackspace = {
                    if (typedInput.isNotEmpty()) typedInput = typedInput.dropLast(1)
                },
                onSubmit = {
                    tryDestroyTarget(typedInput, explicitSubmit = true)
                },
                submitEnabled = typedInput.isNotEmpty()
            )
        }
    }
}

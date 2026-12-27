package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.MathTricks
import com.example.ui.screens.ArcadeGameId
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class FlipCard(
    val uid: Int,
    val pairId: Int,
    val tableNum: Int,
    val multiplier: Int,
    val displayText: String,
    val isEquation: Boolean,
    val isMatched: Boolean = false
)

@Composable
fun MemoryMatchGameScreen(
    selectedTables: Set<Int>,
    onFactResult: (Int, Int, Boolean, Long) -> Unit,
    onGameComplete: (score: Int, correct: Int, total: Int, bestStreak: Int, durationSec: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var pairCount by remember { mutableIntStateOf(6) } // 6 pairs = 12 cards, 8 pairs = 16 cards
    var cards by remember { mutableStateOf<List<FlipCard>>(emptyList()) }
    var flippedUids by remember { mutableStateOf<List<Int>>(emptyList()) }
    var isResolving by remember { mutableStateOf(false) }
    var moves by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var startedAtMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isFinished by remember { mutableStateOf(false) }
    var finalScore by remember { mutableIntStateOf(0) }

    fun startNewBoard(pairs: Int) {
        val tables = selectedTables.ifEmpty { (12..19).toSet() }.toList()
        val chosen = buildList {
            val allPairs = tables.flatMap { t -> (2..9).map { m -> t to m } }.shuffled()
            val usedProducts = mutableSetOf<Int>()
            for ((t, m) in allPairs) {
                val p = t * m
                if (p !in usedProducts) {
                    usedProducts.add(p)
                    add(t to m)
                }
                if (size >= pairs) break
            }
        }
        val deck = chosen.flatMapIndexed { idx, (t, m) ->
            listOf(
                FlipCard(idx * 2, idx, t, m, "$t × $m", isEquation = true),
                FlipCard(idx * 2 + 1, idx, t, m, "${t * m}", isEquation = false)
            )
        }.shuffled()

        cards = deck
        flippedUids = emptyList()
        isResolving = false
        moves = 0
        streak = 0
        bestStreak = 0
        elapsedSec = 0
        startedAtMs = System.currentTimeMillis()
        isFinished = false
        finalScore = 0
    }

    LaunchedEffect(pairCount) {
        startNewBoard(pairCount)
    }

    LaunchedEffect(isFinished, pairCount) {
        while (!isFinished) {
            delay(1000L)
            elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                text = ArcadeGameId.MEMORY_MATCH.title,
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = { startNewBoard(pairCount) }) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Restart board")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = pairCount == 6,
                    onClick = { pairCount = 6 },
                    label = { Text("12 Cards") },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = pairCount == 8,
                    onClick = { pairCount = 8 },
                    label = { Text("16 Cards") },
                    modifier = Modifier.height(48.dp)
                )
            }
            Text(
                text = "${elapsedSec}s • $moves moves",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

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
                        contentDescription = "Victory",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Board Cleared!",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Score: $finalScore • $moves moves in ${elapsedSec}s",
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
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Arcade")
                        }
                        Button(
                            onClick = { startNewBoard(pairCount) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Play Again")
                        }
                    }
                }
            }
        } else {
            val columns = if (pairCount == 6) 3 else 4
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(cards, key = { it.uid }) { card ->
                    val isFaceUp = card.isMatched || (card.uid in flippedUids)
                    val scale by animateFloatAsState(
                        targetValue = if (isFaceUp) 1f else 0.96f,
                        animationSpec = tween(220),
                        label = "flipScale"
                    )
                    Surface(
                        onClick = {
                            if (isResolving || card.isMatched || card.uid in flippedUids) return@Surface
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val updatedFlipped = flippedUids + card.uid
                            flippedUids = updatedFlipped
                            if (updatedFlipped.size == 2) {
                                moves += 1
                                isResolving = true
                                val first = cards.first { it.uid == updatedFlipped[0] }
                                val second = cards.first { it.uid == updatedFlipped[1] }
                                val matched = first.pairId == second.pairId
                                scope.launch {
                                    delay(if (matched) 320L else 700L)
                                    if (matched) {
                                        streak += 1
                                        bestStreak = maxOf(bestStreak, streak)
                                        onFactResult(first.tableNum, first.multiplier, true, 2200L)
                                        cards = cards.map {
                                            if (it.pairId == first.pairId) it.copy(isMatched = true) else it
                                        }
                                        if (cards.all { it.isMatched }) {
                                            val dur = elapsedSec.coerceAtLeast(1)
                                            finalScore = (pairCount * 100 - moves * 12 - dur * 2 + bestStreak * 20)
                                                .coerceAtLeast(50)
                                            isFinished = true
                                            onGameComplete(finalScore, pairCount, moves, bestStreak, dur)
                                        }
                                    } else {
                                        streak = 0
                                    }
                                    flippedUids = emptyList()
                                    isResolving = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            card.isMatched -> EmeraldSoft
                            isFaceUp && card.isEquation -> CobaltLight
                            isFaceUp -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.primary
                        },
                        border = BorderStroke(
                            width = if (card.isMatched) 2.dp else 1.dp,
                            color = when {
                                card.isMatched -> EmeraldSuccess
                                isFaceUp -> CobaltPrimary
                                else -> MaterialTheme.colorScheme.primary
                            }
                        ),
                        modifier = Modifier
                            .aspectRatio(0.88f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .testTag("memory_card_${card.uid}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        ) {
                            if (isFaceUp) {
                                Text(
                                    text = card.displayText,
                                    style = if (card.isEquation) {
                                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    } else {
                                        MaterialTheme.typography.headlineMedium
                                    },
                                    color = if (card.isMatched) Color(0xFF065F46) else Color(0xFF161D31),
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.HelpOutline,
                                    contentDescription = "Hidden memory card",
                                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

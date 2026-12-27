package com.example.ui.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MathTricks
import com.example.ui.screens.ArcadeGameId
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class GridPrompt(
    val tableNum: Int,
    val multiplier: Int
) {
    val product: Int get() = tableNum * multiplier
}

@Composable
fun FactorGridGameScreen(
    selectedTables: Set<Int>,
    onFactResult: (Int, Int, Boolean, Long) -> Unit,
    onGameComplete: (score: Int, correct: Int, total: Int, bestStreak: Int, durationSec: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var queue by remember { mutableStateOf<List<GridPrompt>>(emptyList()) }
    var gridProducts by remember { mutableStateOf<List<Int>>(emptyList()) }
    var clearedProducts by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var wrongTile by remember { mutableStateOf<Int?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var attempts by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var startedAtMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var promptStartedMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isFinished by remember { mutableStateOf(false) }

    fun startNewWave() {
        val tables = selectedTables.ifEmpty { (12..19).toSet() }.toList()
        val chosen = buildList {
            val all = tables.flatMap { t -> (2..9).map { m -> GridPrompt(t, m) } }.shuffled()
            val seenProd = mutableSetOf<Int>()
            for (item in all) {
                if (item.product !in seenProd) {
                    seenProd.add(item.product)
                    add(item)
                }
                if (size >= 12) break
            }
        }
        queue = chosen.shuffled()
        gridProducts = chosen.map { it.product }.shuffled()
        clearedProducts = emptySet()
        wrongTile = null
        currentIndex = 0
        score = 0
        correctCount = 0
        attempts = 0
        streak = 0
        bestStreak = 0
        elapsedSec = 0
        startedAtMs = System.currentTimeMillis()
        promptStartedMs = startedAtMs
        isFinished = false
    }

    LaunchedEffect(Unit) { startNewWave() }

    LaunchedEffect(isFinished) {
        while (!isFinished) {
            delay(1000L)
            elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt()
        }
    }

    val activePrompt = queue.getOrNull(currentIndex)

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
            Text(text = ArcadeGameId.FACTOR_GRID.title, style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { startNewWave() }) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = "New grid")
            }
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
                        contentDescription = "Grid Cleared",
                        tint = AmberGold,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Grid Cleared!", style = MaterialTheme.typography.headlineLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Score: $score • 12/12 in ${elapsedSec}s • Streak $bestStreak",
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
                            onClick = { startNewWave() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Play Again") }
                    }
                }
            }
        } else if (activePrompt != null) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tile ${currentIndex + 1} / ${queue.size}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${elapsedSec}s • $score pts",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${activePrompt.tableNum} × ${activePrompt.multiplier} = ?",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(gridProducts, key = { it }) { product ->
                    val isCleared = product in clearedProducts
                    val isWrong = wrongTile == product
                    Surface(
                        onClick = {
                            if (isCleared) return@Surface
                            val now = System.currentTimeMillis()
                            val respMs = (now - promptStartedMs).coerceIn(250L, 15_000L)
                            attempts += 1
                            if (product == activePrompt.product) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFactResult(activePrompt.tableNum, activePrompt.multiplier, true, respMs)
                                correctCount += 1
                                streak += 1
                                bestStreak = maxOf(bestStreak, streak)
                                score += (if (respMs < 2500L) 35 else 20) + streak * 4
                                clearedProducts = clearedProducts + product
                                if (currentIndex + 1 >= queue.size) {
                                    val dur = elapsedSec.coerceAtLeast(1)
                                    isFinished = true
                                    onGameComplete(score, correctCount, attempts, bestStreak, dur)
                                } else {
                                    currentIndex += 1
                                    promptStartedMs = now
                                }
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFactResult(activePrompt.tableNum, activePrompt.multiplier, false, respMs)
                                streak = 0
                                wrongTile = product
                                scope.launch {
                                    delay(350L)
                                    if (wrongTile == product) wrongTile = null
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            isCleared -> EmeraldSoft
                            isWrong -> CoralSoft
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isCleared || isWrong) 2.dp else 1.dp,
                            color = when {
                                isCleared -> EmeraldSuccess
                                isWrong -> CoralTertiary
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            }
                        ),
                        modifier = Modifier
                            .aspectRatio(1.1f)
                            .testTag("grid_tile_$product")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = product.toString(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isCleared -> Color(0xFF065F46)
                                    isWrong -> Color(0xFF7F1D1D)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

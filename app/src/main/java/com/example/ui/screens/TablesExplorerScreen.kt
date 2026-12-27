package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FactMasteryEntity
import com.example.data.MasteryTier
import com.example.data.MathTricks
import com.example.data.UserProgressStats
import com.example.ui.components.MasteryPill
import com.example.ui.components.StatBadgeRow
import com.example.ui.components.StudyHeroBanner
import com.example.ui.components.rememberTableSpeechHelper
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.launch

@Composable
fun TablesExplorerScreen(
    allFacts: List<FactMasteryEntity>,
    stats: UserProgressStats,
    flashHideMode: Boolean,
    revealedKeys: Set<String>,
    onSelectTable: (Int) -> Unit,
    onToggleFlashHide: () -> Unit,
    onToggleRevealFact: (String) -> Unit,
    onRevealAllTable: (Int) -> Unit,
    onDrillTable: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTable = stats.selectedTable.coerceIn(12, 19)
    val tableFacts = remember(allFacts, selectedTable) {
        val matching = allFacts.filter { it.tableNum == selectedTable }
        if (matching.size == 10) matching
        else MathTricks.multipliersRange.map { m ->
            matching.find { it.multiplier == m } ?: FactMasteryEntity(
                factKey = MathTricks.factKey(selectedTable, m),
                tableNum = selectedTable,
                multiplier = m
            )
        }
    }
    val masteredTotal = remember(allFacts) { allFacts.count { it.tier == MasteryTier.MASTERED } }
    val trickInfo = remember(selectedTable) { MathTricks.tableSecret(selectedTable) }

    var expandedRowKey by remember(selectedTable) { mutableStateOf<String?>(null) }
    var isReadingAloud by remember { mutableStateOf(false) }
    var speakingMultiplier by remember { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()

    val speechHelper = rememberTableSpeechHelper { utteranceId ->
        scope.launch {
            if (isReadingAloud && utteranceId.startsWith("table_${selectedTable}_")) {
                val currentM = utteranceId.substringAfterLast("_").toIntOrNull() ?: 10
                if (currentM < 10) {
                    val nextM = currentM + 1
                    speakingMultiplier = nextM
                    // Trigger next line via helper reference captured below
                } else {
                    isReadingAloud = false
                    speakingMultiplier = -1
                }
            } else {
                speakingMultiplier = -1
            }
        }
    }

    // Drive continuous table read-aloud cleanly when speakingMultiplier changes
    DisposableEffect(isReadingAloud, speakingMultiplier, selectedTable) {
        if (isReadingAloud && speakingMultiplier in 1..10) {
            val prod = selectedTable * speakingMultiplier
            speechHelper.speak(
                "$selectedTable times $speakingMultiplier is $prod",
                utteranceId = "table_${selectedTable}_$speakingMultiplier"
            )
        }
        onDispose { }
    }

    DisposableEffect(selectedTable) {
        isReadingAloud = false
        speakingMultiplier = -1
        speechHelper.stop()
        onDispose { }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudyHeroBanner(
                drawableRes = R.drawable.img_hero_study,
                title = stringResource(R.string.hero_title),
                subtitle = stringResource(R.string.hero_subtitle)
            )
        }

        item {
            StatBadgeRow(
                xp = stats.totalXp,
                streakDays = stats.dailyStreak,
                masteredCount = masteredTotal
            )
        }

        item {
            Text(
                text = "Choose a Table",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items((12..19).toList(), key = { it }) { tableNum ->
                    val factsForTable = allFacts.filter { it.tableNum == tableNum }
                    val tableMastered = factsForTable.count { it.tier == MasteryTier.MASTERED }
                    val isSelected = tableNum == selectedTable
                    Surface(
                        onClick = { onSelectTable(tableNum) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        tonalElevation = if (isSelected) 4.dp else 0.dp,
                        modifier = Modifier
                            .width(74.dp)
                            .testTag("table_chip_$tableNum")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "×$tableNum",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { tableMastered / 10f },
                                color = if (isSelected) Color(0xFFFBBF24) else EmeraldSuccess,
                                trackColor = if (isSelected) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$tableMastered/10",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = "Memory shortcut",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Table of $selectedTable Trick: ${trickInfo.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = trickInfo.formulaHint,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = trickInfo.patternTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onToggleFlashHide,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_flash_hide_button")
                ) {
                    Icon(
                        imageVector = if (flashHideMode) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (flashHideMode) stringResource(R.string.flash_hide_off) else stringResource(R.string.flash_hide_on),
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (isReadingAloud) {
                            isReadingAloud = false
                            speakingMultiplier = -1
                            speechHelper.stop()
                        } else {
                            isReadingAloud = true
                            speakingMultiplier = 1
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("read_aloud_table_button")
                ) {
                    Icon(
                        imageVector = if (isReadingAloud) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isReadingAloud) stringResource(R.string.stop_speaking) else stringResource(R.string.speak_table),
                        maxLines = 1
                    )
                }
            }
            if (flashHideMode) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap any row to peek at its answer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = { onRevealAllTable(selectedTable) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Reveal All")
                    }
                }
            }
        }

        items(tableFacts, key = { it.factKey }) { fact ->
            val isRevealed = !flashHideMode || (fact.factKey in revealedKeys)
            val isExpanded = expandedRowKey == fact.factKey
            val isCurrentlySpoken = isReadingAloud && speakingMultiplier == fact.multiplier
            val trickText = remember(fact.tableNum, fact.multiplier) {
                MathTricks.stepBreakdown(fact.tableNum, fact.multiplier)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isCurrentlySpoken) CobaltLight else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isCurrentlySpoken) 2.dp else 1.dp,
                    color = if (isCurrentlySpoken) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (flashHideMode && !isRevealed) {
                            onToggleRevealFact(fact.factKey)
                        } else {
                            expandedRowKey = if (isExpanded) null else fact.factKey
                        }
                    }
                    .testTag("table_row_${fact.tableNum}_${fact.multiplier}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${fact.tableNum} × ${fact.multiplier} =",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = if (isRevealed) MaterialTheme.colorScheme.primaryContainer else AmberSoft,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isRevealed) "${fact.product}" else " ? ",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isRevealed) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF92400E),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        MasteryPill(tier = fact.tier)
                        IconButton(
                            onClick = {
                                isReadingAloud = false
                                speakingMultiplier = fact.multiplier
                                speechHelper.speak(
                                    "${fact.tableNum} times ${fact.multiplier} is ${fact.product}",
                                    utteranceId = "single_${fact.factKey}"
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Speak ${fact.tableNum} times ${fact.multiplier}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle mental math breakdown",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Mental Trick: $trickText",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onDrillTable(selectedTable) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("drill_this_table_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Practice Table of $selectedTable (Dodging)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

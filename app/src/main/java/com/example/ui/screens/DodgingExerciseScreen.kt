package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DodgingMode
import com.example.ui.DodgingStage
import com.example.ui.DodgingUiState
import com.example.ui.components.TactileNumberPad
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun DodgingExerciseScreen(
    state: DodgingUiState,
    dueCount: Int,
    onToggleTable: (Int) -> Unit,
    onSelectPreset: (Set<Int>, Boolean) -> Unit,
    onSelectMode: (DodgingMode) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onStart: () -> Unit,
    onAnswerOption: (Int) -> Unit,
    onKeypadDigit: (Int) -> Unit,
    onKeypadBackspace: () -> Unit,
    onKeypadSubmit: () -> Unit,
    onNextQuestion: () -> Unit,
    onQuitToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.stage != DodgingStage.SETUP) {
        BackHandler { onQuitToSetup() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
    ) {
        when (state.stage) {
            DodgingStage.SETUP -> DodgingSetupContent(
                state = state,
                dueCount = dueCount,
                onToggleTable = onToggleTable,
                onSelectPreset = onSelectPreset,
                onSelectMode = onSelectMode,
                onSelectQuestionCount = onSelectQuestionCount,
                onStart = onStart
            )
            DodgingStage.ACTIVE -> DodgingActiveContent(
                state = state,
                onAnswerOption = onAnswerOption,
                onKeypadDigit = onKeypadDigit,
                onKeypadBackspace = onKeypadBackspace,
                onKeypadSubmit = onKeypadSubmit,
                onNextQuestion = onNextQuestion,
                onQuit = onQuitToSetup
            )
            DodgingStage.SUMMARY -> DodgingSummaryContent(
                state = state,
                onPlayAgain = onStart,
                onBackToSetup = onQuitToSetup
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DodgingSetupContent(
    state: DodgingUiState,
    dueCount: Int,
    onToggleTable: (Int) -> Unit,
    onSelectPreset: (Set<Int>, Boolean) -> Unit,
    onSelectMode: (DodgingMode) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.dodging_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Random mixed prompts across tables 12–19 to build instant reflexes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Presets & Tables Picker
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "1. Pick Tables to Dodge",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !state.focusDueOnly && state.selectedTables == (12..19).toSet(),
                        onClick = { onSelectPreset((12..19).toSet(), false) },
                        label = { Text("All 12–19") },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = !state.focusDueOnly && state.selectedTables == (16..19).toSet(),
                        onClick = { onSelectPreset((16..19).toSet(), false) },
                        label = { Text("Hard 16–19") },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = state.focusDueOnly,
                        onClick = { onSelectPreset((12..19).toSet(), true) },
                        label = { Text(if (dueCount > 0) "Due & Weak ($dueCount)" else "Weakest Facts") },
                        modifier = Modifier.height(48.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (t in 12..19) {
                        val isSelected = !state.focusDueOnly && (t in state.selectedTables)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleTable(t) },
                            label = {
                                Text(
                                    text = "×$t",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dodging_table_chip_$t")
                        )
                    }
                }
            }
        }

        // Exercise Mode Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "2. Choose Exercise Style",
                style = MaterialTheme.typography.titleMedium
            )
            for (mode in DodgingMode.entries) {
                val isSelected = state.selectedMode == mode
                val modeIcon = when (mode) {
                    DodgingMode.CLASSIC_MCQ -> Icons.Filled.Bolt
                    DodgingMode.CLASSIC_KEYPAD -> Icons.Filled.Dialpad
                    DodgingMode.MISSING_FACTOR -> Icons.Filled.HelpOutline
                    DodgingMode.TIMED_SPRINT -> Icons.Filled.Timer
                }
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dodging_mode_${mode.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = mode.title,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (!state.selectedMode.isTimed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Questions:",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 4.dp)
                )
                for (count in listOf(10, 12, 20)) {
                    FilterChip(
                        selected = state.questionCountTarget == count,
                        onClick = { onSelectQuestionCount(count) },
                        label = { Text("$count") },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        Button(
            onClick = onStart,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("start_dodging_button")
        ) {
            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.start_exercise),
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DodgingActiveContent(
    state: DodgingUiState,
    onAnswerOption: (Int) -> Unit,
    onKeypadDigit: (Int) -> Unit,
    onKeypadBackspace: () -> Unit,
    onKeypadSubmit: () -> Unit,
    onNextQuestion: () -> Unit,
    onQuit: () -> Unit
) {
    val question = state.currentQuestion ?: return
    val haptics = LocalHapticFeedback.current
    val feedback = state.lastFeedbackCorrect

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top HUD
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onQuit) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Exit exercise"
                )
            }

            if (state.selectedMode.isTimed) {
                Surface(
                    color = if (state.secondsLeft <= 10) CoralSoft else CobaltLight,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Time left",
                            tint = if (state.secondsLeft <= 10) CoralTertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${state.secondsLeft}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.secondsLeft <= 10) CoralTertiary else Color(0xFF1E3A8A)
                        )
                    }
                }
            } else {
                Text(
                    text = "${(state.questionIndex + 1).coerceAtMost(state.questionCountTarget)} / ${state.questionCountTarget}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = Color(0xFFEA580C),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${state.currentStreak}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${state.score} pts",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (!state.selectedMode.isTimed) {
            LinearProgressIndicator(
                progress = { state.totalAsked.toFloat() / state.questionCountTarget.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }

        // Equation Prompt Card
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = when (feedback) {
                    true -> EmeraldSoft
                    false -> CoralSoft
                    null -> MaterialTheme.colorScheme.surface
                }
            ),
            border = BorderStroke(
                width = 1.5.dp,
                color = when (feedback) {
                    true -> EmeraldSuccess
                    false -> CoralTertiary
                    null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.selectedMode.title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = question.promptText,
                    style = MaterialTheme.typography.displayLarge,
                    color = when (feedback) {
                        true -> Color(0xFF065F46)
                        false -> Color(0xFF7F1D1D)
                        null -> MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center
                )

                if (state.selectedMode == DodgingMode.CLASSIC_KEYPAD) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.widthIn(min = 140.dp)
                    ) {
                        Text(
                            text = state.keypadInput.ifEmpty { "Type answer" },
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (state.keypadInput.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Instant learning feedback when wrong
        AnimatedVisibility(visible = feedback == false) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Answer: ${question.correctAnswer}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mental Trick: ${question.trickHint}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onNextQuestion,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dodging_next_button")
                    ) {
                        Text("Got it, Next")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }

        if (state.selectedMode == DodgingMode.CLASSIC_KEYPAD) {
            TactileNumberPad(
                onDigit = onKeypadDigit,
                onBackspace = onKeypadBackspace,
                onSubmit = onKeypadSubmit,
                submitEnabled = state.keypadInput.isNotEmpty() && feedback == null
            )
        } else {
            // 2x2 Grid of MCQ Options
            val rows = question.options.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEachIndexed { rowIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEachIndexed { colIdx, option ->
                            val isSelected = state.lastSubmittedAnswer == option
                            val isAnswer = option == question.correctAnswer
                            val buttonColors = when {
                                feedback == null -> ButtonDefaults.filledTonalButtonColors()
                                isAnswer -> ButtonDefaults.filledTonalButtonColors(
                                    containerColor = EmeraldSuccess,
                                    contentColor = Color.White
                                )
                                isSelected && !isAnswer -> ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CoralTertiary,
                                    contentColor = Color.White
                                )
                                else -> ButtonDefaults.filledTonalButtonColors()
                            }
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(
                                        if (option == question.correctAnswer) HapticFeedbackType.TextHandleMove
                                        else HapticFeedbackType.LongPress
                                    )
                                    onAnswerOption(option)
                                },
                                colors = buttonColors,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .testTag("dodging_option_${rowIdx}_$colIdx")
                            ) {
                                Text(
                                    text = option.toString(),
                                    style = MaterialTheme.typography.headlineLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DodgingSummaryContent(
    state: DodgingUiState,
    onPlayAgain: () -> Unit,
    onBackToSetup: () -> Unit
) {
    val accuracyPct = if (state.totalAsked == 0) 0 else (state.correctCount * 100) / state.totalAsked
    val avgSec = if (state.totalAsked == 0) 0.0 else (state.totalResponseMs / state.totalAsked.toDouble()) / 1000.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Session Complete",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (accuracyPct >= 85) "Sharp Recall!" else "Solid Practice!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+${state.lastXpEarned} XP earned • ${state.correctCount}/${state.totalAsked} correct",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard("Accuracy", "$accuracyPct%", Modifier.weight(1f))
                SummaryStatCard("Best Streak", "${state.bestStreak}", Modifier.weight(1f))
                SummaryStatCard("Avg Speed", String.format("%.1fs", avgSec), Modifier.weight(1f))
            }
        }

        if (state.missedFacts.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Facts to Lock Into Memory",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            items(state.missedFacts.distinctBy { it.tableNum to it.multiplier }) { missed ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${missed.tableNum} × ${missed.multiplier} = ${missed.tableNum * missed.multiplier}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = missed.trick,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToSetup,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(stringResource(R.string.back_to_setup))
                }
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.play_again))
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

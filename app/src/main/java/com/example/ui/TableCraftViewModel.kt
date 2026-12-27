package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.FactMasteryEntity
import com.example.data.GameRecordEntity
import com.example.data.MathTricks
import com.example.data.SessionLogEntity
import com.example.data.TableRepository
import com.example.data.UserProgressStats
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class DodgingMode(val title: String, val subtitle: String, val isTimed: Boolean = false) {
    CLASSIC_MCQ("Classic Dodging", "Pick the right product from 4 tricky choices"),
    CLASSIC_KEYPAD("Keypad Recall", "Type the answer yourself for deeper memory"),
    MISSING_FACTOR("Missing Factor", "Solve 16 × ? = 128 to lock reverse recall"),
    TIMED_SPRINT("60s Speed Sprint", "Answer as many dodging prompts as you can", isTimed = true)
}

enum class DodgingStage {
    SETUP,
    ACTIVE,
    SUMMARY
}

data class DodgingQuestion(
    val tableNum: Int,
    val multiplier: Int,
    val mode: DodgingMode,
    val promptText: String,
    val correctAnswer: Int,
    val options: List<Int>,
    val trickHint: String
)

data class MissedFactSummary(
    val tableNum: Int,
    val multiplier: Int,
    val userAnswer: Int?,
    val correctAnswer: Int,
    val trick: String
)

data class DodgingUiState(
    val stage: DodgingStage = DodgingStage.SETUP,
    val selectedTables: Set<Int> = (12..19).toSet(),
    val selectedMode: DodgingMode = DodgingMode.CLASSIC_MCQ,
    val questionCountTarget: Int = 12,
    val focusDueOnly: Boolean = false,
    val currentQuestion: DodgingQuestion? = null,
    val questionIndex: Int = 0,
    val totalAsked: Int = 0,
    val correctCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val score: Int = 0,
    val keypadInput: String = "",
    val lastFeedbackCorrect: Boolean? = null,
    val lastSubmittedAnswer: Int? = null,
    val secondsLeft: Int = 60,
    val totalResponseMs: Long = 0L,
    val missedFacts: List<MissedFactSummary> = emptyList(),
    val lastXpEarned: Int = 0
)

class TableCraftViewModel(private val repository: TableRepository) : ViewModel() {

    val allFacts: StateFlow<List<FactMasteryEntity>> = repository.allFactsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<UserProgressStats> = repository.statsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProgressStats())

    val recentSessions: StateFlow<List<SessionLogEntity>> = repository.recentSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gameRecords: StateFlow<Map<String, GameRecordEntity>> = repository.gameRecordsFlow
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associateBy { it.gameId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _flashHideMode = MutableStateFlow(false)
    val flashHideMode: StateFlow<Boolean> = _flashHideMode.asStateFlow()

    private val _revealedFactKeys = MutableStateFlow<Set<String>>(emptySet())
    val revealedFactKeys: StateFlow<Set<String>> = _revealedFactKeys.asStateFlow()

    private val _dodgingState = MutableStateFlow(DodgingUiState())
    val dodgingState: StateFlow<DodgingUiState> = _dodgingState.asStateFlow()

    private var questionStartedAtMs: Long = 0L
    private var sprintStartedAtMs: Long = 0L
    private var sprintTimerRunning = false
    private var usedPairsInSession = mutableSetOf<Pair<Int, Int>>()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.dodgingTablesFlow.collect { savedTables ->
                _dodgingState.update { state ->
                    if (state.stage == DodgingStage.SETUP) {
                        state.copy(selectedTables = savedTables)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun selectTable(tableNum: Int) {
        viewModelScope.launch {
            repository.setSelectedTable(tableNum)
            _revealedFactKeys.value = emptySet()
        }
    }

    fun toggleFlashHideMode() {
        val next = !_flashHideMode.value
        _flashHideMode.value = next
        _revealedFactKeys.value = emptySet()
    }

    fun toggleRevealFact(factKey: String) {
        _revealedFactKeys.update { current ->
            if (factKey in current) current - factKey else current + factKey
        }
    }

    fun revealAllFactsForTable(tableNum: Int) {
        val keys = MathTricks.multipliersRange.map { MathTricks.factKey(tableNum, it) }.toSet()
        _revealedFactKeys.update { it + keys }
    }

    fun toggleDodgingTable(tableNum: Int) {
        _dodgingState.update { state ->
            val updated = if (tableNum in state.selectedTables) {
                if (state.selectedTables.size > 1) state.selectedTables - tableNum else state.selectedTables
            } else {
                state.selectedTables + tableNum
            }
            viewModelScope.launch { repository.setDodgingTables(updated) }
            state.copy(selectedTables = updated, focusDueOnly = false)
        }
    }

    fun setDodgingTablesPreset(tables: Set<Int>, focusDueOnly: Boolean = false) {
        _dodgingState.update { it.copy(selectedTables = tables, focusDueOnly = focusDueOnly) }
        viewModelScope.launch { repository.setDodgingTables(tables) }
    }

    fun setDodgingMode(mode: DodgingMode) {
        _dodgingState.update { it.copy(selectedMode = mode) }
    }

    fun setDodgingQuestionCount(count: Int) {
        _dodgingState.update { it.copy(questionCountTarget = count) }
    }

    fun startDodgingForSingleTable(tableNum: Int) {
        setDodgingTablesPreset(setOf(tableNum), focusDueOnly = false)
        startDodgingExercise()
    }

    fun startDueReviewExercise() {
        setDodgingTablesPreset((12..19).toSet(), focusDueOnly = true)
        _dodgingState.update { it.copy(selectedMode = DodgingMode.CLASSIC_MCQ, questionCountTarget = 12) }
        startDodgingExercise()
    }

    fun startDodgingExercise() {
        usedPairsInSession.clear()
        val current = _dodgingState.value
        val firstQuestion = buildNextQuestion(current.selectedTables, current.selectedMode, current.focusDueOnly)
        questionStartedAtMs = System.currentTimeMillis()
        sprintStartedAtMs = questionStartedAtMs
        _dodgingState.update {
            it.copy(
                stage = DodgingStage.ACTIVE,
                currentQuestion = firstQuestion,
                questionIndex = 0,
                totalAsked = 0,
                correctCount = 0,
                currentStreak = 0,
                bestStreak = 0,
                score = 0,
                keypadInput = "",
                lastFeedbackCorrect = null,
                lastSubmittedAnswer = null,
                secondsLeft = 60,
                totalResponseMs = 0L,
                missedFacts = emptyList(),
                lastXpEarned = 0
            )
        }
        if (current.selectedMode.isTimed) {
            launchSprintTimer()
        }
    }

    private fun launchSprintTimer() {
        if (sprintTimerRunning) return
        sprintTimerRunning = true
        viewModelScope.launch {
            while (_dodgingState.value.stage == DodgingStage.ACTIVE &&
                _dodgingState.value.selectedMode.isTimed &&
                _dodgingState.value.secondsLeft > 0
            ) {
                delay(1000L)
                _dodgingState.update { state ->
                    if (state.stage != DodgingStage.ACTIVE) state
                    else state.copy(secondsLeft = (state.secondsLeft - 1).coerceAtLeast(0))
                }
            }
            sprintTimerRunning = false
            if (_dodgingState.value.stage == DodgingStage.ACTIVE &&
                _dodgingState.value.selectedMode.isTimed
            ) {
                finishDodgingSession()
            }
        }
    }

    fun appendKeypadDigit(digit: Int) {
        _dodgingState.update { state ->
            if (state.lastFeedbackCorrect != null || state.keypadInput.length >= 3) state
            else state.copy(keypadInput = state.keypadInput + digit.toString())
        }
    }

    fun backspaceKeypad() {
        _dodgingState.update { state ->
            if (state.lastFeedbackCorrect != null || state.keypadInput.isEmpty()) state
            else state.copy(keypadInput = state.keypadInput.dropLast(1))
        }
    }

    fun submitKeypadAnswer() {
        val answer = _dodgingState.value.keypadInput.toIntOrNull() ?: return
        submitDodgingAnswer(answer)
    }

    fun submitDodgingAnswer(answer: Int) {
        val state = _dodgingState.value
        val question = state.currentQuestion ?: return
        if (state.lastFeedbackCorrect != null) return

        val now = System.currentTimeMillis()
        val responseMs = (now - questionStartedAtMs).coerceIn(300L, 30_000L)
        val isCorrect = answer == question.correctAnswer

        viewModelScope.launch {
            repository.recordFactAttempt(question.tableNum, question.multiplier, isCorrect, responseMs)
        }

        val newStreak = if (isCorrect) state.currentStreak + 1 else 0
        val newBestStreak = maxOf(state.bestStreak, newStreak)
        val speedBonus = if (isCorrect && responseMs < 2500L) 15 else if (isCorrect) 10 else 0
        val newScore = state.score + if (isCorrect) (speedBonus + newStreak * 2) else 0
        val newMissed = if (isCorrect) {
            state.missedFacts
        } else {
            state.missedFacts + MissedFactSummary(
                tableNum = question.tableNum,
                multiplier = question.multiplier,
                userAnswer = answer,
                correctAnswer = question.correctAnswer,
                trick = question.trickHint
            )
        }

        _dodgingState.update {
            it.copy(
                totalAsked = it.totalAsked + 1,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                currentStreak = newStreak,
                bestStreak = newBestStreak,
                score = newScore,
                lastFeedbackCorrect = isCorrect,
                lastSubmittedAnswer = answer,
                totalResponseMs = it.totalResponseMs + responseMs,
                missedFacts = newMissed
            )
        }

        if (isCorrect) {
            viewModelScope.launch {
                delay(480L)
                if (_dodgingState.value.stage == DodgingStage.ACTIVE &&
                    _dodgingState.value.lastFeedbackCorrect == true
                ) {
                    advanceDodgingQuestion()
                }
            }
        }
    }

    fun advanceDodgingQuestion() {
        val state = _dodgingState.value
        if (state.stage != DodgingStage.ACTIVE) return

        if (!state.selectedMode.isTimed && state.totalAsked >= state.questionCountTarget) {
            finishDodgingSession()
            return
        }
        if (state.selectedMode.isTimed && state.secondsLeft <= 0) {
            finishDodgingSession()
            return
        }

        val nextQuestion = buildNextQuestion(state.selectedTables, state.selectedMode, state.focusDueOnly)
        questionStartedAtMs = System.currentTimeMillis()
        _dodgingState.update {
            it.copy(
                currentQuestion = nextQuestion,
                questionIndex = it.questionIndex + 1,
                keypadInput = "",
                lastFeedbackCorrect = null,
                lastSubmittedAnswer = null
            )
        }
    }

    fun finishDodgingSession() {
        sprintTimerRunning = false
        val state = _dodgingState.value
        if (state.stage != DodgingStage.ACTIVE) return

        val durationSec = ((System.currentTimeMillis() - sprintStartedAtMs) / 1000L)
            .toInt()
            .coerceAtLeast(1)

        viewModelScope.launch {
            val xp = if (state.totalAsked > 0) {
                repository.recordSession(
                    mode = state.selectedMode.name,
                    score = state.score,
                    correctCount = state.correctCount,
                    totalQuestions = state.totalAsked,
                    bestStreak = state.bestStreak,
                    durationSec = durationSec
                )
            } else 0
            _dodgingState.update {
                it.copy(stage = DodgingStage.SUMMARY, lastXpEarned = xp)
            }
        }
    }

    fun resetDodgingToSetup() {
        sprintTimerRunning = false
        _dodgingState.update { it.copy(stage = DodgingStage.SETUP) }
    }

    private fun buildNextQuestion(
        tables: Set<Int>,
        mode: DodgingMode,
        focusDueOnly: Boolean
    ): DodgingQuestion {
        val now = System.currentTimeMillis()
        val factsSnapshot = allFacts.value
        val candidatePool: List<Pair<Int, Int>> = if (focusDueOnly && factsSnapshot.isNotEmpty()) {
            val dueOrWeak = factsSnapshot
                .filter { it.attempts == 0 || it.nextReviewAtMillis <= now || it.streak < 2 }
                .map { it.tableNum to it.multiplier }
            dueOrWeak.ifEmpty {
                tables.flatMap { t -> MathTricks.multipliersRange.map { m -> t to m } }
            }
        } else {
            tables.flatMap { t -> MathTricks.multipliersRange.map { m -> t to m } }
        }

        val freshCandidates = candidatePool.filter { it !in usedPairsInSession }
        val pool = freshCandidates.ifEmpty {
            usedPairsInSession.clear()
            candidatePool
        }
        val (tableNum, multiplier) = pool[Random.nextInt(pool.size)]
        usedPairsInSession.add(tableNum to multiplier)

        val product = tableNum * multiplier
        val trick = MathTricks.stepBreakdown(tableNum, multiplier)

        return when (mode) {
            DodgingMode.MISSING_FACTOR -> {
                val showLeftMissing = Random.nextBoolean()
                val prompt = if (showLeftMissing) {
                    "$tableNum × ? = $product"
                } else {
                    "? × $tableNum = $product"
                }
                val options = (MathTricks.generateMissingFactorDistractors(multiplier) + multiplier).shuffled()
                DodgingQuestion(
                    tableNum = tableNum,
                    multiplier = multiplier,
                    mode = mode,
                    promptText = prompt,
                    correctAnswer = multiplier,
                    options = options,
                    trickHint = trick
                )
            }
            DodgingMode.CLASSIC_KEYPAD -> {
                DodgingQuestion(
                    tableNum = tableNum,
                    multiplier = multiplier,
                    mode = mode,
                    promptText = "$tableNum × $multiplier = ?",
                    correctAnswer = product,
                    options = emptyList(),
                    trickHint = trick
                )
            }
            DodgingMode.CLASSIC_MCQ, DodgingMode.TIMED_SPRINT -> {
                val options = (MathTricks.generateDistractors(tableNum, multiplier) + product).shuffled()
                DodgingQuestion(
                    tableNum = tableNum,
                    multiplier = multiplier,
                    mode = mode,
                    promptText = "$tableNum × $multiplier = ?",
                    correctAnswer = product,
                    options = options,
                    trickHint = trick
                )
            }
        }
    }

    fun recordGameFact(tableNum: Int, multiplier: Int, isCorrect: Boolean, responseMs: Long) {
        viewModelScope.launch {
            repository.recordFactAttempt(tableNum, multiplier, isCorrect, responseMs)
        }
    }

    fun completeGameSession(
        gameId: String,
        modeLabel: String,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        bestStreak: Int,
        durationSec: Int
    ) {
        viewModelScope.launch {
            repository.updateGameRecord(gameId, score, durationSec)
            repository.recordSession(
                mode = modeLabel,
                score = score,
                correctCount = correctCount,
                totalQuestions = totalQuestions,
                bestStreak = bestStreak,
                durationSec = durationSec
            )
        }
    }

    fun setSoundChimesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundChimesEnabled(enabled) }
    }

    fun resetAllProgress() {
        viewModelScope.launch { repository.resetAllProgress() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                return TableCraftViewModel(TableRepository(app.applicationContext)) as T
            }
        }
    }
}

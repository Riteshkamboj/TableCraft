package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.TableCraftViewModel
import com.example.ui.games.FactorGridGameScreen
import com.example.ui.games.MemoryMatchGameScreen
import com.example.ui.games.MeteorMathGameScreen
import com.example.ui.games.TruthBlitzGameScreen
import com.example.ui.screens.ArcadeGameId
import com.example.ui.screens.DodgingExerciseScreen
import com.example.ui.screens.GamesArcadeScreen
import com.example.ui.screens.MasteryLabScreen
import com.example.ui.screens.TablesExplorerScreen
import com.example.ui.theme.TableCraftTheme

private const val ROUTE_TABLES = "tables"
private const val ROUTE_DODGING = "dodging"
private const val ROUTE_GAMES = "games"
private const val ROUTE_MASTERY = "mastery"
private const val ROUTE_GAME_MEMORY = "game_memory"
private const val ROUTE_GAME_METEOR = "game_meteor"
private const val ROUTE_GAME_TRUTH = "game_truth"
private const val ROUTE_GAME_GRID = "game_grid"

private data class TopNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_NAV_ITEMS = listOf(
    TopNavItem(ROUTE_TABLES, R.string.nav_tables, Icons.Filled.GridOn, Icons.Outlined.GridOn),
    TopNavItem(ROUTE_DODGING, R.string.nav_dodging, Icons.Filled.Bolt, Icons.Outlined.Bolt),
    TopNavItem(ROUTE_GAMES, R.string.nav_games, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    TopNavItem(ROUTE_MASTERY, R.string.nav_mastery, Icons.Filled.Psychology, Icons.Outlined.Psychology)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TableCraftTheme {
                TableCraftApp()
            }
        }
    }
}

@Composable
fun TableCraftApp(
    viewModel: TableCraftViewModel = viewModel(factory = TableCraftViewModel.Factory)
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TABLES

    val allFacts by viewModel.allFacts.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val flashHideMode by viewModel.flashHideMode.collectAsStateWithLifecycle()
    val revealedKeys by viewModel.revealedFactKeys.collectAsStateWithLifecycle()
    val dodgingState by viewModel.dodgingState.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentSessions.collectAsStateWithLifecycle()
    val gameRecords by viewModel.gameRecords.collectAsStateWithLifecycle()

    val dueCount = remember(allFacts) {
        val now = System.currentTimeMillis()
        allFacts.count { it.attempts > 0 && it.nextReviewAtMillis <= now }
    }

    val isTopLevelRoute = currentRoute in setOf(ROUTE_TABLES, ROUTE_DODGING, ROUTE_GAMES, ROUTE_MASTERY)

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar {
                        TOP_NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail {
                        TOP_NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TABLES
                    ) {
                        composable(ROUTE_TABLES) {
                            TablesExplorerScreen(
                                allFacts = allFacts,
                                stats = stats,
                                flashHideMode = flashHideMode,
                                revealedKeys = revealedKeys,
                                onSelectTable = viewModel::selectTable,
                                onToggleFlashHide = viewModel::toggleFlashHideMode,
                                onToggleRevealFact = viewModel::toggleRevealFact,
                                onRevealAllTable = viewModel::revealAllFactsForTable,
                                onDrillTable = { tableNum ->
                                    viewModel.startDodgingForSingleTable(tableNum)
                                    navigateTopTab(ROUTE_DODGING)
                                }
                            )
                        }

                        composable(ROUTE_DODGING) {
                            DodgingExerciseScreen(
                                state = dodgingState,
                                dueCount = dueCount,
                                onToggleTable = viewModel::toggleDodgingTable,
                                onSelectPreset = viewModel::setDodgingTablesPreset,
                                onSelectMode = viewModel::setDodgingMode,
                                onSelectQuestionCount = viewModel::setDodgingQuestionCount,
                                onStart = viewModel::startDodgingExercise,
                                onAnswerOption = viewModel::submitDodgingAnswer,
                                onKeypadDigit = viewModel::appendKeypadDigit,
                                onKeypadBackspace = viewModel::backspaceKeypad,
                                onKeypadSubmit = viewModel::submitKeypadAnswer,
                                onNextQuestion = viewModel::advanceDodgingQuestion,
                                onQuitToSetup = viewModel::resetDodgingToSetup
                            )
                        }

                        composable(ROUTE_GAMES) {
                            GamesArcadeScreen(
                                gameRecords = gameRecords,
                                onLaunchGame = { game ->
                                    val route = when (game) {
                                        ArcadeGameId.MEMORY_MATCH -> ROUTE_GAME_MEMORY
                                        ArcadeGameId.METEOR_MATH -> ROUTE_GAME_METEOR
                                        ArcadeGameId.TRUTH_BLITZ -> ROUTE_GAME_TRUTH
                                        ArcadeGameId.FACTOR_GRID -> ROUTE_GAME_GRID
                                    }
                                    navController.navigate(route)
                                }
                            )
                        }

                        composable(ROUTE_MASTERY) {
                            MasteryLabScreen(
                                allFacts = allFacts,
                                stats = stats,
                                recentSessions = recentSessions,
                                dueCount = dueCount,
                                onStartDueReview = {
                                    viewModel.startDueReviewExercise()
                                    navigateTopTab(ROUTE_DODGING)
                                },
                                onResetProgress = viewModel::resetAllProgress
                            )
                        }

                        composable(ROUTE_GAME_MEMORY) {
                            MemoryMatchGameScreen(
                                selectedTables = dodgingState.selectedTables,
                                onFactResult = viewModel::recordGameFact,
                                onGameComplete = { score, correct, total, bestStreak, dur ->
                                    viewModel.completeGameSession(
                                        ArcadeGameId.MEMORY_MATCH.id,
                                        "MEMORY_MATCH",
                                        score,
                                        correct,
                                        total,
                                        bestStreak,
                                        dur
                                    )
                                },
                                onExit = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_GAME_METEOR) {
                            MeteorMathGameScreen(
                                selectedTables = dodgingState.selectedTables,
                                onFactResult = viewModel::recordGameFact,
                                onGameComplete = { score, correct, total, bestStreak, dur ->
                                    viewModel.completeGameSession(
                                        ArcadeGameId.METEOR_MATH.id,
                                        "METEOR_MATH",
                                        score,
                                        correct,
                                        total,
                                        bestStreak,
                                        dur
                                    )
                                },
                                onExit = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_GAME_TRUTH) {
                            TruthBlitzGameScreen(
                                selectedTables = dodgingState.selectedTables,
                                onFactResult = viewModel::recordGameFact,
                                onGameComplete = { score, correct, total, bestStreak, dur ->
                                    viewModel.completeGameSession(
                                        ArcadeGameId.TRUTH_BLITZ.id,
                                        "TRUTH_BLITZ",
                                        score,
                                        correct,
                                        total,
                                        bestStreak,
                                        dur
                                    )
                                },
                                onExit = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_GAME_GRID) {
                            FactorGridGameScreen(
                                selectedTables = dodgingState.selectedTables,
                                onFactResult = viewModel::recordGameFact,
                                onGameComplete = { score, correct, total, bestStreak, dur ->
                                    viewModel.completeGameSession(
                                        ArcadeGameId.FACTOR_GRID.id,
                                        "FACTOR_GRID",
                                        score,
                                        correct,
                                        total,
                                        bestStreak,
                                        dur
                                    )
                                },
                                onExit = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

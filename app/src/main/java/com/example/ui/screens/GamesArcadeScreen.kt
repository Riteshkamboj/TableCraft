package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRecordEntity
import com.example.ui.components.StudyHeroBanner
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.EmeraldSuccess

enum class ArcadeGameId(
    val id: String,
    val title: String,
    val tagline: String,
    val memoryBenefit: String,
    val accent: Color,
    val icon: ImageVector
) {
    MEMORY_MATCH(
        id = "memory_match",
        title = "Memory Flip Match",
        tagline = "Flip cards & pair 12–19 equations with their exact products",
        memoryBenefit = "Visual-spatial recall",
        accent = CobaltPrimary,
        icon = Icons.Filled.Style
    ),
    METEOR_MATH(
        id = "meteor_math",
        title = "Meteor Defense",
        tagline = "Blast falling multiplication meteors on the keypad before impact",
        memoryBenefit = "Automaticity under pressure",
        accent = CoralTertiary,
        icon = Icons.Filled.RocketLaunch
    ),
    TRUTH_BLITZ(
        id = "truth_blitz",
        title = "Truth Blitz (60s)",
        tagline = "Spot sneaky near-miss products vs true equations at lightning speed",
        memoryBenefit = "Error detection & intuition",
        accent = AmberGold,
        icon = Icons.Filled.Bolt
    ),
    FACTOR_GRID(
        id = "factor_grid",
        title = "Product Grid Hunt",
        tagline = "Scan a 12-tile product matrix and tap the matching answer fast",
        memoryBenefit = "Pattern recognition",
        accent = EmeraldSuccess,
        icon = Icons.Filled.GridView
    )
}

@Composable
fun GamesArcadeScreen(
    gameRecords: Map<String, GameRecordEntity>,
    onLaunchGame: (ArcadeGameId) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudyHeroBanner(
                drawableRes = R.drawable.img_games_arcade,
                title = stringResource(R.string.games_title),
                subtitle = "Four fast-paced memory games to lock tables 12–19 in long-term recall.",
                darkOverlay = true
            )
        }

        items(ArcadeGameId.entries, key = { it.id }) { game ->
            val record = gameRecords[game.id]
            Card(
                onClick = { onLaunchGame(game) },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_card_${game.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = game.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = game.icon,
                                contentDescription = game.title,
                                tint = game.accent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = game.accent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = game.memoryBenefit,
                                style = MaterialTheme.typography.labelSmall,
                                color = game.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = game.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (record != null && record.gamesPlayed > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Best score",
                                    tint = AmberGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Best: ${record.highScore} • Played ${record.gamesPlayed}×",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Play ${game.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

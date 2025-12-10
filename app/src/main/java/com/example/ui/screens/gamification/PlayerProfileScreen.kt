package com.example.ui.screens.gamification

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.PlayerProgressEntity
import com.example.core.gamification.GamificationRanks
import com.example.core.gamification.LeaderboardStanding
import com.example.core.gamification.engine.ArcadeGameMode
import com.example.core.repository.ArcadeRepository
import com.example.core.repository.AuthRepository
import com.example.core.repository.GamificationRepository
import com.example.core.repository.ProgressRepository
import com.example.ui.components.MetricTile
import com.example.ui.theme.AccentFlame
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.GameCyan
import com.example.ui.theme.GameGold
import com.example.ui.theme.GameLavender
import com.example.ui.theme.TabularNumericStyle

@Composable
fun PlayerProfileScreen(
    gamificationRepository: GamificationRepository,
    progressRepository: ProgressRepository,
    onNavigateBack: () -> Unit,
    arcadeRepository: ArcadeRepository? = null,
    authRepository: AuthRepository? = null
) {
    val progress by gamificationRepository.playerProgressFlow.collectAsState(initial = PlayerProgressEntity())
    val achievements by gamificationRepository.allAchievementsFlow.collectAsState(initial = emptyList())
    val allBests by gamificationRepository.allBestsFlow.collectAsState(initial = emptyList())

    var playerName by remember { mutableStateOf("You") }
    var driftBest by remember { mutableIntStateOf(0) }
    var reflexBest by remember { mutableIntStateOf(0) }
    var shieldBest by remember { mutableIntStateOf(0) }
    var overdriveBest by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        authRepository?.getActiveUser()?.let { u ->
            playerName = u.displayName.ifBlank { "Practitioner" }
        }
        if (arcadeRepository != null) {
            driftBest = arcadeRepository.getHighScoreForMode(ArcadeGameMode.ARCADE_DRIFT.name)
            reflexBest = arcadeRepository.getHighScoreForMode(ArcadeGameMode.REFLEX_CORE.name)
            shieldBest = arcadeRepository.getHighScoreForMode(ArcadeGameMode.BREATH_SHIELD.name)
            overdriveBest = arcadeRepository.getHighScoreForMode(ArcadeGameMode.HYPER_OVERDRIVE.name)
        }
    }

    val overallXp = progress?.overallXp ?: 0
    val leagueTier = remember(overallXp) { GamificationRanks.getLeagueTier(overallXp) }
    val bestArcadeOverall = maxOf(driftBest, reflexBest, shieldBest, overdriveBest)
    val standings = remember(playerName, overallXp, bestArcadeOverall) {
        GamificationRanks.getDivisionStandings(playerName, overallXp, bestArcadeOverall)
    }

    val focusRank = GamificationRanks.getFocusRank(progress?.focusXp ?: 0)
    val breathRank = GamificationRanks.getBreathingRank(progress?.breathingXp ?: 0)
    val (nextFocusRank, xpToNextFocus) = GamificationRanks.getNextRankThreshold(progress?.focusXp ?: 0, true)
    val (nextBreathRank, xpToNextBreath) = GamificationRanks.getNextRankThreshold(progress?.breathingXp ?: 0, false)

    val totalStars = remember(allBests) { allBests.sumOf { it.bestStars } }
    val bestChallengeScore = remember(allBests) { allBests.maxOfOrNull { it.bestScore } ?: 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("profile_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Rankings & High Scores",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. SaaS League Division Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(leagueTier.colorHex).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(leagueTier.colorHex).copy(alpha = 0.2f))
                                        .border(2.dp, Color(leagueTier.colorHex), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color(leagueTier.colorHex),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = leagueTier.name.uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                        color = Color(leagueTier.colorHex)
                                    )
                                    Text(
                                        text = leagueTier.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${progress?.streakShields ?: 1} Shield",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "League Promotion Progress",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$overallXp / ${leagueTier.nextTierXp} XP",
                                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LinearProgressIndicator(
                            progress = { leagueTier.progressFraction(overallXp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(leagueTier.colorHex),
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }

            // 2. High Scores & Personal Records Vault
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "High Scores & Records Vault",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HighScoreMiniCard(
                                modeTitle = "Drift",
                                score = driftBest,
                                accent = GameCyan,
                                modifier = Modifier.weight(1f)
                            )
                            HighScoreMiniCard(
                                modeTitle = "Reflex",
                                score = reflexBest,
                                accent = GameGold,
                                modifier = Modifier.weight(1f)
                            )
                            HighScoreMiniCard(
                                modeTitle = "Shield",
                                score = shieldBest,
                                accent = GameLavender,
                                modifier = Modifier.weight(1f)
                            )
                            HighScoreMiniCard(
                                modeTitle = "Overdrive",
                                score = overdriveBest,
                                accent = AccentFlame,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Pathway Stars",
                                value = "★ $totalStars",
                                icon = Icons.Default.Star,
                                iconTint = AccentFlame,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Challenge Best",
                                value = "$bestChallengeScore",
                                icon = Icons.Default.AutoAwesome,
                                iconTint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. SaaS Division Standings Leaderboard
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Division Standings",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Earn XP in Pathways & Aether Pulse to overtake division pacesetters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        standings.forEach { row ->
                            LeaderboardRowItem(standing = row)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            // 4. Dual Discipline Mastery Ranks
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Discipline Mastery",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        RankProgressBar(
                            title = "Focus Mastery: $focusRank (Lvl ${progress?.focusLevel ?: 1}/120)",
                            xp = progress?.focusXp ?: 0,
                            nextRank = nextFocusRank,
                            xpNeeded = xpToNextFocus,
                            barColor = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        RankProgressBar(
                            title = "Breath Mastery: $breathRank (Lvl ${progress?.breathingLevel ?: 1}/120)",
                            xp = progress?.breathingXp ?: 0,
                            nextRank = nextBreathRank,
                            xpNeeded = xpToNextBreath,
                            barColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // 5. Achievements Header & List
            item {
                Text(
                    text = "Achievements (${achievements.count { it.unlocked }} / ${achievements.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(achievements) { ach ->
                AchievementCard(achievement = ach)
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun HighScoreMiniCard(
    modeTitle: String,
    score: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = modeTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$score",
                style = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@Composable
private fun LeaderboardRowItem(standing: LeaderboardStanding) {
    val bgColor = if (standing.isCurrentUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
    }
    val borderColor = if (standing.isCurrentUser) MaterialTheme.colorScheme.primary else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "#${standing.rankPosition}",
                style = TabularNumericStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = if (standing.rankPosition <= 3) GameGold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(30.dp)
            )
            Column {
                Text(
                    text = if (standing.isCurrentUser) "${standing.playerName} (You)" else standing.playerName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (standing.isCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${standing.leagueBadge} · Best Run ${standing.highScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = "${standing.totalXp} XP",
            style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RankProgressBar(
    title: String,
    xp: Int,
    nextRank: String,
    xpNeeded: Int,
    barColor: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$xp XP",
                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (xp % 1000) / 1000f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (xpNeeded > 0) "$xpNeeded XP to $nextRank" else "Maximum Rank reached!",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun AchievementCard(achievement: AchievementEntity) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (achievement.unlocked) 0.5f else 0.25f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (achievement.unlocked) AccentGreen.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (achievement.unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (achievement.unlocked) AccentGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = achievement.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (achievement.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

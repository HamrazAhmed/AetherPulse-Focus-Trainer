package com.example.ui.screens.gamification

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.entity.ChallengeBestEntity
import com.example.core.database.entity.DailyChallengeEntity
import com.example.core.database.entity.PlayerProgressEntity
import com.example.core.gamification.ChallengeCatalog
import com.example.core.gamification.ChallengeDefinition
import com.example.core.gamification.GamificationRanks
import com.example.core.repository.ArcadeRepository
import com.example.core.repository.GamificationRepository
import com.example.ui.theme.AccentFlame
import com.example.ui.theme.GameArenaDeep
import com.example.ui.theme.GameArenaHorizon
import com.example.ui.theme.GameCyan
import com.example.ui.theme.GameGold
import com.example.ui.theme.TabularNumericStyle

@Composable
fun TrainingMapScreen(
    gamificationRepository: GamificationRepository,
    arcadeRepository: ArcadeRepository,
    onSelectChallenge: (ChallengeDefinition) -> Unit,
    onOpenArcadeGame: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    var selectedPath by remember { mutableIntStateOf(0) } // 0 = Focus, 1 = Breathing

    val playerProgress by gamificationRepository.playerProgressFlow.collectAsState(initial = PlayerProgressEntity())
    val allBests by gamificationRepository.allBestsFlow.collectAsState(initial = emptyList())
    val arcadeBest by arcadeRepository.highScoreFlow.collectAsState(initial = 0)
    var dailyChallenge by remember { mutableStateOf<DailyChallengeEntity?>(null) }

    LaunchedEffect(Unit) {
        gamificationRepository.initializeIfEmpty()
        dailyChallenge = gamificationRepository.getTodayDailyChallenge()
    }

    val bestsMap = remember(allBests) {
        allBests.associateBy { it.challengeId }
    }

    val totalStarsEarned = remember(allBests) {
        allBests.sumOf { it.bestStars }
    }

    val overallXp = playerProgress?.overallXp ?: 0
    val leagueTier = remember(overallXp) { GamificationRanks.getLeagueTier(overallXp) }

    val currentUnlockedLevel = if (selectedPath == 0) {
        playerProgress?.focusLevel ?: 1
    } else {
        playerProgress?.breathingLevel ?: 1
    }

    val chapters = if (selectedPath == 0) ChallengeCatalog.focusChapters else ChallengeCatalog.breathingChapters
    val challenges = if (selectedPath == 0) ChallengeCatalog.focusChallenges else ChallengeCatalog.breathingChallenges

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // SaaS League Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(leagueTier.colorHex).copy(alpha = 0.18f))
                                .border(1.5.dp, Color(leagueTier.colorHex), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(leagueTier.colorHex),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${leagueTier.name} · ${leagueTier.subtitle}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$overallXp / ${leagueTier.nextTierXp} XP · ★ $totalStarsEarned Stars",
                                style = TabularNumericStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigateToProfile() }
                            .testTag("open_profile_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Ranks & High Scores",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Standings",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { leagueTier.progressFraction(overallXp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(leagueTier.colorHex),
                    trackColor = MaterialTheme.colorScheme.surface
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Path Selector Tabs (Focus Path vs Breathing Path)
        TabRow(
            selectedTabIndex = selectedPath,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedPath]),
                    color = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
        ) {
            Tab(
                selected = selectedPath == 0,
                onClick = { selectedPath = 0 },
                text = { Text("FOCUS PATH (120)", fontWeight = if (selectedPath == 0) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier.testTag("tab_focus_path")
            )
            Tab(
                selected = selectedPath == 1,
                onClick = { selectedPath = 1 },
                text = { Text("BREATHE PATH (120)", fontWeight = if (selectedPath == 1) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier.testTag("tab_breathing_path")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable Pathway Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Daily Quest + Arcade High Score Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dailyChallenge?.let { daily ->
                        DailyChallengeBanner(
                            daily = daily,
                            onStartDaily = {
                                val chal = if (selectedPath == 0) {
                                    ChallengeCatalog.getChallengeById(daily.focusChallengeId)
                                } else {
                                    ChallengeCatalog.getChallengeById(daily.breathingChallengeId)
                                }
                                if (chal != null) onSelectChallenge(chal)
                            }
                        )
                    }

                    // Aether Pulse High Score Arena Banner
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = GameArenaHorizon),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenArcadeGame() }
                            .testTag("train_aether_pulse_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(GameCyan),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = null,
                                        tint = GameArenaDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Aether Pulse · 60fps Arena",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "High Score: $arcadeBest · Ranked XP Mode",
                                        style = TabularNumericStyle.copy(fontSize = 12.sp),
                                        color = GameGold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GameCyan
                            ) {
                                Text(
                                    text = "Launch",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GameArenaDeep,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Connected Winding Chapters
            items(chapters) { (chNum, chTitle) ->
                val chChallenges = challenges.filter { it.chapter == chNum }
                WindingChapterPathwayCard(
                    chapterNumber = chNum,
                    chapterTitle = chTitle,
                    challenges = chChallenges,
                    unlockedLevel = currentUnlockedLevel,
                    bestsMap = bestsMap,
                    isFocusPath = selectedPath == 0,
                    onLevelClicked = { chal -> onSelectChallenge(chal) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun DailyChallengeBanner(
    daily: DailyChallengeEntity,
    onStartDaily: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Daily Ranked Quest",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (daily.focusCompleted && daily.breathingCompleted) "Completed (+50 League XP Claimed)" else "Complete for +50 League XP bonus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onStartDaily)
                    .testTag("start_daily_challenge_button")
            ) {
                Text(
                    text = "Play",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Formats each Chapter as a structured SaaS Roadmap card with a Winding Serpentine 2-Row Path
 * (1 -> 2 -> 3 -> 4 -> 5 on Top Row, curving down into 10(Boss) <- 9 <- 8 <- 7 <- 6 on Bottom Row)
 * with Bezier path connectors drawn underneath.
 */
@Composable
private fun WindingChapterPathwayCard(
    chapterNumber: Int,
    chapterTitle: String,
    challenges: List<ChallengeDefinition>,
    unlockedLevel: Int,
    bestsMap: Map<String, ChallengeBestEntity>,
    isFocusPath: Boolean,
    onLevelClicked: (ChallengeDefinition) -> Unit
) {
    val accentColor = if (isFocusPath) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val completedInChapter = challenges.count { (bestsMap[it.id]?.bestStars ?: 0) > 0 }
    val chapterStars = challenges.sumOf { bestsMap[it.id]?.bestStars ?: 0 }
    val maxChapterStars = challenges.size * 3

    val row1 = challenges.take(5) // Levels x1..x5 (left to right)
    val row2 = challenges.drop(5).reversed() // Levels x10(Boss)..x6 (displayed right-to-left serpentine)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CHAPTER $chapterNumber · PATHWAY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = accentColor
                    )
                    Text(
                        text = chapterTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = AccentFlame,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$chapterStars / $maxChapterStars",
                            style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { completedInChapter.toFloat() / challenges.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Winding Serpentine 2-Row Pathway Box with Canvas Connectors
            Box(modifier = Modifier.fillMaxWidth()) {
                val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val topY = h * 0.16f
                    val botY = h * 0.84f
                    val path = Path().apply {
                        moveTo(0f, topY)
                        lineTo(w * 0.92f, topY)
                        cubicTo(w * 1.04f, topY, w * 1.04f, botY, w * 0.92f, botY)
                        lineTo(0f, botY)
                    }
                    drawPath(
                        path = path,
                        color = trackColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Top Row: Levels 1 -> 5
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row1.forEach { chal ->
                            val isUnlocked = chal.level <= unlockedLevel
                            val isCurrent = chal.level == unlockedLevel
                            val best = bestsMap[chal.id]
                            LevelNodePill(
                                challenge = chal,
                                isUnlocked = isUnlocked,
                                isCurrent = isCurrent,
                                stars = best?.bestStars ?: 0,
                                bestScore = best?.bestScore ?: 0,
                                accentColor = accentColor,
                                onClick = { if (isUnlocked) onLevelClicked(chal) }
                            )
                        }
                    }

                    // Bottom Serpentine Row: Levels 10(Boss) <- 9 <- 8 <- 7 <- 6
                    if (row2.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            row2.forEach { chal ->
                                val isUnlocked = chal.level <= unlockedLevel
                                val isCurrent = chal.level == unlockedLevel
                                val best = bestsMap[chal.id]
                                LevelNodePill(
                                    challenge = chal,
                                    isUnlocked = isUnlocked,
                                    isCurrent = isCurrent,
                                    stars = best?.bestStars ?: 0,
                                    bestScore = best?.bestScore ?: 0,
                                    accentColor = accentColor,
                                    onClick = { if (isUnlocked) onLevelClicked(chal) }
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
private fun LevelNodePill(
    challenge: ChallengeDefinition,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    stars: Int,
    bestScore: Int,
    accentColor: Color,
    onClick: () -> Unit
) {
    val isBoss = challenge.isBoss
    val containerColor = when {
        isBoss && isUnlocked -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
        isCurrent -> accentColor.copy(alpha = 0.24f)
        isUnlocked -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
    }

    val borderColor = when {
        isCurrent -> accentColor
        isBoss && isUnlocked -> GameGold
        stars == 3 -> accentColor.copy(alpha = 0.6f)
        else -> Color.Transparent
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(
                width = if (isCurrent || (isBoss && isUnlocked) || stars == 3) 2.dp else 1.dp,
                color = if (borderColor != Color.Transparent) borderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = isUnlocked, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("level_node_${challenge.id}")
    ) {
        if (isBoss) {
            Icon(
                imageVector = Icons.Default.MilitaryTech,
                contentDescription = "Boss",
                tint = if (isUnlocked) GameGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.size(18.dp)
            )
        } else if (!isUnlocked) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Locked",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.size(15.dp)
            )
        } else {
            Text(
                text = "${challenge.level}",
                style = TabularNumericStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = if (isCurrent) accentColor else MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Stars row
        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
            for (s in 1..3) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (s <= stars) AccentFlame else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                    modifier = Modifier.size(10.dp)
                )
            }
        }

        if (bestScore > 0) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$bestScore",
                style = TabularNumericStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

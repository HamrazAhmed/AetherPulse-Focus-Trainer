package com.example.ui.screens.gamification

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.gamification.ChallengeResultData
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.FocusSecondaryButton
import com.example.ui.components.VictoryConfettiCanvas
import com.example.ui.components.VictoryTrophyEmblemCanvas
import com.example.ui.theme.AccentFlame
import com.example.ui.theme.GameCyan
import com.example.ui.theme.GameGold
import com.example.ui.theme.TabularNumericStyle
import java.util.Locale

@Composable
fun ChallengeResultScreen(
    result: ChallengeResultData,
    onContinue: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val scoreAnim = remember { Animatable(0f) }
    LaunchedEffect(result.score) {
        scoreAnim.animateTo(
            targetValue = result.score.toFloat(),
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 60fps Confetti & Golden Sparkle Shower on Victory
        if (result.passed) {
            VictoryConfettiCanvas(modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                // 3D Rotating Golden Trophy / Medallion Emblem
                VictoryTrophyEmblemCanvas(
                    stars = result.stars,
                    isVictory = result.passed,
                    modifier = Modifier.size(136.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Stars Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (s in 1..3) {
                        val earned = s <= result.stars
                        Icon(
                            imageVector = if (earned) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Star $s",
                            tint = if (earned) GameGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.size(if (s == 2) 44.dp else 34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (result.passed) GameGold.copy(alpha = 0.18f) else AccentFlame.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (result.passed) GameGold else AccentFlame,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (result.passed) "CHAMPIONSHIP VICTORY · LEVEL ${result.level}" else "KEEP PRACTICING · LEVEL ${result.level}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            color = if (result.passed) GameGold else AccentFlame
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (result.passed) "You Won! Next Level Unlocked" else "Almost There! Try Again",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Championship Score & Telemetry Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (result.passed) GameGold.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${scoreAnim.value.toInt()}",
                            style = TabularNumericStyle.copy(
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (result.passed) GameGold else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "TOTAL VICTORY SCORE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (result.speedBonusPoints > 0 || result.peakSpeedMultiplier > 1.05f) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GameCyan.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = GameCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "SPEED BONUS +%d PTS · PEAK x%.2f",
                                            result.speedBonusPoints,
                                            result.peakSpeedMultiplier
                                        ),
                                        style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = GameCyan
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBox(label = "Accuracy", value = "${(result.accuracy * 100).toInt()}%")
                            StatBox(label = "Best Combo", value = "${result.bestCombo}x")
                            StatBox(label = "XP Earned", value = "+${result.xpEarned}")
                        }

                        if (result.averageReactionTimeMs > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Average Reaction Speed: ${result.averageReactionTimeMs} ms",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom Actions
            Column(modifier = Modifier.fillMaxWidth()) {
                if (result.passed && result.level < 120) {
                    FocusPrimaryButton(
                        text = "Next Level (Level ${result.level + 1})",
                        onClick = onContinue,
                        testTag = "next_challenge_button"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    FocusPrimaryButton(
                        text = "Play Again",
                        onClick = onRetry,
                        testTag = "retry_challenge_button"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                FocusSecondaryButton(
                    text = "Back to Training Map",
                    onClick = onExit,
                    testTag = "back_to_map_button"
                )
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

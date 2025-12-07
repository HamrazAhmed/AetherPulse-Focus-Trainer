package com.example.ui.screens.practice

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.feedback.AmbientMusicPlayer
import com.example.core.model.BreathingPatternType
import com.example.core.model.FocusActivityType
import com.example.ui.components.RelaxSoundQuickBar

@Composable
fun PracticeScreen(
    onNavigateToFocusSetup: (String) -> Unit,
    onNavigateToBreathingSetup: (String) -> Unit,
    onNavigateToMusicStudio: () -> Unit = {},
    musicPlayer: AmbientMusicPlayer = remember { AmbientMusicPlayer() }
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Focus, 1 = Breathing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "2D & 3D Interactive Exercises",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Select a 2D or 3D guided exercise and pair it with soothing acoustic soundscapes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Embedded Relax Soundscape Quick Bar
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                RelaxSoundQuickBar(musicPlayer = musicPlayer)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Segmented Tabs: Focus vs Breathing
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = "3D FOCUS",
                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier.testTag("tab_focus")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = "3D BREATHE",
                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier.testTag("tab_breathe")
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (selectedTab == 0) {
            Text(
                text = "Focus & Visual Tracking",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Focus Point (3D Gyro & Warp)",
                subtitle = "Track a smooth 3D Gyro Singularity, 3D Hex Warp Gate, or 2D Lissajous ribbon",
                icon = Icons.Default.RadioButtonChecked,
                tag = "3D / 2D",
                onClick = { onNavigateToFocusSetup(FocusActivityType.FOCUS_POINT.name) },
                testTag = "exercise_focus_point"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Focus Reflex Matrix",
                subtitle = "High-speed 3x3 target response grid with reaction telemetry",
                icon = Icons.Default.FilterCenterFocus,
                tag = "Interactive",
                onClick = { onNavigateToFocusSetup(FocusActivityType.FOCUS_CHALLENGE.name) },
                testTag = "exercise_focus_challenge"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Sustained Deep Focus",
                subtitle = "Stationary 3D sacred gimbal anchor for deep work & study blocks",
                icon = Icons.Default.HourglassTop,
                tag = "Deep Work",
                onClick = { onNavigateToFocusSetup(FocusActivityType.SUSTAINED_FOCUS.name) },
                testTag = "exercise_sustained_focus"
            )
        } else {
            Text(
                text = "3D Sacred Geometry Breathwork",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Calm Breathing (3D Torus)",
                subtitle = "4s Inhale · 6s Exhale with 3D rotating geodesic torus sphere",
                icon = Icons.Default.Air,
                tag = "3D Torus",
                onClick = { onNavigateToBreathingSetup(BreathingPatternType.CALM.name) },
                testTag = "pattern_calm"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Box Breathing (3D Sacred Lotus)",
                subtitle = "4s In · 4s Hold · 4s Out · 4s Hold with 3D phyllotaxis lotus mandala",
                icon = Icons.Default.CenterFocusStrong,
                tag = "3D Lotus",
                onClick = { onNavigateToBreathingSetup(BreathingPatternType.BOX.name) },
                testTag = "pattern_box"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Balanced Coherence (2D Aurora)",
                subtitle = "5s In · 5s Out with parallax bioluminescent ocean waves",
                icon = Icons.Default.SelfImprovement,
                tag = "2D Aurora",
                onClick = { onNavigateToBreathingSetup(BreathingPatternType.BALANCED.name) },
                testTag = "pattern_balanced"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ExerciseSelectionCard(
                title = "Custom Cadence Builder",
                subtitle = "Configure custom inhale, hold, and exhale durations with any 2D/3D visualizer",
                icon = Icons.Default.Tune,
                tag = "Custom",
                onClick = { onNavigateToBreathingSetup(BreathingPatternType.CUSTOM.name) },
                testTag = "pattern_custom"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        ExerciseSelectionCard(
            title = "Soundscape Studio",
            subtitle = "Compose & layer custom ambient focus loops and relaxation tracks",
            icon = Icons.Default.MusicNote,
            tag = "Studio",
            onClick = onNavigateToMusicStudio,
            testTag = "practice_soundscape_studio"
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ExerciseSelectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Select",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

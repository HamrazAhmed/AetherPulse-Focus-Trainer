package com.example.ui.screens.progress

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiRepository
import com.example.core.ai.AiWeeklyReflection
import com.example.core.ai.SampleAiRepository
import com.example.core.repository.AllTimeProgressData
import com.example.core.repository.ProgressRepository
import com.example.core.repository.TodayProgressData
import com.example.core.repository.WeeklyProgressData
import com.example.ui.components.DailyMinutesBarChart
import com.example.ui.components.FocusVsBreathingComparisonCard
import com.example.ui.components.MetricTile
import com.example.ui.theme.AccentFlame
import kotlinx.coroutines.launch

@Composable
fun ProgressScreen(
    progressRepository: ProgressRepository,
    aiRepository: AiRepository = remember { SampleAiRepository() }
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(1) } // 0 = Today, 1 = This Week, 2 = All Time

    var todayData by remember { mutableStateOf(TodayProgressData()) }
    var weeklyData by remember { mutableStateOf(WeeklyProgressData(emptyList(), 0, 0, 0f, 0)) }
    var allTimeData by remember { mutableStateOf(AllTimeProgressData(0, 0, 0, 0, 0, "Balanced")) }

    var aiReflection by remember { mutableStateOf<AiWeeklyReflection?>(null) }
    var isAiLoading by remember { mutableStateOf(false) }

    fun refreshData() {
        scope.launch {
            todayData = progressRepository.getTodayProgress()
            val w = progressRepository.getWeeklyProgress()
            weeklyData = w
            allTimeData = progressRepository.getAllTimeProgress()

            isAiLoading = true
            val focusMins = w.dailyList.sumOf { it.focusMinutes }
            val breathMins = w.dailyList.sumOf { it.breathingMinutes }
            aiReflection = aiRepository.generateWeeklyReflection(
                totalMinutes = w.totalMinutes,
                totalSessions = w.totalSessions,
                focusMinutes = focusMins,
                breathingMinutes = breathMins,
                currentStreak = w.currentStreak
            )
            isAiLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Practice Progress",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            IconButton(
                onClick = { refreshData() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .testTag("progress_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab Selector: Today / This Week / All Time
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                text = { Text("Today", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier.testTag("tab_today")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("This Week", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier.testTag("tab_week")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("All Time", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier.testTag("tab_all_time")
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Content according to selected tab
        when (selectedTab) {
            0 -> {
                // Today Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Total Today",
                        value = "${todayData.totalMinutes} min",
                        icon = Icons.Default.Timer,
                        iconTint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Sessions",
                        value = "${todayData.sessionCount}",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Focus Minutes",
                        value = "${todayData.focusMinutes} min",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Breath Minutes",
                        value = "${todayData.breathingMinutes} min",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                FocusVsBreathingComparisonCard(
                    focusMinutes = todayData.focusMinutes,
                    breathingMinutes = todayData.breathingMinutes
                )
            }
            1 -> {
                // This Week Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Week Total",
                        value = "${weeklyData.totalMinutes} min",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Sessions",
                        value = "${weeklyData.totalSessions}",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Streak",
                        value = "${weeklyData.currentStreak} d",
                        icon = Icons.Default.LocalFireDepartment,
                        iconTint = AccentFlame,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Daily Minutes Bar Chart
                if (weeklyData.dailyList.isNotEmpty()) {
                    DailyMinutesBarChart(days = weeklyData.dailyList)
                }

                Spacer(modifier = Modifier.height(16.dp))

                val weekFocus = weeklyData.dailyList.sumOf { it.focusMinutes }
                val weekBreath = weeklyData.dailyList.sumOf { it.breathingMinutes }
                FocusVsBreathingComparisonCard(
                    focusMinutes = weekFocus,
                    breathingMinutes = weekBreath
                )

                Spacer(modifier = Modifier.height(16.dp))

                // AI Weekly Coaching Reflection Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Practice Reflection",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "COACHING",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (isAiLoading) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else if (aiReflection != null) {
                            Text(
                                text = aiReflection?.headline ?: "",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = aiReflection?.summary ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Next Action: ${aiReflection?.suggestion}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            2 -> {
                // All Time Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "All-Time Time",
                        value = "${allTimeData.totalMinutes} min",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Total Sessions",
                        value = "${allTimeData.totalSessions}",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Longest Streak",
                        value = "${allTimeData.longestStreak} days",
                        icon = Icons.Default.LocalFireDepartment,
                        iconTint = AccentFlame,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Favorite Style",
                        value = allTimeData.favoritePractice,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

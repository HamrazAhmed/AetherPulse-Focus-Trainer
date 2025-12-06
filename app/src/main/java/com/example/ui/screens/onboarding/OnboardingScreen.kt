package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.core.model.UserGoal
import com.example.core.repository.AuthRepository
import com.example.ui.components.FocusPrimaryButton
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    authRepository: AuthRepository,
    onOnboardingComplete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentStep by remember { mutableIntStateOf(0) }

    var selectedGoal by remember { mutableStateOf(UserGoal.IMPROVE_FOCUS) }
    var selectedDurationMinutes by remember { mutableIntStateOf(5) }
    var selectedPractice by remember { mutableStateOf("BOTH") } // FOCUS, BREATHING, BOTH

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header with Progress bar
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step ${currentStep + 1} of 3",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Personalize",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (currentStep + 1) / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // Step Content
            AnimatedContent(targetState = currentStep, label = "OnboardingStep") { step ->
                when (step) {
                    0 -> GoalStep(
                        selectedGoal = selectedGoal,
                        onGoalSelected = { selectedGoal = it }
                    )
                    1 -> DurationStep(
                        selectedMinutes = selectedDurationMinutes,
                        onMinutesSelected = { selectedDurationMinutes = it }
                    )
                    else -> PracticeTypeStep(
                        selectedPractice = selectedPractice,
                        onPracticeSelected = { selectedPractice = it }
                    )
                }
            }

            // Bottom Continue Button
            Column {
                FocusPrimaryButton(
                    text = if (currentStep < 2) "Continue" else "Get Started",
                    onClick = {
                        if (currentStep < 2) {
                            currentStep++
                        } else {
                            scope.launch {
                                val user = authRepository.getActiveUser()
                                if (user != null) {
                                    val prefs = authRepository.getUserPreferences(user.id)
                                    authRepository.updatePreferences(
                                        prefs.copy(
                                            goal = selectedGoal.name,
                                            preferredSessionLengthMinutes = selectedDurationMinutes,
                                            preferredPractice = selectedPractice,
                                            onboardingCompleted = true
                                        )
                                    )
                                }
                                onOnboardingComplete()
                            }
                        }
                    },
                    testTag = "onboarding_continue_button"
                )
            }
        }
    }
}

@Composable
private fun GoalStep(
    selectedGoal: UserGoal,
    onGoalSelected: (UserGoal) -> Unit
) {
    Column {
        Text(
            text = "What is your main goal?",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "We will tailor your daily session recommendations.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        UserGoal.entries.forEach { goal ->
            val isSelected = goal == selectedGoal
            SelectableCard(
                title = goal.title,
                subtitle = goal.description,
                isSelected = isSelected,
                onClick = { onGoalSelected(goal) },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun DurationStep(
    selectedMinutes: Int,
    onMinutesSelected: (Int) -> Unit
) {
    val options = listOf(
        Pair(2, "2 minutes · Quick reset on busy days"),
        Pair(5, "5 minutes · Recommended standard session"),
        Pair(10, "10 minutes · Deeper concentration training"),
        Pair(15, "15 minutes · Extended mindfulness block")
    )

    Column {
        Text(
            text = "Preferred session length?",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Short sessions practiced regularly produce the best results.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        options.forEach { (mins, desc) ->
            val isSelected = mins == selectedMinutes
            SelectableCard(
                title = "$mins Minutes",
                subtitle = desc,
                isSelected = isSelected,
                onClick = { onMinutesSelected(mins) },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun PracticeTypeStep(
    selectedPractice: String,
    onPracticeSelected: (String) -> Unit
) {
    val options = listOf(
        Triple("BOTH", "Both Focus & Breathing", "Recommended for a complete mental toolkit"),
        Triple("FOCUS", "Visual Focus Exercises", "Concentration tracking, focal points, challenges"),
        Triple("BREATHING", "Guided Rhythm Breathing", "Calm, box, and balanced cadence resets")
    )

    Column {
        Text(
            text = "Preferred practice style?",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "You can always access both exercises anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        options.forEach { (key, title, desc) ->
            val isSelected = key == selectedPractice
            SelectableCard(
                title = title,
                subtitle = desc,
                isSelected = isSelected,
                onClick = { onPracticeSelected(key) },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun SelectableCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .border(width = if (isSelected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary)
                    )
                }
            }
        }
    }
}

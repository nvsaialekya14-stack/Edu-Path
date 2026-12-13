package com.example.ui.modules

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiModuleType
import com.example.data.model.AiTaskState
import com.example.data.model.PerformancePredictionResult
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.BulletListBlock
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.PrimaryAiActionButton
import com.example.ui.components.SaveReportButton
import com.example.ui.components.ScoreBadgePill
import com.example.ui.components.ScoreGaugeRing
import com.example.ui.components.SectionCard
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Navy700
import com.example.ui.theme.Rose600
import com.example.ui.theme.Teal600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformancePredictionScreen(
    profile: StudentProfile?,
    state: AiTaskState<PerformancePredictionResult>,
    onBack: () -> Unit,
    onPredict: (
        currentGpa: Double,
        studyHoursPerWeek: Int,
        attendancePercent: Int,
        assignmentRate: Int,
        courseDifficulty: String,
        extracurricularHours: Int,
        targetGpa: Double
    ) -> Unit,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var currentGpa by rememberSaveable { mutableFloatStateOf((profile?.gpa ?: 3.78).toFloat()) }
    var targetGpa by rememberSaveable { mutableFloatStateOf(3.85f) }
    var studyHours by rememberSaveable { mutableFloatStateOf(18f) }
    var attendance by rememberSaveable { mutableFloatStateOf((profile?.attendancePercent ?: 94).toFloat()) }
    var assignmentRate by rememberSaveable { mutableFloatStateOf(92f) }
    var extracurricularHours by rememberSaveable { mutableFloatStateOf(8f) }
    var difficulty by rememberSaveable { mutableStateOf("Challenging (16-18 credits)") }

    val difficultyOptions = listOf(
        "Light (12 credits)",
        "Balanced (15 credits)",
        "Challenging (16-18 credits)",
        "Heavy Honors (19+ credits)"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1200.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ModuleHeaderBanner(
                    title = "Student Performance Prediction",
                    subtitle = "Forecast end-of-semester GPA, target probability, and proactive risk controls using structured Gemini analytics.",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    badgeLabel = "Gemini Predictive Analytics"
                )
            }

            item {
                SectionCard(
                    title = "Academic Signals & Study Cadence",
                    subtitle = "Adjust your current semester indicators to simulate projected performance"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricSliderField(
                            label = "Current Cumulative GPA",
                            valueText = String.format("%.2f / 4.00", currentGpa),
                            value = currentGpa,
                            range = 1.5f..4.0f,
                            onValueChange = { currentGpa = it }
                        )
                        MetricSliderField(
                            label = "Target Semester GPA",
                            valueText = String.format("%.2f / 4.00", targetGpa),
                            value = targetGpa,
                            range = 2.0f..4.0f,
                            onValueChange = { targetGpa = it }
                        )
                        MetricSliderField(
                            label = "Focused Study Hours / Week",
                            valueText = "${studyHours.toInt()} hrs",
                            value = studyHours,
                            range = 2f..45f,
                            onValueChange = { studyHours = it }
                        )
                        MetricSliderField(
                            label = "Class Attendance Rate",
                            valueText = "${attendance.toInt()}%",
                            value = attendance,
                            range = 40f..100f,
                            onValueChange = { attendance = it }
                        )
                        MetricSliderField(
                            label = "On-Time Assignment Completion",
                            valueText = "${assignmentRate.toInt()}%",
                            value = assignmentRate,
                            range = 40f..100f,
                            onValueChange = { assignmentRate = it }
                        )
                        MetricSliderField(
                            label = "Extracurricular / Work Load",
                            valueText = "${extracurricularHours.toInt()} hrs/wk",
                            value = extracurricularHours,
                            range = 0f..30f,
                            onValueChange = { extracurricularHours = it }
                        )

                        ChoiceChipGroup(
                            label = "Semester Course Load Difficulty",
                            options = difficultyOptions,
                            selected = difficulty,
                            onSelected = { difficulty = it }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        PrimaryAiActionButton(
                            text = "Run AI Performance Forecast",
                            loading = state is AiTaskState.Loading,
                            testTag = "performance_predict_button",
                            onClick = {
                                onPredict(
                                    currentGpa.toDouble(),
                                    studyHours.toInt(),
                                    attendance.toInt(),
                                    assignmentRate.toInt(),
                                    difficulty,
                                    extracurricularHours.toInt(),
                                    targetGpa.toDouble()
                                )
                            }
                        )
                    }
                }
            }

            when (state) {
                is AiTaskState.Idle, is AiTaskState.Streaming -> Unit
                is AiTaskState.Loading -> {
                    item {
                        SectionCard(
                            title = "Modeling Semester Trajectory...",
                            subtitle = "Analyzing study hours, workload balance & attendance patterns"
                        ) {
                            Text(
                                text = "Generating structured GPA forecast and risk mitigation actions...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is AiTaskState.Error -> {
                    item {
                        AiErrorBanner(
                            message = state.message,
                            onRetry = {
                                onPredict(
                                    currentGpa.toDouble(),
                                    studyHours.toInt(),
                                    attendance.toInt(),
                                    assignmentRate.toInt(),
                                    difficulty,
                                    extracurricularHours.toInt(),
                                    targetGpa.toDouble()
                                )
                            }
                        )
                    }
                }

                is AiTaskState.Success -> {
                    val result = state.data
                    val riskColor = when {
                        result.riskLevel.contains("Low", ignoreCase = true) -> Emerald600
                        result.riskLevel.contains("Moderate", ignoreCase = true) -> Amber600
                        else -> Rose600
                    }

                    item {
                        SectionCard(
                            title = "Performance Forecast Results",
                            subtitle = "Risk Classification: ${result.riskLevel}",
                            trailing = {
                                SaveReportButton(
                                    testTag = "save_performance_report_button",
                                    onClick = {
                                        val body = buildString {
                                            appendLine("Predicted GPA: ${String.format("%.2f", result.predictedGpa)}")
                                            appendLine("Target Success Probability: ${result.successProbability}%")
                                            appendLine("Risk Level: ${result.riskLevel}")
                                            appendLine()
                                            appendLine(result.summary)
                                            appendLine()
                                            appendLine("Strengths:")
                                            result.strengths.forEach { appendLine("- $it") }
                                            appendLine()
                                            appendLine("Risk Factors:")
                                            result.riskFactors.forEach { appendLine("- $it") }
                                            appendLine()
                                            appendLine("Action Plan:")
                                            result.actionPlan.forEach { appendLine("- $it") }
                                        }
                                        onSaveReport(
                                            AiModuleType.PERFORMANCE,
                                            "Forecast: ${String.format("%.2f", result.predictedGpa)} GPA (${result.riskLevel})",
                                            result.summary,
                                            body,
                                            result.successProbability
                                        )
                                    }
                                )
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ScoreGaugeRing(
                                        score = result.successProbability,
                                        label = "Target Odds %",
                                        accentColor = Teal600
                                    )
                                    ScoreBadgePill(
                                        label = "Projected GPA",
                                        value = String.format("%.2f", result.predictedGpa),
                                        accentColor = Navy700
                                    )
                                    ScoreBadgePill(
                                        label = "Standing",
                                        value = result.riskLevel.replace(" Risk", ""),
                                        accentColor = riskColor
                                    )
                                }

                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                HorizontalDivider()
                                BulletListBlock("Key Strengths", result.strengths, Emerald600)
                                BulletListBlock("Risk Factors to Watch", result.riskFactors, Amber600)
                                BulletListBlock("Weekly Action Plan", result.actionPlan, Teal600)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun MetricSliderField(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Teal600
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Teal600,
                activeTrackColor = Teal600
            )
        )
    }
}

package com.example.ui.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiModuleType
import com.example.data.model.AiTaskState
import com.example.data.model.LearningPathResult
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.BulletListBlock
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.PrimaryAiActionButton
import com.example.ui.components.SaveReportButton
import com.example.ui.components.ScoreBadgePill
import com.example.ui.components.SectionCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal600
import com.example.ui.theme.Teal700

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearningPathScreen(
    profile: StudentProfile?,
    state: AiTaskState<LearningPathResult>,
    onBack: () -> Unit,
    onGenerate: (
        targetSkillOrRole: String,
        currentLevel: String,
        weeklyHours: Int,
        durationWeeks: Int,
        learningStyle: String
    ) -> Unit,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var targetTopic by rememberSaveable {
        mutableStateOf(profile?.careerGoal?.ifBlank { "Full-Stack AI & Cloud Engineering" } ?: "Full-Stack AI & Cloud Engineering")
    }
    var currentLevel by rememberSaveable { mutableStateOf("Intermediate") }
    var weeklyHours by rememberSaveable { mutableFloatStateOf(10f) }
    var durationChoice by rememberSaveable { mutableStateOf("8 Weeks") }
    var learningStyle by rememberSaveable { mutableStateOf("Project-First Hands-On") }

    val levels = listOf("Beginner", "Intermediate", "Advanced")
    val durations = listOf("4 Weeks", "8 Weeks", "12 Weeks", "16 Weeks")
    val styles = listOf("Project-First Hands-On", "Structured Courses", "Research & Papers", "Balanced Mix")

    fun parseWeeks(label: String): Int = label.substringBefore(" ").toIntOrNull() ?: 8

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
                    title = "Personalized Learning Path",
                    subtitle = "Generate a phased week-by-week skill mastery roadmap complete with portfolio capstones and curated study resources.",
                    icon = Icons.Filled.Route,
                    badgeLabel = "Gemini Curriculum Architect"
                )
            }

            item {
                SectionCard(
                    title = "Roadmap Configuration",
                    subtitle = "Tailor your learning intensity and timeline"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = targetTopic,
                            onValueChange = { targetTopic = it },
                            label = { Text("Target Skill, Technology, or Career Track") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("learning_topic_input")
                        )

                        ChoiceChipGroup(
                            label = "Current Proficiency",
                            options = levels,
                            selected = currentLevel,
                            onSelected = { currentLevel = it }
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Weekly Study Commitment",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "${weeklyHours.toInt()} hrs / week",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Teal600
                                )
                            }
                            Slider(
                                value = weeklyHours,
                                onValueChange = { weeklyHours = it },
                                valueRange = 3f..30f,
                                colors = SliderDefaults.colors(thumbColor = Teal600, activeTrackColor = Teal600)
                            )
                        }

                        ChoiceChipGroup(
                            label = "Target Timeline",
                            options = durations,
                            selected = durationChoice,
                            onSelected = { durationChoice = it }
                        )

                        ChoiceChipGroup(
                            label = "Preferred Learning Style",
                            options = styles,
                            selected = learningStyle,
                            onSelected = { learningStyle = it }
                        )

                        PrimaryAiActionButton(
                            text = "Generate Learning Roadmap",
                            loading = state is AiTaskState.Loading,
                            enabled = targetTopic.isNotBlank(),
                            testTag = "learning_generate_button",
                            onClick = {
                                onGenerate(
                                    targetTopic,
                                    currentLevel,
                                    weeklyHours.toInt(),
                                    parseWeeks(durationChoice),
                                    learningStyle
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
                            title = "Designing Your 4-Phase Curriculum...",
                            subtitle = "Sequencing concepts, capstone builds, and study resources"
                        ) {
                            Text(
                                text = "Building a customized $durationChoice syllabus for $targetTopic...",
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
                                onGenerate(
                                    targetTopic,
                                    currentLevel,
                                    weeklyHours.toInt(),
                                    parseWeeks(durationChoice),
                                    learningStyle
                                )
                            }
                        )
                    }
                }

                is AiTaskState.Success -> {
                    val roadmap = state.data
                    item {
                        SectionCard(
                            title = roadmap.pathTitle,
                            subtitle = "$durationChoice • ${weeklyHours.toInt()} hrs/wk • $currentLevel",
                            trailing = {
                                SaveReportButton(
                                    testTag = "save_learning_path_button",
                                    onClick = {
                                        val body = buildString {
                                            appendLine(roadmap.pathTitle)
                                            appendLine(roadmap.overview)
                                            appendLine()
                                            roadmap.phases.forEachIndexed { idx, p ->
                                                appendLine("Phase ${idx + 1} (${p.weekRange}): ${p.phaseTitle}")
                                                appendLine(p.focusSummary)
                                                appendLine("Topics: ${p.topics.joinToString(", ")}")
                                                appendLine("Capstone: ${p.capstoneProject}")
                                                appendLine("Resources: ${p.resources.joinToString("; ")}")
                                                appendLine()
                                            }
                                        }
                                        onSaveReport(
                                            AiModuleType.LEARNING_PATH,
                                            roadmap.pathTitle,
                                            roadmap.overview,
                                            body,
                                            roadmap.readinessBoost
                                        )
                                    }
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = roadmap.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                ScoreBadgePill(
                                    label = "Readiness",
                                    value = "${roadmap.readinessBoost}%",
                                    accentColor = Teal600
                                )
                            }
                        }
                    }

                    itemsIndexed(roadmap.phases) { index, phase ->
                        SectionCard(
                            title = phase.phaseTitle,
                            subtitle = phase.weekRange,
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Navy900),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = PureWhite
                                    )
                                }
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = phase.focusSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    phase.topics.forEach { topic ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Teal600.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, Teal600.copy(alpha = 0.3f))
                                        ) {
                                            Text(
                                                text = topic,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Teal700,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Navy900.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, Navy700.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Build,
                                            contentDescription = null,
                                            tint = Navy700,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Capstone Deliverable",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Navy700
                                            )
                                            Text(
                                                text = phase.capstoneProject,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                if (phase.resources.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = Teal600,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Curated Resources",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Teal700
                                        )
                                    }
                                    BulletListBlock("", phase.resources, Teal600)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

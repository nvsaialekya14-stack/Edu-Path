package com.example.ui.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiModuleType
import com.example.data.model.AiTaskState
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.BulletListBlock
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.PrimaryAiActionButton
import com.example.ui.components.SaveReportButton
import com.example.ui.components.ScoreGaugeRing
import com.example.ui.components.SectionCard
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Navy700
import com.example.ui.theme.Rose600
import com.example.ui.theme.Teal600

private const val SAMPLE_RESUME = """EDUCATION
Pacific Institute of Technology — B.S. Computer Science (Expected May 2027), GPA: 3.78/4.0
Relevant Coursework: Data Structures, Algorithms, Machine Learning, Operating Systems, Databases

EXPERIENCE
Software Engineering Intern, CloudPulse Labs (Summer 2026)
- Built REST endpoints in Kotlin and Python for student analytics dashboard.
- Worked on database queries and reduced page loading time.
- Collaborated with designers to build mobile UI screens.

PROJECTS
Campus Event Finder (Android / Kotlin / Firebase)
- Created an Android app for students to discover club events and RSVP.
- Used Jetpack Compose and Cloud Firestore for real-time updates.

SKILLS
Kotlin, Python, Java, SQL, Git, Jetpack Compose, TensorFlow, Firebase"""

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResumeAnalyzerScreen(
    profile: StudentProfile?,
    state: AiTaskState<ResumeAnalysisResult>,
    onBack: () -> Unit,
    onAnalyze: (targetRole: String, experienceLevel: String, resumeText: String) -> Unit,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var targetRole by rememberSaveable {
        mutableStateOf(profile?.careerGoal?.ifBlank { "Software Engineering Intern" } ?: "Software Engineering Intern")
    }
    var experienceLevel by rememberSaveable { mutableStateOf("Internship") }
    var resumeText by rememberSaveable { mutableStateOf(SAMPLE_RESUME) }

    val levels = listOf("Internship", "New Grad (0-1 yr)", "Research Assistant", "Co-op")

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
                    title = "AI Resume Analyzer",
                    subtitle = "Benchmark ATS keyword coverage, quantified impact, and recruiter clarity with instant XYZ-formula bullet rewrites.",
                    icon = Icons.Filled.Description,
                    badgeLabel = "Gemini ATS & Recruiter Audit"
                )
            }

            item {
                SectionCard(
                    title = "Resume Input & Target Role",
                    subtitle = "Paste your resume text below or load the built-in college sample",
                    trailing = {
                        OutlinedButton(
                            onClick = { resumeText = SAMPLE_RESUME },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Load Sample", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = targetRole,
                            onValueChange = { targetRole = it },
                            label = { Text("Target Role / Job Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resume_role_input")
                        )

                        ChoiceChipGroup(
                            label = "Candidate Level",
                            options = levels,
                            selected = experienceLevel,
                            onSelected = { experienceLevel = it }
                        )

                        OutlinedTextField(
                            value = resumeText,
                            onValueChange = { resumeText = it },
                            label = { Text("Paste Resume Content") },
                            minLines = 7,
                            maxLines = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resume_content_input")
                        )

                        PrimaryAiActionButton(
                            text = "Analyze Resume with Gemini AI",
                            loading = state is AiTaskState.Loading,
                            enabled = targetRole.isNotBlank() && resumeText.trim().length >= 30,
                            testTag = "resume_analyze_button",
                            onClick = { onAnalyze(targetRole, experienceLevel, resumeText) }
                        )
                    }
                }
            }

            when (state) {
                is AiTaskState.Idle, is AiTaskState.Streaming -> Unit
                is AiTaskState.Loading -> {
                    item {
                        SectionCard(
                            title = "Auditing ATS & Recruiter Signals...",
                            subtitle = "Checking action verbs, metrics, and role keywords"
                        ) {
                            Text(
                                text = "Scoring ATS compatibility, impact, and crafting stronger resume bullets...",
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
                            onRetry = { onAnalyze(targetRole, experienceLevel, resumeText) }
                        )
                    }
                }

                is AiTaskState.Success -> {
                    val result = state.data
                    item {
                        SectionCard(
                            title = "Resume Intelligence Scorecard",
                            subtitle = "Target: $targetRole ($experienceLevel)",
                            trailing = {
                                SaveReportButton(
                                    testTag = "save_resume_report_button",
                                    onClick = {
                                        val content = buildString {
                                            appendLine("ATS Score: ${result.atsScore}/100 | Impact: ${result.impactScore}/100 | Clarity: ${result.clarityScore}/100")
                                            appendLine()
                                            appendLine(result.overallVerdict)
                                            appendLine()
                                            appendLine("Missing Keywords: ${result.missingKeywords.joinToString(", ")}")
                                            appendLine()
                                            appendLine("Strengths:")
                                            result.strengths.forEach { appendLine("- $it") }
                                            appendLine()
                                            appendLine("Suggested Bullet Rewrites:")
                                            result.bulletRewrites.forEach { appendLine("- $it") }
                                            appendLine()
                                            appendLine("Priority Fixes:")
                                            result.priorityFixes.forEach { appendLine("- $it") }
                                        }
                                        onSaveReport(
                                            AiModuleType.RESUME,
                                            "Resume Audit: $targetRole",
                                            result.overallVerdict,
                                            content,
                                            result.atsScore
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
                                        score = result.atsScore,
                                        label = "ATS Match",
                                        accentColor = Teal600
                                    )
                                    ScoreGaugeRing(
                                        score = result.impactScore,
                                        label = "Impact",
                                        accentColor = Navy700
                                    )
                                    ScoreGaugeRing(
                                        score = result.clarityScore,
                                        label = "Clarity",
                                        accentColor = Emerald600
                                    )
                                }

                                Text(
                                    text = result.overallVerdict,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (result.missingKeywords.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "High-Value Missing Keywords",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            result.missingKeywords.forEach { keyword ->
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Amber600.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, Amber600.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "+ $keyword",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Amber600,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()
                                BulletListBlock("Standout Strengths", result.strengths, Emerald600)
                                BulletListBlock("XYZ-Formula Bullet Rewrites", result.bulletRewrites, Teal600)
                                BulletListBlock("Priority Action Fixes", result.priorityFixes, Rose600)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

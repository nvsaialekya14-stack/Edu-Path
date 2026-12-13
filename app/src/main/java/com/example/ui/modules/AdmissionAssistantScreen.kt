package com.example.ui.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.PrimaryAiActionButton
import com.example.ui.components.SaveReportButton
import com.example.ui.components.SectionCard

@Composable
fun AdmissionAssistantScreen(
    profile: StudentProfile?,
    state: AiTaskState<String>,
    onBack: () -> Unit,
    onAnalyze: (
        targetDegree: String,
        preferredRegion: String,
        gpa: String,
        testScores: String,
        budget: String,
        researchAndInterests: String
    ) -> Unit,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var targetDegree by rememberSaveable { mutableStateOf("M.S. in Artificial Intelligence & Machine Learning") }
    var preferredRegion by rememberSaveable { mutableStateOf("United States") }
    var gpaText by rememberSaveable { mutableStateOf(String.format("%.2f", profile?.gpa ?: 3.78)) }
    var testScores by rememberSaveable { mutableStateOf("GRE 324 (Q166 / V158), TOEFL 110") }
    var budget by rememberSaveable { mutableStateOf("$35K - $55K / year") }
    var researchNotes by rememberSaveable {
        mutableStateOf("1 IEEE workshop paper on Vision Transformers, 1 summer SWE internship, TA for Algorithms.")
    }

    val regions = listOf("United States", "Canada", "United Kingdom", "Germany / EU", "Australia", "Global")
    val budgets = listOf("Scholarship / Funded", "Under $30K / yr", "$35K - $55K / year", "Flexible")

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWideForm = maxWidth >= 540.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1200.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ModuleHeaderBanner(
                    title = "AI Admission Assistant",
                    subtitle = "Get tailored Reach, Match & Safety university shortlists, SOP positioning, and scholarship strategy powered by Gemini AI.",
                    icon = Icons.Filled.School,
                    badgeLabel = "Live Gemini Admissions Advisor"
                )
            }

            item {
                SectionCard(
                    title = "Applicant Profile & Preferences",
                    subtitle = "Enter your academic profile to generate a real admissions roadmap"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = targetDegree,
                            onValueChange = { targetDegree = it },
                            label = { Text("Target Degree & Program") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admission_degree_input")
                        )

                        ChoiceChipGroup(
                            label = "Preferred Study Region",
                            options = regions,
                            selected = preferredRegion,
                            onSelected = { preferredRegion = it }
                        )

                        if (isWideForm) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = gpaText,
                                    onValueChange = { gpaText = it },
                                    label = { Text("GPA (4.0 scale)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.38f)
                                )
                                OutlinedTextField(
                                    value = testScores,
                                    onValueChange = { testScores = it },
                                    label = { Text("Test Scores (GRE/IELTS/SAT)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.62f)
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = gpaText,
                                onValueChange = { gpaText = it },
                                label = { Text("GPA (4.0 scale)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = testScores,
                                onValueChange = { testScores = it },
                                label = { Text("Test Scores (GRE/IELTS/SAT)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ChoiceChipGroup(
                            label = "Annual Tuition Budget",
                            options = budgets,
                            selected = budget,
                            onSelected = { budget = it }
                        )

                        OutlinedTextField(
                            value = researchNotes,
                            onValueChange = { researchNotes = it },
                            label = { Text("Research, Internships & Extracurriculars") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        PrimaryAiActionButton(
                            text = "Generate Admissions Strategy",
                            loading = state is AiTaskState.Loading || state is AiTaskState.Streaming,
                            enabled = targetDegree.isNotBlank() && gpaText.isNotBlank(),
                            testTag = "admission_submit_button",
                            onClick = {
                                onAnalyze(
                                    targetDegree,
                                    preferredRegion,
                                    gpaText,
                                    testScores,
                                    budget,
                                    researchNotes
                                )
                            }
                        )
                    }
                }
            }

            when (state) {
                is AiTaskState.Idle -> Unit
                is AiTaskState.Loading -> {
                    item {
                        SectionCard(
                            title = "Evaluating University Fit...",
                            subtitle = "Benchmarking your GPA, test scores, and research impact"
                        ) {
                            Text(
                                text = "Streaming personalized university recommendations and SOP strategy...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is AiTaskState.Streaming -> {
                    item {
                        SectionCard(
                            title = "Admissions Strategy (Live)",
                            subtitle = "Streaming real-time response from Gemini AI"
                        ) {
                            Text(
                                text = state.partialText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is AiTaskState.Success -> {
                    item {
                        SectionCard(
                            title = "Your Admissions Roadmap",
                            subtitle = "$targetDegree • $preferredRegion",
                            trailing = {
                                SaveReportButton(
                                    testTag = "save_admission_report_button",
                                    onClick = {
                                        onSaveReport(
                                            AiModuleType.ADMISSION,
                                            "Admissions: $targetDegree",
                                            "$preferredRegion • GPA $gpaText • $budget",
                                            state.data,
                                            88
                                        )
                                    }
                                )
                            }
                        ) {
                            Text(
                                text = state.data,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is AiTaskState.Error -> {
                    item {
                        AiErrorBanner(
                            message = state.message,
                            onRetry = {
                                onAnalyze(
                                    targetDegree,
                                    preferredRegion,
                                    gpaText,
                                    testScores,
                                    budget,
                                    researchNotes
                                )
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

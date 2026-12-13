package com.example.ui.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiModuleType
import com.example.data.model.AiReport
import com.example.data.model.AiTaskState
import com.example.data.model.CareerInputValidator
import com.example.data.model.CareerRecommendationInput
import com.example.data.model.CareerRecommendationSuite
import com.example.data.model.CareerValidationResult
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.PrimaryAiActionButton
import com.example.ui.components.SectionCard
import com.example.ui.theme.Teal600

@Composable
fun CareerEngineScreen(
    profile: StudentProfile?,
    state: AiTaskState<CareerRecommendationSuite>,
    savedReports: List<AiReport> = emptyList(),
    isCloudSynced: Boolean = false,
    onRequestGoogleSignIn: (() -> Unit)? = null,
    onBack: () -> Unit,
    onRecommend: (CareerRecommendationInput) -> Unit,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var qualification by rememberSaveable {
        mutableStateOf(
            profile?.major?.let { "B.S. in $it" } ?: "B.S. in Computer Science — AI & Systems Specialization"
        )
    }
    var technicalSkills by rememberSaveable {
        mutableStateOf(
            profile?.skills?.joinToString(", ") ?: "Kotlin, Python, SQL, Machine Learning, Data Structures, Git, REST APIs"
        )
    }
    var softSkills by rememberSaveable {
        mutableStateOf("Technical Communication, Cross-Functional Teamwork, Analytical Problem Solving, Leadership")
    }
    var interests by rememberSaveable {
        mutableStateOf("Applied AI products, distributed backends, developer tools, health tech")
    }
    var experienceLevel by rememberSaveable { mutableStateOf("Internship / Entry-Level") }
    var preferredEnvironment by rememberSaveable { mutableStateOf("Fast-Paced Product Team") }
    var careerGoals by rememberSaveable {
        mutableStateOf(
            profile?.careerGoal?.ifBlank {
                "Land a high-impact Machine Learning or Software Engineering role within 12 months"
            } ?: "Land a high-impact Machine Learning or Software Engineering role within 12 months"
        )
    }

    var validation by remember { mutableStateOf(CareerValidationResult()) }
    var hasAttemptedSubmit by rememberSaveable { mutableStateOf(false) }
    var viewingSavedReport by remember { mutableStateOf<AiReport?>(null) }

    val experienceLevels = listOf(
        "First Internship",
        "Internship / Entry-Level",
        "New Grad (0-1 yr)",
        "Graduate Researcher",
        "1-2 Years Experience"
    )
    val environments = listOf(
        "Fast-Paced Product Team",
        "Research & Innovation Lab",
        "Enterprise Scale",
        "Startup / Early Stage",
        "Remote / Hybrid"
    )

    fun buildCurrentInput(): CareerRecommendationInput = CareerRecommendationInput(
        qualificationAndSpecialization = qualification,
        technicalSkills = technicalSkills,
        softSkills = softSkills,
        careerInterests = interests,
        experienceLevel = experienceLevel,
        preferredEnvironment = preferredEnvironment,
        careerGoals = careerGoals
    )

    fun submitRecommendations() {
        hasAttemptedSubmit = true
        val input = buildCurrentInput()
        val result = CareerInputValidator.validate(input)
        validation = result
        if (result.isValid) {
            onRecommend(input)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useTwoColumnForm = maxWidth >= 640.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("career_scroll_list"),
            contentPadding = PaddingValues(horizontal = if (useTwoColumnForm) 24.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ModuleHeaderBanner(
                    title = "Career Recommendation Engine",
                    subtitle = "Gemini AI evaluates your qualification, technical & soft skills, interests, work style, and goals to rank your top 5 careers with transparent scores, courses, projects, and a 3-month roadmap.",
                    icon = Icons.Filled.WorkOutline,
                    badgeLabel = "Live Gemini AI • Top 5 Careers"
                )
            }

            item {
                SectionCard(
                    title = "Student Career Assessment Profile",
                    subtitle = "Fill in all 7 profile inputs below, then click Generate Recommendations"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (hasAttemptedSubmit && !validation.isValid) {
                            val errColor = MaterialTheme.colorScheme.error
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = errColor.copy(alpha = 0.09f),
                                border = BorderStroke(1.dp, errColor.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("career_validation_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = errColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = validation.summaryMessage ?: "Please fix the highlighted fields before generating recommendations.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = errColor
                                    )
                                }
                            }
                        }

                        // 1. Academic Qualification & Specialization
                        OutlinedTextField(
                            value = qualification,
                            onValueChange = {
                                qualification = it
                                if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                            },
                            label = { Text("Academic Qualification & Specialization") },
                            placeholder = { Text("e.g., B.Tech Computer Science — AI & Data Science") },
                            isError = validation.qualificationError != null,
                            supportingText = validation.qualificationError?.let { err -> { Text(err) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_qualification_input")
                        )

                        // 2 & 3. Technical Skills and Soft Skills (2-column on wide desktop, stacked on mobile)
                        if (useTwoColumnForm) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                OutlinedTextField(
                                    value = technicalSkills,
                                    onValueChange = {
                                        technicalSkills = it
                                        if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                                    },
                                    label = { Text("Technical Skills") },
                                    placeholder = { Text("e.g., Python, Kotlin, SQL, TensorFlow, Cloud") },
                                    isError = validation.technicalSkillsError != null,
                                    supportingText = validation.technicalSkillsError?.let { err -> { Text(err) } },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("career_technical_skills_input")
                                )
                                OutlinedTextField(
                                    value = softSkills,
                                    onValueChange = {
                                        softSkills = it
                                        if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                                    },
                                    label = { Text("Soft Skills") },
                                    placeholder = { Text("e.g., Communication, Teamwork, Leadership") },
                                    isError = validation.softSkillsError != null,
                                    supportingText = validation.softSkillsError?.let { err -> { Text(err) } },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("career_soft_skills_input")
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = technicalSkills,
                                onValueChange = {
                                    technicalSkills = it
                                    if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                                },
                                label = { Text("Technical Skills") },
                                placeholder = { Text("e.g., Python, Kotlin, SQL, TensorFlow, Cloud") },
                                isError = validation.technicalSkillsError != null,
                                supportingText = validation.technicalSkillsError?.let { err -> { Text(err) } },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("career_technical_skills_input")
                            )
                            OutlinedTextField(
                                value = softSkills,
                                onValueChange = {
                                    softSkills = it
                                    if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                                },
                                label = { Text("Soft Skills") },
                                placeholder = { Text("e.g., Communication, Teamwork, Leadership") },
                                isError = validation.softSkillsError != null,
                                supportingText = validation.softSkillsError?.let { err -> { Text(err) } },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("career_soft_skills_input")
                            )
                        }

                        // 4. Career Interests
                        OutlinedTextField(
                            value = interests,
                            onValueChange = {
                                interests = it
                                if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                            },
                            label = { Text("Career Interests & Target Domains") },
                            placeholder = { Text("e.g., Generative AI, FinTech, Cloud Infrastructure, Robotics") },
                            isError = validation.interestsError != null,
                            supportingText = validation.interestsError?.let { err -> { Text(err) } },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_interests_input")
                        )

                        // 5. Experience Level
                        ChoiceChipGroup(
                            label = "Experience Level",
                            options = experienceLevels,
                            selected = experienceLevel,
                            onSelected = { experienceLevel = it }
                        )

                        // 6. Preferred Working Environment
                        ChoiceChipGroup(
                            label = "Preferred Working Environment",
                            options = environments,
                            selected = preferredEnvironment,
                            onSelected = { preferredEnvironment = it }
                        )

                        // 7. Career Goals
                        OutlinedTextField(
                            value = careerGoals,
                            onValueChange = {
                                careerGoals = it
                                if (hasAttemptedSubmit) validation = CareerInputValidator.validate(buildCurrentInput())
                            },
                            label = { Text("Career Goals") },
                            placeholder = { Text("e.g., Become an ML Engineer at a product-led company within 2 years") },
                            isError = validation.goalsError != null,
                            supportingText = validation.goalsError?.let { err -> { Text(err) } },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_goals_input")
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        PrimaryAiActionButton(
                            text = "Generate Recommendations",
                            loading = state is AiTaskState.Loading,
                            enabled = state !is AiTaskState.Loading,
                            testTag = "career_submit_button",
                            onClick = { submitRecommendations() }
                        )
                    }
                }
            }

            when (state) {
                is AiTaskState.Idle, is AiTaskState.Streaming -> Unit

                is AiTaskState.Loading -> {
                    item {
                        SectionCard(
                            title = "Analyzing Your Profile with Gemini AI...",
                            subtitle = "Evaluating suitability across 4 weighted criteria and building 3-month roadmaps"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("career_loading_card"),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Teal600,
                                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    strokeCap = StrokeCap.Round
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = Teal600
                                    )
                                    Text(
                                        text = "Ranking top 5 career matches, identifying missing skills, selecting courses & portfolio projects, and generating personalized 3-month learning roadmaps...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                is AiTaskState.Error -> {
                    item {
                        AiErrorBanner(
                            message = state.message,
                            onRetry = { submitRecommendations() }
                        )
                    }
                }

                is AiTaskState.Success -> {
                    item {
                        CareerSuiteSummaryCard(
                            suite = state.data,
                            isCloudSynced = isCloudSynced,
                            onRequestGoogleSignIn = onRequestGoogleSignIn
                        )
                    }

                    itemsIndexed(state.data.recommendations) { index, track ->
                        CareerRecommendationCard(
                            rankIndex = index,
                            track = track,
                            onSaveReport = onSaveReport
                        )
                    }
                }
            }

            if (savedReports.isNotEmpty()) {
                item {
                    SavedCareerHistoryCard(
                        savedReports = savedReports,
                        isCloudSynced = isCloudSynced,
                        onOpenReport = { viewingSavedReport = it }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    viewingSavedReport?.let { report ->
        AlertDialog(
            onDismissRequest = { viewingSavedReport = null },
            title = { Text(report.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = report.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingSavedReport = null }) {
                    Text("Close")
                }
            }
        )
    }
}

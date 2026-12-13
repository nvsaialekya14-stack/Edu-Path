package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EduPathDestination(
    val route: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val badge: String? = null
) {
    HOME(
        route = "home",
        title = "EduPath AI Home",
        shortTitle = "Home",
        subtitle = "Platform hub, quick actions & module explorer"
    ),
    DASHBOARD(
        route = "dashboard",
        title = "Student Dashboard",
        shortTitle = "Dashboard",
        subtitle = "Academic overview, GPA analytics & cloud insights"
    ),
    ADMISSION_ASSISTANT(
        route = "admission_assistant",
        title = "AI Admission Assistant",
        shortTitle = "Admissions",
        subtitle = "University shortlisting, SOP strategy & scholarship fit",
        badge = "AI"
    ),
    PERFORMANCE_PREDICTION(
        route = "performance_prediction",
        title = "Performance Prediction",
        shortTitle = "Performance",
        subtitle = "Forecast semester GPA, success odds & risk mitigation",
        badge = "AI"
    ),
    CAREER_ENGINE(
        route = "career_engine",
        title = "Career Recommendation",
        shortTitle = "Careers",
        subtitle = "Role matching, skill gap audit & salary trajectories",
        badge = "AI"
    ),
    STUDENT_MANAGEMENT(
        route = "student_management",
        title = "Smart Student Management",
        shortTitle = "Students",
        subtitle = "Manage cohort standings, attendance & advisor notes",
        badge = "CRUD"
    ),
    RESUME_ANALYZER(
        route = "resume_analyzer",
        title = "AI Resume Analyzer",
        shortTitle = "Resume",
        subtitle = "ATS scoring, missing keywords & impact bullet rewrites",
        badge = "AI"
    ),
    LEARNING_PATH(
        route = "learning_path",
        title = "Learning Path Generator",
        shortTitle = "Roadmap",
        subtitle = "Week-by-week personalized skill mastery & capstones",
        badge = "AI"
    ),
    INTERVIEW_PREP(
        route = "interview_prep",
        title = "AI Interview Assistant",
        shortTitle = "Interview",
        subtitle = "Live mock interviews, rubric coaching & question bank",
        badge = "AI"
    )
}

enum class StudentStatus(val label: String) {
    EXCELLING("Excelling"),
    ON_TRACK("On Track"),
    AT_RISK("At Risk");

    companion object {
        fun fromRaw(raw: String?): StudentStatus =
            entries.firstOrNull { it.name == raw } ?: ON_TRACK
    }
}

enum class AiModuleType(val label: String) {
    ADMISSION("Admission Assistant"),
    PERFORMANCE("Performance Forecast"),
    CAREER("Career Engine"),
    RESUME("Resume Analyzer"),
    LEARNING_PATH("Learning Roadmap"),
    INTERVIEW("Interview Prep");

    companion object {
        fun fromRaw(raw: String?): AiModuleType =
            entries.firstOrNull { it.name == raw } ?: ADMISSION
    }
}

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "Maya Lin",
    val email: String = "",
    val university: String = "Pacific Institute of Technology",
    val major: String = "Computer Science & AI",
    val academicYear: String = "Junior (Year 3)",
    val gpa: Double = 3.78,
    val attendancePercent: Int = 94,
    val creditsCompleted: Int = 92,
    val creditsTotal: Int = 120,
    val careerGoal: String = "Machine Learning Software Engineer",
    val skills: List<String> = listOf("Kotlin", "Python", "Data Structures", "SQL", "Machine Learning", "System Design"),
    val semesterGpas: List<Double> = listOf(3.42, 3.55, 3.68, 3.74, 3.78),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManagedStudent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val studentCode: String = "",
    val department: String = "",
    val yearLevel: String = "Junior",
    val gpa: Double = 3.5,
    val attendance: Int = 90,
    val status: String = StudentStatus.ON_TRACK.name,
    val advisorNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: StudentStatus
        get() = StudentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AiReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moduleType: String = AiModuleType.ADMISSION.name,
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val score: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedModule: AiModuleType
        get() = AiModuleType.fromRaw(moduleType)
}

// Structured Gemini AI domain outputs
data class PerformancePredictionResult(
    val predictedGpa: Double,
    val successProbability: Int,
    val riskLevel: String,
    val summary: String,
    val strengths: List<String>,
    val riskFactors: List<String>,
    val actionPlan: List<String>
)

data class CareerRecommendationInput(
    val qualificationAndSpecialization: String,
    val technicalSkills: String,
    val softSkills: String,
    val careerInterests: String,
    val experienceLevel: String,
    val preferredEnvironment: String,
    val careerGoals: String
)

data class CareerValidationResult(
    val qualificationError: String? = null,
    val technicalSkillsError: String? = null,
    val softSkillsError: String? = null,
    val interestsError: String? = null,
    val goalsError: String? = null
) {
    val isValid: Boolean
        get() = qualificationError == null &&
            technicalSkillsError == null &&
            softSkillsError == null &&
            interestsError == null &&
            goalsError == null

    val summaryMessage: String?
        get() {
            val errors = listOfNotNull(
                qualificationError,
                technicalSkillsError,
                softSkillsError,
                interestsError,
                goalsError
            )
            return if (errors.isEmpty()) null else errors.first()
        }
}

object CareerInputValidator {
    fun validate(input: CareerRecommendationInput): CareerValidationResult {
        val qualificationErr = when {
            input.qualificationAndSpecialization.trim().isBlank() ->
                "Please enter your academic qualification and specialization."
            input.qualificationAndSpecialization.trim().length < 3 ->
                "Enter at least 3 characters for your qualification and specialization."
            else -> null
        }
        val techErr = when {
            input.technicalSkills.trim().isBlank() ->
                "Please list at least one technical skill."
            input.technicalSkills.trim().length < 2 ->
                "Enter at least one clear technical skill (e.g., Python, SQL, Kotlin)."
            else -> null
        }
        val softErr = when {
            input.softSkills.trim().isBlank() ->
                "Please list at least one soft skill (e.g., Communication, Leadership)."
            input.softSkills.trim().length < 3 ->
                "Enter at least 3 characters describing your soft skills."
            else -> null
        }
        val interestsErr = when {
            input.careerInterests.trim().isBlank() ->
                "Please enter your career interests or target domains."
            input.careerInterests.trim().length < 3 ->
                "Describe your career interests with at least 3 characters."
            else -> null
        }
        val goalsErr = when {
            input.careerGoals.trim().isBlank() ->
                "Please describe your short- or long-term career goals."
            input.careerGoals.trim().length < 5 ->
                "Provide a brief career goal (at least 5 characters)."
            else -> null
        }
        return CareerValidationResult(
            qualificationError = qualificationErr,
            technicalSkillsError = techErr,
            softSkillsError = softErr,
            interestsError = interestsErr,
            goalsError = goalsErr
        )
    }
}

data class SuitabilityCriterion(
    val criterion: String,
    val score: Int,
    val reason: String
)

data class CareerRoadmapMonth(
    val monthLabel: String,
    val focusTheme: String,
    val milestones: List<String>,
    val deliverable: String
)

data class CareerTrackResult(
    val roleTitle: String,
    val matchScore: Int,
    val salaryRange: String,
    val growthOutlook: String,
    val rationale: String,
    val criteriaBreakdown: List<SuitabilityCriterion>,
    val alignedSkills: List<String>,
    val missingSkills: List<String>,
    val recommendedCourses: List<String>,
    val practicalProjects: List<String>,
    val roadmap3Month: List<CareerRoadmapMonth>
)

data class CareerRecommendationSuite(
    val executiveSummary: String,
    val scoringMethodology: String,
    val recommendations: List<CareerTrackResult>,
    val savedToFirestore: Boolean = false
)

fun formatCareerSuiteReport(
    input: CareerRecommendationInput,
    suite: CareerRecommendationSuite
): String = buildString {
    appendLine("EduPath AI — Top ${suite.recommendations.size} Career Recommendations")
    appendLine("Profile: ${input.qualificationAndSpecialization.trim()} (${input.experienceLevel})")
    appendLine("Environment: ${input.preferredEnvironment} | Goals: ${input.careerGoals.trim()}")
    appendLine()
    appendLine("Executive Summary: ${suite.executiveSummary}")
    appendLine("Scoring Criteria: ${suite.scoringMethodology}")
    appendLine()
    suite.recommendations.forEachIndexed { idx, track ->
        appendLine("#${idx + 1} ${track.roleTitle} — ${track.matchScore}% Suitability")
        appendLine("Salary: ${track.salaryRange} | Outlook: ${track.growthOutlook}")
        appendLine("Why It Matches: ${track.rationale}")
        if (track.criteriaBreakdown.isNotEmpty()) {
            appendLine(
                "Criteria: " + track.criteriaBreakdown.joinToString("; ") { "${it.criterion} ${it.score}%" }
            )
        }
        if (track.missingSkills.isNotEmpty()) {
            appendLine("Missing Skills: ${track.missingSkills.joinToString(", ")}")
        }
        if (track.recommendedCourses.isNotEmpty()) {
            appendLine("Courses & Certifications: ${track.recommendedCourses.joinToString("; ")}")
        }
        if (track.practicalProjects.isNotEmpty()) {
            appendLine("Practical Projects: ${track.practicalProjects.joinToString("; ")}")
        }
        if (track.roadmap3Month.isNotEmpty()) {
            appendLine("3-Month Roadmap:")
            track.roadmap3Month.forEach { month ->
                appendLine("  ${month.monthLabel} (${month.focusTheme}): ${month.deliverable}")
            }
        }
        appendLine()
    }
}.trim().take(11900)

fun formatSingleCareerTrackReport(track: CareerTrackResult): String = buildString {
    appendLine("${track.roleTitle} (${track.matchScore}% Suitability Match)")
    appendLine("Salary: ${track.salaryRange} | Growth Outlook: ${track.growthOutlook}")
    appendLine()
    appendLine("Why This Career Matches You:")
    appendLine(track.rationale)
    appendLine()
    if (track.criteriaBreakdown.isNotEmpty()) {
        appendLine("Suitability Score Breakdown:")
        track.criteriaBreakdown.forEach { c ->
            appendLine("- ${c.criterion}: ${c.score}/100 (${c.reason})")
        }
        appendLine()
    }
    if (track.alignedSkills.isNotEmpty()) {
        appendLine("Aligned Skills: ${track.alignedSkills.joinToString(", ")}")
    }
    if (track.missingSkills.isNotEmpty()) {
        appendLine("Missing Skills to Develop: ${track.missingSkills.joinToString(", ")}")
    }
    if (track.recommendedCourses.isNotEmpty()) {
        appendLine()
        appendLine("Recommended Courses & Certifications:")
        track.recommendedCourses.forEach { appendLine("- $it") }
    }
    if (track.practicalProjects.isNotEmpty()) {
        appendLine()
        appendLine("Practical Portfolio Projects:")
        track.practicalProjects.forEach { appendLine("- $it") }
    }
    if (track.roadmap3Month.isNotEmpty()) {
        appendLine()
        appendLine("Personalized 3-Month Learning Roadmap:")
        track.roadmap3Month.forEach { month ->
            appendLine("${month.monthLabel} — ${month.focusTheme}")
            month.milestones.forEach { m -> appendLine("  • $m") }
            appendLine("  Deliverable: ${month.deliverable}")
        }
    }
}.trim().take(11900)

data class ResumeAnalysisResult(
    val atsScore: Int,
    val impactScore: Int,
    val clarityScore: Int,
    val overallVerdict: String,
    val strengths: List<String>,
    val missingKeywords: List<String>,
    val bulletRewrites: List<String>,
    val priorityFixes: List<String>
)

data class LearningPhaseResult(
    val weekRange: String,
    val phaseTitle: String,
    val focusSummary: String,
    val topics: List<String>,
    val capstoneProject: String,
    val resources: List<String>
)

data class LearningPathResult(
    val pathTitle: String,
    val overview: String,
    val readinessBoost: Int,
    val phases: List<LearningPhaseResult>
)

data class InterviewChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

data class StudentRegistrationDraft(
    val fullName: String,
    val university: String,
    val major: String,
    val academicYear: String,
    val gpa: Double,
    val attendancePercent: Int,
    val careerGoal: String,
    val skills: List<String>
)

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val partialText: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

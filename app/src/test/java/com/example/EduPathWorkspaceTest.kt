package com.example

import com.example.data.ai.EduPathAiService
import com.example.data.model.AiModuleType
import com.example.data.model.AiTaskState
import com.example.data.model.CareerInputValidator
import com.example.data.model.CareerRecommendationInput
import com.example.data.model.CareerRecommendationSuite
import com.example.data.model.CareerRoadmapMonth
import com.example.data.model.CareerTrackResult
import com.example.data.model.DataState
import com.example.data.model.EduPathDestination
import com.example.data.model.StudentRegistrationDraft
import com.example.data.model.StudentStatus
import com.example.data.model.SuitabilityCriterion
import com.example.data.model.formatCareerSuiteReport
import com.example.data.model.formatSingleCareerTrackReport
import com.example.ui.viewmodel.LocalPreviewWorkspaceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EduPathWorkspaceTest {

    private fun sampleValidCareerInput() = CareerRecommendationInput(
        qualificationAndSpecialization = "B.S. Computer Science — AI Specialization",
        technicalSkills = "Kotlin, Python, SQL, Machine Learning, Docker",
        softSkills = "Communication, Leadership, Problem Solving",
        careerInterests = "Applied AI, Cloud Systems, Developer Tools",
        experienceLevel = "Internship / Entry-Level",
        preferredEnvironment = "Fast-Paced Product Team",
        careerGoals = "Land an ML or Backend Software Engineering role within 12 months"
    )

    private fun sampleFiveCareerSuite(): CareerRecommendationSuite {
        val roles = listOf(
            "Machine Learning Engineer" to 93,
            "AI Platform Backend Engineer" to 89,
            "Applied Data Scientist" to 85,
            "MLOps Infrastructure Engineer" to 81,
            "Full-Stack AI Product Engineer" to 78
        )
        return CareerRecommendationSuite(
            executiveSummary = "Strong engineering foundation aligned with high-growth AI software roles.",
            scoringMethodology = "Technical Fit 35%, Interest & Goal Fit 25%, Academic Readiness 20%, Soft Skills & Environment 20%.",
            recommendations = roles.map { (title, score) ->
                CareerTrackResult(
                    roleTitle = title,
                    matchScore = score,
                    salaryRange = "$105K - $140K",
                    growthOutlook = "High Growth (+22%)",
                    rationale = "Directly aligns with your CS specialization, Python/Kotlin stack, and product goals.",
                    criteriaBreakdown = listOf(
                        SuitabilityCriterion("Technical Fit", score, "Strong overlap with core languages and ML fundamentals."),
                        SuitabilityCriterion("Interest & Goal Fit", score - 2, "Matches applied AI product focus."),
                        SuitabilityCriterion("Academic Readiness", score - 4, "Degree specialization fits role entry bar."),
                        SuitabilityCriterion("Environment & Soft-Skill Fit", score - 1, "Collaborative product mindset.")
                    ),
                    alignedSkills = listOf("Python", "Kotlin", "SQL", "Machine Learning"),
                    missingSkills = listOf("Kubernetes", "Model Evaluation Pipelines", "System Design"),
                    recommendedCourses = listOf(
                        "DeepLearning.AI Machine Learning Specialization (Coursera)",
                        "Google Cloud Professional Machine Learning Engineer Prep"
                    ),
                    practicalProjects = listOf(
                        "End-to-end RAG evaluation benchmark with latency telemetry",
                        "Containerized ML inference microservice with CI/CD"
                    ),
                    roadmap3Month = listOf(
                        CareerRoadmapMonth(
                            monthLabel = "Month 1",
                            focusTheme = "Foundations & Skill Gap Closure",
                            milestones = listOf("Master Docker & Kubernetes basics", "Complete core specialization modules"),
                            deliverable = "Deployed containerized inference API"
                        ),
                        CareerRoadmapMonth(
                            monthLabel = "Month 2",
                            focusTheme = "Portfolio Project Execution",
                            milestones = listOf("Build benchmark suite", "Document architecture & trade-offs"),
                            deliverable = "Public GitHub case study with metrics"
                        ),
                        CareerRoadmapMonth(
                            monthLabel = "Month 3",
                            focusTheme = "Interview & Role Readiness",
                            milestones = listOf("Run weekly system design mocks", "Tailor resume to role keywords"),
                            deliverable = "Interview-ready portfolio & target applications"
                        )
                    )
                )
            }
        )
    }

    @Test
    fun registrationDraftPopulatesDashboardProfileAndCharts() {
        val draft = StudentRegistrationDraft(
            fullName = "Elena Vance",
            university = "Pacific Tech",
            major = "Computer Science",
            academicYear = "Senior (Year 4)",
            gpa = 3.85,
            attendancePercent = 96,
            careerGoal = "ML Engineer",
            skills = listOf("Kotlin", "Python", "SQL")
        )
        val vm = LocalPreviewWorkspaceViewModel(
            aiService = EduPathAiService(),
            initialDestination = EduPathDestination.DASHBOARD,
            registrationDraft = draft
        )

        val profile = (vm.profileState.value as DataState.Success).data
        assertEquals("Elena Vance", profile.fullName)
        assertEquals("Pacific Tech", profile.university)
        assertEquals(3.85, profile.gpa, 0.001)
        assertEquals(4, profile.semesterGpas.size)

        vm.recordSemesterGpa(profile.semesterGpas, 3.95)
        val updated = (vm.profileState.value as DataState.Success).data
        assertEquals(5, updated.semesterGpas.size)
        assertEquals(3.95, updated.semesterGpas.last(), 0.001)
    }

    @Test
    fun sidebarNavigationCoversHomeDashboardAndAllSevenModules() {
        val vm = LocalPreviewWorkspaceViewModel(
            aiService = EduPathAiService(),
            initialDestination = EduPathDestination.DASHBOARD
        )

        assertEquals(9, EduPathDestination.entries.size)
        EduPathDestination.entries.forEach { destination ->
            vm.navigateTo(destination)
            assertEquals(destination, vm.currentDestination.value)
        }
    }

    @Test
    fun studentManagementCrudAndReportsWorkEndToEnd() {
        val vm = LocalPreviewWorkspaceViewModel(
            aiService = EduPathAiService(),
            initialDestination = EduPathDestination.STUDENT_MANAGEMENT
        )

        val initialCount = (vm.studentsState.value as DataState.Success).data.size
        vm.addStudent(
            name = "Liam Brooks",
            studentCode = "EDU-2026-901",
            department = "Robotics",
            yearLevel = "Junior",
            gpa = 3.92,
            attendance = 97,
            status = StudentStatus.EXCELLING,
            advisorNotes = "Strong robotics portfolio."
        )
        val afterAdd = (vm.studentsState.value as DataState.Success).data
        assertEquals(initialCount + 1, afterAdd.size)
        val created = afterAdd.first()
        assertEquals("Liam Brooks", created.name)

        vm.deleteStudent(created.id)
        val afterDelete = (vm.studentsState.value as DataState.Success).data
        assertEquals(initialCount, afterDelete.size)

        vm.saveAiReport(
            moduleType = AiModuleType.RESUME,
            title = "Resume Audit",
            summary = "Strong ATS score",
            content = "Detailed audit body",
            score = 91
        )
        val reports = (vm.reportsState.value as DataState.Success).data
        assertTrue(reports.any { it.title == "Resume Audit" && it.score == 91 })
    }

    @Test
    fun careerInputValidatorRejectsMissingFieldsAndAcceptsValidInput() {
        val blankResult = CareerInputValidator.validate(
            CareerRecommendationInput(
                qualificationAndSpecialization = "",
                technicalSkills = " ",
                softSkills = "",
                careerInterests = "AI",
                experienceLevel = "New Grad (0-1 yr)",
                preferredEnvironment = "Remote / Hybrid",
                careerGoals = "job"
            )
        )
        assertFalse(blankResult.isValid)
        assertNotNull(blankResult.qualificationError)
        assertNotNull(blankResult.technicalSkillsError)
        assertNotNull(blankResult.softSkillsError)
        assertNotNull(blankResult.interestsError)
        assertNotNull(blankResult.goalsError)

        val validResult = CareerInputValidator.validate(sampleValidCareerInput())
        assertTrue(validResult.isValid)
        assertEquals(null, validResult.summaryMessage)
    }

    @Test
    fun careerReportFormattersStayWithinFirestoreRuleLimits() {
        val input = sampleValidCareerInput()
        val suite = sampleFiveCareerSuite()

        val fullReport = formatCareerSuiteReport(input, suite)
        assertTrue(fullReport.length in 100..12000)
        assertTrue(fullReport.contains("Machine Learning Engineer"))
        assertTrue(fullReport.contains("3-Month Roadmap"))
        assertTrue(fullReport.contains("Courses & Certifications"))

        val singleReport = formatSingleCareerTrackReport(suite.recommendations.first())
        assertTrue(singleReport.length in 100..12000)
        assertTrue(singleReport.contains("Suitability Score Breakdown"))
        assertTrue(singleReport.contains("Personalized 3-Month Learning Roadmap"))
    }

    @Test
    fun careerEngineValidatesInputAndEmitsFiveStructuredRecommendations() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            var aiInvocationCount = 0
            val fakeAiService = object : EduPathAiService() {
                override suspend fun recommendCareers(input: CareerRecommendationInput): CareerRecommendationSuite {
                    aiInvocationCount += 1
                    return sampleFiveCareerSuite()
                }
            }

            val vm = LocalPreviewWorkspaceViewModel(
                aiService = fakeAiService,
                initialDestination = EduPathDestination.CAREER_ENGINE
            )

            // 1. Invalid profile must fail fast with validation error without invoking AI
            vm.runCareerRecommendation(
                sampleValidCareerInput().copy(technicalSkills = "")
            )
            assertTrue(vm.careerState.value is AiTaskState.Error)
            assertEquals(0, aiInvocationCount)

            // 2. Valid profile invokes AI service and emits all 5 structured careers
            vm.runCareerRecommendation(sampleValidCareerInput())
            advanceUntilIdle()

            assertEquals(1, aiInvocationCount)
            val success = vm.careerState.value as AiTaskState.Success
            assertEquals(5, success.data.recommendations.size)
            assertEquals("Machine Learning Engineer", success.data.recommendations.first().roleTitle)
            assertEquals(4, success.data.recommendations.first().criteriaBreakdown.size)
            assertEquals(3, success.data.recommendations.first().roadmap3Month.size)
            assertFalse(success.data.savedToFirestore)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

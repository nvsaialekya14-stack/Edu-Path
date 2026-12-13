package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.EduPathAiService
import com.example.data.model.AiModuleType
import com.example.data.model.AiReport
import com.example.data.model.AiTaskState
import com.example.data.model.CareerInputValidator
import com.example.data.model.CareerRecommendationInput
import com.example.data.model.CareerRecommendationSuite
import com.example.data.model.DataState
import com.example.data.model.EduPathDestination
import com.example.data.model.InterviewChatMessage
import com.example.data.model.LearningPathResult
import com.example.data.model.ManagedStudent
import com.example.data.model.PerformancePredictionResult
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.StudentProfile
import com.example.data.model.StudentRegistrationDraft
import com.example.data.model.StudentStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

interface EduPathWorkspaceController {
    val isCloudSynced: Boolean
    val currentDestination: StateFlow<EduPathDestination>
    val snackbarMessage: StateFlow<String?>
    val profileState: StateFlow<DataState<StudentProfile>>
    val studentsState: StateFlow<DataState<List<ManagedStudent>>>
    val reportsState: StateFlow<DataState<List<AiReport>>>

    val admissionState: StateFlow<AiTaskState<String>>
    val performanceState: StateFlow<AiTaskState<PerformancePredictionResult>>
    val careerState: StateFlow<AiTaskState<CareerRecommendationSuite>>
    val resumeState: StateFlow<AiTaskState<ResumeAnalysisResult>>
    val learningPathState: StateFlow<AiTaskState<LearningPathResult>>
    val interviewMessages: StateFlow<List<InterviewChatMessage>>
    val interviewStreamingState: StateFlow<AiTaskState<String>>
    val questionBankState: StateFlow<AiTaskState<String>>

    fun navigateTo(destination: EduPathDestination)
    fun clearSnackbar()
    fun recordSemesterGpa(existingGpas: List<Double>, newGpa: Double)
    fun updateProfile(
        fullName: String,
        university: String,
        major: String,
        academicYear: String,
        gpa: Double,
        attendancePercent: Int,
        creditsCompleted: Int,
        creditsTotal: Int,
        careerGoal: String,
        skillsCsv: String
    )
    fun addStudent(
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    )
    fun updateStudent(
        studentId: String,
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    )
    fun deleteStudent(studentId: String)
    fun saveAiReport(
        moduleType: AiModuleType,
        title: String,
        summary: String,
        content: String,
        score: Int
    )
    fun deleteAiReport(reportId: String)
    fun runAdmissionAssistant(
        targetDegree: String,
        preferredRegion: String,
        gpa: String,
        testScores: String,
        budget: String,
        researchAndInterests: String
    )
    fun runPerformancePrediction(
        currentGpa: Double,
        studyHoursPerWeek: Int,
        attendancePercent: Int,
        assignmentRate: Int,
        courseDifficulty: String,
        extracurricularHours: Int,
        targetGpa: Double
    )
    fun runCareerRecommendation(input: CareerRecommendationInput)
    fun runResumeAnalyzer(
        targetRole: String,
        experienceLevel: String,
        resumeText: String
    )
    fun runLearningPathGenerator(
        targetSkillOrRole: String,
        currentLevel: String,
        weeklyHours: Int,
        durationWeeks: Int,
        learningStyle: String
    )
    fun startMockInterview(targetRole: String, interviewType: String, difficulty: String)
    fun sendInterviewMessage(
        targetRole: String,
        interviewType: String,
        difficulty: String,
        message: String,
        showUserMessageInTranscript: Boolean = true
    )
    fun generateInterviewQuestionBank(targetRole: String, interviewType: String, difficulty: String)
}

private const val PREVIEW_TAG = "LocalPreviewVM"

/**
 * Purely in-memory session workspace used ONLY when Firebase.auth.currentUser == null.
 * Executes ZERO Firestore queries, listeners, or writes; all cloud persistence stays gated behind Google Sign-In.
 * AI modules continue using real Firebase AI Logic (App Check) with no sign-in requirement.
 */
class LocalPreviewWorkspaceViewModel(
    private val aiService: EduPathAiService,
    initialDestination: EduPathDestination = EduPathDestination.DASHBOARD,
    registrationDraft: StudentRegistrationDraft? = null
) : ViewModel(), EduPathWorkspaceController {

    override val isCloudSynced: Boolean = false

    private val _currentDestination = MutableStateFlow(initialDestination)
    override val currentDestination: StateFlow<EduPathDestination> = _currentDestination.asStateFlow()

    private val _snackbarMessage = MutableStateFlow(
        if (registrationDraft != null) {
            "Welcome, ${registrationDraft.fullName}! Sign in with Google anytime to save to Firestore."
        } else {
            null
        }
    )
    override val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val initialProfile = if (registrationDraft != null) {
        val g = registrationDraft.gpa.coerceIn(0.0, 4.0)
        StudentProfile(
            id = "preview_profile",
            userId = "local_preview",
            fullName = registrationDraft.fullName,
            email = "Local Preview Session",
            university = registrationDraft.university,
            major = registrationDraft.major,
            academicYear = registrationDraft.academicYear,
            gpa = g,
            attendancePercent = registrationDraft.attendancePercent.coerceIn(0, 100),
            creditsCompleted = 86,
            creditsTotal = 120,
            careerGoal = registrationDraft.careerGoal,
            skills = registrationDraft.skills.ifEmpty { listOf("Kotlin", "Python", "SQL", "Machine Learning") },
            semesterGpas = listOf(
                (g - 0.25).coerceIn(2.0, 4.0),
                (g - 0.16).coerceIn(2.0, 4.0),
                (g - 0.08).coerceIn(2.0, 4.0),
                g
            )
        )
    } else {
        StudentProfile(
            id = "preview_profile",
            userId = "local_preview",
            fullName = "Maya Lin",
            email = "Local Preview Session",
            university = "Pacific Institute of Technology",
            major = "Computer Science & AI",
            academicYear = "Junior (Year 3)",
            gpa = 3.78,
            attendancePercent = 94,
            creditsCompleted = 92,
            creditsTotal = 120,
            careerGoal = "Machine Learning Software Engineer",
            skills = listOf("Kotlin", "Python", "Data Structures", "SQL", "Machine Learning", "System Design"),
            semesterGpas = listOf(3.42, 3.55, 3.68, 3.74, 3.78)
        )
    }

    private val _profileState = MutableStateFlow<DataState<StudentProfile>>(DataState.Success(initialProfile))
    override val profileState: StateFlow<DataState<StudentProfile>> = _profileState.asStateFlow()

    private val _studentsState = MutableStateFlow<DataState<List<ManagedStudent>>>(
        DataState.Success(
            listOf(
                ManagedStudent(
                    id = "stu_1",
                    userId = "local_preview",
                    name = "Aarav Patel",
                    studentCode = "EDU-2026-104",
                    department = "Computer Science",
                    yearLevel = "Junior",
                    gpa = 3.88,
                    attendance = 96,
                    status = StudentStatus.EXCELLING.name,
                    advisorNotes = "Strong ML research paper draft; ready for summer internship referrals."
                ),
                ManagedStudent(
                    id = "stu_2",
                    userId = "local_preview",
                    name = "Sofia Martinez",
                    studentCode = "EDU-2026-219",
                    department = "Data Science",
                    yearLevel = "Senior",
                    gpa = 3.54,
                    attendance = 91,
                    status = StudentStatus.ON_TRACK.name,
                    advisorNotes = "Completing capstone analytics project; schedule mock behavioral interview."
                ),
                ManagedStudent(
                    id = "stu_3",
                    userId = "local_preview",
                    name = "Marcus Chen",
                    studentCode = "EDU-2026-342",
                    department = "Electrical Engineering",
                    yearLevel = "Sophomore",
                    gpa = 2.68,
                    attendance = 74,
                    status = StudentStatus.AT_RISK.name,
                    advisorNotes = "Needs weekly tutoring for Signals & Systems and attendance check-in."
                ),
                ManagedStudent(
                    id = "stu_4",
                    userId = "local_preview",
                    name = "Priya Nair",
                    studentCode = "EDU-2026-418",
                    department = "Information Systems",
                    yearLevel = "Junior",
                    gpa = 3.71,
                    attendance = 93,
                    status = StudentStatus.ON_TRACK.name,
                    advisorNotes = "Targeting product management internships; strong leadership portfolio."
                )
            )
        )
    )
    override val studentsState: StateFlow<DataState<List<ManagedStudent>>> = _studentsState.asStateFlow()

    private val _reportsState = MutableStateFlow<DataState<List<AiReport>>>(DataState.Success(emptyList()))
    override val reportsState: StateFlow<DataState<List<AiReport>>> = _reportsState.asStateFlow()

    private val _admissionState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    override val admissionState: StateFlow<AiTaskState<String>> = _admissionState.asStateFlow()

    private val _performanceState = MutableStateFlow<AiTaskState<PerformancePredictionResult>>(AiTaskState.Idle)
    override val performanceState: StateFlow<AiTaskState<PerformancePredictionResult>> = _performanceState.asStateFlow()

    private val _careerState = MutableStateFlow<AiTaskState<CareerRecommendationSuite>>(AiTaskState.Idle)
    override val careerState: StateFlow<AiTaskState<CareerRecommendationSuite>> = _careerState.asStateFlow()

    private val _resumeState = MutableStateFlow<AiTaskState<ResumeAnalysisResult>>(AiTaskState.Idle)
    override val resumeState: StateFlow<AiTaskState<ResumeAnalysisResult>> = _resumeState.asStateFlow()

    private val _learningPathState = MutableStateFlow<AiTaskState<LearningPathResult>>(AiTaskState.Idle)
    override val learningPathState: StateFlow<AiTaskState<LearningPathResult>> = _learningPathState.asStateFlow()

    private val _interviewMessages = MutableStateFlow<List<InterviewChatMessage>>(emptyList())
    override val interviewMessages: StateFlow<List<InterviewChatMessage>> = _interviewMessages.asStateFlow()

    private val _interviewStreamingState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    override val interviewStreamingState: StateFlow<AiTaskState<String>> = _interviewStreamingState.asStateFlow()

    private val _questionBankState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    override val questionBankState: StateFlow<AiTaskState<String>> = _questionBankState.asStateFlow()

    fun currentProfileAsDraft(): StudentRegistrationDraft {
        val p = (_profileState.value as? DataState.Success)?.data ?: initialProfile
        return StudentRegistrationDraft(
            fullName = p.fullName,
            university = p.university,
            major = p.major,
            academicYear = p.academicYear,
            gpa = p.gpa,
            attendancePercent = p.attendancePercent,
            careerGoal = p.careerGoal,
            skills = p.skills
        )
    }

    override fun navigateTo(destination: EduPathDestination) {
        _currentDestination.value = destination
    }

    override fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    override fun recordSemesterGpa(existingGpas: List<Double>, newGpa: Double) {
        val current = (_profileState.value as? DataState.Success)?.data ?: return
        val clamped = newGpa.coerceIn(0.0, 4.0)
        val updated = (existingGpas + clamped).takeLast(12)
        val avg = if (updated.isNotEmpty()) updated.average().coerceIn(0.0, 4.0) else clamped
        _profileState.value = DataState.Success(current.copy(semesterGpas = updated, gpa = avg))
        _snackbarMessage.value = "Logged semester GPA (${String.format("%.2f", clamped)}) locally. Sign in with Google to sync."
    }

    override fun updateProfile(
        fullName: String,
        university: String,
        major: String,
        academicYear: String,
        gpa: Double,
        attendancePercent: Int,
        creditsCompleted: Int,
        creditsTotal: Int,
        careerGoal: String,
        skillsCsv: String
    ) {
        val current = (_profileState.value as? DataState.Success)?.data ?: initialProfile
        val skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        _profileState.value = DataState.Success(
            current.copy(
                fullName = fullName.trim().ifBlank { current.fullName },
                university = university.trim().ifBlank { current.university },
                major = major.trim().ifBlank { current.major },
                academicYear = academicYear.trim().ifBlank { current.academicYear },
                gpa = gpa.coerceIn(0.0, 4.0),
                attendancePercent = attendancePercent.coerceIn(0, 100),
                creditsCompleted = creditsCompleted.coerceIn(0, 250),
                creditsTotal = creditsTotal.coerceIn(1, 250),
                careerGoal = careerGoal.trim(),
                skills = skills
            )
        )
        _snackbarMessage.value = "Profile updated in preview session. Sign in with Google to save to Firestore."
    }

    override fun addStudent(
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ) {
        val current = (_studentsState.value as? DataState.Success)?.data.orEmpty()
        val added = ManagedStudent(
            id = "preview_${UUID.randomUUID()}",
            userId = "local_preview",
            name = name.trim(),
            studentCode = studentCode.trim(),
            department = department.trim(),
            yearLevel = yearLevel.trim(),
            gpa = gpa.coerceIn(0.0, 4.0),
            attendance = attendance.coerceIn(0, 100),
            status = status.name,
            advisorNotes = advisorNotes.trim()
        )
        _studentsState.value = DataState.Success(listOf(added) + current)
        _snackbarMessage.value = "Student \"${added.name}\" added in preview."
    }

    override fun updateStudent(
        studentId: String,
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ) {
        val current = (_studentsState.value as? DataState.Success)?.data.orEmpty()
        _studentsState.value = DataState.Success(
            current.map { item ->
                if (item.id == studentId) {
                    item.copy(
                        name = name.trim(),
                        studentCode = studentCode.trim(),
                        department = department.trim(),
                        yearLevel = yearLevel.trim(),
                        gpa = gpa.coerceIn(0.0, 4.0),
                        attendance = attendance.coerceIn(0, 100),
                        status = status.name,
                        advisorNotes = advisorNotes.trim()
                    )
                } else {
                    item
                }
            }
        )
        _snackbarMessage.value = "Student record updated in preview."
    }

    override fun deleteStudent(studentId: String) {
        val current = (_studentsState.value as? DataState.Success)?.data.orEmpty()
        _studentsState.value = DataState.Success(current.filterNot { it.id == studentId })
        _snackbarMessage.value = "Student removed from preview cohort."
    }

    override fun saveAiReport(
        moduleType: AiModuleType,
        title: String,
        summary: String,
        content: String,
        score: Int
    ) {
        val current = (_reportsState.value as? DataState.Success)?.data.orEmpty()
        val report = AiReport(
            id = "report_${UUID.randomUUID()}",
            userId = "local_preview",
            moduleType = moduleType.name,
            title = title,
            summary = summary,
            content = content,
            score = score.coerceIn(0, 100)
        )
        _reportsState.value = DataState.Success(listOf(report) + current)
        _snackbarMessage.value = "Saved report in preview. Sign in with Google for cloud sync."
    }

    override fun deleteAiReport(reportId: String) {
        val current = (_reportsState.value as? DataState.Success)?.data.orEmpty()
        _reportsState.value = DataState.Success(current.filterNot { it.id == reportId })
        _snackbarMessage.value = "Report removed."
    }

    override fun runAdmissionAssistant(
        targetDegree: String,
        preferredRegion: String,
        gpa: String,
        testScores: String,
        budget: String,
        researchAndInterests: String
    ) {
        viewModelScope.launch {
            _admissionState.value = AiTaskState.Loading
            try {
                val fullText = aiService.streamAdmissionGuidance(
                    targetDegree, preferredRegion, gpa, testScores, budget, researchAndInterests
                ) { partial -> _admissionState.value = AiTaskState.Streaming(partial) }
                _admissionState.value = if (fullText.isNotBlank()) {
                    AiTaskState.Success(fullText)
                } else {
                    AiTaskState.Error("Gemini returned an empty admissions strategy.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PREVIEW_TAG, "Admission timed out", e)
                _admissionState.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Admission failed", e)
                _admissionState.value = AiTaskState.Error(e.localizedMessage ?: "Admissions analysis failed.")
            }
        }
    }

    override fun runPerformancePrediction(
        currentGpa: Double,
        studyHoursPerWeek: Int,
        attendancePercent: Int,
        assignmentRate: Int,
        courseDifficulty: String,
        extracurricularHours: Int,
        targetGpa: Double
    ) {
        viewModelScope.launch {
            _performanceState.value = AiTaskState.Loading
            try {
                val result = aiService.predictPerformance(
                    currentGpa, studyHoursPerWeek, attendancePercent, assignmentRate, courseDifficulty, extracurricularHours, targetGpa
                )
                _performanceState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _performanceState.value = AiTaskState.Error("Prediction timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Performance failed", e)
                _performanceState.value = AiTaskState.Error(e.localizedMessage ?: "Performance prediction failed.")
            }
        }
    }

    override fun runCareerRecommendation(input: CareerRecommendationInput) {
        val validation = CareerInputValidator.validate(input)
        if (!validation.isValid) {
            _careerState.value = AiTaskState.Error(
                validation.summaryMessage ?: "Please complete all required career profile fields."
            )
            return
        }
        viewModelScope.launch {
            _careerState.value = AiTaskState.Loading
            try {
                val suite = aiService.recommendCareers(input)
                _careerState.value = if (suite.recommendations.isNotEmpty()) {
                    AiTaskState.Success(suite.copy(savedToFirestore = false))
                } else {
                    AiTaskState.Error("Gemini returned no career recommendations. Please refine your profile and try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PREVIEW_TAG, "Career engine timed out", e)
                _careerState.value = AiTaskState.Error("Career analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Career failed", e)
                _careerState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Unable to connect to Gemini AI for career recommendations."
                )
            }
        }
    }

    override fun runResumeAnalyzer(targetRole: String, experienceLevel: String, resumeText: String) {
        viewModelScope.launch {
            _resumeState.value = AiTaskState.Loading
            try {
                val result = aiService.analyzeResume(targetRole, experienceLevel, resumeText)
                _resumeState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _resumeState.value = AiTaskState.Error("Resume analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Resume failed", e)
                _resumeState.value = AiTaskState.Error(e.localizedMessage ?: "Resume analysis failed.")
            }
        }
    }

    override fun runLearningPathGenerator(
        targetSkillOrRole: String,
        currentLevel: String,
        weeklyHours: Int,
        durationWeeks: Int,
        learningStyle: String
    ) {
        viewModelScope.launch {
            _learningPathState.value = AiTaskState.Loading
            try {
                val result = aiService.generateLearningPath(
                    targetSkillOrRole, currentLevel, weeklyHours, durationWeeks, learningStyle
                )
                _learningPathState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _learningPathState.value = AiTaskState.Error("Roadmap generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Learning path failed", e)
                _learningPathState.value = AiTaskState.Error(e.localizedMessage ?: "Learning path generation failed.")
            }
        }
    }

    override fun startMockInterview(targetRole: String, interviewType: String, difficulty: String) {
        _interviewMessages.value = emptyList()
        sendInterviewMessage(
            targetRole = targetRole,
            interviewType = interviewType,
            difficulty = difficulty,
            message = "Start my mock interview now with Question 1.",
            showUserMessageInTranscript = false
        )
    }

    override fun sendInterviewMessage(
        targetRole: String,
        interviewType: String,
        difficulty: String,
        message: String,
        showUserMessageInTranscript: Boolean
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val previousHistory = _interviewMessages.value
            if (showUserMessageInTranscript) {
                _interviewMessages.value = previousHistory + InterviewChatMessage(
                    id = UUID.randomUUID().toString(),
                    fromUser = true,
                    text = trimmed
                )
            }
            _interviewStreamingState.value = AiTaskState.Loading
            try {
                val reply = aiService.streamInterviewTurn(
                    targetRole, interviewType, difficulty, previousHistory, trimmed
                ) { partial -> _interviewStreamingState.value = AiTaskState.Streaming(partial) }
                if (reply.isNotBlank()) {
                    _interviewMessages.value = _interviewMessages.value + InterviewChatMessage(
                        id = UUID.randomUUID().toString(),
                        fromUser = false,
                        text = reply
                    )
                    _interviewStreamingState.value = AiTaskState.Idle
                } else {
                    _interviewStreamingState.value = AiTaskState.Error("Interviewer returned an empty message.")
                }
            } catch (e: TimeoutCancellationException) {
                _interviewStreamingState.value = AiTaskState.Error("Interview coach timed out. Please resend.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Interview failed", e)
                _interviewStreamingState.value = AiTaskState.Error(e.localizedMessage ?: "Interview session failed.")
            }
        }
    }

    override fun generateInterviewQuestionBank(targetRole: String, interviewType: String, difficulty: String) {
        viewModelScope.launch {
            _questionBankState.value = AiTaskState.Loading
            try {
                val fullText = aiService.streamInterviewQuestionBank(targetRole, interviewType, difficulty) { partial ->
                    _questionBankState.value = AiTaskState.Streaming(partial)
                }
                _questionBankState.value = if (fullText.isNotBlank()) {
                    AiTaskState.Success(fullText)
                } else {
                    AiTaskState.Error("No questions generated.")
                }
            } catch (e: TimeoutCancellationException) {
                _questionBankState.value = AiTaskState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PREVIEW_TAG, "Question bank failed", e)
                _questionBankState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate questions.")
            }
        }
    }
}

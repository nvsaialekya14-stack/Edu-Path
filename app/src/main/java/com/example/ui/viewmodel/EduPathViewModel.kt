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
import com.example.data.model.StudentStatus
import com.example.data.model.formatCareerSuiteReport
import com.example.data.repository.EduPathRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "EduPathViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class EduPathViewModel(
    private val repository: EduPathRepository,
    private val aiService: EduPathAiService,
    private val currentUserId: String,
    initialDisplayName: String?,
    initialEmail: String?,
    registrationDraft: com.example.data.model.StudentRegistrationDraft? = null,
    initialDestination: EduPathDestination = EduPathDestination.DASHBOARD
) : ViewModel(), EduPathWorkspaceController {

    override val isCloudSynced: Boolean = true

    private val _currentDestination = MutableStateFlow(initialDestination)
    override val currentDestination: StateFlow<EduPathDestination> = _currentDestination.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    override val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Firestore Realtime Streams with Two-Tier Cancellation Unwrapping
    override val profileState: StateFlow<DataState<StudentProfile>> = repository.observeProfile(currentUserId)
        .map<StudentProfile?, DataState<StudentProfile>> { profile ->
            if (profile != null) {
                DataState.Success(profile)
            } else {
                DataState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(DataState.Error(rootError.message ?: "Unable to sync student profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataState.Loading
        )

    override val studentsState: StateFlow<DataState<List<ManagedStudent>>> = repository.observeStudents(currentUserId)
        .map<List<ManagedStudent>, DataState<List<ManagedStudent>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing students", rootError)
            emit(DataState.Error(rootError.message ?: "Unable to load managed students."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataState.Loading
        )

    override val reportsState: StateFlow<DataState<List<AiReport>>> = repository.observeAiReports(currentUserId)
        .map<List<AiReport>, DataState<List<AiReport>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing AI reports", rootError)
            emit(DataState.Error(rootError.message ?: "Unable to load saved reports."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataState.Loading
        )

    // Module AI States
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

    init {
        viewModelScope.launch {
            val result = repository.ensureInitialData(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                registrationDraft = registrationDraft
            )
            if (result.isFailure) {
                Log.w(TAG, "Initial seed check failed", result.exceptionOrNull())
            } else if (registrationDraft != null) {
                _snackbarMessage.value = "Registration saved to Firestore! Welcome, ${registrationDraft.fullName}."
            }
        }
    }

    override fun navigateTo(destination: EduPathDestination) {
        _currentDestination.value = destination
    }

    override fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    override fun recordSemesterGpa(existingGpas: List<Double>, newGpa: Double) {
        viewModelScope.launch {
            val result = repository.recordSemesterGpa(existingGpas, newGpa)
            _snackbarMessage.value = if (result.isSuccess) {
                "Logged semester GPA (${String.format("%.2f", newGpa)}) to Firestore."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to record semester GPA."
            }
        }
    }

    // --- Profile & Student Management Mutations ---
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
        viewModelScope.launch {
            val skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val result = repository.updateProfile(
                fullName = fullName,
                university = university,
                major = major,
                academicYear = academicYear,
                gpa = gpa,
                attendancePercent = attendancePercent,
                creditsCompleted = creditsCompleted,
                creditsTotal = creditsTotal,
                careerGoal = careerGoal,
                skills = skills
            )
            _snackbarMessage.value = if (result.isSuccess) {
                "Academic profile updated in cloud."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update profile."
            }
        }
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
        viewModelScope.launch {
            val result = repository.addStudent(
                name, studentCode, department, yearLevel, gpa, attendance, status, advisorNotes
            )
            _snackbarMessage.value = if (result.isSuccess) {
                "Student \"$name\" added."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to add student."
            }
        }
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
        viewModelScope.launch {
            val result = repository.updateStudent(
                studentId, name, studentCode, department, yearLevel, gpa, attendance, status, advisorNotes
            )
            _snackbarMessage.value = if (result.isSuccess) {
                "Student record updated."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update student."
            }
        }
    }

    override fun deleteStudent(studentId: String) {
        viewModelScope.launch {
            val result = repository.deleteStudent(studentId)
            _snackbarMessage.value = if (result.isSuccess) {
                "Student removed from cohort."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to delete student."
            }
        }
    }

    override fun saveAiReport(
        moduleType: AiModuleType,
        title: String,
        summary: String,
        content: String,
        score: Int
    ) {
        viewModelScope.launch {
            val result = repository.saveAiReport(moduleType, title, summary, content, score)
            _snackbarMessage.value = if (result.isSuccess) {
                "Saved to your Cloud AI Insights."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save report."
            }
        }
    }

    override fun deleteAiReport(reportId: String) {
        viewModelScope.launch {
            val result = repository.deleteAiReport(reportId)
            _snackbarMessage.value = if (result.isSuccess) {
                "Report deleted."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not delete report."
            }
        }
    }

    // --- 1. AI Admission Assistant ---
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
                    targetDegree = targetDegree,
                    preferredRegion = preferredRegion,
                    gpa = gpa,
                    testScores = testScores,
                    budget = budget,
                    researchAndInterests = researchAndInterests
                ) { partial ->
                    _admissionState.value = AiTaskState.Streaming(partial)
                }
                _admissionState.value = if (fullText.isNotBlank()) {
                    AiTaskState.Success(fullText)
                } else {
                    AiTaskState.Error("Gemini returned an empty admissions strategy.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Admission assistant timed out", e)
                _admissionState.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Admission assistant failed", e)
                _admissionState.value = AiTaskState.Error(e.localizedMessage ?: "Admissions analysis failed.")
            }
        }
    }

    // --- 2. Student Performance Prediction ---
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
                    currentGpa = currentGpa,
                    studyHoursPerWeek = studyHoursPerWeek,
                    attendancePercent = attendancePercent,
                    assignmentRate = assignmentRate,
                    courseDifficulty = courseDifficulty,
                    extracurricularHours = extracurricularHours,
                    targetGpa = targetGpa
                )
                _performanceState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Performance prediction timed out", e)
                _performanceState.value = AiTaskState.Error("Prediction timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Performance prediction failed", e)
                _performanceState.value = AiTaskState.Error(e.localizedMessage ?: "Performance prediction failed.")
            }
        }
    }

    // --- 3. Career Recommendation Engine (Top 5 Gemini + Automatic Firestore Persistence) ---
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
                if (suite.recommendations.isEmpty()) {
                    _careerState.value = AiTaskState.Error("Gemini returned no career recommendations.")
                    return@launch
                }

                // Auto-save the generated Top-5 career suite to Firestore for authenticated users
                val topTrack = suite.recommendations.first()
                val reportTitle = "Top ${suite.recommendations.size} Careers: ${topTrack.roleTitle}"
                val reportSummary = "${topTrack.matchScore}% top match • " +
                    suite.recommendations.joinToString(", ") { it.roleTitle }
                val saveResult = repository.saveAiReport(
                    moduleType = AiModuleType.CAREER,
                    title = reportTitle,
                    summary = reportSummary,
                    content = formatCareerSuiteReport(input, suite),
                    score = topTrack.matchScore
                )
                val savedOk = saveResult.isSuccess
                _careerState.value = AiTaskState.Success(suite.copy(savedToFirestore = savedOk))
                _snackbarMessage.value = if (savedOk) {
                    "Top ${suite.recommendations.size} career recommendations saved to Firestore."
                } else {
                    "Recommendations generated, but cloud save failed: ${saveResult.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Career recommendation timed out", e)
                _careerState.value = AiTaskState.Error("Career engine timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Career recommendation failed", e)
                _careerState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Unable to connect to Gemini AI for career recommendations."
                )
            }
        }
    }

    // --- 5. AI Resume Analyzer ---
    override fun runResumeAnalyzer(
        targetRole: String,
        experienceLevel: String,
        resumeText: String
    ) {
        viewModelScope.launch {
            _resumeState.value = AiTaskState.Loading
            try {
                val result = aiService.analyzeResume(
                    targetRole = targetRole,
                    experienceLevel = experienceLevel,
                    resumeText = resumeText
                )
                _resumeState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Resume analysis timed out", e)
                _resumeState.value = AiTaskState.Error("Resume analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Resume analysis failed", e)
                _resumeState.value = AiTaskState.Error(e.localizedMessage ?: "Resume analysis failed.")
            }
        }
    }

    // --- 6. Personalized Learning Path Generator ---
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
                    targetSkillOrRole = targetSkillOrRole,
                    currentLevel = currentLevel,
                    weeklyHours = weeklyHours,
                    durationWeeks = durationWeeks,
                    learningStyle = learningStyle
                )
                _learningPathState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Learning path timed out", e)
                _learningPathState.value = AiTaskState.Error("Roadmap generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Learning path generation failed", e)
                _learningPathState.value = AiTaskState.Error(e.localizedMessage ?: "Learning path generation failed.")
            }
        }
    }

    // --- 7. AI Interview Preparation Assistant ---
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
                    targetRole = targetRole,
                    interviewType = interviewType,
                    difficulty = difficulty,
                    history = previousHistory,
                    userMessage = trimmed
                ) { partial ->
                    _interviewStreamingState.value = AiTaskState.Streaming(partial)
                }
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
                Log.e(TAG, "Interview turn timed out", e)
                _interviewStreamingState.value = AiTaskState.Error("Interview coach timed out. Please resend.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Interview turn failed", e)
                _interviewStreamingState.value = AiTaskState.Error(e.localizedMessage ?: "Interview session failed.")
            }
        }
    }

    override fun generateInterviewQuestionBank(targetRole: String, interviewType: String, difficulty: String) {
        viewModelScope.launch {
            _questionBankState.value = AiTaskState.Loading
            try {
                val fullText = aiService.streamInterviewQuestionBank(
                    targetRole = targetRole,
                    interviewType = interviewType,
                    difficulty = difficulty
                ) { partial ->
                    _questionBankState.value = AiTaskState.Streaming(partial)
                }
                _questionBankState.value = if (fullText.isNotBlank()) {
                    AiTaskState.Success(fullText)
                } else {
                    AiTaskState.Error("No questions generated.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Question bank timed out", e)
                _questionBankState.value = AiTaskState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Question bank failed", e)
                _questionBankState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate questions.")
            }
        }
    }
}

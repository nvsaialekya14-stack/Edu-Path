package com.example.data.ai

import android.util.Log
import com.example.data.model.CareerRecommendationInput
import com.example.data.model.CareerRecommendationSuite
import com.example.data.model.CareerRoadmapMonth
import com.example.data.model.CareerTrackResult
import com.example.data.model.InterviewChatMessage
import com.example.data.model.LearningPathResult
import com.example.data.model.LearningPhaseResult
import com.example.data.model.PerformancePredictionResult
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.SuitabilityCriterion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "EduPathAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

open class EduPathAiService {

    private val systemPrompt = content {
        text(
            "You are EduPath AI, an elite college academic advisor, admissions strategist, career counselor, " +
                "resume reviewer, and technical/behavioral interview coach. Provide concrete, realistic, " +
                "student-ready guidance tailored to the exact inputs supplied."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    // --- Schemas ---
    private val performanceSchema = Schema.obj(
        properties = mapOf(
            "predictedGpa" to Schema.double("Projected end-of-semester GPA between 0.0 and 4.0"),
            "successProbability" to Schema.integer("Probability percentage 0-100 of meeting/exceeding academic target"),
            "riskLevel" to Schema.enumeration(listOf("Low Risk", "Moderate Risk", "High Risk"), "Academic risk classification"),
            "summary" to Schema.string("Concise 2-sentence performance outlook"),
            "strengths" to Schema.array(Schema.string(), "2-4 positive academic indicators"),
            "riskFactors" to Schema.array(Schema.string(), "2-4 risk factors to monitor"),
            "actionPlan" to Schema.array(Schema.string(), "3-5 concrete weekly improvement steps")
        )
    )

    private val primaryPerformanceModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, performanceSchema)
    }
    private val fallbackPerformanceModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, performanceSchema)
    }

    private val careerSchema = Schema.obj(
        properties = mapOf(
            "executiveSummary" to Schema.string("Concise 2-sentence overview of the student's career positioning"),
            "scoringMethodology" to Schema.string("Transparent explanation of the 4 weighted scoring criteria (Technical 35%, Goals & Interests 25%, Academic & Experience 20%, Soft Skills & Environment 20%)"),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "roleTitle" to Schema.string("Specific job or career track title"),
                        "matchScore" to Schema.integer("Overall weighted suitability score from 0 to 100"),
                        "salaryRange" to Schema.string("Realistic salary range for the student's level e.g. $90K - $125K"),
                        "growthOutlook" to Schema.string("Concise demand outlook e.g. High Growth (+22%)"),
                        "rationale" to Schema.string("2-3 sentences explaining specifically why this career matches the student's background, skills, and goals"),
                        "criteriaBreakdown" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "criterion" to Schema.string("Criterion name (Technical Fit, Interest & Goal Fit, Academic Readiness, Environment & Soft-Skill Fit)"),
                                    "score" to Schema.integer("Criterion score 0-100"),
                                    "reason" to Schema.string("Concise 1-sentence justification for this score")
                                )
                            ),
                            description = "Exactly 4 transparent suitability criteria scores"
                        ),
                        "alignedSkills" to Schema.array(Schema.string(), "3-5 existing skills that match this role"),
                        "missingSkills" to Schema.array(Schema.string(), "3-4 specific missing skills to acquire"),
                        "recommendedCourses" to Schema.array(Schema.string(), "2-3 specific named courses or certifications with providers"),
                        "practicalProjects" to Schema.array(Schema.string(), "2-3 concrete portfolio project ideas tailored to this role"),
                        "roadmap3Month" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "monthLabel" to Schema.string("Month 1, Month 2, or Month 3"),
                                    "focusTheme" to Schema.string("Concise focus theme for the month"),
                                    "milestones" to Schema.array(Schema.string(), "2-3 specific learning or build milestones"),
                                    "deliverable" to Schema.string("Concrete end-of-month portfolio or skill deliverable")
                                )
                            ),
                            description = "Exactly 3 monthly phases (Month 1, Month 2, Month 3) forming a personalized 3-month learning roadmap"
                        )
                    )
                ),
                description = "Exactly 5 distinct, tailored career recommendations ranked highest to lowest suitability score"
            )
        )
    )

    private val primaryCareerModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, careerSchema, maxTokens = 8192)
    }
    private val fallbackCareerModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, careerSchema, maxTokens = 8192)
    }

    private val resumeSchema = Schema.obj(
        properties = mapOf(
            "atsScore" to Schema.integer("ATS keyword & formatting score 0-100"),
            "impactScore" to Schema.integer("Quantified impact & achievements score 0-100"),
            "clarityScore" to Schema.integer("Structure & conciseness score 0-100"),
            "overallVerdict" to Schema.string("Executive 2-sentence recruiter summary"),
            "strengths" to Schema.array(Schema.string(), "3-4 standout strengths in the resume"),
            "missingKeywords" to Schema.array(Schema.string(), "4-8 high-value role keywords missing"),
            "bulletRewrites" to Schema.array(Schema.string(), "2-4 stronger XYZ-style bullet point rewrites"),
            "priorityFixes" to Schema.array(Schema.string(), "3-4 highest-leverage improvements")
        )
    )

    private val primaryResumeModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, resumeSchema, maxTokens = 5120)
    }
    private val fallbackResumeModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, resumeSchema, maxTokens = 5120)
    }

    private val learningPathSchema = Schema.obj(
        properties = mapOf(
            "pathTitle" to Schema.string("Inspiring roadmap title"),
            "overview" to Schema.string("2-sentence roadmap overview"),
            "readinessBoost" to Schema.integer("Projected job-readiness score after completion 0-100"),
            "phases" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "weekRange" to Schema.string("e.g., Weeks 1-2"),
                        "phaseTitle" to Schema.string("Milestone phase title"),
                        "focusSummary" to Schema.string("What the student will master in this phase"),
                        "topics" to Schema.array(Schema.string(), "3-5 core topics to study"),
                        "capstoneProject" to Schema.string("Concrete hands-on project or deliverable"),
                        "resources" to Schema.array(Schema.string(), "2-3 specific courses, docs, or books")
                    )
                ),
                description = "4 structured sequential milestone phases"
            )
        )
    )

    private val primaryLearningModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, learningPathSchema, maxTokens = 6144)
    }
    private val fallbackLearningModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, learningPathSchema, maxTokens = 6144)
    }

    // --- Failover Engine ---
    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamStructuredJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): JSONObject {
        val raw = runWithFallback(primary = primary, fallback = fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (raw.isBlank()) {
            throw IllegalStateException("AI model returned an empty structured response.")
        }
        return JSONObject(raw)
    }

    // --- 1. AI Admission Assistant (Streaming) ---
    suspend fun streamAdmissionGuidance(
        targetDegree: String,
        preferredRegion: String,
        gpa: String,
        testScores: String,
        budget: String,
        researchAndInterests: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Act as an expert university admissions advisor. Build a structured, realistic admissions strategy for this college student:
            - Target Degree & Field: $targetDegree
            - Preferred Country / Region: $preferredRegion
            - Current GPA: $gpa / 4.0
            - Test Scores (GRE/GMAT/IELTS/TOEFL/SAT): $testScores
            - Annual Tuition Budget: $budget
            - Projects, Research & Interests: $researchAndInterests

            Organize the response clearly with these sections:
            1. Profile Competitiveness Summary (honest tier assessment)
            2. Recommended University Shortlist (2 Reach, 2 Target/Match, 2 Safety schools with why they fit)
            3. Statement of Purpose (SOP) & Portfolio Angle
            4. Scholarship & Financial Aid Opportunities
            5. 90-Day Application Checklist
        """.trimIndent()

        return runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    // --- 2. Student Performance Prediction (Structured JSON) ---
    suspend fun predictPerformance(
        currentGpa: Double,
        studyHoursPerWeek: Int,
        attendancePercent: Int,
        assignmentRate: Int,
        courseDifficulty: String,
        extracurricularHours: Int,
        targetGpa: Double
    ): PerformancePredictionResult {
        val prompt = """
            Analyze this college student's academic metrics and predict their end-of-semester performance:
            - Current Cumulative GPA: $currentGpa / 4.0
            - Weekly Focused Study Hours: $studyHoursPerWeek hrs/week
            - Class Attendance Rate: $attendancePercent%
            - Assignment Completion & On-Time Rate: $assignmentRate%
            - Semester Course Load Difficulty: $courseDifficulty
            - Extracurricular / Part-Time Work Load: $extracurricularHours hrs/week
            - Student's Target GPA: $targetGpa / 4.0

            Return realistic, data-grounded projections and actionable academic coaching.
        """.trimIndent()

        val json = streamStructuredJson(primaryPerformanceModel, fallbackPerformanceModel, prompt)
        return PerformancePredictionResult(
            predictedGpa = json.optDouble("predictedGpa", currentGpa).coerceIn(0.0, 4.0),
            successProbability = json.optInt("successProbability", 75).coerceIn(0, 100),
            riskLevel = json.optString("riskLevel", "Low Risk"),
            summary = json.optString("summary", ""),
            strengths = json.optJSONArray("strengths").toStringList(),
            riskFactors = json.optJSONArray("riskFactors").toStringList(),
            actionPlan = json.optJSONArray("actionPlan").toStringList()
        )
    }

    // --- 3. Career Recommendation Engine (Top 5 Structured JSON via Gemini) ---
    open suspend fun recommendCareers(
        input: CareerRecommendationInput
    ): CareerRecommendationSuite {
        val prompt = """
            Analyze this student profile and generate exactly 5 distinct, high-precision career recommendations ranked from #1 (highest suitability) to #5:
            - Academic Qualification & Specialization: ${input.qualificationAndSpecialization.trim()}
            - Technical Skills: ${input.technicalSkills.trim()}
            - Soft Skills: ${input.softSkills.trim()}
            - Career Interests & Domains: ${input.careerInterests.trim()}
            - Experience Level: ${input.experienceLevel.trim()}
            - Preferred Working Environment: ${input.preferredEnvironment.trim()}
            - Career Goals: ${input.careerGoals.trim()}

            Requirements:
            1. Compute each role's overall matchScore (0-100) transparently from 4 criteria in criteriaBreakdown:
               - Technical Fit (35% weight)
               - Interest & Goal Fit (25% weight)
               - Academic & Experience Readiness (20% weight)
               - Soft Skills & Environment Fit (20% weight)
            2. Explain specifically why each career matches this exact student's profile.
            3. Identify concrete alignedSkills and missingSkills.
            4. Suggest 2-3 real, specific courses or certifications (with platforms/issuers) in recommendedCourses.
            5. Recommend 2-3 hands-on practicalProjects that prove readiness to recruiters.
            6. Provide a personalized 3-month learning roadmap (Month 1, Month 2, Month 3) for each career with concise milestones and a clear deliverable.
            Keep text crisp, specific, and high-signal so all 5 careers are complete and actionable.
        """.trimIndent()

        val json = streamStructuredJson(primaryCareerModel, fallbackCareerModel, prompt)
        return parseCareerRecommendationSuite(json)
    }

    // --- 5. AI Resume Analyzer (Structured JSON) ---
    suspend fun analyzeResume(
        targetRole: String,
        experienceLevel: String,
        resumeText: String
    ): ResumeAnalysisResult {
        val prompt = """
            Perform an executive ATS and technical recruiter audit on this college student's resume:
            - Target Role: $targetRole
            - Candidate Level: $experienceLevel
            - Resume Text:
            $resumeText

            Score strictly and honestly across ATS compatibility, quantified impact, and clarity. Provide concrete XYZ-formula bullet rewrites based on the actual text provided.
        """.trimIndent()

        val json = streamStructuredJson(primaryResumeModel, fallbackResumeModel, prompt)
        return ResumeAnalysisResult(
            atsScore = json.optInt("atsScore", 70).coerceIn(0, 100),
            impactScore = json.optInt("impactScore", 68).coerceIn(0, 100),
            clarityScore = json.optInt("clarityScore", 75).coerceIn(0, 100),
            overallVerdict = json.optString("overallVerdict", ""),
            strengths = json.optJSONArray("strengths").toStringList(),
            missingKeywords = json.optJSONArray("missingKeywords").toStringList(),
            bulletRewrites = json.optJSONArray("bulletRewrites").toStringList(),
            priorityFixes = json.optJSONArray("priorityFixes").toStringList()
        )
    }

    // --- 6. Personalized Learning Path Generator (Structured JSON) ---
    suspend fun generateLearningPath(
        targetSkillOrRole: String,
        currentLevel: String,
        weeklyHours: Int,
        durationWeeks: Int,
        learningStyle: String
    ): LearningPathResult {
        val prompt = """
            Design a personalized, 4-phase learning roadmap for a college student:
            - Target Role / Skill Mastery: $targetSkillOrRole
            - Current Proficiency: $currentLevel
            - Available Study Time: $weeklyHours hours/week
            - Target Timeline: $durationWeeks weeks total
            - Preferred Learning Style: $learningStyle

            Split the $durationWeeks weeks evenly across 4 milestone phases, each with concrete topics, one portfolio-worthy capstone project, and specific learning resources.
        """.trimIndent()

        val json = streamStructuredJson(primaryLearningModel, fallbackLearningModel, prompt)
        val phasesArray = json.optJSONArray("phases") ?: JSONArray()
        val phases = (0 until phasesArray.length()).map { idx ->
            val item = phasesArray.getJSONObject(idx)
            LearningPhaseResult(
                weekRange = item.optString("weekRange", "Phase ${idx + 1}"),
                phaseTitle = item.optString("phaseTitle", "Core Mastery"),
                focusSummary = item.optString("focusSummary", ""),
                topics = item.optJSONArray("topics").toStringList(),
                capstoneProject = item.optString("capstoneProject", ""),
                resources = item.optJSONArray("resources").toStringList()
            )
        }
        return LearningPathResult(
            pathTitle = json.optString("pathTitle", "$targetSkillOrRole Roadmap"),
            overview = json.optString("overview", ""),
            readinessBoost = json.optInt("readinessBoost", 88).coerceIn(0, 100),
            phases = phases
        )
    }

    // --- 7. AI Interview Preparation Assistant (Multi-turn Streaming Chat & Question Bank) ---
    suspend fun streamInterviewTurn(
        targetRole: String,
        interviewType: String,
        difficulty: String,
        history: List<InterviewChatMessage>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = buildList {
            add(
                content("user") {
                    text(
                        "Conduct a realistic $difficulty $interviewType mock interview for a $targetRole position. " +
                            "After each candidate answer, give brief, high-signal coaching feedback (Strength, Improvement, Score /10) " +
                            "and then ask one focused follow-up or next interview question. Keep responses crisp and encouraging."
                    )
                }
            )
            add(
                content("model") {
                    text(
                        "Understood! I'm ready to run your $difficulty $interviewType mock interview for $targetRole. " +
                            "Let's begin."
                    )
                }
            )
            history.forEach { msg ->
                add(content(if (msg.fromUser) "user" else "model") { text(msg.text) })
            }
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamInterviewQuestionBank(
        targetRole: String,
        interviewType: String,
        difficulty: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Generate a high-yield $difficulty $interviewType interview prep sheet for a college student targeting $targetRole.
            Include:
            - 5 frequently asked interview questions
            - For each question: what interviewers look for + a concise winning answer structure (STAR or technical rubric)
            - 3 common pitfalls to avoid
        """.trimIndent()

        return runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun JSONArray?.toStringList(): List<String> = toNonBlankStringList(this)

    companion object {
        internal fun parseCareerRecommendationJson(rawJson: String): CareerRecommendationSuite {
            if (rawJson.isBlank()) {
                throw IllegalStateException("Gemini returned an empty career recommendation payload.")
            }
            return parseCareerRecommendationSuite(JSONObject(rawJson))
        }

        internal fun parseCareerRecommendationSuite(json: JSONObject): CareerRecommendationSuite {
            val array = json.optJSONArray("recommendations")
                ?: throw IllegalStateException("Gemini response is missing career recommendations.")

            val tracks = (0 until array.length()).mapNotNull { idx ->
                val item = array.optJSONObject(idx) ?: return@mapNotNull null
                val title = item.optString("roleTitle", "").trim()
                if (title.isBlank()) return@mapNotNull null

                val criteriaArray = item.optJSONArray("criteriaBreakdown") ?: JSONArray()
                val criteria = (0 until criteriaArray.length()).mapNotNull { cIdx ->
                    val cObj = criteriaArray.optJSONObject(cIdx) ?: return@mapNotNull null
                    val name = cObj.optString("criterion", "").trim()
                    if (name.isBlank()) return@mapNotNull null
                    SuitabilityCriterion(
                        criterion = name,
                        score = cObj.optInt("score", 75).coerceIn(0, 100),
                        reason = cObj.optString("reason", "").trim()
                    )
                }

                val roadmapArray = item.optJSONArray("roadmap3Month") ?: JSONArray()
                val roadmap = (0 until roadmapArray.length()).mapNotNull { mIdx ->
                    val mObj = roadmapArray.optJSONObject(mIdx) ?: return@mapNotNull null
                    val label = mObj.optString("monthLabel", "Month ${mIdx + 1}").trim()
                    val theme = mObj.optString("focusTheme", "").trim()
                    val milestones = toNonBlankStringList(mObj.optJSONArray("milestones"))
                    val deliverable = mObj.optString("deliverable", "").trim()
                    if (theme.isBlank() && milestones.isEmpty()) return@mapNotNull null
                    CareerRoadmapMonth(
                        monthLabel = label.ifBlank { "Month ${mIdx + 1}" },
                        focusTheme = theme.ifBlank { "Focused Skill Building" },
                        milestones = milestones,
                        deliverable = deliverable
                    )
                }.take(3)

                CareerTrackResult(
                    roleTitle = title,
                    matchScore = item.optInt("matchScore", 75).coerceIn(0, 100),
                    salaryRange = item.optString("salaryRange", "Market Competitive").trim(),
                    growthOutlook = item.optString("growthOutlook", "Steady Demand").trim(),
                    rationale = item.optString("rationale", "").trim(),
                    criteriaBreakdown = criteria,
                    alignedSkills = toNonBlankStringList(item.optJSONArray("alignedSkills")),
                    missingSkills = toNonBlankStringList(item.optJSONArray("missingSkills")),
                    recommendedCourses = toNonBlankStringList(item.optJSONArray("recommendedCourses")),
                    practicalProjects = toNonBlankStringList(item.optJSONArray("practicalProjects")),
                    roadmap3Month = roadmap
                )
            }.sortedByDescending { it.matchScore }.take(5)

            if (tracks.isEmpty()) {
                throw IllegalStateException("Gemini did not return any valid career recommendations.")
            }

            return CareerRecommendationSuite(
                executiveSummary = json.optString(
                    "executiveSummary",
                    "Personalized top career tracks analyzed against your qualification, technical and soft skills, interests, and goals."
                ).trim(),
                scoringMethodology = json.optString(
                    "scoringMethodology",
                    "Weighted rubric: Technical Fit (35%), Interest & Goal Fit (25%), Academic & Experience Readiness (20%), Soft Skills & Environment Fit (20%)."
                ).trim(),
                recommendations = tracks
            )
        }

        private fun toNonBlankStringList(array: JSONArray?): List<String> {
            if (array == null) return emptyList()
            return (0 until array.length()).mapNotNull { idx ->
                array.optString(idx)?.trim()?.takeIf { it.isNotBlank() }
            }
        }
    }
}

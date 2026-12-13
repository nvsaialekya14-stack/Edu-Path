package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AiModuleType
import com.example.data.model.AiReport
import com.example.data.model.ManagedStudent
import com.example.data.model.StudentProfile
import com.example.data.model.StudentStatus
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class EduPathRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudents(userId: String): Flow<List<ManagedStudent>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/students"
        emitAll(
            db.collection("users").document(userId).collection("students")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ManagedStudent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.gpa }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAiReports(userId: String): Flow<List<AiReport>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/ai_reports"
        emitAll(
            db.collection("users").document(userId).collection("ai_reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialData(
        userId: String,
        displayName: String?,
        email: String?,
        registrationDraft: com.example.data.model.StudentRegistrationDraft? = null
    ): Result<Unit> {
        val profilePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val profileRef = db.collection("users").document(uid)
            val existingProfile = profileRef.get().await()

            if (!existingProfile.exists()) {
                val safeName = registrationDraft?.fullName?.trim()?.take(80)?.ifBlank { null }
                    ?: displayName?.trim()?.take(80)?.ifBlank { null }
                    ?: "Aarav Sharma"
                val safeEmail = email?.trim()?.take(120).orEmpty()
                val safeUniv = registrationDraft?.university?.trim()?.take(120)?.ifBlank { null }
                    ?: "Pacific Institute of Technology"
                val safeMajor = registrationDraft?.major?.trim()?.take(100)?.ifBlank { null }
                    ?: "B.S. Computer Science & AI"
                val safeYear = registrationDraft?.academicYear?.trim()?.take(40)?.ifBlank { null }
                    ?: "Junior (Year 3)"
                val safeGpa = (registrationDraft?.gpa ?: 3.78).coerceIn(0.0, 4.0)
                val safeAttendance = (registrationDraft?.attendancePercent ?: 94).coerceIn(0, 100)
                val safeGoal = registrationDraft?.careerGoal?.trim()?.take(120)?.ifBlank { null }
                    ?: "Machine Learning Software Engineer"
                val safeSkills = registrationDraft?.skills
                    ?.map { it.trim() }?.filter { it.isNotBlank() }?.take(20)
                    ?.takeIf { it.isNotEmpty() }
                    ?: listOf("Kotlin", "Python", "Algorithms", "SQL", "Machine Learning", "System Design")
                val gpas = listOf(
                    (safeGpa - 0.32).coerceIn(2.0, 4.0),
                    (safeGpa - 0.20).coerceIn(2.0, 4.0),
                    (safeGpa - 0.11).coerceIn(2.0, 4.0),
                    (safeGpa - 0.04).coerceIn(2.0, 4.0),
                    safeGpa
                )

                val profilePayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("fullName", safeName)
                    if (safeEmail.isNotBlank()) put("email", safeEmail)
                    put("university", safeUniv)
                    put("major", safeMajor)
                    put("academicYear", safeYear)
                    put("gpa", safeGpa)
                    put("attendancePercent", safeAttendance)
                    put("creditsCompleted", 92)
                    put("creditsTotal", 120)
                    put("careerGoal", safeGoal)
                    put("skills", safeSkills)
                    put("semesterGpas", gpas)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                profileRef.set(profilePayload).await()

                // Seed realistic initial cohort for Smart Student Management
                val studentsCollection = profileRef.collection("students")
                val existingStudents = studentsCollection.limit(1).get().await()
                if (existingStudents.isEmpty) {
                    val sampleCohort = listOf(
                        mapOf(
                            "userId" to uid,
                            "name" to "Elena Vance",
                            "studentCode" to "EDU-2026-104",
                            "department" to "Computer Science",
                            "yearLevel" to "Senior",
                            "gpa" to 3.92,
                            "attendance" to 97,
                            "status" to StudentStatus.EXCELLING.name,
                            "advisorNotes" to "Lead undergraduate researcher in Distributed Systems lab; strong MS/PhD candidate.",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        mapOf(
                            "userId" to uid,
                            "name" to "Marcus Chen",
                            "studentCode" to "EDU-2026-218",
                            "department" to "Data Science",
                            "yearLevel" to "Junior",
                            "gpa" to 3.64,
                            "attendance" to 91,
                            "status" to StudentStatus.ON_TRACK.name,
                            "advisorNotes" to "Completed summer analytics internship; preparing technical portfolio.",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        mapOf(
                            "userId" to uid,
                            "name" to "Priya Patel",
                            "studentCode" to "EDU-2026-309",
                            "department" to "Electrical Engineering",
                            "yearLevel" to "Sophomore",
                            "gpa" to 3.85,
                            "attendance" to 95,
                            "status" to StudentStatus.EXCELLING.name,
                            "advisorNotes" to "Dean's List honoree; robotics club hardware lead.",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        mapOf(
                            "userId" to uid,
                            "name" to "Devon Brooks",
                            "studentCode" to "EDU-2026-412",
                            "department" to "Information Systems",
                            "yearLevel" to "Freshman",
                            "gpa" to 2.58,
                            "attendance" to 74,
                            "status" to StudentStatus.AT_RISK.name,
                            "advisorNotes" to "Recommended peer tutoring for Calculus II and weekly attendance check-in.",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        mapOf(
                            "userId" to uid,
                            "name" to "Sofia Alvarez",
                            "studentCode" to "EDU-2026-527",
                            "department" to "Biomedical Engineering",
                            "yearLevel" to "Junior",
                            "gpa" to 3.48,
                            "attendance" to 89,
                            "status" to StudentStatus.ON_TRACK.name,
                            "advisorNotes" to "Balancing wet-lab assistantship with pre-med electives steadily.",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val batch = db.batch()
                    sampleCohort.forEach { payload ->
                        batch.set(studentsCollection.document(), payload)
                    }
                    batch.commit().await()
                }
            } else if (registrationDraft != null) {
                // Returning Google user who completed the Student Registration form: update their Firestore profile
                val updates = buildMap<String, Any> {
                    registrationDraft.fullName.trim().take(80).takeIf { it.isNotBlank() }?.let { put("fullName", it) }
                    registrationDraft.university.trim().take(120).takeIf { it.isNotBlank() }?.let { put("university", it) }
                    registrationDraft.major.trim().take(100).takeIf { it.isNotBlank() }?.let { put("major", it) }
                    registrationDraft.academicYear.trim().take(40).takeIf { it.isNotBlank() }?.let { put("academicYear", it) }
                    put("gpa", registrationDraft.gpa.coerceIn(0.0, 4.0))
                    put("attendancePercent", registrationDraft.attendancePercent.coerceIn(0, 100))
                    put("careerGoal", registrationDraft.careerGoal.trim().take(120))
                    val safeSkills = registrationDraft.skills.map { it.trim() }.filter { it.isNotBlank() }.take(20)
                    if (safeSkills.isNotEmpty()) put("skills", safeSkills)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                profileRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    suspend fun recordSemesterGpa(existingGpas: List<Double>, newGpa: Double): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val clamped = newGpa.coerceIn(0.0, 4.0)
            val updatedList = (existingGpas + clamped).takeLast(12)
            val updatedCumulative = updatedList.average()
            db.collection("users").document(uid).update(
                mapOf(
                    "semesterGpas" to updatedList,
                    "gpa" to updatedCumulative,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        fullName: String,
        university: String,
        major: String,
        academicYear: String,
        gpa: Double,
        attendancePercent: Int,
        creditsCompleted: Int,
        creditsTotal: Int,
        careerGoal: String,
        skills: List<String>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = fullName.trim().take(80)
            val trimmedUniv = university.trim().take(120)
            val trimmedMajor = major.trim().take(100)
            val trimmedYear = academicYear.trim().take(40)
            require(trimmedName.isNotBlank()) { "Full name is required." }
            require(trimmedUniv.isNotBlank()) { "University is required." }
            require(trimmedMajor.isNotBlank()) { "Major is required." }
            require(trimmedYear.isNotBlank()) { "Academic year is required." }

            val safeGpa = gpa.coerceIn(0.0, 4.0)
            val safeAttendance = attendancePercent.coerceIn(0, 100)
            val safeCompleted = creditsCompleted.coerceIn(0, 250)
            val safeTotal = creditsTotal.coerceIn(1, 250)
            val safeGoal = careerGoal.trim().take(120)
            val safeSkills = skills.map { it.trim() }.filter { it.isNotBlank() }.take(20)

            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to trimmedName,
                    "university" to trimmedUniv,
                    "major" to trimmedMajor,
                    "academicYear" to trimmedYear,
                    "gpa" to safeGpa,
                    "attendancePercent" to safeAttendance,
                    "creditsCompleted" to safeCompleted,
                    "creditsTotal" to safeTotal,
                    "careerGoal" to safeGoal,
                    "skills" to safeSkills,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudent(
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("students").document()
            path = docRef.path

            val safeName = name.trim().take(80)
            val safeCode = studentCode.trim().take(30)
            val safeDept = department.trim().take(80)
            val safeYear = yearLevel.trim().take(40)
            require(safeName.isNotBlank()) { "Student name is required." }
            require(safeCode.isNotBlank()) { "Student ID code is required." }
            require(safeDept.isNotBlank()) { "Department is required." }
            require(safeYear.isNotBlank()) { "Year level is required." }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("name", safeName)
                put("studentCode", safeCode)
                put("department", safeDept)
                put("yearLevel", safeYear)
                put("gpa", gpa.coerceIn(0.0, 4.0))
                put("attendance", attendance.coerceIn(0, 100))
                put("status", status.name)
                val notes = advisorNotes.trim().take(400)
                if (notes.isNotEmpty()) put("advisorNotes", notes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudent(
        studentId: String,
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            require(studentId.isNotBlank()) { "Student ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            path = docRef.path

            val safeName = name.trim().take(80)
            val safeCode = studentCode.trim().take(30)
            val safeDept = department.trim().take(80)
            val safeYear = yearLevel.trim().take(40)
            require(safeName.isNotBlank()) { "Student name is required." }
            require(safeCode.isNotBlank()) { "Student ID code is required." }
            require(safeDept.isNotBlank()) { "Department is required." }
            require(safeYear.isNotBlank()) { "Year level is required." }

            docRef.update(
                mapOf(
                    "name" to safeName,
                    "studentCode" to safeCode,
                    "department" to safeDept,
                    "yearLevel" to safeYear,
                    "gpa" to gpa.coerceIn(0.0, 4.0),
                    "attendance" to attendance.coerceIn(0, 100),
                    "status" to status.name,
                    "advisorNotes" to advisorNotes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            require(studentId.isNotBlank()) { "Student ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiReport(
        moduleType: AiModuleType,
        title: String,
        summary: String,
        content: String,
        score: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ai_reports").document()
            path = docRef.path

            val safeTitle = title.trim().take(140).ifBlank { moduleType.label }
            val safeSummary = summary.trim().take(400).ifBlank { "Saved AI intelligence report." }
            val safeContent = content.trim().take(12000).ifBlank { safeSummary }

            val payload = mapOf(
                "userId" to uid,
                "moduleType" to moduleType.name,
                "title" to safeTitle,
                "summary" to safeSummary,
                "content" to safeContent,
                "score" to score.coerceIn(0, 100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiReport(reportId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "Report ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("ai_reports").document(reportId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

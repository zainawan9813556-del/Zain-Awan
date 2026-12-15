package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.HomeworkCompletion
import com.example.data.model.SchoolNotice
import com.example.data.model.StudentRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SchoolRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "zainawan9813556@gmail.com"
        val SCHOOL_CLASSES = listOf("Grade 10-A", "Grade 9-A", "Grade 8-A", "Grade 7-A", "Grade 6-A")
        val SCHOOL_SUBJECTS = listOf("Mathematics", "English", "Urdu", "Physics", "Computer Science", "Islamiat", "Pakistan Studies")
        val EXAM_TERMS = listOf("Mid-Term 2026", "Monthly Test Dec 2026", "First Term 2026")
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
        if (uid.isBlank() || !isBootstrappedAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudents(role: UserRole, uid: String): Flow<List<StudentRecord>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = when {
            role == UserRole.ADMIN && isBootstrappedAdmin() -> db.collection("students")
            role == UserRole.ADMIN -> db.collection("students").whereArrayContains("adminUids", uid)
            role == UserRole.TEACHER -> db.collection("students").whereArrayContains("teacherUids", uid)
            role == UserRole.PARENT -> db.collection("students").whereEqualTo("parentUid", uid)
            else -> db.collection("students").whereEqualTo("studentUid", uid)
        }
        return query.snapshots()
            .map { it.toObjects(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "students")
    }

    fun observeAttendance(role: UserRole, uid: String): Flow<List<AttendanceRecord>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = when {
            role == UserRole.ADMIN && isBootstrappedAdmin() -> db.collection("attendance")
            role == UserRole.ADMIN -> db.collection("attendance").whereArrayContains("adminUids", uid)
            role == UserRole.TEACHER -> db.collection("attendance").whereArrayContains("teacherUids", uid)
            role == UserRole.PARENT -> db.collection("attendance").whereEqualTo("parentUid", uid)
            else -> db.collection("attendance").whereEqualTo("studentUid", uid)
        }
        return query.snapshots()
            .map { it.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "attendance")
    }

    fun observeExamResults(role: UserRole, uid: String): Flow<List<ExamResult>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = when {
            role == UserRole.ADMIN && isBootstrappedAdmin() -> db.collection("exam_results")
            role == UserRole.ADMIN -> db.collection("exam_results").whereArrayContains("adminUids", uid)
            role == UserRole.TEACHER -> db.collection("exam_results").whereArrayContains("teacherUids", uid)
            role == UserRole.PARENT -> db.collection("exam_results").whereEqualTo("parentUid", uid)
            else -> db.collection("exam_results").whereEqualTo("studentUid", uid)
        }
        return query.snapshots()
            .map { it.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "exam_results")
    }

    fun observeHomework(role: UserRole, uid: String): Flow<List<HomeworkAssignment>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = when {
            role == UserRole.ADMIN && isBootstrappedAdmin() -> db.collection("homework")
            role == UserRole.ADMIN -> db.collection("homework").whereArrayContains("adminUids", uid)
            else -> db.collection("homework").whereArrayContains("viewerUids", uid)
        }
        return query.snapshots()
            .map { it.toObjects(HomeworkAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "homework")
    }

    fun observeHomeworkCompletions(uid: String): Flow<Map<String, Boolean>> {
        if (uid.isBlank()) return flowOf(emptyMap())
        val path = "users/$uid/homework_completions"
        return db.collection("users").document(uid).collection("homework_completions")
            .snapshots()
            .map { snap ->
                snap.toObjects(HomeworkCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associate { it.homeworkId to it.completed }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeFeeRecords(role: UserRole, uid: String): Flow<List<FeeRecord>> {
        if (uid.isBlank() || role == UserRole.TEACHER) return flowOf(emptyList())
        val query = when {
            role == UserRole.ADMIN && isBootstrappedAdmin() -> db.collection("fee_records")
            role == UserRole.ADMIN -> db.collection("fee_records").whereArrayContains("adminUids", uid)
            role == UserRole.PARENT -> db.collection("fee_records").whereEqualTo("parentUid", uid)
            else -> db.collection("fee_records").whereEqualTo("studentUid", uid)
        }
        return query.snapshots()
            .map { it.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "fee_records")
    }

    fun observeNotices(role: UserRole, uid: String): Flow<List<SchoolNotice>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = when {
            role == UserRole.ADMIN && isBootstrappedAdmin() -> db.collection("notices")
            role == UserRole.ADMIN -> db.collection("notices").whereArrayContains("adminUids", uid)
            else -> db.collection("notices").whereArrayContains("viewerUids", uid)
        }
        return query.snapshots()
            .map { it.toObjects(SchoolNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "notices")
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        preferredRole: UserRole?,
        languageCode: String
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)!!
                Result.success(existing)
            } else {
                val isAdminUser = isBootstrappedAdmin()
                val resolvedRole = when {
                    isAdminUser -> UserRole.ADMIN
                    preferredRole == UserRole.PARENT -> UserRole.PARENT
                    else -> UserRole.STUDENT
                }
                val safeName = displayName.trim().ifBlank { "School Member" }.take(100)
                val payload = mapOf(
                    "uid" to activeUid,
                    "email" to email.trim().take(150),
                    "displayName" to safeName,
                    "role" to resolvedRole.key,
                    "assignedClasses" to if (isAdminUser) SCHOOL_CLASSES else emptyList<String>(),
                    "linkedStudentIds" to emptyList<String>(),
                    "preferredLanguage" to if (languageCode == "ur") "ur" else "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                if (isAdminUser) {
                    db.collection("admins").document(activeUid).set(
                        mapOf(
                            "uid" to activeUid,
                            "email" to email.trim().take(150),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val created = docRef.get().await().toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(
                    id = activeUid,
                    uid = activeUid,
                    email = email,
                    displayName = safeName,
                    role = resolvedRole.key
                )
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguagePreference(languageCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to if (languageCode == "ur") "ur" else "en",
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

    suspend fun updateUserRole(targetUid: String, newRole: UserRole, targetEmail: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "Target UID cannot be blank" }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to newRole.key,
                    "assignedClasses" to if (newRole == UserRole.TEACHER || newRole == UserRole.ADMIN) SCHOOL_CLASSES else emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newRole == UserRole.ADMIN && targetEmail.isNotBlank()) {
                db.collection("admins").document(targetUid).set(
                    mapOf(
                        "uid" to targetUid,
                        "email" to targetEmail.take(150),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun admitOrSaveStudent(
        existingId: String?,
        rollNumber: String,
        fullName: String,
        fullNameUrdu: String,
        fatherName: String,
        className: String,
        section: String,
        admissionDate: String,
        guardianPhone: String,
        address: String,
        status: String,
        asSelfPendingRequest: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("students").document()
        } else {
            db.collection("students").document(existingId)
        }
        return try {
            val activeUid = requireUserId()
            val cleanRoll = rollNumber.trim().take(30)
            val cleanName = fullName.trim().take(100)
            val cleanFather = fatherName.trim().take(100)
            val cleanPhone = guardianPhone.trim().take(25)
            require(cleanRoll.length >= 2) { "Roll number must be at least 2 characters" }
            require(cleanName.length >= 2) { "Student name must be at least 2 characters" }
            require(cleanFather.length >= 2) { "Father name must be at least 2 characters" }
            require(cleanPhone.length >= 5) { "Guardian phone must be at least 5 characters" }

            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "rollNumber" to cleanRoll,
                    "fullName" to cleanName,
                    "fullNameUrdu" to fullNameUrdu.trim().take(100),
                    "fatherName" to cleanFather,
                    "className" to className.trim().ifBlank { "Grade 10-A" }.take(40),
                    "section" to section.trim().ifBlank { "A" }.take(10),
                    "admissionDate" to admissionDate.trim().ifBlank { "2026-12-15" }.take(30),
                    "guardianPhone" to cleanPhone,
                    "address" to address.trim().take(200),
                    "status" to if (asSelfPendingRequest) "pending" else status.takeIf { it in listOf("active", "pending", "inactive") } ?: "active",
                    "studentUid" to if (asSelfPendingRequest) activeUid else "",
                    "parentUid" to "",
                    "teacherUids" to if (asSelfPendingRequest) emptyList<String>() else listOf(activeUid),
                    "adminUids" to if (asSelfPendingRequest) emptyList<String>() else listOf(activeUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "rollNumber" to cleanRoll,
                    "fullName" to cleanName,
                    "fullNameUrdu" to fullNameUrdu.trim().take(100),
                    "fatherName" to cleanFather,
                    "className" to className.trim().ifBlank { "Grade 10-A" }.take(40),
                    "section" to section.trim().ifBlank { "A" }.take(10),
                    "admissionDate" to admissionDate.trim().ifBlank { "2026-12-15" }.take(30),
                    "guardianPhone" to cleanPhone,
                    "address" to address.trim().take(200),
                    "status" to (status.takeIf { it in listOf("active", "pending", "inactive") } ?: "active"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        val path = "students/$studentId"
        return try {
            requireUserId()
            require(studentId.isNotBlank())
            db.collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markStudentAttendance(
        student: StudentRecord,
        date: String,
        status: String,
        remarks: String,
        markedByName: String
    ): Result<Unit> {
        val safeDate = date.trim().take(20)
        val docId = "${safeDate.replace(Regex("[^a-zA-Z0-9_\\-]"), "-")}_${student.id}"
        val docRef = db.collection("attendance").document(docId)
        return try {
            val uid = requireUserId()
            val validStatus = status.takeIf { it in listOf("present", "absent", "leave") } ?: "present"
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "status" to validStatus,
                        "remarks" to remarks.trim().take(200),
                        "markedByUid" to uid,
                        "markedByName" to markedByName.trim().ifBlank { "Teacher" }.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val teacherList = (student.teacherUids + uid).distinct().take(15)
                val adminList = (student.adminUids + uid).distinct().take(10)
                docRef.set(
                    mapOf(
                        "studentId" to student.id,
                        "studentName" to student.fullName.take(100),
                        "rollNumber" to student.rollNumber.take(30),
                        "className" to student.className.take(40),
                        "date" to safeDate,
                        "status" to validStatus,
                        "remarks" to remarks.trim().take(200),
                        "markedByUid" to uid,
                        "markedByName" to markedByName.trim().ifBlank { "Teacher" }.take(100),
                        "studentUid" to student.studentUid,
                        "parentUid" to student.parentUid,
                        "teacherUids" to teacherList,
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExamResult(
        existingId: String?,
        student: StudentRecord,
        examTerm: String,
        subject: String,
        obtainedMarks: Int,
        totalMarks: Int,
        remarks: String
    ): Result<Unit> {
        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("exam_results").document()
        } else {
            db.collection("exam_results").document(existingId)
        }
        return try {
            val uid = requireUserId()
            val safeTotal = totalMarks.coerceIn(1, 1000)
            val safeObtained = obtainedMarks.coerceIn(0, safeTotal)
            val pct = (safeObtained * 100.0) / safeTotal
            val grade = when {
                pct >= 90 -> "A+"
                pct >= 80 -> "A"
                pct >= 70 -> "B"
                pct >= 60 -> "C"
                pct >= 50 -> "D"
                else -> "F"
            }
            if (existingId.isNullOrBlank()) {
                val teacherList = (student.teacherUids + uid).distinct().take(15)
                val adminList = (student.adminUids + uid).distinct().take(10)
                docRef.set(
                    mapOf(
                        "studentId" to student.id,
                        "studentName" to student.fullName.take(100),
                        "rollNumber" to student.rollNumber.take(30),
                        "className" to student.className.take(40),
                        "examTerm" to examTerm.trim().ifBlank { "Mid-Term 2026" }.take(60),
                        "subject" to subject.trim().ifBlank { "Mathematics" }.take(60),
                        "obtainedMarks" to safeObtained,
                        "totalMarks" to safeTotal,
                        "grade" to grade,
                        "remarks" to remarks.trim().take(200),
                        "teacherUid" to uid,
                        "studentUid" to student.studentUid,
                        "parentUid" to student.parentUid,
                        "teacherUids" to teacherList,
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "obtainedMarks" to safeObtained,
                        "totalMarks" to safeTotal,
                        "grade" to grade,
                        "remarks" to remarks.trim().take(200),
                        "teacherUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveHomework(
        existingId: String?,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String,
        teacherName: String,
        classStudents: List<StudentRecord>
    ): Result<Unit> {
        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("homework").document()
        } else {
            db.collection("homework").document(existingId)
        }
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanDesc = description.trim().take(1000)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters" }
            require(cleanDesc.length >= 2) { "Description must be at least 2 characters" }

            val viewerSet = buildSet {
                add(uid)
                classStudents.forEach { st ->
                    if (st.studentUid.isNotBlank()) add(st.studentUid)
                    if (st.parentUid.isNotBlank()) add(st.parentUid)
                    addAll(st.teacherUids)
                }
            }.toList().take(50)

            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "className" to className.trim().ifBlank { "Grade 10-A" }.take(40),
                        "subject" to subject.trim().ifBlank { "Mathematics" }.take(60),
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "dueDate" to dueDate.trim().ifBlank { "2026-12-20" }.take(30),
                        "teacherUid" to uid,
                        "teacherName" to teacherName.trim().ifBlank { "Faculty" }.take(100),
                        "status" to "active",
                        "viewerUids" to viewerSet,
                        "adminUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "className" to className.trim().ifBlank { "Grade 10-A" }.take(40),
                        "subject" to subject.trim().ifBlank { "Mathematics" }.take(60),
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "dueDate" to dueDate.trim().ifBlank { "2026-12-20" }.take(30),
                        "viewerUids" to viewerSet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homeworkId: String): Result<Unit> {
        val path = "homework/$homeworkId"
        return try {
            requireUserId()
            db.collection("homework").document(homeworkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHomeworkCompletion(homeworkId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("homework_completions").document(homeworkId)
        return try {
            docRef.set(
                mapOf(
                    "homeworkId" to homeworkId,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createFeeChallan(
        student: StudentRecord,
        monthLabel: String,
        challanNo: String,
        amountPkr: Int,
        dueDate: String
    ): Result<Unit> {
        val docRef = db.collection("fee_records").document()
        return try {
            val uid = requireUserId()
            val safeAmount = amountPkr.coerceIn(1, 500000)
            val adminList = (student.adminUids + uid).distinct().take(10)
            docRef.set(
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.fullName.take(100),
                    "rollNumber" to student.rollNumber.take(30),
                    "className" to student.className.take(40),
                    "monthLabel" to monthLabel.trim().ifBlank { "December 2026" }.take(40),
                    "challanNo" to challanNo.trim().ifBlank { "CH-2026-NEW" }.take(40),
                    "amountPkr" to safeAmount,
                    "paidAmountPkr" to 0,
                    "dueDate" to dueDate.trim().ifBlank { "2026-12-25" }.take(30),
                    "status" to "unpaid",
                    "paidDate" to "",
                    "studentUid" to student.studentUid,
                    "parentUid" to student.parentUid,
                    "adminUids" to adminList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateFeePaymentStatus(
        fee: FeeRecord,
        newStatus: String,
        paidAmountPkr: Int,
        paidDate: String
    ): Result<Unit> {
        val docRef = db.collection("fee_records").document(fee.id)
        return try {
            requireUserId()
            val validStatus = newStatus.takeIf { it in listOf("paid", "unpaid", "partial") } ?: "paid"
            val clampedPaid = when (validStatus) {
                "paid" -> fee.amountPkr
                "unpaid" -> 0
                else -> paidAmountPkr.coerceIn(0, fee.amountPkr)
            }
            docRef.update(
                mapOf(
                    "status" to validStatus,
                    "paidAmountPkr" to clampedPaid,
                    "paidDate" to if (validStatus == "unpaid") "" else paidDate.trim().ifBlank { "2026-12-15" }.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishNotice(
        title: String,
        titleUrdu: String,
        body: String,
        bodyUrdu: String,
        category: String,
        audience: String,
        publishedBy: String,
        pinned: Boolean,
        knownStudents: List<StudentRecord>
    ): Result<Unit> {
        val docRef = db.collection("notices").document()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanBody = body.trim().take(2000)
            require(cleanTitle.length >= 2) { "Notice title is required" }
            require(cleanBody.length >= 2) { "Notice body is required" }

            val viewerSet = buildSet {
                add(uid)
                knownStudents.forEach { st ->
                    if (st.studentUid.isNotBlank()) add(st.studentUid)
                    if (st.parentUid.isNotBlank()) add(st.parentUid)
                    addAll(st.teacherUids)
                }
            }.toList().take(50)

            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "titleUrdu" to titleUrdu.trim().take(120),
                    "body" to cleanBody,
                    "bodyUrdu" to bodyUrdu.trim().take(2000),
                    "category" to (category.takeIf { it in listOf("urgent", "academic", "event", "holiday") } ?: "academic"),
                    "audience" to (audience.takeIf { it in listOf("all", "students", "parents", "teachers") } ?: "all"),
                    "publishedBy" to publishedBy.trim().ifBlank { "Principal Office" }.take(100),
                    "authorUid" to uid,
                    "pinned" to (pinned && isBootstrappedAdmin()),
                    "viewerUids" to viewerSet,
                    "adminUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireUserId()
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun hasSeededStudents(): Boolean {
        return try {
            requireUserId()
            val snap = db.collection("students").limit(1).get().await()
            !snap.isEmpty
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun seedSampleSchoolData(adminName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val teacherList = listOf(uid)
            val adminList = listOf(uid)
            val viewerList = listOf(uid)

            val sampleStudents = listOf(
                mapOf(
                    "id" to "stu_hamza_101",
                    "rollNumber" to "MAJSS-101",
                    "fullName" to "Hamza Ali",
                    "fullNameUrdu" to "حمزہ علی",
                    "fatherName" to "Tariq Mehmood",
                    "className" to "Grade 10-A",
                    "section" to "A",
                    "admissionDate" to "2024-04-05",
                    "guardianPhone" to "0300-5142289",
                    "address" to "Talagang Road, Chakwal",
                    "status" to "active",
                    "studentUid" to uid,
                    "parentUid" to uid
                ),
                mapOf(
                    "id" to "stu_ayesha_102",
                    "rollNumber" to "MAJSS-102",
                    "fullName" to "Ayesha Siddiqa",
                    "fullNameUrdu" to "عائشہ صدیقہ",
                    "fatherName" to "Khalid Mahmood",
                    "className" to "Grade 10-A",
                    "section" to "A",
                    "admissionDate" to "2024-04-07",
                    "guardianPhone" to "0312-4489012",
                    "address" to "Bhoun Road, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                ),
                mapOf(
                    "id" to "stu_usman_103",
                    "rollNumber" to "MAJSS-103",
                    "fullName" to "Usman Ghani",
                    "fullNameUrdu" to "عثمان غنی",
                    "fatherName" to "Abdul Rauf",
                    "className" to "Grade 10-A",
                    "section" to "A",
                    "admissionDate" to "2024-04-12",
                    "guardianPhone" to "0333-8910023",
                    "address" to "Sargodha Road, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                ),
                mapOf(
                    "id" to "stu_fatima_201",
                    "rollNumber" to "MAJSS-201",
                    "fullName" to "Fatima Noor",
                    "fullNameUrdu" to "فاطمہ نور",
                    "fatherName" to "Zahid Hussain",
                    "className" to "Grade 9-A",
                    "section" to "A",
                    "admissionDate" to "2025-04-02",
                    "guardianPhone" to "0301-7712340",
                    "address" to "Mohalla Noorpur, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                ),
                mapOf(
                    "id" to "stu_bilal_202",
                    "rollNumber" to "MAJSS-202",
                    "fullName" to "Bilal Ahmed",
                    "fullNameUrdu" to "بلال احمد",
                    "fatherName" to "Sajid Khan",
                    "className" to "Grade 9-A",
                    "section" to "A",
                    "admissionDate" to "2025-04-04",
                    "guardianPhone" to "0345-6120987",
                    "address" to "Chappar Bazaar, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                ),
                mapOf(
                    "id" to "stu_zainab_301",
                    "rollNumber" to "MAJSS-301",
                    "fullName" to "Zainab Bibi",
                    "fullNameUrdu" to "زینب بی بی",
                    "fatherName" to "Waqar Ahmed",
                    "className" to "Grade 8-A",
                    "section" to "A",
                    "admissionDate" to "2025-04-10",
                    "guardianPhone" to "0321-5509112",
                    "address" to "Jhelum Road, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                ),
                mapOf(
                    "id" to "stu_saad_302",
                    "rollNumber" to "MAJSS-302",
                    "fullName" to "Saad Hassan",
                    "fullNameUrdu" to "سعد حسن",
                    "fatherName" to "Imran Qureshi",
                    "className" to "Grade 8-A",
                    "section" to "A",
                    "admissionDate" to "2026-03-18",
                    "guardianPhone" to "0334-9102244",
                    "address" to "Odherwal, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                ),
                mapOf(
                    "id" to "stu_hira_401",
                    "rollNumber" to "MAJSS-401",
                    "fullName" to "Hira Batool",
                    "fullNameUrdu" to "حرا بتول",
                    "fatherName" to "Nasir Mehmood",
                    "className" to "Grade 7-A",
                    "section" to "A",
                    "admissionDate" to "2026-04-01",
                    "guardianPhone" to "0306-4458891",
                    "address" to "Kallar Kahar Road, Chakwal",
                    "status" to "active",
                    "studentUid" to "",
                    "parentUid" to ""
                )
            )

            sampleStudents.forEach { st ->
                val stId = st["id"] as String
                val data = mapOf(
                    "rollNumber" to st["rollNumber"],
                    "fullName" to st["fullName"],
                    "fullNameUrdu" to st["fullNameUrdu"],
                    "fatherName" to st["fatherName"],
                    "className" to st["className"],
                    "section" to st["section"],
                    "admissionDate" to st["admissionDate"],
                    "guardianPhone" to st["guardianPhone"],
                    "address" to st["address"],
                    "status" to st["status"],
                    "studentUid" to st["studentUid"],
                    "parentUid" to st["parentUid"],
                    "teacherUids" to teacherList,
                    "adminUids" to adminList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("students").document(stId), data)
            }

            // Attendance entries for recent dates
            val attendanceSpecs = listOf(
                Triple("2026-12-15", "stu_hamza_101", "present"),
                Triple("2026-12-14", "stu_hamza_101", "present"),
                Triple("2026-12-13", "stu_hamza_101", "leave"),
                Triple("2026-12-12", "stu_hamza_101", "present"),
                Triple("2026-12-15", "stu_ayesha_102", "present"),
                Triple("2026-12-15", "stu_usman_103", "absent"),
                Triple("2026-12-15", "stu_fatima_201", "present"),
                Triple("2026-12-15", "stu_bilal_202", "present"),
                Triple("2026-12-15", "stu_zainab_301", "present"),
                Triple("2026-12-15", "stu_saad_302", "leave"),
                Triple("2026-12-15", "stu_hira_401", "present")
            )
            attendanceSpecs.forEach { (date, stId, stStatus) ->
                val st = sampleStudents.first { it["id"] == stId }
                val attId = "${date}_$stId"
                batch.set(
                    db.collection("attendance").document(attId),
                    mapOf(
                        "studentId" to stId,
                        "studentName" to st["fullName"],
                        "rollNumber" to st["rollNumber"],
                        "className" to st["className"],
                        "date" to date,
                        "status" to stStatus,
                        "remarks" to if (stStatus == "leave") "Parent application approved" else "",
                        "markedByUid" to uid,
                        "markedByName" to adminName.ifBlank { "Ms. Sana Tariq" },
                        "studentUid" to st["studentUid"],
                        "parentUid" to st["parentUid"],
                        "teacherUids" to teacherList,
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Exam results
            data class ResultSeed(val docId: String, val stId: String, val term: String, val subject: String, val obtained: Int, val total: Int, val grade: String, val remarks: String)
            val resultSeeds = listOf(
                ResultSeed("res_hamza_math", "stu_hamza_101", "Mid-Term 2026", "Mathematics", 94, 100, "A+", "Outstanding analytical work"),
                ResultSeed("res_hamza_phy", "stu_hamza_101", "Mid-Term 2026", "Physics", 88, 100, "A", "Strong lab performance"),
                ResultSeed("res_hamza_eng", "stu_hamza_101", "Mid-Term 2026", "English", 85, 100, "A", "Clear essay structure"),
                ResultSeed("res_hamza_urdu", "stu_hamza_101", "Mid-Term 2026", "Urdu", 91, 100, "A+", "بہترین تحریر"),
                ResultSeed("res_hamza_cs", "stu_hamza_101", "Mid-Term 2026", "Computer Science", 72, 75, "A+", "Top in class"),
                ResultSeed("res_ayesha_math", "stu_ayesha_102", "Mid-Term 2026", "Mathematics", 96, 100, "A+", "First position"),
                ResultSeed("res_usman_math", "stu_usman_103", "Mid-Term 2026", "Mathematics", 76, 100, "B", "Consistent effort"),
                ResultSeed("res_fatima_eng", "stu_fatima_201", "Mid-Term 2026", "English", 89, 100, "A", "Very good comprehension"),
                ResultSeed("res_bilal_phy", "stu_bilal_202", "Mid-Term 2026", "Physics", 74, 100, "B", "Good numerical practice")
            )
            resultSeeds.forEach { seed ->
                val st = sampleStudents.first { it["id"] == seed.stId }
                batch.set(
                    db.collection("exam_results").document(seed.docId),
                    mapOf(
                        "studentId" to seed.stId,
                        "studentName" to st["fullName"],
                        "rollNumber" to st["rollNumber"],
                        "className" to st["className"],
                        "examTerm" to seed.term,
                        "subject" to seed.subject,
                        "obtainedMarks" to seed.obtained,
                        "totalMarks" to seed.total,
                        "grade" to seed.grade,
                        "remarks" to seed.remarks,
                        "teacherUid" to uid,
                        "studentUid" to st["studentUid"],
                        "parentUid" to st["parentUid"],
                        "teacherUids" to teacherList,
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Homework assignments
            val hwSeeds = listOf(
                mapOf(
                    "id" to "hw_10a_math",
                    "className" to "Grade 10-A",
                    "subject" to "Mathematics",
                    "title" to "Quadratic Equations Exercise 1.3",
                    "description" to "Solve questions 1 to 12 cleanly in your homework register and verify roots.",
                    "dueDate" to "2026-12-18",
                    "teacherName" to "Prof. Kamran Malik"
                ),
                mapOf(
                    "id" to "hw_10a_urdu",
                    "className" to "Grade 10-A",
                    "subject" to "Urdu",
                    "title" to "مضمون نویسی: قائداعظم کی شخصیت",
                    "description" to "قائداعظم محمد علی جناح کے اصولوں (اتحاد، ایمان، نظم) پر 300 الفاظ کا مضمون تحریر کریں۔",
                    "dueDate" to "2026-12-19",
                    "teacherName" to "Ms. Bushra Nawaz"
                ),
                mapOf(
                    "id" to "hw_10a_phy",
                    "className" to "Grade 10-A",
                    "subject" to "Physics",
                    "title" to "Ch. 12 Geometrical Optics Numericals",
                    "description" to "Complete lens formula problems 12.1 to 12.6 with ray diagrams.",
                    "dueDate" to "2026-12-20",
                    "teacherName" to "Mr. Tariq Mehmood"
                ),
                mapOf(
                    "id" to "hw_9a_cs",
                    "className" to "Grade 9-A",
                    "subject" to "Computer Science",
                    "title" to "Flowchart & Binary Conversion Sheet",
                    "description" to "Draw flowcharts for factorial and prime check algorithms.",
                    "dueDate" to "2026-12-18",
                    "teacherName" to "Ms. Sana Tariq"
                ),
                mapOf(
                    "id" to "hw_8a_eng",
                    "className" to "Grade 8-A",
                    "subject" to "English",
                    "title" to "Active & Passive Voice Worksheet",
                    "description" to "Rewrite the 15 sentences from Unit 6 into passive voice.",
                    "dueDate" to "2026-12-17",
                    "teacherName" to "Mrs. Nadia Aslam"
                )
            )
            hwSeeds.forEach { hw ->
                batch.set(
                    db.collection("homework").document(hw["id"]!!),
                    mapOf(
                        "className" to hw["className"],
                        "subject" to hw["subject"],
                        "title" to hw["title"],
                        "description" to hw["description"],
                        "dueDate" to hw["dueDate"],
                        "teacherUid" to uid,
                        "teacherName" to hw["teacherName"],
                        "status" to "active",
                        "viewerUids" to viewerList,
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Fee records (PKR)
            data class FeeSeed(val docId: String, val stId: String, val month: String, val challan: String, val amount: Int, val paid: Int, val due: String, val status: String, val paidDate: String)
            val feeSeeds = listOf(
                FeeSeed("fee_hamza_nov", "stu_hamza_101", "November 2026", "CH-2026-1101", 6500, 6500, "2026-11-10", "paid", "2026-11-08"),
                FeeSeed("fee_hamza_dec", "stu_hamza_101", "December 2026", "CH-2026-1201", 6500, 0, "2026-12-20", "unpaid", ""),
                FeeSeed("fee_ayesha_dec", "stu_ayesha_102", "December 2026", "CH-2026-1202", 6500, 6500, "2026-12-20", "paid", "2026-12-06"),
                FeeSeed("fee_usman_dec", "stu_usman_103", "December 2026", "CH-2026-1203", 6500, 3500, "2026-12-20", "partial", "2026-12-11"),
                FeeSeed("fee_fatima_dec", "stu_fatima_201", "December 2026", "CH-2026-1204", 5800, 5800, "2026-12-20", "paid", "2026-12-09"),
                FeeSeed("fee_bilal_dec", "stu_bilal_202", "December 2026", "CH-2026-1205", 5800, 0, "2026-12-20", "unpaid", ""),
                FeeSeed("fee_zainab_dec", "stu_zainab_301", "December 2026", "CH-2026-1206", 5200, 5200, "2026-12-20", "paid", "2026-12-05")
            )
            feeSeeds.forEach { f ->
                val st = sampleStudents.first { it["id"] == f.stId }
                batch.set(
                    db.collection("fee_records").document(f.docId),
                    mapOf(
                        "studentId" to f.stId,
                        "studentName" to st["fullName"],
                        "rollNumber" to st["rollNumber"],
                        "className" to st["className"],
                        "monthLabel" to f.month,
                        "challanNo" to f.challan,
                        "amountPkr" to f.amount,
                        "paidAmountPkr" to f.paid,
                        "dueDate" to f.due,
                        "status" to f.status,
                        "paidDate" to f.paidDate,
                        "studentUid" to st["studentUid"],
                        "parentUid" to st["parentUid"],
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // School notices (English + Urdu)
            val noticeSeeds = listOf(
                mapOf(
                    "id" to "notice_winter_break",
                    "title" to "Winter Vacation Schedule 2026",
                    "titleUrdu" to "سردیوں کی تعطیلات کا شیڈول 2026",
                    "body" to "Muhammad Ali Jinnah School System Chakwal will observe Winter Break from December 24, 2026 to January 3, 2027. Classes resume January 4 at 8:30 AM.",
                    "bodyUrdu" to "محمد علی جناح اسکول سسٹم چکوال میں سردیوں کی تعطیلات 24 دسمبر 2026 سے 3 جنوری 2027 تک ہوں گی۔ کلاسز 4 جنوری کو صبح 8:30 بجے شروع ہوں گی۔",
                    "category" to "holiday",
                    "audience" to "all",
                    "publishedBy" to "Principal Office",
                    "pinned" to true
                ),
                mapOf(
                    "id" to "notice_ptm",
                    "title" to "Annual Parent-Teacher Meeting (PTM)",
                    "titleUrdu" to "سالانہ والدین اور اساتذہ میٹنگ",
                    "body" to "Parents of Grade 6 to Grade 10 are invited on Saturday, December 19 (9:00 AM - 1:00 PM) to review Mid-Term 2026 report cards.",
                    "bodyUrdu" to "جماعت ششم تا دہم کے والدین کو ہفتہ 19 دسمبر کو صبح 9:00 تا دوپہر 1:00 بجے مڈ ٹرم نتائج کے جائزے کے لیے مدعو کیا جاتا ہے۔",
                    "category" to "urgent",
                    "audience" to "parents",
                    "publishedBy" to "Academic Coordinator",
                    "pinned" to true
                ),
                mapOf(
                    "id" to "notice_quaid_day",
                    "title" to "Quaid-e-Azam Day Speech & Quiz Competition",
                    "titleUrdu" to "یومِ قائداعظم تقریری و کوئز مقابلہ",
                    "body" to "Inter-house Urdu & English declamation contest will be held in the main auditorium on December 22. Register with your class teacher.",
                    "bodyUrdu" to "22 دسمبر کو مرکزی آڈیٹوریم میں اردو اور انگریزی تقریری مقابلہ منعقد ہوگا۔ اپنے کلاس ٹیچر کے پاس نام درج کروائیں۔",
                    "category" to "event",
                    "audience" to "students",
                    "publishedBy" to "Co-Curricular Committee",
                    "pinned" to false
                ),
                mapOf(
                    "id" to "notice_fee_reminder",
                    "title" to "December Fee Challan Submission Reminder",
                    "titleUrdu" to "دسمبر فیس چالان جمع کرانے کی یاددہانی",
                    "body" to "Kindly clear December 2026 fee challans by December 20 at the school accounts office or designated bank branch.",
                    "bodyUrdu" to "برائے مہربانی دسمبر 2026 کے فیس چالان 20 دسمبر تک اسکول اکاؤنٹس آفس یا مقررہ بینک برانچ میں جمع کروائیں۔",
                    "category" to "academic",
                    "audience" to "parents",
                    "publishedBy" to "Accounts Department",
                    "pinned" to false
                )
            )
            noticeSeeds.forEach { n ->
                batch.set(
                    db.collection("notices").document(n["id"] as String),
                    mapOf(
                        "title" to n["title"],
                        "titleUrdu" to n["titleUrdu"],
                        "body" to n["body"],
                        "bodyUrdu" to n["bodyUrdu"],
                        "category" to n["category"],
                        "audience" to n["audience"],
                        "publishedBy" to n["publishedBy"],
                        "authorUid" to uid,
                        "pinned" to n["pinned"],
                        "viewerUids" to viewerList,
                        "adminUids" to adminList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "sample_seed_batch")
            Result.failure(e)
        }
    }
}

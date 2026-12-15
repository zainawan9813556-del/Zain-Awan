package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val key: String) {
    ADMIN("admin"),
    TEACHER("teacher"),
    STUDENT("student"),
    PARENT("parent");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    URDU("ur");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ENGLISH
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "student",
    val assignedClasses: List<String> = emptyList(),
    val linkedStudentIds: List<String> = emptyList(),
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val rollNumber: String = "",
    val fullName: String = "",
    val fullNameUrdu: String = "",
    val fatherName: String = "",
    val className: String = "",
    val section: String = "",
    val admissionDate: String = "",
    val guardianPhone: String = "",
    val address: String = "",
    val status: String = "active",
    val studentUid: String = "",
    val parentUid: String = "",
    val teacherUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val date: String = "",
    val status: String = "present",
    val remarks: String = "",
    val markedByUid: String = "",
    val markedByName: String = "",
    val studentUid: String = "",
    val parentUid: String = "",
    val teacherUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val examTerm: String = "",
    val subject: String = "",
    val obtainedMarks: Int = 0,
    val totalMarks: Int = 100,
    val grade: String = "A",
    val remarks: String = "",
    val teacherUid: String = "",
    val studentUid: String = "",
    val parentUid: String = "",
    val teacherUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkAssignment(
    @DocumentId val id: String = "",
    val className: String = "",
    val subject: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val status: String = "active",
    val viewerUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkCompletion(
    @DocumentId val id: String = "",
    val homeworkId: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val monthLabel: String = "",
    val challanNo: String = "",
    val amountPkr: Int = 0,
    val paidAmountPkr: Int = 0,
    val dueDate: String = "",
    val status: String = "unpaid",
    val paidDate: String = "",
    val studentUid: String = "",
    val parentUid: String = "",
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleUrdu: String = "",
    val body: String = "",
    val bodyUrdu: String = "",
    val category: String = "academic",
    val audience: String = "all",
    val publishedBy: String = "",
    val authorUid: String = "",
    val pinned: Boolean = false,
    val viewerUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

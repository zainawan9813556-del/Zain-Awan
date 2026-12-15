package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.SchoolRepository
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkAssignment
import com.example.data.model.SchoolNotice
import com.example.data.model.StudentRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.preferences.LanguagePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(
    private val repository: SchoolRepository,
    private val languagePreferences: LanguagePreferences,
    private val currentUserId: String,
    initialPreferredRole: UserRole?
) : ViewModel() {

    private val _selectedPortalRole = MutableStateFlow<UserRole?>(null)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val language: StateFlow<AppLanguage> = languagePreferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.ENGLISH)

    val isBootstrappedAdmin: Boolean = repository.isBootstrappedAdmin()

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("SchoolVM", "Error observing $tag", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("userProfile")

    val registeredRole: StateFlow<UserRole> = userProfile
        .map { state ->
            when (state) {
                is UiState.Success -> UserRole.fromKey(state.data?.role)
                else -> if (isBootstrappedAdmin) UserRole.ADMIN else (initialPreferredRole ?: UserRole.STUDENT)
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            if (isBootstrappedAdmin) UserRole.ADMIN else (initialPreferredRole ?: UserRole.STUDENT)
        )

    // Bootstrapped Admin can switch active portal view to evaluate Student, Parent, Teacher, and Admin experiences
    val activeRole: StateFlow<UserRole> = combine(registeredRole, _selectedPortalRole) { regRole, overrideRole ->
        if (regRole == UserRole.ADMIN && overrideRole != null) overrideRole else regRole
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        if (isBootstrappedAdmin) UserRole.ADMIN else (initialPreferredRole ?: UserRole.STUDENT)
    )

    val studentsState: StateFlow<UiState<List<StudentRecord>>> =
        activeRole.flatMapLatest { role ->
            repository.observeStudents(role, currentUserId)
        }.asUiState("students")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        activeRole.flatMapLatest { role ->
            repository.observeAttendance(role, currentUserId)
        }.asUiState("attendance")

    val examResultsState: StateFlow<UiState<List<ExamResult>>> =
        activeRole.flatMapLatest { role ->
            repository.observeExamResults(role, currentUserId)
        }.asUiState("examResults")

    val homeworkState: StateFlow<UiState<List<HomeworkAssignment>>> =
        activeRole.flatMapLatest { role ->
            repository.observeHomework(role, currentUserId)
        }.asUiState("homework")

    val homeworkCompletionsState: StateFlow<Map<String, Boolean>> =
        repository.observeHomeworkCompletions(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyMap())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val feeRecordsState: StateFlow<UiState<List<FeeRecord>>> =
        activeRole.flatMapLatest { role ->
            repository.observeFeeRecords(role, currentUserId)
        }.asUiState("feeRecords")

    val noticesState: StateFlow<UiState<List<SchoolNotice>>> =
        activeRole.flatMapLatest { role ->
            repository.observeNotices(role, currentUserId)
        }.asUiState("notices")

    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        activeRole.flatMapLatest { role ->
            if (role == UserRole.ADMIN && isBootstrappedAdmin) {
                repository.observeAllUsers(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.asUiState("allUsers")

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                val res = repository.ensureUserProfile(
                    displayName = user.displayName ?: "School User",
                    email = user.email ?: "",
                    preferredRole = initialPreferredRole,
                    languageCode = language.value.code
                )
                if (res.isSuccess && isBootstrappedAdmin) {
                    if (!repository.hasSeededStudents()) {
                        repository.seedSampleSchoolData(user.displayName ?: "Principal")
                    }
                }
            }
        }
    }

    fun switchPortalRole(role: UserRole) {
        if (registeredRole.value == UserRole.ADMIN) {
            _selectedPortalRole.value = role
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.ENGLISH) AppLanguage.URDU else AppLanguage.ENGLISH
            languagePreferences.setLanguage(next)
            repository.updateLanguagePreference(next.code)
        }
    }

    fun seedSampleData() {
        viewModelScope.launch {
            _isBusy.value = true
            val name = Firebase.auth.currentUser?.displayName ?: "Principal Office"
            val result = repository.seedSampleSchoolData(name)
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Sample data loaded for Muhammad Ali Jinnah School System Chakwal"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to load sample data"
            )
        }
    }

    fun saveStudent(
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
        asSelfPendingRequest: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.admitOrSaveStudent(
                existingId = existingId,
                rollNumber = rollNumber,
                fullName = fullName,
                fullNameUrdu = fullNameUrdu,
                fatherName = fatherName,
                className = className,
                section = section,
                admissionDate = admissionDate,
                guardianPhone = guardianPhone,
                address = address,
                status = status,
                asSelfPendingRequest = asSelfPendingRequest
            )
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Student record saved"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to save student"
            )
        }
    }

    fun deleteStudent(studentId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteStudent(studentId)
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Student record removed"
                else result.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            )
        }
    }

    fun markAttendance(
        student: StudentRecord,
        date: String,
        status: String,
        remarks: String = ""
    ) {
        viewModelScope.launch {
            val markerName = (userProfile.value as? UiState.Success)?.data?.displayName ?: "Faculty"
            val result = repository.markStudentAttendance(student, date, status, remarks, markerName)
            if (result.isFailure) {
                _snackbarEvents.tryEmit(
                    result.exceptionOrNull()?.localizedMessage ?: "Could not mark attendance"
                )
            }
        }
    }

    fun saveExamResult(
        existingId: String?,
        student: StudentRecord,
        examTerm: String,
        subject: String,
        obtainedMarks: Int,
        totalMarks: Int,
        remarks: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveExamResult(
                existingId, student, examTerm, subject, obtainedMarks, totalMarks, remarks
            )
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Exam marks saved"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to save marks"
            )
        }
    }

    fun saveHomework(
        existingId: String?,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val teacherName = (userProfile.value as? UiState.Success)?.data?.displayName ?: "Faculty"
            val allStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val classStudents = allStudents.filter { it.className == className }
            val result = repository.saveHomework(
                existingId, className, subject, title, description, dueDate, teacherName, classStudents
            )
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Homework published"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to publish homework"
            )
        }
    }

    fun deleteHomework(homeworkId: String) {
        viewModelScope.launch {
            val result = repository.deleteHomework(homeworkId)
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Homework removed"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to delete homework"
            )
        }
    }

    fun toggleHomeworkCompletion(homeworkId: String, completed: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleHomeworkCompletion(homeworkId, completed)
            if (result.isFailure) {
                _snackbarEvents.tryEmit(
                    result.exceptionOrNull()?.localizedMessage ?: "Failed to update status"
                )
            }
        }
    }

    fun createFeeChallan(
        student: StudentRecord,
        monthLabel: String,
        challanNo: String,
        amountPkr: Int,
        dueDate: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createFeeChallan(student, monthLabel, challanNo, amountPkr, dueDate)
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Fee challan issued"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to issue challan"
            )
        }
    }

    fun updateFeePayment(fee: FeeRecord, newStatus: String, paidAmountPkr: Int, paidDate: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateFeePaymentStatus(fee, newStatus, paidAmountPkr, paidDate)
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Payment status updated"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to update fee"
            )
        }
    }

    fun publishNotice(
        title: String,
        titleUrdu: String,
        body: String,
        bodyUrdu: String,
        category: String,
        audience: String,
        pinned: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val authorName = (userProfile.value as? UiState.Success)?.data?.displayName ?: "Principal Office"
            val allStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val result = repository.publishNotice(
                title, titleUrdu, body, bodyUrdu, category, audience, authorName, pinned, allStudents
            )
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Notice published"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to publish notice"
            )
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            val result = repository.deleteNotice(noticeId)
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "Notice deleted"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to delete notice"
            )
        }
    }

    fun updateUserRole(targetUid: String, newRole: UserRole, email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserRole(targetUid, newRole, email)
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (result.isSuccess) "User role updated"
                else result.exceptionOrNull()?.localizedMessage ?: "Failed to update role"
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.SchoolRepository
import com.example.data.model.AppLanguage
import com.example.data.model.StudentRecord
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorsFor
import com.example.ui.theme.JinnahCrimson
import com.example.ui.theme.PureWhite

@Composable
fun StudentsScreen(
    strings: AppStrings,
    language: AppLanguage,
    activeRole: UserRole,
    studentsState: UiState<List<StudentRecord>>,
    onSaveStudent: (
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
    ) -> Unit,
    onDeleteStudent: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("ALL") }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val canAdmit = activeRole == UserRole.ADMIN
    val canSelfApply = activeRole == UserRole.STUDENT || activeRole == UserRole.PARENT

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Search and Class Filter Bar
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_search_input"),
                    placeholder = { Text(strings.searchStudentsHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedClass == "ALL",
                        onClick = { selectedClass = "ALL" },
                        label = { Text(strings.allClasses) }
                    )
                    SchoolRepository.SCHOOL_CLASSES.forEach { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text(cls) }
                        )
                    }
                }
            }

            when (studentsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        ErrorBannerCard(message = studentsState.message)
                    }
                }
                is UiState.Success -> {
                    val filtered = studentsState.data.filter { st ->
                        val matchesClass = selectedClass == "ALL" || st.className == selectedClass
                        val q = searchQuery.trim().lowercase()
                        val matchesSearch = q.isEmpty() ||
                            st.fullName.lowercase().contains(q) ||
                            st.rollNumber.lowercase().contains(q) ||
                            st.fatherName.lowercase().contains(q) ||
                            st.fullNameUrdu.contains(q)
                        matchesClass && matchesSearch
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                message = if (canSelfApply) strings.noLinkedStudentMsg else strings.noDataYet,
                                icon = Icons.Default.PersonAdd,
                                actionLabel = when {
                                    canAdmit -> strings.admitStudent
                                    canSelfApply -> strings.submitAdmissionRequest
                                    else -> null
                                },
                                onAction = if (canAdmit || canSelfApply) {
                                    {
                                        editingStudent = null
                                        showFormDialog = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { student ->
                                val (stFg, stBg) = statusColorsFor(student.status)
                                val statusText = when (student.status) {
                                    "active" -> strings.statusActive
                                    "pending" -> strings.statusPending
                                    else -> strings.statusInactive
                                }
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = student.fullName.take(1).uppercase(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = JinnahCrimson,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (language == AppLanguage.URDU && student.fullNameUrdu.isNotBlank()) {
                                                        "${student.fullNameUrdu} • ${student.fullName}"
                                                    } else if (student.fullNameUrdu.isNotBlank()) {
                                                        "${student.fullName} (${student.fullNameUrdu})"
                                                    } else student.fullName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${strings.rollNo}: ${student.rollNumber} • ${student.className}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            StatusPill(label = statusText, textColor = stFg, containerColor = stBg)
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "${strings.fatherName}: ${student.fatherName}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Phone,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = student.guardianPhone,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (student.address.isNotBlank()) {
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Icon(
                                                    Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = student.address,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (canAdmit) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        editingStudent = student
                                                        showFormDialog = true
                                                    },
                                                    modifier = Modifier.testTag("edit_student_${student.id}")
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = strings.editLabel, tint = JinnahCrimson)
                                                }
                                                IconButton(
                                                    onClick = { onDeleteStudent(student.id) },
                                                    modifier = Modifier.testTag("delete_student_${student.id}")
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel, tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canAdmit) {
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    showFormDialog = true
                },
                containerColor = JinnahCrimson,
                contentColor = PureWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("admit_student_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.admitStudent)
            }
        }
    }

    if (showFormDialog) {
        StudentAdmissionDialog(
            strings = strings,
            existing = editingStudent,
            isSelfRequest = !canAdmit,
            onDismiss = { showFormDialog = false },
            onSubmit = { roll, nameEn, nameUr, father, cls, sec, admDate, phone, addr, status ->
                onSaveStudent(
                    editingStudent?.id,
                    roll,
                    nameEn,
                    nameUr,
                    father,
                    cls,
                    sec,
                    admDate,
                    phone,
                    addr,
                    status,
                    !canAdmit
                )
                showFormDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentAdmissionDialog(
    strings: AppStrings,
    existing: StudentRecord?,
    isSelfRequest: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String, String, String, String) -> Unit
) {
    var rollNumber by remember { mutableStateOf(existing?.rollNumber ?: "MAJSS-2026-") }
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var fullNameUrdu by remember { mutableStateOf(existing?.fullNameUrdu ?: "") }
    var fatherName by remember { mutableStateOf(existing?.fatherName ?: "") }
    var className by remember { mutableStateOf(existing?.className ?: SchoolRepository.SCHOOL_CLASSES.first()) }
    var admissionDate by remember { mutableStateOf(existing?.admissionDate ?: "2026-12-15") }
    var guardianPhone by remember { mutableStateOf(existing?.guardianPhone ?: "03") }
    var address by remember { mutableStateOf(existing?.address ?: "Chakwal") }
    var status by remember { mutableStateOf(existing?.status ?: if (isSelfRequest) "pending" else "active") }
    var classDropdownExpanded by remember { mutableStateOf(false) }

    val valid = rollNumber.trim().length >= 2 &&
        fullName.trim().length >= 2 &&
        fatherName.trim().length >= 2 &&
        guardianPhone.trim().length >= 5

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isSelfRequest) strings.submitAdmissionRequest else strings.admitStudent,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { rollNumber = it },
                    label = { Text(strings.rollNo) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_roll_input")
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(strings.fullNameEnLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input")
                )
                OutlinedTextField(
                    value = fullNameUrdu,
                    onValueChange = { fullNameUrdu = it },
                    label = { Text(strings.fullNameUrLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fatherName,
                    onValueChange = { fatherName = it },
                    label = { Text(strings.fatherName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_father_input")
                )
                ExposedDropdownMenuBox(
                    expanded = classDropdownExpanded,
                    onExpandedChange = { classDropdownExpanded = !classDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.classLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = classDropdownExpanded,
                        onDismissRequest = { classDropdownExpanded = false }
                    ) {
                        SchoolRepository.SCHOOL_CLASSES.forEach { cls ->
                            DropdownMenuItem(
                                text = { Text(cls) },
                                onClick = {
                                    className = cls
                                    classDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = guardianPhone,
                    onValueChange = { guardianPhone = it },
                    label = { Text(strings.guardianPhone) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_phone_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.addressLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = admissionDate,
                    onValueChange = { admissionDate = it },
                    label = { Text(strings.admissionDate) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isSelfRequest) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("active" to strings.statusActive, "pending" to strings.statusPending, "inactive" to strings.statusInactive).forEach { (key, label) ->
                            FilterChip(
                                selected = status == key,
                                onClick = { status = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val section = className.substringAfter("-", "A").ifBlank { "A" }
                    onSubmit(
                        rollNumber,
                        fullName,
                        fullNameUrdu,
                        fatherName,
                        className,
                        section,
                        admissionDate,
                        guardianPhone,
                        address,
                        status
                    )
                },
                enabled = valid,
                modifier = Modifier.testTag("save_student_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}

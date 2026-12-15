package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.firebase.SchoolRepository
import com.example.data.model.ExamResult
import com.example.data.model.HomeworkAssignment
import com.example.data.model.StudentRecord
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorsFor
import com.example.ui.theme.JinnahCrimson
import com.example.ui.theme.JinnahSoftRose
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer

@Composable
fun AcademicsScreen(
    strings: AppStrings,
    activeRole: UserRole,
    studentsState: UiState<List<StudentRecord>>,
    examResultsState: UiState<List<ExamResult>>,
    homeworkState: UiState<List<HomeworkAssignment>>,
    homeworkCompletions: Map<String, Boolean>,
    onSaveExamResult: (String?, StudentRecord, String, String, Int, Int, String) -> Unit,
    onSaveHomework: (String?, String, String, String, String, String) -> Unit,
    onDeleteHomework: (String) -> Unit,
    onToggleHomeworkCompletion: (String, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val canEdit = activeRole == UserRole.ADMIN || activeRole == UserRole.TEACHER
    val students = (studentsState as? UiState.Success)?.data.orEmpty()

    var showMarksDialog by remember { mutableStateOf(false) }
    var editingResult by remember { mutableStateOf<ExamResult?>(null) }
    var showHomeworkDialog by remember { mutableStateOf(false) }
    var editingHomework by remember { mutableStateOf<HomeworkAssignment?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.examResults, maxLines = 1) },
                    modifier = Modifier.testTag("academics_tab_results")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.homeworkTitle, maxLines = 1) },
                    modifier = Modifier.testTag("academics_tab_homework")
                )
            }

            if (selectedTab == 0) {
                ExamResultsTab(
                    strings = strings,
                    canEdit = canEdit,
                    examResultsState = examResultsState,
                    onEditResult = { res ->
                        editingResult = res
                        showMarksDialog = true
                    }
                )
            } else {
                HomeworkTab(
                    strings = strings,
                    canEdit = canEdit,
                    homeworkState = homeworkState,
                    completions = homeworkCompletions,
                    onEditHomework = { hw ->
                        editingHomework = hw
                        showHomeworkDialog = true
                    },
                    onDeleteHomework = onDeleteHomework,
                    onToggleCompletion = onToggleHomeworkCompletion
                )
            }
        }

        if (canEdit) {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        editingResult = null
                        showMarksDialog = true
                    } else {
                        editingHomework = null
                        showHomeworkDialog = true
                    }
                },
                containerColor = JinnahCrimson,
                contentColor = PureWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("academics_add_fab")
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = if (selectedTab == 0) strings.enterMarks else strings.postHomework
                )
            }
        }
    }

    if (showMarksDialog && students.isNotEmpty()) {
        ExamMarksDialog(
            strings = strings,
            students = students,
            existing = editingResult,
            onDismiss = { showMarksDialog = false },
            onSave = { student, term, subject, obtained, total, remarks ->
                onSaveExamResult(editingResult?.id, student, term, subject, obtained, total, remarks)
                showMarksDialog = false
            }
        )
    }

    if (showHomeworkDialog) {
        HomeworkDialog(
            strings = strings,
            existing = editingHomework,
            onDismiss = { showHomeworkDialog = false },
            onSave = { cls, subject, title, desc, due ->
                onSaveHomework(editingHomework?.id, cls, subject, title, desc, due)
                showHomeworkDialog = false
            }
        )
    }
}

@Composable
private fun ExamResultsTab(
    strings: AppStrings,
    canEdit: Boolean,
    examResultsState: UiState<List<ExamResult>>,
    onEditResult: (ExamResult) -> Unit
) {
    var selectedTerm by remember { mutableStateOf("ALL") }

    when (examResultsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.padding(16.dp)) { ErrorBannerCard(examResultsState.message) }
        }
        is UiState.Success -> {
            val allResults = examResultsState.data
            val filtered = allResults.filter { selectedTerm == "ALL" || it.examTerm == selectedTerm }
            val totalObtained = filtered.sumOf { it.obtainedMarks }
            val totalPossible = filtered.sumOf { it.totalMarks }
            val avgPct = if (totalPossible > 0) (totalObtained * 100) / totalPossible else 0

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedTerm == "ALL",
                            onClick = { selectedTerm = "ALL" },
                            label = { Text(strings.allClasses) }
                        )
                        SchoolRepository.EXAM_TERMS.forEach { term ->
                            FilterChip(
                                selected = selectedTerm == term,
                                onClick = { selectedTerm = term },
                                label = { Text(term) }
                            )
                        }
                    }
                }

                if (filtered.isNotEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = JinnahCrimson)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = strings.overallGrade,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = "$avgPct% ($totalObtained / $totalPossible)",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    Icons.Default.Grade,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item { EmptyStateCard(message = strings.noDataYet, icon = Icons.Default.Grade) }
                } else {
                    items(filtered, key = { it.id }) { res ->
                        val (fg, bg) = statusColorsFor(res.grade)
                        val ratio = if (res.totalMarks > 0) res.obtainedMarks.toFloat() / res.totalMarks else 0f
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${res.subject} • ${res.examTerm}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${res.studentName} (${res.rollNumber}) • ${res.className}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(label = res.grade, textColor = fg, containerColor = bg)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${res.obtainedMarks} / ${res.totalMarks}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = JinnahCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${(ratio * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = JinnahCrimson,
                                    trackColor = JinnahSoftRose
                                )
                                if (res.remarks.isNotBlank() || canEdit) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = res.remarks,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (canEdit) {
                                            IconButton(
                                                onClick = { onEditResult(res) },
                                                modifier = Modifier.testTag("edit_result_${res.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.editLabel, tint = JinnahCrimson)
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
}

@Composable
private fun HomeworkTab(
    strings: AppStrings,
    canEdit: Boolean,
    homeworkState: UiState<List<HomeworkAssignment>>,
    completions: Map<String, Boolean>,
    onEditHomework: (HomeworkAssignment) -> Unit,
    onDeleteHomework: (String) -> Unit,
    onToggleCompletion: (String, Boolean) -> Unit
) {
    var selectedClass by remember { mutableStateOf("ALL") }

    when (homeworkState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.padding(16.dp)) { ErrorBannerCard(homeworkState.message) }
        }
        is UiState.Success -> {
            val filtered = homeworkState.data.filter {
                selectedClass == "ALL" || it.className == selectedClass
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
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

                if (filtered.isEmpty()) {
                    item { EmptyStateCard(message = strings.noDataYet, icon = Icons.AutoMirrored.Filled.Assignment) }
                } else {
                    items(filtered, key = { it.id }) { hw ->
                        val isDone = completions[hw.id] == true
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        label = "${hw.subject} • ${hw.className}",
                                        textColor = JinnahCrimson,
                                        containerColor = JinnahSoftRose
                                    )
                                    Text(
                                        text = "${strings.dueLabel}: ${hw.dueDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = hw.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = hw.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hw.teacherName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (canEdit) {
                                        Row {
                                            IconButton(
                                                onClick = { onEditHomework(hw) },
                                                modifier = Modifier.testTag("edit_hw_${hw.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.editLabel, tint = JinnahCrimson)
                                            }
                                            IconButton(
                                                onClick = { onDeleteHomework(hw.id) },
                                                modifier = Modifier.testTag("delete_hw_${hw.id}")
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onToggleCompletion(hw.id, !isDone) },
                                            modifier = Modifier.testTag("toggle_hw_${hw.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isDone) StatusGreen else JinnahCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isDone) strings.completedLabel else strings.markDone,
                                                color = if (isDone) StatusGreen else JinnahCrimson
                                            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamMarksDialog(
    strings: AppStrings,
    students: List<StudentRecord>,
    existing: ExamResult?,
    onDismiss: () -> Unit,
    onSave: (StudentRecord, String, String, Int, Int, String) -> Unit
) {
    var selectedStudent by remember {
        mutableStateOf(
            students.firstOrNull { it.id == existing?.studentId } ?: students.first()
        )
    }
    var examTerm by remember { mutableStateOf(existing?.examTerm ?: SchoolRepository.EXAM_TERMS.first()) }
    var subject by remember { mutableStateOf(existing?.subject ?: SchoolRepository.SCHOOL_SUBJECTS.first()) }
    var obtainedText by remember { mutableStateOf(existing?.obtainedMarks?.toString() ?: "85") }
    var totalText by remember { mutableStateOf(existing?.totalMarks?.toString() ?: "100") }
    var remarks by remember { mutableStateOf(existing?.remarks ?: "") }
    var studentMenu by remember { mutableStateOf(false) }
    var subjectMenu by remember { mutableStateOf(false) }

    val obtained = obtainedText.toIntOrNull()
    val total = totalText.toIntOrNull()
    val valid = obtained != null && total != null && total in 1..1000 && obtained in 0..total

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.enterMarks, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing == null) {
                    ExposedDropdownMenuBox(
                        expanded = studentMenu,
                        onExpandedChange = { studentMenu = !studentMenu }
                    ) {
                        OutlinedTextField(
                            value = "${selectedStudent.fullName} (${selectedStudent.rollNumber})",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.linkedStudent) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentMenu) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = studentMenu,
                            onDismissRequest = { studentMenu = false }
                        ) {
                            students.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.fullName} • ${st.className}") },
                                    onClick = {
                                        selectedStudent = st
                                        studentMenu = false
                                    }
                                )
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = subjectMenu,
                        onExpandedChange = { subjectMenu = !subjectMenu }
                    ) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.subjectLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenu) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = subjectMenu,
                            onDismissRequest = { subjectMenu = false }
                        ) {
                            SchoolRepository.SCHOOL_SUBJECTS.forEach { subj ->
                                DropdownMenuItem(
                                    text = { Text(subj) },
                                    onClick = {
                                        subject = subj
                                        subjectMenu = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = examTerm,
                        onValueChange = { examTerm = it },
                        label = { Text(strings.termLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = obtainedText,
                    onValueChange = { obtainedText = it },
                    label = { Text(strings.obtainedMarksLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("marks_obtained_input")
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { totalText = it },
                    label = { Text(strings.totalMarksLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text(strings.remarksLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedStudent, examTerm, subject, obtained!!, total!!, remarks)
                },
                enabled = valid,
                modifier = Modifier.testTag("save_marks_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeworkDialog(
    strings: AppStrings,
    existing: HomeworkAssignment?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var className by remember { mutableStateOf(existing?.className ?: SchoolRepository.SCHOOL_CLASSES.first()) }
    var subject by remember { mutableStateOf(existing?.subject ?: SchoolRepository.SCHOOL_SUBJECTS.first()) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var dueDate by remember { mutableStateOf(existing?.dueDate ?: "2026-12-20") }
    var classMenu by remember { mutableStateOf(false) }
    var subjectMenu by remember { mutableStateOf(false) }

    val valid = title.trim().length >= 2 && description.trim().length >= 2 && dueDate.trim().length >= 4

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.postHomework, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = classMenu,
                    onExpandedChange = { classMenu = !classMenu }
                ) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.classLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = classMenu,
                        onDismissRequest = { classMenu = false }
                    ) {
                        SchoolRepository.SCHOOL_CLASSES.forEach { cls ->
                            DropdownMenuItem(
                                text = { Text(cls) },
                                onClick = {
                                    className = cls
                                    classMenu = false
                                }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = subjectMenu,
                    onExpandedChange = { subjectMenu = !subjectMenu }
                ) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.subjectLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = subjectMenu,
                        onDismissRequest = { subjectMenu = false }
                    ) {
                        SchoolRepository.SCHOOL_SUBJECTS.forEach { subj ->
                            DropdownMenuItem(
                                text = { Text(subj) },
                                onClick = {
                                    subject = subj
                                    subjectMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("hw_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.descriptionLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("hw_desc_input")
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text(strings.dueLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(className, subject, title, description, dueDate) },
                enabled = valid,
                modifier = Modifier.testTag("save_hw_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

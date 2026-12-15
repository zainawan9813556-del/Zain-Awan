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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.SchoolRepository
import com.example.data.model.AttendanceRecord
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
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedContainer

@Composable
fun AttendanceScreen(
    strings: AppStrings,
    activeRole: UserRole,
    studentsState: UiState<List<StudentRecord>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    onMarkAttendance: (StudentRecord, String, String, String) -> Unit
) {
    val canMark = activeRole == UserRole.ADMIN || activeRole == UserRole.TEACHER
    var selectedClass by remember { mutableStateOf(SchoolRepository.SCHOOL_CLASSES.first()) }
    var selectedDate by remember { mutableStateOf("2026-12-15") }
    val dateOptions = listOf("2026-12-15", "2026-12-14", "2026-12-13", "2026-12-12")

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            if (canMark) {
                // Class & Date selectors for Teacher/Admin
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SchoolRepository.SCHOOL_CLASSES.forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls) },
                                modifier = Modifier.testTag("att_class_$cls")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = strings.selectDateLabel,
                            tint = JinnahCrimson
                        )
                        dateOptions.forEach { d ->
                            FilterChip(
                                selected = selectedDate == d,
                                onClick = { selectedDate = d },
                                label = { Text(d) }
                            )
                        }
                    }
                }
            }

            if (studentsState is UiState.Loading || attendanceState is UiState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (attendanceState is UiState.Error) {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorBannerCard(message = attendanceState.message)
                }
            } else {
                val students = (studentsState as? UiState.Success)?.data.orEmpty()
                val records = (attendanceState as? UiState.Success)?.data.orEmpty()

                if (canMark) {
                    val classStudents = students.filter { it.className == selectedClass }
                    val dayMap = records
                        .filter { it.date == selectedDate && it.className == selectedClass }
                        .associateBy { it.studentId }

                    val presentCount = classStudents.count { dayMap[it.id]?.status == "present" }
                    val absentCount = classStudents.count { dayMap[it.id]?.status == "absent" }
                    val leaveCount = classStudents.count { dayMap[it.id]?.status == "leave" }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill("${strings.present}: $presentCount", StatusGreen, StatusGreenContainer)
                                        StatusPill("${strings.absent}: $absentCount", StatusRed, StatusRedContainer)
                                        StatusPill("${strings.leave}: $leaveCount", StatusAmber, StatusAmberContainer)
                                    }
                                    if (classStudents.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                classStudents.forEach { st ->
                                                    onMarkAttendance(st, selectedDate, "present", "")
                                                }
                                            },
                                            modifier = Modifier.testTag("mark_all_present_button")
                                        ) {
                                            Icon(Icons.Default.DoneAll, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.present)
                                        }
                                    }
                                }
                            }
                        }

                        if (classStudents.isEmpty()) {
                            item {
                                EmptyStateCard(message = strings.noDataYet, icon = Icons.Default.FactCheck)
                            }
                        } else {
                            items(classStudents, key = { it.id }) { student ->
                                val currentStatus = dayMap[student.id]?.status ?: ""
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
                                                    text = student.fullName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${strings.rollNo}: ${student.rollNumber}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (currentStatus.isNotBlank()) {
                                                val (fg, bg) = statusColorsFor(currentStatus)
                                                val lbl = when (currentStatus) {
                                                    "present" -> strings.present
                                                    "absent" -> strings.absent
                                                    else -> strings.leave
                                                }
                                                StatusPill(label = lbl, textColor = fg, containerColor = bg)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            AttendanceChoiceChip(
                                                label = strings.present,
                                                selected = currentStatus == "present",
                                                selectedColor = StatusGreen,
                                                selectedBg = StatusGreenContainer,
                                                onClick = { onMarkAttendance(student, selectedDate, "present", "") },
                                                modifier = Modifier.weight(1f).testTag("att_p_${student.id}")
                                            )
                                            AttendanceChoiceChip(
                                                label = strings.absent,
                                                selected = currentStatus == "absent",
                                                selectedColor = StatusRed,
                                                selectedBg = StatusRedContainer,
                                                onClick = { onMarkAttendance(student, selectedDate, "absent", "") },
                                                modifier = Modifier.weight(1f).testTag("att_a_${student.id}")
                                            )
                                            AttendanceChoiceChip(
                                                label = strings.leave,
                                                selected = currentStatus == "leave",
                                                selectedColor = StatusAmber,
                                                selectedBg = StatusAmberContainer,
                                                onClick = { onMarkAttendance(student, selectedDate, "leave", "Leave approved") },
                                                modifier = Modifier.weight(1f).testTag("att_l_${student.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Student / Parent personal attendance history
                    val sorted = records.sortedByDescending { it.date }
                    val presentCount = sorted.count { it.status == "present" }
                    val absentCount = sorted.count { it.status == "absent" }
                    val leaveCount = sorted.count { it.status == "leave" }
                    val pct = if (sorted.isNotEmpty()) (presentCount * 100) / sorted.size else 100

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = JinnahCrimson)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = strings.attendanceRate,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite.copy(alpha = 0.9f)
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.displaySmall,
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusPill("${strings.present}: $presentCount", StatusGreen, StatusGreenContainer)
                                        StatusPill("${strings.absent}: $absentCount", StatusRed, StatusRedContainer)
                                        StatusPill("${strings.leave}: $leaveCount", StatusAmber, StatusAmberContainer)
                                    }
                                }
                            }
                        }

                        if (sorted.isEmpty()) {
                            item { EmptyStateCard(message = strings.noDataYet, icon = Icons.Default.FactCheck) }
                        } else {
                            items(sorted, key = { it.id }) { rec ->
                                val (fg, bg) = statusColorsFor(rec.status)
                                val lbl = when (rec.status) {
                                    "present" -> strings.present
                                    "absent" -> strings.absent
                                    else -> strings.leave
                                }
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.date,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${rec.studentName} • ${rec.className}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (rec.remarks.isNotBlank()) {
                                                Text(
                                                    text = rec.remarks,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        StatusPill(label = lbl, textColor = fg, containerColor = bg)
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
private fun AttendanceChoiceChip(
    label: String,
    selected: Boolean,
    selectedColor: androidx.compose.ui.graphics.Color,
    selectedBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(48.dp),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedBg,
            selectedLabelColor = selectedColor
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = selectedColor
        )
    )
}

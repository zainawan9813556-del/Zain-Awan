package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorsFor
import com.example.ui.theme.JinnahCrimson
import com.example.ui.theme.JinnahSoftRose
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueContainer
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedContainer

@Composable
fun DashboardScreen(
    strings: AppStrings,
    language: AppLanguage,
    activeRole: UserRole,
    isBootstrappedAdmin: Boolean,
    isBusy: Boolean,
    userProfile: UserProfile?,
    studentsState: UiState<List<StudentRecord>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    examResultsState: UiState<List<ExamResult>>,
    homeworkState: UiState<List<HomeworkAssignment>>,
    feeRecordsState: UiState<List<FeeRecord>>,
    noticesState: UiState<List<SchoolNotice>>,
    allUsersState: UiState<List<UserProfile>>,
    onNavigateToStudents: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToAcademics: () -> Unit,
    onNavigateToFees: () -> Unit,
    onNavigateToNotices: () -> Unit,
    onSeedSampleData: () -> Unit,
    onUpdateUserRole: (String, UserRole, String) -> Unit
) {
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val results = (examResultsState as? UiState.Success)?.data.orEmpty()
    val homework = (homeworkState as? UiState.Success)?.data.orEmpty()
    val fees = (feeRecordsState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val allUsers = (allUsersState as? UiState.Success)?.data.orEmpty()

    var selectedChildIndex by remember { mutableStateOf(0) }
    val activeChild = students.getOrNull(selectedChildIndex.coerceIn(0, (students.size - 1).coerceAtLeast(0)))

    val errorMsg = listOf(studentsState, attendanceState, examResultsState, homeworkState, feeRecordsState, noticesState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()?.message

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Welcome Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.welcomeBack}, ${userProfile?.displayName ?: strings.roleLabel(activeRole)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = userProfile?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = strings.roleLabel(activeRole),
                            textColor = JinnahCrimson,
                            containerColor = JinnahSoftRose
                        )
                    }
                }
            }

            if (errorMsg != null) {
                item { ErrorBannerCard(message = errorMsg) }
            }

            // Role-specific KPI Grid
            item {
                when (activeRole) {
                    UserRole.ADMIN -> AdminKpiSection(strings, students, attendance, fees, notices)
                    UserRole.TEACHER -> TeacherKpiSection(strings, students, attendance, homework, notices)
                    UserRole.STUDENT, UserRole.PARENT -> StudentOrParentKpiSection(
                        strings = strings,
                        language = language,
                        isParent = activeRole == UserRole.PARENT,
                        students = students,
                        selectedChildIndex = selectedChildIndex,
                        onSelectChild = { selectedChildIndex = it },
                        activeChild = activeChild,
                        attendance = attendance,
                        results = results,
                        homework = homework,
                        fees = fees,
                        onNavigateToStudents = onNavigateToStudents
                    )
                }
            }

            // Quick Actions Section
            item {
                SectionHeader(title = strings.quickActions)
                Spacer(modifier = Modifier.height(10.dp))
                QuickActionGrid(
                    strings = strings,
                    activeRole = activeRole,
                    isBusy = isBusy,
                    onNavigateToStudents = onNavigateToStudents,
                    onNavigateToAttendance = onNavigateToAttendance,
                    onNavigateToAcademics = onNavigateToAcademics,
                    onNavigateToFees = onNavigateToFees,
                    onNavigateToNotices = onNavigateToNotices,
                    onSeedSampleData = onSeedSampleData
                )
            }

            // Child Progress breakdown for Parent / Student
            if ((activeRole == UserRole.PARENT || activeRole == UserRole.STUDENT) && activeChild != null) {
                val childResults = results.filter { it.studentId == activeChild.id }
                if (childResults.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.childProgress,
                            actionLabel = strings.examResults,
                            onAction = onNavigateToAcademics
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                childResults.take(5).forEach { res ->
                                    val ratio = if (res.totalMarks > 0) res.obtainedMarks.toFloat() / res.totalMarks else 0f
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = res.subject,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${res.obtainedMarks}/${res.totalMarks} (${res.grade})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = JinnahCrimson,
                                                fontWeight = FontWeight.Bold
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
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned / Recent Notices
            item {
                SectionHeader(
                    title = strings.noticesTitle,
                    actionLabel = strings.navNotices,
                    onAction = onNavigateToNotices
                )
            }

            if (noticesState is UiState.Loading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (notices.isEmpty()) {
                item { EmptyStateCard(message = strings.noDataYet, icon = Icons.Default.Campaign) }
            } else {
                val sortedNotices = notices.sortedByDescending { it.pinned }.take(3)
                items(sortedNotices, key = { it.id }) { notice ->
                    val title = if (language == AppLanguage.URDU && notice.titleUrdu.isNotBlank()) notice.titleUrdu else notice.title
                    val body = if (language == AppLanguage.URDU && notice.bodyUrdu.isNotBlank()) notice.bodyUrdu else notice.body
                    val (catFg, catBg) = statusColorsFor(notice.category)
                    Card(
                        onClick = onNavigateToNotices,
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
                                StatusPill(label = notice.category.uppercase(), textColor = catFg, containerColor = catBg)
                                if (notice.pinned) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = strings.pinnedLabel,
                                            tint = JinnahCrimson,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.pinnedLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JinnahCrimson
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Admin User Role & Permission Control
            if (activeRole == UserRole.ADMIN && isBootstrappedAdmin && allUsers.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.userPermissionsTitle)
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            allUsers.forEach { u ->
                                var expanded by remember(u.uid) { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = u.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = u.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box {
                                        OutlinedButton(
                                            onClick = { expanded = true },
                                            modifier = Modifier.testTag("role_dropdown_${u.uid}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AdminPanelSettings,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.roleLabel(UserRole.fromKey(u.role)))
                                        }
                                        DropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            UserRole.entries.forEach { roleOption ->
                                                DropdownMenuItem(
                                                    text = { Text(strings.roleLabel(roleOption)) },
                                                    onClick = {
                                                        expanded = false
                                                        onUpdateUserRole(u.uid, roleOption, u.email)
                                                    }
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
}

@Composable
private fun AdminKpiSection(
    strings: AppStrings,
    students: List<StudentRecord>,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    notices: List<SchoolNotice>
) {
    val latestDate = attendance.maxOfOrNull { it.date } ?: "2026-12-15"
    val todayAtt = attendance.filter { it.date == latestDate }
    val presentCount = todayAtt.count { it.status == "present" }
    val attPct = if (todayAtt.isNotEmpty()) "${(presentCount * 100) / todayAtt.size}%" else "—"
    val pendingPkr = fees.sumOf { (it.amountPkr - it.paidAmountPkr).coerceAtLeast(0) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                title = strings.totalStudents,
                value = students.size.toString(),
                icon = Icons.Default.Groups,
                accentColor = JinnahCrimson,
                accentContainer = JinnahSoftRose,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = strings.presentToday,
                value = attPct,
                icon = Icons.Default.FactCheck,
                accentColor = StatusGreen,
                accentContainer = StatusGreenContainer,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                title = strings.pendingFees,
                value = "PKR $pendingPkr",
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = StatusAmber,
                accentContainer = StatusAmberContainer,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = strings.activeNotices,
                value = notices.size.toString(),
                icon = Icons.Default.Campaign,
                accentColor = StatusBlue,
                accentContainer = StatusBlueContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TeacherKpiSection(
    strings: AppStrings,
    students: List<StudentRecord>,
    attendance: List<AttendanceRecord>,
    homework: List<HomeworkAssignment>,
    notices: List<SchoolNotice>
) {
    val presentCount = attendance.count { it.status == "present" }
    val attPct = if (attendance.isNotEmpty()) "${(presentCount * 100) / attendance.size}%" else "—"
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                title = strings.totalStudents,
                value = students.size.toString(),
                icon = Icons.Default.Groups,
                accentColor = JinnahCrimson,
                accentContainer = JinnahSoftRose,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = strings.attendanceRate,
                value = attPct,
                icon = Icons.Default.FactCheck,
                accentColor = StatusGreen,
                accentContainer = StatusGreenContainer,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                title = strings.homeworkTasks,
                value = homework.size.toString(),
                icon = Icons.AutoMirrored.Filled.Assignment,
                accentColor = StatusBlue,
                accentContainer = StatusBlueContainer,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = strings.activeNotices,
                value = notices.size.toString(),
                icon = Icons.Default.Campaign,
                accentColor = StatusAmber,
                accentContainer = StatusAmberContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StudentOrParentKpiSection(
    strings: AppStrings,
    language: AppLanguage,
    isParent: Boolean,
    students: List<StudentRecord>,
    selectedChildIndex: Int,
    onSelectChild: (Int) -> Unit,
    activeChild: StudentRecord?,
    attendance: List<AttendanceRecord>,
    results: List<ExamResult>,
    homework: List<HomeworkAssignment>,
    fees: List<FeeRecord>,
    onNavigateToStudents: () -> Unit
) {
    if (activeChild == null) {
        EmptyStateCard(
            message = strings.noLinkedStudentMsg,
            icon = Icons.Default.School,
            actionLabel = strings.submitAdmissionRequest,
            onAction = onNavigateToStudents
        )
        return
    }

    val childAttendance = attendance.filter { it.studentId == activeChild.id }
    val presentCount = childAttendance.count { it.status == "present" }
    val attPct = if (childAttendance.isNotEmpty()) "${(presentCount * 100) / childAttendance.size}%" else "100%"

    val childResults = results.filter { it.studentId == activeChild.id }
    val obtainedSum = childResults.sumOf { it.obtainedMarks }
    val totalSum = childResults.sumOf { it.totalMarks }
    val avgPct = if (totalSum > 0) "${(obtainedSum * 100) / totalSum}%" else "—"

    val childHw = homework.filter { it.className == activeChild.className }
    val childFees = fees.filter { it.studentId == activeChild.id }
    val pendingPkr = childFees.sumOf { (it.amountPkr - it.paidAmountPkr).coerceAtLeast(0) }
    val feeSummary = if (childFees.isEmpty()) "—" else if (pendingPkr == 0) strings.paid else "PKR $pendingPkr"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isParent && students.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                students.forEachIndexed { idx, st ->
                    OutlinedButton(
                        onClick = { onSelectChild(idx) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (idx == selectedChildIndex) JinnahSoftRose else PureWhite
                        )
                    ) {
                        Text(st.fullName)
                    }
                }
            }
        }

        // Student ID Banner
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = JinnahSoftRose),
            border = BorderStroke(1.dp, JinnahCrimson.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(JinnahCrimson),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeChild.fullName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == AppLanguage.URDU && activeChild.fullNameUrdu.isNotBlank()) {
                            "${activeChild.fullNameUrdu} (${activeChild.fullName})"
                        } else {
                            activeChild.fullName
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${strings.rollNo}: ${activeChild.rollNumber} • ${activeChild.className}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.fatherName}: ${activeChild.fatherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                title = strings.attendanceRate,
                value = attPct,
                icon = Icons.Default.CheckCircle,
                accentColor = StatusGreen,
                accentContainer = StatusGreenContainer,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = strings.overallGrade,
                value = avgPct,
                icon = Icons.Default.Grade,
                accentColor = JinnahCrimson,
                accentContainer = JinnahSoftRose,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                title = strings.homeworkTasks,
                value = childHw.size.toString(),
                icon = Icons.AutoMirrored.Filled.Assignment,
                accentColor = StatusBlue,
                accentContainer = StatusBlueContainer,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = strings.feeStatus,
                value = feeSummary,
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = if (pendingPkr == 0) StatusGreen else StatusRed,
                accentContainer = if (pendingPkr == 0) StatusGreenContainer else StatusRedContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionGrid(
    strings: AppStrings,
    activeRole: UserRole,
    isBusy: Boolean,
    onNavigateToStudents: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToAcademics: () -> Unit,
    onNavigateToFees: () -> Unit,
    onNavigateToNotices: () -> Unit,
    onSeedSampleData: () -> Unit
) {
    val actions = buildList {
        if (activeRole == UserRole.ADMIN) {
            add(Triple(strings.admitStudent, Icons.Default.PersonAdd, onNavigateToStudents))
        }
        if (activeRole == UserRole.ADMIN || activeRole == UserRole.TEACHER) {
            add(Triple(strings.markAttendance, Icons.Default.FactCheck, onNavigateToAttendance))
            add(Triple(strings.enterMarks, Icons.Default.Grade, onNavigateToAcademics))
            add(Triple(strings.postHomework, Icons.AutoMirrored.Filled.Assignment, onNavigateToAcademics))
        } else {
            add(Triple(strings.navAttendance, Icons.Default.FactCheck, onNavigateToAttendance))
            add(Triple(strings.examResults, Icons.Default.Grade, onNavigateToAcademics))
        }
        if (activeRole != UserRole.TEACHER) {
            add(Triple(if (activeRole == UserRole.ADMIN) strings.issueChallan else strings.navFees, Icons.Default.AccountBalanceWallet, onNavigateToFees))
        }
        add(Triple(if (activeRole == UserRole.ADMIN || activeRole == UserRole.TEACHER) strings.publishNotice else strings.navNotices, Icons.Default.Campaign, onNavigateToNotices))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (label, icon, onClick) ->
                    QuickActionButton(
                        label = label,
                        icon = icon,
                        onClick = onClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        if (activeRole == UserRole.ADMIN) {
            Button(
                onClick = onSeedSampleData,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("seed_sample_data_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Icon(imageVector = Icons.Default.Dataset, contentDescription = strings.loadSampleData, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.loadSampleData, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(JinnahSoftRose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = JinnahCrimson,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

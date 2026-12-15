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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FeeRecord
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
fun FeesScreen(
    strings: AppStrings,
    activeRole: UserRole,
    studentsState: UiState<List<StudentRecord>>,
    feeRecordsState: UiState<List<FeeRecord>>,
    onCreateFeeChallan: (StudentRecord, String, String, Int, String) -> Unit,
    onUpdateFeePayment: (FeeRecord, String, Int, String) -> Unit
) {
    val isAdmin = activeRole == UserRole.ADMIN
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    var statusFilter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to strings.allClasses,
                    "paid" to strings.paid,
                    "unpaid" to strings.unpaid,
                    "partial" to strings.partial
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) }
                    )
                }
            }

            when (feeRecordsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) { ErrorBannerCard(feeRecordsState.message) }
                }
                is UiState.Success -> {
                    val allFees = feeRecordsState.data
                    val totalBilled = allFees.sumOf { it.amountPkr }
                    val totalPaid = allFees.sumOf { it.paidAmountPkr }
                    val totalDue = (totalBilled - totalPaid).coerceAtLeast(0)
                    val filtered = allFees.filter { statusFilter == "ALL" || it.status == statusFilter }

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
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
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = strings.pendingFees,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite.copy(alpha = 0.88f)
                                        )
                                        Text(
                                            text = "PKR $totalDue",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${strings.paid}: PKR $totalPaid / PKR $totalBilled",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.88f)
                                        )
                                    }
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = PureWhite
                                    )
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item { EmptyStateCard(message = strings.noDataYet, icon = Icons.Default.ReceiptLong) }
                        } else {
                            items(filtered, key = { it.id }) { fee ->
                                val (fg, bg) = statusColorsFor(fee.status)
                                val statusText = when (fee.status) {
                                    "paid" -> strings.paid
                                    "partial" -> strings.partial
                                    else -> strings.unpaid
                                }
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
                                                    text = "${fee.studentName} • ${fee.monthLabel}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${strings.challanNoLabel}: ${fee.challanNo} • ${fee.className}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusPill(label = statusText, textColor = fg, containerColor = bg)
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "PKR ${fee.paidAmountPkr} / PKR ${fee.amountPkr}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = JinnahCrimson,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${strings.dueLabel}: ${fee.dueDate}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isAdmin) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (fee.status != "paid") {
                                                    Button(
                                                        onClick = { onUpdateFeePayment(fee, "paid", fee.amountPkr, "2026-12-15") },
                                                        modifier = Modifier.weight(1f).testTag("mark_paid_${fee.id}")
                                                    ) {
                                                        Text(strings.markPaid)
                                                    }
                                                }
                                                if (fee.status == "paid") {
                                                    OutlinedButton(
                                                        onClick = { onUpdateFeePayment(fee, "unpaid", 0, "") },
                                                        modifier = Modifier.weight(1f).testTag("mark_unpaid_${fee.id}")
                                                    ) {
                                                        Text(strings.markUnpaid)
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

        if (isAdmin && students.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = JinnahCrimson,
                contentColor = PureWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("issue_challan_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.issueChallan)
            }
        }
    }

    if (showCreateDialog && students.isNotEmpty()) {
        IssueChallanDialog(
            strings = strings,
            students = students,
            onDismiss = { showCreateDialog = false },
            onSave = { st, month, challan, amt, due ->
                onCreateFeeChallan(st, month, challan, amt, due)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IssueChallanDialog(
    strings: AppStrings,
    students: List<StudentRecord>,
    onDismiss: () -> Unit,
    onSave: (StudentRecord, String, String, Int, String) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(students.first()) }
    var monthLabel by remember { mutableStateOf("January 2027") }
    var challanNo by remember { mutableStateOf("CH-2027-01") }
    var amountText by remember { mutableStateOf("6500") }
    var dueDate by remember { mutableStateOf("2027-01-10") }
    var menuExpanded by remember { mutableStateOf(false) }

    val amount = amountText.toIntOrNull()
    val valid = monthLabel.trim().length >= 2 && challanNo.trim().length >= 2 && amount != null && amount in 1..500000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.issueChallan, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = !menuExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedStudent.fullName} (${selectedStudent.rollNumber})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.linkedStudent) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        students.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.fullName} • ${st.className}") },
                                onClick = {
                                    selectedStudent = st
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = monthLabel,
                    onValueChange = { monthLabel = it },
                    label = { Text(strings.monthLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = challanNo,
                    onValueChange = { challanNo = it },
                    label = { Text(strings.challanNoLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(strings.amountPkrLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("challan_amount_input")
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
                onClick = { onSave(selectedStudent, monthLabel, challanNo, amount!!, dueDate) },
                enabled = valid,
                modifier = Modifier.testTag("save_challan_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.SchoolNotice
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
fun NoticesScreen(
    strings: AppStrings,
    language: AppLanguage,
    activeRole: UserRole,
    currentUserId: String,
    noticesState: UiState<List<SchoolNotice>>,
    onPublishNotice: (String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    val canPublish = activeRole == UserRole.ADMIN || activeRole == UserRole.TEACHER
    var categoryFilter by remember { mutableStateOf("ALL") }
    var showComposer by remember { mutableStateOf(false) }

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
                listOf("ALL", "urgent", "academic", "event", "holiday").forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(if (cat == "ALL") strings.allClasses else cat.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            when (noticesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) { ErrorBannerCard(noticesState.message) }
                }
                is UiState.Success -> {
                    val sorted = noticesState.data
                        .filter { categoryFilter == "ALL" || it.category == categoryFilter }
                        .sortedByDescending { it.pinned }

                    if (sorted.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(message = strings.noDataYet, icon = Icons.Default.Campaign)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(sorted, key = { it.id }) { notice ->
                                val (catFg, catBg) = statusColorsFor(notice.category)
                                val primaryTitle = if (language == AppLanguage.URDU && notice.titleUrdu.isNotBlank()) notice.titleUrdu else notice.title
                                val primaryBody = if (language == AppLanguage.URDU && notice.bodyUrdu.isNotBlank()) notice.bodyUrdu else notice.body
                                val secondaryTitle = if (language == AppLanguage.URDU) notice.title else notice.titleUrdu
                                val canDelete = activeRole == UserRole.ADMIN || (activeRole == UserRole.TEACHER && notice.authorUid == currentUserId)

                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                StatusPill(label = notice.category.uppercase(), textColor = catFg, containerColor = catBg)
                                                StatusPill(
                                                    label = notice.audience.uppercase(),
                                                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            }
                                            if (notice.pinned) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.PushPin, contentDescription = strings.pinnedLabel, tint = JinnahCrimson, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(strings.pinnedLabel, style = MaterialTheme.typography.labelSmall, color = JinnahCrimson)
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = primaryTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (secondaryTitle.isNotBlank() && secondaryTitle != primaryTitle) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = secondaryTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = primaryBody,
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
                                                text = notice.publishedBy,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (canDelete) {
                                                IconButton(
                                                    onClick = { onDeleteNotice(notice.id) },
                                                    modifier = Modifier.testTag("delete_notice_${notice.id}")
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

        if (canPublish) {
            FloatingActionButton(
                onClick = { showComposer = true },
                containerColor = JinnahCrimson,
                contentColor = PureWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("publish_notice_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.publishNotice)
            }
        }
    }

    if (showComposer) {
        NoticeComposerDialog(
            strings = strings,
            canPin = activeRole == UserRole.ADMIN,
            onDismiss = { showComposer = false },
            onSave = { title, titleUr, body, bodyUr, category, audience, pinned ->
                onPublishNotice(title, titleUr, body, bodyUr, category, audience, pinned)
                showComposer = false
            }
        )
    }
}

@Composable
private fun NoticeComposerDialog(
    strings: AppStrings,
    canPin: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var titleUrdu by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var bodyUrdu by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("academic") }
    var audience by remember { mutableStateOf("all") }
    var pinned by remember { mutableStateOf(false) }

    val valid = title.trim().length >= 2 && body.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.publishNotice, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("${strings.titleLabel} (EN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("notice_title_input")
                )
                OutlinedTextField(
                    value = titleUrdu,
                    onValueChange = { titleUrdu = it },
                    label = { Text("${strings.titleLabel} (اردو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("${strings.descriptionLabel} (EN)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("notice_body_input")
                )
                OutlinedTextField(
                    value = bodyUrdu,
                    onValueChange = { bodyUrdu = it },
                    label = { Text("${strings.descriptionLabel} (اردو)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.categoryLabel, style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("academic", "urgent", "event", "holiday").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Text(strings.audienceLabel, style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all", "students", "parents", "teachers").forEach { a ->
                        FilterChip(selected = audience == a, onClick = { audience = a }, label = { Text(a) })
                    }
                }
                if (canPin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text(strings.pinNoticeLabel)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, titleUrdu, body, bodyUrdu, category, audience, pinned) },
                enabled = valid,
                modifier = Modifier.testTag("save_notice_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

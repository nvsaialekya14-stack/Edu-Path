package com.example.ui.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DataState
import com.example.data.model.ManagedStudent
import com.example.data.model.StudentStatus
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.ScoreBadgePill
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Navy700
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Rose600
import com.example.ui.theme.Teal600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentManagementScreen(
    studentsState: DataState<List<ManagedStudent>>,
    onBack: () -> Unit,
    onAddStudent: (
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ) -> Unit,
    onUpdateStudent: (
        studentId: String,
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ) -> Unit,
    onDeleteStudent: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<ManagedStudent?>(null) }

    val students = (studentsState as? DataState.Success)?.data.orEmpty()
    val filtered = remember(students, searchQuery, statusFilter) {
        students.filter { student ->
            val matchesStatus = statusFilter == "ALL" || student.status == statusFilter
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                student.name.lowercase().contains(q) ||
                student.department.lowercase().contains(q) ||
                student.studentCode.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    val avgGpa = if (students.isNotEmpty()) students.map { it.gpa }.average() else 0.0
    val atRiskCount = students.count { it.parsedStatus == StudentStatus.AT_RISK }
    val excellingCount = students.count { it.parsedStatus == StudentStatus.EXCELLING }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 560.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp),
            contentPadding = PaddingValues(horizontal = if (isWide) 24.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ModuleHeaderBanner(
                    title = "Smart Student Management",
                    subtitle = "Cohort directory with live GPA tracking, attendance monitoring, and advisor notes.",
                    icon = Icons.Filled.Groups,
                    badgeLabel = "Student Directory"
                )
            }

            // Summary KPI Bar (4-across on wide screens, 2x2 on narrow phones)
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScoreBadgePill("Total", "${students.size}", Navy700, Modifier.weight(1f))
                        ScoreBadgePill("Avg GPA", String.format("%.2f", avgGpa), Teal600, Modifier.weight(1f))
                        ScoreBadgePill("Excelling", "$excellingCount", Emerald600, Modifier.weight(1f))
                        ScoreBadgePill("At Risk", "$atRiskCount", Rose600, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScoreBadgePill("Total", "${students.size}", Navy700, Modifier.weight(1f))
                            ScoreBadgePill("Avg GPA", String.format("%.2f", avgGpa), Teal600, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScoreBadgePill("Excelling", "$excellingCount", Emerald600, Modifier.weight(1f))
                            ScoreBadgePill("At Risk", "$atRiskCount", Rose600, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Search + Status Filters + Add Button
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            placeholder = { Text("Search name, ID, or department...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("student_search_input")
                        )
                        Button(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Teal600, contentColor = PureWhite),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("add_student_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_student))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add")
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            "ALL" to "All (${students.size})",
                            StudentStatus.EXCELLING.name to "Excelling",
                            StudentStatus.ON_TRACK.name to "On Track",
                            StudentStatus.AT_RISK.name to "At Risk"
                        )
                        filters.forEach { (key, label) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }
            }

            when (studentsState) {
                is DataState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Teal600)
                        }
                    }
                }

                is DataState.Error -> {
                    item { AiErrorBanner(message = studentsState.message) }
                }

                is DataState.Success -> {
                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No matching student records",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Try adjusting your filter or tap Add to enroll a new student.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { student ->
                            ManagedStudentCard(
                                student = student,
                                onEdit = { editingStudent = student },
                                onDelete = { onDeleteStudent(student.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showAddDialog) {
        StudentEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, code, dept, year, gpa, att, status, notes ->
                onAddStudent(name, code, dept, year, gpa, att, status, notes)
                showAddDialog = false
            }
        )
    }

    editingStudent?.let { current ->
        StudentEditorDialog(
            initial = current,
            onDismiss = { editingStudent = null },
            onSave = { name, code, dept, year, gpa, att, status, notes ->
                onUpdateStudent(current.id, name, code, dept, year, gpa, att, status, notes)
                editingStudent = null
            }
        )
    }
}

@Composable
private fun ManagedStudentCard(
    student: ManagedStudent,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (student.parsedStatus) {
        StudentStatus.EXCELLING -> Emerald600
        StudentStatus.ON_TRACK -> Teal600
        StudentStatus.AT_RISK -> Rose600
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_card_${student.studentCode}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = student.parsedStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "${student.studentCode}  •  ${student.department} (${student.yearLevel})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = Rose600
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("GPA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format("%.2f / 4.0", student.gpa),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (student.gpa / 4.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = statusColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Attendance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${student.attendance}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (student.attendance / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (student.attendance >= 85) Teal600 else Amber600
                    )
                }
            }

            if (student.advisorNotes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "Advisor Note: ${student.advisorNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentEditorDialog(
    initial: ManagedStudent?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        studentCode: String,
        department: String,
        yearLevel: String,
        gpa: Double,
        attendance: Int,
        status: StudentStatus,
        advisorNotes: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var code by remember { mutableStateOf(initial?.studentCode ?: "EDU-2026-${(600..999).random()}") }
    var dept by remember { mutableStateOf(initial?.department ?: "Computer Science") }
    var year by remember { mutableStateOf(initial?.yearLevel ?: "Junior") }
    var gpaText by remember { mutableStateOf(String.format("%.2f", initial?.gpa ?: 3.50)) }
    var attendanceText by remember { mutableStateOf((initial?.attendance ?: 90).toString()) }
    var statusLabel by remember { mutableStateOf((initial?.parsedStatus ?: StudentStatus.ON_TRACK).label) }
    var notes by remember { mutableStateOf(initial?.advisorNotes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Enroll New Student" else "Update Student Record",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Student ID Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dept,
                    onValueChange = { dept = it },
                    label = { Text("Department / Major") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChoiceChipGroup(
                    label = "Year Level",
                    options = listOf("Freshman", "Sophomore", "Junior", "Senior", "Graduate"),
                    selected = year,
                    onSelected = { year = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gpaText,
                        onValueChange = { gpaText = it },
                        label = { Text("GPA (0-4)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = attendanceText,
                        onValueChange = { attendanceText = it },
                        label = { Text("Attendance %") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                ChoiceChipGroup(
                    label = "Academic Standing",
                    options = StudentStatus.entries.map { it.label },
                    selected = statusLabel,
                    onSelected = { statusLabel = it }
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Advisor Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && code.isNotBlank() && dept.isNotBlank()) {
                        val selectedStatus = StudentStatus.entries.firstOrNull { it.label == statusLabel }
                            ?: StudentStatus.ON_TRACK
                        onSave(
                            name,
                            code,
                            dept,
                            year,
                            gpaText.toDoubleOrNull()?.coerceIn(0.0, 4.0) ?: 3.5,
                            attendanceText.toIntOrNull()?.coerceIn(0, 100) ?: 90,
                            selectedStatus,
                            notes
                        )
                    }
                },
                enabled = name.isNotBlank() && code.isNotBlank() && dept.isNotBlank(),
                modifier = Modifier.testTag("confirm_student_save_button")
            ) {
                Text(if (initial == null) "Add Student" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

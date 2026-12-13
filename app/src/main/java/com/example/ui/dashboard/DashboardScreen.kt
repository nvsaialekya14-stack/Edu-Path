package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiReport
import com.example.data.model.DataState
import com.example.data.model.EduPathDestination
import com.example.data.model.ManagedStudent
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.CompetencyBarChart
import com.example.ui.components.GpaTrajectoryChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SkillBarMetric
import com.example.ui.components.destinationIcon
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal600
import com.example.ui.theme.Teal700

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    profileState: DataState<StudentProfile>,
    studentsState: DataState<List<ManagedStudent>>,
    reportsState: DataState<List<AiReport>>,
    photoUrl: String?,
    isWideScreen: Boolean,
    onNavigate: (EduPathDestination) -> Unit,
    onUpdateProfile: (
        fullName: String,
        university: String,
        major: String,
        academicYear: String,
        gpa: Double,
        attendancePercent: Int,
        creditsCompleted: Int,
        creditsTotal: Int,
        careerGoal: String,
        skillsCsv: String
    ) -> Unit,
    onRecordSemesterGpa: (existingGpas: List<Double>, newGpa: Double) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddGpaDialog by remember { mutableStateOf(false) }
    var selectedReport by remember { mutableStateOf<AiReport?>(null) }

    val profile = (profileState as? DataState.Success)?.data
    val students = (studentsState as? DataState.Success)?.data.orEmpty()
    val reports = (reportsState as? DataState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_scroll_list"),
            contentPadding = PaddingValues(horizontal = if (isWideScreen) 24.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Student Profile Hero Banner
            item {
                when (profileState) {
                    is DataState.Loading -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Navy900)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Teal400)
                            }
                        }
                    }

                    is DataState.Error -> {
                        AiErrorBanner(message = profileState.message)
                    }

                    is DataState.Success -> {
                        StudentProfileHeroCard(
                            profile = profileState.data,
                            photoUrl = photoUrl,
                            onEditClick = { showEditProfileDialog = true }
                        )
                    }
                }
            }

            // 2. Academic KPI Grid
            if (profile != null) {
                item {
                    val creditRatio = (profile.creditsCompleted.toFloat() / profile.creditsTotal.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                    val kpis = listOf(
                        KpiMetricData(
                            label = "Cumulative GPA",
                            value = String.format("%.2f", profile.gpa),
                            footnote = "Scale 4.00",
                            accent = Teal600,
                            icon = Icons.Filled.Star
                        ),
                        KpiMetricData(
                            label = "Attendance",
                            value = "${profile.attendancePercent}%",
                            footnote = if (profile.attendancePercent >= 85) "Strong standing" else "Monitor closely",
                            accent = Emerald600,
                            icon = Icons.Filled.CheckCircle
                        ),
                        KpiMetricData(
                            label = "Degree Progress",
                            value = "${profile.creditsCompleted}/${profile.creditsTotal}",
                            footnote = "${(creditRatio * 100).toInt()}% credits earned",
                            accent = Navy700,
                            icon = Icons.Filled.School
                        ),
                        KpiMetricData(
                            label = "Saved AI Insights",
                            value = "${reports.size}",
                            footnote = "${students.size} students tracked",
                            accent = Amber600,
                            icon = Icons.Filled.AutoAwesome
                        )
                    )

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            kpis.forEach { metric ->
                                KpiMetricCard(metric = metric, modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KpiMetricCard(metric = kpis[0], modifier = Modifier.weight(1f))
                                KpiMetricCard(metric = kpis[1], modifier = Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KpiMetricCard(metric = kpis[2], modifier = Modifier.weight(1f))
                                KpiMetricCard(metric = kpis[3], modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 3. Progress Charts (GPA Trend + Skill Readiness)
                item {
                    val skillMetrics = remember(profile) {
                        val base = (profile.gpa / 4.0 * 100).toInt().coerceIn(55, 98)
                        listOf(
                            SkillBarMetric("Core CS", (base + 2).coerceAtMost(98)),
                            SkillBarMetric("AI / ML", (base - 6).coerceAtLeast(52)),
                            SkillBarMetric("Projects", (base + 4).coerceAtMost(99)),
                            SkillBarMetric("Resume", (base - 10).coerceAtLeast(50)),
                            SkillBarMetric("Interview", (base - 8).coerceAtLeast(54))
                        )
                    }

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SectionCard(
                                title = "GPA Progression",
                                subtitle = "Semester-by-semester academic trajectory",
                                trailing = {
                                    TextButton(
                                        onClick = { showAddGpaDialog = true },
                                        modifier = Modifier.testTag("log_semester_gpa_button")
                                    ) {
                                        Text("+ Log GPA", color = Teal600)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                GpaTrajectoryChart(semesterGpas = profile.semesterGpas)
                            }
                            SectionCard(
                                title = "Career Readiness Index",
                                subtitle = "Competency balance across core pillars",
                                modifier = Modifier.weight(1f)
                            ) {
                                CompetencyBarChart(metrics = skillMetrics)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SectionCard(
                                title = "GPA Progression",
                                subtitle = "Semester-by-semester academic trajectory",
                                trailing = {
                                    TextButton(
                                        onClick = { showAddGpaDialog = true },
                                        modifier = Modifier.testTag("log_semester_gpa_button")
                                    ) {
                                        Text("+ Log GPA", color = Teal600)
                                    }
                                }
                            ) {
                                GpaTrajectoryChart(semesterGpas = profile.semesterGpas)
                            }
                            SectionCard(
                                title = "Career Readiness Index",
                                subtitle = "Competency balance across core pillars"
                            ) {
                                CompetencyBarChart(metrics = skillMetrics)
                            }
                        }
                    }
                }
            }

            // 4. All 7 EduPath AI Modules Quick-Launch Hub
            item {
                val modules = EduPathDestination.entries.filter {
                    it != EduPathDestination.HOME && it != EduPathDestination.DASHBOARD
                }
                SectionCard(
                    title = "Intelligence Modules",
                    subtitle = "Launch any of the 7 specialized student workspaces"
                ) {
                    val columns = if (isWideScreen) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        modules.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { module ->
                                    ModuleQuickCard(
                                        destination = module,
                                        onClick = { onNavigate(module) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size < columns) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 5. Saved Cloud AI Reports
            item {
                SectionCard(
                    title = "Recent Cloud AI Insights",
                    subtitle = "Saved analyses synced to your personal Firestore workspace"
                ) {
                    if (reports.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Teal600,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No saved AI reports yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Run any AI module and tap \"Save to Cloud\" to build your personal portfolio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            reports.take(6).forEach { report ->
                                SavedReportRow(
                                    report = report,
                                    onClick = { selectedReport = report },
                                    onDelete = { onDeleteReport(report.id) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showEditProfileDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { fullName, univ, major, year, gpa, att, comp, tot, goal, skillsCsv ->
                onUpdateProfile(fullName, univ, major, year, gpa, att, comp, tot, goal, skillsCsv)
                showEditProfileDialog = false
            }
        )
    }

    if (showAddGpaDialog && profile != null) {
        var newGpaText by remember { mutableStateOf("3.85") }
        AlertDialog(
            onDismissRequest = { showAddGpaDialog = false },
            title = { Text("Log Semester GPA", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add a new semester GPA (0.00 to 4.00) to update your cloud-synced progression chart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newGpaText,
                        onValueChange = { newGpaText = it },
                        label = { Text("Semester GPA") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = newGpaText.toDoubleOrNull()?.coerceIn(0.0, 4.0)
                        if (parsed != null) {
                            onRecordSemesterGpa(profile.semesterGpas, parsed)
                            showAddGpaDialog = false
                        }
                    },
                    enabled = newGpaText.toDoubleOrNull() != null
                ) {
                    Text("Save GPA")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGpaDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    selectedReport?.let { report ->
        AlertDialog(
            onDismissRequest = { selectedReport = null },
            title = { Text(report.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Teal600.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${report.parsedModule.label}  •  Score: ${report.score}/100",
                            style = MaterialTheme.typography.labelMedium,
                            color = Teal700,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = report.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedReport = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentProfileHeroCard(
    profile: StudentProfile,
    photoUrl: String?,
    onEditClick: () -> Unit
) {
    val creditProgress = (profile.creditsCompleted.toFloat() / profile.creditsTotal.coerceAtLeast(1))
        .coerceIn(0f, 1f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Navy900,
        border = BorderStroke(1.dp, Navy800)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.15f))
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = stringResource(R.string.cd_student_avatar),
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(R.drawable.img_student_avatar_1797141055734),
                            error = painterResource(R.drawable.img_student_avatar_1797141055734),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.img_student_avatar_1797141055734),
                            contentDescription = stringResource(R.string.cd_student_avatar),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${profile.major} • ${profile.academicYear}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Teal400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = profile.university,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.cd_edit_item),
                        tint = PureWhite
                    )
                }
            }

            if (profile.careerGoal.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Target Career: ${profile.careerGoal}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "${(creditProgress * 100).toInt()}% Grad Ready",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Teal400
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { creditProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = Teal400,
                trackColor = PureWhite.copy(alpha = 0.2f)
            )

            if (profile.skills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    profile.skills.take(6).forEach { skill ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = skill,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class KpiMetricData(
    val label: String,
    val value: String,
    val footnote: String,
    val accent: Color,
    val icon: ImageVector
)

@Composable
private fun KpiMetricCard(
    metric: KpiMetricData,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = metric.accent.copy(alpha = 0.12f)
                ) {
                    Icon(
                        imageVector = metric.icon,
                        contentDescription = null,
                        tint = metric.accent,
                        modifier = Modifier
                            .padding(5.dp)
                            .size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = metric.value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metric.footnote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModuleQuickCard(
    destination: EduPathDestination,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_module_${destination.route}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Navy900
            ) {
                Icon(
                    imageVector = destinationIcon(destination),
                    contentDescription = null,
                    tint = Teal400,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = destination.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    destination.badge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Teal600.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Teal700,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = destination.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Teal600,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SavedReportRow(
    report: AiReport,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Teal600.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "${report.score}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Teal700,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${report.parsedModule.label} • ${report.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: StudentProfile,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        university: String,
        major: String,
        academicYear: String,
        gpa: Double,
        attendancePercent: Int,
        creditsCompleted: Int,
        creditsTotal: Int,
        careerGoal: String,
        skillsCsv: String
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(profile.fullName) }
    var university by remember { mutableStateOf(profile.university) }
    var major by remember { mutableStateOf(profile.major) }
    var academicYear by remember { mutableStateOf(profile.academicYear) }
    var gpaText by remember { mutableStateOf(String.format("%.2f", profile.gpa)) }
    var attendanceText by remember { mutableStateOf(profile.attendancePercent.toString()) }
    var creditsDoneText by remember { mutableStateOf(profile.creditsCompleted.toString()) }
    var creditsTotalText by remember { mutableStateOf(profile.creditsTotal.toString()) }
    var careerGoal by remember { mutableStateOf(profile.careerGoal) }
    var skillsCsv by remember { mutableStateOf(profile.skills.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Academic Profile", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = university,
                    onValueChange = { university = it },
                    label = { Text("University") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = major,
                    onValueChange = { major = it },
                    label = { Text("Major") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Academic Year") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = creditsDoneText,
                        onValueChange = { creditsDoneText = it },
                        label = { Text("Credits Done") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = creditsTotalText,
                        onValueChange = { creditsTotalText = it },
                        label = { Text("Total Credits") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = careerGoal,
                    onValueChange = { careerGoal = it },
                    label = { Text("Career Goal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = skillsCsv,
                    onValueChange = { skillsCsv = it },
                    label = { Text("Skills (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        fullName.ifBlank { profile.fullName },
                        university.ifBlank { profile.university },
                        major.ifBlank { profile.major },
                        academicYear.ifBlank { profile.academicYear },
                        gpaText.toDoubleOrNull()?.coerceIn(0.0, 4.0) ?: profile.gpa,
                        attendanceText.toIntOrNull()?.coerceIn(0, 100) ?: profile.attendancePercent,
                        creditsDoneText.toIntOrNull()?.coerceIn(0, 250) ?: profile.creditsCompleted,
                        creditsTotalText.toIntOrNull()?.coerceIn(1, 250) ?: profile.creditsTotal,
                        careerGoal,
                        skillsCsv
                    )
                },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

package com.example.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiReport
import com.example.data.model.DataState
import com.example.data.model.EduPathDestination
import com.example.data.model.ManagedStudent
import com.example.data.model.StudentProfile
import com.example.ui.components.ScoreBadgePill
import com.example.ui.components.SectionCard
import com.example.ui.components.destinationIcon
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal600
import com.example.ui.theme.Teal700

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeHubScreen(
    profileState: DataState<StudentProfile>,
    studentsState: DataState<List<ManagedStudent>>,
    reportsState: DataState<List<AiReport>>,
    isWideScreen: Boolean,
    onNavigate: (EduPathDestination) -> Unit
) {
    val profile = (profileState as? DataState.Success)?.data
    val students = (studentsState as? DataState.Success)?.data.orEmpty()
    val reports = (reportsState as? DataState.Success)?.data.orEmpty()
    val modules = EduPathDestination.entries.filter {
        it != EduPathDestination.HOME && it != EduPathDestination.DASHBOARD
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isWideScreen) 24.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Welcome Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Navy900)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_welcome_hero_1797141056143),
                        contentDescription = stringResource(R.string.cd_welcome_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Navy950.copy(alpha = 0.45f), Navy950.copy(alpha = 0.9f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Teal600.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, Teal400.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Teal400,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "EduPath AI Platform Home",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                            }
                        }

                        Text(
                            text = "Welcome back, ${profile?.fullName ?: "Scholar"}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "${profile?.major ?: "College Intelligence Workspace"} • ${profile?.university ?: "Cloud Synced"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite.copy(alpha = 0.82f)
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigate(EduPathDestination.DASHBOARD) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Teal600,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier.testTag("home_open_dashboard_button")
                            ) {
                                Icon(Icons.Filled.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Dashboard", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(EduPathDestination.STUDENT_MANAGEMENT) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("home_open_students_button")
                            ) {
                                Icon(Icons.Filled.Groups, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Students", color = PureWhite, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Snapshot Pills (4-across on wide screens, 2x2 on narrow phones)
            item {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScoreBadgePill("GPA", String.format("%.2f", profile?.gpa ?: 3.78), Teal600, Modifier.weight(1f))
                        ScoreBadgePill("Attendance", "${profile?.attendancePercent ?: 94}%", Emerald600, Modifier.weight(1f))
                        ScoreBadgePill("Students", "${students.size}", Navy700, Modifier.weight(1f))
                        ScoreBadgePill("AI Reports", "${reports.size}", Amber600, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScoreBadgePill("GPA", String.format("%.2f", profile?.gpa ?: 3.78), Teal600, Modifier.weight(1f))
                            ScoreBadgePill("Attendance", "${profile?.attendancePercent ?: 94}%", Emerald600, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScoreBadgePill("Students", "${students.size}", Navy700, Modifier.weight(1f))
                            ScoreBadgePill("AI Reports", "${reports.size}", Amber600, Modifier.weight(1f))
                        }
                    }
                }
            }

            // All 7 Modules Directory
            item {
                SectionCard(
                    title = "Explore All 7 EduPath AI Modules",
                    subtitle = "Tap any workspace to launch interactive forms, charts, and Gemini AI guidance"
                ) {
                    val columns = if (isWideScreen) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        modules.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { dest ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onNavigate(dest) }
                                            .testTag("home_module_${dest.route}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Navy900
                                            ) {
                                                Icon(
                                                    imageVector = destinationIcon(dest),
                                                    contentDescription = null,
                                                    tint = Teal400,
                                                    modifier = Modifier
                                                        .padding(10.dp)
                                                        .size(20.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dest.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = dest.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = Teal700,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size < columns) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

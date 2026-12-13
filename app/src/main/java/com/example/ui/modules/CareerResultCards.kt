package com.example.ui.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiModuleType
import com.example.data.model.AiReport
import com.example.data.model.CareerRecommendationSuite
import com.example.data.model.CareerRoadmapMonth
import com.example.data.model.CareerTrackResult
import com.example.data.model.SuitabilityCriterion
import com.example.data.model.formatSingleCareerTrackReport
import com.example.ui.components.SaveReportButton
import com.example.ui.components.SectionCard
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal600
import com.example.ui.theme.Teal700

@Composable
internal fun CareerSuiteSummaryCard(
    suite: CareerRecommendationSuite,
    isCloudSynced: Boolean,
    onRequestGoogleSignIn: (() -> Unit)?
) {
    SectionCard(
        title = "Top ${suite.recommendations.size} AI Career Recommendations",
        subtitle = "Generated live with Gemini AI using transparent suitability scoring",
        trailing = {
            if (suite.savedToFirestore) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Emerald600.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Emerald600.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = "Saved to Firestore",
                            tint = Emerald600,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Saved to Firestore",
                            style = MaterialTheme.typography.labelMedium,
                            color = Emerald600
                        )
                    }
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = suite.executiveSummary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Insights,
                        contentDescription = null,
                        tint = Navy700,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Transparent Suitability Scoring Criteria",
                            style = MaterialTheme.typography.labelLarge,
                            color = Navy900
                        )
                        Text(
                            text = suite.scoringMethodology,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!isCloudSynced && onRequestGoogleSignIn != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sign in with Google to automatically save career recommendations to Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = onRequestGoogleSignIn,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal700),
                        border = BorderStroke(1.dp, Teal600)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign In & Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CareerRecommendationCard(
    rankIndex: Int,
    track: CareerTrackResult,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    val matchColor = when {
        track.matchScore >= 85 -> Emerald600
        track.matchScore >= 70 -> Teal600
        else -> Amber600
    }

    SectionCard(
        title = "#${rankIndex + 1}  ${track.roleTitle}",
        subtitle = "${track.salaryRange}  •  ${track.growthOutlook}",
        trailing = {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = matchColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, matchColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${track.matchScore}% Match",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = matchColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.testTag("career_result_card_$rankIndex"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Overall Suitability Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Overall Suitability Score",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${track.matchScore} / 100",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = matchColor
                    )
                }
                LinearProgressIndicator(
                    progress = { (track.matchScore / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = matchColor,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    strokeCap = StrokeCap.Round
                )
            }

            // Why This Career Matches
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Why This Career Matches Your Profile",
                    style = MaterialTheme.typography.titleSmall,
                    color = Navy900
                )
                Text(
                    text = track.rationale,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Transparent Criteria Breakdown
            if (track.criteriaBreakdown.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Suitability Breakdown by Criterion",
                            style = MaterialTheme.typography.titleSmall,
                            color = Navy900
                        )
                        track.criteriaBreakdown.forEach { criterion ->
                            CriterionProgressRow(criterion = criterion)
                        }
                    }
                }
            }

            // Aligned Skills & Missing Skills
            if (track.alignedSkills.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Aligned Skills You Already Have",
                        style = MaterialTheme.typography.labelLarge,
                        color = Emerald600
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        track.alignedSkills.forEach { skill ->
                            CareerSkillPill(skill, Emerald600)
                        }
                    }
                }
            }

            if (track.missingSkills.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Missing Skills to Acquire",
                        style = MaterialTheme.typography.labelLarge,
                        color = Amber600
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        track.missingSkills.forEach { gap ->
                            CareerSkillPill(gap, Amber600)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Courses & Certifications
            if (track.recommendedCourses.isNotEmpty()) {
                CareerResourceListSection(
                    title = "Recommended Courses & Certifications",
                    icon = Icons.Filled.MenuBook,
                    accent = Navy700,
                    items = track.recommendedCourses
                )
            }

            // Practical Portfolio Projects
            if (track.practicalProjects.isNotEmpty()) {
                CareerResourceListSection(
                    title = "Practical Portfolio Projects",
                    icon = Icons.Filled.Build,
                    accent = Teal700,
                    items = track.practicalProjects
                )
            }

            // Personalized 3-Month Learning Roadmap
            if (track.roadmap3Month.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = Navy900,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Personalized 3-Month Learning Roadmap",
                            style = MaterialTheme.typography.titleSmall,
                            color = Navy900
                        )
                    }
                    track.roadmap3Month.forEachIndexed { monthIdx, month ->
                        RoadmapMonthCard(monthIndex = monthIdx, month = month)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                SaveReportButton(
                    testTag = "save_career_report_$rankIndex",
                    onClick = {
                        onSaveReport(
                            AiModuleType.CAREER,
                            "Career #${rankIndex + 1}: ${track.roleTitle}",
                            "${track.matchScore}% match • ${track.salaryRange} • ${track.growthOutlook}",
                            formatSingleCareerTrackReport(track),
                            track.matchScore
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun CriterionProgressRow(criterion: SuitabilityCriterion) {
    val barColor = when {
        criterion.score >= 85 -> Emerald600
        criterion.score >= 70 -> Teal600
        else -> Amber600
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = criterion.criterion,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${criterion.score}%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { (criterion.score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            strokeCap = StrokeCap.Round
        )
        if (criterion.reason.isNotBlank()) {
            Text(
                text = criterion.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CareerResourceListSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    items: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Navy900
            )
        }
        items.forEach { entry ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Text(
                    text = entry,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RoadmapMonthCard(
    monthIndex: Int,
    month: CareerRoadmapMonth
) {
    val badgeBg = when (monthIndex) {
        0 -> Navy900
        1 -> Navy700
        else -> Teal700
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = month.monthLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = month.focusTheme,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            month.milestones.forEach { milestone ->
                Text(
                    text = "• $milestone",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (month.deliverable.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Teal600.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = Teal700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Deliverable: ${month.deliverable}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Teal700
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SavedCareerHistoryCard(
    savedReports: List<AiReport>,
    isCloudSynced: Boolean,
    onOpenReport: (AiReport) -> Unit
) {
    if (savedReports.isEmpty()) return

    SectionCard(
        title = if (isCloudSynced) "Saved Career Reports (Firestore)" else "Saved Career Reports (Session)",
        subtitle = "Previously generated career analyses saved to your account"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            savedReports.take(5).forEach { report ->
                Surface(
                    onClick = { onOpenReport(report) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = Navy700,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = report.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Teal600.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${report.score}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Teal700,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerSkillPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

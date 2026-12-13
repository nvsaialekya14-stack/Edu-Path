package com.example.ui.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiModuleType
import com.example.data.model.AiTaskState
import com.example.data.model.InterviewChatMessage
import com.example.data.model.StudentProfile
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.PrimaryAiActionButton
import com.example.ui.components.SaveReportButton
import com.example.ui.components.SectionCard
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal600
import com.example.ui.theme.Teal700

@Composable
fun InterviewPrepScreen(
    profile: StudentProfile?,
    messages: List<InterviewChatMessage>,
    streamingState: AiTaskState<String>,
    questionBankState: AiTaskState<String>,
    onBack: () -> Unit,
    onStartMock: (targetRole: String, interviewType: String, difficulty: String) -> Unit,
    onSendAnswer: (targetRole: String, interviewType: String, difficulty: String, answer: String) -> Unit,
    onGenerateQuestionBank: (targetRole: String, interviewType: String, difficulty: String) -> Unit,
    onSaveReport: (AiModuleType, String, String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var targetRole by rememberSaveable {
        mutableStateOf(profile?.careerGoal?.ifBlank { "Software Engineer Intern" } ?: "Software Engineer Intern")
    }
    var interviewType by rememberSaveable { mutableStateOf("Technical + Coding") }
    var difficulty by rememberSaveable { mutableStateOf("Standard (Big Tech)") }
    var draftAnswer by rememberSaveable { mutableStateOf("") }

    val types = listOf("Technical + Coding", "Behavioral (STAR)", "System Design", "Data / ML Case")
    val difficulties = listOf("Campus Intern", "Standard (Big Tech)", "Senior Bar")
    val isBusy = streamingState is AiTaskState.Loading || streamingState is AiTaskState.Streaming

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1200.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ModuleHeaderBanner(
                    title = "AI Interview Preparation",
                    subtitle = "Practice real-time multi-turn mock interviews with live rubric coaching or generate high-yield role question banks.",
                    icon = Icons.Filled.RecordVoiceOver,
                    badgeLabel = "Gemini Live Interview Coach"
                )
            }

            // Mode Switcher
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Live Mock Interview", "Question Bank").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            // Shared Configuration Card
            item {
                SectionCard(
                    title = "Interview Session Setup",
                    subtitle = "Configure target role, track, and difficulty"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = targetRole,
                            onValueChange = { targetRole = it },
                            label = { Text("Target Role") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("interview_role_input")
                        )
                        ChoiceChipGroup(
                            label = "Interview Format",
                            options = types,
                            selected = interviewType,
                            onSelected = { interviewType = it }
                        )
                        ChoiceChipGroup(
                            label = "Difficulty Calibration",
                            options = difficulties,
                            selected = difficulty,
                            onSelected = { difficulty = it }
                        )

                        if (selectedTab == 0) {
                            Button(
                                onClick = { onStartMock(targetRole, interviewType, difficulty) },
                                enabled = targetRole.isNotBlank() && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Teal600, contentColor = PureWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("start_mock_interview_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (messages.isEmpty()) "Start Live Mock Interview" else "Restart Mock Interview",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            PrimaryAiActionButton(
                                text = "Generate High-Yield Question Bank",
                                loading = questionBankState is AiTaskState.Loading || questionBankState is AiTaskState.Streaming,
                                enabled = targetRole.isNotBlank(),
                                testTag = "generate_question_bank_button",
                                onClick = { onGenerateQuestionBank(targetRole, interviewType, difficulty) }
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                // Live Mock Interview Transcript
                if (messages.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Live Interview Transcript",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SaveReportButton(
                                testTag = "save_interview_transcript_button",
                                onClick = {
                                    val transcript = messages.joinToString("\n\n") { m ->
                                        val speaker = if (m.fromUser) "Candidate" else "AI Interviewer"
                                        "$speaker:\n${m.text}"
                                    }
                                    onSaveReport(
                                        AiModuleType.INTERVIEW,
                                        "Mock Interview: $targetRole",
                                        "$interviewType ($difficulty) • ${messages.size} turns",
                                        transcript,
                                        85
                                    )
                                }
                            )
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        InterviewBubble(message = msg)
                    }
                }

                when (streamingState) {
                    is AiTaskState.Loading -> {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Teal600
                                )
                                Text(
                                    text = "Interviewer is evaluating & formulating next question...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is AiTaskState.Streaming -> {
                        item {
                            InterviewBubble(
                                message = InterviewChatMessage(
                                    id = "streaming",
                                    fromUser = false,
                                    text = streamingState.partialText
                                )
                            )
                        }
                    }

                    is AiTaskState.Error -> {
                        item { AiErrorBanner(message = streamingState.message) }
                    }

                    else -> Unit
                }

                // Candidate Reply Composer
                if (messages.isNotEmpty() || isBusy) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            OutlinedTextField(
                                value = draftAnswer,
                                onValueChange = { draftAnswer = it },
                                placeholder = { Text("Type your STAR or technical answer...") },
                                minLines = 2,
                                maxLines = 5,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("interview_answer_input")
                            )
                            IconButton(
                                onClick = {
                                    val answer = draftAnswer.trim()
                                    if (answer.isNotEmpty()) {
                                        draftAnswer = ""
                                        onSendAnswer(targetRole, interviewType, difficulty, answer)
                                    }
                                },
                                enabled = draftAnswer.isNotBlank() && !isBusy,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Navy900,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("interview_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_message)
                                )
                            }
                        }
                    }
                }
            } else {
                // Question Bank Output
                when (questionBankState) {
                    is AiTaskState.Idle -> Unit
                    is AiTaskState.Loading -> {
                        item {
                            SectionCard(
                                title = "Curating High-Yield Questions...",
                                subtitle = "$targetRole • $interviewType"
                            ) {
                                Text(
                                    text = "Building model frameworks and scoring rubrics...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is AiTaskState.Streaming -> {
                        item {
                            SectionCard(
                                title = "Question Bank (Live)",
                                subtitle = "Streaming from Gemini AI"
                            ) {
                                Text(
                                    text = questionBankState.partialText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        item {
                            SectionCard(
                                title = "$targetRole Prep Sheet",
                                subtitle = "$interviewType • $difficulty",
                                trailing = {
                                    SaveReportButton(
                                        testTag = "save_question_bank_button",
                                        onClick = {
                                            onSaveReport(
                                                AiModuleType.INTERVIEW,
                                                "Prep Sheet: $targetRole",
                                                "$interviewType ($difficulty)",
                                                questionBankState.data,
                                                90
                                            )
                                        }
                                    )
                                }
                            ) {
                                Text(
                                    text = questionBankState.data,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    is AiTaskState.Error -> {
                        item {
                            AiErrorBanner(
                                message = questionBankState.message,
                                onRetry = { onGenerateQuestionBank(targetRole, interviewType, difficulty) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun InterviewBubble(message: InterviewChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 620.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 18.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 18.dp
            ),
            color = if (message.fromUser) Navy900 else MaterialTheme.colorScheme.surface,
            border = if (message.fromUser) null else BorderStroke(1.dp, Teal600.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (message.fromUser) "You (Candidate)" else "EduPath AI Interviewer",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.fromUser) PureWhite.copy(alpha = 0.72f) else Teal700
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.fromUser) PureWhite else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

package com.example.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOut
import com.example.data.model.AiModuleType
import com.example.data.model.DataState
import com.example.data.model.EduPathDestination
import com.example.ui.components.destinationIcon
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.home.HomeHubScreen
import com.example.ui.modules.AdmissionAssistantScreen
import com.example.ui.modules.CareerEngineScreen
import com.example.ui.modules.InterviewPrepScreen
import com.example.ui.modules.LearningPathScreen
import com.example.ui.modules.PerformancePredictionScreen
import com.example.ui.modules.ResumeAnalyzerScreen
import com.example.ui.modules.StudentManagementScreen
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal600
import com.example.ui.viewmodel.EduPathWorkspaceController
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduPathAppShell(
    controller: EduPathWorkspaceController,
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    onRequestGoogleSignIn: (() -> Unit)? = null,
    onExitToWelcome: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentDestination by controller.currentDestination.collectAsStateWithLifecycle()
    val profileState by controller.profileState.collectAsStateWithLifecycle()
    val studentsState by controller.studentsState.collectAsStateWithLifecycle()
    val reportsState by controller.reportsState.collectAsStateWithLifecycle()
    val snackbarMessage by controller.snackbarMessage.collectAsStateWithLifecycle()

    val admissionState by controller.admissionState.collectAsStateWithLifecycle()
    val performanceState by controller.performanceState.collectAsStateWithLifecycle()
    val careerState by controller.careerState.collectAsStateWithLifecycle()
    val resumeState by controller.resumeState.collectAsStateWithLifecycle()
    val learningPathState by controller.learningPathState.collectAsStateWithLifecycle()
    val interviewMessages by controller.interviewMessages.collectAsStateWithLifecycle()
    val interviewStreamingState by controller.interviewStreamingState.collectAsStateWithLifecycle()
    val questionBankState by controller.questionBankState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            controller.clearSnackbar()
        }
    }

    val profile = (profileState as? DataState.Success)?.data
    val studentName = profile?.fullName ?: userDisplayName ?: "Student"
    val studentEmail = if (controller.isCloudSynced) {
        profile?.email?.ifBlank { userEmail } ?: userEmail.orEmpty()
    } else {
        "Local Preview • Sign in to sync"
    }

    val handleFooterAction: () -> Unit = {
        if (controller.isCloudSynced) {
            signOut(credentialManager = credentialManager, scope = scope)
        } else {
            onExitToWelcome?.invoke()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        val screenContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                if (!controller.isCloudSynced && onRequestGoogleSignIn != null) {
                    LocalPreviewSyncBanner(onSignInClick = onRequestGoogleSignIn)
                }
                if (!isWideScreen) {
                    MobileModuleNavigationStrip(
                        selected = currentDestination,
                        onSelect = { controller.navigateTo(it) }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (currentDestination) {
                        EduPathDestination.HOME -> HomeHubScreen(
                            profileState = profileState,
                            studentsState = studentsState,
                            reportsState = reportsState,
                            isWideScreen = isWideScreen,
                            onNavigate = { controller.navigateTo(it) }
                        )

                        EduPathDestination.DASHBOARD -> DashboardScreen(
                            profileState = profileState,
                            studentsState = studentsState,
                            reportsState = reportsState,
                            photoUrl = userPhotoUrl,
                            isWideScreen = isWideScreen,
                            onNavigate = { controller.navigateTo(it) },
                            onUpdateProfile = { name, univ, major, year, gpa, att, comp, tot, goal, skills ->
                                controller.updateProfile(name, univ, major, year, gpa, att, comp, tot, goal, skills)
                            },
                            onRecordSemesterGpa = { existing, newGpa ->
                                controller.recordSemesterGpa(existing, newGpa)
                            },
                            onDeleteReport = { controller.deleteAiReport(it) }
                        )

                        EduPathDestination.ADMISSION_ASSISTANT -> AdmissionAssistantScreen(
                            profile = profile,
                            state = admissionState,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onAnalyze = { deg, reg, gpa, tests, bud, res ->
                                controller.runAdmissionAssistant(deg, reg, gpa, tests, bud, res)
                            },
                            onSaveReport = { mod, title, sum, body, score ->
                                controller.saveAiReport(mod, title, sum, body, score)
                            }
                        )

                        EduPathDestination.PERFORMANCE_PREDICTION -> PerformancePredictionScreen(
                            profile = profile,
                            state = performanceState,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onPredict = { gpa, hrs, att, asgn, diff, extra, target ->
                                controller.runPerformancePrediction(gpa, hrs, att, asgn, diff, extra, target)
                            },
                            onSaveReport = { mod, title, sum, body, score ->
                                controller.saveAiReport(mod, title, sum, body, score)
                            }
                        )

                        EduPathDestination.CAREER_ENGINE -> CareerEngineScreen(
                            profile = profile,
                            state = careerState,
                            savedReports = ((reportsState as? DataState.Success)?.data.orEmpty())
                                .filter { it.parsedModule == AiModuleType.CAREER },
                            isCloudSynced = controller.isCloudSynced,
                            onRequestGoogleSignIn = onRequestGoogleSignIn,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onRecommend = { input ->
                                controller.runCareerRecommendation(input)
                            },
                            onSaveReport = { mod, title, sum, body, score ->
                                controller.saveAiReport(mod, title, sum, body, score)
                            }
                        )

                        EduPathDestination.STUDENT_MANAGEMENT -> StudentManagementScreen(
                            studentsState = studentsState,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onAddStudent = { name, code, dept, year, gpa, att, status, notes ->
                                controller.addStudent(name, code, dept, year, gpa, att, status, notes)
                            },
                            onUpdateStudent = { id, name, code, dept, year, gpa, att, status, notes ->
                                controller.updateStudent(id, name, code, dept, year, gpa, att, status, notes)
                            },
                            onDeleteStudent = { controller.deleteStudent(it) }
                        )

                        EduPathDestination.RESUME_ANALYZER -> ResumeAnalyzerScreen(
                            profile = profile,
                            state = resumeState,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onAnalyze = { role, level, text ->
                                controller.runResumeAnalyzer(role, level, text)
                            },
                            onSaveReport = { mod, title, sum, body, score ->
                                controller.saveAiReport(mod, title, sum, body, score)
                            }
                        )

                        EduPathDestination.LEARNING_PATH -> LearningPathScreen(
                            profile = profile,
                            state = learningPathState,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onGenerate = { topic, level, hrs, weeks, style ->
                                controller.runLearningPathGenerator(topic, level, hrs, weeks, style)
                            },
                            onSaveReport = { mod, title, sum, body, score ->
                                controller.saveAiReport(mod, title, sum, body, score)
                            }
                        )

                        EduPathDestination.INTERVIEW_PREP -> InterviewPrepScreen(
                            profile = profile,
                            messages = interviewMessages,
                            streamingState = interviewStreamingState,
                            questionBankState = questionBankState,
                            onBack = { controller.navigateTo(EduPathDestination.DASHBOARD) },
                            onStartMock = { role, type, diff ->
                                controller.startMockInterview(role, type, diff)
                            },
                            onSendAnswer = { role, type, diff, answer ->
                                controller.sendInterviewMessage(role, type, diff, answer)
                            },
                            onGenerateQuestionBank = { role, type, diff ->
                                controller.generateInterviewQuestionBank(role, type, diff)
                            },
                            onSaveReport = { mod, title, sum, body, score ->
                                controller.saveAiReport(mod, title, sum, body, score)
                            }
                        )
                    }
                }
            }
        }

        if (isWideScreen) {
            // Desktop-First Layout: Fixed-Width 250dp Navy Sidebar + Full-Viewport Content Right Pane
            Row(modifier = Modifier.fillMaxSize()) {
                FullEduPathSidebar(
                    selected = currentDestination,
                    studentName = studentName,
                    studentEmail = studentEmail,
                    isCloudSynced = controller.isCloudSynced,
                    onSelect = { controller.navigateTo(it) },
                    onFooterAction = handleFooterAction,
                    modifier = Modifier
                        .width(250.dp)
                        .fillMaxHeight()
                )
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = currentDestination.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            actions = {
                                TopQuickNavActions(
                                    currentDestination = currentDestination,
                                    onNavigate = { controller.navigateTo(it) }
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        screenContent()
                    }
                }
            }
        } else {
            // Mobile Layout: Full-Width Readable Content + Collapsible Navy Sidebar Drawer + Horizontal Quick Strip
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Navy900,
                        drawerContentColor = PureWhite,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.width(250.dp)
                    ) {
                        FullEduPathSidebar(
                            selected = currentDestination,
                            studentName = studentName,
                            studentEmail = studentEmail,
                            isCloudSynced = controller.isCloudSynced,
                            onSelect = { destination ->
                                controller.navigateTo(destination)
                                scope.launch { drawerState.close() }
                            },
                            onFooterAction = {
                                scope.launch { drawerState.close() }
                                handleFooterAction()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_sidebar_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = stringResource(R.string.cd_open_menu)
                                    )
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = currentDestination.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "EduPath AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Teal600
                                    )
                                }
                            },
                            actions = {
                                TopQuickNavActions(
                                    currentDestination = currentDestination,
                                    onNavigate = { controller.navigateTo(it) }
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        screenContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileModuleNavigationStrip(
    selected: EduPathDestination,
    onSelect: (EduPathDestination) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PureWhite,
        shadowElevation = 1.dp
    ) {
        Column {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(EduPathDestination.entries, key = { it.route }) { dest ->
                    val isSelected = selected == dest
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(dest) }
                            .testTag("nav_chip_${dest.route}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Navy900 else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Navy900 else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = destinationIcon(dest),
                                contentDescription = null,
                                tint = if (isSelected) Teal400 else Teal600,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = dest.shortTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun LocalPreviewSyncBanner(
    onSignInClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Navy900,
        contentColor = PureWhite
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
                tint = Teal400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Local Preview — Sign in with Google to sync to Firestore",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.92f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onSignInClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal600,
                    contentColor = PureWhite
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("preview_sync_google_button")
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Google Sync", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun TopQuickNavActions(
    currentDestination: EduPathDestination,
    onNavigate: (EduPathDestination) -> Unit
) {
    IconButton(
        onClick = { onNavigate(EduPathDestination.HOME) },
        modifier = Modifier.testTag("top_nav_home_button")
    ) {
        Icon(
            imageVector = Icons.Filled.Home,
            contentDescription = "Home",
            tint = if (currentDestination == EduPathDestination.HOME) Teal600 else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    IconButton(
        onClick = { onNavigate(EduPathDestination.DASHBOARD) },
        modifier = Modifier.testTag("top_nav_dashboard_button")
    ) {
        Icon(
            imageVector = Icons.Filled.Dashboard,
            contentDescription = "Dashboard",
            tint = if (currentDestination == EduPathDestination.DASHBOARD) Teal600 else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FullEduPathSidebar(
    selected: EduPathDestination,
    studentName: String,
    studentEmail: String,
    isCloudSynced: Boolean,
    onSelect: (EduPathDestination) -> Unit,
    onFooterAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Navy900)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        // Brand Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Teal600.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Teal400.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = Teal400,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(22.dp)
                )
            }
            Column {
                Text(
                    text = "EduPath AI",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
                Text(
                    text = "Career & Academic Suite",
                    style = MaterialTheme.typography.labelSmall,
                    color = Teal400
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(10.dp))

        // Scrollable Sidebar Links: Home, Dashboard + all 7 modules
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "WORKSPACE",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
            SidebarNavItem(
                destination = EduPathDestination.HOME,
                isSelected = selected == EduPathDestination.HOME,
                onClick = { onSelect(EduPathDestination.HOME) }
            )
            SidebarNavItem(
                destination = EduPathDestination.DASHBOARD,
                isSelected = selected == EduPathDestination.DASHBOARD,
                onClick = { onSelect(EduPathDestination.DASHBOARD) }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "INTELLIGENCE MODULES (7)",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )

            EduPathDestination.entries
                .filter { it != EduPathDestination.HOME && it != EduPathDestination.DASHBOARD }
                .forEach { dest ->
                    SidebarNavItem(
                        destination = dest,
                        isSelected = selected == dest,
                        onClick = { onSelect(dest) }
                    )
                }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(10.dp))

        // Student Footer & Sign Out / Welcome Action
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Navy950.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = studentName,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (studentEmail.isNotBlank()) {
                        Text(
                            text = studentEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onFooterAction,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = if (isCloudSynced) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                        contentDescription = if (isCloudSynced) stringResource(R.string.sign_out) else "Welcome & Login",
                        tint = Teal400
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    destination: EduPathDestination,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) Teal600 else Color.Transparent
    val contentColor = if (isSelected) PureWhite else PureWhite.copy(alpha = 0.88f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("sidebar_item_${destination.route}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = destinationIcon(destination),
            contentDescription = null,
            tint = if (isSelected) PureWhite else Teal400,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = destination.title,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        destination.badge?.let { badge ->
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isSelected) PureWhite.copy(alpha = 0.22f) else Navy800
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) PureWhite else Teal400,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

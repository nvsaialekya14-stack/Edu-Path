package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.EduPathDestination
import com.example.data.model.StudentRegistrationDraft
import com.example.ui.components.ChoiceChipGroup
import com.example.ui.components.destinationIcon
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal600
import com.example.ui.theme.Teal700

private enum class AuthFlowPage {
    WELCOME,
    LOGIN,
    REGISTER
}

@Composable
fun WelcomeAuthScreen(
    onAuthSuccess: (StudentRegistrationDraft?) -> Unit,
    onEnterPreviewWorkspace: (EduPathDestination, StudentRegistrationDraft?) -> Unit,
    attemptSilentAutoSignIn: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activePage by rememberSaveable { mutableStateOf(AuthFlowPage.WELCOME) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }

    // Attempt silent Google auto sign-in on startup using GetGoogleIdOption
    LaunchedEffect(attemptSilentAutoSignIn) {
        if (attemptSilentAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { onAuthSuccess(null) },
                onUnauthenticated = { /* Stay on Welcome portal */ },
                scope = scope
            )
        }
    }

    val launchGoogleAuth: (StudentRegistrationDraft?) -> Unit = { draft ->
        authStatusMessage = null
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                onAuthSuccess(draft)
            },
            onAuthError = { msg ->
                isSigningIn = false
                authStatusMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
                authStatusMessage = "Google Sign-In was dismissed. Choose a Google account for Cloud Sync, or use Local Preview below."
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy900)
            .safeDrawingPadding()
            .imePadding()
    ) {
        when (activePage) {
            AuthFlowPage.WELCOME -> WelcomeHomePage(
                onOpenLogin = {
                    authStatusMessage = null
                    activePage = AuthFlowPage.LOGIN
                },
                onOpenRegister = {
                    authStatusMessage = null
                    activePage = AuthFlowPage.REGISTER
                },
                onOpenDashboardPreview = {
                    onEnterPreviewWorkspace(EduPathDestination.DASHBOARD, null)
                },
                onOpenModulePreview = { module ->
                    onEnterPreviewWorkspace(module, null)
                }
            )

            AuthFlowPage.LOGIN -> StudentLoginPage(
                isSigningIn = isSigningIn,
                statusMessage = authStatusMessage,
                onBackToHome = {
                    authStatusMessage = null
                    activePage = AuthFlowPage.WELCOME
                },
                onSwitchToRegister = {
                    authStatusMessage = null
                    activePage = AuthFlowPage.REGISTER
                },
                onGoogleSignIn = { launchGoogleAuth(null) },
                onContinuePreview = {
                    onEnterPreviewWorkspace(EduPathDestination.DASHBOARD, null)
                }
            )

            AuthFlowPage.REGISTER -> StudentRegisterPage(
                isSigningIn = isSigningIn,
                statusMessage = authStatusMessage,
                onBackToHome = {
                    authStatusMessage = null
                    activePage = AuthFlowPage.WELCOME
                },
                onSwitchToLogin = {
                    authStatusMessage = null
                    activePage = AuthFlowPage.LOGIN
                },
                onRegisterWithGoogle = { draft -> launchGoogleAuth(draft) },
                onRegisterPreview = { draft ->
                    onEnterPreviewWorkspace(EduPathDestination.DASHBOARD, draft)
                }
            )
        }
    }
}

@Composable
private fun WelcomeHomePage(
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit,
    onOpenDashboardPreview: () -> Unit,
    onOpenModulePreview: (EduPathDestination) -> Unit
) {
    val modules = remember {
        EduPathDestination.entries.filter {
            it != EduPathDestination.HOME && it != EduPathDestination.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("welcome_scroll_container"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 1040.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Top Navigation Bar — weight(1f) on brand prevents Login/Register buttons from clipping on narrow phones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    .size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EduPath AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Education & Career AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = Teal400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenLogin,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("welcome_top_login_button")
                        ) {
                            Text(
                                text = "Login",
                                color = PureWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = onOpenRegister,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Teal600,
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("welcome_top_register_button")
                        ) {
                            Text(
                                text = "Register",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Hero Showcase (Responsive Split on Desktop/Tablet, Compact Above-the-Fold Stack on Mobile)
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroCopyAndCtas(
                            isWide = true,
                            onOpenLogin = onOpenLogin,
                            onOpenRegister = onOpenRegister,
                            onOpenDashboardPreview = onOpenDashboardPreview,
                            modifier = Modifier.weight(1.1f)
                        )
                        HeroBannerVisual(
                            bannerHeight = 230.dp,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                } else {
                    HeroBannerVisual(
                        bannerHeight = 152.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HeroCopyAndCtas(
                        isWide = false,
                        onOpenLogin = onOpenLogin,
                        onOpenRegister = onOpenRegister,
                        onOpenDashboardPreview = onOpenDashboardPreview,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Platform Capabilities: All 7 Modules Interactive Launcher
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "7 Integrated Intelligence Modules",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "Tap any module below to open its interactive workspace immediately, or sign in with Google to save everything to Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite.copy(alpha = 0.78f)
                    )

                    val cols = if (isWide) 2 else 1
                    modules.chunked(cols).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { mod ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenModulePreview(mod) }
                                        .testTag("welcome_module_${mod.route}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = PureWhite.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Teal600.copy(alpha = 0.25f)
                                        ) {
                                            Icon(
                                                imageVector = destinationIcon(mod),
                                                contentDescription = null,
                                                tint = Teal400,
                                                modifier = Modifier
                                                    .padding(10.dp)
                                                    .size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mod.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PureWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = mod.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PureWhite.copy(alpha = 0.74f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = Teal400,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (rowItems.size < cols) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun HeroBannerVisual(
    bannerHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(bannerHeight)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_welcome_hero_1797141056143),
            contentDescription = stringResource(R.string.cd_welcome_hero),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Navy950.copy(alpha = 0.72f))
                    )
                )
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            shape = RoundedCornerShape(50),
            color = Navy900.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, Teal400.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                    text = "Live Gemini AI + Firestore Sync",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HeroCopyAndCtas(
    isWide: Boolean,
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit,
    onOpenDashboardPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Navigate college, predict success, and launch your dream career.",
            style = if (isWide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
            color = PureWhite
        )
        Text(
            text = "Track GPA charts, shortlist universities, score your resume, manage student cohorts, and practice live AI mock interviews.",
            style = MaterialTheme.typography.bodyMedium,
            color = PureWhite.copy(alpha = 0.82f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenLogin,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal600,
                    contentColor = PureWhite
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("welcome_login_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Login", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
            }

            OutlinedButton(
                onClick = onOpenRegister,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, Teal400),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("welcome_register_button")
            ) {
                Icon(
                    Icons.Filled.PersonAdd,
                    contentDescription = null,
                    tint = Teal400,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Register",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenDashboardPreview)
                .testTag("welcome_explore_preview_button"),
            shape = RoundedCornerShape(14.dp),
            color = PureWhite.copy(alpha = 0.11f),
            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.24f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Dashboard,
                    contentDescription = null,
                    tint = Teal400,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Explore Dashboard & 7 Modules",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Teal400,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun StudentLoginPage(
    isSigningIn: Boolean,
    statusMessage: String?,
    onBackToHome: () -> Unit,
    onSwitchToRegister: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinuePreview: () -> Unit
) {
    BackHandler(onBack = onBackToHome)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBackToHome,
                modifier = Modifier.testTag("login_back_home_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Teal400)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Back to Home", color = PureWhite)
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Teal600.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Teal700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Student Login Portal",
                            style = MaterialTheme.typography.labelMedium,
                            color = Teal700
                        )
                    }
                }

                Text(
                    text = "Welcome back to EduPath AI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Navy900
                )
                Text(
                    text = "Sign in with Google to access your cloud-synced Firestore profile, academic charts, Smart Student Management cohort, and all 6 Gemini AI advisors.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Navy800.copy(alpha = 0.8f)
                )

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = onGoogleSignIn,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy900,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Signing in...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text(
                            text = stringResource(R.string.sign_in_google),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                HorizontalDivider(color = Navy900.copy(alpha = 0.1f))

                OutlinedButton(
                    onClick = onContinuePreview,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, Teal600),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_preview_dashboard_button")
                ) {
                    Icon(Icons.Filled.Dashboard, contentDescription = null, tint = Teal700, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Dashboard (Local Preview)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Teal700,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New student?",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy800.copy(alpha = 0.7f)
                    )
                    TextButton(
                        onClick = onSwitchToRegister,
                        modifier = Modifier.testTag("login_switch_to_register_button")
                    ) {
                        Text("Create Student Profile", color = Teal700)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = Teal600, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Google Sign-In syncs your data securely to Firebase Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy800.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentRegisterPage(
    isSigningIn: Boolean,
    statusMessage: String?,
    onBackToHome: () -> Unit,
    onSwitchToLogin: () -> Unit,
    onRegisterWithGoogle: (StudentRegistrationDraft) -> Unit,
    onRegisterPreview: (StudentRegistrationDraft) -> Unit
) {
    BackHandler(onBack = onBackToHome)

    var fullName by rememberSaveable { mutableStateOf("") }
    var university by rememberSaveable { mutableStateOf("Pacific Institute of Technology") }
    var major by rememberSaveable { mutableStateOf("Computer Science & AI") }
    var academicYear by rememberSaveable { mutableStateOf("Junior (Year 3)") }
    var gpaText by rememberSaveable { mutableStateOf("3.75") }
    var attendanceText by rememberSaveable { mutableStateOf("92") }
    var careerGoal by rememberSaveable { mutableStateOf("Software / ML Engineer") }
    var skillsCsv by rememberSaveable { mutableStateOf("Kotlin, Python, SQL, Machine Learning") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val yearOptions = listOf(
        "Freshman (Year 1)",
        "Sophomore (Year 2)",
        "Junior (Year 3)",
        "Senior (Year 4)",
        "Graduate"
    )

    fun buildValidatedDraft(): StudentRegistrationDraft? {
        return when {
            fullName.trim().isEmpty() -> {
                validationError = "Please enter your full name."
                null
            }
            university.trim().isEmpty() -> {
                validationError = "Please enter your university."
                null
            }
            major.trim().isEmpty() -> {
                validationError = "Please enter your academic major."
                null
            }
            else -> {
                validationError = null
                StudentRegistrationDraft(
                    fullName = fullName.trim(),
                    university = university.trim(),
                    major = major.trim(),
                    academicYear = academicYear,
                    gpa = gpaText.toDoubleOrNull()?.coerceIn(0.0, 4.0) ?: 3.75,
                    attendancePercent = attendanceText.toIntOrNull()?.coerceIn(0, 100) ?: 92,
                    careerGoal = careerGoal.trim(),
                    skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBackToHome,
                modifier = Modifier.testTag("register_back_home_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Teal400)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Back to Home", color = PureWhite)
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Teal600.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = Teal700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Student Registration • Syncs to Firestore",
                            style = MaterialTheme.typography.labelMedium,
                            color = Teal700
                        )
                    }
                }

                Text(
                    text = "Create Your Student Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Navy900
                )
                Text(
                    text = "Fill in your academic details below. Sign in with Google to save permanently to Firebase Firestore, or enter your Dashboard immediately in Local Preview.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Navy800.copy(alpha = 0.78f)
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g., Maya Lin") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_name_input")
                )

                OutlinedTextField(
                    value = university,
                    onValueChange = { university = it; validationError = null },
                    label = { Text("University / College *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_university_input")
                )

                OutlinedTextField(
                    value = major,
                    onValueChange = { major = it; validationError = null },
                    label = { Text("Major / Department *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_major_input")
                )

                ChoiceChipGroup(
                    label = "Academic Year",
                    options = yearOptions,
                    selected = academicYear,
                    onSelected = { academicYear = it }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = gpaText,
                        onValueChange = { gpaText = it },
                        label = { Text("GPA (0-4.0)") },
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

                OutlinedTextField(
                    value = careerGoal,
                    onValueChange = { careerGoal = it },
                    label = { Text("Target Career Goal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = skillsCsv,
                    onValueChange = { skillsCsv = it },
                    label = { Text("Core Skills (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )

                val displayError = validationError ?: statusMessage
                if (!displayError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        buildValidatedDraft()?.let { draft -> onRegisterWithGoogle(draft) }
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Teal600,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("register_submit_google_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Creating Profile...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text("Register & Sync with Google", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = {
                        buildValidatedDraft()?.let { draft -> onRegisterPreview(draft) }
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, Navy900),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("register_preview_submit_button")
                ) {
                    Text(
                        text = "Continue to Dashboard (Preview)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Navy900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already have an account?",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy800.copy(alpha = 0.7f)
                    )
                    TextButton(
                        onClick = onSwitchToLogin,
                        modifier = Modifier.testTag("register_switch_to_login_button")
                    ) {
                        Text("Sign In", color = Teal700)
                    }
                }
            }
        }
    }
}

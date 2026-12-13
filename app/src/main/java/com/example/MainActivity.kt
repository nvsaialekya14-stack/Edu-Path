package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.data.ai.EduPathAiService
import com.example.data.model.EduPathDestination
import com.example.data.model.StudentRegistrationDraft
import com.example.data.repository.EduPathRepository
import com.example.firebase.configureAppCheck
import com.example.ui.auth.WelcomeAuthScreen
import com.example.ui.navigation.EduPathAppShell
import com.example.ui.theme.EduPathTheme
import com.example.ui.viewmodel.EduPathViewModel
import com.example.ui.viewmodel.LocalPreviewWorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            EduPathTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EduPathRoot()
                }
            }
        }
    }
}

private data class PreviewSessionConfig(
    val sessionKey: Int,
    val initialDestination: EduPathDestination,
    val registrationDraft: StudentRegistrationDraft?
)

@Composable
private fun EduPathRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var pendingRegistration by remember { mutableStateOf<StudentRegistrationDraft?>(null) }
    var preferredDestination by remember { mutableStateOf(EduPathDestination.DASHBOARD) }
    var previewSession by remember { mutableStateOf<PreviewSessionConfig?>(null) }
    var previewSessionCounter by remember { mutableIntStateOf(0) }
    val user = currentUser

    if (user == null) {
        val activePreview = previewSession
        if (activePreview == null) {
            WelcomeAuthScreen(
                onAuthSuccess = { draft ->
                    pendingRegistration = draft
                    preferredDestination = EduPathDestination.DASHBOARD
                },
                onEnterPreviewWorkspace = { destination, draft ->
                    previewSessionCounter += 1
                    preferredDestination = destination
                    previewSession = PreviewSessionConfig(
                        sessionKey = previewSessionCounter,
                        initialDestination = destination,
                        registrationDraft = draft
                    )
                }
            )
        } else {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            key("preview_${activePreview.sessionKey}") {
                val previewViewModel: LocalPreviewWorkspaceViewModel = viewModel(
                    key = "preview_${activePreview.sessionKey}",
                    factory = viewModelFactory {
                        initializer {
                            LocalPreviewWorkspaceViewModel(
                                aiService = EduPathAiService(),
                                initialDestination = activePreview.initialDestination,
                                registrationDraft = activePreview.registrationDraft
                            )
                        }
                    }
                )
                EduPathAppShell(
                    controller = previewViewModel,
                    userDisplayName = activePreview.registrationDraft?.fullName ?: "Maya Lin",
                    userEmail = "Local Preview",
                    userPhotoUrl = null,
                    onRequestGoogleSignIn = {
                        val draftToSync = previewViewModel.currentProfileAsDraft()
                        preferredDestination = previewViewModel.currentDestination.value
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                pendingRegistration = draftToSync
                                previewSession = null
                            },
                            onAuthError = { /* User stays in interactive preview if Google Sign-In unavailable */ },
                            scope = scope
                        )
                    },
                    onExitToWelcome = {
                        previewSession = null
                    }
                )
            }
        }
    } else {
        // Strict Auth Gate: Firestore & EduPathRepository are ONLY instantiated when user != null
        val uid = user.uid
        val draftForSession = pendingRegistration
        val startDest = preferredDestination
        key(uid) {
            val viewModel: EduPathViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        EduPathViewModel(
                            repository = EduPathRepository(db),
                            aiService = EduPathAiService(),
                            currentUserId = uid,
                            initialDisplayName = user.displayName,
                            initialEmail = user.email,
                            registrationDraft = draftForSession,
                            initialDestination = startDest
                        )
                    }
                }
            )
            EduPathAppShell(
                controller = viewModel,
                userDisplayName = user.displayName,
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString()
            )
        }
    }
}

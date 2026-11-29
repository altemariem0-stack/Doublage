package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.FirestoreRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DubStudioScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.LocalShowcaseScreen
import com.example.ui.screens.OnlineRoomScreen
import com.example.ui.screens.PackCreatorScreen
import com.example.ui.screens.SavedDubsScreen
import com.example.ui.theme.DubTogetherTheme
import com.example.ui.theme.StageMidnight
import com.example.viewmodel.DubTogetherViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object DubRoutes {
    const val HOME = "home"
    const val STUDIO = "studio"
    const val LOCAL_SHOWCASE = "local_showcase"
    const val ONLINE_ROOM = "online_room"
    const val PACK_CREATOR = "pack_creator"
    const val SAVED_DUBS = "saved_dubs"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DubTogetherTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedDubApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Dub Star"
            )
        }
    }
}

@Composable
private fun AuthenticatedDubApp(
    currentUserId: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DubTogetherViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DubTogetherViewModel(
                    repository = FirestoreRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeRoomsState by viewModel.activeRooms.collectAsStateWithLifecycle()
    val savedDubsState by viewModel.savedDubs.collectAsStateWithLifecycle()
    val currentRoomState by viewModel.currentRoom.collectAsStateWithLifecycle()
    val roomTakes by viewModel.roomTakes.collectAsStateWithLifecycle()
    val roomVotes by viewModel.roomVotes.collectAsStateWithLifecycle()
    val liveAmp by viewModel.audioEngine.liveAmplitude.collectAsStateWithLifecycle()
    val isRecording by viewModel.audioEngine.isRecording.collectAsStateWithLifecycle()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(studioState.statusBanner) {
        val msg = studioState.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        containerColor = StageMidnight,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding() * 0f) // Edge-to-edge handled per screen via safeDrawing
        ) {
            NavHost(
                navController = navController,
                startDestination = DubRoutes.HOME
            ) {
                composable(DubRoutes.HOME) {
                    HomeLobbyScreen(
                        profileState = profileState,
                        activeRoomsState = activeRoomsState,
                        scenes = viewModel.allScenes(),
                        lang = studioState.lang,
                        noiseGateEnabled = studioState.noiseGateEnabled,
                        isBusy = studioState.isBusy,
                        onToggleLang = viewModel::toggleLanguage,
                        onToggleNoiseGate = viewModel::toggleNoiseGate,
                        onCreateOnlineRoom = { mode, sceneId, sec ->
                            viewModel.createOnlineRoom(mode, sceneId, sec) {
                                navController.navigate(DubRoutes.ONLINE_ROOM)
                            }
                        },
                        onJoinOnlineRoom = { code ->
                            viewModel.joinOnlineRoom(code) {
                                navController.navigate(DubRoutes.ONLINE_ROOM)
                            }
                        },
                        onOpenExistingRoom = { code ->
                            viewModel.openRoom(code)
                            navController.navigate(DubRoutes.ONLINE_ROOM)
                        },
                        onStartLocalParty = { mode, scene, players ->
                            viewModel.startLocalSession(mode, scene, players)
                            navController.navigate(DubRoutes.STUDIO)
                        },
                        onOpenPackCreator = {
                            navController.navigate(DubRoutes.PACK_CREATOR)
                        },
                        onOpenSavedDubs = {
                            navController.navigate(DubRoutes.SAVED_DUBS)
                        },
                        onSignOut = {
                            viewModel.stopAudio()
                            signOutUser(credentialManager, scope)
                        }
                    )
                }

                composable(DubRoutes.STUDIO) {
                    val session = studioState.localSession
                    if (session != null) {
                        DubStudioScreen(
                            session = session,
                            activeLineIndex = studioState.activeLineIndex,
                            activePlayerIndex = studioState.activePlayerIndex,
                            selectedEffect = studioState.selectedEffect,
                            liveAmplitude = liveAmp,
                            isRecording = isRecording,
                            isPlaying = isPlaying,
                            lang = studioState.lang,
                            onSelectLineAndPlayer = viewModel::selectLineAndPlayer,
                            onSelectEffect = viewModel::selectVoiceEffect,
                            onStartRecord = { viewModel.startRecordingLocalLine() },
                            onStopRecord = viewModel::stopRecording,
                            onPreviewTake = viewModel::playPcmPreview,
                            onStopAudio = viewModel::stopAudio,
                            onFinishToShowcase = {
                                navController.navigate(DubRoutes.LOCAL_SHOWCASE)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(DubRoutes.LOCAL_SHOWCASE) {
                    val session = studioState.localSession
                    if (session != null) {
                        LocalShowcaseScreen(
                            session = session,
                            liveAmplitude = liveAmp,
                            isPlaying = isPlaying,
                            isBusy = studioState.isBusy,
                            lang = studioState.lang,
                            onPlayTakes = viewModel::playSequentialTakes,
                            onStopAudio = viewModel::stopAudio,
                            onVotePlayer = viewModel::castLocalVote,
                            onSaveDub = { title, takesToSave ->
                                viewModel.saveLocalTakesToCloud(title, session.scene, session.mode, takesToSave)
                            },
                            onBackToStudio = { navController.popBackStack() },
                            onExitToHome = {
                                navController.popBackStack(DubRoutes.HOME, inclusive = false)
                            }
                        )
                    }
                }

                composable(DubRoutes.ONLINE_ROOM) {
                    OnlineRoomScreen(
                        roomState = currentRoomState,
                        takes = roomTakes,
                        votes = roomVotes,
                        currentUserId = currentUserId,
                        scenes = viewModel.allScenes(),
                        liveAmplitude = liveAmp,
                        isRecording = isRecording,
                        isPlaying = isPlaying,
                        lang = studioState.lang,
                        onSelectRole = viewModel::selectRoleInRoom,
                        onUpdateSettings = viewModel::updateOnlineRoomSettings,
                        onStartRecordingPhase = viewModel::startOnlineRound,
                        onRecordLine = viewModel::recordAndUploadOnlineTake,
                        onStopRecord = viewModel::stopRecording,
                        onPlayTakes = viewModel::playSequentialRoomTakes,
                        onPreviewAdpcm = viewModel::playAdpcmClip,
                        onStopAudio = viewModel::stopAudio,
                        onSubmitDone = viewModel::submitOnlinePlayerDone,
                        onAdvanceStatus = viewModel::advanceOnlineStatus,
                        onCastVote = viewModel::castOnlineVote,
                        onSaveRoomDub = viewModel::saveRoomTakesToCloud,
                        onCopyBanner = viewModel::setBanner,
                        onLeave = {
                            viewModel.leaveRoomView()
                            navController.popBackStack(DubRoutes.HOME, inclusive = false)
                        }
                    )
                }

                composable(DubRoutes.PACK_CREATOR) {
                    PackCreatorScreen(
                        lang = studioState.lang,
                        onCreateAndDub = { customScene ->
                            viewModel.addCustomScene(customScene)
                            viewModel.startLocalSession(
                                mode = com.example.model.PlayMode.SOLO,
                                scene = customScene,
                                playerNames = listOf(viewModel.getDisplayName())
                            )
                            navController.navigate(DubRoutes.STUDIO) {
                                popUpTo(DubRoutes.HOME)
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(DubRoutes.SAVED_DUBS) {
                    SavedDubsScreen(
                        dubsState = savedDubsState,
                        isPlaying = isPlaying,
                        lang = studioState.lang,
                        onPlayDub = viewModel::playSavedDub,
                        onStopAudio = viewModel::stopAudio,
                        onRenameDub = viewModel::renameSavedDub,
                        onDeleteDub = viewModel::deleteSavedDub,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

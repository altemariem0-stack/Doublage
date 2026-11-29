package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceStudioEngine
import com.example.data.FirestoreRepository
import com.example.model.AppLang
import com.example.model.BuiltInScenes
import com.example.model.DubScene
import com.example.model.GameRoom
import com.example.model.LocalPartySession
import com.example.model.PlayMode
import com.example.model.RecordedCueTake
import com.example.model.RoomTake
import com.example.model.RoomVote
import com.example.model.SavedDub
import com.example.model.UserProfile
import com.example.model.VoiceEffect
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StudioUiState(
    val lang: AppLang = AppLang.AR,
    val noiseGateEnabled: Boolean = true,
    val customScenes: List<DubScene> = emptyList(),
    val activeRoomCode: String? = null,
    val localSession: LocalPartySession? = null,
    val activeLineIndex: Int = 0,
    val activePlayerIndex: Int = 0,
    val selectedEffect: VoiceEffect = VoiceEffect.NORMAL,
    val statusBanner: String? = null,
    val isBusy: Boolean = false
)

class DubTogetherViewModel(
    private val repository: FirestoreRepository,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    val audioEngine = VoiceStudioEngine()

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (profile != null) {
                val lang = if (profile.preferredLang == "en") AppLang.EN else AppLang.AR
                _studioState.update { it.copy(lang = lang) }
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val savedDubs: StateFlow<UiState<List<SavedDub>>> = repository.observeSavedDubs(currentUserId)
        .map<List<SavedDub>, UiState<List<SavedDub>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing savedDubs", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load saved dubs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeRooms: StateFlow<UiState<List<GameRoom>>> = repository.observeActiveRooms(currentUserId)
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing activeRooms", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _roomCodeFlow = MutableStateFlow<String?>(null)

    @Suppress("OPT_IN_USAGE")
    val currentRoom: StateFlow<UiState<GameRoom?>> = _roomCodeFlow
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(null)
            else repository.observeRoom(code)
        }
        .map<GameRoom?, UiState<GameRoom?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing current room", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to observe room"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @Suppress("OPT_IN_USAGE")
    val roomTakes: StateFlow<List<RoomTake>> = _roomCodeFlow
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomTakes(code, currentUserId)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing takes", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @Suppress("OPT_IN_USAGE")
    val roomVotes: StateFlow<List<RoomVote>> = _roomCodeFlow
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomVotes(code, currentUserId)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing votes", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var recordJob: Job? = null
    private var playJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
        }
    }

    fun getDisplayName(): String {
        val state = userProfile.value
        return if (state is UiState.Success && state.data != null && state.data.displayName.isNotBlank()) {
            state.data.displayName
        } else {
            initialDisplayName.ifBlank { "Dub Star" }
        }
    }

    fun allScenes(): List<DubScene> = _studioState.value.customScenes + BuiltInScenes.all

    fun resolveScene(sceneId: String): DubScene =
        allScenes().firstOrNull { it.id == sceneId } ?: BuiltInScenes.findById(sceneId)

    fun toggleLanguage() {
        val next = if (_studioState.value.lang == AppLang.AR) AppLang.EN else AppLang.AR
        _studioState.update { it.copy(lang = next) }
        viewModelScope.launch {
            repository.updatePreferredLang(if (next == AppLang.AR) "ar" else "en")
        }
    }

    fun toggleNoiseGate() {
        _studioState.update { it.copy(noiseGateEnabled = !it.noiseGateEnabled) }
    }

    fun clearBanner() {
        _studioState.update { it.copy(statusBanner = null) }
    }

    fun setBanner(message: String) {
        _studioState.update { it.copy(statusBanner = message) }
    }

    // --- Local & Solo Game Session ---

    fun startLocalSession(mode: PlayMode, scene: DubScene, playerNames: List<String>) {
        val cleanNames = playerNames.mapIndexed { idx, n ->
            n.trim().ifBlank { "Player ${idx + 1}" }
        }.ifEmpty { listOf(getDisplayName()) }

        _studioState.update {
            it.copy(
                localSession = LocalPartySession(
                    mode = mode,
                    scene = scene,
                    playerNames = cleanNames
                ),
                activeLineIndex = 0,
                activePlayerIndex = 0,
                selectedEffect = VoiceEffect.NORMAL
            )
        }
    }

    fun addCustomScene(scene: DubScene) {
        _studioState.update {
            it.copy(customScenes = listOf(scene) + it.customScenes)
        }
    }

    fun selectLineAndPlayer(lineIndex: Int, playerIndex: Int) {
        val existingTake = _studioState.value.localSession?.takes?.firstOrNull {
            it.lineIndex == lineIndex && it.playerIndex == playerIndex
        }
        _studioState.update {
            it.copy(
                activeLineIndex = lineIndex,
                activePlayerIndex = playerIndex,
                selectedEffect = existingTake?.effect ?: it.selectedEffect
            )
        }
    }

    fun selectVoiceEffect(effect: VoiceEffect) {
        _studioState.update { state ->
            val session = state.localSession
            val updatedSession = if (session != null) {
                val updatedTakes = session.takes.map { take ->
                    if (take.lineIndex == state.activeLineIndex && take.playerIndex == state.activePlayerIndex) {
                        take.copy(effect = effect)
                    } else take
                }
                session.copy(takes = updatedTakes)
            } else null
            state.copy(selectedEffect = effect, localSession = updatedSession)
        }
    }

    fun startRecordingLocalLine(onRecorded: (ShortArray) -> Unit = {}) {
        stopAudio()
        recordJob = viewModelScope.launch {
            try {
                val pcm = audioEngine.recordClip(_studioState.value.noiseGateEnabled)
                if (pcm.isNotEmpty()) {
                    val state = _studioState.value
                    val durationMs = ((pcm.size.toLong() * 1000L) / VoiceStudioEngine.SAMPLE_RATE_RECORD)
                        .coerceAtLeast(300L)
                    val session = state.localSession
                    if (session != null) {
                        val cue = session.scene.cues.getOrNull(state.activeLineIndex)
                        val take = RecordedCueTake(
                            playerIndex = state.activePlayerIndex,
                            playerName = session.playerNames.getOrElse(state.activePlayerIndex) { "Player" },
                            lineIndex = state.activeLineIndex,
                            roleIndex = cue?.roleIndex ?: 0,
                            effect = state.selectedEffect,
                            pcm16k = pcm,
                            durationMs = durationMs
                        )
                        val filtered = session.takes.filterNot {
                            it.playerIndex == take.playerIndex && it.lineIndex == take.lineIndex
                        }
                        _studioState.update {
                            it.copy(localSession = session.copy(takes = filtered + take))
                        }
                    }
                    onRecorded(pcm)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recording failed", e)
                setBanner(e.localizedMessage ?: "Microphone error")
            }
        }
    }

    fun stopRecording() {
        audioEngine.stopRecording()
    }

    fun stopAudio() {
        audioEngine.stopRecording()
        audioEngine.stopPlayback()
        recordJob?.cancel()
        playJob?.cancel()
    }

    fun playPcmPreview(pcm16k: ShortArray, effect: VoiceEffect) {
        stopAudio()
        playJob = viewModelScope.launch {
            try {
                audioEngine.playProcessedClip(pcm16k, effect)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Playback error", e)
            }
        }
    }

    fun playAdpcmClip(audioB64: String, effect: VoiceEffect) {
        val pcm = audioEngine.decodeAdpcmBase64ToPcm16k(audioB64)
        playPcmPreview(pcm, effect)
    }

    fun playSequentialTakes(
        takes: List<RecordedCueTake>,
        onActiveCue: (lineIndex: Int, speakerName: String, effect: VoiceEffect) -> Unit,
        onFinished: () -> Unit
    ) {
        stopAudio()
        playJob = viewModelScope.launch {
            try {
                for (take in takes.sortedBy { it.lineIndex }) {
                    onActiveCue(take.lineIndex, take.playerName, take.effect)
                    audioEngine.playProcessedClip(take.pcm16k, take.effect)
                    delay(220)
                }
            } finally {
                onFinished()
            }
        }
    }

    fun playSequentialRoomTakes(
        takes: List<RoomTake>,
        onActiveCue: (lineIndex: Int, speakerName: String, effect: VoiceEffect) -> Unit,
        onFinished: () -> Unit
    ) {
        stopAudio()
        playJob = viewModelScope.launch {
            try {
                for (take in takes.sortedBy { it.lineIndex }) {
                    val effect = VoiceEffect.fromId(take.effect)
                    val pcm = audioEngine.decodeAdpcmBase64ToPcm16k(take.audioB64)
                    onActiveCue(take.lineIndex.toInt(), take.displayName, effect)
                    audioEngine.playProcessedClip(pcm, effect)
                    delay(220)
                }
            } finally {
                onFinished()
            }
        }
    }

    fun playSavedDub(dub: SavedDub, onActiveLine: (Int) -> Unit, onFinished: () -> Unit) {
        stopAudio()
        playJob = viewModelScope.launch {
            try {
                dub.audioChunks.forEachIndexed { idx, b64 ->
                    onActiveLine(idx)
                    val eff = VoiceEffect.fromId(dub.lineEffects.getOrElse(idx) { "NORMAL" })
                    val pcm = audioEngine.decodeAdpcmBase64ToPcm16k(b64)
                    audioEngine.playProcessedClip(pcm, eff)
                    delay(220)
                }
            } finally {
                onFinished()
            }
        }
    }

    fun castLocalVote(playerIndex: Int) {
        _studioState.update { state ->
            val session = state.localSession ?: return@update state
            val nextVotes = session.votes.toMutableMap()
            nextVotes[playerIndex] = (nextVotes[playerIndex] ?: 0) + 1
            state.copy(localSession = session.copy(votes = nextVotes))
        }
    }

    fun saveLocalTakesToCloud(
        title: String,
        scene: DubScene,
        mode: PlayMode,
        takes: List<RecordedCueTake>
    ) {
        if (takes.isEmpty()) return
        viewModelScope.launch {
            _studioState.update { it.copy(isBusy = true) }
            val sorted = takes.sortedBy { it.lineIndex }.take(6)
            val chunks = sorted.map { audioEngine.encodePcm16kToAdpcmBase64(it.pcm16k) }
                .filter { it.isNotBlank() }
            if (chunks.isEmpty()) {
                _studioState.update { it.copy(isBusy = false) }
                return@launch
            }
            val labels = sorted.map { take ->
                val cue = scene.cues.getOrNull(take.lineIndex)
                val prompt = if (_studioState.value.lang == AppLang.AR) cue?.promptAr else cue?.promptEn
                "${take.playerName}: ${prompt ?: "Line ${take.lineIndex + 1}"}".take(80)
            }
            val effects = sorted.map { it.effect.id }
            val totalMs = sorted.sumOf { it.durationMs }.coerceAtLeast(300L)
            val sceneTitle = if (_studioState.value.lang == AppLang.AR) scene.titleAr else scene.titleEn
            val effectSummary = sorted.map { it.effect.emoji }.distinct().joinToString(" ")

            val result = repository.saveDub(
                title = title,
                sceneId = scene.id,
                sceneTitle = sceneTitle,
                mode = mode.name,
                effectSummary = effectSummary.ifBlank { "NORMAL" },
                durationMs = totalMs,
                audioChunks = chunks,
                lineLabels = labels,
                lineEffects = effects
            )
            _studioState.update {
                it.copy(
                    isBusy = false,
                    statusBanner = if (result.isSuccess) {
                        if (it.lang == AppLang.AR) "تم حفظ الدبلجة في مكتبتك!" else "Dub saved to your vault!"
                    } else {
                        result.exceptionOrNull()?.localizedMessage ?: "Failed to save"
                    }
                )
            }
        }
    }

    fun renameSavedDub(dubId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameSavedDub(dubId, newTitle)
        }
    }

    fun deleteSavedDub(dubId: String) {
        viewModelScope.launch {
            repository.deleteSavedDub(dubId)
        }
    }

    // --- Online Multiplayer Room Actions ---

    fun createOnlineRoom(mode: PlayMode, sceneId: String, roundSeconds: Long, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _studioState.update { it.copy(isBusy = true) }
            val res = repository.createRoom(mode.name, sceneId, roundSeconds, getDisplayName())
            _studioState.update { it.copy(isBusy = false) }
            res.onSuccess { code ->
                _roomCodeFlow.value = code
                _studioState.update { it.copy(activeRoomCode = code) }
                onCreated(code)
            }.onFailure { err ->
                setBanner(err.localizedMessage ?: "Failed to create room")
            }
        }
    }

    fun joinOnlineRoom(code: String, onJoined: (String) -> Unit) {
        viewModelScope.launch {
            _studioState.update { it.copy(isBusy = true) }
            val res = repository.joinRoom(code, getDisplayName())
            _studioState.update { it.copy(isBusy = false) }
            res.onSuccess { cleanCode ->
                _roomCodeFlow.value = cleanCode
                _studioState.update { it.copy(activeRoomCode = cleanCode) }
                onJoined(cleanCode)
            }.onFailure { err ->
                setBanner(err.localizedMessage ?: "Room not found")
            }
        }
    }

    fun openRoom(code: String) {
        _roomCodeFlow.value = code
        _studioState.update { it.copy(activeRoomCode = code) }
    }

    fun leaveRoomView() {
        stopAudio()
        _roomCodeFlow.value = null
        _studioState.update { it.copy(activeRoomCode = null) }
    }

    fun updateOnlineRoomSettings(code: String, mode: PlayMode, sceneId: String, roundSeconds: Long) {
        viewModelScope.launch {
            repository.updateRoomSettings(code, mode.name, sceneId, roundSeconds)
        }
    }

    fun selectRoleInRoom(room: GameRoom, roleIndex: Long) {
        viewModelScope.launch {
            repository.selectPlayerRole(room, roleIndex)
        }
    }

    fun startOnlineRound(room: GameRoom) {
        viewModelScope.launch {
            repository.startRoomRecording(room)
        }
    }

    fun recordAndUploadOnlineTake(
        room: GameRoom,
        lineIndex: Int,
        roleIndex: Int,
        effect: VoiceEffect,
        onDone: (ShortArray) -> Unit
    ) {
        stopAudio()
        recordJob = viewModelScope.launch {
            try {
                val pcm = audioEngine.recordClip(_studioState.value.noiseGateEnabled)
                if (pcm.isNotEmpty()) {
                    val b64 = audioEngine.encodePcm16kToAdpcmBase64(pcm)
                    val durationMs = ((pcm.size.toLong() * 1000L) / VoiceStudioEngine.SAMPLE_RATE_RECORD)
                        .coerceIn(300L, 30000L)
                    repository.uploadRoomTake(
                        room = room,
                        displayName = getDisplayName(),
                        lineIndex = lineIndex.toLong(),
                        roleIndex = roleIndex.toLong(),
                        effect = effect.id,
                        audioB64 = b64,
                        durationMs = durationMs
                    )
                    onDone(pcm)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setBanner(e.localizedMessage ?: "Failed to upload take")
            }
        }
    }

    fun submitOnlinePlayerDone(room: GameRoom) {
        viewModelScope.launch {
            repository.markPlayerSubmitted(room)
        }
    }

    fun advanceOnlineStatus(room: GameRoom, newStatus: String, showcaseIndex: Long = 0L, winnerUid: String = "") {
        viewModelScope.launch {
            repository.advanceRoomStatus(room.code, newStatus, showcaseIndex, winnerUid)
            if (newStatus == "RESULTS") {
                repository.incrementUserStats(won = (winnerUid == currentUserId))
            }
        }
    }

    fun castOnlineVote(room: GameRoom, targetUid: String, reaction: String) {
        viewModelScope.launch {
            val res = repository.castRoomVote(room, targetUid, reaction)
            res.onFailure { err ->
                setBanner(err.localizedMessage ?: "Vote failed")
            }
        }
    }

    fun saveRoomTakesToCloud(room: GameRoom, scene: DubScene, takes: List<RoomTake>) {
        if (takes.isEmpty()) return
        viewModelScope.launch {
            val sorted = takes.sortedBy { it.lineIndex }.take(6)
            val labels = sorted.map { t ->
                val cue = scene.cues.getOrNull(t.lineIndex.toInt())
                val prompt = if (_studioState.value.lang == AppLang.AR) cue?.promptAr else cue?.promptEn
                "${t.displayName}: ${prompt ?: "Line ${t.lineIndex + 1}"}".take(80)
            }
            val sceneTitle = if (_studioState.value.lang == AppLang.AR) scene.titleAr else scene.titleEn
            val res = repository.saveDub(
                title = "${room.code} • $sceneTitle",
                sceneId = scene.id,
                sceneTitle = sceneTitle,
                mode = room.mode,
                effectSummary = sorted.map { VoiceEffect.fromId(it.effect).emoji }.distinct().joinToString(" ").ifBlank { "🎙️" },
                durationMs = sorted.sumOf { it.durationMs }.coerceAtLeast(300L),
                audioChunks = sorted.map { it.audioB64 },
                lineLabels = labels,
                lineEffects = sorted.map { it.effect }
            )
            res.onSuccess {
                setBanner(if (_studioState.value.lang == AppLang.AR) "تم حفظ دبلجة الغرفة!" else "Room dub saved!")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopAudio()
    }

    private companion object {
        const val TAG = "DubTogetherVM"
    }
}

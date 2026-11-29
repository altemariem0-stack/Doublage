package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AppLang
import com.example.model.BuiltInScenes
import com.example.model.DubScene
import com.example.model.GameRoom
import com.example.model.PlayMode
import com.example.model.ReactionType
import com.example.model.RoomStatus
import com.example.model.RoomTake
import com.example.model.RoomVote
import com.example.model.VoiceEffect
import com.example.ui.components.AnimatedStagePlayer
import com.example.ui.theme.BoothOutline
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.LiveMint
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpotlightGold
import com.example.ui.theme.StageMidnight
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun OnlineRoomScreen(
    roomState: UiState<GameRoom?>,
    takes: List<RoomTake>,
    votes: List<RoomVote>,
    currentUserId: String,
    scenes: List<DubScene>,
    liveAmplitude: Float,
    isRecording: Boolean,
    isPlaying: Boolean,
    lang: AppLang,
    onSelectRole: (GameRoom, Long) -> Unit,
    onUpdateSettings: (String, PlayMode, String, Long) -> Unit,
    onStartRecordingPhase: (GameRoom) -> Unit,
    onRecordLine: (GameRoom, Int, Int, VoiceEffect, (ShortArray) -> Unit) -> Unit,
    onStopRecord: () -> Unit,
    onPlayTakes: (List<RoomTake>, (Int, String, VoiceEffect) -> Unit, () -> Unit) -> Unit,
    onPreviewAdpcm: (String, VoiceEffect) -> Unit,
    onStopAudio: () -> Unit,
    onSubmitDone: (GameRoom) -> Unit,
    onAdvanceStatus: (GameRoom, String, Long, String) -> Unit,
    onCastVote: (GameRoom, String, String) -> Unit,
    onSaveRoomDub: (GameRoom, DubScene, List<RoomTake>) -> Unit,
    onCopyBanner: (String) -> Unit,
    onLeave: () -> Unit
) {
    val isAr = lang == AppLang.AR
    val context = LocalContext.current

    BackHandler {
        onStopAudio()
        onLeave()
    }
    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMidnight)
    ) {
        when (roomState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(roomState.message, color = ElectricCoral)
                    Button(onClick = onLeave) { Text(if (isAr) "رجوع" else "Back") }
                }
            }
            is UiState.Success -> {
                val room = roomState.data
                if (room == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (isAr) "الغرفة غير موجودة" else "Room not found", color = TextSecondary)
                            Button(onClick = onLeave) { Text(if (isAr) "رجوع" else "Back") }
                        }
                    }
                } else {
                    val scene = scenes.firstOrNull { it.id == room.sceneId } ?: BuiltInScenes.findById(room.sceneId)
                    val isHost = room.hostId == currentUserId
                    val status = RoomStatus.fromId(room.status)
                    val myIndex = room.memberUids.indexOf(currentUserId).coerceAtLeast(0)
                    val myRole = room.memberRoles.getOrElse(myIndex) { 0L }.toInt()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .widthIn(max = 720.dp)
                            .align(Alignment.TopCenter)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Room Top Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onStopAudio()
                                        onLeave()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                                }
                                Column {
                                    Text(
                                        text = if (isAr) scene.titleAr else scene.titleEn,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${room.mode} • ${room.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                            }

                            Surface(
                                color = BoothSurface,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(1.dp, SpotlightGold.copy(alpha = 0.6f), RoundedCornerShape(50))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Room Code", room.code))
                                        onCopyBanner(if (isAr) "تم نسخ الكود: ${room.code}" else "Copied code: ${room.code}")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(room.code, style = MaterialTheme.typography.labelMedium, color = SpotlightGold)
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Code", tint = SpotlightGold, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        when (status) {
                            RoomStatus.LOBBY -> OnlineLobbySection(
                                room = room,
                                scene = scene,
                                scenes = scenes,
                                isHost = isHost,
                                myRole = myRole,
                                isAr = isAr,
                                onSelectRole = { r -> onSelectRole(room, r) },
                                onUpdateSettings = { m, s, sec -> onUpdateSettings(room.code, m, s, sec) },
                                onStart = { onStartRecordingPhase(room) }
                            )

                            RoomStatus.RECORDING -> OnlineRecordingSection(
                                room = room,
                                scene = scene,
                                takes = takes.filter { it.userId == currentUserId },
                                isHost = isHost,
                                myRole = myRole,
                                mySubmitted = room.memberSubmitted.getOrElse(myIndex) { false },
                                liveAmplitude = liveAmplitude,
                                isRecording = isRecording,
                                isPlaying = isPlaying,
                                lang = lang,
                                onRecordLine = { lineIdx, eff ->
                                    onRecordLine(room, lineIdx, myRole, eff) {}
                                },
                                onStopRecord = onStopRecord,
                                onPreviewTake = onPreviewAdpcm,
                                onStopAudio = onStopAudio,
                                onSubmitDone = { onSubmitDone(room) },
                                onHostGoShowcase = { onAdvanceStatus(room, "SHOWCASE", 0L, "") }
                            )

                            RoomStatus.SHOWCASE, RoomStatus.VOTING -> OnlineShowcaseAndVotingSection(
                                room = room,
                                scene = scene,
                                takes = takes,
                                votes = votes,
                                currentUserId = currentUserId,
                                isHost = isHost,
                                liveAmplitude = liveAmplitude,
                                isPlaying = isPlaying,
                                lang = lang,
                                onPlayTakes = onPlayTakes,
                                onStopAudio = onStopAudio,
                                onNextShowcase = { nextIdx ->
                                    onAdvanceStatus(room, "SHOWCASE", nextIdx.toLong(), "")
                                },
                                onStartVoting = { onAdvanceStatus(room, "VOTING", room.showcaseIndex, "") },
                                onCastVote = { targetUid, reaction -> onCastVote(room, targetUid, reaction) },
                                onFinishResults = { winnerUid ->
                                    onAdvanceStatus(room, "RESULTS", room.showcaseIndex, winnerUid)
                                }
                            )

                            RoomStatus.RESULTS -> OnlineResultsSection(
                                room = room,
                                scene = scene,
                                takes = takes,
                                votes = votes,
                                isPlaying = isPlaying,
                                isAr = isAr,
                                onPlayTakes = onPlayTakes,
                                onStopAudio = onStopAudio,
                                onSaveDub = {
                                    val winTakes = if (room.mode == "CHARACTER") takes else takes.filter { it.userId == room.winnerUid }
                                    onSaveRoomDub(room, scene, winTakes.ifEmpty { takes })
                                },
                                onLeave = onLeave
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineLobbySection(
    room: GameRoom,
    scene: DubScene,
    scenes: List<DubScene>,
    isHost: Boolean,
    myRole: Int,
    isAr: Boolean,
    onSelectRole: (Long) -> Unit,
    onUpdateSettings: (PlayMode, String, Long) -> Unit,
    onStart: () -> Unit
) {
    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BoothOutline, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (isAr) "اللاعبون في الغرفة (${room.memberUids.size}/8)" else "Players in Lobby (${room.memberUids.size}/8)",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            room.memberNames.forEachIndexed { idx, name ->
                val isRoomHost = room.memberUids.getOrNull(idx) == room.hostId
                val roleIdx = room.memberRoles.getOrElse(idx) { 0L }.toInt()
                val roleObj = scene.roles.getOrNull(roleIdx)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRoomHost) "👑 $name" else "🎭 $name",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                    if (room.mode == "CHARACTER" && roleObj != null) {
                        Text(
                            text = if (isAr) roleObj.nameAr else roleObj.nameEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(roleObj.badgeColorHex)
                        )
                    }
                }
            }

            if (room.mode == "CHARACTER") {
                Text(
                    text = if (isAr) "اختر شخصيتك:" else "Pick Your Character:",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    scene.roles.forEach { role ->
                        FilterChip(
                            selected = myRole == role.index,
                            onClick = { onSelectRole(role.index.toLong()) },
                            label = { Text(if (isAr) role.nameAr else role.nameEn) }
                        )
                    }
                }
            }

            if (isHost) {
                Text(
                    text = if (isAr) "إعدادات المضيف:" else "Host Controls:",
                    style = MaterialTheme.typography.labelLarge,
                    color = SpotlightGold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PlayMode.PARALLEL, PlayMode.CHARACTER).forEach { m ->
                        FilterChip(
                            selected = room.mode == m.name,
                            onClick = { onUpdateSettings(m, room.sceneId, room.roundSeconds) },
                            label = { Text(m.name) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(scenes, key = { it.id }) { s ->
                        FilterChip(
                            selected = room.sceneId == s.id,
                            onClick = {
                                val mode = PlayMode.entries.firstOrNull { it.name == room.mode } ?: PlayMode.PARALLEL
                                onUpdateSettings(mode, s.id, room.roundSeconds)
                            },
                            label = { Text(if (isAr) s.titleAr else s.titleEn) }
                        )
                    }
                }

                Button(
                    onClick = onStart,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_online_round_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "ابدأ جولة الدبلجة!" else "Start Dubbing Round!")
                }
            } else {
                Text(
                    text = if (isAr) "بانتظار المضيف لبدء الجولة..." else "Waiting for host to start the round...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonCyan
                )
            }
        }
    }
}

@Composable
private fun OnlineRecordingSection(
    room: GameRoom,
    scene: DubScene,
    takes: List<RoomTake>,
    isHost: Boolean,
    myRole: Int,
    mySubmitted: Boolean,
    liveAmplitude: Float,
    isRecording: Boolean,
    isPlaying: Boolean,
    lang: AppLang,
    onRecordLine: (Int, VoiceEffect) -> Unit,
    onStopRecord: () -> Unit,
    onPreviewTake: (String, VoiceEffect) -> Unit,
    onStopAudio: () -> Unit,
    onSubmitDone: () -> Unit,
    onHostGoShowcase: () -> Unit
) {
    val isAr = lang == AppLang.AR
    val context = LocalContext.current
    var activeLineIdx by remember { mutableIntStateOf(0) }
    var selectedEffect by remember { mutableStateOf(VoiceEffect.NORMAL) }
    var secondsLeft by remember(room.code) { mutableIntStateOf(room.roundSeconds.toInt()) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) onRecordLine(activeLineIdx, selectedEffect)
    }

    LaunchedEffect(room.status) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    val myCues = if (room.mode == "CHARACTER") {
        scene.cues.filter { it.roleIndex == myRole }.ifEmpty { scene.cues }
    } else {
        scene.cues
    }
    val activeCue = myCues.firstOrNull { it.index == activeLineIdx } ?: myCues.firstOrNull()
    if (activeCue != null && activeLineIdx != activeCue.index) {
        activeLineIdx = activeCue.index
    }

    val currentTake = takes.firstOrNull { it.lineIndex.toInt() == activeLineIdx }

    // Timer Bar
    Surface(color = BoothSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = SpotlightGold, modifier = Modifier.size(18.dp))
                    Text("${secondsLeft}s", style = MaterialTheme.typography.labelMedium, color = SpotlightGold)
                }
                val doneCount = room.memberSubmitted.count { it }
                Text(
                    text = if (isAr) "الجاهزون: $doneCount/${room.memberUids.size}" else "Submitted: $doneCount/${room.memberUids.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = LiveMint
                )
            }
            LinearProgressIndicator(
                progress = { (secondsLeft.toFloat() / room.roundSeconds.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = if (secondsLeft < 15) ElectricCoral else NeonCyan,
                trackColor = StageMidnight
            )
        }
    }

    AnimatedStagePlayer(
        scene = scene,
        activeCue = activeCue,
        liveAmplitude = liveAmplitude,
        isRecording = isRecording,
        isPlaying = isPlaying,
        activeSpeakerName = null,
        activeEffect = selectedEffect,
        lang = lang
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(myCues, key = { it.index }) { cue ->
            val recorded = takes.any { it.lineIndex.toInt() == cue.index }
            FilterChip(
                selected = activeLineIdx == cue.index,
                onClick = { activeLineIdx = cue.index },
                leadingIcon = if (recorded) {
                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LiveMint, modifier = Modifier.size(16.dp)) }
                } else null,
                label = { Text(if (isAr) "سطر ${cue.index + 1}" else "Line ${cue.index + 1}") }
            )
        }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(VoiceEffect.entries) { eff ->
            FilterChip(
                selected = selectedEffect == eff,
                onClick = { selectedEffect = eff },
                label = { Text("${eff.emoji} ${if (isAr) eff.labelAr else eff.labelEn}") }
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = {
                if (isRecording) onStopRecord()
                else if (hasMicPermission) onRecordLine(activeLineIdx, selectedEffect)
                else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) ElectricCoral else NeonCyan, contentColor = if (isRecording) Color.White else StageMidnight),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).height(52.dp)
        ) {
            Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (isRecording) (if (isAr) "إيقاف" else "Stop") else (if (isAr) "تسجيل" else "Record"))
        }

        if (currentTake != null) {
            OutlinedButton(
                onClick = {
                    if (isPlaying) onStopAudio()
                    else onPreviewTake(currentTake.audioB64, VoiceEffect.fromId(currentTake.effect))
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, tint = NeonCyan)
            }
        }
    }

    Button(
        onClick = onSubmitDone,
        enabled = takes.isNotEmpty() && !mySubmitted && !isRecording,
        colors = ButtonDefaults.buttonColors(containerColor = LiveMint, contentColor = StageMidnight),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        Text(
            if (mySubmitted) (if (isAr) "تم الإرسال! بانتظار البقية..." else "Submitted! Waiting for others...")
            else (if (isAr) "تأكيد إنهاء التسجيل" else "Lock In My Takes")
        )
    }

    if (isHost) {
        Button(
            onClick = onHostGoShowcase,
            colors = ButtonDefaults.buttonColors(containerColor = SpotlightGold, contentColor = StageMidnight),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (isAr) "المضيف: الانتقال لمسرح العرض" else "Host: Go to Showcase")
        }
    }
}

@Composable
private fun OnlineShowcaseAndVotingSection(
    room: GameRoom,
    scene: DubScene,
    takes: List<RoomTake>,
    votes: List<RoomVote>,
    currentUserId: String,
    isHost: Boolean,
    liveAmplitude: Float,
    isPlaying: Boolean,
    lang: AppLang,
    onPlayTakes: (List<RoomTake>, (Int, String, VoiceEffect) -> Unit, () -> Unit) -> Unit,
    onStopAudio: () -> Unit,
    onNextShowcase: (Int) -> Unit,
    onStartVoting: () -> Unit,
    onCastVote: (String, String) -> Unit,
    onFinishResults: (String) -> Unit
) {
    val isAr = lang == AppLang.AR
    var activeCueIdx by remember { mutableIntStateOf(0) }
    var activeSpeaker by remember { mutableStateOf<String?>(null) }
    var activeEffect by remember { mutableStateOf<VoiceEffect?>(null) }

    val showcaseIdx = room.showcaseIndex.toInt().coerceIn(0, (room.memberUids.size - 1).coerceAtLeast(0))
    val featuredUid = room.memberUids.getOrNull(showcaseIdx) ?: currentUserId
    val featuredName = room.memberNames.getOrElse(showcaseIdx) { "Cast" }
    val takesForPlay = if (room.mode == "CHARACTER") takes else takes.filter { it.userId == featuredUid }

    AnimatedStagePlayer(
        scene = scene,
        activeCue = scene.cues.getOrNull(activeCueIdx),
        liveAmplitude = liveAmplitude,
        isRecording = false,
        isPlaying = isPlaying,
        activeSpeakerName = activeSpeaker ?: featuredName,
        activeEffect = activeEffect,
        lang = lang
    )

    Button(
        onClick = {
            if (isPlaying) onStopAudio()
            else onPlayTakes(
                takesForPlay,
                { lineIdx, speaker, eff ->
                    activeCueIdx = lineIdx
                    activeSpeaker = speaker
                    activeEffect = eff
                },
                {
                    activeSpeaker = null
                    activeEffect = null
                }
            )
        },
        enabled = takesForPlay.isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StageMidnight),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(
            if (room.mode == "CHARACTER") (if (isAr) "تشغيل المشهد المشترك" else "Play Combined Dub")
            else (if (isAr) "تشغيل نسخة $featuredName" else "Play $featuredName's Dub")
        )
    }

    if (room.status == "VOTING") {
        var pickedReaction by remember { mutableStateOf(ReactionType.FIRE) }
        Surface(
            color = BoothSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, SpotlightGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "التصويت المباشر (${votes.size}/${room.memberUids.size})" else "Live Voting (${votes.size}/${room.memberUids.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReactionType.entries) { r ->
                        FilterChip(
                            selected = pickedReaction == r,
                            onClick = { pickedReaction = r },
                            label = { Text("${r.emoji} ${if (isAr) r.labelAr else r.labelEn}") }
                        )
                    }
                }
                room.memberUids.forEachIndexed { idx, uid ->
                    val name = room.memberNames.getOrElse(idx) { "Player" }
                    val voteCount = votes.count { it.targetUid == uid }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$name • $voteCount ⭐", color = Color.White)
                        if (uid != currentUserId) {
                            Button(onClick = { onCastVote(uid, pickedReaction.id) }) {
                                Text(if (isAr) "تصويت" else "Vote")
                            }
                        }
                    }
                }
            }
        }
    }

    if (isHost) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (room.status == "SHOWCASE" && room.mode == "PARALLEL" && showcaseIdx + 1 < room.memberUids.size) {
                OutlinedButton(
                    onClick = { onNextShowcase(showcaseIdx + 1) },
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text(if (isAr) "اللاعب التالي" else "Next Player", color = NeonCyan)
                }
            }
            if (room.status == "SHOWCASE") {
                Button(
                    onClick = onStartVoting,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text(if (isAr) "فتح التصويت" else "Open Voting")
                }
            } else {
                val topUid = votes.groupingBy { it.targetUid }.eachCount().maxByOrNull { it.value }?.key
                    ?: room.memberUids.firstOrNull().orEmpty()
                Button(
                    onClick = { onFinishResults(topUid) },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotlightGold, contentColor = StageMidnight),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(if (isAr) "إعلان الفائز والمنصة!" else "Reveal Podium Winner!")
                }
            }
        }
    }
}

@Composable
private fun OnlineResultsSection(
    room: GameRoom,
    scene: DubScene,
    takes: List<RoomTake>,
    votes: List<RoomVote>,
    isPlaying: Boolean,
    isAr: Boolean,
    onPlayTakes: (List<RoomTake>, (Int, String, VoiceEffect) -> Unit, () -> Unit) -> Unit,
    onStopAudio: () -> Unit,
    onSaveDub: () -> Unit,
    onLeave: () -> Unit
) {
    val winnerIdx = room.memberUids.indexOf(room.winnerUid)
    val winnerName = if (winnerIdx >= 0) room.memberNames.getOrElse(winnerIdx) { "Star" } else "Cast"
    val winVotes = votes.count { it.targetUid == room.winnerUid }

    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().border(2.dp, SpotlightGold, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(72.dp).clip(CircleShape).background(SpotlightGold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SpotlightGold, modifier = Modifier.size(44.dp))
            }
            Text(
                text = if (isAr) "نجم الأوسكار في هذه الجولة!" else "Round Oscar Winner!",
                style = MaterialTheme.typography.titleLarge,
                color = SpotlightGold
            )
            Text(winnerName, style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Text(
                text = "$winVotes ${if (isAr) "أصوات" else "votes"}",
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (isPlaying) onStopAudio()
                        else {
                            val t = if (room.mode == "CHARACTER") takes else takes.filter { it.userId == room.winnerUid }
                            onPlayTakes(t.ifEmpty { takes }, { _, _, _ -> }, {})
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPlaying) (if (isAr) "إيقاف" else "Stop") else (if (isAr) "تشغيل" else "Replay"))
                }
                Button(
                    onClick = onSaveDub,
                    colors = ButtonDefaults.buttonColors(containerColor = SpotlightGold, contentColor = StageMidnight),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "حفظ" else "Save")
                }
            }
            OutlinedButton(onClick = onLeave, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(if (isAr) "العودة للرئيسية" else "Back to Lobby", color = NeonCyan)
            }
        }
    }
}

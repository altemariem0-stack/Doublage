package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AppLang
import com.example.model.LocalPartySession
import com.example.model.PlayMode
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

@Composable
fun DubStudioScreen(
    session: LocalPartySession,
    activeLineIndex: Int,
    activePlayerIndex: Int,
    selectedEffect: VoiceEffect,
    liveAmplitude: Float,
    isRecording: Boolean,
    isPlaying: Boolean,
    lang: AppLang,
    onSelectLineAndPlayer: (Int, Int) -> Unit,
    onSelectEffect: (VoiceEffect) -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onPreviewTake: (ShortArray, VoiceEffect) -> Unit,
    onStopAudio: () -> Unit,
    onFinishToShowcase: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = lang == AppLang.AR
    val context = LocalContext.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        permissionDenied = !granted
        if (granted) onStartRecord()
    }

    BackHandler {
        onStopAudio()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    val cues = session.scene.cues
    val activeCue = cues.getOrNull(activeLineIndex) ?: cues.firstOrNull()
    val playerIndexForCue = if (session.mode == PlayMode.CHARACTER && session.playerNames.size > 1 && activeCue != null) {
        activeCue.roleIndex % session.playerNames.size
    } else {
        activePlayerIndex
    }
    val currentTake = session.takes.firstOrNull {
        it.lineIndex == activeLineIndex && it.playerIndex == playerIndexForCue
    }
    val micScale by animateFloatAsState(
        targetValue = if (isRecording) 1.08f + liveAmplitude * 0.22f else 1f,
        animationSpec = spring(stiffness = 450f),
        label = "mic_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMidnight)
    ) {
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            onStopAudio()
                            onBack()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isAr) "رجوع" else "Back",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = if (isAr) session.scene.titleAr else session.scene.titleEn,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (session.mode) {
                                PlayMode.PARALLEL -> if (isAr) "الوضع المتوازي • كل لاعب يسجل لوحده" else "Parallel Mode • Secret Takes"
                                PlayMode.CHARACTER -> if (isAr) "وضع الشخصيات • دبلجة جماعية" else "Character Mode • Co-op Cast"
                                PlayMode.SOLO -> if (isAr) "استوديو الدبلجة الفردي" else "Solo Dub Studio"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
                Surface(
                    color = BoothSurface,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${session.takes.size} 🎙️",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpotlightGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Stage Player
            AnimatedStagePlayer(
                scene = session.scene,
                activeCue = activeCue,
                liveAmplitude = liveAmplitude,
                isRecording = isRecording,
                isPlaying = isPlaying,
                activeSpeakerName = session.playerNames.getOrElse(playerIndexForCue) { "Player" },
                activeEffect = currentTake?.effect ?: selectedEffect,
                lang = lang
            )

            // Player Turn Selector (in Parallel mode when >= 2 players)
            if (session.mode == PlayMode.PARALLEL && session.playerNames.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isAr) "دور اللاعب (مرّر الهاتف):" else "Player Turn (Pass Phone):",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(session.playerNames) { pIdx, name ->
                            val selected = pIdx == activePlayerIndex
                            val count = session.takes.count { it.playerIndex == pIdx }
                            Surface(
                                color = if (selected) ElectricCoral else BoothSurface,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(
                                        1.dp,
                                        if (selected) Color.White.copy(alpha = 0.5f) else BoothOutline,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        onStopAudio()
                                        onSelectLineAndPlayer(activeLineIndex, pIdx)
                                    }
                            ) {
                                Text(
                                    text = "$name ($count/${cues.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else if (session.mode == PlayMode.CHARACTER && session.playerNames.size > 1) {
                Surface(
                    color = BoothSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "المؤدي لهذا السطر:" else "Actor for this line:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = session.playerNames.getOrElse(playerIndexForCue) { "Player" },
                            style = MaterialTheme.typography.titleMedium,
                            color = SpotlightGold
                        )
                    }
                }
            }

            // Cue Line Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isAr) "اختر السطر للدبلجة:" else "Select Dialogue Cue:",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(cues) { idx, cue ->
                        val pIdx = if (session.mode == PlayMode.CHARACTER && session.playerNames.size > 1) {
                            cue.roleIndex % session.playerNames.size
                        } else {
                            activePlayerIndex
                        }
                        val hasTake = session.takes.any { it.lineIndex == idx && it.playerIndex == pIdx }
                        val isCur = idx == activeLineIndex
                        Surface(
                            color = if (isCur) NeonCyan.copy(alpha = 0.22f) else BoothSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isCur) 2.dp else 1.dp,
                                    color = if (isCur) NeonCyan else if (hasTake) LiveMint else BoothOutline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onStopAudio()
                                    onSelectLineAndPlayer(idx, pIdx)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hasTake) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LiveMint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (isAr) "السطر ${idx + 1}" else "Line ${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Voice Effects Rack
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isAr) "مؤثر الصوت لهذا السطر:" else "Voice Effect:",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(VoiceEffect.entries) { eff ->
                        val activeEff = currentTake?.effect ?: selectedEffect
                        val isSel = eff == activeEff
                        Surface(
                            color = if (isSel) SpotlightGold else BoothSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectEffect(eff) }
                                .testTag("effect_${eff.id.lowercase()}")
                        ) {
                            Text(
                                text = "${eff.emoji} ${if (isAr) eff.labelAr else eff.labelEn}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSel) StageMidnight else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            if (permissionDenied) {
                Text(
                    text = if (isAr) {
                        "يرجى منح صلاحية الميكروفون لتسجيل الدبلجة."
                    } else {
                        "Microphone permission is required to record your dub."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCoral
                )
            }

            // Record + Preview Controls
            Surface(
                color = BoothSurface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BoothOutline, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(micScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    if (isRecording) listOf(ElectricCoral, Color(0xFF990F33))
                                    else listOf(NeonCyan, Color(0xFF007799))
                                )
                            )
                            .clickable {
                                if (isRecording) {
                                    onStopRecord()
                                } else if (hasMicPermission) {
                                    onSelectLineAndPlayer(activeLineIndex, playerIndexForCue)
                                    onStartRecord()
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            .testTag("record_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Text(
                        text = when {
                            isRecording -> if (isAr) "جارٍ التسجيل... اضغط للإيقاف" else "Recording... Tap to Stop"
                            currentTake != null -> if (isAr) "تم التسجيل! جرّب الصوت أو أعد التسجيل" else "Recorded! Preview with effects or re-record"
                            else -> if (isAr) "اضغط على الميكروفون واقرأ السطر بصوتك!" else "Tap mic & perform the line!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isRecording) ElectricCoral else TextSecondary
                    )

                    if (currentTake != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isPlaying) onStopAudio()
                                    else onPreviewTake(currentTake.pcm16k, currentTake.effect)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("preview_take_button")
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = NeonCyan
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isPlaying) (if (isAr) "إيقاف" else "Stop")
                                    else (if (isAr) "استماع" else "Preview"),
                                    color = NeonCyan
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    if (hasMicPermission) onStartRecord()
                                    else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("rerecord_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "إعادة" else "Re-record", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Finish & Launch Showcase Button
            Button(
                onClick = {
                    onStopAudio()
                    onFinishToShowcase()
                },
                enabled = session.takes.isNotEmpty() && !isRecording,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveMint,
                    contentColor = StageMidnight
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("finish_to_showcase_button")
            ) {
                Icon(Icons.Rounded.Movie, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isAr) "بدء العرض والتصويت (${session.takes.size} مقاطع)" else "Start Premiere & Vote (${session.takes.size} takes)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

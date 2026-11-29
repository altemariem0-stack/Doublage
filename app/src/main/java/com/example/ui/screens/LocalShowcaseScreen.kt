package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppLang
import com.example.model.LocalPartySession
import com.example.model.PlayMode
import com.example.model.RecordedCueTake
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
fun LocalShowcaseScreen(
    session: LocalPartySession,
    liveAmplitude: Float,
    isPlaying: Boolean,
    isBusy: Boolean,
    lang: AppLang,
    onPlayTakes: (List<RecordedCueTake>, (Int, String, VoiceEffect) -> Unit, () -> Unit) -> Unit,
    onStopAudio: () -> Unit,
    onVotePlayer: (Int) -> Unit,
    onSaveDub: (String, List<RecordedCueTake>) -> Unit,
    onBackToStudio: () -> Unit,
    onExitToHome: () -> Unit
) {
    val isAr = lang == AppLang.AR
    var activeCueIdx by remember { mutableIntStateOf(0) }
    var activeSpeaker by remember { mutableStateOf<String?>(null) }
    var activeEffect by remember { mutableStateOf<VoiceEffect?>(null) }
    var currentShowcasePlayer by remember { mutableIntStateOf(0) }
    val chatFeed = remember { mutableStateListOf<String>() }

    BackHandler {
        onStopAudio()
        onBackToStudio()
    }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    val activeCue = session.scene.cues.getOrNull(activeCueIdx)
    val playerList = session.playerNames

    val takesToShow: List<RecordedCueTake> = if (session.mode == PlayMode.PARALLEL) {
        session.takes.filter { it.playerIndex == currentShowcasePlayer }
    } else {
        session.takes
    }

    val winningEntry = session.votes.maxByOrNull { it.value }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            onStopAudio()
                            onBackToStudio()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = if (isAr) "مسرح العرض والتصويت" else "Premiere & Voting",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                OutlinedButton(onClick = {
                    onStopAudio()
                    onExitToHome()
                }) {
                    Text(if (isAr) "الرئيسية" else "Home", color = NeonCyan)
                }
            }

            AnimatedStagePlayer(
                scene = session.scene,
                activeCue = activeCue,
                liveAmplitude = liveAmplitude,
                isRecording = false,
                isPlaying = isPlaying,
                activeSpeakerName = activeSpeaker,
                activeEffect = activeEffect,
                lang = lang
            )

            // Player Version Switcher in Parallel Mode
            if (session.mode == PlayMode.PARALLEL && playerList.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    playerList.forEachIndexed { idx, name ->
                        val isSel = idx == currentShowcasePlayer
                        Surface(
                            color = if (isSel) ElectricCoral else BoothSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onStopAudio()
                                currentShowcasePlayer = idx
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(name, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                Text(
                                    text = "${session.votes[idx] ?: 0} ⭐",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpotlightGold
                                )
                            }
                        }
                    }
                }
            }

            // Play / Stop Showcase Button + Live Reaction Burst
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isPlaying) {
                            onStopAudio()
                        } else {
                            onPlayTakes(
                                takesToShow,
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
                        }
                    },
                    enabled = takesToShow.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) ElectricCoral else NeonCyan,
                        contentColor = if (isPlaying) Color.White else StageMidnight
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("play_showcase_button")
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isPlaying) (if (isAr) "إيقاف العرض" else "Stop")
                        else (if (isAr) "تشغيل الدبلجة" else "Play Dub")
                    )
                }

                Button(
                    onClick = {
                        val title = if (session.mode == PlayMode.PARALLEL) {
                            "${playerList.getOrElse(currentShowcasePlayer) { "Star" }} - ${if (isAr) session.scene.titleAr else session.scene.titleEn}"
                        } else {
                            if (isAr) session.scene.titleAr else session.scene.titleEn
                        }
                        onSaveDub(title, takesToShow)
                    },
                    enabled = takesToShow.isNotEmpty() && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SpotlightGold, contentColor = StageMidnight),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("save_dub_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save Dub")
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "حفظ" else "Save")
                }
            }

            // Live Chat / Twitch-Style Reactions Bar
            Surface(
                color = BoothSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BoothOutline, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "تفاعل الجمهور المباشر" else "Live Audience Reactions",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("😂 LOL!", "🔥 !vote", "🎭 OSCAR!", "💀 DEAD!").forEach { msg ->
                            OutlinedButton(
                                onClick = {
                                    val who = playerList.getOrElse(currentShowcasePlayer) { "Cast" }
                                    chatFeed.add(0, "[$who] $msg")
                                    if (chatFeed.size > 4) chatFeed.removeAt(chatFeed.lastIndex)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                    chatFeed.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                    }
                }
            }

            // Voting & Podium
            if (session.mode == PlayMode.PARALLEL && playerList.size > 1) {
                Surface(
                    color = BoothSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SpotlightGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.HowToVote, contentDescription = null, tint = SpotlightGold)
                            Text(
                                text = if (isAr) "صوّت لأفضل دبلجة!" else "Vote for Best Performance!",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        playerList.forEachIndexed { idx, name ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$name • ${session.votes[idx] ?: 0} ${if (isAr) "أصوات" else "votes"}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White
                                )
                                Button(
                                    onClick = { onVotePlayer(idx) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveMint, contentColor = StageMidnight)
                                ) {
                                    Text(if (isAr) "+ تصويت" else "+ Vote")
                                }
                            }
                        }

                        if (winningEntry != null && winningEntry.value > 0) {
                            Surface(
                                color = SpotlightGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SpotlightGold)
                                    Text(
                                        text = if (isAr) {
                                            "الفائز حالياً: ${playerList.getOrElse(winningEntry.key) { "" }} (${winningEntry.value} أصوات)"
                                        } else {
                                            "Current Leader: ${playerList.getOrElse(winningEntry.key) { "" }} (${winningEntry.value} votes)"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SpotlightGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

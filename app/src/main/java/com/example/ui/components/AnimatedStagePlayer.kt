package com.example.ui.components

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.AppLang
import com.example.model.DubCueLine
import com.example.model.DubScene
import com.example.model.VoiceEffect
import com.example.ui.theme.BoothOutline
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpotlightGold
import com.example.ui.theme.StageMidnight
import kotlin.math.sin

@Composable
fun AnimatedStagePlayer(
    scene: DubScene,
    activeCue: DubCueLine?,
    liveAmplitude: Float,
    isRecording: Boolean,
    isPlaying: Boolean,
    activeSpeakerName: String?,
    activeEffect: VoiceEffect?,
    lang: AppLang,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "stage_pan")
    val panPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pan_phase"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = liveAmplitude,
        animationSpec = spring(stiffness = 500f),
        label = "smooth_amp"
    )

    val activeRole = activeCue?.let { cue ->
        scene.roles.getOrNull(cue.roleIndex)
    } ?: scene.roles.firstOrNull()
    val roleColor = activeRole?.let { Color(it.badgeColorHex) } ?: NeonCyan

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(22.dp))
            .background(StageMidnight)
            .border(
                width = if (isRecording) 2.5.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    colors = if (isRecording) {
                        listOf(ElectricCoral, SpotlightGold, ElectricCoral)
                    } else {
                        listOf(roleColor.copy(alpha = 0.7f), BoothOutline)
                    }
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // 1. Custom User Video OR Built-in Animated Stage Artwork
        if (!scene.customVideoUri.isNullOrBlank()) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(scene.customVideoUri))
                        setOnPreparedListener { mp ->
                            mp.setVolume(0f, 0f) // Mute original audio while dubbing!
                            mp.isLooping = true
                            start()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val scale = 1.04f + (panPhase * 0.06f) + (smoothAmp * 0.03f)
            val translateX = (panPhase - 0.5f) * 26f
            Image(
                painter = painterResource(id = scene.imageRes),
                contentDescription = if (lang == AppLang.AR) scene.titleAr else scene.titleEn,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = translateX
                    }
            )
        }

        // 2. Theatrical vignette & spotlight pulse Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pulseRadius = size.minDimension * (0.35f + smoothAmp * 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        roleColor.copy(alpha = 0.14f + smoothAmp * 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = pulseRadius
                ),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = pulseRadius
            )

            // Bottom gradient scrim for subtitle legibility
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.35f),
                        Color.Transparent,
                        StageMidnight.copy(alpha = 0.90f)
                    )
                )
            )

            // Live mouth-flap / waveform equalizer bars at top right
            if (isRecording || isPlaying) {
                val barCount = 12
                val barW = 4.dp.toPx()
                val gap = 3.dp.toPx()
                val startX = size.width - (barCount * (barW + gap)) - 16.dp.toPx()
                val baseY = 26.dp.toPx()
                for (i in 0 until barCount) {
                    val wave = 0.25f + 0.75f * kotlin.math.abs(
                        sin((panPhase * 28f + i * 0.8f).toDouble()).toFloat()
                    ) * (0.2f + smoothAmp * 1.1f)
                    val h = (18.dp.toPx() * wave).coerceIn(3.dp.toPx(), 22.dp.toPx())
                    drawRoundRect(
                        color = if (isRecording) ElectricCoral else NeonCyan,
                        topLeft = Offset(startX + i * (barW + gap), baseY - h / 2f),
                        size = androidx.compose.ui.geometry.Size(barW, h),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                    )
                }
            }
        }

        // 3. Top status pills (LIVE REC / PLAYBACK + Role Badge + Effect)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isRecording) ElectricCoral else StageMidnight.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isRecording) Color.White.copy(alpha = 0.4f) else roleColor.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isRecording -> Icons.Rounded.Mic
                                isPlaying -> Icons.Rounded.GraphicEq
                                else -> Icons.Rounded.Movie
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isRecording -> if (lang == AppLang.AR) "تسجيل مباشر" else "REC LIVE"
                                isPlaying -> activeSpeakerName ?: (if (lang == AppLang.AR) "تشغيل" else "ON AIR")
                                else -> if (lang == AppLang.AR) scene.titleAr else scene.titleEn
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (activeEffect != null && activeEffect != VoiceEffect.NORMAL) {
                    Surface(
                        color = BoothSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${activeEffect.emoji} ${if (lang == AppLang.AR) activeEffect.labelAr else activeEffect.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SpotlightGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 4. Bottom Comic Subtitle / Dubbing Cue Bubble
        AnimatedVisibility(
            visible = activeCue != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            if (activeCue != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StageMidnight.copy(alpha = 0.82f))
                        .border(1.dp, roleColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(roleColor)
                        )
                        Text(
                            text = if (lang == AppLang.AR) {
                                "${activeRole?.nameAr ?: ""} • ${activeCue.hintAr}"
                            } else {
                                "${activeRole?.nameEn ?: ""} • ${activeCue.hintEn}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = roleColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (lang == AppLang.AR) activeCue.promptAr else activeCue.promptEn,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

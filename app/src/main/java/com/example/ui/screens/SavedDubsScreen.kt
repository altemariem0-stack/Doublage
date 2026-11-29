package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppLang
import com.example.model.SavedDub
import com.example.ui.theme.BoothOutline
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpotlightGold
import com.example.ui.theme.StageMidnight
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.UiState

@Composable
fun SavedDubsScreen(
    dubsState: UiState<List<SavedDub>>,
    isPlaying: Boolean,
    lang: AppLang,
    onPlayDub: (SavedDub, (Int) -> Unit, () -> Unit) -> Unit,
    onStopAudio: () -> Unit,
    onRenameDub: (String, String) -> Unit,
    onDeleteDub: (String) -> Unit,
    onBack: () -> Unit
) {
    val isAr = lang == AppLang.AR
    var playingId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<SavedDub?>(null) }

    BackHandler {
        onStopAudio()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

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
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    onStopAudio()
                    onBack()
                }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = if (isAr) "مكتبة الدبلجات المحفوظة" else "Saved Dubs Vault",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(12.dp))

            when (dubsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(dubsState.message, color = ElectricCoral)
                }
                is UiState.Success -> {
                    val dubs = dubsState.data
                    if (dubs.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(56.dp))
                                Text(
                                    text = if (isAr) "لا توجد دبلجات محفوظة بعد. سجّل مشهداً واحفظه!" else "No saved dubs yet. Record a scene & tap Save!",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(dubs, key = { it.id }) { dub ->
                                val isThisPlaying = isPlaying && playingId == dub.id
                                Surface(
                                    color = BoothSurface,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, BoothOutline, RoundedCornerShape(18.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(dub.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            Text(
                                                text = "${dub.sceneTitle} • ${dub.effectSummary} • ${dub.audioChunks.size} ${if (isAr) "أسطر" else "lines"}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SpotlightGold
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    if (isThisPlaying) {
                                                        onStopAudio()
                                                        playingId = null
                                                    } else {
                                                        playingId = dub.id
                                                        onPlayDub(dub, {}, { playingId = null })
                                                    }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    if (isThisPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play Saved Dub",
                                                    tint = NeonCyan
                                                )
                                            }
                                            IconButton(onClick = { renameTarget = dub }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = Color.White)
                                            }
                                            IconButton(onClick = { onDeleteDub(dub.id) }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ElectricCoral)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = renameTarget
    if (target != null) {
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = BoothSurface,
            title = { Text(if (isAr) "تعديل الاسم" else "Rename Dub", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it.take(60) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newTitle.isNotBlank()) onRenameDub(target.id, newTitle)
                    renameTarget = null
                }) {
                    Text(if (isAr) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = TextSecondary)
                }
            }
        )
    }
}

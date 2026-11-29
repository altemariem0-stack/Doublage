package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLang
import com.example.model.DubScene
import com.example.model.GameRoom
import com.example.model.PlayMode
import com.example.model.UserProfile
import com.example.ui.theme.BoothOutline
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.BoothSurfaceElevated
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.LiveMint
import com.example.ui.theme.MonsterPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpotlightGold
import com.example.ui.theme.StageMidnight
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.UiState

@Composable
fun HomeLobbyScreen(
    profileState: UiState<UserProfile?>,
    activeRoomsState: UiState<List<GameRoom>>,
    scenes: List<DubScene>,
    lang: AppLang,
    noiseGateEnabled: Boolean,
    isBusy: Boolean,
    onToggleLang: () -> Unit,
    onToggleNoiseGate: () -> Unit,
    onCreateOnlineRoom: (PlayMode, String, Long) -> Unit,
    onJoinOnlineRoom: (String) -> Unit,
    onOpenExistingRoom: (String) -> Unit,
    onStartLocalParty: (PlayMode, DubScene, List<String>) -> Unit,
    onOpenPackCreator: () -> Unit,
    onOpenSavedDubs: () -> Unit,
    onSignOut: () -> Unit
) {
    val isAr = lang == AppLang.AR
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showLocalSetupDialog by remember { mutableStateOf<PlayMode?>(null) }
    var selectedScene by remember(scenes) { mutableStateOf(scenes.first()) }

    val profile = (profileState as? UiState.Success)?.data
    val activeRooms = (activeRoomsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(StageMidnight, Color(0xFF130B29), StageMidnight)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DUB TOGETHER",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = profile?.displayName ?: (if (isAr) "نجم الدبلجة" else "Dub Star"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeonCyan
                            )
                            Surface(
                                color = BoothSurface,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = SpotlightGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${profile?.wins ?: 0}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SpotlightGold
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onToggleNoiseGate,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (noiseGateEnabled) LiveMint.copy(alpha = 0.2f) else BoothSurface)
                                .testTag("noise_gate_toggle")
                        ) {
                            Icon(
                                Icons.Rounded.NoiseControlOff,
                                contentDescription = if (isAr) "فلتر الضوضاء" else "Noise Filter",
                                tint = if (noiseGateEnabled) LiveMint else TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onToggleLang,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BoothSurface)
                                .testTag("language_toggle")
                        ) {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = "Switch Language",
                                tint = NeonCyan
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BoothSurface)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = if (isAr) "تسجيل الخروج" else "Sign Out",
                                tint = ElectricCoral
                            )
                        }
                    }
                }
            }

            // Hero Online Multiplayer Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(BoothSurface)
                        .border(1.5.dp, ElectricCoral.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_stage),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.30f,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = ElectricCoral,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (isAr) "أونلاين • حتى 8 لاعبين" else "ONLINE • UP TO 8 PLAYERS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isAr) "غرفة اللعب الجماعي المباشر" else "Live Multiplayer Dub Room",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (isAr) {
                                "العب بالوضع المتوازي التنافسي أو وضع الشخصيات التعاوني، شاهد إبداعات الجميع وصوّت للفائز!"
                            } else {
                                "Play Parallel competitive or Character co-op, watch every performance live, and vote for the Oscar!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showCreateDialog = true },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("create_room_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إنشاء غرفة" else "Create Room")
                            }
                            OutlinedButton(
                                onClick = { showJoinDialog = true },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("join_room_button")
                            ) {
                                Icon(Icons.Rounded.MeetingRoom, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "انضمام بكود" else "Join Code", color = NeonCyan)
                            }
                        }
                    }
                }
            }

            // Active Rooms Quick Rejoin
            if (activeRooms.isNotEmpty()) {
                item {
                    Text(
                        text = if (isAr) "غرفك النشطة" else "Your Active Rooms",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeRooms.take(5), key = { it.code }) { room ->
                            Surface(
                                color = BoothSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                    .clickable { onOpenExistingRoom(room.code) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = room.code,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SpotlightGold
                                    )
                                    Text(
                                        text = "${room.memberUids.size}/8 • ${room.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Scene Picker Carousel
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "اختر المشهد" else "Choose a Scene",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    TextButton(
                        onClick = onOpenPackCreator,
                        modifier = Modifier.testTag("open_pack_creator_button")
                    ) {
                        Icon(Icons.Rounded.VideoCall, contentDescription = null, tint = NeonCyan)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "+ فيديو من هاتفك" else "+ Import Clip", color = NeonCyan)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(scenes, key = { it.id }) { scene ->
                        val isSelected = scene.id == selectedScene.id
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(132.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) NeonCyan else BoothOutline,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { selectedScene = scene }
                        ) {
                            Image(
                                painter = painterResource(id = scene.imageRes),
                                contentDescription = if (isAr) scene.titleAr else scene.titleEn,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, StageMidnight.copy(alpha = 0.92f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = if (isAr) scene.genreAr else scene.genreEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = if (isAr) scene.titleAr else scene.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Local & Solo Modes (Same-Device Pass & Play!)
            item {
                Text(
                    text = if (isAr) "اللعب على نفس الهاتف أو فردي" else "Same-Device Party & Solo",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeActionCard(
                        title = if (isAr) "الوضع المتوازي (تنافسي)" else "Parallel Mode (Competitive)",
                        subtitle = if (isAr) {
                            "كل لاعب يدبلج نفس المشهد بسرّية ثم تشاهدون النسخ وتصوتون للأضحك!"
                        } else {
                            "Everyone dubs the same clip secretly, then watch all versions & vote!"
                        },
                        icon = Icons.Rounded.TheaterComedy,
                        accent = ElectricCoral,
                        tag = "local_parallel_button",
                        onClick = { showLocalSetupDialog = PlayMode.PARALLEL }
                    )
                    ModeActionCard(
                        title = if (isAr) "وضع الشخصيات (تعاوني)" else "Character Mode (Co-op)",
                        subtitle = if (isAr) {
                            "يتقاسم الأصدقاء أدوار الشخصيات لصناعة فيلم مدبلج مشترك مضحك!"
                        } else {
                            "Split character roles with friends to build one hilarious combined dub!"
                        },
                        icon = Icons.Rounded.Groups,
                        accent = NeonCyan,
                        tag = "local_character_button",
                        onClick = { showLocalSetupDialog = PlayMode.CHARACTER }
                    )
                    ModeActionCard(
                        title = if (isAr) "استوديو فردي سريع" else "Solo Dub Studio",
                        subtitle = if (isAr) {
                            "جرّب صوتك ومؤثرات السنجاب والوحش والروبوت واحفظ إبداعك."
                        } else {
                            "Perform every line solo with Chipmunk, Monster, Robot & Echo effects."
                        },
                        icon = Icons.Rounded.Mic,
                        accent = SpotlightGold,
                        tag = "solo_dub_button",
                        onClick = { onStartLocalParty(PlayMode.SOLO, selectedScene, listOf(profile?.displayName ?: "You")) }
                    )
                }
            }

            // Bottom Quick Tools Row (Saved Dubs + Pack Creator)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = BoothSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, BoothOutline, RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenSavedDubs)
                            .testTag("saved_dubs_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = SpotlightGold)
                            Text(
                                text = if (isAr) "مكتبتي" else "Saved Dubs",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        color = BoothSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, BoothOutline, RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenPackCreator)
                            .testTag("pack_creator_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.VideoCall, contentDescription = null, tint = MonsterPurple)
                            Text(
                                text = if (isAr) "صانع المشاهد" else "Pack Creator",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Create Online Room Dialog
    if (showCreateDialog) {
        var roomMode by remember { mutableStateOf(PlayMode.PARALLEL) }
        var roundSec by remember { mutableStateOf(90L) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = BoothSurface,
            title = { Text(if (isAr) "إعداد غرفة أونلاين" else "Create Online Room", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isAr) "وضع اللعب:" else "Game Mode:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PlayMode.PARALLEL, PlayMode.CHARACTER).forEach { m ->
                            FilterChip(
                                selected = roomMode == m,
                                onClick = { roomMode = m },
                                label = {
                                    Text(
                                        if (m == PlayMode.PARALLEL) (if (isAr) "متوازي" else "Parallel")
                                        else (if (isAr) "شخصيات" else "Character")
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCoral,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Text(
                        text = if (isAr) "مدة الجولة: $roundSec ثانية" else "Round Timer: ${roundSec}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60L, 90L, 120L).forEach { sec ->
                            FilterChip(
                                selected = roundSec == sec,
                                onClick = { roundSec = sec },
                                label = { Text("${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = StageMidnight
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateDialog = false
                        onCreateOnlineRoom(roomMode, selectedScene.id, roundSec)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral)
                ) {
                    Text(if (isAr) "إنشاء" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Join Online Room Dialog
    if (showJoinDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = BoothSurface,
            title = { Text(if (isAr) "انضمام لغرفة" else "Join Room", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase().take(8) },
                    label = { Text(if (isAr) "أدخل كود الغرفة (مثال: DUB742)" else "Room Code (e.g. DUB742)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = codeInput.trim()
                        if (clean.length >= 4) {
                            showJoinDialog = false
                            onJoinOnlineRoom(clean)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StageMidnight)
                ) {
                    Text(if (isAr) "دخول" else "Join")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Local Pass & Play Setup Dialog
    val localMode = showLocalSetupDialog
    if (localMode != null) {
        val playerInputs = remember(localMode) {
            mutableStateListOf(
                profile?.displayName ?: (if (isAr) "اللاعب 1" else "Player 1"),
                if (isAr) "اللاعب 2" else "Player 2"
            )
        }
        AlertDialog(
            onDismissRequest = { showLocalSetupDialog = null },
            containerColor = BoothSurface,
            title = {
                Text(
                    if (localMode == PlayMode.PARALLEL) {
                        if (isAr) "لاعبو الوضع المتوازي" else "Parallel Party Players"
                    } else {
                        if (isAr) "لاعبو وضع الشخصيات" else "Character Co-op Players"
                    },
                    color = Color.White
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playerInputs.forEachIndexed { idx, name ->
                        OutlinedTextField(
                            value = name,
                            onValueChange = { playerInputs[idx] = it.take(24) },
                            label = { Text(if (isAr) "اللاعب ${idx + 1}" else "Player ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (playerInputs.size < 6) {
                        TextButton(onClick = {
                            playerInputs.add(if (isAr) "اللاعب ${playerInputs.size + 1}" else "Player ${playerInputs.size + 1}")
                        }) {
                            Text(if (isAr) "+ إضافة لاعب" else "+ Add Player", color = NeonCyan)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val names = playerInputs.toList()
                        showLocalSetupDialog = null
                        onStartLocalParty(localMode, selectedScene, names)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "ابدأ الدبلجة" else "Start Dubbing")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocalSetupDialog = null }) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ModeActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

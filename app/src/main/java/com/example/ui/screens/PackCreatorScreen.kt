package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLang
import com.example.model.DubCueLine
import com.example.model.DubRole
import com.example.model.DubScene
import com.example.ui.theme.BoothOutline
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.LiveMint
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StageMidnight
import com.example.ui.theme.TextSecondary

@Composable
fun PackCreatorScreen(
    lang: AppLang,
    onCreateAndDub: (DubScene) -> Unit,
    onBack: () -> Unit
) {
    val isAr = lang == AppLang.AR
    var pickedVideoUri by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf(if (isAr) "مشهدي الكوميدي" else "My Custom Clip") }
    var role1 by remember { mutableStateOf(if (isAr) "الشخصية أ" else "Character A") }
    var role2 by remember { mutableStateOf(if (isAr) "الشخصية ب" else "Character B") }
    var line1 by remember { mutableStateOf(if (isAr) "ماذا تفعل هنا في منتصف الليل؟!" else "What are you doing here at midnight?!") }
    var line2 by remember { mutableStateOf(if (isAr) "كنت أبحث عن الجبنة الضائعة!" else "I was looking for the missing cheese!") }
    var line3 by remember { mutableStateOf(if (isAr) "هذه أسوأ خطة في التاريخ!" else "That is the worst plan in history!") }

    // Zero-permission Android Photo Picker for VideoOnly!
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedVideoUri = uri.toString()
        }
    }

    BackHandler(onBack = onBack)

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column {
                    Text(
                        text = if (isAr) "صانع المشاهد (Pack Creator)" else "Pack Creator",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (isAr) "أضف فيديو من جهازك واكتب السطور" else "Pick any clip from your phone & write lines",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Surface(
                color = BoothSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BoothOutline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pick_video_button")
                    ) {
                        Icon(
                            if (pickedVideoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = if (pickedVideoUri != null) LiveMint else NeonCyan
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (pickedVideoUri != null) {
                                if (isAr) "تم اختيار الفيديو بنجاح!" else "Video clip attached!"
                            } else {
                                if (isAr) "اختيار فيديو من المعرض (اختياري)" else "Pick Video from Gallery (Optional)"
                            },
                            color = if (pickedVideoUri != null) LiveMint else NeonCyan
                        )
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(40) },
                        label = { Text(if (isAr) "عنوان المشهد" else "Scene Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = role1,
                            onValueChange = { role1 = it.take(24) },
                            label = { Text(if (isAr) "الشخصية 1" else "Role 1") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = role2,
                            onValueChange = { role2 = it.take(24) },
                            label = { Text(if (isAr) "الشخصية 2" else "Role 2") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = line1,
                        onValueChange = { line1 = it.take(100) },
                        label = { Text(if (isAr) "السطر 1 (${role1})" else "Line 1 (${role1})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = line2,
                        onValueChange = { line2 = it.take(100) },
                        label = { Text(if (isAr) "السطر 2 (${role2})" else "Line 2 (${role2})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = line3,
                        onValueChange = { line3 = it.take(100) },
                        label = { Text(if (isAr) "السطر 3 (${role1})" else "Line 3 (${role1})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    val customScene = DubScene(
                        id = "custom_${System.currentTimeMillis()}",
                        titleAr = title.ifBlank { "مشهد مخصص" },
                        titleEn = title.ifBlank { "Custom Scene" },
                        genreAr = "مخصص",
                        genreEn = "Custom Pack",
                        imageRes = R.drawable.img_studio_stage,
                        roles = listOf(
                            DubRole(0, role1.ifBlank { "A" }, role1.ifBlank { "A" }, 0xFF00E5FF),
                            DubRole(1, role2.ifBlank { "B" }, role2.ifBlank { "B" }, 0xFFFF3D68)
                        ),
                        cues = listOf(
                            DubCueLine(0, 0, line1, line1, "ارتجال", "Improv", 5),
                            DubCueLine(1, 1, line2, line2, "ردة فعل", "Reaction", 5),
                            DubCueLine(2, 0, line3, line3, "خاتمة", "Punchline", 5)
                        ),
                        customVideoUri = pickedVideoUri
                    )
                    onCreateAndDub(customScene)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_custom_dub_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "دبلج المشهد الآن!" else "Launch Dub Studio!")
            }
        }
    }
}

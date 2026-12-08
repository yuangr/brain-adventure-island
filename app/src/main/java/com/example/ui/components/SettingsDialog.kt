package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.Dialog
import com.example.model.AudioSettings
import com.example.model.BgmTrack
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.util.SoundPlayer

@Composable
fun SettingsDialog(
    currentSettings: AudioSettings,
    soundPlayer: SoundPlayer,
    onSaveSettings: (AudioSettings) -> Unit,
    onDismiss: () -> Unit,
    onOpenParentCenter: (() -> Unit)? = null,
    aiConfigSummary: String? = null,
    onOpenAiConfig: (() -> Unit)? = null
) {
    var sfxEnabled by remember { mutableStateOf(currentSettings.sfxEnabled) }
    var sfxVolume by remember { mutableFloatStateOf(currentSettings.sfxVolume) }

    var bgmEnabled by remember { mutableStateOf(currentSettings.bgmEnabled) }
    var bgmVolume by remember { mutableFloatStateOf(currentSettings.bgmVolume) }
    var selectedTrackId by remember { mutableStateOf(currentSettings.bgmTrackId) }

    var vibrationEnabled by remember { mutableStateOf(currentSettings.vibrationEnabled) }
    var ttsEnabled by remember { mutableStateOf(currentSettings.ttsEnabled) }

    val handleCancel: () -> Unit = {
        soundPlayer.updateSettings(currentSettings)
        onDismiss()
    }

    Dialog(onDismissRequest = handleCancel) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(2.dp, PrimarySun.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .testTag("settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PrimarySun.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "⚙️", fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "游戏声音与偏好设置",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "调节欢快音效与伴学轻音乐，打造沉浸学习体验",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = handleCancel,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("close_settings_button")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 1: SFX Settings
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF5)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimarySun.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = PrimarySun,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "答题与通关音效",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "正确回答、开宝箱与获得星级时的欢快声音",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = sfxEnabled,
                                onCheckedChange = {
                                    sfxEnabled = it
                                    soundPlayer.sfxEnabled = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PrimarySun
                                ),
                                modifier = Modifier.testTag("sfx_toggle_switch")
                            )
                        }

                        if (sfxEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "音效音量：${(sfxVolume * 100).toInt()}%",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedButton(
                                    onClick = {
                                        soundPlayer.sfxEnabled = true
                                        soundPlayer.sfxVolume = sfxVolume
                                        soundPlayer.playCorrect()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("test_sfx_button")
                                ) {
                                    Text(text = "🎵 试听欢快音效", fontSize = 11.sp, color = PrimarySun)
                                }
                            }

                            Slider(
                                value = sfxVolume,
                                onValueChange = {
                                    sfxVolume = it
                                    soundPlayer.sfxVolume = it
                                },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PrimarySun,
                                    activeTrackColor = PrimarySun,
                                    inactiveTrackColor = Color(0xFFFFE0B2)
                                ),
                                modifier = Modifier.testTag("sfx_volume_slider")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 2: BGM Settings
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F8FF)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SecondarySky.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = SecondarySky,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "伴学背景轻音乐 (BGM)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "欢快五度音阶律动，营造沉浸专注环境",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = bgmEnabled,
                                onCheckedChange = {
                                    bgmEnabled = it
                                    soundPlayer.bgmEnabled = it
                                    if (it) soundPlayer.startBgm() else soundPlayer.stopBgm()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SecondarySky
                                ),
                                modifier = Modifier.testTag("bgm_toggle_switch")
                            )
                        }

                        if (bgmEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "音乐音量：${(bgmVolume * 100).toInt()}%",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SecondarySky.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(text = "循环播放中 🎶", fontSize = 10.sp, color = SecondarySky, fontWeight = FontWeight.Bold)
                                }
                            }

                            Slider(
                                value = bgmVolume,
                                onValueChange = {
                                    bgmVolume = it
                                    soundPlayer.bgmVolume = it
                                },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = SecondarySky,
                                    activeTrackColor = SecondarySky,
                                    inactiveTrackColor = Color(0xFFB3E5FC)
                                ),
                                modifier = Modifier.testTag("bgm_volume_slider")
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "🎵 选择背景音乐曲风（点击即时试听切换）",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                BgmTrack.entries.forEach { track ->
                                    val isTrackSelected = selectedTrackId == track.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isTrackSelected) SecondarySky.copy(alpha = 0.14f) else Color.White)
                                            .border(
                                                if (isTrackSelected) 1.5.dp else 1.dp,
                                                if (isTrackSelected) SecondarySky else Color(0xFFE0E0E0),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                selectedTrackId = track.id
                                                soundPlayer.updateSettings(
                                                    AudioSettings(
                                                        sfxEnabled = sfxEnabled,
                                                        sfxVolume = sfxVolume,
                                                        bgmEnabled = true,
                                                        bgmVolume = bgmVolume,
                                                        vibrationEnabled = vibrationEnabled,
                                                        bgmTrackId = track.id,
                                                        ttsEnabled = ttsEnabled
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = track.emoji, fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${track.displayName}（${track.bpm} BPM）",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isTrackSelected) SecondarySky else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = track.moodDesc,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isTrackSelected) {
                                            Text(text = "播放中 ♪", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SecondarySky)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 2.5: TTS Read Aloud Toggle
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                    border = BorderStroke(1.dp, Color(0xFFAED581)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(text = "🗣️", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "语音朗读题目 (TTS)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "支持低年级语文与英语单词/句型发音朗读",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = ttsEnabled,
                            onCheckedChange = { ttsEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF66BB6A)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 3: Vibration Haptics
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "📳", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "触觉震动反馈",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "答对及开箱时的轻微马达震动提示",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = vibrationEnabled,
                            onCheckedChange = {
                                vibrationEnabled = it
                                soundPlayer.vibrationEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimarySun
                            ),
                            modifier = Modifier.testTag("vibration_toggle_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (onOpenAiConfig != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAiConfig()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 2.dp)) {
                            Text("🤖 AI 大模型与 API Key 设置", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            if (!aiConfigSummary.isNullOrBlank()) {
                                Text(
                                    text = aiConfigSummary,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (onOpenParentCenter != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenParentCenter()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("👨‍👩‍👧 进入家长中心（多孩档案 / 护眼提醒 / 周报）", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            sfxEnabled = true
                            sfxVolume = 0.8f
                            bgmEnabled = true
                            bgmVolume = 0.5f
                            vibrationEnabled = true
                            selectedTrackId = BgmTrack.SUNNY_ISLAND.id
                            ttsEnabled = true
                            val defaultSettings = AudioSettings(
                                sfxEnabled = true,
                                sfxVolume = 0.8f,
                                bgmEnabled = true,
                                bgmVolume = 0.5f,
                                vibrationEnabled = true,
                                bgmTrackId = BgmTrack.SUNNY_ISLAND.id,
                                ttsEnabled = true
                            )
                            soundPlayer.updateSettings(defaultSettings)
                            onSaveSettings(defaultSettings)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("reset_settings_button")
                    ) {
                        Text(text = "恢复默认", fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            val newSettings = AudioSettings(
                                sfxEnabled = sfxEnabled,
                                sfxVolume = sfxVolume,
                                bgmEnabled = bgmEnabled,
                                bgmVolume = bgmVolume,
                                vibrationEnabled = vibrationEnabled,
                                bgmTrackId = selectedTrackId,
                                ttsEnabled = ttsEnabled
                            )
                            soundPlayer.updateSettings(newSettings)
                            onSaveSettings(newSettings)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("save_settings_button")
                    ) {
                        Text(text = "保存设置 ✨", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

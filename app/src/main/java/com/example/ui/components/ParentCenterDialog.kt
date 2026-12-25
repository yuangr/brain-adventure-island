package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.UpdateCheckResult
import com.example.data.WebDavConfig
import com.example.model.ChildProfile
import com.example.model.Grade
import com.example.model.ParentSettings
import com.example.model.Subject
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongRed
import kotlinx.coroutines.launch
import kotlin.random.Random

data class ParentGateChallenge(
    val expression: String,
    val answer: Int
)

object ParentGateGenerator {
    fun nextChallenge(rng: Random = Random): ParentGateChallenge {
        return when (rng.nextInt(3)) {
            0 -> {
                val a = rng.nextInt(12, 30)
                val b = rng.nextInt(4, 10)
                ParentGateChallenge("$a × $b", a * b)
            }
            1 -> {
                val a = rng.nextInt(6, 13)
                val b = rng.nextInt(6, 10)
                val c = rng.nextInt(11, 30)
                ParentGateChallenge("$a × $b + $c", a * b + c)
            }
            else -> {
                val a = rng.nextInt(7, 14)
                val b = rng.nextInt(6, 10)
                val c = rng.nextInt(11, 29)
                ParentGateChallenge("$a × $b - $c", a * b - c)
            }
        }
    }
}

@Composable
fun ParentCenterDialog(
    profiles: List<ChildProfile>,
    activeProfile: ChildProfile,
    parentSettings: ParentSettings,
    weeklyReportText: String,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (name: String, avatarEmoji: String, gradeNumber: Int) -> Unit,
    onUpdateParentSettings: (ParentSettings) -> Unit,
    onDismiss: () -> Unit,
    aiConfigSummary: String? = null,
    onOpenAiConfig: (() -> Unit)? = null,
    onExportBackup: (() -> String)? = null,
    onImportBackup: ((String) -> Result<Int>)? = null,
    todayStudiedMinutes: Int = 0,
    webDavConfig: WebDavConfig = WebDavConfig(),
    onSaveWebDavConfig: ((WebDavConfig) -> Unit)? = null,
    onTestWebDav: (suspend (WebDavConfig) -> Result<String>)? = null,
    onUploadWebDav: (suspend () -> Result<String>)? = null,
    onDownloadWebDav: (suspend () -> Result<Int>)? = null,
    currentVersionName: String = "1.1",
    onCheckUpdate: (suspend () -> Result<UpdateCheckResult>)? = null,
    totalQuestionCount: Int = 0,
    expandedQuestionCount: Int = 0,
    defaultExpandGrade: Int = 1,
    defaultExpandSubject: Subject = Subject.MATH,
    onAiExpandBank: (suspend (grade: Int, subject: Subject) -> Result<Int>)? = null,
    onLocalExpandBank: (suspend (grade: Int, subject: Subject) -> Result<Int>)? = null,
    onImportCustomQuestions: (suspend (rawJson: String, grade: Int, subject: Subject) -> Result<Int>)? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        ParentCenterPanel(
            profiles = profiles,
            activeProfile = activeProfile,
            parentSettings = parentSettings,
            weeklyReportText = weeklyReportText,
            onSwitchProfile = onSwitchProfile,
            onCreateProfile = onCreateProfile,
            onUpdateParentSettings = onUpdateParentSettings,
            onDismiss = onDismiss,
            aiConfigSummary = aiConfigSummary,
            onOpenAiConfig = onOpenAiConfig,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            todayStudiedMinutes = todayStudiedMinutes,
            webDavConfig = webDavConfig,
            onSaveWebDavConfig = onSaveWebDavConfig,
            onTestWebDav = onTestWebDav,
            onUploadWebDav = onUploadWebDav,
            onDownloadWebDav = onDownloadWebDav,
            currentVersionName = currentVersionName,
            onCheckUpdate = onCheckUpdate,
            totalQuestionCount = totalQuestionCount,
            expandedQuestionCount = expandedQuestionCount,
            defaultExpandGrade = defaultExpandGrade,
            defaultExpandSubject = defaultExpandSubject,
            onAiExpandBank = onAiExpandBank,
            onLocalExpandBank = onLocalExpandBank,
            onImportCustomQuestions = onImportCustomQuestions
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ParentCenterPanel(
    profiles: List<ChildProfile>,
    activeProfile: ChildProfile,
    parentSettings: ParentSettings,
    weeklyReportText: String,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (name: String, avatarEmoji: String, gradeNumber: Int) -> Unit,
    onUpdateParentSettings: (ParentSettings) -> Unit,
    onDismiss: () -> Unit,
    aiConfigSummary: String? = null,
    onOpenAiConfig: (() -> Unit)? = null,
    onExportBackup: (() -> String)? = null,
    onImportBackup: ((String) -> Result<Int>)? = null,
    todayStudiedMinutes: Int = 0,
    webDavConfig: WebDavConfig = WebDavConfig(),
    onSaveWebDavConfig: ((WebDavConfig) -> Unit)? = null,
    onTestWebDav: (suspend (WebDavConfig) -> Result<String>)? = null,
    onUploadWebDav: (suspend () -> Result<String>)? = null,
    onDownloadWebDav: (suspend () -> Result<Int>)? = null,
    currentVersionName: String = "1.1",
    onCheckUpdate: (suspend () -> Result<UpdateCheckResult>)? = null,
    totalQuestionCount: Int = 0,
    expandedQuestionCount: Int = 0,
    defaultExpandGrade: Int = 1,
    defaultExpandSubject: Subject = Subject.MATH,
    onAiExpandBank: (suspend (grade: Int, subject: Subject) -> Result<Int>)? = null,
    onLocalExpandBank: (suspend (grade: Int, subject: Subject) -> Result<Int>)? = null,
    onImportCustomQuestions: (suspend (rawJson: String, grade: Int, subject: Subject) -> Result<Int>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isVerified by remember { mutableStateOf(false) }
    var gateChallenge by remember { mutableStateOf(ParentGateGenerator.nextChallenge()) }
    var gateInput by remember { mutableStateOf("") }
    var gateError by remember { mutableStateOf(false) }

    var showNewProfileForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newEmoji by remember { mutableStateOf("🦊") }
    var newGrade by remember { mutableIntStateOf(1) }

    var showImportBox by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var backupFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    var expandGrade by remember(defaultExpandGrade) { mutableIntStateOf(defaultExpandGrade) }
    var expandSubject by remember(defaultExpandSubject) { mutableStateOf(defaultExpandSubject) }
    var isExpandingBank by remember { mutableStateOf(false) }
    var expandFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var showCustomImportBox by remember { mutableStateOf(false) }
    var customImportJson by remember { mutableStateOf("") }

    var showWebDavBox by remember { mutableStateOf(false) }
    var davUrl by remember(webDavConfig) { mutableStateOf(webDavConfig.serverUrl) }
    var davUser by remember(webDavConfig) { mutableStateOf(webDavConfig.username) }
    var davPass by remember(webDavConfig) { mutableStateOf(webDavConfig.password) }
    var davFile by remember(webDavConfig) { mutableStateOf(webDavConfig.remoteFileName) }
    var isWebDavBusy by remember { mutableStateOf(false) }
    var webDavFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth().padding(6.dp)
    ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "👨‍👩‍👧 家长中心与护眼管控",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!isVerified) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF5)),
                        border = BorderStroke(1.dp, PrimarySun.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "🔒 家长身份验证",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "请计算：${gateChallenge.expression} = ？",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PrimarySun
                                )
                                Text(
                                    text = "🔄 换一题",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SecondarySky,
                                    modifier = Modifier.clickable {
                                        gateChallenge = ParentGateGenerator.nextChallenge()
                                        gateInput = ""
                                        gateError = false
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = gateInput,
                                onValueChange = {
                                    gateInput = it
                                    gateError = false
                                },
                                label = { Text("输入计算结果") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (gateError) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "答案不对哦，请家长重新核对后再试", fontSize = 11.sp, color = WrongRed)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (gateInput.trim().toIntOrNull() == gateChallenge.answer) {
                                        isVerified = true
                                    } else {
                                        gateError = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("验证进入", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // 1. Multi-Child Profile Management
                    Text(text = "🧒 多孩学习档案切换", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    profiles.forEach { prof ->
                        val isActive = prof.id == activeProfile.id
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive) PrimarySun.copy(alpha = 0.12f) else Color(0xFFFAFAFA)
                            ),
                            border = BorderStroke(1.dp, if (isActive) PrimarySun else Color(0xFFE0E0E0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onSwitchProfile(prof.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = prof.avatarEmoji, fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = prof.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "${Grade.fromNumber(prof.gradeNumber).displayName}档案", fontSize = 11.sp, color = Color.Gray)
                                }
                                Text(
                                    text = if (isActive) "当前使用 ✓" else "切换",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) PrimarySun else SecondarySky
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    if (!showNewProfileForm) {
                        OutlinedButton(
                            onClick = { showNewProfileForm = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("➕ 新建孩子档案", fontSize = 12.sp)
                        }
                    } else {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F8FF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newName,
                                    onValueChange = { newName = it },
                                    label = { Text("孩子昵称（如：二宝）") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("🦊", "🐼", "🦁", "🐸").forEach { em ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (newEmoji == em) PrimarySun.copy(alpha = 0.2f) else Color.White)
                                                .border(1.dp, if (newEmoji == em) PrimarySun else Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
                                                .clickable { newEmoji = em }
                                                .padding(8.dp)
                                        ) {
                                            Text(text = em, fontSize = 18.sp)
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Grade.entries.forEach { g ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (newGrade == g.gradeNumber) PrimarySun else Color.White)
                                                .clickable { newGrade = g.gradeNumber }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                                .testTag("profile_grade_chip_${g.gradeNumber}")
                                        ) {
                                            Text(
                                                text = g.shortLabel,
                                                fontSize = 11.sp,
                                                color = if (newGrade == g.gradeNumber) Color.White else Color.DarkGray
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { showNewProfileForm = false }, modifier = Modifier.weight(1f)) {
                                        Text("取消", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            onCreateProfile(newName, newEmoji, newGrade)
                                            newName = ""
                                            showNewProfileForm = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("创建并切换", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Eye-Care Reminder Intervals & Daily Limit
                    Text(text = "👀 护眼定时休息提醒", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(15 to "15分钟", 20 to "20分钟", 30 to "30分钟", 0 to "关闭").forEach { (mins, label) ->
                            val selected = parentSettings.eyeCareMinutes == mins
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) SecondarySky else Color(0xFFF2F2F2))
                                    .clickable {
                                        onUpdateParentSettings(parentSettings.copy(eyeCareMinutes = mins))
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color.DarkGray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "⏱️ 每日学习总时长上限", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(text = "今日已学 $todayStudiedMinutes 分钟", fontSize = 11.sp, color = SecondarySky, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(30 to "30分钟", 45 to "45分钟", 60 to "60分钟", 0 to "不限").forEach { (mins, label) ->
                            val selected = parentSettings.dailyLimitMinutes == mins
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) PrimarySun else Color(0xFFF2F2F2))
                                    .clickable {
                                        onUpdateParentSettings(parentSettings.copy(dailyLimitMinutes = mins))
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color.DarkGray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Weekly Report & Share
                    Text(text = "📊 学情周报摘要", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = weeklyReportText,
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            color = Color(0xFF2E2014),
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "智趣闯关岛 · 学情周报")
                                putExtra(Intent.EXTRA_TEXT, weeklyReportText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "分享学情周报"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CorrectGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📤 分享学情周报", fontWeight = FontWeight.Bold)
                    }

                    if (onOpenAiConfig != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenAiConfig()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text("🤖 配置 AI 接口 / API Key / 模型列表", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                if (!aiConfigSummary.isNullOrBlank()) {
                                    Text(
                                        text = aiConfigSummary,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (onAiExpandBank != null || onLocalExpandBank != null || onImportCustomQuestions != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFF)),
                            border = BorderStroke(1.dp, SecondarySky.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("question_bank_expansion_section")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "📚 题库自动扩充与管理",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SecondarySky
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "当前本地总题库：${totalQuestionCount} 题（其中动态/AI已扩充 ${expandedQuestionCount} 题）",
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (parentSettings.autoExpandQuestionBank) Color(0xFFE8F7EE) else Color(0xFFF0F0F0))
                                        .clickable {
                                            onUpdateParentSettings(
                                                parentSettings.copy(autoExpandQuestionBank = !parentSettings.autoExpandQuestionBank)
                                            )
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("toggle_auto_expand_bank")
                                ) {
                                    Text(
                                        text = if (parentSettings.autoExpandQuestionBank) {
                                            "🤖 闯关题少时自动后台 AI 扩充：已开启 ✓"
                                        } else {
                                            "🤖 闯关题少时自动后台 AI 扩充：已关闭（点此开启）"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (parentSettings.autoExpandQuestionBank) CorrectGreen else Color.Gray
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Grade.entries.forEach { g ->
                                        val selected = expandGrade == g.gradeNumber
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) PrimarySun else Color.White)
                                                .clickable { expandGrade = g.gradeNumber }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = g.shortLabel,
                                                fontSize = 11.sp,
                                                color = if (selected) Color.White else Color.DarkGray
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Subject.entries.forEach { subj ->
                                        val selected = expandSubject == subj
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) SecondarySky else Color.White)
                                                .clickable { expandSubject = subj }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${subj.iconEmoji} ${subj.displayName}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else Color.DarkGray
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (onAiExpandBank != null) {
                                        Button(
                                            onClick = {
                                                isExpandingBank = true
                                                expandFeedback = null
                                                scope.launch {
                                                    val res = onAiExpandBank(expandGrade, expandSubject)
                                                    isExpandingBank = false
                                                    expandFeedback = res.fold(
                                                        onSuccess = { n -> "✨ AI 已为「${Grade.fromNumber(expandGrade).displayName}${expandSubject.displayName}」新增 $n 道题并持久化到本地题库！" to true },
                                                        onFailure = { e -> (e.message ?: "AI 扩充失败") to false }
                                                    )
                                                }
                                            },
                                            enabled = !isExpandingBank,
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).testTag("btn_ai_expand_bank")
                                        ) {
                                            Text(if (isExpandingBank) "生成中..." else "🤖 AI 扩充+6", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (onLocalExpandBank != null) {
                                        OutlinedButton(
                                            onClick = {
                                                isExpandingBank = true
                                                expandFeedback = null
                                                scope.launch {
                                                    val res = onLocalExpandBank(expandGrade, expandSubject)
                                                    isExpandingBank = false
                                                    expandFeedback = res.fold(
                                                        onSuccess = { n -> "⚡ 离线引擎已扩充 $n 道不重复新题（每关+3题）！" to true },
                                                        onFailure = { e -> (e.message ?: "离线扩充失败") to false }
                                                    )
                                                }
                                            },
                                            enabled = !isExpandingBank,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).testTag("btn_local_expand_bank")
                                        ) {
                                            Text("⚡ 离线扩充+15", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (onImportCustomQuestions != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { showCustomImportBox = !showCustomImportBox },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (showCustomImportBox) "收起 JSON 导入" else "📥 批量导入自定义题库 JSON", fontSize = 11.sp)
                                    }
                                    if (showCustomImportBox) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = customImportJson,
                                            onValueChange = { customImportJson = it },
                                            label = { Text("粘贴 4 选 1 题目 JSON 数组", fontSize = 11.sp) },
                                            singleLine = false,
                                            maxLines = 4,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    val res = onImportCustomQuestions(customImportJson, expandGrade, expandSubject)
                                                    expandFeedback = res.fold(
                                                        onSuccess = { n ->
                                                            customImportJson = ""
                                                            showCustomImportBox = false
                                                            "🎉 成功导入 $n 道自定义题目到本地题库！" to true
                                                        },
                                                        onFailure = { e -> (e.message ?: "导入失败") to false }
                                                    )
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("确认导入题目", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (expandFeedback != null) {
                                    val (msg, isOk) = expandFeedback!!
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = msg,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = if (isOk) CorrectGreen else WrongRed
                                    )
                                }
                            }
                        }
                    }

                    if (onExportBackup != null || onImportBackup != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(text = "💾 学习档案本地备份与迁移", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "学习档案保存在手机本地，换机或卸载重装前可导出 JSON 备份。",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (onExportBackup != null) {
                                OutlinedButton(
                                    onClick = {
                                        val json = onExportBackup()
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("brain_adventure_backup", json))
                                        backupFeedback = "已复制全部档案备份 JSON 到剪贴板（共 ${json.length} 字符），也可通过系统分享保存" to true
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "智趣闯关岛学习档案备份.json")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "导出学习档案备份"))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("📤 导出备份", fontSize = 12.sp)
                                }
                            }
                            if (onImportBackup != null) {
                                OutlinedButton(
                                    onClick = { showImportBox = !showImportBox },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (showImportBox) "收起导入" else "📥 导入恢复", fontSize = 12.sp)
                                }
                            }
                        }

                        if (showImportBox && onImportBackup != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = importJsonText,
                                onValueChange = { importJsonText = it },
                                label = { Text("粘贴之前导出的备份 JSON 内容", fontSize = 11.sp) },
                                singleLine = false,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    val res = onImportBackup(importJsonText)
                                    res.fold(
                                        onSuccess = { count ->
                                            backupFeedback = "🎉 成功恢复 $count 个学习档案与进度！" to true
                                            importJsonText = ""
                                            showImportBox = false
                                        },
                                        onFailure = { err ->
                                            backupFeedback = (err.message ?: "导入失败") to false
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("确认恢复档案进度", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (backupFeedback != null) {
                            val (msg, isOk) = backupFeedback!!
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg,
                                fontSize = 11.sp,
                                color = if (isOk) CorrectGreen else WrongRed,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    if (onSaveWebDavConfig != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "☁️ WebDAV 云同步（NAS / 坚果云）", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (showWebDavBox) "收起 ▴" else "展开配置 ▾",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky,
                                modifier = Modifier.clickable { showWebDavBox = !showWebDavBox }
                            )
                        }
                        if (showWebDavBox) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = davUrl,
                                onValueChange = { davUrl = it },
                                label = { Text("WebDAV 目录地址（如 https://.../dav/）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = davUser,
                                onValueChange = { davUser = it },
                                label = { Text("账号 / 用户名", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = davPass,
                                onValueChange = { davPass = it },
                                label = { Text("密码 / 应用授权码（已加密保存）", fontSize = 11.sp) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = davFile,
                                onValueChange = { davFile = it },
                                label = { Text("云端备份文件名", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val cfg = WebDavConfig(davUrl, davUser, davPass, davFile)
                                        onSaveWebDavConfig(cfg)
                                        if (onTestWebDav != null) {
                                            isWebDavBusy = true
                                            scope.launch {
                                                val res = onTestWebDav(cfg)
                                                isWebDavBusy = false
                                                res.fold(
                                                    onSuccess = { webDavFeedback = it to true },
                                                    onFailure = { webDavFeedback = (it.message ?: "连接失败") to false }
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isWebDavBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("测试", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSaveWebDavConfig(WebDavConfig(davUrl, davUser, davPass, davFile))
                                        if (onUploadWebDav != null) {
                                            isWebDavBusy = true
                                            scope.launch {
                                                val res = onUploadWebDav()
                                                isWebDavBusy = false
                                                res.fold(
                                                    onSuccess = { webDavFeedback = it to true },
                                                    onFailure = { webDavFeedback = (it.message ?: "上传失败") to false }
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isWebDavBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("☁️ 上传", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        onSaveWebDavConfig(WebDavConfig(davUrl, davUser, davPass, davFile))
                                        if (onDownloadWebDav != null) {
                                            isWebDavBusy = true
                                            scope.launch {
                                                val res = onDownloadWebDav()
                                                isWebDavBusy = false
                                                res.fold(
                                                    onSuccess = { c -> webDavFeedback = "🎉 已从云端恢复 $c 个档案进度！" to true },
                                                    onFailure = { webDavFeedback = (it.message ?: "下载失败") to false }
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isWebDavBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Text("⬇️ 拉取恢复", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (isWebDavBusy) {
                                Spacer(modifier = Modifier.height(6.dp))
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            }
                            if (webDavFeedback != null) {
                                val (msg, ok) = webDavFeedback!!
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = msg, fontSize = 11.sp, color = if (ok) CorrectGreen else WrongRed)
                            }
                        }
                    }

                    if (onCheckUpdate != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "🚀 应用版本：v$currentVersionName", fontSize = 12.sp, color = Color.DarkGray)
                            OutlinedButton(
                                onClick = {
                                    isCheckingUpdate = true
                                    updateError = null
                                    scope.launch {
                                        val res = onCheckUpdate()
                                        isCheckingUpdate = false
                                        res.fold(
                                            onSuccess = { updateResult = it },
                                            onFailure = { updateError = it.message ?: "检查更新失败" }
                                        )
                                    }
                                },
                                enabled = !isCheckingUpdate,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (isCheckingUpdate) "检查中..." else "🔄 检查新版本", fontSize = 11.sp)
                            }
                        }
                        if (updateError != null) {
                            Text(text = updateError!!, fontSize = 11.sp, color = WrongRed)
                        }
                        updateResult?.let { u ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F8FF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (u.hasUpdate) "发现新版本 ${u.latestTag}！" else "已是最新版本（${u.latestTag}）",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (u.hasUpdate) PrimarySun else CorrectGreen
                                    )
                                    if (u.releaseNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = u.releaseNotes, fontSize = 11.sp, color = Color.DarkGray)
                                    }
                                    if (u.hasUpdate && u.downloadUrl.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(
                                            onClick = {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.downloadUrl)))
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("前往下载覆盖安装新版本", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

@Composable
fun EyeCareReminderDialog(
    minutesStudied: Int,
    onContinue: () -> Unit
) {
    Dialog(onDismissRequest = onContinue) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, CorrectGreen),
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "🌿👀", fontSize = 42.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "护眼休息时间到啦！",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CorrectGreen
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "你已经连续专注学习 $minutesStudied 分钟了，起来看看窗外远处的绿色植物、做做眼保健操休息 20 秒吧！",
                    fontSize = 13.sp,
                    color = Color(0xFF5D4037),
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = CorrectGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("我已远眺休息好啦 ✨", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DailyLimitLockDialog(
    studiedMinutes: Int,
    limitMinutes: Int,
    onUnlockExtra15Minutes: () -> Unit
) {
    var gateChallenge by remember { mutableStateOf(ParentGateGenerator.nextChallenge()) }
    var gateInput by remember { mutableStateOf("") }
    var gateError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, PrimarySun),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("daily_limit_lock_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "🌙⏰", fontSize = 40.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "今日学习时长已达上限",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimarySun
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "今日已累计学习 $studiedMinutes 分钟（上限 $limitMinutes 分钟）。保护视力，休息一下吧！如需继续，请家长计算解锁：",
                    fontSize = 12.sp,
                    color = Color(0xFF5D4037),
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "请计算：${gateChallenge.expression} = ？",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SecondarySky
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = gateInput,
                    onValueChange = {
                        gateInput = it
                        gateError = false
                    },
                    label = { Text("输入计算结果解锁 +15 分钟") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (gateError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("计算有误，请重新核对后再试", fontSize = 11.sp, color = WrongRed)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (gateInput.trim().toIntOrNull() == gateChallenge.answer) {
                            onUnlockExtra15Minutes()
                        } else {
                            gateError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("家长验证并延时 15 分钟", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

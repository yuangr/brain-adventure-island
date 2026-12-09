package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AiTutorService
import com.example.model.AiConfig
import com.example.model.AiProtocol
import com.example.model.AiProviderPreset
import com.example.model.AiVisionCapability
import com.example.model.AiVisionMode
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongRed
import kotlinx.coroutines.launch

@Composable
fun AiConfigDialog(
    currentConfig: AiConfig,
    aiTutorService: AiTutorService,
    onSaveConfig: (AiConfig) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        AiConfigPanel(
            currentConfig = currentConfig,
            aiTutorService = aiTutorService,
            onSaveConfig = onSaveConfig,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiConfigPanel(
    currentConfig: AiConfig,
    aiTutorService: AiTutorService,
    onSaveConfig: (AiConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var presetId by remember { mutableStateOf(currentConfig.presetId) }
    var protocol by remember { mutableStateOf(currentConfig.protocol) }
    var baseUrl by remember { mutableStateOf(currentConfig.baseUrl) }
    var apiKey by remember { mutableStateOf(currentConfig.apiKey) }
    var model by remember { mutableStateOf(currentConfig.model) }
    var availableModels by remember { mutableStateOf(currentConfig.cachedModels) }

    var visionMode by remember { mutableStateOf(currentConfig.visionMode) }
    var visionPresetId by remember { mutableStateOf(currentConfig.visionPresetId) }
    var visionProtocol by remember { mutableStateOf(currentConfig.visionProtocol) }
    var visionBaseUrl by remember { mutableStateOf(currentConfig.visionBaseUrl) }
    var visionApiKey by remember { mutableStateOf(currentConfig.visionApiKey) }
    var visionModel by remember { mutableStateOf(currentConfig.visionModel) }
    var visionAvailableModels by remember { mutableStateOf(currentConfig.visionCachedModels) }

    var showApiKey by remember { mutableStateOf(false) }
    var showVisionApiKey by remember { mutableStateOf(false) }
    var modelSearch by remember { mutableStateOf("") }
    var isFetchingModels by remember { mutableStateOf(false) }
    var fetchFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var isFetchingVisionModels by remember { mutableStateOf(false) }
    var visionFetchFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var guideInitialPresetId by remember { mutableStateOf(presetId) }

    if (showGuideDialog) {
        ApiKeyGuideDialog(
            initialPresetId = guideInitialPresetId,
            onApplyBeginnerCombo = { combo ->
                presetId = combo.primaryPreset.id
                protocol = combo.primaryPreset.protocol
                baseUrl = combo.primaryPreset.defaultBaseUrl
                model = combo.primaryPreset.defaultModel
                availableModels = emptyList()
                fetchFeedback = null

                visionMode = combo.visionMode
                val vp = combo.visionPreset ?: combo.primaryPreset
                visionPresetId = vp.id
                visionProtocol = vp.protocol
                visionBaseUrl = vp.defaultBaseUrl
                visionModel = vp.defaultVisionModel ?: vp.defaultModel
                visionAvailableModels = emptyList()
                visionFetchFeedback = null
                showGuideDialog = false
            },
            onSelectProviderFromGuide = { chosenPreset ->
                if (visionMode == AiVisionMode.DEDICATED_PROVIDER && guideInitialPresetId == visionPresetId) {
                    visionPresetId = chosenPreset.id
                    visionProtocol = chosenPreset.protocol
                    visionBaseUrl = chosenPreset.defaultBaseUrl
                    visionModel = chosenPreset.defaultVisionModel ?: chosenPreset.defaultModel
                    visionAvailableModels = emptyList()
                    visionFetchFeedback = null
                } else {
                    presetId = chosenPreset.id
                    protocol = chosenPreset.protocol
                    baseUrl = chosenPreset.defaultBaseUrl
                    model = chosenPreset.defaultModel
                    availableModels = emptyList()
                    fetchFeedback = null
                }
                showGuideDialog = false
            },
            onDismiss = { showGuideDialog = false }
        )
    }

    val primarySupportsVision = remember(model, protocol, presetId) {
        AiVisionCapability.isLikelyVisionModel(model, protocol, presetId)
    }

    val filteredModels = remember(availableModels, modelSearch) {
        val q = modelSearch.trim().lowercase()
        if (q.isEmpty()) availableModels else availableModels.filter { it.lowercase().contains(q) }
    }

    val sortedVisionModels = remember(visionAvailableModels, visionProtocol, visionPresetId) {
        visionAvailableModels.sortedByDescending {
            AiVisionCapability.isLikelyVisionModel(it, visionProtocol, visionPresetId)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)
            .testTag("ai_config_dialog")
    ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🤖 AI 大模型与 API Key 设置",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        Text(
                            text = "内置常见 AI 厂商标准协议 · 支持读取可用模型",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Beginner API Key Guide Banner
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7EB)),
                    border = BorderStroke(1.dp, Color(0xFFFFCC80)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            guideInitialPresetId = presetId
                            showGuideDialog = true
                        }
                        .testTag("btn_open_api_guide")
                ) {
                    Text(
                        text = "📖 不会申请 API Key？点我看各厂商保姆级获取教程（含免费额度与一键新手方案）→",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB35300),
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 1. Provider Presets
                Text(text = "1. 选择常见 AI 厂商（或自定义）", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AiProviderPreset.entries.forEach { preset ->
                        val selected = presetId == preset.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) PrimarySun else Color(0xFFF3F3F3))
                                .clickable {
                                    presetId = preset.id
                                    protocol = preset.protocol
                                    if (preset != AiProviderPreset.CUSTOM) {
                                        baseUrl = preset.defaultBaseUrl
                                        model = preset.defaultModel
                                    }
                                    availableModels = emptyList()
                                    fetchFeedback = null
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("ai_preset_${preset.id}")
                        ) {
                            Text(
                                text = preset.displayName,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Color.White else Color.DarkGray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Standard Protocol Selector
                Text(text = "2. 接口标准协议", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AiProtocol.entries.forEach { p ->
                        val selected = protocol == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) SecondarySky else Color(0xFFF3F3F3))
                                .clickable {
                                    protocol = p
                                    fetchFeedback = null
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.shortLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color.DarkGray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. Base URL & API Key
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL（如 https://api.deepseek.com/v1）", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key（仅保存在本地设备）", fontSize = 12.sp) },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Text(text = if (showApiKey) "🙈" else "👁️", fontSize = 14.sp)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                val currentPresetDisplay = AiProviderPreset.fromId(presetId).displayName
                Text(
                    text = "❓ 不知道怎么获取 $currentPresetDisplay 的 Key？点我看 3 步教程 →",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SecondarySky,
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .clickable {
                            guideInitialPresetId = presetId
                            showGuideDialog = true
                        }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Fetch Available Models Button
                OutlinedButton(
                    onClick = {
                        isFetchingModels = true
                        fetchFeedback = null
                        coroutineScope.launch {
                            val res = aiTutorService.fetchAvailableModels(protocol, baseUrl, apiKey)
                            isFetchingModels = false
                            res.fold(
                                onSuccess = { list ->
                                    availableModels = list
                                    if (model.isBlank() || !list.contains(model)) {
                                        model = list.first()
                                    }
                                    fetchFeedback = "成功读取 ${list.size} 个可用模型，请在下方点选或搜索！" to true
                                },
                                onFailure = { err ->
                                    fetchFeedback = (err.message ?: "读取模型失败") to false
                                }
                            )
                        }
                    },
                    enabled = !isFetchingModels,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_fetch_models")
                ) {
                    if (isFetchingModels) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = SecondarySky
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("正在读取模型列表...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("🔄 根据 Base URL 与 API Key 读取可用模型列表", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SecondarySky)
                    }
                }

                if (fetchFeedback != null) {
                    val (msg, isOk) = fetchFeedback!!
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg,
                        fontSize = 11.sp,
                        color = if (isOk) CorrectGreen else WrongRed,
                        lineHeight = 16.sp
                    )
                }

                // 5. Available Model Picker (when fetched or cached)
                if (availableModels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FBFF)),
                        border = BorderStroke(1.dp, SecondarySky.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "可选模型（点击选用 · 共 ${availableModels.size} 个）",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky
                            )
                            if (availableModels.size > 6) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = modelSearch,
                                    onValueChange = { modelSearch = it },
                                    label = { Text("搜索过滤模型名称...", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 150.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                filteredModels.take(50).forEach { m ->
                                    val isChosen = model == m
                                    val isVision = AiVisionCapability.isLikelyVisionModel(m, protocol, presetId)
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isChosen) SecondarySky.copy(alpha = 0.16f) else Color.White)
                                            .border(
                                                1.dp,
                                                if (isChosen) SecondarySky else Color(0xFFE5E5E5),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { model = m }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = if (isChosen) "✓ $m" else m,
                                            fontSize = 12.sp,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isChosen) SecondarySky else Color.DarkGray,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (isVision) "📷 识图" else "📝 纯文本",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isVision) CorrectGreen else Color(0xFF9E6B00)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Direct Model Input
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("当前使用模型 ID（支持手填或上方点选）", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Primary Model Vision Capability Hint
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (primarySupportsVision) Color(0xFFEEFBF3) else Color(0xFFFFF8E8)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (primarySupportsVision) CorrectGreen.copy(alpha = 0.4f) else Color(0xFFFFB74D)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!primarySupportsVision) Modifier.testTag("text_only_vision_warning") else Modifier)
                ) {
                    Text(
                        text = if (primarySupportsVision) {
                            "✅ 当前主模型支持文本 + 视觉识图，可直接用于拍照识题"
                        } else {
                            "⚠️ 当前主模型（${model.ifBlank { "未填" }}）仅支持纯文本，不支持拍照识图；如需拍照识题，请在下方配置独立视觉模型或同厂商视觉模型。"
                        },
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = if (primarySupportsVision) Color(0xFF1F6E3D) else Color(0xFF8C5300),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5. Vision / Multimodal Routing Section
                Text(text = "5. 拍照识图（多模态视觉）设置", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AiVisionMode.entries.forEach { mode ->
                        val selected = visionMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) PrimarySun else Color(0xFFF3F3F3))
                                .clickable {
                                    visionMode = mode
                                    if (mode == AiVisionMode.SAME_PROVIDER_MODEL) {
                                        val suggested = AiProviderPreset.fromId(presetId).defaultVisionModel
                                        if (!suggested.isNullOrBlank() && (visionModel.isBlank() || visionPresetId != presetId)) {
                                            visionModel = suggested
                                        }
                                    }
                                    visionFetchFeedback = null
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp)
                                .testTag("ai_vision_mode_${mode.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color.DarkGray
                            )
                        }
                    }
                }

                if (visionMode == AiVisionMode.SAME_PROVIDER_MODEL) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val sameProviderVisionCandidates = remember(availableModels, protocol, presetId) {
                        availableModels.filter { AiVisionCapability.isLikelyVisionModel(it, protocol, presetId) }
                    }
                    if (sameProviderVisionCandidates.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            sameProviderVisionCandidates.take(10).forEach { vm ->
                                val chosen = visionModel == vm
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (chosen) SecondarySky else Color(0xFFF3F7FF))
                                        .clickable { visionModel = vm }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "📷 $vm",
                                        fontSize = 11.sp,
                                        color = if (chosen) Color.White else SecondarySky,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    OutlinedTextField(
                        value = visionModel,
                        onValueChange = { visionModel = it },
                        label = { Text("同厂商视觉模型 ID（如 qwen-vl-plus / glm-4v-flash）", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_same_provider_vision_model")
                    )
                }

                if (visionMode == AiVisionMode.DEDICATED_PROVIDER) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FBFF)),
                        border = BorderStroke(1.dp, SecondarySky.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dedicated_vision_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "选择视觉厂商（拍照识图专属，不影响主对话/出题模型）",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AiProviderPreset.entries.filter { it.supportsVisionPreset }.forEach { preset ->
                                    val selected = visionPresetId == preset.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) SecondarySky else Color.White)
                                            .border(
                                                1.dp,
                                                if (selected) SecondarySky else Color(0xFFE0E0E0),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                visionPresetId = preset.id
                                                visionProtocol = preset.protocol
                                                if (preset != AiProviderPreset.CUSTOM) {
                                                    visionBaseUrl = preset.defaultBaseUrl
                                                    visionModel = preset.defaultVisionModel ?: preset.defaultModel
                                                }
                                                visionAvailableModels = emptyList()
                                                visionFetchFeedback = null
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                            .testTag("ai_vision_preset_${preset.id}")
                                    ) {
                                        Text(
                                            text = preset.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) Color.White else Color.DarkGray
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AiProtocol.entries.forEach { p ->
                                    val selected = visionProtocol == p
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) SecondarySky else Color.White)
                                            .border(
                                                1.dp,
                                                if (selected) SecondarySky else Color(0xFFE0E0E0),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                visionProtocol = p
                                                visionFetchFeedback = null
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p.shortLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else Color.DarkGray
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = visionBaseUrl,
                                onValueChange = { visionBaseUrl = it },
                                label = { Text("视觉 Base URL", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = visionApiKey,
                                onValueChange = { visionApiKey = it },
                                label = { Text("视觉 API Key（仅加密保存本地）", fontSize = 11.sp) },
                                singleLine = true,
                                visualTransformation = if (showVisionApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showVisionApiKey = !showVisionApiKey }) {
                                        Text(text = if (showVisionApiKey) "🙈" else "👁️", fontSize = 13.sp)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            val currentVisionDisplay = AiProviderPreset.fromId(visionPresetId).displayName
                            Text(
                                text = "❓ 如何申请 $currentVisionDisplay 视觉 Key？点我看教程 →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clickable {
                                        guideInitialPresetId = visionPresetId
                                        showGuideDialog = true
                                    }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = {
                                    isFetchingVisionModels = true
                                    visionFetchFeedback = null
                                    coroutineScope.launch {
                                        val res = aiTutorService.fetchAvailableModels(visionProtocol, visionBaseUrl, visionApiKey)
                                        isFetchingVisionModels = false
                                        res.fold(
                                            onSuccess = { list ->
                                                visionAvailableModels = list
                                                if (visionModel.isBlank() || !list.contains(visionModel)) {
                                                    visionModel = list.firstOrNull {
                                                        AiVisionCapability.isLikelyVisionModel(it, visionProtocol, visionPresetId)
                                                    } ?: list.first()
                                                }
                                                visionFetchFeedback = "成功读取 ${list.size} 个视觉接口模型，可点击下方选用" to true
                                            },
                                            onFailure = { err ->
                                                visionFetchFeedback = (err.message ?: "读取视觉模型失败") to false
                                            }
                                        )
                                    }
                                },
                                enabled = !isFetchingVisionModels,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_fetch_vision_models")
                            ) {
                                if (isFetchingVisionModels) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = SecondarySky
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("正在读取视觉模型列表...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("🔄 读取可用视觉模型列表", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SecondarySky)
                                }
                            }

                            if (visionFetchFeedback != null) {
                                val (vMsg, vOk) = visionFetchFeedback!!
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = vMsg,
                                    fontSize = 11.sp,
                                    color = if (vOk) CorrectGreen else WrongRed
                                )
                            }

                            if (sortedVisionModels.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 130.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    sortedVisionModels.take(40).forEach { vm ->
                                        val isChosen = visionModel == vm
                                        val isVis = AiVisionCapability.isLikelyVisionModel(vm, visionProtocol, visionPresetId)
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isChosen) SecondarySky.copy(alpha = 0.16f) else Color.White)
                                                .border(
                                                    1.dp,
                                                    if (isChosen) SecondarySky else Color(0xFFE5E5E5),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { visionModel = vm }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (isChosen) "✓ $vm" else vm,
                                                fontSize = 11.sp,
                                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isChosen) SecondarySky else Color.DarkGray,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (isVis) "📷 识图" else "📝 纯文本",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isVis) CorrectGreen else Color.Gray
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = visionModel,
                                onValueChange = { visionModel = it },
                                label = { Text("视觉模型 ID", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "💡 提示：未填写 API Key 时将自动使用内置离线智能题库变式引擎；若主模型仅支持纯文本，录错题时仍可使用「AI 纯文本解题」。",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveConfig(
                                AiConfig(
                                    presetId = presetId,
                                    protocol = protocol,
                                    baseUrl = baseUrl,
                                    apiKey = "",
                                    model = model,
                                    cachedModels = availableModels,
                                    visionMode = visionMode,
                                    visionPresetId = visionPresetId,
                                    visionProtocol = visionProtocol,
                                    visionBaseUrl = visionBaseUrl,
                                    visionApiKey = "",
                                    visionModel = visionModel,
                                    visionCachedModels = visionAvailableModels
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("清空Key(离线)", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                AiConfig(
                                    presetId = presetId,
                                    protocol = protocol,
                                    baseUrl = baseUrl,
                                    apiKey = apiKey,
                                    model = model,
                                    cachedModels = availableModels,
                                    visionMode = visionMode,
                                    visionPresetId = visionPresetId,
                                    visionProtocol = visionProtocol,
                                    visionBaseUrl = visionBaseUrl,
                                    visionApiKey = visionApiKey,
                                    visionModel = visionModel,
                                    visionCachedModels = visionAvailableModels
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(44.dp)
                            .testTag("btn_save_ai_config")
                    ) {
                        Text("保存配置 ✨", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
}

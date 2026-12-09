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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AiProviderPreset
import com.example.model.AiVisionMode
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky

data class ProviderApiGuide(
    val preset: AiProviderPreset,
    val badge: String,
    val costTip: String,
    val visionNote: String,
    val consoleUrl: String,
    val steps: List<String>
)

data class BeginnerComboPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryPreset: AiProviderPreset,
    val visionMode: AiVisionMode,
    val visionPreset: AiProviderPreset? = null
)

object ProviderApiGuideRegistry {
    val beginnerCombos: List<BeginnerComboPreset> = listOf(
        BeginnerComboPreset(
            id = "zhipu_free",
            title = "🎁 零成本上手：智谱 GLM 全能（免费文本 + 免费拍照识图）",
            subtitle = "注册即可免费使用 glm-4-flash（解题）+ glm-4v-flash（拍照识题），同一个 Key 搞定全功能",
            primaryPreset = AiProviderPreset.ZHIPU,
            visionMode = AiVisionMode.SAME_PROVIDER_MODEL,
            visionPreset = AiProviderPreset.ZHIPU
        ),
        BeginnerComboPreset(
            id = "siliconflow_all",
            title = "⚡ 一站式省心：硅基流动（1个 Key 搞定文本 + 识图）",
            subtitle = "注册即送体验额度，内置 Qwen2.5 讲题与 Qwen2.5-VL 拍照识题，也可切换 DeepSeek 等模型",
            primaryPreset = AiProviderPreset.SILICONFLOW,
            visionMode = AiVisionMode.SAME_PROVIDER_MODEL,
            visionPreset = AiProviderPreset.SILICONFLOW
        ),
        BeginnerComboPreset(
            id = "deepseek_zhipu",
            title = "🧠 性价比王牌：DeepSeek 讲题 + 智谱免费识图",
            subtitle = "日常出题/变式/纯文本解题用超省的 DeepSeek；拍照识题自动走免费智谱 glm-4v-flash",
            primaryPreset = AiProviderPreset.DEEPSEEK,
            visionMode = AiVisionMode.DEDICATED_PROVIDER,
            visionPreset = AiProviderPreset.ZHIPU
        )
    )

    val providerGuides: List<ProviderApiGuide> = listOf(
        ProviderApiGuide(
            preset = AiProviderPreset.ZHIPU,
            badge = "🆓 强烈推荐 · 新手有免费模型",
            costTip = "glm-4-flash（文本）与 glm-4v-flash（识图）官方提供免费调用额度，零成本就能体验全部功能。",
            visionNote = "✅ 支持拍照识图（推荐模型：glm-4v-flash）",
            consoleUrl = "https://open.bigmodel.cn/usercenter/apikeys",
            steps = listOf(
                "手机或电脑浏览器打开智谱开放平台：open.bigmodel.cn（支持手机号/微信登录）。",
                "按页面指引完成个人实名认证，随后进入右上角「API Key」管理页面。",
                "点击「添加新的 API Key」，输入任意备注名（如“智趣冒险岛”）并复制生成的密钥，回到 App 粘贴即可。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.SILICONFLOW,
            badge = "⚡ 一站聚合 · 微信/支付宝充值友好",
            costTip = "新用户通常赠送体验代金券，按量计费低至几元，一个平台同时提供 Qwen、DeepSeek 与 VL 视觉模型。",
            visionNote = "✅ 支持拍照识图（推荐模型：Qwen/Qwen2.5-VL-72B-Instruct）",
            consoleUrl = "https://cloud.siliconflow.cn/account/ak",
            steps = listOf(
                "浏览器访问硅基流动控制台：cloud.siliconflow.cn 并用手机号注册登录。",
                "在左侧菜单打开「API 密钥」，点击「新建 API 密钥」。",
                "复制密钥（sk- 开头）填入 App；点击「读取可用模型列表」即可直接勾选纯文本或带 VL 的视觉模型。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.QWEN,
            badge = "☁️ 阿里云百炼 · 支付宝直接登录",
            costTip = "淘宝/支付宝账号直接登录，新开通通常带有各模型免费体验额度，稳定不折腾网络。",
            visionNote = "✅ 支持拍照识图（推荐模型：qwen-vl-plus / qwen-vl-max）",
            consoleUrl = "https://bailian.console.aliyun.com/?apiKey=1#/api-key",
            steps = listOf(
                "浏览器打开阿里云百炼控制台：bailian.console.aliyun.com，使用支付宝扫码登录。",
                "若首次使用，按提示免费开通「百炼模型推理服务」。",
                "进入「API-KEY 管理」点击「创建我的 API-KEY」，复制密钥填入 App 即可（主模型用 qwen-plus，视觉选 qwen-vl-plus）。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.DEEPSEEK,
            badge = "🧠 中文讲题强 · 充5元能用很久",
            costTip = "纯按量计费无月租！小额充值 5~10 元即可使用数百万字，非常适合每日定制题目与错题变式。",
            visionNote = "⚠️ 官方仅支持纯文本（deepseek-chat / deepseek-reasoner），拍照识图请配合下方「独立视觉接口」",
            consoleUrl = "https://platform.deepseek.com/api_keys",
            steps = listOf(
                "浏览器打开 DeepSeek 开放平台：platform.deepseek.com 并登录账号。",
                "在「充值」页微信/支付宝小额充值（如 5~10 元即可用很长时间）。",
                "进入左侧「API keys」点击「创建 API key」，注意生成的密钥只显示一次，请立即复制并贴回 App。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.DOUBAO,
            badge = "🌋 字节跳动火山方舟",
            costTip = "抖音/手机号登录即可使用，新手一般配有免费测试 Tokens，国内直连速度快。",
            visionNote = "✅ 支持拍照识图（需在控制台开通并选 doubao-1-5-vision-pro 等视觉推理接入点）",
            consoleUrl = "https://console.volcengine.com/ark/region:ark+cn-beijing/apiKey",
            steps = listOf(
                "访问火山引擎方舟控制台（console.volcengine.com/ark）并登录。",
                "在「API Key 管理」中点击「创建 API Key」并复制。",
                "首次使用豆包前，需在控制台「开通管理」里启用对应模型或读取自己的推理接入点 ID。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.MOONSHOT,
            badge = "🌙 月之暗面 Kimi 开放平台",
            costTip = "中文语境理解细腻，小额预充值即可，新账号一般赠送体验额度。",
            visionNote = "✅ 支持拍照识图（推荐模型：moonshot-v1-8k-vision-preview）",
            consoleUrl = "https://platform.moonshot.cn/console/api-keys",
            steps = listOf(
                "打开 Kimi 开放平台：platform.moonshot.cn，微信扫码登录。",
                "进入「账户中心 -> API Key 管理」，点击「新建」生成 Key。",
                "复制密钥（仅展示一次）粘贴到 App；如需拍照识题请将模型设为 moonshot-v1-8k-vision-preview。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.GEMINI,
            badge = "🌐 Google Gemini 官方",
            costTip = "Google AI Studio 提供较高免费额度（适合有海外网络环境的家庭）。",
            visionNote = "✅ 全系列原生多模态（gemini-2.5-flash 文本+识图一体）",
            consoleUrl = "https://aistudio.google.com/app/apikey",
            steps = listOf(
                "开启可用国际网络后，访问 aistudio.google.com 并登录 Google 账号。",
                "点击左上角「Get API key」 -> 「Create API key」。",
                "复制生成的 AIza... 密钥填入 App，接口标准协议选择「Gemini 原生」即可。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.OPENAI,
            badge = "🌍 OpenAI 官方接口",
            costTip = "需外币卡或合规充值，GPT-4o mini 性价比极高。",
            visionNote = "✅ 支持拍照识图（推荐模型：gpt-4o-mini / gpt-4o）",
            consoleUrl = "https://platform.openai.com/api-keys",
            steps = listOf(
                "访问 platform.openai.com/api-keys 并登录 OpenAI 账号。",
                "确认账户 Billing 已充值最低额度后，点击「Create new secret key」。",
                "复制密钥填入 App；若使用国内中转站，只需把 Base URL 改为中转地址（末尾带 /v1）。"
            )
        ),
        ProviderApiGuide(
            preset = AiProviderPreset.ANTHROPIC,
            badge = "✨ Anthropic Claude 官方",
            costTip = "逻辑讲解极细，需海外账号充值，国内一般更推荐智谱/通义/DeepSeek。",
            visionNote = "✅ Claude 3.5/4 全系支持拍照识图",
            consoleUrl = "https://console.anthropic.com/settings/keys",
            steps = listOf(
                "访问 console.anthropic.com 并完成邮箱登录与 Billing 额度充值。",
                "在 Settings -> API Keys 点击「Create Key」。",
                "复制密钥并确保协议选择「Claude 原生」后粘贴使用。"
            )
        )
    )

    fun findGuide(presetId: String?): ProviderApiGuide =
        providerGuides.find { it.preset.id == presetId } ?: providerGuides.first()
}

@Composable
fun ApiKeyGuideDialog(
    initialPresetId: String,
    onApplyBeginnerCombo: (BeginnerComboPreset) -> Unit,
    onSelectProviderFromGuide: (AiProviderPreset) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ApiKeyGuidePanel(
            initialPresetId = initialPresetId,
            onApplyBeginnerCombo = onApplyBeginnerCombo,
            onSelectProviderFromGuide = onSelectProviderFromGuide,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ApiKeyGuidePanel(
    initialPresetId: String,
    onApplyBeginnerCombo: (BeginnerComboPreset) -> Unit,
    onSelectProviderFromGuide: (AiProviderPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPresetId by remember(initialPresetId) {
        mutableStateOf(
            ProviderApiGuideRegistry.providerGuides.find { it.preset.id == initialPresetId }?.preset?.id
                ?: AiProviderPreset.ZHIPU.id
        )
    }
    var copyFeedback by remember { mutableStateOf<String?>(null) }
    val activeGuide = remember(selectedPresetId) { ProviderApiGuideRegistry.findGuide(selectedPresetId) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 18.dp)
            .testTag("api_key_guide_dialog")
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
                        text = "📖 小白保姆级 API Key 获取教程",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    Text(
                        text = "3 分钟自助开通，省下每年数百元会员费",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // What is API Key card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8EE)),
                border = BorderStroke(1.dp, Color(0xFFFFD8A8)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "💡 30 秒搞懂什么是 API Key",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB35300)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "API Key 就像你在 AI 官网领到的一把“专属钥匙”。App 不卖会员也不经手你的任何收费，你用自己的钥匙直接连大模型官网：密钥经手机硬件加密保存，智谱有免费额度，DeepSeek 充 5~10 元能学一整学期！",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFF6B421A)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Section 1: One-click beginner combos
            Text(
                text = "一、新手一键预设方案（点一下自动配好）",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProviderApiGuideRegistry.beginnerCombos.forEach { combo ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFF)),
                        border = BorderStroke(1.dp, SecondarySky.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onApplyBeginnerCombo(combo) }
                            .testTag("guide_combo_${combo.id}")
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Text(
                                text = combo.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = combo.subtitle,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = Color.DarkGray
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "👆 点击直接应用此组合模板 →",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimarySun
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 2: Provider step-by-step lookup
            Text(
                text = "二、各厂商官方获取步骤明细",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProviderApiGuideRegistry.providerGuides.forEach { g ->
                    val chosen = selectedPresetId == g.preset.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (chosen) PrimarySun else Color(0xFFF3F3F3))
                            .clickable {
                                selectedPresetId = g.preset.id
                                copyFeedback = null
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("guide_provider_${g.preset.id}")
                    ) {
                        Text(
                            text = g.preset.displayName,
                            fontSize = 11.sp,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                            color = if (chosen) Color.White else Color.DarkGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFC)),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeGuide.preset.displayName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE9F8EF))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = activeGuide.badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = CorrectGreen
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "💰 费用参考：${activeGuide.costTip}",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFF4B5563)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "📷 识图支持：${activeGuide.visionNote}",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = if (activeGuide.visionNote.startsWith("✅")) Color(0xFF1E6E3E) else Color(0xFF9E5600),
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "操作步骤：",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F2937)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    activeGuide.steps.forEachIndexed { idx, stepText ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${idx + 1}. ",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimarySun
                            )
                            Text(
                                text = stepText,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFF374151)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "官网地址：${activeGuide.consoleUrl}",
                        fontSize = 10.sp,
                        color = SecondarySky
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activeGuide.consoleUrl))
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }.isSuccess
                                if (!opened) {
                                    copyFeedback = "未能拉起系统浏览器，请点右侧「复制网址」到浏览器打开"
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🌐 去官网获取", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("api_console_url", activeGuide.consoleUrl))
                                copyFeedback = "✅ 已复制 ${activeGuide.preset.displayName} 控制台网址到剪贴板！"
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📋 复制网址", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!copyFeedback.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = copyFeedback!!,
                            fontSize = 11.sp,
                            color = CorrectGreen
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { onSelectProviderFromGuide(activeGuide.preset) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                    ) {
                        Text(
                            text = "✅ 选用 ${activeGuide.preset.displayName} 并填入参数",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

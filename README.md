# 智趣冒险岛（Brain Adventure Island）

一款面向中国**幼儿园启蒙 ~ 小学 6 年级**家庭的**开源免费、零广告、轻量原生 Android 自主学习与 AI 错题辅导 App**（基于 Kotlin + Jetpack Compose + Room 构建，Release 包体积约 1.8 MB）。

> **开源协议**：MIT License · 所有学习数据纯本地存储，API Key 与云同步凭据经 Android Keystore AES-GCM 硬件级加密，不收集用户隐私。  
> **🔄 持续迭代中**：项目功能正在不断优化与升级中，欢迎在 GitHub Issues 提出你的想法或需求！

---

## ✨ 核心亮点

- **全科闯关与自动扩充题库（幼儿园启蒙 ~ 小学 6 年级）**
  - 新增**幼儿园启蒙等级**（75 道简单趣味启蒙题 + 儿歌/数数/颜色/ABC 专属关卡）。
  - **三层自动扩充引擎**：① 内置全学科离线参数合成器（数学 21 类模板 + 语文反义词/量词/叫声/成语 + 英语分级词库），每关自动补齐至少 5 题；② 家长中心支持「AI 扩充+6 / 离线扩充+15」且默认开启后台 AI 自动扩充并持久化进 Room；③ 支持粘贴 JSON 批量导入自定义题库。
  - 语文（拼音字词、古诗填空、听写）、数学（口算闪电战、手写草稿本、18 类动态参数出题模板）、英语（单词拼写、TTS 语音播报与跟读评分）。
  - 答对赚金币与宝石，7 日签到、3 种电子萌宠养成与装扮、14 枚四阶荣誉勋章、通关礼花粒子。
  - 内置 5 首多声道合奏轻音乐，支持随心切换。
- **BYOK（自带密钥）多模型 & 拍照裁剪识题**
  - **支持双模型分离**：主对话/出题与拍照识图可分别配置（例如 **DeepSeek 讲题 + 智谱 `glm-4v-flash` 免费识图**），避免纯文本模型无法传图报错。
  - **拍照/相册自由裁剪 + 旋转**：送入大模型识题前先框选单道错题，剔除周边干扰题目并节省 Token。
  - **纯文本 AI 解题**：只配置了 DeepSeek 等纯文本模型时，手输题干也可一键生成正确答案与分步解析。
- **懂家长的安全与护眼设计**
  - **动态算术门禁**：家长中心每次动态生成计算题，防止孩子误点改配置。
  - **多孩独立档案**：支持二胎/多孩切换，年级、错题本、萌宠与勋章进度完全隔离。
  - **每日时长锁与 WebDAV 备份**：支持防沉迷锁屏提醒，以及坚果云等 WebDAV 加密备份迁移。
  - **手机 / 平板完整双端模式**：平板大屏自动切换为**左侧 `NavigationRail` 侧边导航栏**；答题/每日挑战开启草稿纸时进入**左题右稿分屏演算**；关卡地图、荣誉勋章与错题本双列排布，统计与萌宠页居中适配宽屏阅读。

---

## 📥 下载与安装

1. 前往本仓库右侧 **[Releases](https://github.com/yuangr/brain-adventure-island/releases/latest)** 页面。
2. 下载最新的 `brain-adventure-island-v*-release.apk`（需 Android 7.0 / API 24 及以上）。
3. 进入「家长中心 → AI 接口设置」填入 API Key；不填 Key 也可完整离线使用内置题库、动态数学出题、本地错题本与萌宠系统。

---

## 📖 普通用户如何获取 AI 厂商 API Key？

> **什么是 API Key？** 就像你自己在 AI 官网申请的一把“专属钥匙”。本 App 不收任何会员费或差价，你直接用自己的 Key 请求大模型官网——部分厂商提供**免费模型额度**，按量付费通常充值 **5~10 元**即可使用一整个学期。

App 内已内置保姆级《API Key 获取教程》卡片与一键新手组合；常见厂商申请入口与推荐如下：

| 厂商 | 适合场景 / 费用参考 | 拍照识图支持 | 官方控制台地址 |
| :--- | :--- | :--- | :--- |
| **智谱 GLM** | 🆓 **强烈推荐**：`glm-4-flash` / `glm-4v-flash` 有免费额度，零成本上手 | ✅ 支持（`glm-4v-flash`） | https://open.bigmodel.cn/usercenter/apikeys |
| **硅基流动** | ⚡ **一站聚合**：1 个 Key 兼顾 Qwen / DeepSeek / VL 视觉模型 | ✅ 支持（`Qwen/Qwen2.5-VL-72B-Instruct`） | https://cloud.siliconflow.cn/account/ak |
| **通义千问（百炼）** | ☁️ 支付宝直接登录，国内直连稳定 | ✅ 支持（`qwen-vl-plus`） | https://bailian.console.aliyun.com/?apiKey=1#/api-key |
| **DeepSeek** | 🧠 中文推理讲解极强，5~10 元用很久 | ⚠️ 官方仅纯文本，建议搭配智谱做独立识图 | https://platform.deepseek.com/api_keys |
| **豆包（火山方舟）** | 🌋 抖音/手机号登录即可，国内直连快 | ✅ 支持（需控制台开通视觉接入点） | https://console.volcengine.com/ark/region:ark+cn-beijing/apiKey |
| **Kimi（月之暗面）** | 🌙 微信扫码登录，中文语义理解好 | ✅ 支持（`moonshot-v1-8k-vision-preview`） | https://platform.moonshot.cn/console/api-keys |
| **Google Gemini** | 🌐 适合有海外网络环境，免费额度大方 | ✅ 全系多模态（`gemini-2.5-flash`） | https://aistudio.google.com/app/apikey |
| **OpenAI / 中转站** | 🌍 `gpt-4o-mini` 综合均衡，支持自定义 `/v1` 中转 | ✅ 支持（`gpt-4o-mini`） | https://platform.openai.com/api-keys |
| **Anthropic Claude** | ✨ 细致分步推理 | ✅ 支持（`claude-3-5-sonnet-latest`） | https://console.anthropic.com/settings/keys |

### 💡 新手最推荐的两种配置方法
1. **最省心全免费**：直接选择 **智谱 GLM** + 同厂商视觉（主模型 `glm-4-flash` + 视觉 `glm-4v-flash`），只需填 **1 个 Key** 即可覆盖每日出题、AI 变式与拍照裁剪识题。
2. **DeepSeek 爱好者组合**：主模型选 **DeepSeek**（`deepseek-chat`），在下方「5. 拍照识图设置」切换 **「独立视觉接口」** 填入 **智谱 `glm-4v-flash`**（或通义 `qwen-vl-plus`）。

---

## 🛠️ 本地构建与开源协议

- 使用 GitHub Actions 自动运行 Robolectric 单元测试、Compose UI 测试与 R8 Release 签名构建（JDK 21 + Gradle 9.3.1）。
- 本项目基于 [MIT License](LICENSE) 开源。

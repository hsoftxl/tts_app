# OmniVoice Android App 🎙️

功能丰富的 Android 原生文本转语音应用，使用 Jetpack Compose 和 Material 3 构建。完美结合了**方案一（体验增强）**和**方案三（生产力工具）**！

## ✨ 主要功能

| 功能 | 描述 |
|------|------|
| 🏠 **首页** | 文本输入、语音合成、状态显示、快速语音控制 |
| 📜 **历史记录** | 保存合成历史，一键重新播放 |
| 📋 **模板系统** | 预设常用模板（问候、会议、感谢、道别、生日祝福） |
| 📚 **有声书模式** | 创建、管理、播放有声书，支持多章节 |
| 📝 **SSML 编辑器** | SSML 编辑界面（占位符，当前用系统 TTS） |
| ⏰ **定时任务** | 占位符 UI，等待开发 |
| ⚙️ **设置** | 全面的语音配置（语速 0.25x~4x，音调 0.25x~4x） |

## 🎯 特色亮点

- 🎨 **Material 3 设计**：Google 最新设计规范，支持动态配色
- 📱 **Jetpack Compose**：现代化声明式 UI
- 🗃️ **本地存储**：历史记录持久化保存
- 🎵 **系统 TTS**：使用 Android 原生 TextToSpeech 引擎，稳定可靠
- 📦 **完整架构**：MVVM + StateFlow + Navigation Compose

## 🚀 快速开始（推荐）

### 使用 Android Studio

1. 打开 **Android Studio**（建议 Hedgehog 或更高版本）
2. 选择 **Open an Existing Project**
3. 选择 `android_native` 文件夹
4. 等待 Gradle 同步（首次会自动下载依赖）
5. 连接 Android 设备或启动模拟器
6. 点击运行按钮 ▶️

详细说明请查看 [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md)

## 🏗️ 项目结构

```
omnivoice_app/
├── android_native/               # Android 原生应用
│   ├── app/
│   │   └── src/main/
│   │       ├── java/com/omnivoice/app/
│   │       │   ├── MainActivity.kt
│   │       │   ├── data/                         # 数据模型
│   │       │   │   └── AppModels.kt              # 核心数据类
│   │       │   ├── service/                      # TTS 服务
│   │       │   ├── ui/
│   │       │   │   ├── screens/
│   │       │   │   │   ├── HomeScreen.kt
│   │       │   │   │   ├── HistoryScreen.kt
│   │       │   │   │   ├── TemplatesScreen.kt
│   │       │   │   │   ├── AudiobookScreen.kt
│   │       │   │   │   ├── SettingsScreen.kt
│   │       │   │   │   ├── SSMLEditorScreen.kt
│   │       │   │   │   └── ScheduledScreen.kt
│   │       │   │   └── theme/
│   │       │   └── viewmodel/
│   │       │       └── AppViewModel.kt           # 核心业务逻辑
│   │       └── res/
│   └── gradle/
├── models/                           # OmniVoice 模型（暂未使用）
│   └── pytorch/
├── BUILD_INSTRUCTIONS.md
├── MODEL_GUIDE.md
└── README.md
```

## 📦 关于 OmniVoice 模型

当前应用使用 **Android 系统 TTS 引擎**，**没有**集成 `models/` 目录下的 OmniVoice PyTorch 模型。

原因：
- OmniVoice 官方仅提供 PyTorch 格式模型
- Android 需要 ONNX 格式才能本地运行
- 模型转换和优化需要额外工作

如果想要集成真正的 OmniVoice 模型，请查看 [MODEL_GUIDE.md](MODEL_GUIDE.md)

## 🛠️ 技术栈

- **语言**：Kotlin
- **UI 框架**：Jetpack Compose (Material 3)
- **架构**：MVVM
- **状态管理**：StateFlow
- **导航**：Navigation Compose
- **最低 SDK**：24 (Android 7.0)
- **目标 SDK**：35 (Android 15)

## 💡 下一步可选方向

如果希望进一步增强这个应用，可以考虑：

1. **集成真实的 OmniVoice**：模型转 ONNX + ONNX Runtime
2. **音频导出**：保存合成的音频为 MP3/WAV 文件
3. **分享功能**：直接分享音频到其他应用
4. **定时播放**：完整实现定时任务功能
5. **主题系统**：深色/浅色主题切换 + 配色方案

## 📝 说明

虽然没有使用真实的 OmniVoice 模型，但当前版本已经是一个**功能完整、设计精美、体验流畅**的 TTS 应用！

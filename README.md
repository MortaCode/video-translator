


# 项目描述 (GitHub README)

---

```markdown
# 🎬 视频实时翻译系统 - Real-Time Video Subtitle Translator

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green.svg)](https://spring.io/projects/spring-boot)
[![Vosk](https://img.shields.io/badge/Vosk-Offline%20ASR-purple.svg)](https://alphacephei.com/vosk/)

一个**实时视频字幕翻译系统**，从视频流中捕获音频，通过离线语音识别（ASR）转写为文字，并自动翻译成中文，实时叠加显示在视频画面上。

> 🎯 **核心特点**：无需云端ASR，完全离线识别，保护隐私；支持在线视频和本地视频；自动扫描QQ浏览器缓存目录。

---

## 📸 功能演示

| 功能 | 说明 |
|------|------|
| 🎤 实时语音识别 | 基于 Vosk 离线模型，无需联网 |
| 🌏 自动翻译 | 集成百度翻译 API，自动翻译为中文 |
| 🎥 双模式视频 | 支持在线 URL 播放 + 本地视频扫描播放 |
| 📡 HTTP Range 流式传输 | 支持 seek 拖拽，无需重新加载整个视频 |
| 🎧 音频劫持技术 | 利用 Web Audio API 实时捕获视频音频 |
| 💬 双语字幕叠加 | 原文（白色）+ 译文（黄色），实时更新 |

---

## 🏗️ 系统架构

```
┌─────────────────────────────────────────────────────────────────┐
│                         浏览器 (Frontend)                        │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────────┐  │
│  │ video元素   │→│ Web Audio   │→│ WebSocket (PCM 16kHz)    │  │
│  │ 播放视频    │  │ 音频劫持    │  │ 二进制帧发送              │  │
│  └─────────────┘  └─────────────┘  └───────────┬─────────────┘  │
│                                                  │                │
│  ┌──────────────────────────────────────────────┼─────────────┐  │
│  │ 字幕叠加层 (Subtitle Overlay)                ←│ JSON消息    │  │
│  └────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
│
▼
┌─────────────────────────────────────────────────────────────────┐
│                    Spring Boot Backend                           │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐  │
│  │ WebSocket       │→│ Vosk ASR        │→│ 百度翻译 API    │  │
│  │ Handler         │  │ (离线识别)      │  │ (可选)          │  │
│  └─────────────────┘  └─────────────────┘  └─────────────────┘  │
│                                                         │         │
│  ┌─────────────────────────────────────────────────────┼───────┐ │
│  │ Video Controller (HTTP Range 流)                    │       │ │
│  │ ↓                                                    │       │ │
│  │ VideoScannerService (QQ浏览器/本地目录扫描)          │       │ │
│  └─────────────────────────────────────────────────────┘       │ │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🚀 快速开始

### 前置要求

- JDK 17 或更高版本
- Maven 3.6+
- （可选）百度翻译 API 凭证（不配置则显示 `[译]原文`）

### 1. 克隆项目

```bash
git clone https://github.com/MortaCode/video-translator.git
cd video-translator
```

### 2. 下载 Vosk 模型

Vosk 是离线语音识别引擎，需要下载模型文件：

```bash
# 推荐使用小型中文模型（约 40MB）
wget https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip
unzip vosk-model-small-cn-0.22.zip -d vosk-model

# 或使用英文模型
# wget https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip
# unzip vosk-model-small-en-us-0.15.zip -d vosk-model
```

> 📦 更多模型下载：[Vosk Models](https://alphacephei.com/vosk/models)

### 3. 配置应用

编辑 `src/main/resources/application.yml` 或使用环境变量：

```yaml
# 环境变量方式
export BAIDU_APP_ID=你的百度翻译AppId
export BAIDU_SECRET_KEY=你的百度翻译密钥
export VOSK_MODEL_PATH=/path/to/vosk-model
```

### 4. 运行项目

```bash
mvn spring-boot:run
```

访问 `http://localhost:8080`

---

## 📖 使用指南

### 在线视频翻译

1. 进入首页 `/`
2. 输入视频 URL（支持 mp4, webm, m3u8 等格式）
3. 点击「加载视频」
4. 点击「开始翻译」→ 实时字幕自动显示

### 本地视频翻译

1. 进入本地视频页 `/local`
2. 点击「刷新」自动扫描 QQ浏览器下载/缓存目录
3. 或点击「选择文件」手动上传本地视频
4. 点击视频条目即可播放并翻译

---

## ⚙️ 配置说明

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `vosk.model-path` | Vosk 模型目录路径 | `vosk-model` |
| `vosk.sample-rate` | 音频采样率（Hz） | `16000` |
| `baidu.translate.app-id` | 百度翻译 App ID | - |
| `baidu.translate.secret-key` | 百度翻译密钥 | - |
| `video.scan.dirs` | 自定义视频扫描目录（逗号分隔） | - |

---

## 🛠️ 技术栈

| 组件 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2 + WebSocket |
| 语音识别 | Vosk (离线 ASR) |
| 翻译引擎 | 百度翻译 API (可替换) |
| 前端音频 | Web Audio API (AudioContext) |
| 前端字幕 | 原生 JavaScript + CSS 动画 |
| 视频流 | HTTP Range (206 Partial Content) |
| 构建工具 | Maven |
| Java 版本 | 17+ |

---

## 📁 项目结构

```
src/main/java/com/translate/
├── TranslateApplication.java          # 启动类
├── asr/
│   └── VoskRecognizer.java            # Vosk 识别器封装
├── config/
│   ├── VoskConfig.java                # Vosk 配置 & Bean
│   ├── VoskModelCondition.java        # 条件装配（模型存在才启用）
│   └── WebSocketConfig.java           # WebSocket 路由
├── controller/
│   ├── PageController.java            # 页面路由
│   └── VideoController.java           # 视频列表 & HTTP Range 流
├── model/
│   ├── SubtitleMessage.java           # 字幕消息模型
│   └── VideoFileInfo.java             # 视频文件信息
├── service/
│   └── VideoScannerService.java       # 本地视频扫描
├── translate/
│   ├── BaiduTranslator.java           # 百度翻译客户端
│   └── TranslationCache.java          # 翻译缓存 (LRU)
└── websocket/
    └── AudioWebSocketHandler.java     # WebSocket 核心处理器

src/main/resources/
├── application.yml                    # 主配置文件
├── static/
│   ├── css/style.css                  # 样式
│   └── js/
│       ├── audio-capture.js           # 音频捕获 & WebSocket
│       └── subtitle-display.js        # 字幕渲染
└── templates/
    ├── index.html                     # 在线视频页
    └── local.html                     # 本地视频页
```

---

## 🔧 常见问题

### Q: 启动时提示 "Model directory not found"？
**A**: 未下载 Vosk 模型或路径配置错误。按上述步骤下载并解压到 `vosk-model` 目录。

### Q: 视频播放没有声音？
**A**: 正常现象。`createMediaElementSource` 会劫持音频输出，但系统会通过 `ScriptProcessorNode` 回传扬声器。如果确实无声，检查浏览器控制台是否有报错。

### Q: 翻译不工作，只显示 `[译]原文`？
**A**: 未配置百度翻译 API。如需完整翻译，请注册[百度翻译开放平台](https://fanyi-api.baidu.com/)并配置 `BAIDU_APP_ID` 和 `BAIDU_SECRET_KEY`。

### Q: 本地视频列表为空？
**A**: 视频扫描默认查找 QQ浏览器缓存目录和用户 Downloads/Videos 目录。如需自定义路径，设置环境变量 `VIDEO_SCAN_DIRS=/your/video/folder`。

### Q: 识别准确率不高？
**A**:
- 使用更大的 Vosk 模型（如 `vosk-model-cn-0.22`，约 1.8GB）
- 确保音频采样率匹配（16kHz）
- 视频中的背景噪音会影响识别效果

---

## 📜 许可证

MIT License

---

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

---

## 📧 联系方式

- 项目地址：[GitHub](https://github.com/MortaCode/video-translator)
- 问题反馈：[Issues](https://github.com/MortaCode/video-translator/issues)

---

## ⭐ Star History

如果这个项目对你有帮助，请给一个 Star ⭐ 支持一下！
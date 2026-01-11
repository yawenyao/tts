# Python TTS 服务

文本转语音服务，支持多种 TTS 引擎。

## 快速开始

### 1. 安装依赖

```bash
pip install -r requirements.txt
```

或使用国内镜像加速：

```bash
pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple
```

### 2. 基本使用

```bash
python tts_service.py --text "你好，世界" --output output.wav --engine edge-tts
```

## 支持的 TTS 引擎

### 1. edge-tts (推荐)

**特点**:
- ✅ 质量好，免费
- ✅ 支持多种中文语音
- ✅ 需要网络连接

**使用**:
```bash
python tts_service.py --text "你好" --output output.wav --engine edge-tts
```

**中文语音选项**:
- `zh-CN-XiaoxiaoNeural` - 女声（默认）
- `zh-CN-YunxiNeural` - 男声
- `zh-CN-YunyangNeural` - 男声
- `zh-CN-XiaoyiNeural` - 女声

### 2. Coqui TTS (最佳离线实践)

**特点**:
- ✅ 高质量中文语音合成
- ✅ 完全离线运行
- ⚠️ 需要 Python 3.9-3.11（Python 3.12 不支持）

**使用**:
```bash
python tts_service.py --text "你好" --output output.wav --engine coqui-tts
```

### 3. gTTS (Google TTS)

**特点**:
- ✅ 简单可靠
- ✅ 需要网络连接

**使用**:
```bash
python tts_service.py --text "你好" --output output.wav --engine gtts
```

### 4. pyttsx3 (系统 TTS)

**特点**:
- ✅ 使用系统自带 TTS
- ✅ 完全离线
- ⚠️ macOS 上可能需要额外配置

**使用**:
```bash
python tts_service.py --text "你好" --output output.wav --engine pyttsx3
```

### 5. Piper TTS (轻量快速)

**特点**:
- ✅ 轻量级，速度快
- ✅ 完全离线

**使用**:
```bash
python tts_service.py --text "你好" --output output.wav --engine piper-tts
```

## 命令行参数

- `--text`: 要转换的文本（必需）
- `--output`: 输出文件路径（必需）
- `--engine`: TTS 引擎，可选值：`edge-tts`（默认）、`coqui-tts`、`gtts`、`pyttsx3`、`piper-tts`
- `--voice`: 语音类型（根据引擎不同）
- `--model`: 模型名称或路径（Coqui TTS 使用）
- `--speaker`: 说话人 ID（Coqui TTS 使用）
- `--list-models`: 列出可用模型

## 示例

### 列出可用模型

```bash
python tts_service.py --list-models
```

### 使用不同语音

```bash
# edge-tts 使用男声
python tts_service.py --text "你好" --output output.wav --engine edge-tts --voice zh-CN-YunxiNeural

# Coqui TTS 使用指定模型
python tts_service.py --text "你好" --output output.wav --engine coqui-tts --model tts_models/zh-CN/baker/tacotron2-DDC-GST
```

## 环境要求

- Python 3.7+（推荐 Python 3.10+）
- 对于 Coqui TTS：Python 3.9-3.11

## 故障排查

### edge-tts 网络问题

确保网络连接正常，edge-tts 需要访问 Microsoft Edge TTS API。

### Coqui TTS Python 版本问题

如果使用 Python 3.12，Coqui TTS 无法安装。请使用 Python 3.11 或更低版本。

### pyttsx3 macOS 问题

macOS 上可能需要安装：
```bash
pip install pyobjc-core pyobjc-framework-Cocoa
```

## Docker 使用

参考项目根目录的 `docker-compose.yml` 和 `Dockerfile`。

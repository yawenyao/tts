# Python TTS 服务项目结构

## 核心文件

```
python-service/
├── tts_service.py          # 主服务脚本（核心功能）
├── requirements.txt        # Python 依赖列表
├── Dockerfile              # Docker 镜像构建文件
├── README.md               # 项目文档
├── .gitignore              # Git 忽略文件配置
└── venv/                   # Python 虚拟环境（不提交到 Git）
```

## 文件说明

### tts_service.py
- **功能**: TTS 服务主程序
- **支持引擎**: edge-tts, Coqui TTS, gTTS, pyttsx3, Piper TTS
- **使用方式**: 命令行调用，返回 JSON 格式结果

### requirements.txt
- **内容**: Python 包依赖列表
- **必需**: edge-tts, gTTS, pyttsx3
- **可选**: Coqui TTS（需要 Python 3.9-3.11）

### Dockerfile
- **用途**: 构建 Docker 镜像
- **基础镜像**: python:3.10-slim

### README.md
- **内容**: 使用说明和文档

## 辅助脚本（可选）

- `setup_current_env.sh` - 优化当前 Python 环境
- `setup_python311.sh` - 安装 Python 3.11 并创建完整环境

## 已移除的文件

以下文件已清理，不再包含在项目中：
- ❌ 测试文件（test_*.py）
- ❌ 测试音频文件（*.wav）
- ❌ 临时文档文件（多个 .md 文件已合并到 README.md）
- ❌ Python 缓存（__pycache__）

## 使用方式

### 命令行

```bash
python tts_service.py --text "文本" --output output.wav --engine edge-tts
```

### Docker

```bash
docker build -t tts-python-service .
docker run tts-python-service
```

### 集成到后端

通过 Spring Boot 后端调用，参考项目根目录的 `backend` 配置。

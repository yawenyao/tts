# Python TTS 服务运行模式说明

## 两种运行模式

### 模式 1: 命令行脚本（一次性执行）

**文件**: `tts_service.py`

**特点**:
- 接收命令行参数
- 执行任务后退出
- 适合被其他程序调用

**使用场景**:
- 被 Spring Boot 后端调用
- 命令行直接使用
- 脚本自动化

**运行方式**:
```bash
python tts_service.py --text "你好" --output output.wav --engine edge-tts
```

**PyCharm 运行配置**: `tts_service`

### 模式 2: HTTP 服务（持续运行）

**文件**: `tts_server.py`

**特点**:
- 启动后持续运行
- 提供 HTTP API 接口
- 可以独立部署

**使用场景**:
- 独立服务部署
- 微服务架构
- 需要 HTTP 接口的场景

**运行方式**:
```bash
python tts_server.py --host 0.0.0.0 --port 5000
```

**PyCharm 运行配置**: `tts_server`

## API 接口

### 1. 健康检查

**GET** `http://localhost:5000/health`

**响应**:
```json
{
  "status": "success",
  "message": "TTS Service is running",
  "service": "TTS Python Service"
}
```

### 2. 列出可用模型

**GET** `http://localhost:5000/api/models`

**响应**:
```json
{
  "status": "success",
  "models": {
    "edge-tts": [...],
    "gtts": [...]
  }
}
```

### 3. 生成语音

**POST** `http://localhost:5000/api/generate`

**请求体**:
```json
{
  "text": "要转换的文本",
  "voice": "default",
  "engine": "edge-tts",
  "output_filename": "output.wav"
}
```

**响应**: 音频文件（WAV 格式）

## 在 PyCharm 中运行

### 运行命令行脚本（一次性）

1. 选择运行配置: `tts_service`
2. 点击运行
3. 执行完成后退出

### 运行 HTTP 服务（持续运行）

1. 选择运行配置: `tts_server`
2. 点击运行
3. 服务将持续运行，直到手动停止
4. 在控制台可以看到服务启动信息

## 停止 HTTP 服务

- 在 PyCharm 中点击停止按钮
- 或按 `Ctrl+C`

## 推荐使用方式

### 开发测试
- 使用 `tts_server.py`（HTTP 服务）
- 可以持续运行，方便测试
- 提供 HTTP 接口，便于调试

### 生产环境
- 使用 `tts_service.py`（命令行脚本）
- 被 Spring Boot 后端调用
- 更轻量，资源占用小

## 注意事项

1. **HTTP 服务** (`tts_server.py`) 需要持续运行，不会自动退出
2. **命令行脚本** (`tts_service.py`) 执行完任务后会自动退出
3. 两个脚本共享相同的 TTS 功能代码
4. HTTP 服务默认监听 `0.0.0.0:5000`

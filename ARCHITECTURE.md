# TTS 项目架构说明

## 📋 项目整体架构

```
┌─────────────┐
│   Vue3 前端  │  (用户界面)
│  (Port 3000) │
└──────┬──────┘
       │ HTTP POST /api/tts/generate
       │ { text: "你好", voice: "default" }
       ▼
┌─────────────────┐
│  Spring Boot    │  (Java 后端)
│   (Port 8080)   │
└──────┬──────────┘
       │ 调用 Python 脚本
       │ ProcessBuilder.execute()
       ▼
┌─────────────────┐
│  Python TTS     │  (Python 服务)
│  tts_service.py │
└──────┬──────────┘
       │ 调用 TTS 引擎
       │ (edge-tts, gTTS 等)
       ▼
┌─────────────────┐
│   生成音频文件   │
│   (output/*.wav) │
└─────────────────┘
```

## 🔄 完整调用流程

### 1. 用户在前端输入文本

**前端代码** (`frontend/src/App.vue`):
```javascript
// 用户点击"生成语音"按钮
const generateSpeech = async () => {
  const response = await axios.post('/api/tts/generate', {
    text: form.value.text,      // 例如: "你好，世界"
    voice: form.value.voice      // 例如: "default"
  }, {
    responseType: 'blob'         // 接收二进制音频文件
  })
  
  // 将音频文件转换为 URL，供浏览器播放
  audioUrl.value = URL.createObjectURL(response.data)
}
```

### 2. 前端发送 HTTP 请求到后端

**请求详情**:
- **URL**: `http://localhost:3000/api/tts/generate` (前端代理到后端)
- **方法**: POST
- **请求体**: 
  ```json
  {
    "text": "你好，世界",
    "voice": "default"
  }
  ```

**前端代理配置** (`frontend/vite.config.js`):
```javascript
proxy: {
  '/api': {
    target: 'http://localhost:8080',  // 转发到后端
    changeOrigin: true
  }
}
```

### 3. 后端接收请求

**后端控制器** (`backend/src/main/java/com/tts/controller/TtsController.java`):
```java
@PostMapping("/generate")
public ResponseEntity<?> generateSpeech(@Valid @RequestBody TtsRequest request) {
    // request.getText() = "你好，世界"
    // request.getVoice() = "default"
    
    // 调用服务层
    File audioFile = ttsService.generateSpeech(
        request.getText(), 
        request.getVoice()
    );
    
    // 返回音频文件
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(new FileSystemResource(audioFile));
}
```

### 4. 后端调用 Python 脚本

**服务层** (`backend/src/main/java/com/tts/service/TtsService.java`):

#### 4.1 准备 Python 命令

```java
// 从配置文件读取 Python 路径
String pythonExecutable = "../python-service/.venv/bin/python3"
String pythonScript = "../python-service/tts_service.py"

// 构建命令
ProcessBuilder processBuilder = new ProcessBuilder(
    pythonExecutable,           // Python 解释器路径
    pythonScript,               // Python 脚本路径
    "--text", "你好，世界",      // 文本参数
    "--voice", "default",        // 语音参数
    "--output", "/path/to/output.wav",  // 输出文件路径
    "--engine", "edge-tts"       // TTS 引擎
);
```

#### 4.2 执行 Python 进程

```java
// 启动 Python 进程
Process process = processBuilder.start();

// 读取 Python 输出
BufferedReader reader = new BufferedReader(
    new InputStreamReader(process.getInputStream(), "UTF-8")
);

// 等待进程完成（带超时控制）
boolean finished = process.waitFor(300, TimeUnit.SECONDS);

// 检查退出码
if (process.exitValue() != 0) {
    throw new TtsException("Python 执行失败");
}
```

### 5. Python 脚本处理请求

**Python 脚本** (`python-service/tts_service.py`):

#### 5.1 解析命令行参数

```python
# 从 Java 传入的参数
args.text = "你好，世界"
args.voice = "default"
args.output = "/path/to/output.wav"
args.engine = "edge-tts"
```

#### 5.2 调用 TTS 引擎

```python
if args.engine == 'edge-tts':
    # 调用 edge-tts 生成语音
    generate_with_edge_tts(
        text=args.text,
        output_path=args.output,
        voice='zh-CN-XiaoxiaoNeural'
    )
```

#### 5.3 生成音频文件

```python
# edge-tts 会生成 WAV 文件
# 文件保存在: /path/to/output.wav

# 返回成功结果（JSON 格式）
result = {
    "status": "success",
    "output": "/path/to/output.wav",
    "engine": "edge-tts",
    "file_size": 12345
}
print(json.dumps(result))  # 输出到标准输出
```

### 6. 后端读取 Python 输出

```java
// Java 读取 Python 的标准输出
String line;
StringBuilder output = new StringBuilder();
while ((line = reader.readLine()) != null) {
    output.append(line).append("\n");
}

// 解析 JSON 响应
// {"status": "success", "output": "...", ...}
```

### 7. 验证并返回文件

```java
// 检查文件是否存在
File outputFile = new File("/path/to/output.wav");
if (!outputFile.exists() || outputFile.length() == 0) {
    throw new TtsException("文件生成失败");
}

// 返回文件给前端
return ResponseEntity.ok()
    .contentType(MediaType.APPLICATION_OCTET_STREAM)
    .body(new FileSystemResource(outputFile));
```

### 8. 前端接收并播放音频

```javascript
// 接收二进制数据
const audioBlob = response.data

// 创建 URL
const audioUrl = URL.createObjectURL(audioBlob)

// 在 <audio> 标签中播放
<audio :src="audioUrl" controls></audio>
```

## 📁 关键配置文件

### 后端配置 (`backend/src/main/resources/application.yml`)

```yaml
tts:
  engine: edge-tts                    # 默认 TTS 引擎
  timeout-seconds: 300                # Python 脚本超时时间
  max-text-length: 5000               # 最大文本长度
  python:
    script-path: ../python-service/tts_service.py      # Python 脚本路径
    executable: ../python-service/.venv/bin/python3     # Python 解释器路径
  output:
    directory: ./output               # 音频文件输出目录
    retention-days: 7                 # 文件保留天数
```

**配置说明**:
- `python.executable`: 指向 Python 虚拟环境中的解释器
- `python.script-path`: Python TTS 脚本的路径
- `output.directory`: Java 后端创建音频文件的目录

### Python 脚本路径解析

**路径解析逻辑** (`backend/src/main/java/com/tts/util/PathUtils.java`):

```java
// 相对路径转换为绝对路径
String resolvePath(String relativePath) {
    Path path = Paths.get(relativePath);
    if (path.isAbsolute()) {
        return relativePath;  // 已经是绝对路径
    }
    // 相对于当前工作目录解析
    Path currentDir = Paths.get(System.getProperty("user.dir"));
    return currentDir.resolve(path).normalize().toAbsolutePath().toString();
}
```

**示例**:
- 配置: `../python-service/.venv/bin/python3`
- 当前目录: `/Users/yawen/CursorProjects/tts/backend`
- 解析后: `/Users/yawen/CursorProjects/tts/python-service/.venv/bin/python3`

## 🔧 两种运行环境

### 1. 本地开发环境

```
Java 后端 (IntelliJ IDEA)
  ↓ 直接调用
Python 脚本 (PyCharm)
  ↓ 使用本地 Python 解释器
生成音频文件
```

**特点**:
- Java 直接执行 Python 命令
- 使用本地文件系统
- 适合开发和调试

### 2. Docker 环境

```
Java 后端容器
  ↓ docker exec
Python 服务容器
  ↓ 容器内执行
生成音频文件（共享卷）
```

**Docker Compose 配置** (`docker-compose.yml`):
```yaml
services:
  backend:
    environment:
      - DOCKER_PYTHON_SERVICE=python-service  # Python 容器名称
  
  python-service:
    volumes:
      - ./output:/app/output  # 共享输出目录
```

**Java 检测 Docker 环境**:
```java
String dockerPythonService = System.getenv("DOCKER_PYTHON_SERVICE");
if (dockerPythonService != null) {
    // Docker 环境：使用 docker exec
    ProcessBuilder pb = new ProcessBuilder(
        "docker", "exec", "-i", dockerPythonService,
        "python3", "tts_service.py", ...
    );
} else {
    // 本地环境：直接调用
    ProcessBuilder pb = new ProcessBuilder(
        pythonExecutable, pythonScript, ...
    );
}
```

## 📊 数据流转图

```
前端 (Vue3)
  │
  │ POST /api/tts/generate
  │ { text: "你好", voice: "default" }
  ▼
后端 (Spring Boot)
  │
  │ 1. 验证输入
  │ 2. 创建输出文件路径
  │ 3. 构建 Python 命令
  │
  │ ProcessBuilder.execute()
  │ python3 tts_service.py --text "你好" --output ... --engine edge-tts
  ▼
Python 脚本 (tts_service.py)
  │
  │ 1. 解析命令行参数
  │ 2. 验证输入
  │ 3. 调用 TTS 引擎
  │
  │ edge_tts.Communicate().save()
  ▼
TTS 引擎 (edge-tts)
  │
  │ 1. 连接 Microsoft Edge TTS API
  │ 2. 生成音频数据
  │ 3. 保存为 WAV 文件
  ▼
文件系统
  │
  │ output/xxx.wav
  │
  │ Python 输出 JSON: {"status": "success", ...}
  │
  ▼
后端读取文件
  │
  │ FileSystemResource(audioFile)
  │
  ▼
前端接收
  │
  │ response.data (Blob)
  │ URL.createObjectURL()
  │
  ▼
浏览器播放
  │
  │ <audio src="blob:http://..." controls></audio>
```

## 🎯 关键点总结

### 1. **进程间通信**
- Java 通过 `ProcessBuilder` 启动 Python 进程
- Python 通过**标准输出 (stdout)** 返回结果（JSON 格式）
- Java 读取标准输出并解析 JSON

### 2. **文件共享**
- Java 指定输出文件路径
- Python 在该路径生成音频文件
- Java 读取文件并返回给前端

### 3. **错误处理**
- Python 脚本出错时，退出码不为 0
- Python 通过**标准错误 (stderr)** 输出错误信息（JSON 格式）
- Java 解析错误信息并抛出异常

### 4. **超时控制**
- Java 设置超时时间（默认 300 秒）
- 超时后强制终止 Python 进程

### 5. **路径解析**
- 配置使用相对路径
- Java 在运行时解析为绝对路径
- 支持本地和 Docker 两种环境

## 🚀 运行示例

### 完整调用链

```bash
# 1. 启动后端 (IntelliJ IDEA)
# 运行 TtsApplication.java
# 后端启动在 http://localhost:8080

# 2. 启动前端 (WebStorm)
cd frontend
npm run dev
# 前端启动在 http://localhost:3000

# 3. 用户在前端输入文本并点击"生成语音"

# 4. 后端日志
2026-01-10 12:00:00 - [uuid] 收到 TTS 请求: textLength=5, voice=default
2026-01-10 12:00:01 - 执行 Python 命令: python3 tts_service.py --text "你好" ...
2026-01-10 12:00:03 - [uuid] TTS 生成成功: file=xxx.wav, size=12345 bytes

# 5. Python 日志（如果可见）
2026-01-10 12:00:01 - 开始生成语音，引擎: edge-tts, 文本长度: 5
2026-01-10 12:00:03 - edge-tts 生成成功: /path/to/output.wav

# 6. 前端显示音频播放器
```

## ❓ 常见问题

### Q1: 为什么 Java 不直接调用 TTS 库？

**A**: 
- Java 的 TTS 库选择有限，质量不如 Python 生态
- Python 有丰富的 TTS 库（edge-tts, Coqui TTS 等）
- 通过进程调用，保持服务解耦

### Q2: 为什么不使用 HTTP API 调用 Python？

**A**: 
- 当前架构使用进程调用，更轻量
- 避免额外的网络开销
- 适合单机部署场景
- 如果需要，可以使用 `tts_server.py` (HTTP 服务版本)

### Q3: 文件如何共享？

**A**: 
- **本地环境**: Java 和 Python 使用同一文件系统
- **Docker 环境**: 通过 Docker Volume 共享目录

### Q4: 如何调试？

**A**: 
- 查看 Java 后端日志
- 查看 Python 脚本的标准输出/错误
- 检查生成的音频文件
- 使用 PyCharm 单独运行 Python 脚本测试

## 📚 相关文件

- **前端**: `frontend/src/App.vue` - 用户界面
- **后端控制器**: `backend/src/main/java/com/tts/controller/TtsController.java`
- **后端服务**: `backend/src/main/java/com/tts/service/TtsService.java`
- **Python 脚本**: `python-service/tts_service.py`
- **配置文件**: `backend/src/main/resources/application.yml`

# 🔗 Java 和 Python 服务衔接调用详解

## 📋 目录

1. [整体架构](#整体架构)
2. [调用流程详解](#调用流程详解)
3. [进程间通信机制](#进程间通信机制)
4. [代码逐行解析](#代码逐行解析)
5. [数据流转图](#数据流转图)
6. [错误处理机制](#错误处理机制)
7. [实际运行示例](#实际运行示例)

---

## 🏗️ 整体架构

```
┌─────────────────────────────────────────────────────────────┐
│                     用户请求流程                              │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  Vue3 前端                                                    │
│  POST /api/tts/generate                                     │
│  { text: "你好", voice: "default" }                          │
└─────────────────────────────────────────────────────────────┘
                            │
                            │ HTTP Request
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  Spring Boot 后端 (Java)                                      │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ TtsController.generateSpeech()                       │  │
│  │   ↓                                                   │  │
│  │ TtsService.generateSpeech()                          │  │
│  │   ↓                                                   │  │
│  │ ProcessBuilder.buildProcessBuilder()                  │  │
│  │   ↓                                                   │  │
│  │ ProcessBuilder.start() ← 启动 Python 进程              │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                            │
                            │ Process Execution
                            │ stdin/stdout/stderr
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  Python 脚本 (tts_service.py)                                │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ 1. 解析命令行参数 (argparse)                           │  │
│  │ 2. 调用 TTS 引擎 (edge-tts)                            │  │
│  │ 3. 生成音频文件 (output/*.wav)                         │  │
│  │ 4. 输出 JSON 结果 (stdout)                             │  │
│  │ 5. 退出 (sys.exit(0))                                  │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                            │
                            │ File System
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  文件系统 (共享目录)                                          │
│  backend/output/xxx.wav                                     │
└─────────────────────────────────────────────────────────────┘
                            │
                            │ File Read
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  Spring Boot 后端 (Java)                                      │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ 1. 读取 Python stdout (JSON)                           │  │
│  │ 2. 检查退出码 (exit code)                              │  │
│  │ 3. 验证文件存在                                        │  │
│  │ 4. 返回 FileSystemResource                             │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                            │
                            │ HTTP Response (Binary)
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  Vue3 前端                                                    │
│  接收音频文件 (Blob)                                          │
│  播放音频                                                     │
└─────────────────────────────────────────────────────────────┘
```

---

## 🔄 调用流程详解

### 阶段 1：Java 准备调用 Python

#### 1.1 接收请求

**代码位置**: `TtsController.java`

```java
@PostMapping("/generate")
public ResponseEntity<?> generateSpeech(@RequestBody TtsRequest request) {
    // request.getText() = "你好，世界"
    // request.getVoice() = "default"
    
    File audioFile = ttsService.generateSpeech(
        request.getText(),    // "你好，世界"
        request.getVoice()    // "default"
    );
    
    return ResponseEntity.ok().body(new FileSystemResource(audioFile));
}
```

#### 1.2 生成输出文件路径

**代码位置**: `TtsService.java`

```java
public File generateSpeech(String text, String voice) {
    // 1. 确保输出目录存在
    Path outputPath = Paths.get(ttsProperties.getOutput().getDirectory());
    // outputPath = "./output"
    
    if (!Files.exists(outputPath)) {
        Files.createDirectories(outputPath);
    }
    
    // 2. 生成唯一的文件名
    String fileName = UUID.randomUUID().toString() + ".wav";
    // fileName = "a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav"
    
    File outputFile = new File(ttsProperties.getOutput().getDirectory(), fileName);
    // outputFile = new File("./output", "a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav")
    // 完整路径: /Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav
}
```

#### 1.3 解析 Python 路径

**代码位置**: `TtsService.java` (init 方法)

```java
@PostConstruct
public void init() {
    String baseDir = System.getProperty("user.dir");
    // baseDir = "/Users/yawen/CursorProjects/tts/backend"
    
    resolvedPythonScriptPath = PathUtils.resolvePath(
        ttsProperties.getPython().getScriptPath(),  // "../python-service/tts_service.py"
        baseDir
    );
    // resolvedPythonScriptPath = "/Users/yawen/CursorProjects/tts/python-service/tts_service.py"
    
    resolvedPythonExecutable = PathUtils.resolvePath(
        ttsProperties.getPython().getExecutable(),  // "../python-service/.venv/bin/python3"
        baseDir
    );
    // resolvedPythonExecutable = "/Users/yawen/CursorProjects/tts/python-service/.venv/bin/python3"
}
```

**路径解析逻辑** (`PathUtils.java`):

```java
public static String resolvePath(String relativePath, String baseDir) {
    Path path = Paths.get(relativePath);
    
    if (path.isAbsolute()) {
        return relativePath;  // 已经是绝对路径，直接返回
    }
    
    // 相对路径：相对于 baseDir 解析
    Path base = Paths.get(baseDir);
    Path resolved = base.resolve(path).normalize();
    // resolve: 拼接路径
    // normalize: 规范化路径（处理 .. 和 .）
    
    return resolved.toAbsolutePath().toString();
}
```

**示例**:
- 相对路径: `../python-service/tts_service.py`
- 基础目录: `/Users/yawen/CursorProjects/tts/backend`
- 解析结果: `/Users/yawen/CursorProjects/tts/python-service/tts_service.py`

---

### 阶段 2：Java 构建并启动 Python 进程

#### 2.1 构建命令

**代码位置**: `TtsService.java` - `buildProcessBuilder()`

```java
private ProcessBuilder buildProcessBuilder(String text, String voice, File outputFile) {
    // 检查是否是 Docker 环境
    String dockerPythonService = System.getenv("DOCKER_PYTHON_SERVICE");
    
    if (dockerPythonService != null && !dockerPythonService.isEmpty()) {
        // Docker 环境：通过 docker exec 调用
        String containerOutputPath = "/app/output/" + outputFile.getName();
        processBuilder = new ProcessBuilder(
            "docker", "exec", "-i", dockerPythonService,
            resolvedPythonExecutable,      // Python 解释器
            resolvedPythonScriptPath,      // Python 脚本
            "--text", text,                // 文本参数
            "--voice", voice,              // 语音参数
            "--output", containerOutputPath, // 输出路径
            "--engine", ttsProperties.getEngine()  // 引擎
        );
    } else {
        // 本地环境：直接调用 Python
        processBuilder = new ProcessBuilder(
            resolvedPythonExecutable,      // /path/to/python3
            resolvedPythonScriptPath,       // /path/to/tts_service.py
            "--text", text,                 // "你好，世界"
            "--voice", voice,               // "default"
            "--output", outputFile.getAbsolutePath(),  // /path/to/output/xxx.wav
            "--engine", ttsProperties.getEngine()     // "edge-tts"
        );
    }
    
    // 分离标准输出和错误输出
    processBuilder.redirectErrorStream(false);
    
    return processBuilder;
}
```

**实际构建的命令**（本地环境）:
```bash
/Users/yawen/CursorProjects/tts/python-service/.venv/bin/python3 \
  /Users/yawen/CursorProjects/tts/python-service/tts_service.py \
  --text "你好，世界" \
  --voice "default" \
  --output /Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav \
  --engine edge-tts
```

#### 2.2 启动进程

**代码位置**: `TtsService.java` - `executePythonScript()`

```java
ProcessBuilder processBuilder = buildProcessBuilder(text, voice, outputFile);

log.info("🚀 开始执行 Python 进程...");

// 启动进程（非阻塞）
Process process = processBuilder.start();
// 此时 Python 进程已经开始运行

log.info("✅ Python 进程已启动，进程 ID: {}", process.pid());
// 输出: Python 进程已启动，进程 ID: 12345
```

**关键点**:
- `processBuilder.start()` 是**非阻塞**的，立即返回
- Python 进程在**后台**运行
- Java 需要等待 Python 进程完成

---

### 阶段 3：Java 读取 Python 输出

#### 3.1 异步读取输出

**代码位置**: `TtsService.java` - `executePythonScript()`

```java
// 使用线程池异步读取输出（避免阻塞）
Future<ProcessResult> future = executorService.submit(() -> {
    StringBuilder output = new StringBuilder();      // 标准输出
    StringBuilder errorOutput = new StringBuilder(); // 错误输出
    
    // 读取标准输出（stdout）
    try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(process.getInputStream(), "UTF-8"))) {
        String line;
        while ((line = reader.readLine()) != null) {
            output.append(line).append("\n");
        }
    }
    
    // 读取错误输出（stderr）
    try (BufferedReader errorReader = new BufferedReader(
            new InputStreamReader(process.getErrorStream(), "UTF-8"))) {
        String line;
        while ((line = errorReader.readLine()) != null) {
            errorOutput.append(line).append("\n");
        }
    }
    
    // 等待进程完成
    int exitCode = process.waitFor();
    // exitCode = 0 表示成功，非 0 表示失败
    
    return new ProcessResult(exitCode, output.toString(), errorOutput.toString());
});
```

**进程间通信**:
```
Python 进程
    │
    ├─ stdout (标准输出) ──→ Java BufferedReader (reader)
    │   {"status":"success","output":"...","file_size":12345}
    │
    └─ stderr (错误输出) ──→ Java BufferedReader (errorReader)
        {"status":"error","message":"..."}
```

#### 3.2 等待进程完成（带超时）

```java
try {
    log.info("⏳ 等待 Python 进程完成（超时时间: {} 秒）...", timeoutSeconds);
    
    // 等待最多 300 秒
    ProcessResult result = future.get(timeoutSeconds, TimeUnit.SECONDS);
    
    log.info("📊 Python 进程执行完成，退出码: {}", result.getExitCode());
    
    if (result.getExitCode() != 0) {
        // 非零退出码表示失败
        log.error("❌ Python 执行失败，退出码: {}", result.getExitCode());
        log.error("错误输出: {}", result.getErrorOutput());
        throw new TtsException("PYTHON_EXECUTION_ERROR", ...);
    }
    
    // 记录 Python 的输出
    if (result.getOutput() != null && !result.getOutput().trim().isEmpty()) {
        log.info("📄 Python 输出: {}", result.getOutput().trim());
        // 输出: {"status":"success","output":"...","engine":"edge-tts","file_size":12345}
    }
    
    return result;
    
} catch (TimeoutException e) {
    // 超时：强制终止进程
    process.destroyForcibly();
    future.cancel(true);
    throw new TtsException("TIMEOUT_ERROR", "Python 执行超时");
}
```

---

### 阶段 4：Python 脚本执行

#### 4.1 解析命令行参数

**代码位置**: `tts_service.py` - `main()`

```python
def main():
    parser = argparse.ArgumentParser(description='TTS 服务')
    
    parser.add_argument('--text', help='要转换的文本')
    parser.add_argument('--voice', default='default', help='语音类型')
    parser.add_argument('--output', help='输出文件路径')
    parser.add_argument('--engine', default='edge-tts', help='TTS 引擎')
    
    args = parser.parse_args()
    # args.text = "你好，世界"
    # args.voice = "default"
    # args.output = "/Users/yawen/CursorProjects/tts/backend/output/xxx.wav"
    # args.engine = "edge-tts"
```

#### 4.2 调用 TTS 引擎

**代码位置**: `tts_service.py` - `generate_with_edge_tts()`

```python
def generate_with_edge_tts(text: str, output_path: str, voice: str):
    import edge_tts
    
    logger.info(f"使用 edge-tts 生成语音，语音: {voice}")
    
    # 调用 Microsoft Edge TTS API
    communicate = edge_tts.Communicate(
        text=text,           # "你好，世界"
        voice=voice          # "zh-CN-XiaoxiaoNeural"
    )
    
    # 保存为 WAV 文件
    communicate.save(output_path)
    # 文件保存到: /Users/yawen/CursorProjects/tts/backend/output/xxx.wav
    
    logger.info(f"edge-tts 生成成功: {output_path}")
```

#### 4.3 输出结果（JSON）

**代码位置**: `tts_service.py` - `main()`

```python
# 验证输出文件
if not os.path.exists(args.output) or os.path.getsize(args.output) == 0:
    raise TtsError("OUTPUT_FILE_ERROR", "生成的音频文件不存在或为空")

# 获取文件大小
file_size = os.path.getsize(args.output)

# 构建成功响应（JSON 格式）
result = {
    "status": "success",
    "output": args.output,
    "engine": args.engine,
    "file_size": file_size
}

# 输出到标准输出（stdout）
# Java 会读取这个输出
print(json.dumps(result, ensure_ascii=False))
# 输出: {"status":"success","output":"/path/to/output.wav","engine":"edge-tts","file_size":12345}

# 退出（0 表示成功）
sys.exit(0)
```

**关键点**:
- `print()` 输出到 **stdout**，Java 会读取
- `sys.exit(0)` 表示成功，Java 检查退出码

---

### 阶段 5：Java 验证并返回文件

#### 5.1 验证文件存在

**代码位置**: `TtsService.java` - `generateSpeech()`

```java
// 执行 Python 脚本
ProcessResult result = executePythonScript(text, voice, outputFile);

// 验证输出文件
if (!outputFile.exists() || outputFile.length() == 0) {
    throw new TtsException("OUTPUT_FILE_ERROR", "生成的音频文件不存在或为空");
}

long duration = System.currentTimeMillis() - startTime;
log.info("TTS 生成成功: {}, 大小: {} bytes, 耗时: {} ms", 
        outputFile.getAbsolutePath(), outputFile.length(), duration);
```

#### 5.2 返回文件

**代码位置**: `TtsController.java`

```java
File audioFile = ttsService.generateSpeech(request.getText(), request.getVoice());

// 将文件包装为 HTTP 资源
Resource resource = new FileSystemResource(audioFile);

return ResponseEntity.ok()
    .header(HttpHeaders.CONTENT_DISPOSITION, 
            "attachment; filename=\"" + audioFile.getName() + "\"")
    .contentType(MediaType.APPLICATION_OCTET_STREAM)  // 二进制文件
    .contentLength(audioFile.length())
    .body(resource);
```

---

## 🔌 进程间通信机制

### 1. 标准输入/输出 (stdin/stdout/stderr)

```
┌─────────────┐                    ┌─────────────┐
│  Java 进程   │                    │ Python 进程 │
│             │                    │             │
│  stdin      │ ──────────────────→ │  (未使用)   │
│             │                    │             │
│  stdout     │ ←────────────────── │  stdout    │
│  (读取)      │                    │  (JSON输出) │
│             │                    │             │
│  stderr     │ ←────────────────── │  stderr    │
│  (读取)      │                    │  (错误输出) │
└─────────────┘                    └─────────────┘
```

### 2. 文件系统共享

```
┌─────────────┐                    ┌─────────────┐
│  Java 进程   │                    │ Python 进程 │
│             │                    │             │
│  指定路径    │ ──────────────────→ │  接收路径   │
│  output/    │                    │             │
│  xxx.wav    │                    │  生成文件   │
│             │                    │  output/    │
│  读取文件    │ ←────────────────── │  xxx.wav   │
└─────────────┘                    └─────────────┘
```

### 3. 退出码 (Exit Code)

```
Python 进程退出
    │
    ├─ exit code = 0  → Java 检测到成功
    │
    └─ exit code ≠ 0  → Java 检测到失败
```

---

## 📊 数据流转图

### 完整数据流

```
1. 用户输入
   "你好，世界"
        │
        ▼
2. 前端发送 HTTP 请求
   POST /api/tts/generate
   { text: "你好，世界", voice: "default" }
        │
        ▼
3. Java Controller 接收
   TtsRequest { text: "你好，世界", voice: "default" }
        │
        ▼
4. Java Service 准备
   - 生成文件名: uuid.wav
   - 解析 Python 路径
   - 构建命令
        │
        ▼
5. Java 启动 Python 进程
   ProcessBuilder.start()
   ┌─────────────────────────────┐
   │ Python 进程开始运行           │
   │ 进程 ID: 12345               │
   └─────────────────────────────┘
        │
        ▼
6. Python 解析参数
   args.text = "你好，世界"
   args.output = "/path/to/output/uuid.wav"
        │
        ▼
7. Python 调用 TTS 引擎
   edge_tts.Communicate("你好，世界")
        │
        ▼
8. Python 生成音频文件
   保存到: /path/to/output/uuid.wav
        │
        ▼
9. Python 输出 JSON (stdout)
   {"status":"success","output":"...","file_size":12345}
        │
        ▼
10. Python 退出
    sys.exit(0)
        │
        ▼
11. Java 读取 stdout
    BufferedReader.readLine()
    → {"status":"success",...}
        │
        ▼
12. Java 检查退出码
    process.exitValue() = 0 ✅
        │
        ▼
13. Java 验证文件
    outputFile.exists() = true ✅
    outputFile.length() = 12345 ✅
        │
        ▼
14. Java 返回文件
    FileSystemResource(audioFile)
        │
        ▼
15. 前端接收
    Blob (二进制音频数据)
        │
        ▼
16. 浏览器播放
    <audio src="blob:..." controls></audio>
```

---

## ⚠️ 错误处理机制

### Python 错误处理

```python
try:
    # 生成语音
    generate_with_edge_tts(text, output_path, voice)
    
except TtsError as e:
    # 自定义错误
    error_result = {
        "status": "error",
        "error_code": e.error_code,
        "message": e.message
    }
    print(json.dumps(error_result, ensure_ascii=False), file=sys.stderr)
    sys.exit(1)  # 非零退出码
    
except Exception as e:
    # 未知错误
    error_result = {
        "status": "error",
        "error_code": "UNKNOWN_ERROR",
        "message": str(e)
    }
    print(json.dumps(error_result, ensure_ascii=False), file=sys.stderr)
    sys.exit(1)
```

### Java 错误处理

```java
try {
    ProcessResult result = executePythonScript(...);
    
    // 检查退出码
    if (result.getExitCode() != 0) {
        // 解析错误信息
        String errorMessage = parseErrorMessage(result.getErrorOutput());
        throw new TtsException("PYTHON_EXECUTION_ERROR", errorMessage);
    }
    
    // 验证文件
    if (!outputFile.exists()) {
        throw new TtsException("OUTPUT_FILE_ERROR", "文件不存在");
    }
    
} catch (TimeoutException e) {
    // 超时处理
    process.destroyForcibly();
    throw new TtsException("TIMEOUT_ERROR", "执行超时");
    
} catch (Exception e) {
    // 其他错误
    throw new TtsException("GENERATION_ERROR", e.getMessage());
}
```

---

## 🎬 实际运行示例

### 完整日志输出

**Java 后端日志**:
```
2026-01-11 12:00:00 - [a1b2c3d4] 收到 TTS 请求: textLength=5, voice=default
2026-01-11 12:00:00 - 💻 本地环境: 将直接调用 Python 脚本
2026-01-11 12:00:00 - 📝 Python 命令: /Users/yawen/CursorProjects/tts/python-service/.venv/bin/python3 /Users/yawen/CursorProjects/tts/python-service/tts_service.py --text "你好世界" --voice "default" --output /Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav --engine edge-tts
2026-01-11 12:00:00 - 📁 输出文件路径: /Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav
2026-01-11 12:00:00 - 🚀 开始执行 Python 进程...
2026-01-11 12:00:00 - ✅ Python 进程已启动，进程 ID: 12345
2026-01-11 12:00:00 - ⏳ 等待 Python 进程完成（超时时间: 300 秒）...
2026-01-11 12:00:03 - 📊 Python 进程执行完成，退出码: 0
2026-01-11 12:00:03 - 📄 Python 输出: {"status":"success","output":"/Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav","engine":"edge-tts","file_size":12096}
2026-01-11 12:00:03 - TTS 生成成功: a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav, 大小: 12096 bytes, 耗时: 3000 ms
2026-01-11 12:00:03 - [a1b2c3d4] TTS 生成成功: file=a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav, size=12096 bytes
```

**Python 脚本日志**（如果可见）:
```
2026-01-11 12:00:00 - __main__ - INFO - 开始生成语音，引擎: edge-tts, 文本长度: 5
2026-01-11 12:00:00 - __main__ - INFO - 使用 edge-tts 生成语音，语音: zh-CN-XiaoxiaoNeural
2026-01-11 12:00:03 - __main__ - INFO - edge-tts 生成成功: /Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav
```

---

## 🔑 关键要点总结

### 1. **进程启动**
- Java 使用 `ProcessBuilder.start()` 启动 Python 进程
- Python 进程在后台运行，Java 继续执行

### 2. **进程间通信**
- **stdout**: Python 输出 JSON 结果，Java 读取
- **stderr**: Python 输出错误信息，Java 读取
- **文件系统**: Python 生成文件，Java 读取文件

### 3. **同步机制**
- Java 使用 `process.waitFor()` 等待 Python 完成
- 使用 `Future.get(timeout)` 实现超时控制

### 4. **错误检测**
- **退出码**: `exitCode == 0` 表示成功
- **文件验证**: 检查文件是否存在和大小
- **输出解析**: 解析 JSON 获取详细信息

### 5. **路径解析**
- 配置使用相对路径
- Java 在运行时解析为绝对路径
- 支持本地和 Docker 两种环境

---

## 📚 相关代码文件

- **Java Controller**: `backend/src/main/java/com/tts/controller/TtsController.java`
- **Java Service**: `backend/src/main/java/com/tts/service/TtsService.java`
- **路径工具**: `backend/src/main/java/com/tts/util/PathUtils.java`
- **Python 脚本**: `python-service/tts_service.py`
- **配置文件**: `backend/src/main/resources/application.yml`

---

## 🎯 总结

Java 和 Python 的衔接调用通过以下机制实现：

1. **进程调用**: Java 使用 `ProcessBuilder` 启动 Python 进程
2. **参数传递**: 通过命令行参数传递数据
3. **结果返回**: Python 通过 stdout 返回 JSON，通过文件系统返回音频文件
4. **错误处理**: Python 通过 stderr 和退出码报告错误
5. **同步等待**: Java 等待 Python 进程完成并验证结果

整个过程是**同步阻塞**的：Java 等待 Python 完成后再继续执行。

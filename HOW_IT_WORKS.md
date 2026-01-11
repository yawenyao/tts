# 🎯 Java 和 Python 如何配合工作 - 简化版

## 📖 一句话总结

**Java 后端接收前端请求 → 调用 Python 脚本生成音频 → 返回音频文件给前端**

## 🔍 详细步骤（用例子说明）

### 场景：用户想将"你好，世界"转换为语音

---

### 步骤 1️⃣：前端发送请求

**用户操作**：在前端输入框输入"你好，世界"，点击"生成语音"按钮

**前端代码做了什么**：
```javascript
// 发送 HTTP POST 请求
axios.post('/api/tts/generate', {
  text: "你好，世界",
  voice: "default"
})
```

**实际发送的请求**：
```
POST http://localhost:8080/api/tts/generate
Content-Type: application/json

{
  "text": "你好，世界",
  "voice": "default"
}
```

---

### 步骤 2️⃣：Java 后端接收请求

**Java 控制器** (`TtsController.java`) 收到请求：

```java
@PostMapping("/generate")
public ResponseEntity<?> generateSpeech(@RequestBody TtsRequest request) {
    // request.getText() = "你好，世界"
    // request.getVoice() = "default"
    
    // 调用服务层处理
    File audioFile = ttsService.generateSpeech(
        request.getText(),    // "你好，世界"
        request.getVoice()     // "default"
    );
    
    // 返回音频文件
    return ResponseEntity.ok().body(audioFile);
}
```

---

### 步骤 3️⃣：Java 准备调用 Python

**Java 服务层** (`TtsService.java`) 准备执行 Python 脚本：

```java
// 1. 生成输出文件名
String fileName = UUID.randomUUID().toString() + ".wav";
// 例如: "a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav"

File outputFile = new File("./output", fileName);
// 完整路径: ./output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav

// 2. 构建 Python 命令
ProcessBuilder pb = new ProcessBuilder(
    "../python-service/.venv/bin/python3",  // Python 解释器
    "../python-service/tts_service.py",     // Python 脚本
    "--text", "你好，世界",                  // 文本参数
    "--voice", "default",                    // 语音参数
    "--output", outputFile.getAbsolutePath(), // 输出文件路径
    "--engine", "edge-tts"                    // TTS 引擎
);

// 3. 执行命令（相当于在终端运行）
Process process = pb.start();
```

**这相当于在终端执行**：
```bash
cd /Users/yawen/CursorProjects/tts/backend
../python-service/.venv/bin/python3 \
  ../python-service/tts_service.py \
  --text "你好，世界" \
  --voice "default" \
  --output ./output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav \
  --engine edge-tts
```

---

### 步骤 4️⃣：Python 脚本执行

**Python 脚本** (`tts_service.py`) 开始运行：

```python
# 1. 解析命令行参数
args.text = "你好，世界"
args.voice = "default"
args.output = "./output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav"
args.engine = "edge-tts"

# 2. 调用 TTS 引擎生成语音
if args.engine == 'edge-tts':
    import edge_tts
    
    # 调用 Microsoft Edge TTS API
    communicate = edge_tts.Communicate(
        text="你好，世界",
        voice="zh-CN-XiaoxiaoNeural"
    )
    
    # 保存为 WAV 文件
    communicate.save(args.output)
    # 文件保存到: ./output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav

# 3. 输出成功信息（JSON 格式）
result = {
    "status": "success",
    "output": "./output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav",
    "engine": "edge-tts",
    "file_size": 12345
}
print(json.dumps(result))  # 输出到标准输出（stdout）

# 4. 退出（退出码 0 表示成功）
sys.exit(0)
```

---

### 步骤 5️⃣：Java 读取 Python 输出

**Java 等待 Python 完成并读取输出**：

```java
// 1. 等待进程完成（最多等待 300 秒）
boolean finished = process.waitFor(300, TimeUnit.SECONDS);

// 2. 检查退出码
int exitCode = process.exitValue();
if (exitCode != 0) {
    // Python 执行失败
    throw new TtsException("Python 执行失败");
}

// 3. 读取 Python 的标准输出
BufferedReader reader = new BufferedReader(
    new InputStreamReader(process.getInputStream())
);
String line;
StringBuilder output = new StringBuilder();
while ((line = reader.readLine()) != null) {
    output.append(line);
}
// output.toString() = '{"status":"success","output":"...","engine":"edge-tts","file_size":12345}'

// 4. 验证文件是否存在
File outputFile = new File("./output/a1b2c3d4-e5f6-7890-abcd-ef1234567890.wav");
if (!outputFile.exists() || outputFile.length() == 0) {
    throw new TtsException("文件生成失败");
}
```

---

### 步骤 6️⃣：Java 返回文件给前端

```java
// 将文件包装为 HTTP 响应
Resource resource = new FileSystemResource(outputFile);

return ResponseEntity.ok()
    .contentType(MediaType.APPLICATION_OCTET_STREAM)  // 二进制文件类型
    .header("Content-Disposition", "attachment; filename=\"audio.wav\"")
    .body(resource);
```

---

### 步骤 7️⃣：前端接收并播放

**前端接收二进制音频数据**：

```javascript
// 接收响应
const response = await axios.post('/api/tts/generate', {...}, {
  responseType: 'blob'  // 接收二进制数据
});

// response.data 是一个 Blob 对象（音频文件）

// 创建 URL 供浏览器播放
const audioUrl = URL.createObjectURL(response.data);
// audioUrl = "blob:http://localhost:3000/abc-123-def-456"

// 在 <audio> 标签中播放
<audio :src="audioUrl" controls></audio>
```

---

## 🎬 完整流程图

```
用户输入 "你好，世界"
    │
    ▼
前端 (Vue3)
    │ POST /api/tts/generate
    │ { text: "你好，世界", voice: "default" }
    ▼
后端 (Spring Boot)
    │ TtsController.generateSpeech()
    │
    │ 1. 生成文件名: uuid.wav
    │ 2. 构建 Python 命令
    │ 3. ProcessBuilder.start()
    ▼
Python 脚本 (tts_service.py)
    │
    │ 1. 解析参数: --text "你好，世界"
    │ 2. 调用 edge-tts
    │ 3. 生成文件: output/uuid.wav
    │ 4. 输出 JSON: {"status": "success", ...}
    │ 5. sys.exit(0)
    ▼
后端读取结果
    │
    │ 1. 读取 stdout (JSON)
    │ 2. 检查退出码 (0 = 成功)
    │ 3. 验证文件存在
    │ 4. 返回 FileSystemResource
    ▼
前端接收
    │
    │ 1. 接收 Blob (音频数据)
    │ 2. URL.createObjectURL()
    │ 3. <audio src="blob:..." controls>
    ▼
浏览器播放音频 🔊
```

## 🔑 关键理解点

### 1. **Java 如何调用 Python？**

**答案**：使用 `ProcessBuilder` 执行命令行命令

```java
// Java 代码
ProcessBuilder pb = new ProcessBuilder("python3", "script.py", "--arg", "value");
Process process = pb.start();
process.waitFor();
```

**等价于终端命令**：
```bash
python3 script.py --arg value
```

### 2. **Python 如何返回结果？**

**答案**：通过标准输出 (stdout) 返回 JSON

```python
# Python 代码
result = {"status": "success", "file": "output.wav"}
print(json.dumps(result))  # 输出到 stdout
```

```java
// Java 代码
BufferedReader reader = new BufferedReader(
    new InputStreamReader(process.getInputStream())  // 读取 stdout
);
String output = reader.readLine();  // 读取 Python 的输出
```

### 3. **文件如何共享？**

**答案**：Java 指定路径，Python 在该路径生成文件

```java
// Java 指定文件路径
File outputFile = new File("./output/audio.wav");
// 告诉 Python: 在这个路径生成文件
```

```python
# Python 在该路径生成文件
edge_tts.Communicate(text).save("./output/audio.wav")
```

```java
// Java 读取文件
File audioFile = new File("./output/audio.wav");
return ResponseEntity.ok().body(new FileSystemResource(audioFile));
```

### 4. **错误如何处理？**

**Python 出错时**：
```python
# Python 输出错误到 stderr
error = {"status": "error", "message": "TTS 生成失败"}
print(json.dumps(error), file=sys.stderr)
sys.exit(1)  # 非零退出码表示失败
```

**Java 检测错误**：
```java
int exitCode = process.exitValue();
if (exitCode != 0) {
    // 读取 stderr 获取错误信息
    BufferedReader errorReader = new BufferedReader(
        new InputStreamReader(process.getErrorStream())
    );
    String error = errorReader.readLine();
    throw new TtsException("Python 执行失败: " + error);
}
```

## 📝 配置文件的作用

### `application.yml` 配置

```yaml
tts:
  python:
    executable: ../python-service/.venv/bin/python3  # Python 解释器路径
    script-path: ../python-service/tts_service.py    # Python 脚本路径
  output:
    directory: ./output  # 音频文件输出目录
```

**这些配置告诉 Java**：
- 在哪里找到 Python 解释器
- Python 脚本在哪里
- 生成的音频文件放在哪里

## 🧪 测试单个组件

### 测试 Python 脚本（不通过 Java）

```bash
cd python-service
source .venv/bin/activate
python tts_service.py \
  --text "你好，世界" \
  --output test.wav \
  --engine edge-tts
```

如果成功，会生成 `test.wav` 文件。

### 测试 Java 调用 Python

在 Java 代码中设置断点，查看：
1. `processBuilder.command()` - 查看构建的命令
2. `process.exitValue()` - 查看退出码
3. `outputFile.exists()` - 查看文件是否生成

## 💡 总结

1. **前端** → HTTP 请求 → **Java 后端**
2. **Java 后端** → 命令行调用 → **Python 脚本**
3. **Python 脚本** → 调用 TTS 引擎 → **生成音频文件**
4. **Python 脚本** → stdout 输出 JSON → **Java 后端读取**
5. **Java 后端** → 返回文件 → **前端接收**
6. **前端** → 播放音频 → **用户听到声音**

**核心**：Java 和 Python 通过**进程调用**和**文件系统**进行通信！

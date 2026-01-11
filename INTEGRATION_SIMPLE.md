# 🔗 Java 和 Python 衔接调用 - 简化版

## 🎯 一句话总结

**Java 通过 `ProcessBuilder` 启动 Python 进程 → Python 执行任务并输出结果 → Java 读取结果并返回**

---

## 📊 简化流程图

```
用户请求
    │
    ▼
┌─────────────────┐
│  Java 后端       │
│                 │
│  1. 准备参数     │
│  2. 构建命令     │
│  3. 启动进程     │
└────────┬────────┘
         │
         │ ProcessBuilder.start()
         │
         ▼
┌─────────────────┐
│  Python 进程     │
│                 │
│  1. 解析参数     │
│  2. 调用 TTS     │
│  3. 生成文件     │
│  4. 输出 JSON    │
│  5. 退出         │
└────────┬────────┘
         │
         │ stdout (JSON)
         │ 文件系统 (WAV)
         │
         ▼
┌─────────────────┐
│  Java 后端       │
│                 │
│  1. 读取输出     │
│  2. 检查退出码   │
│  3. 验证文件     │
│  4. 返回文件     │
└────────┬────────┘
         │
         │ HTTP Response
         │
         ▼
┌─────────────────┐
│  前端/用户        │
│  播放音频         │
└─────────────────┘
```

---

## 🔑 5 个关键步骤

### 步骤 1：Java 构建命令

```java
// Java 代码
ProcessBuilder pb = new ProcessBuilder(
    "/path/to/python3",           // Python 解释器
    "/path/to/tts_service.py",    // Python 脚本
    "--text", "你好世界",          // 参数1
    "--voice", "default",          // 参数2
    "--output", "/path/to/output.wav",  // 参数3
    "--engine", "edge-tts"        // 参数4
);
```

**等价于终端命令**：
```bash
python3 tts_service.py \
  --text "你好世界" \
  --voice "default" \
  --output /path/to/output.wav \
  --engine edge-tts
```

---

### 步骤 2：Java 启动 Python 进程

```java
// 启动进程（非阻塞）
Process process = pb.start();

// Python 进程现在在后台运行
// 进程 ID: 12345
```

**此时**：
- ✅ Python 进程已启动
- ✅ Java 继续执行（不阻塞）
- ⏳ 等待 Python 完成

---

### 步骤 3：Python 执行任务

```python
# Python 代码
args = parser.parse_args()
# args.text = "你好世界"
# args.output = "/path/to/output.wav"

# 调用 TTS 引擎
edge_tts.Communicate(text="你好世界").save("/path/to/output.wav")

# 输出结果（JSON 格式）
result = {
    "status": "success",
    "output": "/path/to/output.wav",
    "file_size": 12345
}
print(json.dumps(result))  # 输出到 stdout

# 退出
sys.exit(0)  # 0 表示成功
```

**此时**：
- ✅ 音频文件已生成
- ✅ JSON 已输出到 stdout
- ✅ Python 进程退出

---

### 步骤 4：Java 读取 Python 输出

```java
// 读取标准输出（stdout）
BufferedReader reader = new BufferedReader(
    new InputStreamReader(process.getInputStream())
);

String line;
StringBuilder output = new StringBuilder();
while ((line = reader.readLine()) != null) {
    output.append(line);
}
// output = '{"status":"success","output":"...","file_size":12345}'

// 等待进程完成
int exitCode = process.waitFor();
// exitCode = 0 表示成功
```

**此时**：
- ✅ 已读取 Python 的输出
- ✅ 已获取退出码
- ✅ 知道执行是否成功

---

### 步骤 5：Java 验证并返回

```java
// 检查退出码
if (exitCode != 0) {
    throw new Exception("Python 执行失败");
}

// 验证文件存在
File outputFile = new File("/path/to/output.wav");
if (!outputFile.exists()) {
    throw new Exception("文件不存在");
}

// 返回文件
return ResponseEntity.ok()
    .body(new FileSystemResource(outputFile));
```

**此时**：
- ✅ 文件已验证
- ✅ 文件已返回给前端
- ✅ 用户可以看到/听到音频

---

## 🔌 三种通信方式

### 1. 命令行参数（输入）

```
Java → Python
通过命令行参数传递数据
```

**示例**：
```java
"--text", "你好世界"     // Java 传递文本
"--output", "/path/to/file.wav"  // Java 指定输出路径
```

---

### 2. 标准输出（输出）

```
Python → Java
通过 stdout 返回 JSON 结果
```

**示例**：
```python
# Python 输出
print('{"status":"success","file_size":12345}')
```

```java
// Java 读取
BufferedReader reader = new BufferedReader(
    new InputStreamReader(process.getInputStream())
);
String output = reader.readLine();
// output = '{"status":"success","file_size":12345}'
```

---

### 3. 文件系统（共享）

```
Java 指定路径 → Python 生成文件 → Java 读取文件
```

**示例**：
```java
// Java 指定路径
File outputFile = new File("./output/audio.wav");
```

```python
# Python 在该路径生成文件
edge_tts.save("./output/audio.wav")
```

```java
// Java 读取文件
FileSystemResource resource = new FileSystemResource(outputFile);
```

---

## ⚡ 时序图

```
时间轴 →
         Java                    Python
          │                        │
          │ 1. buildProcessBuilder │
          │───────────────────────→│
          │                        │
          │ 2. process.start()     │
          │───────────────────────→│
          │                        │ 3. 解析参数
          │                        │ 4. 调用 TTS
          │                        │ 5. 生成文件
          │                        │ 6. 输出 JSON
          │                        │ 7. sys.exit(0)
          │                        │
          │ 8. 读取 stdout          │
          │←───────────────────────│
          │ 9. process.waitFor()   │
          │                        │
          │ 10. 验证文件            │
          │ 11. 返回文件            │
          │                        │
```

---

## 🎬 实际例子

### 完整调用过程

**1. 用户发送请求**：
```json
POST /api/tts/generate
{
  "text": "你好，世界",
  "voice": "default"
}
```

**2. Java 构建命令**：
```bash
python3 tts_service.py \
  --text "你好，世界" \
  --voice "default" \
  --output /Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4.wav \
  --engine edge-tts
```

**3. Python 执行**：
- 调用 `edge_tts.Communicate("你好，世界")`
- 生成文件：`/Users/yawen/CursorProjects/tts/backend/output/a1b2c3d4.wav`
- 输出 JSON：`{"status":"success","output":"...","file_size":12096}`

**4. Java 读取结果**：
- stdout: `{"status":"success",...}`
- exitCode: `0`
- 文件存在: ✅

**5. 返回给用户**：
- HTTP 200 OK
- Content-Type: application/octet-stream
- Body: WAV 文件（二进制数据）

---

## 💡 关键理解

### 1. **进程调用**
- Java 使用 `ProcessBuilder` 启动 Python
- 就像在终端运行命令一样

### 2. **异步执行**
- Python 进程在后台运行
- Java 等待 Python 完成（阻塞）

### 3. **通信方式**
- **输入**: 命令行参数
- **输出**: stdout (JSON)
- **文件**: 文件系统共享

### 4. **错误处理**
- **退出码**: 0 = 成功，非 0 = 失败
- **stderr**: Python 输出错误信息
- **文件验证**: Java 检查文件是否存在

### 5. **同步等待**
- Java 使用 `process.waitFor()` 等待
- 使用 `Future.get(timeout)` 实现超时

---

## 🔍 如何验证调用成功？

### 查看 Java 日志

```
🚀 开始执行 Python 进程...
✅ Python 进程已启动，进程 ID: 12345
⏳ 等待 Python 进程完成...
📊 Python 进程执行完成，退出码: 0
📄 Python 输出: {"status":"success",...}
TTS 生成成功: xxx.wav, 大小: 12345 bytes
```

### 检查文件

```bash
ls -lh backend/output/*.wav
# 应该看到生成的音频文件
```

### 检查进程

```bash
# 发送请求时，可以看到 Python 进程
ps aux | grep tts_service.py
# 执行完成后，进程会消失（正常）
```

---

## 📝 总结

**Java 和 Python 的衔接调用**：

1. **Java 启动 Python** - 使用 `ProcessBuilder.start()`
2. **Python 执行任务** - 调用 TTS 引擎，生成文件
3. **Python 输出结果** - 通过 stdout 返回 JSON
4. **Java 读取结果** - 读取 stdout，检查退出码
5. **Java 返回文件** - 验证文件后返回给用户

**整个过程是同步的**：Java 等待 Python 完成后再继续。

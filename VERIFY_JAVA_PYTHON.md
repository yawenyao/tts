# ✅ 如何验证 Java 调用 Python

## 🎯 核心理解

**Python 不需要一直运行！**

- `tts_service.py` 是**命令行脚本**，不是服务
- Java **每次请求时**会启动一个新的 Python 进程
- Python **执行完就退出**，不需要保持运行

**类比**：就像你在终端运行 `python script.py`，执行完就退出了。

---

## 🔍 验证方法（3 种）

### 方法 1：查看 Java 日志（最简单）⭐

#### 步骤：

1. **启动 Java 后端**（IntelliJ IDEA）
   - 运行 `TtsApplication.java`
   - 等待看到：`Started TtsApplication`

2. **发送测试请求**

   **方式 A：使用 curl**
   ```bash
   curl -X POST http://localhost:8080/api/tts/generate \
     -H "Content-Type: application/json" \
     -d '{"text":"你好，这是测试","voice":"default"}' \
     --output test.wav
   ```

   **方式 B：使用前端页面**
   - 启动前端：`cd frontend && npm run dev`
   - 打开：`http://localhost:3000`
   - 输入文本，点击"生成语音"

3. **查看 Java 后端日志**（IntelliJ IDEA 控制台）

   **你应该看到这些日志**：
   ```
   2026-01-11 00:00:00 - [uuid] 收到 TTS 请求: textLength=8, voice=default
   2026-01-11 00:00:00 - 💻 本地环境: 将直接调用 Python 脚本
   2026-01-11 00:00:00 - 📝 Python 命令: python3 tts_service.py --text "你好，这是测试" ...
   2026-01-11 00:00:00 - 📁 输出文件路径: /path/to/output/xxx.wav
   2026-01-11 00:00:00 - 🚀 开始执行 Python 进程...
   2026-01-11 00:00:00 - ✅ Python 进程已启动，进程 ID: 12345
   2026-01-11 00:00:00 - ⏳ 等待 Python 进程完成（超时时间: 300 秒）...
   2026-01-11 00:00:03 - 📊 Python 进程执行完成，退出码: 0
   2026-01-11 00:00:03 - 📄 Python 输出: {"status":"success","output":"...","engine":"edge-tts","file_size":12345}
   2026-01-11 00:00:03 - [uuid] TTS 生成成功: file=xxx.wav, size=12345 bytes
   ```

   ✅ **如果看到这些日志，说明 Java 成功调用了 Python！**

---

### 方法 2：使用测试脚本（自动化）

#### 运行集成测试脚本：

```bash
cd /Users/yawen/CursorProjects/tts
./test_integration.sh
```

**这个脚本会**：
- ✅ 检查 Python 脚本是否存在
- ✅ 检查 Python 解释器是否存在
- ✅ 测试 Python 脚本能否单独运行
- ✅ 验证路径配置是否正确

**如果所有检查通过，说明环境配置正确！**

---

### 方法 3：直接测试 Python（验证 Python 环境）

#### 步骤：

```bash
cd /Users/yawen/CursorProjects/tts/python-service

# 激活虚拟环境
source .venv/bin/activate

# 测试 Python 脚本
python tts_service.py \
  --text "你好，这是测试" \
  --output test.wav \
  --engine edge-tts
```

**如果成功**：
- 会输出 JSON：`{"status":"success",...}`
- 会生成文件：`test.wav`

✅ **如果这一步成功，Java 就能调用它！**

---

## 📊 验证清单

使用这个清单确认一切正常：

### Python 环境
- [ ] Python 脚本可以单独运行（方法 3）
- [ ] Python 虚拟环境存在：`python-service/.venv/bin/python3`
- [ ] edge-tts 已安装：`pip list | grep edge-tts`

### Java 配置
- [ ] `application.yml` 中的路径正确
- [ ] Java 后端可以启动
- [ ] 输出目录存在：`backend/output`

### 集成测试
- [ ] 发送请求后，Java 日志显示"开始执行 Python 进程"
- [ ] Java 日志显示"Python 进程执行完成，退出码: 0"
- [ ] 生成了音频文件：`backend/output/*.wav`
- [ ] 前端可以播放音频

---

## 🔧 如何确认 Java 调用了 Python？

### 关键日志标识

在 Java 后端日志中查找这些关键词：

1. **🚀 开始执行 Python 进程** - Java 开始调用 Python
2. **✅ Python 进程已启动，进程 ID: xxx** - Python 进程已启动
3. **📊 Python 进程执行完成，退出码: 0** - Python 执行成功
4. **📄 Python 输出: {...}** - Python 返回的结果

### 如果看不到这些日志？

**可能的原因**：

1. **路径配置错误**
   - 检查 `application.yml` 中的路径
   - 运行 `./test_integration.sh` 验证路径

2. **Python 脚本不存在**
   - 确认文件存在：`ls python-service/tts_service.py`

3. **Python 解释器不存在**
   - 确认文件存在：`ls python-service/.venv/bin/python3`
   - 如果没有，创建虚拟环境：`cd python-service && python3 -m venv .venv`

4. **权限问题**
   - 检查文件权限：`chmod +x python-service/.venv/bin/python3`

---

## 🎬 完整测试流程

### 步骤 1：测试 Python（必须成功）

```bash
cd python-service
source .venv/bin/activate
python tts_service.py --text "测试" --output /tmp/test.wav --engine edge-tts
```

**预期结果**：
- ✅ 输出 JSON 成功信息
- ✅ 生成 `/tmp/test.wav` 文件

### 步骤 2：启动 Java 后端

在 IntelliJ IDEA 中：
1. 打开 `TtsApplication.java`
2. 点击运行按钮
3. 等待看到：`Started TtsApplication`

### 步骤 3：发送请求

```bash
curl -X POST http://localhost:8080/api/tts/generate \
  -H "Content-Type: application/json" \
  -d '{"text":"测试","voice":"default"}' \
  --output /tmp/java_test.wav
```

### 步骤 4：检查结果

**检查 Java 日志**（IntelliJ IDEA 控制台）：
- ✅ 看到 "🚀 开始执行 Python 进程"
- ✅ 看到 "📊 Python 进程执行完成，退出码: 0"

**检查生成的文件**：
```bash
ls -lh backend/output/*.wav
```

**检查音频文件**：
```bash
file /tmp/java_test.wav
# 应该显示: WAV audio file
```

---

## 💡 关键理解

### 1. Python 不需要一直运行

```
用户请求
    ↓
Java 启动 Python 进程 ← 临时启动
    ↓
Python 执行任务
    ↓
Python 退出 ← 自动退出
    ↓
Java 读取结果
```

### 2. 每次请求都是新进程

- 请求 1 → 启动 Python 进程 1 → 执行 → 退出
- 请求 2 → 启动 Python 进程 2 → 执行 → 退出
- 请求 3 → 启动 Python 进程 3 → 执行 → 退出

### 3. 如何确认调用成功？

**看 Java 日志**：
- ✅ "开始执行 Python 进程" = Java 正在调用 Python
- ✅ "Python 进程执行完成，退出码: 0" = Python 执行成功
- ✅ "TTS 生成成功" = 整个流程成功

**看文件系统**：
- ✅ `backend/output/*.wav` 文件存在 = 音频已生成

**看前端**：
- ✅ 可以播放音频 = 一切正常

---

## ❓ 常见问题

### Q: 为什么 PyCharm 中没有一直运行的服务？

**A**: 因为 `tts_service.py` 是命令行脚本，不是服务。Java 会按需启动它。

### Q: 如何知道 Java 调用了 Python？

**A**: 查看 Java 后端日志，寻找：
- "🚀 开始执行 Python 进程"
- "📊 Python 进程执行完成"

### Q: Python 脚本需要一直运行吗？

**A**: 不需要。Java 每次请求时会启动新的 Python 进程。

### Q: 如何测试 Python 是否正常工作？

**A**: 在终端单独运行 Python 脚本（方法 3）。如果成功，Java 就能调用它。

---

## 🎯 快速验证命令

```bash
# 一键验证（需要后端运行）
curl -X POST http://localhost:8080/api/tts/generate \
  -H "Content-Type: application/json" \
  -d '{"text":"验证测试","voice":"default"}' \
  --output verify.wav && \
echo "✅ 请求成功，检查后端日志和 verify.wav 文件" || \
echo "❌ 请求失败，检查后端是否运行"
```

---

## 📝 总结

1. **Python 不需要一直运行** - 它是按需启动的脚本
2. **查看 Java 日志** - 最直观的验证方法
3. **先测试 Python** - 确保 Python 可以单独运行
4. **再测试集成** - 发送请求，查看日志和文件

**如果 Python 脚本可以单独运行，Java 就能调用它！**

# 🧪 如何验证 Java 和 Python 的协作

## ⚠️ 重要理解

**Python 服务不需要一直运行！**

- `tts_service.py` 是一个**命令行脚本**，不是持续运行的服务
- Java 每次需要生成语音时，会**临时启动** Python 进程
- Python 执行完成后会**自动退出**

这就像你在终端运行 `python script.py`，执行完就退出了。

---

## 🔍 验证方法

### 方法 1：直接测试 Python 脚本（最简单）

#### 步骤 1：在终端测试 Python 脚本

```bash
cd /Users/yawen/CursorProjects/tts/python-service

# 激活虚拟环境
source .venv/bin/activate

# 测试 Python 脚本
python tts_service.py \
  --text "你好，这是一个测试" \
  --output test_output.wav \
  --engine edge-tts
```

**如果成功，你会看到**：
```json
{"status": "success", "output": "test_output.wav", "engine": "edge-tts", "file_size": 12345}
```

**并且会生成文件**：`test_output.wav`

✅ **如果这一步成功，说明 Python 环境配置正确！**

---

### 方法 2：测试 Java 调用 Python（推荐）

#### 步骤 1：检查配置文件

确认 `backend/src/main/resources/application.yml` 中的路径正确：

```yaml
tts:
  python:
    executable: ../python-service/.venv/bin/python3  # 这个路径要正确
    script-path: ../python-service/tts_service.py    # 这个路径要正确
```

#### 步骤 2：验证路径是否存在

在终端执行：

```bash
cd /Users/yawen/CursorProjects/tts/backend

# 检查 Python 解释器是否存在
ls -la ../python-service/.venv/bin/python3

# 检查 Python 脚本是否存在
ls -la ../python-service/tts_service.py
```

**如果文件不存在，需要修正路径！**

#### 步骤 3：启动 Java 后端

在 IntelliJ IDEA 中：
1. 运行 `TtsApplication.java`
2. 等待后端启动完成（看到 "Started TtsApplication"）

#### 步骤 4：发送测试请求

**方式 A：使用 curl（终端）**

```bash
curl -X POST http://localhost:8080/api/tts/generate \
  -H "Content-Type: application/json" \
  -d '{"text":"你好，这是测试","voice":"default"}' \
  --output test_audio.wav
```

**方式 B：使用前端页面**

1. 启动前端：`cd frontend && npm run dev`
2. 打开浏览器：`http://localhost:3000`
3. 输入文本，点击"生成语音"

#### 步骤 5：查看日志

**Java 后端日志**（IntelliJ IDEA 控制台）：

```
2026-01-10 12:00:00 - [uuid] 收到 TTS 请求: textLength=8, voice=default
2026-01-10 12:00:01 - 执行 Python 命令: python3 tts_service.py --text "你好，这是测试" ...
2026-01-10 12:00:03 - [uuid] TTS 生成成功: file=xxx.wav, size=12345 bytes
```

**如果看到这些日志，说明 Java 成功调用了 Python！**

---

### 方法 3：添加详细日志（调试用）

#### 在 Java 代码中添加日志

编辑 `TtsService.java`，在 `executePythonScript` 方法中添加：

```java
log.info("准备执行 Python 命令: {}", String.join(" ", processBuilder.command()));
log.info("Python 可执行文件: {}", resolvedPythonExecutable);
log.info("Python 脚本路径: {}", resolvedPythonScriptPath);
log.info("输出文件路径: {}", outputFile.getAbsolutePath());
```

#### 查看 Python 输出

Java 会读取 Python 的标准输出，你可以在日志中看到：

```
Python 输出: {"status":"success","output":"...","engine":"edge-tts","file_size":12345}
```

---

### 方法 4：使用测试脚本

创建一个测试脚本来验证整个流程：

#### 创建测试脚本

```bash
# 创建测试脚本
cat > /Users/yawen/CursorProjects/tts/test_integration.sh << 'EOF'
#!/bin/bash

echo "=========================================="
echo "测试 Java 和 Python 集成"
echo "=========================================="

# 1. 检查 Python 脚本
echo ""
echo "1. 检查 Python 脚本..."
if [ -f "python-service/tts_service.py" ]; then
    echo "✅ Python 脚本存在"
else
    echo "❌ Python 脚本不存在"
    exit 1
fi

# 2. 检查 Python 解释器
echo ""
echo "2. 检查 Python 解释器..."
if [ -f "python-service/.venv/bin/python3" ]; then
    echo "✅ Python 解释器存在"
    python-service/.venv/bin/python3 --version
else
    echo "❌ Python 解释器不存在"
    exit 1
fi

# 3. 测试 Python 脚本
echo ""
echo "3. 测试 Python 脚本..."
cd python-service
source .venv/bin/activate
python tts_service.py --text "测试" --output test.wav --engine edge-tts
if [ $? -eq 0 ]; then
    echo "✅ Python 脚本执行成功"
    rm -f test.wav
else
    echo "❌ Python 脚本执行失败"
    exit 1
fi
cd ..

# 4. 检查后端配置
echo ""
echo "4. 检查后端配置..."
if [ -f "backend/src/main/resources/application.yml" ]; then
    echo "✅ 后端配置文件存在"
    echo "Python 路径配置:"
    grep -A 2 "python:" backend/src/main/resources/application.yml
else
    echo "❌ 后端配置文件不存在"
    exit 1
fi

echo ""
echo "=========================================="
echo "✅ 所有检查通过！"
echo "=========================================="
EOF

chmod +x test_integration.sh
```

#### 运行测试脚本

```bash
cd /Users/yawen/CursorProjects/tts
./test_integration.sh
```

---

## 🔧 常见问题排查

### 问题 1：Java 找不到 Python 脚本

**错误信息**：
```
Python 脚本不存在: ../python-service/tts_service.py
```

**解决方法**：
1. 检查 `application.yml` 中的路径
2. 确保从 `backend` 目录运行时，相对路径正确
3. 或者使用绝对路径

### 问题 2：Python 执行失败

**错误信息**：
```
Python TTS 服务执行失败，退出码: 1
```

**解决方法**：
1. 先单独测试 Python 脚本（方法 1）
2. 检查 Python 虚拟环境是否正确激活
3. 检查依赖是否安装：`pip list | grep edge-tts`

### 问题 3：文件生成失败

**错误信息**：
```
生成的音频文件不存在或为空
```

**解决方法**：
1. 检查输出目录权限：`ls -la backend/output`
2. 检查磁盘空间：`df -h`
3. 查看 Python 的错误输出（stderr）

---

## 📊 验证清单

使用这个清单来验证一切正常：

- [ ] Python 脚本可以单独运行
- [ ] Python 虚拟环境配置正确
- [ ] `application.yml` 中的路径正确
- [ ] Java 后端可以启动
- [ ] 发送请求后，Java 日志显示调用了 Python
- [ ] 生成了音频文件
- [ ] 前端可以播放音频

---

## 🎯 快速验证命令

```bash
# 1. 测试 Python（必须成功）
cd python-service && \
source .venv/bin/activate && \
python tts_service.py --text "测试" --output /tmp/test.wav --engine edge-tts && \
echo "✅ Python 测试成功" || echo "❌ Python 测试失败"

# 2. 测试 Java 调用 Python（需要后端运行）
curl -X POST http://localhost:8080/api/tts/generate \
  -H "Content-Type: application/json" \
  -d '{"text":"测试","voice":"default"}' \
  --output /tmp/java_test.wav && \
echo "✅ Java 调用 Python 成功" || echo "❌ Java 调用 Python 失败"
```

---

## 💡 关键理解

1. **Python 不需要一直运行** - 它是按需启动的脚本
2. **Java 通过 ProcessBuilder 调用 Python** - 就像在终端运行命令
3. **每次请求都会启动新的 Python 进程** - 执行完就退出
4. **文件通过文件系统共享** - Java 指定路径，Python 生成文件

如果 Python 脚本可以单独运行，Java 就能调用它！

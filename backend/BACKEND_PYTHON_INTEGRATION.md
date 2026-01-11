# 后端与 Python 服务集成说明

## 配置说明

### application.yml 配置

```yaml
tts:
  python:
    script:
      path: ../python-service/tts_service.py
    executable: ../python-service/.venv/bin/python3
  output:
    directory: ./output
  engine: edge-tts  # 默认 TTS 引擎
```

### 可用的 TTS 引擎

- `edge-tts` - 推荐，质量好，需要网络
- `gtts` - Google TTS，需要网络
- `pyttsx3` - 系统 TTS，完全离线
- `coqui-tts` - 最佳离线质量，需要 Python 3.9-3.11

### 修改引擎

在 `application.yml` 中修改 `tts.engine` 值即可切换引擎。

## 路径说明

- **Python 脚本路径**: `../python-service/tts_service.py`（相对于 backend 目录）
- **Python 可执行文件**: `../python-service/.venv/bin/python3`（使用虚拟环境）
- **输出目录**: `./output`（相对于 backend 目录）

## 测试

### 手动测试 Python 服务

```bash
cd backend
../python-service/.venv/bin/python3 ../python-service/tts_service.py \
  --text "测试" \
  --output /tmp/test.wav \
  --engine edge-tts
```

### 通过后端 API 测试

```bash
curl -X POST http://localhost:8080/api/tts/generate \
  -H "Content-Type: application/json" \
  -d '{"text": "你好，这是一个测试", "voice": "default"}'
```

## 故障排查

### Python 路径错误

确保路径正确：
- 从 `backend` 目录看，Python 路径应该是 `../python-service/.venv/bin/python3`
- 如果路径不对，检查 `application.yml` 中的配置

### 引擎未安装

如果切换引擎后报错，确保该引擎已安装在虚拟环境中：

```bash
cd python-service
source .venv/bin/activate
pip install <引擎名称>
```

### 权限问题

确保后端有权限：
- 读取 Python 脚本
- 执行 Python 可执行文件
- 写入输出目录

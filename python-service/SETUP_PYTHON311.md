# Python 3.11 虚拟环境设置指南

## 快速开始

### 步骤 1: 运行安装脚本

在终端中执行：

```bash
cd python-service
./setup_venv311.sh
```

脚本会自动：
1. 检查并安装 Python 3.11（如果未安装）
2. 创建虚拟环境 `venv311`
3. 安装所有依赖（包括 Coqui TTS）

### 步骤 2: 在 PyCharm 中配置

#### 方法 1: 手动配置（推荐）

1. 打开 PyCharm
2. `PyCharm` > `Preferences` > `Project: python-service` > `Python Interpreter`
3. 点击右上角的齿轮图标 ⚙️ > `Add...`
4. 选择 `Existing environment`
5. 在 `Interpreter` 字段，点击文件夹图标 📁
6. 导航到：`/Users/yawen/CursorProjects/tts/python-service/venv311/bin/python`
7. 点击 `OK` 保存

#### 方法 2: 使用运行配置

运行配置已自动创建：`tts_service (Python 3.11)`

直接选择该配置运行即可。

## 验证安装

### 在终端中测试

```bash
cd python-service
source venv311/bin/activate
python tts_service.py --list-models
```

应该能看到所有可用的 TTS 引擎，包括 Coqui TTS。

### 在 PyCharm 中测试

1. 选择运行配置：`tts_service (Python 3.11)`
2. 点击运行
3. 应该能成功生成语音文件

## 虚拟环境说明

- **位置**: `python-service/venv311/`
- **Python 版本**: 3.11
- **支持**: 所有 TTS 引擎，包括 Coqui TTS

## 注意事项

1. **Python 3.11 安装**: 如果系统没有 Python 3.11，脚本会自动通过 Homebrew 安装
2. **Coqui TTS**: 安装需要较长时间（10-30分钟）和较大空间（约 2GB）
3. **虚拟环境**: `venv311` 目录已添加到 `.gitignore`，不会提交到 Git

## 故障排查

### Python 3.11 安装失败

确保 Homebrew 已安装：
```bash
which brew
```

如果没有，安装 Homebrew：
```bash
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
```

### PyCharm 找不到虚拟环境

确保虚拟环境路径正确：
```
/Users/yawen/CursorProjects/tts/python-service/venv311/bin/python
```

### 依赖安装失败

使用国内镜像：
```bash
source venv311/bin/activate
pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple
```

## 使用建议

- **开发测试**: 使用 `venv` (Python 3.12) + edge-tts
- **生产环境**: 使用 `venv311` (Python 3.11) + Coqui TTS（最佳质量）

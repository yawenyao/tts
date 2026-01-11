# IDE 配置指南

## IntelliJ IDEA - 运行 Spring Boot 后端

### 1. 导入项目

1. 打开 IntelliJ IDEA
2. 选择 `File` > `Open`
3. 选择 `backend` 目录
4. 等待 Maven 依赖下载完成

### 2. 配置 JDK

1. `File` > `Project Structure` > `Project`
2. 设置 `Project SDK` 为 JDK 1.8
3. 设置 `Project language level` 为 `8 - Lambdas, type annotations etc.`

### 3. 运行配置

运行配置已自动创建在 `.idea/runConfigurations/TtsApplication.xml`

**手动创建（如果需要）：**
1. `Run` > `Edit Configurations`
2. 点击 `+` > `Spring Boot`
3. 设置：
   - **Name**: `TtsApplication`
   - **Main class**: `com.tts.TtsApplication`
   - **Module**: `tts-backend`
4. 点击 `OK`

### 4. 运行

- 点击工具栏的运行按钮
- 或使用快捷键 `Shift + F10`
- 或右键 `TtsApplication.java` > `Run 'TtsApplication'`

## WebStorm - 运行 Vue3 前端

### 1. 导入项目

1. 打开 WebStorm
2. 选择 `File` > `Open`
3. 选择 `frontend` 目录

### 2. 安装依赖

1. 打开终端 (`Alt + F12`)
2. 运行：
```bash
npm install
```

### 3. 运行配置

运行配置已自动创建在 `frontend/.idea/runConfigurations/npm_dev.xml`

**手动创建（如果需要）：**
1. `Run` > `Edit Configurations`
2. 点击 `+` > `npm`
3. 设置：
   - **Name**: `npm dev`
   - **Command**: `run`
   - **Scripts**: `dev`
   - **Package.json**: `$PROJECT_DIR$/package.json`
4. 点击 `OK`

### 4. 运行

- 点击工具栏的运行按钮
- 或使用快捷键 `Shift + F10`
- 或右键 `package.json` > `Show npm Scripts` > `dev`

## PyCharm - 运行 Python TTS 服务

### 1. 导入项目

1. 打开 PyCharm
2. 选择 `File` > `Open`
3. 选择 `python-service` 目录

### 2. 配置 Python 解释器

1. `File` > `Settings` > `Project: python-service` > `Python Interpreter`
2. 选择 Python 3.10+ 解释器
3. 如果没有，点击 `Add Interpreter` 添加

### 3. 安装依赖

1. 打开终端 (`Alt + F12`)
2. 运行：
```bash
pip install -r requirements.txt
```

**注意**: Coqui TTS 首次安装可能需要较长时间，因为它会下载 PyTorch 等大型依赖。

### 4. 运行配置

运行配置已自动创建在 `python-service/.idea/runConfigurations/tts_service.xml`

**手动创建（如果需要）：**
1. `Run` > `Edit Configurations`
2. 点击 `+` > `Python`
3. 设置：
   - **Name**: `tts_service`
   - **Script path**: `$PROJECT_DIR$/tts_service.py`
   - **Parameters**: `--text "测试文本" --output test.wav --engine coqui-tts`
   - **Working directory**: `$PROJECT_DIR$`
4. 点击 `OK`

### 5. 运行

- 点击工具栏的运行按钮
- 或使用快捷键 `Shift + F10`
- 或右键 `tts_service.py` > `Run 'tts_service'`

### 6. 测试 Python 服务

在终端中运行：
```bash
python tts_service.py --text "你好，世界" --output test.wav --engine coqui-tts
```

## 调试配置

### IntelliJ IDEA 调试

1. 在代码中设置断点
2. 使用 `Shift + F9` 启动调试
3. 或右键运行配置 > `Debug 'TtsApplication'`

### WebStorm 调试

1. 在 Vue 代码中设置断点
2. 使用 `Shift + F9` 启动调试
3. 浏览器会自动打开，可以调试前端代码

### PyCharm 调试

1. 在 Python 代码中设置断点
2. 使用 `Shift + F9` 启动调试
3. 可以单步执行，查看变量值

## 常见问题

### 1. Maven 依赖下载失败

**解决方案**:
- 检查网络连接
- 配置 Maven 镜像（推荐使用阿里云镜像）
- `File` > `Settings` > `Build, Execution, Deployment` > `Build Tools` > `Maven` > `User settings file`

### 2. Node 模块安装失败

**解决方案**:
- 使用国内镜像：`npm config set registry https://registry.npmmirror.com`
- 清除缓存：`npm cache clean --force`
- 删除 `node_modules` 重新安装

### 3. Python 依赖安装失败

**解决方案**:
- 使用国内镜像：`pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple`
- 确保 Python 版本 >= 3.10
- Coqui TTS 需要较大的磁盘空间（约 2GB+）

### 4. 端口被占用

**解决方案**:
- 修改配置文件中的端口
- 或关闭占用端口的进程

## 推荐工作流程

1. **开发阶段**:
   - 在各自的 IDE 中运行三个项目
   - 使用热重载功能快速迭代

2. **测试阶段**:
   - 使用 Docker Compose 进行集成测试
   - 确保所有服务正常协作

3. **部署阶段**:
   - 使用 Docker 镜像进行生产部署

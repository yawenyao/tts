# 快速开始指南

## 方式一：IDE 开发（推荐用于开发）

### 1. IntelliJ IDEA - 运行后端

```bash
# 1. 打开 IntelliJ IDEA
# 2. File > Open > 选择 backend 目录
# 3. 等待 Maven 依赖下载
# 4. 运行 TtsApplication 主类（运行配置已自动创建）
```

后端将在 `http://localhost:8080` 启动

### 2. PyCharm - 运行 Python 服务

```bash
# 1. 打开 PyCharm
# 2. File > Open > 选择 python-service 目录
# 3. 配置 Python 3.10+ 解释器
# 4. 终端运行: pip install -r requirements.txt
# 5. 运行 tts_service.py（运行配置已自动创建）
```

**注意**: Coqui TTS 首次安装需要较长时间（10-30分钟），会下载约 2GB+ 的依赖。

### 3. WebStorm - 运行前端

```bash
# 1. 打开 WebStorm
# 2. File > Open > 选择 frontend 目录
# 3. 终端运行: npm install
# 4. 运行 npm dev（运行配置已自动创建）
```

前端将在 `http://localhost:3000` 启动

### 4. 测试

1. 在浏览器访问 `http://localhost:3000`
2. 输入文本，点击"生成语音"
3. 等待生成完成后播放或下载

## 方式二：Docker 部署（推荐用于测试和生产）

### 一键启动所有服务

```bash
# 在项目根目录执行
docker-compose up --build
```

### 访问服务

- **前端**: http://localhost:3000
- **后端 API**: http://localhost:8080/api/tts/generate
- **健康检查**: http://localhost:8080/api/tts/health

### 查看日志

```bash
# 查看所有服务日志
docker-compose logs -f

# 查看特定服务日志
docker-compose logs -f backend
docker-compose logs -f python-service
docker-compose logs -f frontend
```

### 停止服务

```bash
docker-compose down
```

## 方式三：命令行运行（快速测试）

### 1. 启动后端

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

### 2. 测试 Python 服务

```bash
cd python-service
pip install -r requirements.txt
python tts_service.py --text "你好，世界" --output test.wav --engine coqui-tts
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

## 常见问题

### Q: Coqui TTS 安装很慢怎么办？

A: 使用国内镜像源：
```bash
pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple
```

### Q: Docker 服务无法启动？

A: 检查日志：
```bash
docker-compose logs
```

### Q: 后端无法调用 Python？

A: 
- **本地开发**: 检查 `application.yml` 中的 Python 路径
- **Docker**: 确保 `docker-compose.yml` 配置正确

### Q: 模型下载失败？

A: 
- 检查网络连接
- 使用代理或 VPN
- 手动下载模型到 `~/.local/share/tts/`

## 推荐工作流程

1. **开发阶段**: 使用 IDE 分别运行三个项目，便于调试
2. **测试阶段**: 使用 Docker Compose 进行集成测试
3. **生产部署**: 使用 Docker 镜像部署到服务器

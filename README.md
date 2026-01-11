# TTS 文本转语音系统

完整的文本转语音系统，包含 Spring Boot 后端、Python TTS 服务和 Vue3 前端。

## 项目结构

```
tts/
├── backend/              # Spring Boot 后端 (Java 8)
│   ├── src/
│   │   └── main/
│   │       ├── java/com/tts/
│   │       └── resources/
│   └── pom.xml
├── python-service/       # Python TTS 服务
│   ├── tts_service.py
│   └── requirements.txt
└── frontend/            # Vue3 前端
    ├── src/
    ├── index.html
    ├── package.json
    └── vite.config.js
```

## 快速开始

### 1. 后端服务 (Spring Boot)

#### 环境要求
- JDK 1.8+
- Maven 3.6+

#### 运行步骤

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

后端服务将在 `http://localhost:8080` 启动

#### 配置说明

编辑 `src/main/resources/application.yml` 可以修改：
- Python 脚本路径
- Python 可执行文件路径
- 输出目录

### 2. Python TTS 服务

#### 环境要求
- Python 3.7+

#### 安装依赖

```bash
cd python-service
pip install -r requirements.txt
```

#### 支持的 TTS 引擎

1. **Coqui TTS** (推荐 - 最佳离线实践)
   - 高质量中文语音合成
   - 完全离线运行
   - 支持多种中文模型
   - 首次安装需要下载模型（约 2GB+）

2. **Piper TTS** (轻量快速)
   - 轻量级，速度快
   - 完全离线
   - 资源占用小

3. **pyttsx3** (系统 TTS)
   - 使用系统自带 TTS
   - 完全离线
   - 跨平台支持

#### 测试 Python 服务

```bash
python3 tts_service.py --text "你好，世界" --output test.wav --engine coqui-tts
```

### 3. 前端服务 (Vue3)

#### 环境要求
- Node.js 16+

#### 安装依赖

```bash
cd frontend
npm install
```

#### 运行开发服务器

```bash
npm run dev
```

前端将在 `http://localhost:3000` 启动

#### 构建生产版本

```bash
npm run build
```

## API 接口

### 生成语音

**POST** `/api/tts/generate`

**请求体：**
```json
{
  "text": "要转换的文本",
  "voice": "default"
}
```

**响应：**
- 成功：返回音频文件 (WAV 格式)
- 失败：返回错误信息

### 健康检查

**GET** `/api/tts/health`

**响应：**
```
TTS Service is running
```

## 使用流程

1. 启动 Python 服务（确保已安装依赖）
2. 启动 Spring Boot 后端服务
3. 启动 Vue3 前端服务
4. 在浏览器中访问 `http://localhost:3000`
5. 输入文本，点击"生成语音"
6. 等待生成完成后播放或下载音频

## IDE 配置

### IntelliJ IDEA - 运行 Spring Boot 后端

详细配置请参考 [IDE_SETUP.md](./IDE_SETUP.md)

1. 打开 IntelliJ IDEA
2. 导入 `backend` 目录
3. 配置 JDK 1.8
4. 运行配置已自动创建，直接运行即可

### WebStorm - 运行 Vue3 前端

详细配置请参考 [IDE_SETUP.md](./IDE_SETUP.md)

1. 打开 WebStorm
2. 导入 `frontend` 目录
3. 运行 `npm install` 安装依赖
4. 运行配置已自动创建，直接运行即可

### PyCharm - 运行 Python TTS 服务

详细配置请参考 [IDE_SETUP.md](./IDE_SETUP.md)

1. 打开 PyCharm
2. 导入 `python-service` 目录
3. 配置 Python 3.10+ 解释器
4. 运行 `pip install -r requirements.txt` 安装依赖
5. 运行配置已自动创建，直接运行即可

## Docker 部署

### 快速开始

```bash
# 构建并启动所有服务
docker-compose up --build

# 后台运行
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

详细 Docker 配置请参考 [DOCKER.md](./DOCKER.md)

### 访问服务

- **前端**: http://localhost:3000
- **后端 API**: http://localhost:8080/api/tts/generate
- **健康检查**: http://localhost:8080/api/tts/health

## 注意事项

1. **Python 环境**：确保 Python 3.10+ 已安装（Coqui TTS 需要）
2. **模型下载**：Coqui TTS 首次运行会自动下载模型，需要网络连接和较长时间（10-30分钟）
3. **磁盘空间**：Coqui TTS 需要约 2GB+ 磁盘空间用于模型和依赖
4. **文件权限**：确保后端有权限创建输出目录和文件
5. **端口冲突**：如果 8080 或 3000 端口被占用，请修改配置文件

## 开发说明

### 本地开发流程

1. **IntelliJ IDEA**: 运行 Spring Boot 后端
2. **PyCharm**: 运行 Python TTS 服务（或命令行运行）
3. **WebStorm**: 运行 Vue3 前端
4. 在浏览器中测试

### Docker 开发流程

1. 使用 `docker-compose up` 启动所有服务
2. 在浏览器中测试
3. 适合集成测试和生产部署

### 自定义 TTS 引擎

在 `python-service/tts_service.py` 中添加新的 TTS 引擎实现，然后在 `--engine` 参数中添加选项。

## 故障排查

1. **后端无法调用 Python**：检查 `application.yml` 中的 Python 路径配置
2. **音频生成失败**：检查 Python 依赖是否安装完整，特别是 Coqui TTS
3. **前端无法连接后端**：检查 `vite.config.js` 中的代理配置
4. **Docker 服务无法启动**：检查 Docker 日志 `docker-compose logs`
5. **模型下载失败**：检查网络连接，或使用国内镜像源

## 许可证

MIT License

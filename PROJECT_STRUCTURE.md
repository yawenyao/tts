# 项目结构说明

## 目录结构

```
tts/
├── backend/                    # Spring Boot 后端项目
│   ├── Dockerfile             # 后端独立的 Dockerfile
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/com/tts/
│           └── resources/
│
├── python-service/            # Python TTS 服务项目
│   ├── Dockerfile             # Python 服务独立的 Dockerfile
│   ├── requirements.txt
│   ├── tts_service.py
│   └── README.md
│
├── frontend/                  # Vue3 前端项目
│   ├── Dockerfile             # 前端独立的 Dockerfile
│   ├── package.json
│   ├── vite.config.js
│   ├── nginx.conf
│   └── src/
│
├── docker-compose.yml         # Docker Compose 编排文件（引用各个 Dockerfile）
├── README.md
├── DOCKER.md
├── IDE_SETUP.md
└── QUICKSTART.md
```

## 各项目的 Dockerfile

### 1. backend/Dockerfile
**位置**: `backend/Dockerfile`  
**用途**: 构建 Spring Boot 后端 Docker 镜像  
**基础镜像**: `openjdk:8-jdk-alpine`  
**构建步骤**:
- 安装 Maven 和 Docker 客户端
- 复制源代码
- Maven 构建 JAR 包
- 运行 Spring Boot 应用

### 2. python-service/Dockerfile
**位置**: `python-service/Dockerfile`  
**用途**: 构建 Python TTS 服务 Docker 镜像  
**基础镜像**: `python:3.10-slim`  
**构建步骤**:
- 安装系统依赖（build-essential, git）
- 安装 Python 依赖（Coqui TTS 等）
- 复制 Python 脚本
- 设置环境变量

### 3. frontend/Dockerfile
**位置**: `frontend/Dockerfile`  
**用途**: 构建 Vue3 前端 Docker 镜像  
**构建阶段**:
- **构建阶段**: `node:18-alpine` - 安装依赖并构建前端
- **生产阶段**: `nginx:alpine` - 使用 Nginx 提供静态文件服务

## Docker Compose 配置

`docker-compose.yml` 文件位于项目根目录，它**引用**各个项目的 Dockerfile：

```yaml
services:
  backend:
    build:
      context: ./backend          # 后端项目目录
      dockerfile: Dockerfile      # 使用 backend/Dockerfile
  
  python-service:
    build:
      context: ./python-service   # Python 项目目录
      dockerfile: Dockerfile      # 使用 python-service/Dockerfile
  
  frontend:
    build:
      context: ./frontend         # 前端项目目录
      dockerfile: Dockerfile      # 使用 frontend/Dockerfile
```

## 独立构建各个服务

每个项目都可以独立构建和运行：

### 构建后端镜像
```bash
cd backend
docker build -t tts-backend .
```

### 构建 Python 服务镜像
```bash
cd python-service
docker build -t tts-python-service .
```

### 构建前端镜像
```bash
cd frontend
docker build -t tts-frontend .
```

### 使用 Docker Compose 统一构建
```bash
# 在项目根目录
docker-compose build

# 或构建特定服务
docker-compose build backend
docker-compose build python-service
docker-compose build frontend
```

## 总结

✅ **每个项目都有独立的 Dockerfile**  
✅ **Docker Compose 只是编排工具，引用各个 Dockerfile**  
✅ **可以独立构建和运行每个服务**  
✅ **也可以使用 Docker Compose 统一管理**

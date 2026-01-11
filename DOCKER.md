# Docker 部署指南

## 项目 Dockerfile 说明

**每个项目都有独立的 Dockerfile**：

- `backend/Dockerfile` - Spring Boot 后端 Dockerfile
- `python-service/Dockerfile` - Python TTS 服务 Dockerfile  
- `frontend/Dockerfile` - Vue3 前端 Dockerfile

`docker-compose.yml` 位于项目根目录，它**引用**各个项目的 Dockerfile 进行统一编排。

详细结构说明请参考 [PROJECT_STRUCTURE.md](./PROJECT_STRUCTURE.md)

## 快速开始

### 1. 构建并启动所有服务

```bash
docker-compose up --build
```

### 2. 仅启动特定服务

```bash
# 只启动后端和 Python 服务
docker-compose up backend python-service

# 只启动前端
docker-compose up frontend
```

### 3. 后台运行

```bash
docker-compose up -d
```

### 4. 查看日志

```bash
# 查看所有服务日志
docker-compose logs -f

# 查看特定服务日志
docker-compose logs -f backend
docker-compose logs -f python-service
docker-compose logs -f frontend
```

### 5. 停止服务

```bash
docker-compose down
```

### 6. 停止并删除卷

```bash
docker-compose down -v
```

## 服务说明

### Python TTS 服务
- **容器名**: `tts-python-service`
- **功能**: 执行 TTS 模型推理
- **模型存储**: `./python-service/models` (挂载卷)

### Spring Boot 后端
- **容器名**: `tts-backend`
- **端口**: `8080`
- **功能**: 提供 REST API 接口
- **输出目录**: `./backend/output` (挂载卷)

### Vue3 前端
- **容器名**: `tts-frontend`
- **端口**: `3000` (映射到容器内 80)
- **功能**: 提供 Web 界面

## 访问服务

- **前端**: http://localhost:3000
- **后端 API**: http://localhost:8080/api/tts/generate
- **健康检查**: http://localhost:8080/api/tts/health

## 数据持久化

以下目录会被挂载到宿主机，数据会持久化：

- `./python-service/output`: Python 服务输出文件
- `./python-service/models`: TTS 模型文件
- `./backend/output`: 后端输出文件

## 故障排查

### 1. Python 服务无法启动

检查 Python 依赖是否正确安装：
```bash
docker-compose exec python-service pip list
```

### 2. 后端无法调用 Python

检查 Python 服务是否运行：
```bash
docker-compose ps
```

检查网络连接：
```bash
docker-compose exec backend ping python-service
```

### 3. 前端无法连接后端

检查后端服务状态：
```bash
curl http://localhost:8080/api/tts/health
```

### 4. 模型下载问题

Coqui TTS 首次运行会自动下载模型，可能需要一些时间。查看日志：
```bash
docker-compose logs -f python-service
```

## 自定义配置

### 修改端口

编辑 `docker-compose.yml` 中的端口映射：
```yaml
ports:
  - "自定义端口:容器端口"
```

### 修改 Python 引擎

编辑 `backend/src/main/resources/application.yml` 或通过环境变量设置。

### 使用不同的 TTS 模型

修改 `python-service/requirements.txt` 和 `tts_service.py` 中的模型配置。

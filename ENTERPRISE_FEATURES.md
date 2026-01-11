# 企业级特性说明

## 后端优化（Spring Boot）

### 1. 统一异常处理

- **全局异常处理器** (`GlobalExceptionHandler`)
  - 统一处理所有异常
  - 返回标准化的错误响应
  - 区分不同类型的异常（业务异常、验证异常、系统异常）

- **自定义异常** (`TtsException`)
  - 包含错误码和错误消息
  - 便于错误追踪和处理

### 2. 统一响应格式

- **成功响应** (`SuccessResponse`)
  - 统一的成功响应格式
  - 包含时间戳和数据

- **错误响应** (`ErrorResponse`)
  - 统一的错误响应格式
  - 包含错误码、消息和详细信息

### 3. 配置管理

- **配置属性类** (`TtsProperties`)
  - 类型安全的配置管理
  - 配置验证（启动时验证）
  - 支持配置提示（IDE 自动补全）

- **配置验证**
  - Python 脚本路径验证
  - Python 可执行文件验证
  - 输出目录自动创建

### 4. 超时控制

- **异步执行**
  - 使用线程池执行 Python 脚本
  - 支持超时控制（默认 5 分钟）
  - 超时自动终止进程

### 5. 资源管理

- **文件清理服务** (`FileCleanupService`)
  - 定时清理过期文件（每天凌晨 2 点）
  - 可配置保留天数（默认 7 天）
  - 记录清理统计信息

### 6. 监控和指标

- **指标统计** (`TtsMetrics`)
  - 总请求数
  - 成功/失败请求数
  - 平均处理时间
  - 成功率

- **指标端点** (`/api/tts/metrics`)
  - 实时查看服务指标
  - 便于监控和告警

### 7. 健康检查

- **健康检查** (`/api/tts/health`)
  - 基础健康状态

- **就绪检查** (`/api/tts/ready`)
  - 检查所有依赖是否就绪
  - Python 脚本、可执行文件、输出目录

### 8. 日志优化

- **结构化日志**
  - 请求 ID 追踪
  - 详细的执行日志
  - 错误堆栈记录

- **日志级别**
  - INFO: 业务操作日志
  - WARN: 警告信息
  - ERROR: 错误信息（包含堆栈）

### 9. 路径处理

- **路径工具类** (`PathUtils`)
  - 相对路径解析
  - 路径规范化
  - 跨平台支持

## Python 服务优化

### 1. 异常处理

- **自定义异常** (`TtsError`)
  - 错误码和错误消息
  - 便于错误追踪

- **异常分类**
  - `ENGINE_NOT_AVAILABLE`: 引擎未安装
  - `GENERATION_ERROR`: 生成失败
  - `INVALID_INPUT`: 输入无效
  - `OUTPUT_FILE_ERROR`: 输出文件错误

### 2. 日志系统

- **结构化日志**
  - 标准日志格式
  - 时间戳、级别、消息
  - 异常堆栈记录

### 3. 输入验证

- **文本验证** (`validate_text`)
  - 非空检查
  - 长度限制检查

- **输出路径验证** (`validate_output_path`)
  - 路径有效性检查
  - 目录自动创建

### 4. 资源管理

- **文件验证**
  - 生成后验证文件存在
  - 验证文件大小

### 5. 错误响应标准化

- **JSON 格式错误响应**
  - 统一的错误格式
  - 包含错误码和消息
  - 便于程序解析

## 配置说明

### application.yml

```yaml
tts:
  engine: edge-tts              # 默认引擎
  timeout-seconds: 300          # 超时时间（秒）
  max-text-length: 5000         # 最大文本长度
  python:
    script-path: ../python-service/tts_service.py
    executable: ../python-service/.venv/bin/python3
  output:
    directory: ./output
    retention-days: 7           # 文件保留天数
```

## API 端点

### 1. 生成语音

**POST** `/api/tts/generate`

**请求体**:
```json
{
  "text": "要转换的文本",
  "voice": "default"
}
```

**成功响应**: 音频文件（WAV 格式）

**错误响应**:
```json
{
  "success": false,
  "errorCode": "ERROR_CODE",
  "message": "错误消息",
  "timestamp": 1234567890
}
```

### 2. 健康检查

**GET** `/api/tts/health`

**响应**:
```json
{
  "success": true,
  "message": "TTS Service is running",
  "data": {
    "status": "UP",
    "service": "TTS Backend"
  },
  "timestamp": 1234567890
}
```

### 3. 就绪检查

**GET** `/api/tts/ready`

**响应**:
```json
{
  "success": true,
  "message": "TTS Service is ready",
  "data": {
    "python_script": "OK",
    "python_executable": "OK",
    "output_directory": "OK"
  },
  "timestamp": 1234567890
}
```

### 4. 指标查询

**GET** `/api/tts/metrics`

**响应**:
```json
{
  "success": true,
  "message": "TTS Service Metrics",
  "data": {
    "totalRequests": 100,
    "successRequests": 95,
    "failedRequests": 5,
    "successRate": "95.00%",
    "averageProcessingTime": "1234.56 ms"
  },
  "timestamp": 1234567890
}
```

## 企业级最佳实践

### 1. 错误处理
- ✅ 统一的异常处理机制
- ✅ 详细的错误日志
- ✅ 用户友好的错误消息

### 2. 监控和可观测性
- ✅ 请求指标统计
- ✅ 健康检查端点
- ✅ 结构化日志

### 3. 资源管理
- ✅ 自动文件清理
- ✅ 超时控制
- ✅ 线程池管理

### 4. 配置管理
- ✅ 类型安全的配置
- ✅ 配置验证
- ✅ 环境隔离

### 5. 安全性
- ✅ 输入验证
- ✅ 路径规范化
- ✅ 错误信息脱敏

### 6. 可维护性
- ✅ 清晰的代码结构
- ✅ 完善的注释
- ✅ 统一的代码风格

## 性能优化

1. **线程池**: 使用线程池执行 Python 脚本，避免阻塞
2. **超时控制**: 防止长时间运行的请求
3. **文件清理**: 自动清理过期文件，节省磁盘空间
4. **异步处理**: Python 脚本异步执行，提高并发能力

## 监控建议

1. **指标监控**: 定期检查 `/api/tts/metrics`
2. **健康检查**: 使用 `/api/tts/ready` 进行服务发现
3. **日志分析**: 分析错误日志，识别问题模式
4. **资源监控**: 监控磁盘使用和文件数量

# 🚀 GitHub 上传指南

## ✅ Git 仓库已初始化

项目已经准备好推送到 GitHub！

## 📋 推送步骤

### 方法 1：在 GitHub 网站创建仓库（推荐）

#### 步骤 1：创建 GitHub 仓库

1. 打开 https://github.com/new
2. 填写仓库信息：
   - **Repository name**: `tts` (或你喜欢的名字)
   - **Description**: `Text-to-Speech system with Java Spring Boot backend, Python TTS service, and Vue3 frontend`
   - **Visibility**: 选择 Public 或 Private
   - **不要**勾选 "Initialize this repository with a README"（我们已经有了）
3. 点击 "Create repository"

#### 步骤 2：推送代码

在终端执行以下命令（替换 `YOUR_USERNAME` 为你的 GitHub 用户名）：

```bash
cd /Users/yawen/CursorProjects/tts

# 添加远程仓库（替换 YOUR_USERNAME 和 REPO_NAME）
git remote add origin https://github.com/YOUR_USERNAME/tts.git

# 或者使用 SSH（如果你配置了 SSH key）
# git remote add origin git@github.com:YOUR_USERNAME/tts.git

# 推送代码
git branch -M main
git push -u origin main
```

### 方法 2：使用 GitHub CLI（如果已安装）

```bash
cd /Users/yawen/CursorProjects/tts

# 创建并推送仓库
gh repo create tts --public --source=. --remote=origin --push
```

## 🔐 认证方式

### 方式 1：Personal Access Token（推荐）

1. 生成 Token：
   - 访问：https://github.com/settings/tokens
   - 点击 "Generate new token (classic)"
   - 选择权限：`repo`（完整仓库权限）
   - 复制生成的 token

2. 推送时使用 token：
   ```bash
   git push -u origin main
   # 用户名：你的 GitHub 用户名
   # 密码：粘贴你的 token
   ```

### 方式 2：SSH Key（推荐用于长期使用）

1. 检查是否已有 SSH key：
   ```bash
   ls -al ~/.ssh
   ```

2. 如果没有，生成新的 SSH key：
   ```bash
   ssh-keygen -t ed25519 -C "your_email@example.com"
   ```

3. 添加 SSH key 到 GitHub：
   ```bash
   cat ~/.ssh/id_ed25519.pub
   # 复制输出的内容
   ```
   - 访问：https://github.com/settings/keys
   - 点击 "New SSH key"
   - 粘贴公钥内容

4. 使用 SSH URL：
   ```bash
   git remote set-url origin git@github.com:YOUR_USERNAME/tts.git
   git push -u origin main
   ```

## 📁 项目结构

推送后，GitHub 仓库将包含：

```
tts/
├── backend/              # Spring Boot 后端
│   ├── src/
│   ├── pom.xml
│   └── Dockerfile
├── python-service/      # Python TTS 服务
│   ├── tts_service.py
│   ├── requirements.txt
│   └── Dockerfile
├── frontend/           # Vue3 前端
│   ├── src/
│   ├── package.json
│   └── Dockerfile
├── docker-compose.yml   # Docker 编排
├── README.md           # 项目说明
└── ...                 # 其他文档和配置文件
```

## ⚠️ 注意事项

### 已排除的文件（.gitignore）

以下文件**不会**被推送到 GitHub：

- `backend/target/` - Maven 编译输出
- `backend/output/` - 生成的音频文件
- `python-service/.venv/` - Python 虚拟环境
- `python-service/*.wav` - 音频文件
- `frontend/node_modules/` - Node.js 依赖
- `.idea/`, `.vscode/` - IDE 配置
- `.DS_Store` - macOS 系统文件

### 需要手动配置的内容

推送后，其他开发者需要：

1. **配置 Python 虚拟环境**：
   ```bash
   cd python-service
   python3 -m venv .venv
   source .venv/bin/activate
   pip install -r requirements.txt
   ```

2. **配置 Java 后端**：
   - 确保 `application.yml` 中的路径正确
   - 运行 `mvn clean install`

3. **配置前端**：
   ```bash
   cd frontend
   npm install
   ```

## 🔄 后续更新

推送代码后，后续更新使用：

```bash
# 添加更改
git add .

# 提交更改
git commit -m "描述你的更改"

# 推送到 GitHub
git push
```

## 📚 相关文档

- `README.md` - 项目概述和快速开始
- `QUICKSTART.md` - 快速启动指南
- `ARCHITECTURE.md` - 架构说明
- `JAVA_PYTHON_INTEGRATION.md` - Java 和 Python 集成说明

## 🆘 遇到问题？

### 问题 1：认证失败

**解决方案**：
- 使用 Personal Access Token 代替密码
- 或配置 SSH key

### 问题 2：推送被拒绝

**解决方案**：
```bash
# 先拉取远程更改
git pull origin main --rebase

# 再推送
git push -u origin main
```

### 问题 3：文件太大

**解决方案**：
- 检查 `.gitignore` 是否正确
- 确保大文件（如音频文件）已被排除

## ✨ 完成！

推送成功后，你的代码就在 GitHub 上了！

访问 `https://github.com/YOUR_USERNAME/tts` 查看你的仓库。

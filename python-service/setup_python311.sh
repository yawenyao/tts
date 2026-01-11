#!/bin/bash
# 安装 Python 3.11 并创建完整的虚拟环境

echo "=========================================="
echo "创建完整的 Python TTS 环境"
echo "=========================================="

# 检查 Homebrew
if ! command -v brew &> /dev/null; then
    echo "❌ 未找到 Homebrew，请先安装 Homebrew:"
    echo "   /bin/bash -c \"\$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)\""
    exit 1
fi

echo ""
echo "1. 安装 Python 3.11..."
brew install python@3.11

# 检查安装是否成功
if ! command -v python3.11 &> /dev/null; then
    echo "❌ Python 3.11 安装失败"
    exit 1
fi

echo "✅ Python 3.11 安装成功"
python3.11 --version

echo ""
echo "2. 创建 Python 3.11 虚拟环境..."
cd "$(dirname "$0")"

# 备份现有环境（如果存在）
if [ -d "venv311" ]; then
    echo "⚠️  发现现有 venv311 目录，备份为 venv311.backup"
    mv venv311 venv311.backup
fi

# 创建新环境
python3.11 -m venv venv311

echo "✅ 虚拟环境创建成功"

echo ""
echo "3. 激活虚拟环境并升级 pip..."
source venv311/bin/activate
pip install --upgrade pip

echo ""
echo "4. 安装所有依赖..."
echo "提示: 这将安装所有 TTS 引擎，包括 Coqui TTS（可能需要较长时间）"
echo ""

read -p "是否使用国内镜像加速? (y/n，推荐 y): " use_mirror

if [ "$use_mirror" = "y" ] || [ "$use_mirror" = "Y" ] || [ -z "$use_mirror" ]; then
    MIRROR="-i https://pypi.tuna.tsinghua.edu.cn/simple"
    echo "使用清华镜像源..."
else
    MIRROR=""
    echo "使用默认源..."
fi

# 安装基础依赖
echo ""
echo "安装基础依赖..."
pip install $MIRROR requests numpy torch

# 安装 TTS 引擎
echo ""
echo "安装 TTS 引擎..."

# edge-tts (推荐，质量好)
echo "安装 edge-tts..."
pip install $MIRROR edge-tts

# gTTS
echo "安装 gTTS..."
pip install $MIRROR gtts

# pyttsx3
echo "安装 pyttsx3..."
pip install $MIRROR pyttsx3

# Coqui TTS (需要较长时间)
echo ""
echo "安装 Coqui TTS（这可能需要 10-30 分钟，会下载约 2GB 的依赖）..."
read -p "是否安装 Coqui TTS? (y/n): " install_coqui

if [ "$install_coqui" = "y" ] || [ "$install_coqui" = "Y" ]; then
    pip install $MIRROR TTS
    echo "✅ Coqui TTS 安装完成"
else
    echo "⏭️  跳过 Coqui TTS 安装"
fi

echo ""
echo "=========================================="
echo "环境设置完成！"
echo "=========================================="
echo ""
echo "虚拟环境位置: $(pwd)/venv311"
echo ""
echo "激活虚拟环境:"
echo "  source venv311/bin/activate"
echo ""
echo "在 PyCharm 中配置:"
echo "  1. File > Settings > Project: python-service > Python Interpreter"
echo "  2. 选择: $(pwd)/venv311/bin/python"
echo ""
echo "测试环境:"
echo "  source venv311/bin/activate"
echo "  python test_basic.py"
echo ""

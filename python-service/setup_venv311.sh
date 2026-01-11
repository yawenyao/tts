#!/bin/bash
# 安装 Python 3.11 并创建虚拟环境（用于 PyCharm）

set -e

echo "=========================================="
echo "创建 Python 3.11 虚拟环境"
echo "=========================================="

# 检查 Homebrew
if ! command -v brew &> /dev/null; then
    echo "❌ 未找到 Homebrew"
    echo ""
    echo "请先安装 Homebrew:"
    echo '  /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"'
    exit 1
fi

echo ""
echo "1. 检查 Python 3.11..."
if command -v python3.11 &> /dev/null; then
    echo "✅ Python 3.11 已安装"
    python3.11 --version
else
    echo "⚠️  Python 3.11 未安装，开始安装..."
    echo "   这可能需要几分钟时间..."
    brew install python@3.11
    
    # 检查安装是否成功
    if ! command -v python3.11 &> /dev/null; then
        echo "❌ Python 3.11 安装失败"
        exit 1
    fi
    
    echo "✅ Python 3.11 安装成功"
    python3.11 --version
fi

echo ""
echo "2. 创建 Python 3.11 虚拟环境..."
cd "$(dirname "$0")"

# 如果已存在，备份
if [ -d "venv311" ]; then
    echo "⚠️  发现现有 venv311 目录"
    read -p "是否删除并重新创建? (y/n): " recreate
    if [ "$recreate" = "y" ] || [ "$recreate" = "Y" ]; then
        rm -rf venv311
        echo "✅ 已删除旧环境"
    else
        echo "⏭️  保留现有环境"
        exit 0
    fi
fi

# 创建虚拟环境
echo "创建虚拟环境 venv311..."
python3.11 -m venv venv311

if [ ! -d "venv311" ]; then
    echo "❌ 虚拟环境创建失败"
    exit 1
fi

echo "✅ 虚拟环境创建成功"

echo ""
echo "3. 激活虚拟环境并升级 pip..."
source venv311/bin/activate
pip install --upgrade pip -q

echo ""
echo "4. 安装依赖..."
read -p "是否使用国内镜像加速? (y/n，推荐 y): " use_mirror

if [ "$use_mirror" = "y" ] || [ "$use_mirror" = "Y" ] || [ -z "$use_mirror" ]; then
    MIRROR="-i https://pypi.tuna.tsinghua.edu.cn/simple"
    echo "使用清华镜像源..."
else
    MIRROR=""
    echo "使用默认源..."
fi

echo ""
echo "安装基础依赖..."
pip install $MIRROR requests numpy -q

echo "安装 edge-tts..."
pip install $MIRROR edge-tts -q

echo "安装 gTTS..."
pip install $MIRROR gtts -q

echo "安装 pyttsx3..."
pip install $MIRROR pyttsx3 -q

echo ""
echo "安装 Coqui TTS（这可能需要 10-30 分钟，会下载约 2GB 的依赖）..."
read -p "是否安装 Coqui TTS? (y/n): " install_coqui

if [ "$install_coqui" = "y" ] || [ "$install_coqui" = "Y" ]; then
    echo "正在安装 Coqui TTS（请耐心等待）..."
    pip install $MIRROR TTS
    echo "✅ Coqui TTS 安装完成"
else
    echo "⏭️  跳过 Coqui TTS 安装"
fi

echo ""
echo "=========================================="
echo "✅ Python 3.11 虚拟环境创建完成！"
echo "=========================================="
echo ""
echo "虚拟环境位置: $(pwd)/venv311"
echo ""
echo "在 PyCharm 中配置:"
echo "  1. PyCharm > Preferences > Project: python-service > Python Interpreter"
echo "  2. 点击齿轮图标 ⚙️ > Add..."
echo "  3. 选择 Existing environment"
echo "  4. 选择: $(pwd)/venv311/bin/python"
echo "  5. 点击 OK"
echo ""
echo "或者直接使用运行配置: tts_service (Python 3.11)"
echo ""
echo "测试环境:"
echo "  source venv311/bin/activate"
echo "  python tts_service.py --list-models"
echo ""

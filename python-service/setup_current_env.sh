#!/bin/bash
# 优化当前 Python 3.12 环境（不支持 Coqui TTS，但其他引擎可用）

echo "=========================================="
echo "优化当前 Python 3.12 环境"
echo "=========================================="

cd "$(dirname "$0")"

# 检查虚拟环境
if [ ! -d "venv" ]; then
    echo "创建虚拟环境..."
    python3 -m venv venv
fi

echo ""
echo "激活虚拟环境..."
source venv/bin/activate

echo ""
echo "升级 pip..."
pip install --upgrade pip

echo ""
echo "安装/更新所有可用的 TTS 引擎..."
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

# 安装 TTS 引擎（Python 3.12 支持的）
echo ""
echo "安装 edge-tts（推荐，质量好）..."
pip install $MIRROR edge-tts

echo ""
echo "安装 gTTS..."
pip install $MIRROR gtts

echo ""
echo "安装 pyttsx3..."
pip install $MIRROR pyttsx3

# macOS 特定依赖
if [[ "$OSTYPE" == "darwin"* ]]; then
    echo ""
    echo "安装 macOS 依赖..."
    pip install $MIRROR pyobjc-core pyobjc-framework-Cocoa || echo "⚠️  pyobjc 安装失败（可能不需要）"
fi

echo ""
echo "=========================================="
echo "环境优化完成！"
echo "=========================================="
echo ""
echo "注意: Python 3.12 不支持 Coqui TTS"
echo "如需 Coqui TTS，请运行: ./setup_python311.sh"
echo ""
echo "测试环境:"
echo "  source venv/bin/activate"
echo "  python test_basic.py"
echo "  python tts_service.py --text \"你好\" --output test.wav --engine edge-tts"
echo ""

#!/bin/bash

echo "=========================================="
echo "测试 Java 和 Python 集成"
echo "=========================================="

# 获取脚本所在目录
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# 1. 检查 Python 脚本
echo ""
echo "1. 检查 Python 脚本..."
if [ -f "python-service/tts_service.py" ]; then
    echo "✅ Python 脚本存在: python-service/tts_service.py"
else
    echo "❌ Python 脚本不存在: python-service/tts_service.py"
    exit 1
fi

# 2. 检查 Python 解释器
echo ""
echo "2. 检查 Python 解释器..."
PYTHON_EXEC="python-service/.venv/bin/python3"
if [ -f "$PYTHON_EXEC" ]; then
    echo "✅ Python 解释器存在: $PYTHON_EXEC"
    echo "   Python 版本:"
    "$PYTHON_EXEC" --version
else
    echo "❌ Python 解释器不存在: $PYTHON_EXEC"
    echo "   请先创建虚拟环境: cd python-service && python3 -m venv .venv"
    exit 1
fi

# 3. 测试 Python 脚本
echo ""
echo "3. 测试 Python 脚本..."
cd python-service
source .venv/bin/activate

TEST_OUTPUT="/tmp/tts_test_$(date +%s).wav"
python tts_service.py --text "这是集成测试" --output "$TEST_OUTPUT" --engine edge-tts

if [ $? -eq 0 ] && [ -f "$TEST_OUTPUT" ]; then
    FILE_SIZE=$(stat -f%z "$TEST_OUTPUT" 2>/dev/null || stat -c%s "$TEST_OUTPUT" 2>/dev/null)
    echo "✅ Python 脚本执行成功"
    echo "   生成文件: $TEST_OUTPUT"
    echo "   文件大小: $FILE_SIZE bytes"
    rm -f "$TEST_OUTPUT"
else
    echo "❌ Python 脚本执行失败"
    cd ..
    exit 1
fi
cd ..

# 4. 检查后端配置
echo ""
echo "4. 检查后端配置..."
if [ -f "backend/src/main/resources/application.yml" ]; then
    echo "✅ 后端配置文件存在"
    echo ""
    echo "   Python 配置:"
    grep -A 3 "python:" backend/src/main/resources/application.yml | sed 's/^/   /'
else
    echo "❌ 后端配置文件不存在"
    exit 1
fi

# 5. 验证路径解析
echo ""
echo "5. 验证路径解析..."
BACKEND_DIR="$SCRIPT_DIR/backend"
PYTHON_SCRIPT_REL="../python-service/tts_service.py"
PYTHON_EXEC_REL="../python-service/.venv/bin/python3"

cd "$BACKEND_DIR"
PYTHON_SCRIPT_ABS=$(cd .. && pwd)/python-service/tts_service.py
PYTHON_EXEC_ABS=$(cd .. && pwd)/python-service/.venv/bin/python3

if [ -f "$PYTHON_SCRIPT_ABS" ]; then
    echo "✅ Python 脚本路径解析正确: $PYTHON_SCRIPT_ABS"
else
    echo "❌ Python 脚本路径解析失败: $PYTHON_SCRIPT_ABS"
    exit 1
fi

if [ -f "$PYTHON_EXEC_ABS" ]; then
    echo "✅ Python 解释器路径解析正确: $PYTHON_EXEC_ABS"
else
    echo "❌ Python 解释器路径解析失败: $PYTHON_EXEC_ABS"
    exit 1
fi
cd "$SCRIPT_DIR"

# 6. 检查输出目录
echo ""
echo "6. 检查输出目录..."
OUTPUT_DIR="$BACKEND_DIR/output"
if [ ! -d "$OUTPUT_DIR" ]; then
    mkdir -p "$OUTPUT_DIR"
    echo "✅ 创建输出目录: $OUTPUT_DIR"
else
    echo "✅ 输出目录存在: $OUTPUT_DIR"
fi

echo ""
echo "=========================================="
echo "✅ 所有检查通过！"
echo "=========================================="
echo ""
echo "下一步："
echo "1. 在 IntelliJ IDEA 中启动后端: TtsApplication.java"
echo "2. 发送测试请求:"
echo "   curl -X POST http://localhost:8080/api/tts/generate \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"text\":\"测试\",\"voice\":\"default\"}' \\"
echo "     --output test.wav"
echo "3. 检查后端日志，应该看到 Python 调用信息"
echo ""

#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
TTS HTTP 服务 - 持续运行的服务
提供 HTTP API 接口，可以持续运行
"""

import json
import logging
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs
import sys
import os

# 导入 TTS 服务功能
from tts_service import (
    generate_with_coqui_tts,
    generate_with_edge_tts,
    generate_with_gtts,
    generate_with_pyttsx3,
    generate_with_piper_tts,
    list_available_models,
    validate_text,
    validate_output_path,
    TtsError
)

# 配置日志
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    datefmt='%Y-%m-%d %H:%M:%S'
)
logger = logging.getLogger(__name__)

# 输出目录
OUTPUT_DIR = os.path.join(os.path.dirname(__file__), 'output')
os.makedirs(OUTPUT_DIR, exist_ok=True)


class TtsRequestHandler(BaseHTTPRequestHandler):
    """TTS HTTP 请求处理器"""

    def do_OPTIONS(self):
        """处理 CORS 预检请求"""
        self.send_response(200)
        self.send_header('Access-Control-Allow-Origin', '*')
        self.send_header('Access-Control-Allow-Methods', 'GET, POST, OPTIONS')
        self.send_header('Access-Control-Allow-Headers', 'Content-Type')
        self.end_headers()

    def do_GET(self):
        """处理 GET 请求"""
        parsed_path = urlparse(self.path)
        
        if parsed_path.path == '/health':
            self._handle_health()
        elif parsed_path.path == '/api/models':
            self._handle_list_models()
        else:
            self._send_error(404, "NOT_FOUND", "接口不存在")

    def do_POST(self):
        """处理 POST 请求"""
        parsed_path = urlparse(self.path)
        
        if parsed_path.path == '/api/generate':
            self._handle_generate()
        else:
            self._send_error(404, "NOT_FOUND", "接口不存在")

    def _handle_health(self):
        """健康检查"""
        response = {
            "status": "success",
            "message": "TTS Service is running",
            "service": "TTS Python Service"
        }
        self._send_json_response(200, response)

    def _handle_list_models(self):
        """列出可用模型"""
        try:
            models = list_available_models()
            response = {
                "status": "success",
                "models": models
            }
            self._send_json_response(200, response)
        except Exception as e:
            logger.error(f"列出模型失败: {str(e)}", exc_info=True)
            self._send_error(500, "LIST_MODELS_ERROR", str(e))

    def _handle_generate(self):
        """生成语音"""
        try:
            # 读取请求体
            content_length = int(self.headers.get('Content-Length', 0))
            if content_length == 0:
                self._send_error(400, "INVALID_REQUEST", "请求体不能为空")
                return
            
            body = self.rfile.read(content_length)
            data = json.loads(body.decode('utf-8'))
            
            # 验证参数
            text = data.get('text')
            voice = data.get('voice', 'default')
            engine = data.get('engine', 'edge-tts')
            output_filename = data.get('output_filename')
            
            if not text:
                self._send_error(400, "INVALID_INPUT", "文本内容不能为空")
                return
            
            # 验证文本
            validate_text(text)
            
            # 生成输出文件名
            if not output_filename:
                import uuid
                output_filename = f"{uuid.uuid4()}.wav"
            
            output_path = os.path.join(OUTPUT_DIR, output_filename)
            validate_output_path(output_path)
            
            logger.info(f"收到 TTS 请求: engine={engine}, textLength={len(text)}, voice={voice}")
            
            # 根据引擎生成语音
            if engine == 'coqui-tts':
                generate_with_coqui_tts(text, output_path, data.get('model'), data.get('speaker'))
            elif engine == 'piper-tts':
                generate_with_piper_tts(text, output_path, data.get('model') or voice)
            elif engine == 'pyttsx3':
                generate_with_pyttsx3(text, output_path, voice)
            elif engine == 'gtts':
                lang = data.get('lang', 'zh')
                generate_with_gtts(text, output_path, lang)
            elif engine == 'edge-tts':
                voice_param = voice if voice != 'default' else 'zh-CN-XiaoxiaoNeural'
                generate_with_edge_tts(text, output_path, voice_param)
            else:
                self._send_error(400, "UNSUPPORTED_ENGINE", f"不支持的引擎: {engine}")
                return
            
            # 验证输出文件
            if not os.path.exists(output_path) or os.path.getsize(output_path) == 0:
                self._send_error(500, "OUTPUT_FILE_ERROR", "生成的音频文件不存在或为空")
                return
            
            file_size = os.path.getsize(output_path)
            
            # 返回文件
            self.send_response(200)
            self.send_header('Content-Type', 'application/octet-stream')
            self.send_header('Content-Disposition', f'attachment; filename="{output_filename}"')
            self.send_header('Content-Length', str(file_size))
            self.send_header('Access-Control-Allow-Origin', '*')
            self.end_headers()
            
            with open(output_path, 'rb') as f:
                self.wfile.write(f.read())
            
            logger.info(f"TTS 生成成功: {output_filename}, 大小: {file_size} bytes")
            
        except TtsError as e:
            logger.warning(f"TTS 业务异常: [{e.error_code}] {e.message}")
            self._send_error(400, e.error_code, e.message)
        except json.JSONDecodeError:
            self._send_error(400, "INVALID_JSON", "请求体 JSON 格式错误")
        except Exception as e:
            logger.error(f"处理请求失败: {str(e)}", exc_info=True)
            self._send_error(500, "INTERNAL_ERROR", f"服务器内部错误: {str(e)}")

    def _send_json_response(self, status_code, data):
        """发送 JSON 响应"""
        response_json = json.dumps(data, ensure_ascii=False)
        response_bytes = response_json.encode('utf-8')
        
        self.send_response(status_code)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(response_bytes)))
        self.send_header('Access-Control-Allow-Origin', '*')
        self.end_headers()
        self.wfile.write(response_bytes)

    def _send_error(self, status_code, error_code, message):
        """发送错误响应"""
        response = {
            "status": "error",
            "error_code": error_code,
            "message": message
        }
        self._send_json_response(status_code, response)

    def log_message(self, format, *args):
        """自定义日志格式"""
        logger.info(f"{self.address_string()} - {format % args}")


def main():
    """主函数"""
    import argparse
    
    parser = argparse.ArgumentParser(description='TTS HTTP 服务')
    parser.add_argument('--host', default='0.0.0.0', help='监听地址，默认 0.0.0.0')
    parser.add_argument('--port', type=int, default=5000, help='监听端口，默认 5000')
    
    args = parser.parse_args()
    
    server_address = (args.host, args.port)
    httpd = HTTPServer(server_address, TtsRequestHandler)
    
    logger.info(f"TTS HTTP 服务启动: http://{args.host}:{args.port}")
    logger.info("API 端点:")
    logger.info("  GET  /health - 健康检查")
    logger.info("  GET  /api/models - 列出可用模型")
    logger.info("  POST /api/generate - 生成语音")
    logger.info("按 Ctrl+C 停止服务")
    
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        logger.info("收到停止信号，正在关闭服务...")
        httpd.shutdown()
        logger.info("服务已停止")


if __name__ == '__main__':
    main()

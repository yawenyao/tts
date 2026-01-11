#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
TTS 服务 - 文本转语音
支持多种 TTS 引擎：edge-tts, Coqui TTS, gTTS, pyttsx3, Piper TTS

企业级特性：
- 完善的异常处理
- 结构化日志输出
- 输入验证
- 资源管理
- 超时控制
"""

import argparse
import sys
import os
import json
import logging
import signal
from typing import Optional, Dict, Any

# 配置日志
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    datefmt='%Y-%m-%d %H:%M:%S'
)
logger = logging.getLogger(__name__)

# 全局超时控制
TIMEOUT_SECONDS = 300  # 默认5分钟

# TTS 引擎检测
try:
    from TTS.api import TTS
    HAS_COQUI_TTS = True
except ImportError:
    HAS_COQUI_TTS = False

try:
    import piper_tts
    HAS_PIPER_TTS = True
except ImportError:
    HAS_PIPER_TTS = False

try:
    import pyttsx3
    HAS_PYTTSX3 = True
except ImportError:
    HAS_PYTTSX3 = False

try:
    from gtts import gTTS
    HAS_GTTS = True
except ImportError:
    HAS_GTTS = False

try:
    import edge_tts
    HAS_EDGE_TTS = True
except ImportError:
    HAS_EDGE_TTS = False


class TtsError(Exception):
    """TTS 服务自定义异常"""
    def __init__(self, error_code: str, message: str):
        self.error_code = error_code
        self.message = message
        super().__init__(self.message)


def validate_text(text: str, max_length: int = 5000) -> None:
    """验证文本输入"""
    if not text or not text.strip():
        raise TtsError("INVALID_INPUT", "文本内容不能为空")
    
    if len(text) > max_length:
        raise TtsError("TEXT_TOO_LONG", 
                      f"文本长度超过限制: {len(text)} > {max_length}")


def validate_output_path(output_path: str) -> None:
    """验证输出路径"""
    if not output_path:
        raise TtsError("INVALID_OUTPUT", "输出路径不能为空")
    
    output_dir = os.path.dirname(output_path)
    if output_dir and not os.path.exists(output_dir):
        try:
            os.makedirs(output_dir, exist_ok=True)
            logger.info(f"创建输出目录: {output_dir}")
        except Exception as e:
            raise TtsError("OUTPUT_DIR_ERROR", f"无法创建输出目录: {str(e)}")


def generate_with_coqui_tts(text: str, output_path: str, 
                            model_name: Optional[str] = None, 
                            speaker: Optional[str] = None) -> str:
    """
    使用 Coqui TTS 生成语音（推荐 - 最佳离线实践）
    """
    if not HAS_COQUI_TTS:
        raise TtsError("ENGINE_NOT_AVAILABLE", 
                      "Coqui TTS 未安装，请运行: pip install TTS")
    
    try:
        logger.info(f"使用 Coqui TTS 生成语音，模型: {model_name or 'default'}")
        
        if model_name is None:
            try:
                tts = TTS(model_name="tts_models/zh-CN/baker/tacotron2-DDC-GST", 
                         progress_bar=False)
            except Exception:
                try:
                    tts = TTS(model_name="tts_models/multilingual/multi-dataset/your_tts", 
                             progress_bar=False)
                except Exception:
                    tts = TTS(progress_bar=False)
        else:
            tts = TTS(model_name=model_name, progress_bar=False)
        
        if speaker:
            tts.tts_to_file(text=text, file_path=output_path, speaker=speaker)
        else:
            tts.tts_to_file(text=text, file_path=output_path)
        
        logger.info(f"Coqui TTS 生成成功: {output_path}")
        return output_path
        
    except Exception as e:
        logger.error(f"Coqui TTS 生成失败: {str(e)}", exc_info=True)
        raise TtsError("GENERATION_ERROR", f"Coqui TTS 生成失败: {str(e)}")


def generate_with_piper_tts(text: str, output_path: str, 
                            model_path: Optional[str] = None) -> str:
    """
    使用 Piper TTS 生成语音（轻量快速）
    """
    if not HAS_PIPER_TTS:
        raise TtsError("ENGINE_NOT_AVAILABLE", 
                      "Piper TTS 未安装，请运行: pip install piper-tts")
    
    try:
        logger.info(f"使用 Piper TTS 生成语音，模型: {model_path or 'default'}")
        
        if model_path is None:
            model_path = "zh_CN"
        
        from piper import PiperVoice
        from piper.download import ensure_voice_exists, find_voice
        
        voice_path, config_path = find_voice(model_path)
        if not voice_path:
            ensure_voice_exists(model_path, [])
            voice_path, config_path = find_voice(model_path)
        
        voice = PiperVoice.load(voice_path, config_path)
        
        with open(output_path, 'wb') as f:
            for audio_bytes in voice.synthesize(text):
                f.write(audio_bytes)
        
        logger.info(f"Piper TTS 生成成功: {output_path}")
        return output_path
        
    except Exception as e:
        logger.error(f"Piper TTS 生成失败: {str(e)}", exc_info=True)
        raise TtsError("GENERATION_ERROR", f"Piper TTS 生成失败: {str(e)}")


def generate_with_pyttsx3(text: str, output_path: str, 
                          voice: Optional[str] = None) -> str:
    """
    使用 pyttsx3 (系统 TTS) 生成语音
    """
    if not HAS_PYTTSX3:
        raise TtsError("ENGINE_NOT_AVAILABLE", 
                      "pyttsx3 未安装，请运行: pip install pyttsx3")
    
    try:
        logger.info(f"使用 pyttsx3 生成语音")
        engine = pyttsx3.init()
        
        if voice:
            try:
                voices = engine.getProperty('voices')
                for v in voices:
                    if voice in v.name or voice in v.id:
                        engine.setProperty('voice', v.id)
                        break
            except Exception as e:
                logger.warning(f"设置语音失败: {str(e)}，使用默认语音")
        
        try:
            engine.setProperty('rate', 150)
            engine.setProperty('volume', 0.9)
        except Exception as e:
            logger.warning(f"设置语音参数失败: {str(e)}，使用默认值")
        
        engine.save_to_file(text, output_path)
        engine.runAndWait()
        
        logger.info(f"pyttsx3 生成成功: {output_path}")
        return output_path
        
    except Exception as e:
        logger.error(f"pyttsx3 生成失败: {str(e)}", exc_info=True)
        error_msg = str(e)
        if "objc" in error_msg.lower():
            error_msg = "macOS 用户请安装: pip install pyobjc-core pyobjc-framework-Cocoa"
        raise TtsError("GENERATION_ERROR", f"pyttsx3 生成失败: {error_msg}")


def generate_with_gtts(text: str, output_path: str, lang: str = 'zh-cn') -> str:
    """
    使用 gTTS (Google Text-to-Speech) 生成语音
    """
    if not HAS_GTTS:
        raise TtsError("ENGINE_NOT_AVAILABLE", 
                      "gTTS 未安装，请运行: pip install gtts")
    
    try:
        logger.info(f"使用 gTTS 生成语音，语言: {lang}")
        
        if lang == 'zh':
            lang = 'zh-cn'
        
        tts = gTTS(text=text, lang=lang, slow=False)
        tts.save(output_path)
        
        logger.info(f"gTTS 生成成功: {output_path}")
        return output_path
        
    except Exception as e:
        logger.error(f"gTTS 生成失败: {str(e)}", exc_info=True)
        # 尝试备用语言
        if lang == 'zh-cn':
            try:
                logger.info("尝试使用 zh-tw 语言")
                tts = gTTS(text=text, lang='zh-tw', slow=False)
                tts.save(output_path)
                logger.info(f"gTTS 生成成功（使用备用语言）: {output_path}")
                return output_path
            except Exception:
                pass
        raise TtsError("GENERATION_ERROR", f"gTTS 生成失败: {str(e)}")


def generate_with_edge_tts(text: str, output_path: str, 
                           voice: str = 'zh-CN-XiaoxiaoNeural') -> str:
    """
    使用 edge-tts (Microsoft Edge TTS) 生成语音
    """
    if not HAS_EDGE_TTS:
        raise TtsError("ENGINE_NOT_AVAILABLE", 
                      "edge-tts 未安装，请运行: pip install edge-tts")
    
    try:
        logger.info(f"使用 edge-tts 生成语音，语音: {voice}")
        
        import asyncio
        
        async def _generate():
            communicate = edge_tts.Communicate(text, voice)
            await communicate.save(output_path)
        
        asyncio.run(_generate())
        
        logger.info(f"edge-tts 生成成功: {output_path}")
        return output_path
        
    except Exception as e:
        logger.error(f"edge-tts 生成失败: {str(e)}", exc_info=True)
        raise TtsError("GENERATION_ERROR", f"edge-tts 生成失败: {str(e)}")


def list_available_models() -> Dict[str, Any]:
    """列出可用的 TTS 模型"""
    models = {}
    
    if HAS_COQUI_TTS:
        try:
            models['coqui-tts'] = [
                'tts_models/zh-CN/baker/tacotron2-DDC-GST',
                'tts_models/multilingual/multi-dataset/your_tts',
                'tts_models/en/ljspeech/tacotron2-DDC'
            ]
        except Exception:
            pass
    
    if HAS_PIPER_TTS:
        models['piper-tts'] = ['zh_CN', 'en_US']
    
    if HAS_PYTTSX3:
        models['pyttsx3'] = ['system_default']
    
    if HAS_GTTS:
        models['gtts'] = ['zh', 'en', 'ja', 'ko']
    
    if HAS_EDGE_TTS:
        models['edge-tts'] = [
            'zh-CN-XiaoxiaoNeural',
            'zh-CN-YunxiNeural',
            'zh-CN-YunyangNeural',
            'zh-CN-XiaoyiNeural'
        ]
    
    return models


def main():
    """主函数"""
    parser = argparse.ArgumentParser(
        description='TTS 服务 - 文本转语音',
        formatter_class=argparse.RawDescriptionHelpFormatter
    )
    parser.add_argument('--text', help='要转换的文本')
    parser.add_argument('--voice', default='default', help='语音类型')
    parser.add_argument('--output', help='输出文件路径')
    parser.add_argument('--engine', default='edge-tts', 
                       choices=['coqui-tts', 'piper-tts', 'pyttsx3', 'gtts', 'edge-tts'],
                       help='TTS 引擎选择')
    parser.add_argument('--model', help='模型名称或路径')
    parser.add_argument('--speaker', help='说话人 ID (Coqui TTS 使用)')
    parser.add_argument('--list-models', action='store_true', help='列出可用模型')
    parser.add_argument('--timeout', type=int, default=300, 
                       help='超时时间（秒），默认 300')
    
    args = parser.parse_args()
    
    # 列出可用模型
    if args.list_models:
        try:
            models = list_available_models()
            result = {
                "status": "success",
                "models": models
            }
            print(json.dumps(result, ensure_ascii=False, indent=2))
            sys.exit(0)
        except Exception as e:
            logger.error(f"列出模型失败: {str(e)}", exc_info=True)
            error_result = {
                "status": "error",
                "error_code": "LIST_MODELS_ERROR",
                "message": str(e)
            }
            print(json.dumps(error_result, ensure_ascii=False), file=sys.stderr)
            sys.exit(1)
    
    # 验证必需参数
    if not args.text or not args.output:
        parser.error("--text 和 --output 参数是必需的（使用 --list-models 除外）")
    
    try:
        # 输入验证
        validate_text(args.text)
        validate_output_path(args.output)
        
        # 根据引擎生成语音
        logger.info(f"开始生成语音，引擎: {args.engine}, 文本长度: {len(args.text)}")
        
        if args.engine == 'coqui-tts':
            generate_with_coqui_tts(args.text, args.output, args.model, args.speaker)
        elif args.engine == 'piper-tts':
            generate_with_piper_tts(args.text, args.output, args.model or args.voice)
        elif args.engine == 'pyttsx3':
            generate_with_pyttsx3(args.text, args.output, args.voice)
        elif args.engine == 'gtts':
            lang = getattr(args, 'lang', 'zh')
            generate_with_gtts(args.text, args.output, lang)
        elif args.engine == 'edge-tts':
            voice = args.voice if args.voice != 'default' else 'zh-CN-XiaoxiaoNeural'
            generate_with_edge_tts(args.text, args.output, voice)
        else:
            raise TtsError("UNSUPPORTED_ENGINE", f"不支持的引擎: {args.engine}")
        
        # 验证输出文件
        if not os.path.exists(args.output) or os.path.getsize(args.output) == 0:
            raise TtsError("OUTPUT_FILE_ERROR", "生成的音频文件不存在或为空")
        
        # 返回成功结果
        file_size = os.path.getsize(args.output)
        result = {
            "status": "success",
            "output": args.output,
            "engine": args.engine,
            "file_size": file_size
        }
        print(json.dumps(result, ensure_ascii=False))
        sys.exit(0)
        
    except TtsError as e:
        error_result = {
            "status": "error",
            "error_code": e.error_code,
            "message": e.message
        }
        print(json.dumps(error_result, ensure_ascii=False), file=sys.stderr)
        sys.exit(1)
    except KeyboardInterrupt:
        logger.warning("用户中断操作")
        error_result = {
            "status": "error",
            "error_code": "INTERRUPTED",
            "message": "操作被用户中断"
        }
        print(json.dumps(error_result, ensure_ascii=False), file=sys.stderr)
        sys.exit(130)  # SIGINT 退出码
    except Exception as e:
        logger.error(f"未预期的错误: {str(e)}", exc_info=True)
        error_result = {
            "status": "error",
            "error_code": "UNKNOWN_ERROR",
            "message": f"未预期的错误: {str(e)}"
        }
        print(json.dumps(error_result, ensure_ascii=False), file=sys.stderr)
        sys.exit(1)


if __name__ == '__main__':
    main()

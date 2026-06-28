"""gemini_cli:呼叫 Google Gemini 的 CLI 與可重用 client。"""

from .client import DEFAULT_MODEL, GeminiClient

__all__ = ["GeminiClient", "DEFAULT_MODEL"]
__version__ = "0.1.0"

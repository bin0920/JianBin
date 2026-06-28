"""可被 import 的 Gemini 呼叫封裝。

這個模組刻意與 CLI 介面分離,方便之後在其他程式裡直接調用:

    from gemini_cli import GeminiClient

    client = GeminiClient(model="gemini-2.5-flash")
    print(client.generate("你好"))
"""

from __future__ import annotations

import os
from typing import Iterator, Optional

from google import genai
from google.genai import types

DEFAULT_MODEL = "gemini-2.5-flash"


class GeminiClient:
    """對 google-genai SDK 的薄封裝,集中處理金鑰與生成參數。"""

    def __init__(
        self,
        api_key: Optional[str] = None,
        model: str = DEFAULT_MODEL,
    ) -> None:
        api_key = api_key or os.environ.get("GEMINI_API_KEY")
        if not api_key:
            raise ValueError(
                "找不到 API key:請設定環境變數 GEMINI_API_KEY,"
                "或在建立 GeminiClient 時傳入 api_key。"
            )
        self._client = genai.Client(api_key=api_key)
        self.model = model

    def _build_config(
        self,
        *,
        system_instruction: Optional[str] = None,
        temperature: Optional[float] = None,
        max_output_tokens: Optional[int] = None,
        top_p: Optional[float] = None,
        top_k: Optional[int] = None,
    ) -> Optional[types.GenerateContentConfig]:
        # 只把有指定的參數塞進去,其餘交給模型預設值。
        kwargs = {
            "system_instruction": system_instruction,
            "temperature": temperature,
            "max_output_tokens": max_output_tokens,
            "top_p": top_p,
            "top_k": top_k,
        }
        kwargs = {k: v for k, v in kwargs.items() if v is not None}
        if not kwargs:
            return None
        return types.GenerateContentConfig(**kwargs)

    def generate(
        self,
        prompt: str,
        *,
        model: Optional[str] = None,
        system_instruction: Optional[str] = None,
        temperature: Optional[float] = None,
        max_output_tokens: Optional[int] = None,
        top_p: Optional[float] = None,
        top_k: Optional[int] = None,
    ) -> str:
        """送出單次 prompt,回傳完整文字回覆。"""
        config = self._build_config(
            system_instruction=system_instruction,
            temperature=temperature,
            max_output_tokens=max_output_tokens,
            top_p=top_p,
            top_k=top_k,
        )
        response = self._client.models.generate_content(
            model=model or self.model,
            contents=prompt,
            config=config,
        )
        return response.text or ""

    def stream(
        self,
        prompt: str,
        *,
        model: Optional[str] = None,
        system_instruction: Optional[str] = None,
        temperature: Optional[float] = None,
        max_output_tokens: Optional[int] = None,
        top_p: Optional[float] = None,
        top_k: Optional[int] = None,
    ) -> Iterator[str]:
        """串流版本:逐塊 yield 回覆文字。"""
        config = self._build_config(
            system_instruction=system_instruction,
            temperature=temperature,
            max_output_tokens=max_output_tokens,
            top_p=top_p,
            top_k=top_k,
        )
        for chunk in self._client.models.generate_content_stream(
            model=model or self.model,
            contents=prompt,
            config=config,
        ):
            if chunk.text:
                yield chunk.text

    def list_models(self) -> list[str]:
        """列出帳號可用、且支援 generateContent 的模型名稱。"""
        names = []
        for m in self._client.models.list():
            actions = getattr(m, "supported_actions", None) or []
            if not actions or "generateContent" in actions:
                names.append(m.name)
        return names

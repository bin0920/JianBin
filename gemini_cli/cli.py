"""Gemini CLI 命令列介面。

用法範例:
    jianbin "用一句話解釋量子糾纏"
    jianbin -m gemini-2.5-pro -t 0.2 "寫一個 Python 快速排序"
    echo "翻譯成英文:你好" | jianbin
    jianbin --system "你是資深工程師" --stream "如何設計 REST API?"
    jianbin --list-models
"""

from __future__ import annotations

import argparse
import sys

from .client import DEFAULT_MODEL, GeminiClient


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="jianbin",
        description="呼叫 Google Gemini 的命令列工具。",
        formatter_class=argparse.RawDescriptionHelpFormatter,
    )
    parser.add_argument(
        "prompt",
        nargs="?",
        help="要送給 Gemini 的提示詞;若省略則從 stdin 讀取。",
    )
    parser.add_argument(
        "-m", "--model", default=DEFAULT_MODEL,
        help=f"使用的模型(預設:{DEFAULT_MODEL})。",
    )
    parser.add_argument(
        "-s", "--system",
        help="system instruction(系統指令)。",
    )
    parser.add_argument(
        "-t", "--temperature", type=float,
        help="取樣溫度,0~2,越高越發散。",
    )
    parser.add_argument(
        "--max-tokens", type=int, dest="max_tokens",
        help="回覆的最大 token 數。",
    )
    parser.add_argument(
        "--top-p", type=float, dest="top_p",
        help="nucleus sampling 的 top-p 值。",
    )
    parser.add_argument(
        "--top-k", type=int, dest="top_k",
        help="top-k 取樣值。",
    )
    parser.add_argument(
        "--stream", action="store_true",
        help="串流輸出,逐字即時顯示。",
    )
    parser.add_argument(
        "--api-key", dest="api_key",
        help="覆寫 GEMINI_API_KEY 環境變數。",
    )
    parser.add_argument(
        "--list-models", action="store_true", dest="list_models",
        help="列出可用模型後結束。",
    )
    return parser


def _read_prompt(args: argparse.Namespace) -> str:
    if args.prompt is not None:
        return args.prompt
    if not sys.stdin.isatty():
        return sys.stdin.read()
    return ""


def _run(argv: list[str] | None) -> int:
    args = build_parser().parse_args(argv)

    try:
        client = GeminiClient(api_key=args.api_key, model=args.model)
    except ValueError as exc:
        print(f"錯誤:{exc}", file=sys.stderr)
        return 2

    if args.list_models:
        for name in client.list_models():
            print(name)
        return 0

    prompt = _read_prompt(args).strip()
    if not prompt:
        print("錯誤:沒有提供提示詞。用 jianbin \"你的問題\" 或從 stdin 輸入。",
              file=sys.stderr)
        return 2

    gen_kwargs = dict(
        system_instruction=args.system,
        temperature=args.temperature,
        max_output_tokens=args.max_tokens,
        top_p=args.top_p,
        top_k=args.top_k,
    )

    try:
        if args.stream:
            for chunk in client.stream(prompt, **gen_kwargs):
                print(chunk, end="", flush=True)
            print()
        else:
            print(client.generate(prompt, **gen_kwargs))
    except KeyboardInterrupt:
        print("\n已中斷。", file=sys.stderr)
        return 130
    except Exception as exc:  # noqa: BLE001 - CLI 邊界統一回報錯誤
        print(f"呼叫 Gemini 失敗:{exc}", file=sys.stderr)
        return 1

    return 0


def main(argv: list[str] | None = None) -> int:
    try:
        return _run(argv)
    except BrokenPipeError:
        # 下游管線(如 head)提早關閉時安靜結束。
        try:
            sys.stdout.close()
        except Exception:  # noqa: BLE001
            pass
        return 0


if __name__ == "__main__":
    raise SystemExit(main())

# JianBin

呼叫 Google Gemini 的命令列工具(CLI),核心邏輯封裝成可重用的 `GeminiClient`,方便後續在其他程式裡直接調用。

## 安裝

```bash
python -m venv .venv
source .venv/bin/activate
pip install -e .          # 或 pip install -r requirements.txt
```

## 設定 API key

```bash
export GEMINI_API_KEY="你的金鑰"
```

也可以在命令列用 `--api-key` 覆寫。

## CLI 用法

```bash
# 單次問答
jianbin "用一句話解釋量子糾纏"

# 指定模型與參數
jianbin -m gemini-2.5-pro -t 0.2 --max-tokens 1024 "寫一個 Python 快速排序"

# 加上 system instruction
jianbin --system "你是資深後端工程師" "如何設計 REST API?"

# 串流輸出(逐字即時顯示)
jianbin --stream "寫一首關於海的短詩"

# 從 stdin 讀取
echo "翻譯成英文:你好" | jianbin

# 列出可用模型
jianbin --list-models
```

也可以不安裝、直接用模組執行:

```bash
python -m gemini_cli "你好"
```

### 參數

| 參數 | 說明 |
| --- | --- |
| `-m, --model` | 使用的模型(預設 `gemini-2.5-flash`) |
| `-s, --system` | system instruction(系統指令) |
| `-t, --temperature` | 取樣溫度 0~2 |
| `--max-tokens` | 回覆最大 token 數 |
| `--top-p` / `--top-k` | 取樣參數 |
| `--stream` | 串流輸出 |
| `--api-key` | 覆寫 `GEMINI_API_KEY` |
| `--list-models` | 列出可用模型 |

## 在程式中調用

```python
from gemini_cli import GeminiClient

client = GeminiClient(model="gemini-2.5-flash")

# 一次性回覆
text = client.generate("你好", temperature=0.7)
print(text)

# 串流
for chunk in client.stream("講個笑話"):
    print(chunk, end="", flush=True)
```

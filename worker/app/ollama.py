"""Goi Ollama tren may ban (SRS H7). Chi dung thu vien chuan cua Python, nen khong them goi nao phai ghim ma bam."""
import http.client
import json
import os
from dataclasses import dataclass
from urllib.parse import urlsplit

OLLAMA = urlsplit(os.environ.get("OLLAMA_URL") or "http://127.0.0.1:11434")
MODEL = os.environ.get("AI_MODEL") or "qwen3:4b-instruct"
NUM_CTX = 4096  # moi loi goi phai cung num_ctx, khac di thi Ollama nap lai mo hinh
EMBED_MODEL = "bge-m3"
EMBED_NUM_CTX = 1024  # doan dai nhat Java gui la 1.000 ky tu
CONNECT_SECONDS = 3  # Windows khong tra loi cong dang dong, nen AI nghi thi phai tu bo cuoc som


class OllamaError(Exception):
    """status: ma HTTP worker tra cho Java. 503: AI dang nghi. 504: qua gio. 502: Ollama bao loi."""

    def __init__(self, status: int, detail: str):
        super().__init__(detail)
        self.status = status


@dataclass
class Reply:
    text: str
    tokens_in: int
    tokens_out: int


def chat(messages: list[dict], limit: int, timeout: float, schema: dict | None = None) -> Reply:
    """Mot loi goi mo hinh. limit: so token toi da. timeout: so giay cho cau tra loi. schema: khuon JSON, neu can."""
    reply = _post("/api/chat", {
        "model": MODEL,
        "messages": messages,
        **({"format": schema} if schema else {}),
        "stream": False,
        "think": False,
        # Ngu canh qua dai thi bao loi. Mac dinh Ollama lang le bo phan dau, dung cho ghi luat.
        "truncate": False,
        "keep_alive": "1m",
        "options": {"num_ctx": NUM_CTX, "num_predict": limit, "temperature": 0},
    }, timeout)
    return Reply(reply["message"]["content"], reply.get("prompt_eval_count", 0), reply.get("eval_count", 0))


def embed(texts: list[str], timeout: float) -> list[list[float]]:
    """Vector cua tung doan chu. Chay bang CPU va nam san trong RAM, nen khong tranh card voi 4B hay voi game."""
    return _post("/api/embed", {
        "model": EMBED_MODEL,
        "input": texts,
        # Khac voi chat: bo bot phan cuoi cua mot doan qua dai thi vector van dung duoc, con bao loi thi hong ca me.
        "truncate": True,
        "keep_alive": -1,
        "options": {"num_ctx": EMBED_NUM_CTX, "num_gpu": 0},
    }, timeout)["embeddings"]


def _post(path: str, body: dict, timeout: float) -> dict:
    connection = http.client.HTTPConnection(OLLAMA.hostname, OLLAMA.port, timeout=CONNECT_SECONDS)
    try:
        connection.connect()
    except OSError as error:
        raise OllamaError(503, f"khong noi duoc Ollama ({type(error).__name__})") from error
    try:
        connection.sock.settimeout(timeout)
        connection.request("POST", path, json.dumps(body), {"Content-Type": "application/json"})
        response = connection.getresponse()
        reply = json.load(response)
    except TimeoutError as error:
        # Dong ket noi o finally thi Ollama ngung viet, tra card lai cho viec khac.
        raise OllamaError(504, f"Ollama khong xong trong {timeout:.0f} giay") from error
    except ConnectionError as error:
        # Duong ham SSH con mo ma Ollama da tat thi noi duoc roi bi ngat ngay.
        raise OllamaError(503, f"Ollama ngat ket noi ({type(error).__name__})") from error
    except (http.client.HTTPException, ValueError) as error:
        raise OllamaError(502, f"Ollama tra loi la ({type(error).__name__})") from error
    finally:
        connection.close()
    if response.status != 200:
        raise OllamaError(502, f"Ollama bao loi {response.status}: {reply.get('error')}")
    return reply

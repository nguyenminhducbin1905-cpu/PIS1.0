"""Ollama gia va Claude gia dung chung cho cac bai kiem cua worker. Khong bai kiem nao goi Claude that (SRS H9)."""
import json
import time
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from threading import Thread
from urllib.parse import urlsplit

from app import ollama


@contextmanager
def fake_ollama(monkeypatch, content, status=200, hold=None):
    """Tra content cho moi loi goi va ghi lai noi dung nhan duoc. hold: giu cau tra loi toi khi duoc tha.

    content la chu 4B viet, hoac cac vector khi worker goi /api/embed.
    """
    received = []

    class Handler(BaseHTTPRequestHandler):
        def do_POST(self):
            received.append((self.path, json.loads(self.rfile.read(int(self.headers["Content-Length"])))))
            if hold:
                hold.wait(5)
            reply = ({"embeddings": content} if self.path == "/api/embed"
                     else {"message": {"content": content}, "prompt_eval_count": 1166, "eval_count": 25})
            self.send_response(status)
            self.end_headers()
            self.wfile.write(json.dumps(reply if status == 200 else content).encode())

        def log_message(self, *args):
            pass

    server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
    Thread(target=server.serve_forever, args=(0.01,), daemon=True).start()
    monkeypatch.setattr(ollama, "OLLAMA", urlsplit("http://127.0.0.1:%d" % server.server_port))
    try:
        yield received
    finally:
        server.shutdown()
        server.server_close()


FAKE_KEY = "khoa-gia-cua-bai-kiem"


def claude_events(*texts, stop="end_turn", tokens_in=2000, tokens_out=1500):
    """Cac su kien Claude gui khi nghi mot luc roi viet texts, theo dung khuon Messages API."""
    usage = {"input_tokens": tokens_in, "output_tokens": 1}
    yield {"type": "message_start", "message": {
        "id": "msg_gia", "type": "message", "role": "assistant", "model": "claude-gia", "content": [],
        "stop_reason": None, "stop_sequence": None, "usage": usage}}
    thinking = {"type": "thinking", "thinking": "", "signature": ""}
    yield {"type": "content_block_start", "index": 0, "content_block": thinking}
    yield {"type": "content_block_delta", "index": 0, "delta": {"type": "thinking_delta", "thinking": "dieu dang nghi"}}
    yield {"type": "content_block_delta", "index": 0, "delta": {"type": "signature_delta", "signature": "chu-ky"}}
    yield {"type": "content_block_stop", "index": 0}
    if texts:
        yield {"type": "content_block_start", "index": 1, "content_block": {"type": "text", "text": ""}}
        for text in texts:
            yield {"type": "content_block_delta", "index": 1, "delta": {"type": "text_delta", "text": text}}
        yield {"type": "content_block_stop", "index": 1}
    yield {"type": "message_delta", "delta": {"stop_reason": stop, "stop_sequence": None},
           "usage": {"output_tokens": tokens_out}}
    yield {"type": "message_stop"}


def claude_error(kind, message, code=None):
    details = {"details": {"error_code": code}} if code else {}
    return {"type": "error", "error": {"type": kind, "message": message, **details}}


@contextmanager
def fake_claude(monkeypatch, events=(), status=200, error=None, pause=0.0, ends_cleanly=True):
    """Gui lan luot events, moi cai cach nhau pause giay; status khac 200 thi tra error. Ghi lai moi loi goi nhan duoc.

    ends_cleanly=False: dut ket noi sau su kien cuoi, nhu khi mat mang giua chung.
    """
    received = []

    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def do_POST(self):
            body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
            received.append((self.path, dict(self.headers), body))
            self.close_connection = True
            self.send_response(status)
            if status != 200:
                reply = (error if isinstance(error, str) else json.dumps(error)).encode()
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(reply)))
                self.end_headers()
                self.wfile.write(reply)
                return
            self.send_header("Content-Type", "text/event-stream")
            self.send_header("Transfer-Encoding", "chunked")
            self.end_headers()
            try:
                for event in events:
                    line = "event: %s\ndata: %s\n\n" % (event["type"], json.dumps(event))
                    self.wfile.write(b"%x\r\n%s\r\n" % (len(line.encode()), line.encode()))
                    self.wfile.flush()
                    time.sleep(pause)
                if ends_cleanly:
                    self.wfile.write(b"0\r\n\r\n")
            except OSError:
                pass  # worker da tu ngat vi qua gio

        def log_message(self, *args):
            pass

    server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
    Thread(target=server.serve_forever, args=(0.01,), daemon=True).start()
    monkeypatch.setenv("ANTHROPIC_API_KEY", FAKE_KEY)
    monkeypatch.setenv("ANTHROPIC_BASE_URL", "http://127.0.0.1:%d" % server.server_port)
    monkeypatch.setenv("NO_PROXY", "127.0.0.1")
    try:
        yield received
    finally:
        server.shutdown()
        server.server_close()

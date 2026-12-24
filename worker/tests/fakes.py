"""Ollama gia dung chung cho cac bai kiem cua worker."""
import json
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

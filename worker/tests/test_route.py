"""POST /internal/route voi mot Ollama gia (SRS H1, H7): gui dung cai da do, moi kieu hong co ma rieng cho Java."""
import json
import socket
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from threading import Event, Thread
from urllib.parse import urlsplit

import pytest
from fastapi.testclient import TestClient

from app import ollama
from app.main import app

client = TestClient(app)
AGENDA = {"calls": [{"fn": "AGENDA", "project": "Nhà trọ"}, {"fn": "SEARCH", "keyword": "bác Sơn thu tiền ngày nào"}]}


@contextmanager
def fake_ollama(monkeypatch, content, status=200, hold=None):
    """Tra content cho moi loi goi va ghi lai noi dung nhan duoc. hold: giu cau tra loi toi khi duoc tha."""
    received = []

    class Handler(BaseHTTPRequestHandler):
        def do_POST(self):
            received.append((self.path, json.loads(self.rfile.read(int(self.headers["Content-Length"])))))
            if hold:
                hold.wait(5)
            reply = {"message": {"content": content}, "prompt_eval_count": 1166, "eval_count": 25}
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


def ask(question="tuần này nhà trọ có gì", projects=("Nhà trọ", "Khóa luận"), seconds=20.0):
    body = {"question": question, "projects": list(projects), "timeoutSeconds": seconds}
    return client.post("/internal/route", json=body)


def test_returns_the_slip_and_what_it_cost(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(AGENDA)):
        response = ask()
    assert response.status_code == 200
    assert response.json() == {
        "calls": [{"fn": "AGENDA", "project": "Nhà trọ", "keyword": None},
                  {"fn": "SEARCH", "project": None, "keyword": "bác Sơn thu tiền ngày nào"}],
        "model": "qwen3:4b-instruct", "tokensIn": 1166, "tokensOut": 25}


def test_asks_ollama_the_way_it_was_measured(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(AGENDA)) as received:
        ask()
    path, body = received[0]
    assert path == "/api/chat"
    assert body["model"] == "qwen3:4b-instruct"
    assert (body["stream"], body["think"], body["truncate"], body["keep_alive"]) == (False, False, False, "1m")
    assert body["options"] == {"num_ctx": 4096, "num_predict": 200, "temperature": 0}


def test_the_question_comes_last_and_the_projects_are_the_owners(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(AGENDA)) as received:
        ask()
    body = received[0][1]
    assert body["messages"][0]["role"] == "system"
    assert "Các dự án: Nhà trọ, Khóa luận" in body["messages"][0]["content"]
    assert body["messages"][-1] == {"role": "user", "content": "tuần này nhà trọ có gì"}
    calls = body["format"]["properties"]["calls"]
    assert (calls["minItems"], calls["maxItems"]) == (1, 2)
    shapes = [shape["properties"] for shape in calls["items"]["anyOf"]]
    choices = [fields["project"]["enum"] for fields in shapes if "project" in fields]
    assert choices == [["Nhà trọ", "Khóa luận", None]] * 2


@pytest.mark.parametrize(
    "content", ["", '{"calls": [{"fn": "AGEN', "Mình không rõ", '{"calls": [{"ham": "AGENDA"}]}', "[]"])
def test_a_reply_out_of_shape_becomes_an_empty_slip(monkeypatch, content):
    with fake_ollama(monkeypatch, content):
        response = ask()
    assert response.status_code == 200
    assert response.json()["calls"] == []


def test_503_when_ollama_is_off(monkeypatch):
    with socket.socket() as closed:  # giu cho mot cong nhung khong nghe
        closed.bind(("127.0.0.1", 0))
        monkeypatch.setattr(ollama, "OLLAMA", urlsplit("http://127.0.0.1:%d" % closed.getsockname()[1]))
        response = ask()
    assert response.status_code == 503


def test_503_when_the_tunnel_is_open_but_ollama_is_off(monkeypatch):
    with socket.create_server(("127.0.0.1", 0)) as tunnel:
        monkeypatch.setattr(ollama, "OLLAMA", urlsplit("http://127.0.0.1:%d" % tunnel.getsockname()[1]))
        Thread(target=lambda: tunnel.accept()[0].close(), daemon=True).start()
        response = ask()
    assert response.status_code == 503


def test_504_when_ollama_is_too_slow(monkeypatch):
    release = Event()
    with fake_ollama(monkeypatch, json.dumps(AGENDA), hold=release):
        response = ask(seconds=0.2)
        release.set()
    assert response.status_code == 504


def test_502_with_the_reason_when_ollama_reports_an_error(monkeypatch):
    with fake_ollama(monkeypatch, {"error": "model 'qwen3:4b-instruct' not found"}, status=404):
        response = ask()
    assert response.status_code == 502
    assert "not found" in response.json()["detail"]


def test_422_without_a_time_limit():
    assert client.post("/internal/route", json={"question": "a", "projects": []}).status_code == 422

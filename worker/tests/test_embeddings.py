"""POST /internal/embeddings (SRS H5, H7): bge-m3 chay bang CPU va nam san trong RAM."""
import socket
from urllib.parse import urlsplit

from fakes import fake_ollama
from fastapi.testclient import TestClient

from app import ollama
from app.main import app

client = TestClient(app)


def embed(*texts):
    return client.post("/internal/embeddings", json={"texts": list(texts), "timeoutSeconds": 20.0})


def test_one_vector_for_each_text_in_order(monkeypatch):
    with fake_ollama(monkeypatch, [[0.1, 0.2], [0.3, 0.4]]) as received:
        response = embed("một", "hai")
    assert response.json() == {"vectors": [[0.1, 0.2], [0.3, 0.4]]}
    path, body = received[0]
    assert path == "/api/embed"
    assert body["model"] == "bge-m3"
    assert body["input"] == ["một", "hai"]


def test_it_never_competes_for_the_graphics_card(monkeypatch):
    with fake_ollama(monkeypatch, [[0.1]]) as received:
        embed("một")
    body = received[0][1]
    assert body["options"] == {"num_ctx": 1024, "num_gpu": 0}
    assert body["keep_alive"] == -1
    assert body["truncate"] is True  # mot doan qua dai khong duoc lam hong ca me


def test_503_when_ollama_is_off(monkeypatch):
    with socket.socket() as closed:  # giu cho mot cong nhung khong nghe
        closed.bind(("127.0.0.1", 0))
        monkeypatch.setattr(ollama, "OLLAMA", urlsplit("http://127.0.0.1:%d" % closed.getsockname()[1]))
        assert embed("một").status_code == 503


def test_422_without_any_text():
    assert embed().status_code == 422

"""POST /internal/answer (SRS H6): 4B chi thay cac doan Java dua, va viet thang cau tra loi."""
from fakes import fake_ollama
from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)
PASSAGES = ["Bác Sơn thu tiền nhà ngày 5.", "Cô Hạnh nhận bài qua email."]
UNKNOWN = "Không biết: PIS chưa có dữ liệu này"


def ask(question="cô Hạnh nhận bài kiểu gì", passages=PASSAGES, seconds=20.0):
    body = {"question": question, "passages": list(passages), "today": "Thứ Tư, 16/12/2026", "timeoutSeconds": seconds}
    return client.post("/internal/answer", json=body)


def test_returns_what_the_model_wrote_and_what_it_cost(monkeypatch):
    with fake_ollama(monkeypatch, "Qua email."):
        response = ask()
    assert response.status_code == 200
    assert response.json() == {"answer": "Qua email.", "model": "qwen3:4b-instruct", "tokensIn": 1166, "tokensOut": 25}


def test_the_model_sees_only_the_day_the_numbered_passages_and_the_question(monkeypatch):
    with fake_ollama(monkeypatch, "Qua email.") as received:
        ask()
    path, body = received[0]
    assert path == "/api/chat"
    assert body["messages"][0]["role"] == "system"
    assert body["messages"][-1] == {"role": "user", "content": (
        "Hôm nay: Thứ Tư, 16/12/2026\n\n"
        "Các đoạn:\n1. Bác Sơn thu tiền nhà ngày 5.\n2. Cô Hạnh nhận bài qua email.\n\n"
        "Câu hỏi: cô Hạnh nhận bài kiểu gì")}
    assert body["options"] == {"num_ctx": 4096, "num_predict": 300, "temperature": 0}


def test_it_writes_freely_instead_of_filling_a_form(monkeypatch):
    with fake_ollama(monkeypatch, "Qua email.") as received:
        ask()
    assert "format" not in received[0][1]


def test_the_examples_show_both_an_answer_and_the_refusal_java_knows(monkeypatch):
    with fake_ollama(monkeypatch, "Qua email.") as received:
        ask()
    messages = received[0][1]["messages"]
    shown = [said["content"] for said in messages if said["role"] == "assistant"]
    assert shown.count(UNKNOWN) == 2 and len(shown) == 5
    assert UNKNOWN in messages[0]["content"]


def test_422_without_any_passage():
    assert ask(passages=[]).status_code == 422

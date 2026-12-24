"""POST /internal/answer (SRS H6): 4B chi thay cac doan Java dua, chon doan truoc roi moi viet."""
import json

import pytest
from fakes import fake_ollama
from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)
PASSAGES = ["Bác Sơn thu tiền nhà ngày 5.", "Cô Hạnh nhận bài qua email."]
WRITTEN = {"used": [2], "answer": "Qua email."}


def ask(question="cô Hạnh nhận bài kiểu gì", passages=PASSAGES, seconds=20.0):
    body = {"question": question, "passages": list(passages), "today": "Thứ Tư, 16/12/2026", "timeoutSeconds": seconds}
    return client.post("/internal/answer", json=body)


def test_returns_the_answer_and_the_passages_it_rests_on(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(WRITTEN)):
        response = ask()
    assert response.status_code == 200
    assert response.json() == {**WRITTEN, "model": "qwen3:4b-instruct", "tokensIn": 1166, "tokensOut": 25}


def test_the_model_sees_only_the_day_the_numbered_passages_and_the_question(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(WRITTEN)) as received:
        ask()
    path, body = received[0]
    assert path == "/api/chat"
    assert body["messages"][0]["role"] == "system"
    assert body["messages"][-1] == {"role": "user", "content": (
        "Hôm nay: Thứ Tư, 16/12/2026\n\n"
        "Các đoạn:\n1. Bác Sơn thu tiền nhà ngày 5.\n2. Cô Hạnh nhận bài qua email.\n\n"
        "Câu hỏi: cô Hạnh nhận bài kiểu gì")}
    assert body["options"] == {"num_ctx": 4096, "num_predict": 300, "temperature": 0}


def test_it_can_only_point_at_passages_it_was_given(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(WRITTEN)) as received:
        ask()
    fields = received[0][1]["format"]["properties"]
    assert [*fields] == ["used", "answer"]  # chon doan truoc, viet sau
    assert fields["used"] == {"type": "array", "items": {"enum": [1, 2]}, "maxItems": 2}


def test_the_examples_show_both_an_answer_and_a_refusal(monkeypatch):
    with fake_ollama(monkeypatch, json.dumps(WRITTEN)) as received:
        ask()
    shown = [json.loads(said["content"]) for said in received[0][1]["messages"] if said["role"] == "assistant"]
    assert {bool(example["used"]) for example in shown} == {True, False}
    assert all(bool(example["used"]) == bool(example["answer"]) for example in shown)


@pytest.mark.parametrize("content", ["", '{"used": [1], "answer": "Cô Hạnh nh', "Qua email."])
def test_a_reply_cut_short_is_a_failure_not_a_refusal(monkeypatch, content):
    with fake_ollama(monkeypatch, content):
        assert ask().status_code == 502


def test_422_without_any_passage():
    assert ask(passages=[]).status_code == 422

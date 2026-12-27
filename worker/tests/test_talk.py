"""POST /internal/talk (SRS QG6): 4B xep loai tin roi moi dap; worker chi doc lai ba dong, Java quyet dinh lam gi."""
import json

import pytest
from fakes import fake_ollama
from fastapi.testclient import TestClient

from app import ollama, prompt, talk
from app.main import app

client = TestClient(app)
WRITTEN = "Nghĩ: Cậu than mệt.\nLoại: TÂM SỰ\nTrả lời: Cậu nghỉ một lát đi. Việc để đó đã."
NOW = "20:15, Thứ Tư, 16/12/2026"


def ask(message="hôm nay mệt ghê", accented=None, turns=(), seconds=20.0):
    body = {"message": message, "accented": accented, "turns": list(turns), "now": NOW, "timeoutSeconds": seconds}
    return client.post("/internal/talk", json=body)


def test_returns_the_kind_the_reply_and_what_it_cost(monkeypatch):
    with fake_ollama(monkeypatch, WRITTEN):
        response = ask()
    assert response.status_code == 200
    assert response.json() == {"kind": "TALK", "reply": "Cậu nghỉ một lát đi. Việc để đó đã.", "model": "qwen3.5:4b",
                               "tokensIn": 1166, "tokensOut": 25}


def test_the_model_sees_only_the_message_when_nothing_was_said_before(monkeypatch):
    with fake_ollama(monkeypatch, WRITTEN) as received:
        ask()
    path, body = received[0]
    assert path == "/api/chat"
    assert body["messages"][-1] == {
        "role": "user", "content": "Lượt thật\nBây giờ: 20:15, Thứ Tư, 16/12/2026\n\nCậu chủ nhắn: hôm nay mệt ghê"}
    assert body["options"] == {"num_ctx": 4096, "num_predict": 300, "temperature": 0}
    assert "format" not in body


def test_the_last_turns_come_before_the_message_and_the_restatement_after(monkeypatch):
    turns = [{"owner": "chào", "pis": "Chào buổi tối, cậu chủ."}, {"owner": "met qua", "pis": "Cậu nghỉ đi."}]
    with fake_ollama(monkeypatch, WRITTEN) as received:
        ask("chua het viec", accented="Chưa hết việc.", turns=turns)
    assert received[0][1]["messages"][-1]["content"] == (
        "Lượt thật\nBây giờ: 20:15, Thứ Tư, 16/12/2026\n\n"
        "Vừa nói với nhau:\nCậu chủ: chào\nPIS: Chào buổi tối, cậu chủ.\nCậu chủ: met qua\nPIS: Cậu nghỉ đi.\n\n"
        "Cậu chủ nhắn: chua het viec\n(viết có dấu: Chưa hết việc.)")


def test_the_examples_carry_another_label(monkeypatch):
    """Khong co nhan rieng thi 4B coi chuyen trong luot mau la chuyen cua chu, roi ke lai (experiment/README.md)."""
    with fake_ollama(monkeypatch, WRITTEN) as received:
        ask()
    asked = [said["content"] for said in received[0][1]["messages"] if said["role"] == "user"]
    assert len(asked) == 21 and all(said.startswith("Lượt mẫu\n") for said in asked[:-1])
    assert asked[-1].startswith("Lượt thật\n")


def test_every_example_follows_the_shape_and_all_kinds_are_shown():
    examples = [talk.read(shown) for _, shown in talk.EXAMPLES]
    assert {said.kind for said in examples} == set(talk.KINDS.values())
    for said, shown in zip(examples, json.loads(prompt.text("talk_examples.json")), strict=True):
        assert (said.reply == "-") == (said.kind in ("REQUEST", "UNKNOWN")), shown["message"]
        assert shown["think"], shown["message"]


@pytest.mark.parametrize("written, kind, reply", [
    ("Nghĩ: a\n\nLoại: HỎI CHUNG \n\nTrả lời: Một.\n\nHai.\n", "GENERAL", "Một.\n\nHai."),
    ("Nghĩ: a\nLoại: NHỜ LÀM\nTrả lời: -", "REQUEST", "-"),
    ("Nghĩ: a\nLoại: KHÔNG BIẾT\nTrả lời: -", "UNKNOWN", "-"),
    ("Nghĩ: a\nLoại: CHÀO HỎI\nTrả lời: Chào cậu.", "UNKNOWN", ""),
    ("Loại: TÂM SỰ\nTrả lời: Chào cậu.", "UNKNOWN", ""),
    ("Chào cậu chủ!", "UNKNOWN", ""),
    ("", "UNKNOWN", ""),
])
def test_anything_out_of_shape_means_it_does_not_know(written, kind, reply):
    assert talk.read(written) == talk.Talk(kind, reply)


@pytest.mark.parametrize("written, reply", [
    ("Cậu nghỉ đi. Mai rồi làm tiếp, đừng", "Cậu nghỉ đi."),
    ("Cậu nghỉ đi.", "Cậu nghỉ đi."),
    ("Cậu nghỉ đi mai rồi", ""),
])
def test_a_reply_cut_by_the_limit_ends_at_a_whole_sentence(written, reply):
    assert talk.read("Nghĩ: a\nLoại: TÂM SỰ\nTrả lời: " + written, cut=True).reply == reply


def test_a_reply_that_used_up_the_limit_counts_as_cut(monkeypatch):
    monkeypatch.setattr(ollama, "chat", lambda *_: ollama.Reply(WRITTEN + " Mai rồi", 1166, talk.LONGEST_TALK))
    assert talk.answer("mệt", [], NOW, None, 5.0)[0].reply == "Cậu nghỉ một lát đi. Việc để đó đã."


def test_422_without_the_turns():
    assert client.post("/internal/talk", json={"message": "a", "now": NOW, "timeoutSeconds": 1}).status_code == 422

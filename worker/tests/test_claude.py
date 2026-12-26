"""POST /internal/claude voi mot Claude gia (SRS H9): gui dung mot lan dung ban da duyet, moi kieu hong co ma rieng."""
import logging
import time
from itertools import chain, repeat

import pytest
from fakes import FAKE_KEY, claude_error, claude_events, fake_claude
from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)
CONTENT = "Hôm nay: Thứ Bảy, 26/12/2026.\n\nViệc chưa xong:\n- Viết chương 3\n\nNên làm gì trước?"


def ask(content=CONTENT, seconds=20.0):
    body = {"content": content, "model": "claude-gia", "maxTokens": 8000, "timeoutSeconds": seconds}
    return client.post("/internal/claude", json=body)


def failure(response):
    assert response.status_code == 200
    reply = response.json()
    assert (reply["answer"], reply["tokensIn"], reply["tokensOut"]) == ("", 0, 0)
    return reply["failure"], reply["detail"]


def test_returns_the_answer_without_the_thinking_and_what_it_cost(monkeypatch):
    with fake_claude(monkeypatch, claude_events("Làm chương 3 ", "trước.")):
        response = ask()
    assert response.status_code == 200
    assert response.json() == {"answer": "Làm chương 3 trước.", "answerCut": False, "tokensIn": 2000,
                               "tokensOut": 1500, "failure": None, "detail": None}


def test_claude_sees_exactly_the_approved_text(monkeypatch):
    """Khong loi nhac he thong, khong cong cu: dung cach da do o buoc 3, va dung nhung gi chu da xem."""
    with fake_claude(monkeypatch, claude_events("Được.")) as received:
        ask()
    path, headers, body = received[0]
    assert path == "/v1/messages"
    assert body == {"model": "claude-gia", "max_tokens": 8000, "stream": True,
                    "messages": [{"role": "user", "content": CONTENT}]}
    assert FAKE_KEY in " ".join(headers.values())


def test_an_answer_cut_by_the_limit_says_so(monkeypatch):
    with fake_claude(monkeypatch, claude_events("Đang viết dở", stop="max_tokens")):
        reply = ask().json()
    assert (reply["answer"], reply["answerCut"]) == ("Đang viết dở", True)


def test_when_claude_only_thought_the_cost_is_still_reported(monkeypatch):
    with fake_claude(monkeypatch, claude_events(stop="max_tokens", tokens_out=8000)):
        reply = ask().json()
    assert (reply["answer"], reply["failure"], reply["tokensOut"]) == ("", None, 8000)


@pytest.mark.parametrize("key", [None, ""])
def test_without_a_key_nothing_is_sent(monkeypatch, key):
    with fake_claude(monkeypatch, claude_events("Không được tới đây")) as received:
        monkeypatch.delenv("ANTHROPIC_API_KEY") if key is None else monkeypatch.setenv("ANTHROPIC_API_KEY", key)
        assert failure(ask()) == ("KEY", None)
    assert received == []


@pytest.mark.parametrize(("status", "error", "expected"), [
    (400, claude_error("invalid_request_error", "Your credit balance is too low"), "REJECTED"),
    (401, claude_error("authentication_error", "invalid x-api-key"), "KEY"),
    (402, claude_error("billing_error", "billing problem"), "REJECTED"),
    (403, claude_error("permission_error", "no access"), "KEY"),
    (404, claude_error("not_found_error", "model: claude-gia"), "REJECTED"),
    (413, claude_error("invalid_request_error", "too large"), "REJECTED"),
    (429, claude_error("rate_limit_error", "slow down"), "BUSY"),
    (429, claude_error("rate_limit_error", "limit reached", "enforced_spend_limit_reached"), "REJECTED"),
    (500, claude_error("api_error", "internal"), "BUSY"),
    (529, claude_error("overloaded_error", "Overloaded"), "BUSY"),
])
def test_every_refusal_has_a_reason_and_is_never_retried(monkeypatch, status, error, expected):
    with fake_claude(monkeypatch, status=status, error=error) as received:
        assert failure(ask()) == (expected, error["error"]["message"])
    assert len(received) == 1


def test_an_error_page_that_is_not_json(monkeypatch):
    with fake_claude(monkeypatch, status=502, error="<html>Bad gateway</html>") as received:
        assert failure(ask())[0] == "BUSY"
    assert len(received) == 1


def test_overloaded_halfway(monkeypatch):
    started = list(claude_events("Đang viết"))[:3]
    with fake_claude(monkeypatch, [*started, claude_error("overloaded_error", "Overloaded")]) as received:
        assert failure(ask()) == ("BUSY", "Overloaded")
    assert len(received) == 1


def test_no_road_to_claude(monkeypatch):
    with fake_claude(monkeypatch):
        pass  # server gia vua tat, con dia chi cua no thi van con
    monkeypatch.setenv("ANTHROPIC_API_KEY", FAKE_KEY)
    assert failure(ask()) == ("OFFLINE", None)


def test_the_line_drops_halfway(monkeypatch):
    """Claude da bat dau tra loi thi co the da tinh tien, nen khong duoc bao la chua gui duoc."""
    with fake_claude(monkeypatch, list(claude_events("Đang viết"))[:6], ends_cleanly=False) as received:
        assert failure(ask()) == ("LOST", None)
    assert len(received) == 1


@pytest.mark.parametrize("drip", [
    {"type": "ping"},
    {"type": "content_block_delta", "index": 0, "delta": {"type": "thinking_delta", "thinking": "…"}},
])
def test_the_time_limit_covers_the_whole_answer(monkeypatch, drip):
    """Claude van gui deu deu thi tung lan doc deu kip; phai tinh gio cho ca lan hoi."""
    endless = chain(list(claude_events())[:2], repeat(drip, 100))
    with fake_claude(monkeypatch, endless, pause=0.05) as received:
        started = time.monotonic()
        assert failure(ask(seconds=0.5)) == ("TIMEOUT", None)
        assert time.monotonic() - started < 2
    assert len(received) == 1


def test_neither_the_key_nor_the_content_reaches_the_log(monkeypatch, caplog):
    caplog.set_level(logging.DEBUG, logger="uvicorn.error")
    with fake_claude(monkeypatch, status=401, error=claude_error("authentication_error", "invalid x-api-key")):
        response = ask()
    assert "Claude khong tra loi: KEY" in caplog.text
    assert FAKE_KEY not in caplog.text + response.text
    assert "chương 3" not in caplog.text


def test_422_when_the_request_is_incomplete():
    assert client.post("/internal/claude", json={"content": "a", "model": "b", "timeoutSeconds": 1}).status_code == 422
    assert ask(content="").status_code == 422

"""Tro chuyen bang giong quan gia (SRS QG6): PIS da tra so ma khong thay gi thi 4B doc lai tin cua chu.

4B viet ba dong: nghi, loai, tra loi. Java quyet dinh lam gi voi tung loai, va chi hien cau tra loi cua hai loai dau. Bat
no dien JSON thi nhanh hon mot chut nhung xep loai kem hon va hay chep nguyen cau mau (experiment/README.md).

Luot mau va luot that mang nhan rieng. Khong co nhan thi 4B coi chuyen trong luot mau la chuyen cua chu, roi ke lai.

Chi dung thu vien chuan cua Python, vi experiment/talk.py goi thang file nay khi do: cai duoc do la cai PIS dang chay.
"""
import json
import re
from dataclasses import dataclass

from app import ollama, prompt

LONGEST_TALK = 300  # token, tinh ca hai dong dau
KINDS = {"TÂM SỰ": "TALK", "HỎI CHUNG": "GENERAL", "NHỜ LÀM": "REQUEST", "KHÔNG BIẾT": "UNKNOWN"}
WRITTEN = re.compile(r"\s*Nghĩ: *(?P<think>.*)\n+Loại: *(?P<kind>.*)\n+Trả lời: *(?P<reply>[\s\S]*)")
SENTENCE_END = re.compile(r"[\s\S]*[.!?…\"”)]")


@dataclass
class Turn:
    """Mot luot da noi: chu noi gi, PIS dap gi."""

    owner: str
    pis: str


@dataclass
class Talk:
    """kind la mot trong bon loai cua KINDS. reply chi co nghia voi TALK va GENERAL."""

    kind: str
    reply: str


def said(label: str, message: str, turns: list[Turn], now: str, accented: str | None) -> str:
    """accented: ban co dau ma phieu da viet lai, chi co khi chu nhan khong dau."""
    past = "".join(f"Cậu chủ: {turn.owner}\nPIS: {turn.pis}\n" for turn in turns)
    return (f"{label}\nBây giờ: {now}\n\n" + (f"Vừa nói với nhau:\n{past}\n" if past else "")
            + f"Cậu chủ nhắn: {message}" + (f"\n(viết có dấu: {accented})" if accented else ""))


SYSTEM = prompt.text("talk.txt")
EXAMPLES = [(said("Lượt mẫu", shown["message"], [Turn(**turn) for turn in shown.get("turns", [])], shown["now"],
                  shown.get("accented")),
             f"Nghĩ: {shown['think']}\nLoại: {shown['kind']}\nTrả lời: {shown['reply']}")
            for shown in json.loads(prompt.text("talk_examples.json"))]


def messages(message: str, turns: list[Turn], now: str, accented: str | None = None) -> list[dict]:
    return prompt.messages(SYSTEM, EXAMPLES, said("Lượt thật", message, turns, now, accented))


def read(written: str, cut: bool = False) -> Talk:
    """Sai khuon hoac loai la thi coi nhu khong biet: Java giu nguyen cau tra loi cu. cut: het token, bo cau do dang."""
    lines = WRITTEN.fullmatch(written)
    kind = KINDS.get(lines["kind"].strip()) if lines else None
    if kind is None:
        return Talk("UNKNOWN", "")
    reply = lines["reply"].strip()
    if cut:
        whole = SENTENCE_END.match(reply)
        reply = whole[0] if whole else ""
    return Talk(kind, reply)


def answer(message: str, turns: list[Turn], now: str, accented: str | None, timeout: float) -> tuple[Talk, ollama.Reply]:
    reply = ollama.chat(messages(message, turns, now, accented), LONGEST_TALK, timeout)
    return read(reply.text, reply.tokens_out >= LONGEST_TALK), reply

"""Tra loi mot cau hoi bang cac doan Java da tim duoc (SRS H6). Java chon tim o dau va dua doan nao toi day.

4B viet thang cau tra loi. Da thu bat no dien JSON, chon so cua doan truoc roi moi viet: tren cau luyen no bo trong qua
nua so cau du doan can tim nam ngay do (experiment/README.md). Cau tra loi dua vao doan nao thi Java tu doi chieu.

Chi dung thu vien chuan cua Python, vi experiment/rag.py goi thang file nay khi do: cai duoc do la cai PIS dang chay.
"""
import json

from app import ollama, prompt

LONGEST_ANSWER = 300  # token
EXAMPLE_DAY = "Thứ Hai, 04/05/2026"  # "hom nay" cua cac vi du


def asked(question: str, passages: list[str], today: str) -> str:
    numbered = "\n".join(f"{number}. {passage}" for number, passage in enumerate(passages, 1))
    return f"Hôm nay: {today}\n\nCác đoạn:\n{numbered}\n\nCâu hỏi: {question}"


SYSTEM = prompt.text("answer.txt")
EXAMPLES = [(asked(shown["question"], shown["passages"], EXAMPLE_DAY), shown["answer"])
            for shown in json.loads(prompt.text("answer_examples.json"))]


def write(question: str, passages: list[str], today: str, timeout: float) -> ollama.Reply:
    return ollama.chat(prompt.messages(SYSTEM, EXAMPLES, asked(question, passages, today)), LONGEST_ANSWER, timeout)

"""Tra loi mot cau hoi bang cac doan Java da tim duoc (SRS H6). Java chon tim o dau va dua doan nao toi day.

4B viet mot dong nghi (can biet dieu gi, doan so may cho biet dieu do) roi moi viet cau tra loi; Java chi nhan cau tra
loi. Khong co dong nghi thi no hay noi khong biet khi cau hoi dung chu khac voi so tay, du doan can tim nam ngay do. Bat
no dien JSON thi con kem hon (experiment/README.md). Cau tra loi dua vao doan nao thi Java tu doi chieu.

Chi dung thu vien chuan cua Python, vi experiment/rag.py goi thang file nay khi do: cai duoc do la cai PIS dang chay.
"""
import dataclasses
import json

from app import ollama, prompt

LONGEST_ANSWER = 400  # token, tinh ca dong nghi
EXAMPLE_DAY = "Thứ Hai, 04/05/2026"  # "hom nay" cua cac vi du
THINKS, ANSWERS = "Nghĩ:", "Trả lời:"  # dau hai dong, answer.txt day 4B viet dung nhu vay


def asked(question: str, passages: list[str], today: str) -> str:
    numbered = "\n".join(f"{number}. {passage}" for number, passage in enumerate(passages, 1))
    return f"Hôm nay: {today}\n\nCác đoạn:\n{numbered}\n\nCâu hỏi: {question}"


SYSTEM = prompt.text("answer.txt")
EXAMPLES = [(asked(shown["question"], shown["passages"], EXAMPLE_DAY),
             f"{THINKS} {shown['think']}\n{ANSWERS} {shown['answer']}")
            for shown in json.loads(prompt.text("answer_examples.json"))]


def write(question: str, passages: list[str], today: str, timeout: float) -> ollama.Reply:
    messages = prompt.messages(SYSTEM, EXAMPLES, asked(question, passages, today))
    reply = ollama.chat(messages, LONGEST_ANSWER, timeout)
    _, reached, said = reply.text.rpartition(ANSWERS)
    if not reached or not said.strip():
        raise ollama.OllamaError(502, "4B chi viet dong nghi, khong viet cau tra loi")
    return dataclasses.replace(reply, text=said.strip())

"""Tra loi mot cau hoi bang cac doan Java da tim duoc (SRS H6). Java chon tim o dau va dua doan nao toi day.

4B chon doan truoc roi moi viet cau tra loi: nho vay Java biet cau tra loi dua vao doan nao de ghi nguon (BR-23), va
"khong doan nao co" la mot danh sach rong chu khong phai mot cau chu phai doan nghia.

Chi dung thu vien chuan cua Python, vi experiment/rag.py goi thang file nay khi do: cai duoc do la cai PIS dang chay.
"""
import json
from dataclasses import dataclass

from app import ollama, prompt

LONGEST_ANSWER = 300  # token
EXAMPLE_DAY = "Thứ Hai, 04/05/2026"  # "hom nay" cua cac vi du


@dataclass
class Answer:
    used: list[int]
    answer: str


def asked(question: str, passages: list[str], today: str) -> str:
    numbered = "\n".join(f"{number}. {passage}" for number, passage in enumerate(passages, 1))
    return f"Hôm nay: {today}\n\nCác đoạn:\n{numbered}\n\nCâu hỏi: {question}"


def schema(passages: int) -> dict:
    """Khuon cua cau tra loi: so cua doan chi duoc nam trong cac doan da dua."""
    used = {"type": "array", "items": {"enum": [*range(1, passages + 1)]}, "maxItems": passages}
    return {"type": "object", "properties": {"used": used, "answer": {"type": "string"}},
            "required": ["used", "answer"], "additionalProperties": False}


SYSTEM = prompt.text("answer.txt")
EXAMPLES = [(asked(shown["question"], shown["passages"], EXAMPLE_DAY),
             {"used": shown["used"], "answer": shown["answer"]})
            for shown in json.loads(prompt.text("answer_examples.json"))]


def write(question: str, passages: list[str], today: str, timeout: float) -> tuple[Answer, ollama.Reply]:
    messages = prompt.messages(SYSTEM, EXAMPLES, asked(question, passages, today))
    reply = ollama.chat(messages, schema(len(passages)), LONGEST_ANSWER, timeout)
    try:
        return Answer(**json.loads(reply.text)), reply
    except (ValueError, TypeError) as error:
        # Chi xay ra khi cau tra loi dai qua muc va bi cat. Khong coi la "khong biet", vi doan can tim da co roi.
        raise ollama.OllamaError(502, "4B tra loi sai khuon") from error

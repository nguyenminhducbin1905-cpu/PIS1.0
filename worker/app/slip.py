"""Dien phieu cho mot cau hoi (SRS H1): 4B chi chon ham, Project va tu khoa. Java lam phan con lai.

4B viet lai dieu duoc hoi (truong need) roi moi chon ham. Thieu dong do thi gap cau hoi ke mot tinh huong truoc, no hay
chon ham theo tinh huong chu khong theo dieu duoc hoi (experiment/README.md). Java khong dung dong do de tra so, chi dua
cho phan tro chuyen khi chu nhan khong dau (SRS QG6).

Chi dung thu vien chuan cua Python, vi experiment/spike.py goi thang file nay khi do: cai duoc do la cai PIS dang chay.
"""
import json
from dataclasses import dataclass

from app import ollama, prompt

LONGEST_SLIP = 260  # token, tinh ca dong need


@dataclass
class Call:
    """Mot loi goi trong phieu. Truong ham do khong dung thi rong."""

    fn: str
    project: str | None = None
    keyword: str | None = None


def schema(projects: list[str]) -> dict:
    """Khuon cua phieu: dieu duoc hoi, roi mot hoac hai loi goi; moi ham chi co dung cac truong cua no."""

    def shape(**fields) -> dict:
        return {"type": "object", "properties": fields, "required": [*fields], "additionalProperties": False}

    project = {"enum": [*projects, None]}
    shapes = [shape(fn={"const": "TODAY"}), shape(fn={"const": "STATS"}),
              shape(fn={"const": "AGENDA"}, project=project), shape(fn={"const": "TASKS"}, project=project),
              shape(fn={"const": "SEARCH"}, keyword={"type": "string"}), shape(fn={"const": "NONE"})]
    calls = {"type": "array", "items": {"anyOf": shapes}, "minItems": 1, "maxItems": 2}
    return shape(need={"type": "string"}, calls=calls)


SYSTEM = prompt.text("slip.txt")
EXAMPLES = [(shown["question"], json.dumps({"need": shown["need"], "calls": shown["calls"]}, ensure_ascii=False))
            for shown in json.loads(prompt.text("slip_examples.json"))]


def messages(question: str, projects: list[str]) -> list[dict]:
    return prompt.messages(SYSTEM.replace("{projects}", ", ".join(projects)), EXAMPLES, question)


def fill(question: str, projects: list[str], timeout: float) -> tuple[list[Call], ollama.Reply]:
    """Cac loi goi 4B chon. Tra loi sai khuon (vi du bi cat giua chung) thi rong, Java coi nhu NONE."""
    reply = ollama.chat(messages(question, projects), LONGEST_SLIP, timeout, schema(projects))
    try:
        return [Call(**call) for call in json.loads(reply.text)["calls"]], reply
    except (ValueError, KeyError, TypeError):
        return [], reply


def need(reply: ollama.Reply) -> str | None:
    """Dieu duoc hoi 4B vua viet lai, co dau. Phieu sai khuon thi khong co."""
    try:
        return json.loads(reply.text)["need"]
    except (ValueError, KeyError, TypeError):
        return None

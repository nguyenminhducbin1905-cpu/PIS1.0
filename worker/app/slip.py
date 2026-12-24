"""Dien phieu cho mot cau hoi (SRS H1): 4B chi chon ham, Project va tu khoa. Java lam phan con lai.

Loi nhac va cac vi du trong prompts/ giu nguyen ban da do o buoc 3 (experiment/prompts/slip.txt va slipExamples). Test
WorkerPromptTest cua backend so hai noi: sua mot chu la so do khong con dung cho PIS nua.
"""
import json

from pydantic import BaseModel, ValidationError

from app import ollama, prompt

SYSTEM = prompt.text("slip.txt")
EXAMPLES = [(example["question"], json.dumps({"calls": example["calls"]}, ensure_ascii=False))
            for example in json.loads(prompt.text("slip_examples.json"))]
LONGEST_SLIP = 200  # token


class Call(BaseModel):
    """Mot loi goi trong phieu. Truong ham do khong dung thi rong."""

    fn: str
    project: str | None = None
    keyword: str | None = None


class Slip(BaseModel):
    calls: list[Call]


def schema(projects: list[str]) -> dict:
    """Khuon cua phieu: mot hoac hai loi goi, moi ham chi co dung cac truong cua no."""

    def shape(fn: str, **fields) -> dict:
        properties = {"fn": {"const": fn}, **fields}
        return {"type": "object", "properties": properties, "required": [*properties], "additionalProperties": False}

    project = {"enum": [*projects, None]}
    shapes = [shape("TODAY"), shape("STATS"), shape("AGENDA", project=project), shape("TASKS", project=project),
              shape("SEARCH", keyword={"type": "string"}), shape("NONE")]
    calls = {"type": "array", "items": {"anyOf": shapes}, "minItems": 1, "maxItems": 2}
    return {"type": "object", "properties": {"calls": calls}, "required": ["calls"], "additionalProperties": False}


def messages(question: str, projects: list[str]) -> list[dict]:
    return prompt.messages(SYSTEM.replace("{projects}", ", ".join(projects)), EXAMPLES, question)


def fill(question: str, projects: list[str], timeout: float) -> tuple[list[Call], ollama.Reply]:
    """Cac loi goi 4B chon. Tra loi sai khuon (vi du bi cat giua chung) thi rong, Java coi nhu NONE."""
    reply = ollama.chat(messages(question, projects), LONGEST_SLIP, timeout, schema(projects))
    try:
        return Slip.model_validate_json(reply.text).calls, reply
    except ValidationError:
        return [], reply

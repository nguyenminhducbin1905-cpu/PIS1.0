"""Dien phieu cho mot cau hoi (SRS H1): 4B chi chon ham, Project va tu khoa. Java lam phan con lai.

Loi nhac va cac vi du trong prompts/ giu nguyen ban da do o buoc 3 (experiment/prompts/slip.txt va slipExamples). Test
WorkerPromptTest cua backend so hai noi: sua mot chu la so do khong con dung cho PIS nua.
"""
import json
from pathlib import Path

from pydantic import BaseModel, ValidationError

from app import ollama

PROMPTS = Path(__file__).parent / "prompts"
SYSTEM = (PROMPTS / "slip.txt").read_text(encoding="utf-8")
EXAMPLES = json.loads((PROMPTS / "slip_examples.json").read_text(encoding="utf-8"))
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
    said = [{"role": "system", "content": SYSTEM.replace("{projects}", ", ".join(projects))}]
    for example in EXAMPLES:
        said += [{"role": "user", "content": example["question"]},
                 {"role": "assistant", "content": json.dumps({"calls": example["calls"]}, ensure_ascii=False)}]
    return [*said, {"role": "user", "content": question}]


def fill(question: str, projects: list[str], timeout: float) -> tuple[list[Call], ollama.Reply]:
    """Cac loi goi 4B chon. Tra loi sai khuon (vi du bi cat giua chung) thi rong, Java coi nhu NONE."""
    reply = ollama.chat(messages(question, projects), schema(projects), LONGEST_SLIP, timeout)
    try:
        return Slip.model_validate_json(reply.text).calls, reply
    except ValidationError:
        return [], reply

"""Loi nhac cho 4B: chu nam trong prompts/, o day chi doc file va xep thanh hoi thoai mau."""
import json
from pathlib import Path

FOLDER = Path(__file__).parent / "prompts"


def text(name: str) -> str:
    return (FOLDER / name).read_text(encoding="utf-8")


def messages(system: str, examples: list[tuple[str, dict]], question: str) -> list[dict]:
    """examples: tung cap cau hoi va cau tra loi mau, 4B bat chuoc dung khuon do."""
    said = [{"role": "system", "content": system}]
    for asked, reply in examples:
        said += [{"role": "user", "content": asked},
                 {"role": "assistant", "content": json.dumps(reply, ensure_ascii=False)}]
    return [*said, {"role": "user", "content": question}]

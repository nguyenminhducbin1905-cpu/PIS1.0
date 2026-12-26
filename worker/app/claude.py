"""Hoi Claude (SRS H9): gui dung doan chu Java dua, dung mot lan, khong them loi nhac nao, nhu da do o buoc 3.

Khoa nam trong bien moi truong ANTHROPIC_API_KEY (file worker.env), khong bao gio vao log hay vao cau tra loi cho Java.
"""
import asyncio
import os
from dataclasses import dataclass

import anthropic

# Loai loi ma lat nua gui lai thi co the duoc. Loi den giua chung khong co ma HTTP, nen phai xem ca loai.
PASSING = ("rate_limit_error", "overloaded_error", "api_error", "timeout_error")


@dataclass
class Result:
    """failure: ten trong ClaudeFailure cua Java, None la Claude da tra loi. detail: loi nguyen van cua Claude."""

    answer: str = ""
    answer_cut: bool = False
    tokens_in: int = 0
    tokens_out: int = 0
    failure: str | None = None
    detail: str | None = None


async def ask(content: str, model: str, max_tokens: int, timeout: float) -> Result:
    """timeout: so giay cho ca lan hoi, tinh tu luc noi toi chu cuoi cung."""
    key = os.environ.get("ANTHROPIC_API_KEY")
    if not key:
        return Result(failure="KEY")
    answering = False
    try:
        # max_retries=0: thu vien mac dinh tu gui lai hai lan, ma moi lan gui deu co the mat tien.
        async with (
            asyncio.timeout(timeout),
            anthropic.AsyncAnthropic(api_key=key, max_retries=0) as client,
            client.messages.stream(
                model=model, max_tokens=max_tokens, messages=[{"role": "user", "content": content}]
            ) as stream,
        ):
            answering = True
            message = await stream.get_final_message()
    except TimeoutError:
        return Result(failure="TIMEOUT")
    except anthropic.APIStatusError as error:
        return Result(failure=_reason(error), detail=error.api_message)
    except anthropic.APIConnectionError:
        return Result(failure="LOST" if answering else "OFFLINE")
    text = "".join(block.text for block in message.content if block.type == "text")
    return Result(
        text, message.stop_reason == "max_tokens", message.usage.input_tokens, message.usage.output_tokens)


def _reason(error: anthropic.APIStatusError) -> str:
    if error.status_code in (401, 403):
        return "KEY"
    # Cham han muc chi tieu cua ca to chuc cung la 429, nhung cho bao lau trong thang cung vo ich.
    spent = (error.error_code or "").endswith("spend_limit_reached")
    passing = error.status_code == 429 or error.status_code >= 500 or error.type in PASSING
    return "BUSY" if passing and not spent else "REJECTED"

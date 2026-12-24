"""AI worker cua PIS 2.0: noi goi mo hinh (Ollama, sau nay ca Claude). Chi Java goi vao, khong mo cong ra ngoai.

Worker khong noi vao CSDL va khong luu gi: moi du lieu can dung deu nam trong loi goi cua Java (BR-21).
"""
import logging

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

from app import ollama, slip

log = logging.getLogger("uvicorn.error")
app = FastAPI(title="PIS AI worker")


class Payload(BaseModel):
    """Ten truong trong JSON viet kieu Java: tokensIn, timeoutSeconds."""

    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class RouteRequest(Payload):
    question: str = Field(description="Cau hoi da viet du chu viet tat")
    projects: list[str] = Field(description="Ten cac Project ma 4B duoc chon")
    timeout_seconds: float = Field(gt=0, description="So giay con lai cho cau hoi nay")


class RouteReply(Payload):
    calls: list[slip.Call] = Field(description="Rong khi 4B tra loi sai khuon")
    model: str
    tokens_in: int
    tokens_out: int


@app.exception_handler(ollama.OllamaError)
def ollama_failed(request: Request, error: ollama.OllamaError) -> JSONResponse:
    log.warning("%s", error)
    return JSONResponse(status_code=error.status, content={"detail": str(error)})


@app.get("/health")
def health() -> dict[str, str]:
    """Worker con song. Khong hoi Ollama o day: AI nghi de nhuong card cho game khong phai la worker hong."""
    return {"status": "UP"}


@app.post("/internal/route")
def route(request: RouteRequest) -> RouteReply:
    """Dien phieu cho mot cau hoi (SRS H1)."""
    calls, reply = slip.fill(request.question, request.projects, request.timeout_seconds)
    return RouteReply(calls=calls, model=ollama.MODEL, tokens_in=reply.tokens_in, tokens_out=reply.tokens_out)

"""AI worker cua PIS 2.0: noi goi mo hinh (Ollama, sau nay ca Claude). Chi Java goi vao, khong mo cong ra ngoai.

Worker khong noi vao CSDL va khong luu gi: moi du lieu can dung deu nam trong loi goi cua Java (BR-21).
"""
import logging

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

from app import answer, ollama, slip

log = logging.getLogger("uvicorn.error")
app = FastAPI(title="PIS AI worker")


class Payload(BaseModel):
    """Ten truong trong JSON viet kieu Java: tokensIn, timeoutSeconds."""

    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class TimedRequest(Payload):
    timeout_seconds: float = Field(gt=0, description="So giay con lai cho viec nay")


class ModelReply(Payload):
    """Mot loi goi 4B da ton bao nhieu, de Java ghi nhat ky (SRS H11)."""

    model: str
    tokens_in: int
    tokens_out: int


class RouteRequest(TimedRequest):
    question: str = Field(description="Cau hoi da viet du chu viet tat")
    projects: list[str] = Field(description="Ten cac Project ma 4B duoc chon")


class RouteReply(ModelReply):
    calls: list[slip.Call] = Field(description="Rong khi 4B tra loi sai khuon")


class AnswerRequest(TimedRequest):
    question: str = Field(description="Dieu can tra loi")
    passages: list[str] = Field(min_length=1, description="Cac doan Java tim duoc, dang doc nhat truoc")
    today: str = Field(description="Hom nay theo mui gio cua chu, vi co dieu chi dung toi mot ngay nao do")


class AnswerReply(ModelReply):
    used: list[int] = Field(description="So thu tu (tu 1) cua cac doan co dieu duoc hoi; rong la khong doan nao co")
    answer: str


class EmbeddingsRequest(TimedRequest):
    texts: list[str] = Field(min_length=1)


class EmbeddingsReply(Payload):
    vectors: list[list[float]] = Field(description="Theo dung thu tu cua texts")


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


@app.post("/internal/embeddings")
def embeddings(request: EmbeddingsRequest) -> EmbeddingsReply:
    """Doi chu thanh vector (SRS H5). Java luu va so vector, worker khong giu lai gi."""
    return EmbeddingsReply(vectors=ollama.embed(request.texts, request.timeout_seconds))


@app.post("/internal/answer")
def write_answer(request: AnswerRequest) -> AnswerReply:
    """Tra loi mot cau hoi chi bang cac doan duoc dua (SRS H6)."""
    written, reply = answer.write(request.question, request.passages, request.today, request.timeout_seconds)
    return AnswerReply(used=written.used, answer=written.answer, model=ollama.MODEL, tokens_in=reply.tokens_in,
                       tokens_out=reply.tokens_out)

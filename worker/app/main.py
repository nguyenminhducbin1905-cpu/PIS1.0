"""AI worker cua PIS 2.0: noi goi mo hinh (Ollama, sau nay ca Claude). Chi Java goi vao, khong mo cong ra ngoai.

Worker khong noi vao CSDL va khong luu gi: moi du lieu can dung deu nam trong loi goi cua Java (BR-21).
"""
from fastapi import FastAPI

app = FastAPI(title="PIS AI worker")


@app.get("/health")
def health() -> dict[str, str]:
    """Worker con song. Khong hoi Ollama o day: AI nghi de nhuong card cho game khong phai la worker hong."""
    return {"status": "UP"}

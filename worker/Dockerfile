# AI worker cua PIS 2.0 (FastAPI). Dung o thu muc goc du an:
#   docker build -t pis-worker:local worker         dong image
#   docker build --target test worker               chay test bang dung cac thu vien da ghim
# Python cung dong 3.14 voi may dev. Doi thu vien: README, muc "Worker AI".
FROM python:3.14.11-slim-trixie AS base
WORKDIR /srv
COPY requirements.txt .
# --require-hashes: goi tai ve phai dung ma bam da ghi, nen goi bi thay ruot tren PyPI thi build dung lai.
# --only-binary: chi nhan goi da build san, vi goi ma nguon duoc quyen chay lenh ngay luc cai.
RUN pip install --no-cache-dir --require-hashes --only-binary :all: -r requirements.txt
COPY app/ app/

FROM base AS test
COPY requirements-dev.txt .
RUN pip install --no-cache-dir --require-hashes --only-binary :all: -r requirements-dev.txt
COPY tests/ tests/
RUN python -m pytest -q -p no:cacheprovider

FROM base
RUN groupadd --system pis && useradd --system --gid pis --no-create-home pis
USER pis
EXPOSE 8000
# Khong ghi nhat ky tung loi goi: health check goi 30 giay mot lan.
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000", "--no-access-log"]
# "Healthy" chi noi worker con song; app khong cho worker (docker-compose.prod.yml).
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
    CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/health', timeout=3)"]

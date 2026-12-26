# EMBEDDINGS=full  : sentence-transformers (PyTorch CPU) + modèle embarqué dans l'image
# EMBEDDINGS=lite  : TF-IDF seul, image beaucoup plus petite (cloud gratuit)
ARG EMBEDDINGS=full

FROM python:3.11-slim AS builder
ARG EMBEDDINGS
ENV PIP_NO_CACHE_DIR=1 HF_HOME=/opt/hf
RUN python -m venv /opt/venv && mkdir -p /opt/hf
ENV PATH=/opt/venv/bin:$PATH
COPY requirements.txt requirements-lite.txt ./
RUN if [ "$EMBEDDINGS" = "full" ]; then \
      pip install torch --index-url https://download.pytorch.org/whl/cpu \
      && pip install -r requirements.txt \
      && python -c "from sentence_transformers import SentenceTransformer; SentenceTransformer('sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2')"; \
    else \
      pip install -r requirements-lite.txt; \
    fi

FROM python:3.11-slim
RUN useradd --system --create-home --uid 10001 appuser
ENV PATH=/opt/venv/bin:$PATH HF_HOME=/opt/hf HF_HUB_OFFLINE=1 PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY --from=builder /opt/venv /opt/venv
COPY --from=builder /opt/hf /opt/hf
COPY main.py ai_service.py poc_inference.py ./
USER appuser
EXPOSE 8001
HEALTHCHECK --interval=10s --timeout=10s --start-period=240s --retries=10 \
  CMD python -c "import os,urllib.request; urllib.request.urlopen('http://127.0.0.1:%s/health' % os.getenv('PORT','8001'), timeout=4)" || exit 1
# Pas de --reload en production
CMD ["sh", "-c", "exec uvicorn main:app --host 0.0.0.0 --port ${PORT:-8001}"]

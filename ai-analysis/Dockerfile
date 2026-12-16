FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app
COPY resources ./resources
COPY examples ./examples
COPY knowledge_base ./knowledge_base
COPY knowledge_base_corrective ./knowledge_base_corrective
COPY knowledge_base_self ./knowledge_base_self
COPY knowledge_base_resume ./knowledge_base_resume

RUN mkdir -p /app/data /app/chroma_db

EXPOSE 8000

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000", "--workers", "1"]


FROM python:3.12-slim
# libgl1 y libglib2.0-0: los usa OpenCV.
RUN apt-get update && apt-get install -y --no-install-recommends libgl1 libglib2.0-0 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY requirements.txt descargar_modelos.py ./
RUN pip install --no-cache-dir -r requirements.txt && python descargar_modelos.py modelos
COPY app.py campos.py imagen.py lector.py ./
ENV OCR_MODELOS_DIR=/app/modelos PADDLE_PDX_CACHE_HOME=/tmp/paddlex
USER nobody
# Render asigna el puerto con PORT.
CMD ["sh", "-c", "exec uvicorn app:app --host 0.0.0.0 --port ${PORT:-8090} --no-access-log"]

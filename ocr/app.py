"""Servicio interno que lee carnets. Solo lo llama el backend: no guarda las fotos ni escribe en el log lo que lee."""
import os
import secrets
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, Header, HTTPException, UploadFile

from imagen import ImagenInvalida
from lector import Lector

TAMANO_MAXIMO = 10 * 1024 * 1024


@asynccontextmanager
async def ciclo(app: FastAPI):
    if not os.getenv("OCR_CLAVE"):
        raise RuntimeError("Define OCR_CLAVE: sin ella cualquiera podría usar el servicio")
    app.state.lector = Lector()
    yield


app = FastAPI(title="Lectura de carnets", lifespan=ciclo, docs_url=None, redoc_url=None, openapi_url=None)


def autorizar(x_ocr_clave: str = Header(default="")):
    if not secrets.compare_digest(x_ocr_clave.encode(), os.environ["OCR_CLAVE"].encode()):
        raise HTTPException(401, "Clave incorrecta")


@app.get("/salud")
def salud():
    return {"estado": "ok"}


# Sin async: así FastAPI la ejecuta en otro hilo y /salud sigue respondiendo durante una lectura.
@app.post("/leer", dependencies=[Depends(autorizar)])
def leer(anverso: UploadFile, reverso: UploadFile):
    if max(anverso.size or 0, reverso.size or 0) > TAMANO_MAXIMO:
        raise HTTPException(413, "La imagen supera los 10 MB")
    try:
        return app.state.lector.leer(anverso.file.read(), reverso.file.read())
    except ImagenInvalida as e:
        raise HTTPException(422, str(e))

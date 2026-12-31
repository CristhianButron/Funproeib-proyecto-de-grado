import pytest
from fastapi.testclient import TestClient

import app as servicio
from imagen import ImagenInvalida

FOTOS = {"anverso": ("a.jpg", b"1"), "reverso": ("r.jpg", b"2")}


class LectorFalso:
    def leer(self, anverso, reverso):
        if anverso == b"mala":
            raise ImagenInvalida("No se pudo abrir la imagen")
        return {"ci": None, "anverso": anverso.decode(), "reverso": reverso.decode()}


@pytest.fixture
def cliente(monkeypatch):
    monkeypatch.setenv("OCR_CLAVE", "secreta")
    monkeypatch.setattr(servicio, "Lector", LectorFalso)
    with TestClient(servicio.app) as c:
        yield c


def test_exige_la_clave(cliente):
    assert cliente.post("/leer", files=FOTOS).status_code == 401
    assert cliente.post("/leer", files=FOTOS, headers={"X-Ocr-Clave": "otra"}).status_code == 401


def test_lee_cada_lado(cliente):
    r = cliente.post("/leer", files=FOTOS, headers={"X-Ocr-Clave": "secreta"})
    assert (r.status_code, r.json()["anverso"], r.json()["reverso"]) == (200, "1", "2")


def test_foto_danada(cliente):
    r = cliente.post("/leer", files={**FOTOS, "anverso": ("a.jpg", b"mala")}, headers={"X-Ocr-Clave": "secreta"})
    assert r.status_code == 422


def test_no_arranca_sin_clave(monkeypatch):
    monkeypatch.delenv("OCR_CLAVE", raising=False)
    with pytest.raises(RuntimeError), TestClient(servicio.app):
        pass

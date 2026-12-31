import io

import cv2
import numpy as np
import pytest
from PIL import Image

import imagen
from carnets_ficticios import carnet, personas

PERSONA = personas(1)[0]


@pytest.mark.parametrize("condicion", ["mesa", "vertical", "sombra", "lavado"])
def test_recorta_y_endereza(condicion):
    recorte = imagen.recortar(imagen.abrir(carnet(PERSONA, condicion)[0]))
    assert recorte is not None
    assert max(recorte.shape[:2]) / min(recorte.shape[:2]) == pytest.approx(imagen.PROPORCION, abs=0.01)


def test_sin_un_carnet_a_la_vista_no_recorta():
    assert imagen.recortar(np.full((800, 1200, 3), 200, np.uint8)) is None


def test_respeta_el_giro_que_guarda_el_celular():
    foto = Image.new("RGB", (300, 200))
    exif = Image.Exif()
    exif[0x0112] = 6
    salida = io.BytesIO()
    foto.save(salida, "JPEG", exif=exif)
    assert imagen.abrir(salida.getvalue()).shape[:2] == (300, 200)


def test_contrastar_amplia_el_rango():
    lavada = imagen.abrir(carnet(PERSONA, "lavado")[0])
    gris = lambda i: cv2.cvtColor(i, cv2.COLOR_BGR2GRAY).std()
    assert gris(imagen.contrastar(lavada)) > gris(lavada)


def test_rechaza_lo_que_no_es_una_foto(monkeypatch):
    with pytest.raises(imagen.ImagenInvalida):
        imagen.abrir(b"\xff\xd8\xff\x00nada")
    monkeypatch.setattr(imagen, "PIXELES_MAXIMOS", 100)
    with pytest.raises(imagen.ImagenInvalida):
        imagen.abrir(carnet(PERSONA)[0])

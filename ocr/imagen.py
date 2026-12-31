"""Prepara la foto del carnet antes de leerla: orientación, recorte y contraste."""
import io

import cv2
import numpy as np
from PIL import Image, ImageOps

LADO_MAXIMO = 1600
# Una tarjeta ID-1 mide 85,6 x 54 mm.
PROPORCION = 85.6 / 54
ANCHO_CARNET = 1280
# Por encima de esto la foto se rechaza sin decodificarla: un archivo pequeño puede ocupar varios GB en memoria.
PIXELES_MAXIMOS = 60_000_000


class ImagenInvalida(Exception):
    pass


def abrir(contenido: bytes) -> np.ndarray:
    try:
        foto = Image.open(io.BytesIO(contenido), formats=("JPEG", "PNG"))
        if foto.width * foto.height > PIXELES_MAXIMOS:
            raise ImagenInvalida("La imagen es demasiado grande")
        foto.draft("RGB", (LADO_MAXIMO, LADO_MAXIMO))
        # Los celulares guardan el giro aparte (EXIF), no en los píxeles.
        foto = ImageOps.exif_transpose(foto).convert("RGB")
    except ImagenInvalida:
        raise
    except Exception as e:
        raise ImagenInvalida("No se pudo abrir la imagen") from e
    foto.thumbnail((LADO_MAXIMO, LADO_MAXIMO))
    return cv2.cvtColor(np.asarray(foto), cv2.COLOR_RGB2BGR)


def _ordenar(esquinas: np.ndarray) -> np.ndarray:
    """Superior izquierda, superior derecha, inferior derecha, inferior izquierda."""
    suma, resta = esquinas.sum(axis=1), np.diff(esquinas, axis=1).ravel()
    return np.array([esquinas[suma.argmin()], esquinas[resta.argmin()], esquinas[suma.argmax()], esquinas[resta.argmax()]],
                    dtype=np.float32)


def recortar(img: np.ndarray) -> np.ndarray | None:
    """Endereza el carnet si se distingue del fondo; None si no se encuentra un rectángulo con su forma."""
    gris = cv2.GaussianBlur(cv2.cvtColor(img, cv2.COLOR_BGR2GRAY), (5, 5), 0)
    bordes = cv2.dilate(cv2.Canny(gris, 40, 120), np.ones((5, 5), np.uint8))
    _, umbral = cv2.threshold(gris, 0, 255, cv2.THRESH_BINARY + cv2.THRESH_OTSU)
    area_foto = img.shape[0] * img.shape[1]
    mejor, mejor_area = None, 0.2 * area_foto
    for mascara in (bordes, umbral, 255 - umbral):
        contornos, _ = cv2.findContours(mascara, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
        for contorno in contornos:
            casco = cv2.convexHull(contorno)
            area = cv2.contourArea(casco)
            if not mejor_area < area < 0.97 * area_foto:
                continue
            # Las esquinas del carnet son redondeadas: con menos tolerancia salen más de cuatro puntos.
            for tolerancia in (0.02, 0.04, 0.06):
                puntos = cv2.approxPolyDP(casco, tolerancia * cv2.arcLength(casco, True), True)
                if len(puntos) == 4:
                    break
            else:
                continue
            esquinas = _ordenar(puntos.reshape(4, 2).astype(np.float32))
            ancho = np.linalg.norm(esquinas[1] - esquinas[0]) + np.linalg.norm(esquinas[2] - esquinas[3])
            alto = np.linalg.norm(esquinas[3] - esquinas[0]) + np.linalg.norm(esquinas[2] - esquinas[1])
            proporcion = max(ancho, alto) / max(min(ancho, alto), 1)
            if abs(proporcion - PROPORCION) < 0.3:
                mejor, mejor_area = (esquinas, ancho >= alto), area
    if mejor is None:
        return None
    esquinas, horizontal = mejor
    largo, corto = ANCHO_CARNET, round(ANCHO_CARNET / PROPORCION)
    w, h = (largo, corto) if horizontal else (corto, largo)
    destino = np.array([[0, 0], [w - 1, 0], [w - 1, h - 1], [0, h - 1]], dtype=np.float32)
    return cv2.warpPerspective(img, cv2.getPerspectiveTransform(esquinas, destino), (w, h), flags=cv2.INTER_CUBIC)


def contrastar(img: np.ndarray) -> np.ndarray:
    """Reparte la luz por zonas: ayuda con sombras y fotos lavadas sin tocar el color."""
    l, a, b = cv2.split(cv2.cvtColor(img, cv2.COLOR_BGR2LAB))
    l = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8)).apply(l)
    return cv2.cvtColor(cv2.merge((l, a, b)), cv2.COLOR_LAB2BGR)


def girar(img: np.ndarray, grados: int) -> np.ndarray:
    giros = {90: cv2.ROTATE_90_CLOCKWISE, 180: cv2.ROTATE_180, 270: cv2.ROTATE_90_COUNTERCLOCKWISE}
    return cv2.rotate(img, giros[grados]) if grados else img


def orientaciones(img: np.ndarray) -> list[int]:
    """Giros por probar, del más probable al menos: el carnet siempre es horizontal."""
    return [0, 180, 90, 270] if img.shape[1] >= img.shape[0] else [90, 270, 0, 180]

"""Dibuja carnets FICTICIOS para probar la lectura sin usar datos de personas reales.

No imitan el diseño oficial: solo repiten qué datos hay y dónde van, y llevan escrito que son de muestra.
"""
import random
from dataclasses import dataclass

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ANCHO, ALTO = 1280, 807
NOMBRES = ["JUAN CARLOS", "MARÍA ELENA", "WILMA", "JOSÉ LUIS", "ROSMERY", "ÁNGEL", "NOEMÍ BEATRIZ", "RUBÉN DARÍO", "SONIA", "EDWIN"]
APELLIDOS = ["MAMANI", "QUISPE", "CONDORI", "ÑAUPA", "GUTIÉRREZ", "CHOQUE", "PEÑARANDA", "FLORES", "YUJRA", "TICONA", "ROJAS", "NÚÑEZ"]


@dataclass
class Persona:
    ci: str
    nombres: str
    apellidos: str
    formato: str  # "nuevo" o "antiguo"


def personas(cantidad: int, semilla: int = 7) -> list[Persona]:
    azar = random.Random(semilla)
    return [Persona(str(azar.randint(1_000_000, 13_999_999)), azar.choice(NOMBRES), " ".join(azar.sample(APELLIDOS, 2)),
                    "nuevo" if i % 2 == 0 else "antiguo") for i in range(cantidad)]


def _letra(tamano: int, negrita: bool = False, mono: bool = False):
    familias = (["DejaVuSansMono-Bold.ttf"] if mono else
                ["LiberationSans-Bold.ttf", "DejaVuSans-Bold.ttf", "arialbd.ttf"] if negrita else
                ["LiberationSans-Regular.ttf", "DejaVuSans.ttf", "arial.ttf"])
    for familia in familias:
        try:
            return ImageFont.truetype(familia, tamano)
        except OSError:
            continue
    return ImageFont.load_default(tamano)


def _base(tono: tuple[int, int, int]) -> tuple[Image.Image, ImageDraw.ImageDraw]:
    img = Image.new("RGB", (ANCHO, ALTO), tono)
    d = ImageDraw.Draw(img)
    # Trama de fondo, como la de seguridad de un documento.
    claro = tuple(max(0, c - 14) for c in tono)
    for x in range(-ALTO, ANCHO, 26):
        d.line([(x, 0), (x + ALTO, ALTO)], fill=claro, width=2)
    d.text((ANCHO - 20, ALTO - 12), "MUESTRA FICTICIA - SIN VALOR", font=_letra(20), fill=(170, 60, 60), anchor="rs")
    return img, d


def dibujar(p: Persona) -> tuple[Image.Image, Image.Image]:
    negro = (35, 35, 45)
    anverso, a = _base((222, 232, 226))
    reverso, r = _base((228, 226, 216))
    a.rectangle((60, 220, 380, 620), fill=(178, 186, 196))
    a.text((ANCHO / 2, 50), "ESTADO PLURINACIONAL DE BOLIVIA", font=_letra(38, True), fill=negro, anchor="mt")
    a.text((ANCHO / 2, 105), "CÉDULA DE IDENTIDAD", font=_letra(42, True), fill=negro, anchor="mt")
    if p.formato == "nuevo":
        a.text((430, 190), f"N° {p.ci}", font=_letra(52, True), fill=(150, 30, 40))
        for y, etiqueta, valor in ((290, "NOMBRES", p.nombres), (400, "APELLIDOS", p.apellidos),
                                   (510, "FECHA DE NACIMIENTO", "14/03/1991"), (620, "FECHA DE EMISIÓN", "02/05/2023")):
            a.text((430, y), etiqueta, font=_letra(24), fill=(90, 90, 100))
            a.text((430, y + 32), valor, font=_letra(40, True), fill=negro)
        a.text((830, 620), "FECHA DE EXPIRACIÓN", font=_letra(24), fill=(90, 90, 100))
        a.text((830, 652), "02/05/2033", font=_letra(40, True), fill=negro)
        for y, etiqueta, valor in ((60, "DOMICILIO", "AV. SIEMPREVIVA 123 COCHABAMBA"), (180, "PROFESIÓN / OCUPACIÓN", "ESTUDIANTE")):
            r.text((70, y), etiqueta, font=_letra(24), fill=(90, 90, 100))
            r.text((70, y + 32), valor, font=_letra(36, True), fill=negro)
        plano = lambda t: "".join({"Á": "A", "É": "E", "Í": "I", "Ó": "O", "Ú": "U", "Ñ": "N", " ": "<"}.get(c, c) for c in t)
        for y, t in ((540, f"IDBOL{p.ci}"), (610, "9103144M3305027BOL"), (680, f"{plano(p.apellidos)}<<{plano(p.nombres)}")):
            r.text((70, y), t.ljust(30, "<")[:30], font=_letra(58, mono=True), fill=negro)
    else:
        a.text((430, 210), f"No. {p.ci}", font=_letra(60, True), fill=(150, 30, 40))
        a.text((430, 420), "Emitida el 02 de Mayo de 2015", font=_letra(30), fill=negro)
        a.text((430, 480), "Expira el 02 de Mayo de 2021", font=_letra(30), fill=negro)
        a.text((220, 660), "Firma del interesado", font=_letra(24), fill=negro, anchor="mt")
        r.text((70, 50), "EL SERVICIO GENERAL DE IDENTIFICACIÓN PERSONAL", font=_letra(34, True), fill=negro)
        r.text((70, 100), "CERTIFICA: Que la firma, fotografía e impresión pertenecen", font=_letra(30), fill=negro)
        for y, t in ((170, f"A: {p.nombres} {p.apellidos}"), (240, "Nacido el 14 de Marzo de 1991"),
                     (300, "En COCHABAMBA - CERCADO"), (360, "Estado Civil SOLTERO"), (420, "Profesión/Ocupación ESTUDIANTE"),
                     (480, "Domicilio AV. SIEMPREVIVA 123")):
            r.text((70, y), t, font=_letra(36, t.startswith("A:")), fill=negro)
    return anverso, reverso


def _sobre_mesa(img: np.ndarray, azar: random.Random) -> np.ndarray:
    """El carnet apoyado en una mesa y fotografiado con algo de inclinación."""
    w, h = 1900, 1400
    ruido = np.random.default_rng(azar.randint(0, 9999)).normal(0, 7, (h, w, 1))
    mesa = np.clip(np.array([58, 82, 112]) + ruido, 0, 255).astype(np.uint8)
    destino = np.float32([[300 + azar.randint(-60, 60), 300 + azar.randint(-60, 60)], [1600 + azar.randint(-60, 60), 260 + azar.randint(-60, 60)],
                          [1580 + azar.randint(-60, 60), 1120 + azar.randint(-60, 60)], [320 + azar.randint(-60, 60), 1090 + azar.randint(-60, 60)]])
    m = cv2.getPerspectiveTransform(np.float32([[0, 0], [ANCHO, 0], [ANCHO, ALTO], [0, ALTO]]), destino)
    mascara = cv2.warpPerspective(np.full(img.shape[:2], 255, np.uint8), m, (w, h))
    return np.where(mascara[..., None] > 0, cv2.warpPerspective(img, m, (w, h)), mesa)


CONDICIONES = ("escaneado", "mesa", "invertido", "vertical", "sombra", "borroso", "lavado", "ilegible")


def fotografiar(img: Image.Image, condicion: str, semilla: int = 0) -> bytes:
    azar = random.Random(semilla)
    f = cv2.cvtColor(np.asarray(img), cv2.COLOR_RGB2BGR)
    if condicion != "escaneado":
        f = _sobre_mesa(f, azar)
    if condicion == "invertido":
        f = cv2.rotate(f, cv2.ROTATE_180)
    elif condicion == "vertical":
        f = cv2.rotate(f, cv2.ROTATE_90_CLOCKWISE)
    elif condicion == "sombra":
        f = (f * np.linspace(1.0, 0.3, f.shape[1])[None, :, None]).astype(np.uint8)
    elif condicion == "borroso":
        f = cv2.GaussianBlur(f, (0, 0), 3.2)
    elif condicion == "lavado":
        f = np.clip(f * 0.3 + 165, 0, 255).astype(np.uint8)
    elif condicion == "ilegible":
        f = cv2.GaussianBlur(f, (0, 0), 16)
    return cv2.imencode(".jpg", f, [cv2.IMWRITE_JPEG_QUALITY, 80])[1].tobytes()


def carnet(p: Persona, condicion: str = "escaneado", semilla: int = 0) -> tuple[bytes, bytes]:
    anverso, reverso = dibujar(p)
    return fotografiar(anverso, condicion, semilla), fotografiar(reverso, condicion, semilla + 1)



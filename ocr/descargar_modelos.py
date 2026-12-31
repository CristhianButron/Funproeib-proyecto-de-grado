"""Descarga los modelos oficiales de PaddleOCR (unos 30 MB) y comprueba que sean los mismos con los que se probó.

  python descargar_modelos.py modelos
"""
import hashlib
import sys
import urllib.request
from pathlib import Path

ORIGEN = "https://huggingface.co/PaddlePaddle/{modelo}/resolve/{version}/{archivo}"
MODELOS = {
    "deteccion": ("PP-OCRv6_small_det_onnx", "28fe5895c24fd108c19eb3e8479f4ab385fbfc62",
                  "d73e0058b7a8086bbd57f3d10b8bcd4ff95363f67e06e2762b5e814fe9c9410e"),
    "reconocimiento": ("PP-OCRv6_small_rec_onnx", "b8f84f0b80c529de40b4fbb3544b84fa7233a513",
                       "5435fd747c9e0efe15a96d0b378d5bd157e9492ed8fd80edf08f30d02fa24634"),
}

destino = Path(sys.argv[1])
for carpeta, (modelo, version, huella) in MODELOS.items():
    (destino / carpeta).mkdir(parents=True, exist_ok=True)
    for archivo in ("inference.yml", "inference.onnx"):
        with urllib.request.urlopen(ORIGEN.format(modelo=modelo, version=version, archivo=archivo), timeout=120) as r:
            contenido = r.read()
        if archivo.endswith(".onnx") and hashlib.sha256(contenido).hexdigest() != huella:
            sys.exit(f"{modelo}: el archivo descargado no es el esperado")
        (destino / carpeta / archivo).write_bytes(contenido)
    print(modelo, "listo")

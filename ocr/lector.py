"""Lee un carnet con PaddleOCR."""
import os
import time
from threading import Lock

import numpy as np

import imagen
from campos import Linea, cuenta_palabras_clave, extraer

# Con esta cantidad de palabras propias del carnet la orientación es la correcta y no hace falta probar otra.
PALABRAS_SUFICIENTES = 2


class Lector:
    def __init__(self):
        # Se importa aquí para que las pruebas de campos e imagen no carguen los modelos.
        from paddleocr import PaddleOCR

        carpeta = os.getenv("OCR_MODELOS_DIR")
        propios = {
            "text_detection_model_dir": os.path.join(carpeta, "deteccion"),
            "text_recognition_model_dir": os.path.join(carpeta, "reconocimiento"),
        } if carpeta else {}
        self._ocr = PaddleOCR(
            text_detection_model_name="PP-OCRv6_small_det",
            text_recognition_model_name="PP-OCRv6_small_rec",
            use_doc_orientation_classify=False,
            use_doc_unwarping=False,
            use_textline_orientation=False,
            text_recognition_batch_size=1,
            # Suficiente para la letra de un carnet; con más tamaño gasta más memoria y no acierta más.
            text_det_limit_side_len=960,
            text_det_limit_type="max",
            # Mismos modelos de PaddleOCR sin instalar paddlepaddle: ocupa mucha menos memoria.
            engine="onnxruntime",
            # No reservar memoria por adelantado: baja mucho el pico y tarda lo mismo.
            engine_config={"intra_op_num_threads": int(os.getenv("OCR_HILOS", "2")), "enable_cpu_mem_arena": False,
                           "enable_mem_pattern": False},
            device="cpu",
            **propios,
        )
        self._turno = Lock()

    def _lineas(self, img: np.ndarray) -> list[Linea]:
        resultado = self._ocr.predict(img)[0]
        return [Linea(t, float(c), *(float(v) for v in caja))
                for t, c, caja in zip(resultado["rec_texts"], resultado["rec_scores"], resultado["rec_boxes"])]

    def _leer_lado(self, contenido: bytes) -> list[Linea]:
        original = imagen.abrir(contenido)
        recorte = imagen.recortar(original)
        mejor, puntaje = [], -1.0
        # Si el recorte se equivocó (tomó la foto o un sello), se lee la imagen completa.
        for img in (i for i in (recorte, original) if i is not None):
            img = imagen.contrastar(img)
            for grados in imagen.orientaciones(img):
                lineas = self._lineas(imagen.girar(img, grados))
                claves = cuenta_palabras_clave(lineas)
                if claves >= PALABRAS_SUFICIENTES:
                    return lineas
                confianza = float(np.mean([l.confianza for l in lineas])) if lineas else 0.0
                if claves + confianza > puntaje:
                    mejor, puntaje = lineas, claves + confianza
        return mejor

    def leer(self, anverso: bytes, reverso: bytes) -> dict:
        # Una lectura a la vez: en paralelo competirían por la misma memoria.
        with self._turno:
            inicio = time.perf_counter()
            campos = extraer(self._leer_lado(anverso), self._leer_lado(reverso))
            return {
                **{k: c and {"valor": c.valor, "confianza": round(c.confianza, 3)} for k, c in campos.items()},
                "milisegundos": round((time.perf_counter() - inicio) * 1000),
            }

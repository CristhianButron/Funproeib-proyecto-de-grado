"""Mide cuántos datos se leen bien, por campo, y cuánto tarda cada carnet.

  python medir.py                       carnets ficticios, 3 por cada condición de foto
  python medir.py --carpeta muestras    fotos propias autorizadas: la carpeta lleva un datos.csv con las
                                        columnas anverso,reverso,ci,nombres,apellidos,condicion

Solo imprime totales: nunca los datos leídos.
"""
import argparse
import csv
import re
import statistics
import sys
from collections import Counter, defaultdict
from pathlib import Path

from campos import sin_tildes
from lector import Lector

CONFIANZA_MINIMA = 0.8  # La misma que usa el backend (LecturaCarnet.java).
CAMPOS = ("ci", "nombres", "apellidos")


def normalizar(texto: str) -> str:
    return re.sub(r"[^A-Z0-9]+", " ", sin_tildes(texto).replace("\u00d1", "N")).strip()


def calificar(lectura: dict, real: dict) -> dict[str, str]:
    leido = {k: normalizar(c["valor"]) for k, c in lectura.items() if isinstance(c, dict) and c["confianza"] >= CONFIANZA_MINIMA}
    esperado = {k: normalizar(real[k]) for k in CAMPOS}
    completo = leido.get("nombreCompleto")
    if completo:
        nombres, apellidos = esperado["nombres"], esperado["apellidos"]
        leido.setdefault("nombres", nombres if completo.startswith(nombres + " ") else completo)
        leido.setdefault("apellidos", apellidos if completo.endswith(" " + apellidos) else completo)
    return {k: "ilegible" if k not in leido else "acierto" if leido[k] == esperado[k] else "error" for k in CAMPOS}


def ficticios(cantidad: int):
    sys.path.insert(0, str(Path(__file__).parent / "pruebas"))
    from carnets_ficticios import CONDICIONES, carnet, personas

    gente = iter(personas(cantidad * len(CONDICIONES)))
    for condicion in CONDICIONES:
        for i in range(cantidad):
            p = next(gente)
            yield condicion, vars(p), *carnet(p, condicion, i)


def de_carpeta(carpeta: Path):
    with open(carpeta / "datos.csv", encoding="utf-8-sig", newline="") as f:
        for fila in csv.DictReader(f):
            yield fila.get("condicion") or "fotos", fila, (carpeta / fila["anverso"]).read_bytes(), (carpeta / fila["reverso"]).read_bytes()


def main():
    opciones = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    opciones.add_argument("--carpeta", type=Path)
    opciones.add_argument("--cantidad", type=int, default=3, help="carnets ficticios por condición")
    args = opciones.parse_args()

    lector = Lector()
    cuentas, tiempos = defaultdict(lambda: {c: Counter() for c in CAMPOS}), []
    for condicion, real, anverso, reverso in de_carpeta(args.carpeta) if args.carpeta else ficticios(args.cantidad):
        lectura = lector.leer(anverso, reverso)
        tiempos.append(lectura["milisegundos"] / 1000)
        for campo, resultado in calificar(lectura, real).items():
            cuentas[condicion][campo][resultado] += 1
            cuentas["TOTAL"][campo][resultado] += 1
    if not tiempos:
        sys.exit("No hay carnets para medir")
    cuentas["TOTAL"] = cuentas.pop("TOTAL")

    print("\nAciertos / errores / ilegibles")
    print(f"{'condición':<12}" + "".join(f"{c:>16}" for c in CAMPOS))
    for condicion, campos in cuentas.items():
        print(f"{condicion:<12}" + "".join(f"{' / '.join(str(campos[c][r]) for r in ('acierto', 'error', 'ilegible')):>16}" for c in CAMPOS))
    print(f"\n{len(tiempos)} carnets; segundos por carnet: mediana {statistics.median(tiempos):.1f}, máximo {max(tiempos):.1f}")


if __name__ == "__main__":
    main()

"""Ubica número de CI, nombres, apellidos y vencimiento en el texto leído de un carnet boliviano.

Reconoce los dos formatos en circulación:
- el nuevo, con las etiquetas NOMBRES y APELLIDOS en el anverso y una zona de lectura mecánica (MRZ) en el reverso;
- el antiguo, con el número en el anverso y "A: NOMBRES APELLIDOS" en el reverso, sin separar unos de otros.
"""
import re
import unicodedata
from dataclasses import dataclass
from datetime import date


@dataclass
class Linea:
    texto: str
    confianza: float
    # Caja en píxeles.
    x1: float
    y1: float
    x2: float
    y2: float

    @property
    def alto(self) -> float:
        return self.y2 - self.y1


@dataclass
class Campo:
    valor: str
    confianza: float


PALABRAS_CLAVE = ("BOLIVIA", "PLURINACIONAL", "CEDULA", "IDENTIDAD", "IDENTIFICACION", "NOMBRES", "APELLIDOS", "NACIMIENTO",
                  "NACIDO", "DOMICILIO", "PROFESION", "ESTADO CIVIL", "EMITIDA", "EXPIRA", "EMISION", "EXPIRACION", "SERVICIO GENERAL")
# Un texto con alguna de estas palabras es parte del diseño del carnet, no un nombre.
_NO_ES_NOMBRE = re.compile(r"\b(BOLIVIA|PLURINACIONAL|ESTADO|CEDULA|IDENTIDAD|IDENTIFICACION|NOMBRES?|APELLIDOS?|FECHA|NACIMIENTO|"
                           r"NACIDO|DOMICILIO|PROFESION|OCUPACION|EMITID[AO]|EMISION|EXPIRA(CION)?|FIRMA|INTERESADO|SERVICIO|SERIE|SECCION|"
                           r"CERTIFICA|PERTENECE|LUGAR|VALIDA?|HASTA)\b")
_ETIQUETA_NUMERO = re.compile(r"(?:\bN[°ºO0]?\s*[.:°º]|\bN[°ºO]|\bNRO\b|\bNUMERO\b|\bNO\b|\bC\.?I\.?\b)\W*(\d{5,10})(?!\d)")

_ETIQUETA_VENCIMIENTO = re.compile(r"\bEXPIRA(?:CION)?\b|\bVENCE\b|\bVENCIMIENTO\b|\bVALID[AO] HASTA\b")
_MESES = ("ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT", "NOV", "DIC")
_FECHA = re.compile(r"(?<!\d)(\d{1,2})\s*(?:[/.-]\s*(\d{1,2})\s*[/.-]|(?:DE\s*)?(" + "|".join(_MESES) + r")[A-Z]*\.?\s*(?:DEL?\s*)?)\s*(\d{4})(?!\d)")


def sin_tildes(texto: str) -> str:
    texto = unicodedata.normalize("NFD", texto.upper())
    return unicodedata.normalize("NFC", "".join(c for c in texto if not unicodedata.combining(c) or c == "\u0303"))


def cuenta_palabras_clave(lineas: list[Linea]) -> int:
    todo = " ".join(sin_tildes(l.texto) for l in lineas)
    return sum(p in todo for p in PALABRAS_CLAVE) + 2 * bool(_mrz(lineas))


def _limpiar_nombre(texto: str) -> str | None:
    limpio = re.sub(r"[^A-ZÁÉÍÓÚÜÑÀ-Ý' -]", " ", unicodedata.normalize("NFC", texto).upper())
    limpio = re.sub(r"\s+", " ", limpio).strip(" '-")
    return limpio if len(limpio) >= 2 and not _NO_ES_NOMBRE.search(sin_tildes(limpio)) else None


def _valor_de_etiqueta(lineas: list[Linea], etiqueta: re.Pattern) -> Campo | None:
    """El valor va en la misma línea, a la derecha o debajo de su etiqueta, y puede ocupar dos líneas."""
    for l in lineas:
        plano = sin_tildes(l.texto)
        m = etiqueta.search(plano)
        if not m:
            continue
        # sin_tildes conserva el largo, así que la posición vale también en el texto original.
        original = unicodedata.normalize("NFC", l.texto)
        resto = _limpiar_nombre(original[m.end():]) if len(original) == len(plano) else _limpiar_nombre(plano[m.end():])
        if resto:
            return Campo(resto, l.confianza)

        centro = (l.y1 + l.y2) / 2
        derecha = [o for o in lineas if o is not l and o.y1 < centro < o.y2 and 0 <= o.x1 - l.x2 + l.alto < 12 * l.alto]
        for o in sorted(derecha, key=lambda o: o.x1):
            if valor := _limpiar_nombre(o.texto):
                return Campo(valor, o.confianza)

        debajo = sorted((o for o in lineas if o is not l and o.y1 >= centro and abs(o.x1 - l.x1) < 3 * l.alto), key=lambda o: o.y1)
        partes, fin = [], l.y2
        for o in debajo:
            valor = _limpiar_nombre(o.texto)
            if not valor or o.y1 - fin > 1.5 * max(l.alto, o.alto) or len(partes) == 2:
                break
            partes.append((valor, o.confianza))
            fin = o.y2
        if partes:
            return Campo(" ".join(p[0] for p in partes), min(p[1] for p in partes))
    return None


def _mrz(lineas: list[Linea]) -> dict[str, Campo]:
    """Zona de lectura mecánica del reverso: IDBOL<número>... y APELLIDOS<<NOMBRES."""
    campos: dict[str, Campo] = {}
    for l in lineas:
        # En esa letra la I suele leerse como una barra.
        t = sin_tildes(l.texto).replace(" ", "").replace("«", "<<").replace("|", "I")
        if "ci" not in campos and (m := re.match(r"^[I1C][<A-Z0-9]?B[O0]L([0-9O]{5,9})(?=[<\dK]|$)", t)):
            campos["ci"] = Campo(m.group(1).replace("O", "0"), l.confianza)
        elif re.fullmatch(r"[A-ZÑ<]+", t) and (m := re.match(r"^([A-ZÑ]+(?:<[A-ZÑ]+)*)<<([A-ZÑ]+(?:<[A-ZÑ]+)*)(?:<|$)", t)):
            campos["apellidos"] = Campo(m.group(1).replace("<", " "), l.confianza)
            campos["nombres"] = Campo(m.group(2).replace("<", " "), l.confianza)
    return campos


def _fecha(texto: str) -> str | None:
    """La primera fecha del texto, como 2021-05-02."""
    if not (m := _FECHA.search(sin_tildes(texto))):
        return None
    try:
        return date(int(m[4]), int(m[2]) if m[2] else _MESES.index(m[3]) + 1, int(m[1])).isoformat()
    except ValueError:
        return None


def _vencimiento(lineas: list[Linea]) -> Campo | None:
    """La fecha va en la misma línea, a la derecha o debajo de su etiqueta. La de emisión nunca se toma por esta."""
    for l in lineas:
        plano = sin_tildes(l.texto)
        if not (m := _ETIQUETA_VENCIMIENTO.search(plano)):
            continue
        if fecha := _fecha(plano[m.end():]):
            return Campo(fecha, l.confianza)
        centro = (l.y1 + l.y2) / 2
        derecha = sorted((o for o in lineas if o is not l and o.y1 < centro < o.y2 and 0 <= o.x1 - l.x2 + l.alto < 12 * l.alto), key=lambda o: o.x1)
        debajo = sorted((o for o in lineas if o is not l and centro <= o.y1 < l.y2 + 1.5 * max(l.alto, o.alto) and abs(o.x1 - l.x1) < 3 * l.alto),
                        key=lambda o: o.y1)
        # Solo el texto más cercano de cada lado: más allá empieza otro dato, que también puede ser una fecha.
        for o in derecha[:1] + debajo[:1]:
            if fecha := _fecha(o.texto):
                return Campo(fecha, min(l.confianza, o.confianza))
    return None


def _digito_control(texto: str) -> str:
    """El de la norma ICAO 9303, para descartar fechas mal leídas."""
    return str(sum(int(c) * (7, 3, 1)[i % 3] for i, c in enumerate(texto)) % 10)


def _vencimiento_mrz(lineas: list[Linea]) -> Campo | None:
    for l in lineas:
        m = re.match(r"^(\d{6})(\d)[MFX<](\d{6})(\d)[A-Z0-9]{3}", sin_tildes(l.texto).replace(" ", ""))
        if m and _digito_control(m[1]) == m[2] and _digito_control(m[3]) == m[4]:
            try:
                return Campo(date(2000 + int(m[3][:2]), int(m[3][2:4]), int(m[3][4:])).isoformat(), l.confianza)
            except ValueError:
                return None
    return None


def _numero(lineas: list[Linea]) -> Campo | None:
    for l in lineas:
        if m := _ETIQUETA_NUMERO.search(sin_tildes(l.texto)):
            return Campo(m.group(1), l.confianza)
    # En el carnet real la etiqueta suele salir como un texto aparte, a la izquierda del número.
    for l in lineas:
        if re.fullmatch(r"N[O°º0]?\s*[.:°º]?|NRO\.?", sin_tildes(l.texto).strip()):
            centro = (l.y1 + l.y2) / 2
            derecha = [o for o in lineas if o.y1 < centro < o.y2 and -l.alto < o.x1 - l.x2 < 5 * l.alto
                       and re.fullmatch(r"\d{5,10}(?:\s*[-–—]\s*\w{2})?", o.texto.strip())]
            if derecha:
                cerca = min(derecha, key=lambda o: o.x1)
                return Campo(re.match(r"\d+", cerca.texto.strip()).group(), cerca.confianza)
    # Sin etiqueta legible: solo vale si hay un único número con ese largo. Con dos no se adivina cuál es.
    sueltos = {}
    for l in lineas:
        if m := re.fullmatch(r"\W*(\d{6,8})(?:\s*-\s*\d?[A-Z0-9]{1,2})?\W*", l.texto.upper()):
            sueltos.setdefault(m.group(1), l.confianza)
    return Campo(*next(iter(sueltos.items()))) if len(sueltos) == 1 else None


def _complemento(lineas: list[Linea], ci: str) -> Campo | None:
    """El "1B" de 4822012-1B: distingue a dos personas que tienen el mismo número."""
    for l in lineas:
        if m := re.search(rf"(?<!\d){ci}\s*[-–—]\s*([0-9IO])([A-Z])(?![A-Z0-9])", sin_tildes(l.texto)):
            # Siempre es dígito y letra: una I o una O en el primer lugar son un 1 o un 0 mal leídos.
            return Campo(m.group(1).replace("I", "1").replace("O", "0") + m.group(2), l.confianza)
    return None


def _nombre_antiguo(lineas: list[Linea]) -> Campo | None:
    for l in lineas:
        if (m := re.match(r"^\s*A\s*[:;.]\s*(.+)$", l.texto, re.IGNORECASE)) and (valor := _limpiar_nombre(m.group(1))):
            return Campo(valor, l.confianza)
    return _valor_de_etiqueta(lineas, re.compile(r"^\W*A\s*[:;.]\s*$|\bPERTENECE[N]?\s+A\s*[:;.]?"))


def extraer(anverso: list[Linea], reverso: list[Linea]) -> dict[str, Campo | None]:
    # Orden de arriba hacia abajo: decide qué etiqueta se encuentra primero.
    anverso, reverso = (sorted(lado, key=lambda l: (l.y1, l.x1)) for lado in (anverso, reverso))
    # Las dos caras van por separado: sus posiciones no se pueden comparar entre sí.
    lados = (anverso, reverso)
    mrz = _mrz(reverso) or _mrz(anverso)

    def primero(buscar):
        return next((c for lado in lados if (c := buscar(lado))), None)

    nombres = primero(lambda lado: _valor_de_etiqueta(lado, re.compile(r"\bNOMBRES?\b(?!\s+Y\s+APELLIDOS?)\s*[:.]?")))
    apellidos = primero(lambda lado: _valor_de_etiqueta(lado, re.compile(r"(?<!Y )\bAPELLIDOS?\b(?!\s+Y\s+NOMBRES?)\s*[:.]?")))
    nombres, apellidos = nombres or mrz.get("nombres"), apellidos or mrz.get("apellidos")
    ci_anverso = _numero(anverso)
    ci = ci_anverso or mrz.get("ci") or _numero(reverso)
    # Solo para comparar las dos caras: en el reverso cuenta la zona mecánica o un número con su etiqueta, no uno suelto.
    con_etiqueta = [l for l in reverso if not re.search(r"\b(DOMICILIO|SERIE|SECCION)\b", sin_tildes(l.texto))
                    and _ETIQUETA_NUMERO.search(sin_tildes(l.texto))]
    ci_reverso = _mrz(reverso).get("ci") or (_numero(con_etiqueta) if con_etiqueta else None)
    return {
        "ci": ci,
        "complemento": ci and primero(lambda lado: _complemento(lado, ci.valor)),
        "nombres": nombres,
        "apellidos": apellidos,
        "ciReverso": ci_reverso if ci_anverso else None,
        "vencimiento": primero(_vencimiento) or primero(_vencimiento_mrz),
        # Solo si no se pudieron leer por separado: en el carnet antiguo no hay cómo saber dónde termina el nombre.
        "nombreCompleto": None if nombres and apellidos else primero(_nombre_antiguo),
    }

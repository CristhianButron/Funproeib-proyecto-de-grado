import pytest

from campos import Linea, extraer


def lineas(*textos, confianza=0.95):
    """Una debajo de otra, como en el carnet. (texto, x) para moverla a la derecha."""
    salida = []
    for i, t in enumerate(textos):
        texto, x = t if isinstance(t, tuple) else (t, 100)
        salida.append(Linea(texto, confianza, x, i * 40, x + 15 * len(texto), i * 40 + 30))
    return salida


def valores(anverso, reverso=()):
    return {k: c and c.valor for k, c in extraer(list(anverso), list(reverso)).items()}


def test_carnet_nuevo():
    v = valores(lineas("ESTADO PLURINACIONAL DE BOLIVIA", "CÉDULA DE IDENTIDAD", "N° 6433012", "NOMBRES", "JOSÉ LUIS", "APELLIDOS",
                       "ÑAUPA QUISPE", "FECHA DE NACIMIENTO", "14/03/1991"))
    assert v == {"ci": "6433012", "ciReverso": None, "vencimiento": None, "complemento": None, "nombres": "JOSÉ LUIS", "apellidos": "ÑAUPA QUISPE", "nombreCompleto": None}


def test_etiqueta_y_valor_en_la_misma_linea_o_apellidos_en_dos():
    v = valores(lineas("No.6433012", "NOMBRES: ANA", "APELLIDOS", "ÑAUPA", "QUISPE", "FECHA DE EMISIÓN"))
    assert (v["nombres"], v["apellidos"]) == ("ANA", "ÑAUPA QUISPE")


def test_valor_a_la_derecha():
    a = [Linea("NOMBRES", .9, 100, 0, 220, 30), Linea("ANA MARÍA", .9, 260, 2, 420, 32), Linea("APELLIDOS", .9, 100, 40, 240, 70),
         Linea("ROJAS", .9, 260, 42, 360, 72)]
    v = valores(a)
    assert (v["nombres"], v["apellidos"]) == ("ANA MARÍA", "ROJAS")


def test_carnet_antiguo():
    v = valores(lineas("CEDULA DE IDENTIDAD", "No. 1810111", "Emitida el 02 de Mayo de 2015"),
                lineas("CERTIFICA: Que la firma, fotografía e impresión pertenecen", "A: MARÍA ELENA YUJRA QUISPE", "Nacido el 14 de Marzo de 1991"))
    assert v == {"ci": "1810111", "ciReverso": None, "vencimiento": None, "complemento": None, "nombres": None, "apellidos": None, "nombreCompleto": "MARÍA ELENA YUJRA QUISPE"}


def test_zona_mecanica_completa_lo_que_falta_en_el_anverso():
    v = valores(lineas("ESTADO PLURINACIONAL DE BOLIVIA"),
                lineas("IDBOL6433012<<<<<<<<<<<<<<<<<<", "9103144M3305027BOL<<<<<<<<<<<<", "NAUPA<QUISPE<<JOSE<LUIS<<<<<<<"))
    assert (v["ci"], v["nombres"], v["apellidos"]) == ("6433012", "JOSE LUIS", "NAUPA QUISPE")


def test_no_inventa_datos():
    assert set(valores(lineas("NOMBRES", "APELLIDOS", "FECHA DE NACIMIENTO", "14/03/1991")).values()) == {None}
    # Dos números sin etiqueta: no se adivina cuál es el CI.
    assert valores(lineas("6433012", "7788991"))["ci"] is None
    assert set(valores([]).values()) == {None}


def test_etiqueta_separada_y_otro_numero_de_serie_en_el_carnet():
    anverso = [Linea("7654321", .99, 1130, 140, 1220, 400), Linea("44556", .99, 546, 285, 637, 322),
               Linea("No", .99, 261, 466, 299, 496), Linea("6433012", .99, 318, 465, 468, 510)]
    assert valores(anverso)["ci"] == "6433012"


@pytest.mark.parametrize("anverso", [["4822012-1B"], ["No. 4822012 - 1B"], ["N° 4822012-IB"]])
def test_complemento(anverso):
    v = valores(lineas(*anverso))
    assert (v["ci"], v["complemento"]) == ("4822012", "1B")


def test_complemento_con_la_etiqueta_aparte():
    v = valores([Linea("44556677", .99, 546, 285, 637, 322), Linea("No", .99, 261, 466, 299, 496), Linea("4822012-1B", .99, 318, 465, 468, 510)])
    assert (v["ci"], v["complemento"]) == ("4822012", "1B")


def test_no_toma_por_complemento_lo_que_no_lo_es():
    # Otro número, una fecha o un texto sin guion no son el complemento de este CI.
    for texto in ("No. 4822012", "No. 4822012 LP", "No. 4822012-18"):
        assert valores(lineas(texto, "SERIE 99999-2C"))["complemento"] is None


@pytest.mark.parametrize("texto, fecha", [
    ("Expira el 02 de Mayo de 2021", "2021-05-02"),
    ("FECHA DE EXPIRACIÓN: 02/05/2033", "2033-05-02"),
    ("Emitida el 02 de Mayo de 2015 Expira el 03 de Junio de 2021", "2021-06-03"),
    ("VÁLIDA HASTA 5-12-2030", "2030-12-05"),
    ("Expira el 31 de Febrero de 2021", None),
    ("Emitida el 02 de Mayo de 2015", None),
    ("Expira INDEFINIDO", None),
])
def test_vencimiento_en_la_misma_linea(texto, fecha):
    assert valores(lineas(texto))["vencimiento"] == fecha


def test_vencimiento_al_lado_de_la_emision():
    anverso = [Linea("FECHA DE EMISIÓN", .9, 430, 620, 660, 645), Linea("FECHA DE EXPIRACIÓN", .9, 830, 620, 1090, 645),
               Linea("02/05/2023", .9, 430, 652, 640, 690), Linea("02/05/2033", .9, 830, 652, 1040, 690)]
    assert valores(anverso)["vencimiento"] == "2033-05-02"
    # Si no se leyó su fecha, no se toma la de emisión.
    assert valores(anverso[:3])["vencimiento"] is None


def test_vencimiento_de_la_zona_mecanica_solo_con_sus_digitos_de_control():
    assert valores([], lineas("9103144M3305027BOL<<<<<<<<<<<<"))["vencimiento"] == "2033-05-02"
    assert valores([], lineas("9103144M3805027BOL<<<<<<<<<<<<"))["vencimiento"] is None


def test_numero_en_las_dos_caras():
    v = valores(lineas("N° 6433012"), lineas("IDBOL7788991<<<<<<<<<<<<<<<<<<"))
    assert (v["ci"], v["ciReverso"]) == ("6433012", "7788991")
    assert valores(lineas("N° 6433012"), lineas("Domicilio AV. SIEMPREVIVA No. 12345", "7788991"))["ciReverso"] is None
    # Como lo devuelve el lector de verdad: la I como barra y la O como cero.
    v = valores(lineas("N° 6433012"), lineas("|DB0L6433012<<<<<<<<<<<<<<<<<<", "9103144M3305027B0L<<<<<<<<<<<<", "MAMAN|<YUJRA<<EDWIN<<<<<<<<<<<"))
    assert (v["ciReverso"], v["vencimiento"], v["apellidos"]) == ("6433012", "2033-05-02", "MAMANI YUJRA")
    # Sin número en el anverso no hay con qué comparar.
    assert valores([], lineas("IDBOL7788991<<<<<<<<<<<<<<<<<<"))["ciReverso"] is None

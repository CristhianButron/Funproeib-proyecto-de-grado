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
    assert v == {"ci": "6433012", "complemento": None, "nombres": "JOSÉ LUIS", "apellidos": "ÑAUPA QUISPE", "nombreCompleto": None}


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
    assert v == {"ci": "1810111", "complemento": None, "nombres": None, "apellidos": None, "nombreCompleto": "MARÍA ELENA YUJRA QUISPE"}


def test_zona_mecanica_completa_lo_que_falta_en_el_anverso():
    v = valores(lineas("ESTADO PLURINACIONAL DE BOLIVIA"),
                lineas("IDBOL6433012<<<<<<<<<<<<<<<<<<", "9103142M3305021BOL<<<<<<<<<<<<", "NAUPA<QUISPE<<JOSE<LUIS<<<<<<<"))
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

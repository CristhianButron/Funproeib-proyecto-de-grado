# Lectura de carnets (ficha 06)

Servicio interno que lee con [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) el número de CI, los nombres y los
apellidos de las dos fotos del carnet. El backend compara lo leído con el registro y la pantalla **Verificación de
identidad** muestra *Coincide*, *No coincide* o *No legible*.

**No demuestra que el carnet sea auténtico.** Si el CI, los nombres y los apellidos coinciden, el carnet está vigente y las dos
caras son del mismo, la cuenta se habilita sola y queda marcada como *Automática*. Ante cualquier duda decide una persona, y
nunca se rechaza a nadie automáticamente. Un administrador puede deshacer una verificación automática: esa cuenta ya no vuelve
a habilitarse sola. Para que todas las revise una persona: `APP_OCR_VERIFICACION_AUTOMATICA=false`.
Las fotos no salen a servicios de terceros, y este servicio no las guarda ni escribe en el log lo que lee.

## Cómo funciona

1. El registro se guarda y responde enseguida; la lectura queda pendiente y se hace en segundo plano.
2. `imagen.py` corrige el giro, recorta y endereza el carnet, y mejora el contraste.
3. `campos.py` ubica los datos. Reconoce el carnet antiguo (`A: NOMBRES APELLIDOS` en el reverso) y el nuevo
   (etiquetas `NOMBRES` / `APELLIDOS` y zona mecánica).
4. Si el servicio está caído se reintenta hasta 5 veces en unas 7 horas; después se muestra que no se pudo leer. La cuenta se puede verificar a
   mano en todo momento.

Al comparar se ignoran tildes, eñes, signos y espacios perdidos (`SYLVANAISABEL`). Una letra o un dígito distinto sí se marca como *No coincide*. Lo leído con
confianza menor a 0,8 se muestra como *No legible*.

El complemento del CI (el `1B` de `4822012-1B`) se compara con la extensión del registro. Si son distintos sale *No
coincide*; si aparece solo en uno de los dos lados sale *Revisar complemento*.

También se lee la fecha de vencimiento, para avisar si el carnet está vencido, y el número del reverso (zona mecánica), para
avisar si las dos fotos parecen de carnets distintos. El carnet antiguo no repite el número en el reverso: ahí no se compara.
Son avisos para quien revisa, no rechazan a nadie.

## Ponerlo a andar

En local no hace falta Docker (el `Dockerfile` es solo para producción). Con Python 3.10 a 3.13, en PowerShell y desde esta carpeta, una sola vez:

```powershell
py -3.13 -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements.txt
.venv\Scripts\python.exe descargar_modelos.py modelos
```

Y cada vez que se quiera usar:

```powershell
$env:OCR_CLAVE="local"; $env:OCR_MODELOS_DIR="modelos"; .venv\Scripts\python.exe -m uvicorn app:app --port 8090 --no-access-log
```

Y en `backend/src/main/resources/application-local.properties`:

```properties
app.ocr.url=http://localhost:8090
app.ocr.clave=local
```

Sin `app.ocr.url` la lectura queda desactivada y todo lo demás funciona igual.

## Producción (Render)

Es un **Web Service** aparte del backend, en el mismo repositorio:

1. New > Web Service, con este repositorio. Runtime: *Docker*. Root Directory: `ocr`. Health Check Path: `/salud`.
2. Necesita **1 GB de memoria**: el pico medido es de unos 510 MB, justo en el límite de los planes de 512 MB. Render no
   ofrece 1 GB; el siguiente plan es de 2 GB (25 USD al mes en diciembre de 2026).
3. En este servicio, la variable `OCR_CLAVE` con una clave larga al azar.
4. En el servicio del backend, `APP_OCR_URL` (la dirección https de este servicio, sin barra final) y `APP_OCR_CLAVE`
   (la misma clave).

El frontend no se configura: solo habla con el backend. Los modelos se descargan al construir la imagen.

## Medir

```powershell
.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
.venv\Scripts\python.exe -m pytest pruebas
$env:OCR_MODELOS_DIR="modelos"; .venv\Scripts\python.exe medir.py
```

`medir.py` cuenta aciertos, errores e ilegibles por campo con carnets ficticios. Con `--carpeta muestras` mide fotos
propias; `muestras/` está excluida de git. Usar solo carnets de personas que lo autorizaron y borrarlos al terminar.

Los ficticios son más fáciles que una foto real: sirven para comparar cambios, no para afirmar qué precisión tendrá el
sistema. Ese dato tiene que salir de carnets autorizados.

El **tiempo de revisión** se guarda solo, al verificar o rechazar, desde que se abre la ficha (se descarta más de una
hora). Para medir sin OCR, quitar `app.ocr.url` y revisar cuentas registradas así. Resultado:

```sql
SELECT con_ocr, count(*) AS revisiones,
       percentile_cont(0.5) WITHIN GROUP (ORDER BY segundos) AS mediana_segundos
FROM tiempo_revision GROUP BY con_ocr;
```

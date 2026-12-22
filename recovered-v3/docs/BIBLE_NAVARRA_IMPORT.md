> Actualización de entrega: la revisión privada código 81 incluye Navarra directamente en la APK, según la petición posterior del responsable. No necesita descargar ni importar el SQLite. El informe original que sigue documenta la entrega anterior código 80; véase [revisión integrada](BIBLE_NAVARRA_BUNDLED.md) para instalación y verificaciones actuales.

# Biblia de Navarra — segunda edición personal

Candidata 5.0.30 Test (versionCode 80), rama `feature/ministerium-biblia-navarra`, derivada del estado acumulado con LIT-011 y los ajustes tipográficos posteriores a 5.0.29. No modifica las ramas originales ni `main`.

## Archivo y derechos

EPUB aportado por el responsable: 12.262.422 bytes; SHA-256 `9b05a6948241f08acaf135f6f9a3b123eeae7dc1532ba9f2c64ba12dfbdecee6`. ZIP íntegro: 6.749 entradas, 34.357.746 bytes descomprimidos, sin entradas cifradas ni manifiesto de cifrado.

La metadata identifica EUNSA, fecha de edición digital 2017-12-15, Facultad de Teología de la Universidad de Navarra, ISBN 9788431355623 y copyright 1997–2016. No se ha aportado permiso de redistribución. El original, el texto transformado, la base SQLite y el MinisteriumTeX completo se conservan fuera del repositorio público y no se incluyen dentro de la APK. El módulo derivado se entrega exclusivamente al mismo usuario para importación personal. La aplicación no presenta este módulo como una publicación autorizada por EUNSA.

## Flujo integrado

1. `import_navarra_epub.py` valida ZIP y límites, lee OPF/spine y el índice original, y extrae unidades bíblicas mediante sus marcadores, no mediante números encontrados en el texto.
2. Produce SQLite semántico con edición, libros, capítulos, versículos, títulos, notas, relaciones, referencias y localizadores originales. Se conserva además el XML original de los documentos para cotejar la extracción. El original EPUB sigue siendo la autoridad editorial de comparación.
3. La exportación MinisteriumTeX utiliza `biblia`, `notabiblica`, `titulobiblico` y `numeracionbiblica`, con IDs persistentes y referencias originales. El compilador existente valida las 44.970 unidades exportadas. Android no compila LaTeX ni muestra el XHTML del EPUB.
4. `BibleModules` instala un archivo local mediante el selector de documentos de Android, verifica estructura/integridad SQLite y metadatos, y conserva el módulo anterior hasta completar la sustitución. Recupera una sustitución interrumpida mediante `.previous`. Las anotaciones personales se almacenan por separado.
5. `BibleModuleReaderActivity` lee `BibleVerse` y las tablas semánticas en un trabajador y presenta vistas Android nativas. Integra preferencias Aa, temas, menú compartido de selección, notas, resaltados, diccionario, lectura en voz alta y Lectio desde la selección.
6. La elección de edición predeterminada persiste en preferencias. La entrada Biblia abre la elegida si está instalada; si falta el módulo, conserva la preferencia y ofrece Jerusalén como alternativa disponible.

## Inventario verificado

- 73 libros y 1.329 unidades de capítulo: incluye el prólogo del Eclesiástico como capítulo 0, identificado así en la fuente.
- 35.569 versículos con identificadores propios de la edición.
- 3.661 encabezados independientes.
- 4.761 notas editoriales; una nota por documento de origen. Ningún enlace a nota apunta a un ID ausente.
- 979 marcas de numeración secundaria conservadas por separado del texto proclamado, con localizador original. No se convierten en equivalencias automáticas con Jerusalén.
- Las introducciones de los 73 libros tienen un enlace editorial comprobado; se recuperan también las continuaciones del documento dividido.
- 311 notas no tienen un enlace directo de versículo comprobado. Se conservan en el índice completo de comentarios; no se les inventa asociación.
- 172 enlaces explícitos no tienen destino de versículo/capítulo verificado. Se conservan como referencias originales y la interfaz indica que no puede resolverlas; no abre un pasaje supuesto.

## Lectura y datos personales

El lector de Navarra es nativo y carece de WebView. Los versículos, notas y encabezados tienen claves de estudio diferenciadas por edición y fuente. La elección predeterminada no modifica las claves históricas `bible:<índice>:<capítulo>` ni mueve notas de Jerusalén a Navarra. Se conserva posición por edición/libro/capítulo y desplazamiento. Las referencias internas verificadas abren otra instancia y permiten volver al punto anterior; señalan temporalmente el versículo de destino.

El texto editorial de las notas está separado del almacén de notas del usuario. La selección bíblica puede iniciar Lectio con texto seleccionado, referencia, edición y ancla explícitos. No se generan meditaciones ni se envían escritos a servicios externos.

La búsqueda de este incremento indica expresamente que consulta la edición instalada activa. Utiliza FTS4, disponible en el Android mínimo admitido; no presupone FTS5. No se modifica el buscador universal para aparentar una búsqueda multiedición que todavía no está integrada.

## Límites expresos

- Jerusalén conserva su lector y enlaces históricos para evitar regresiones; su migración íntegra al nuevo lector sigue pendiente. No se ha eliminado su EPUB ni sus notas.
- El cambio entre ediciones conserva la posición guardada de cada una. La correspondencia automática de pasajes, comparación simultánea y equivalencias de versificación entre ediciones requieren una tabla cotejada y siguen pendientes.
- Planes, referencias antiguas, Leccionario y accesos existentes de Lectio conservan la edición que les dio origen. La predeterminada se aplica a la entrada de Biblioteca bíblica y al nuevo lector; no sustituye textos litúrgicos por otra traducción.
- Mapas e ilustraciones permanecen en el original proporcionado. Este módulo presenta texto, notas y referencias; no ofrece un lector de imágenes o páginas EPUB.
- Es un módulo de importación personal, no un paquete firmado por el editor ni un catálogo remoto de Biblias autorizadas.
- No se ha validado esta candidata en el dispositivo físico del responsable. No se declara terminada la arquitectura multibiblia completa ni las incidencias litúrgicas previas.

## Reproducir y validar

Desde `recovered-v3/`:

```sh
python3 tools/import_navarra_epub.py original.epub navarra-2017.sqlite --tex-output navarra-2017.tex
MINISTERIUM_NAVARRA_EPUB=/ruta/original.epub python3 -m unittest discover -s tools -p 'test_*.py'
MINISTERIUM_NAVARRA_MODULE=/ruta/navarra-2017.sqlite ./gradlew testDebugUnitTest
```

El importador rechaza salidas existentes. No se publican el original ni los ficheros derivados. Las pruebas sintéticas se distribuyen con el código; el cotejo con el corpus real requiere los archivos privados y queda omitido cuando no se proporcionan.

Las pruebas cubren elección predeterminada y retorno a Jerusalén, conservación de anotaciones históricas, lectura nativa sin WebView, restauración de resaltados, paso de edición/ancla/texto a Lectio, rechazo de instalación inválida, recuperación de sustitución interrumpida e instalación/lectura del módulo real con SQLite de Android en Robolectric.

## Instalación y validación física

1. Instalar la APK 5.0.30 Test sobre la anterior, sin desinstalarla.
2. Descargar el módulo SQLite al dispositivo; no instalarlo como si fuese otra APK.
3. Ministerium → Biblia → «Edición: Biblia de Jerusalén · cambiar o instalar» → «Instalar edición local». Elegir el archivo SQLite.
4. En el lector nativo, pulsar «Edición predeterminada» y elegir Biblia de Navarra.
5. Comprobar Génesis 1, un salmo, Eclesiástico (incluido su prólogo), notas, introducciones y referencias. Seleccionar texto, crear un resaltado y reabrir para comprobar su persistencia.
6. Probar Lectio desde la selección; confirmar que indica Navarra y conserva el pasaje escogido.
7. Volver a Jerusalén y comprobar notas y favoritos anteriores. Reiniciar, activar modo avión y comprobar que Navarra sigue disponible y se abre como predeterminada.


## Resultados de esta entrega

- Gradle: `testDebugUnitTest assembleDebug lintDebug`, compilación satisfactoria con Java 17, Gradle 8.13 y SDK 35.
- Android/Robolectric: 108 casos, 106 superados, 2 omitidos, cero fallos y errores. Incluye instalación del módulo real mediante SQLite de Android.
- Python: 11 pruebas superadas proporcionando el EPUB original privado. Exportación MinisteriumTeX validada: 44.970 unidades.
- Validadores Node: 14 de 16 superados. Persisten los fallos anteriores de `validate_combined_mass.mjs` (composición Misa + Hora y selectores bilingües pendientes) y `validate_stabilization_31.mjs` (contrato histórico 3.1.1 y recursos heredados). No se han cambiado para ocultar sus resultados.
- Lint: cero errores y 826 advertencias; no equivale a una validación física.
- APK: `Ministerium-5.0.30-Test-80.apk`, 99.383.410 bytes, SHA-256 `a415332152c66f65b2ee1d8e952dd1316fff603f62eaed6433adbc834970bd9f`.
- Módulo: `Ministerium-Biblia-Navarra-2017-personal.sqlite`, 84.209.664 bytes, SHA-256 `406d57c154ed4ec13e8042bf0549aa90bb088f7dc88f2d51e91f6ac158cdffce`.
- Firma APK: esquemas v1 y v2 válidos, certificado SHA-256 `32d1f69cf4e0c77abf64bb6534c6d8e920cd38a65c60d07e253dbe5f0105e091`, paquete `com.fabri.ministerium.test`, versionCode 80. No se genera otro certificado.
- ZIP, alineación de APK y `PRAGMA integrity_check` del módulo correctos. La APK no contiene el corpus Navarra.
- Ambos archivos se han almacenado en Drive con acceso exclusivo del propietario. Una nueva descarga de cada copia coincide en tamaño y SHA-256 con el original; ZIP e integridad SQLite también comprobados. Los enlaces privados se entregan por conversación, no en el repositorio público.
- Pendientes: instalación real sobre la versión anterior y comprobación física de notas, resaltados, preferencias, temas y modo avión en teléfono/tableta. No se declara validada físicamente esta actualización ni cerradas las incidencias litúrgicas.

# Ministerium, segunda etapa

## Base auditada

La rama local `work/ministerium-hybrid-integral` estaba en `78c1e64`, versión 5.0.10 de prueba, código 60. La compilación de referencia completó assembleDebug y testDebugUnitTest. Se preservó la diferencia previa de saltos de línea en el script del Misal. Los cambios de esta entrega pertenecen a `work/ministerium-stage2`.

El Código y los Comentarios apuntaban al mismo lector. Mi estudio permitía continuar una escritura con una lectura parcial o vacía tras un error de análisis, y marcaba la migración como completada antes de confirmar la escritura. Se conservaron las rutas de datos, identificadores de oraciones, paquete Android de prueba y certificado de actualización.

## Implementación operativa

- **Comentarios del Código.** El acceso de inicio y la sección Derecho abren un buscador y lector nativos exclusivos de la edición comentada. Búsqueda exacta por canon y textual sin distinguir mayúsculas o acentos. Se agrupan las entradas que comparten un comentario. Los enlaces abren el canon consolidado y los cánones reformados muestran la atribución histórica. El corpus carece de autoría estructurada por comentario y de un índice de materias independiente.
- **MinisteriumTeX.** El piloto usa Gloria al Padre como fuente editorial. La transformación comprueba que el texto coincide con el archivo original. El lector nativo y la búsqueda de oraciones consumen el JSON, con respaldo de la fuente anterior si el activo falta o falla la verificación. SQLite contiene un índice FTS4 verificable y se genera como salida editorial. Esta revisión usa JSON en Android. Las anotaciones conservan su clave anterior `prayer:gloria`.
- **Mi estudio.** Una lectura inválida detiene el guardado y la eliminación. El editor mantiene su borrador si falla la escritura. Los registros heredados se deduplican por su identificador. El indicador de migración se guarda después de reemplazar correctamente el archivo.

## Compilar el corpus piloto

```sh
python3 tools/compile_ministerium_tex.py editorial/gloria.tex \
  app/src/main/assets/ministerium-tex/gloria.json /tmp/ministerium-gloria.sqlite \
  --assets app/src/main/assets
```

El formato usa `\documento{id}{título}{idioma}{fuente}{edición}{ruta}` y unidades `\biblia`, `\liturgia`, `\canon`, `\doctrina`, `\devocional` y `\rubrica`, cada una con identificador, referencia y texto. Los identificadores permanecen estables al editar metadatos. Los argumentos admiten texto UTF-8 literal. El transformador procesa solamente esa gramática y comprueba la ruta y el contenido con el corpus empaquetado. Android abre datos ya generados.

## Pendientes explícitos

| Área | Pendiente |
| --- | --- |
| MinisteriumTeX | Migrar los demás corpus, consumir SQLite o Room como repositorio de lectura documental y añadir migraciones de corpus posteriores al esquema 1. |
| Horas | Descomponer los formularios en unidades semánticas, verificar vísperas y precedencias particulares y obtener el propio aprobado de Guayaquil. |
| Biblia y Leccionario | Ampliar perícopas y notas estructuradas, concordancias y referencias recíprocas. Fuente ecuatoriana autorizada y paquetes fechados del Leccionario. |
| Rituales | Índices jerárquicos, ministros, variantes y rúbricas verificadas contra las ediciones. |
| Devocionales | Corpus latino autorizado con identificadores apareados, modalidades paralelas, sincronización de posición y descarga independiente. |
| Derecho | Metadatos verificados de autoría y tesauro de materias para comentarios. |
| Búsqueda universal | Lematización, tesauro, búsqueda de concordancias, alcance configurable y conexión con un catálogo online real. |
| Mesa de estudio | Historial, comparación arbitraria, vínculos con proyectos y exportación normalizada de citas. |
| Mi estudio | Carpetas y proyectos, importación, copias de seguridad y migración unificada de todos los almacenes. |
| Editor | Editor visual y LaTeX, vista previa y exportación a PDF o LaTeX. |
| Híbrido | Catálogo de producción, fuentes autorizadas y preparación completa de las seis categorías. Se conserva el valor predeterminado de 30 días. |
| Interfaz | Auditoría completa de accesibilidad, teléfonos y tabletas, y diseño para escritorio. |

## Verificación de la APK

- Gradle completó `assembleDebug testDebugUnitTest lintDebug`. Pasaron 30 pruebas, incluidas las cuatro nuevas. Lint terminó sin errores y con advertencias.
- Los siete validadores del proyecto y la comparación del piloto con su texto original pasaron.
- Paquete `com.fabri.ministerium.test`, versión `5.0.11-hybrid-preview-test`, código 61, API mínima 23 y objetivo 34. Se verificó la firma con `apksigner` y el JSON editorial dentro del paquete. Falta una prueba de instalación y navegación de esta versión en un dispositivo o emulador.
- SHA-256 de la APK `e91f05ec4d1da679922750598974471c49752e5d9ef856e12991a13d95efae23`.

## Continuación 5.0.12

El lector nativo de la Liturgia de las Horas distingue los elementos reconocibles de los oficios fechados, tanto en recursos locales como en módulos verificados. Conserva el orden y el texto de los párrafos existentes y distingue las rúbricas entre paréntesis y las citas bíblicas independientes reconocidas. La prueba de regresión usa las Laudes locales del 9 de marzo de 2026 y compara cada párrafo con la fuente empaquetada. El reconocimiento se aplica a los encabezados y convenciones de ese corpus. La verificación editorial de todos los formularios y la reorganización litúrgica completa siguen pendientes.

La APK 5.0.12 pasó 31 pruebas y siete validadores. La validación estructural del corpus comprobó 303 fechas exactas y 3165 oficios. Android Lint terminó sin errores y con advertencias. El paquete de prueba conserva el certificado de la 5.0.11, tiene código 62 y requiere API 23 o posterior. Esta versión aún requiere una prueba de instalación y lectura en un dispositivo o emulador.

SHA-256 de la APK `b74894b90be237eeb70809ae8bd19958f44eaba1dce3d43791187a350be2a400`.

## Continuación 5.0.13

- El buscador universal y la Mesa de estudio consultan el índice bíblico local. Un resultado abre el capítulo correspondiente y la comparación usa el capítulo indexado completo. El índice se genera desde el EPUB ya instalado con Python 3 durante la compilación. La propiedad Gradle `ministeriumPython` permite seleccionar otro ejecutable.
- Las asociaciones temáticas son optativas en el buscador y se muestran identificadas en ambas pantallas. Este primer vocabulario reúne cuatro temas, entre ellos amor, caridad, ágape y amor al prójimo. Las coincidencias con la consulta aparecen primero y una misma ubicación aparece una sola vez en los resultados de la biblioteca.
- La Mesa de estudio guarda hasta veinte consultas recientes en el almacenamiento privado local. El usuario puede volver a ejecutarlas o borrar el historial desde la Mesa.
- Quedan pendientes la lematización, un tesauro documentado más amplio, las concordancias y referencias explícitas indexadas, la integración con la biblioteca online y la cobertura de todos los módulos instalados. La búsqueda bíblica textual abre un capítulo y las referencias escritas directamente conservan el acceso por versículo.

La 5.0.13 pasó 33 pruebas y siete validadores. Se comprobó que la APK contiene las 1.328 entradas del índice bíblico, usa el certificado de prueba anterior y conserva API mínima 23. Android Lint terminó sin errores y con advertencias. Queda pendiente una prueba de instalación y navegación de esta versión en un dispositivo o emulador.

SHA-256 de la APK `4b19a7dea7dcf17f6876440fc4c182eee814d8d48ba1f4a617b6db2cbfe53357`.

## Continuación 5.0.14

La captura de las Laudes del 3 de diciembre de 2026 correspondía al lector de la biblioteca local. La navegación del santoral agrupaba los enlaces por archivo, aunque diciembre reúne varias celebraciones en el mismo archivo. El lector nativo también trataba el común entero como si fuera una sola hora. Ahora los enlaces del propio se acotan a su encabezado, y las Laudes y Vísperas de memorias usan la composición por secciones de la biblioteca. El lector resuelve las referencias locales al Benedictus y al Magníficat cuando el destino y su encabezado coinciden.

Se cotejaron la salmodia, el himno y la lectura breve de las Laudes del 3 de diciembre con el formulario publicado en el repositorio de Liturgia de las Horas, revisión `898e863`. La regresión comprueba que la composición local contiene el himno, el texto del Salmo 56, el Benedictus y la oración de san Francisco Javier, y que excluye los salmos 121 y 126 observados en la captura. La comparación se hizo sobre las fuentes disponibles. La APK conserva el corpus ya empaquetado. Sigue pendiente la revisión de todos los formularios, de las variantes estacionales y de la precedencia de las vísperas particulares.

[Formulario consultado](https://github.com/liturgiadelashoras/liturgiadelashoras.github.io/blob/898e863473432b0a11d4041dc52b18ba522d1e23/sync/2026/dic/03/laudes.htm)

La compilación de prueba 5.0.14 pasó 34 pruebas, incluida la regresión de Laudes del jueves 3 de diciembre, y siete validadores. Lint registró 0 errores y 780 advertencias. La APK conserva la firma de Ministerium Test y API mínima 23. Se intentó iniciar un emulador, pero su imagen Android no estaba disponible en el entorno. Queda pendiente la comprobación visual en un dispositivo o emulador.

SHA-256 de la APK `5f7162df807fd8b748ee9061add6fe732fefabe0171d702cfc3cee5364eb5098`.

## Continuación 5.0.15

`editorial/horas.tex` define seis formularios de la biblioteca fechada. El piloto incluye Laudes, Vísperas y Oficio de lectura del 9 de marzo y 6 de mayo de 2026. Cada comando `\seccion{id}{tipo}{inicio}{fin}` delimita un rango de párrafos de su fuente. El compilador exige rangos continuos, cobertura completa e identificadores únicos. Genera un índice JSON con el SHA-256 de cada oficio que Android valida antes de mostrar las secciones. El contenido permanece en sus activos originales. Los formularios fuera del piloto conservan su lector anterior.

```sh
python3 tools/compile_hours_tex.py editorial/horas.tex app/src/main/assets/hours-daily \
  app/src/main/assets/ministerium-tex/horas.json
```

Este piloto ensambla las secciones verificadas de un solo formulario por hora. Queda pendiente extenderlo al resto del corpus y sustituir de forma gradual la composición entre temporal, propio y común, incluidos los módulos descargados y las precedencias particulares.

La 5.0.15 pasó 34 pruebas y siete validadores. El caso de regresión reconstruyó los seis formularios y comparó sus párrafos con el corpus entregado. El compilador rechazó cinco entradas inválidas. Lint reportó 0 errores y 780 advertencias. Se verificó el índice editorial dentro de la APK firmada y la coincidencia del SHA-256 en Drive. La comprobación visual en Android sigue pendiente.

SHA-256 de la APK `881059d6d941f8040511a4a7174d00147ad6fe6e6504e9f86587e209b99bbf50`.

## Continuación 5.0.16

El lector de la biblioteca local resuelve los enlaces inmediatamente posteriores a un encabezado de himno. Comprueba que los destinos estén dentro del volumen y que el primer verso corresponda al título enlazado. Cada alternativa queda separada por los límites del texto original. Cuando todas se pueden resolver, el lector muestra una a la vez y la selección se conserva al recrear la pantalla. Si un enlace no se puede comprobar, se conserva la presentación previa.

La regresión recorre Laudes y Vísperas del temporal de Adviento en dos fechas, el 3 y el 4 de diciembre de 2026. Comprueba los títulos, los versos y la separación de ambas alternativas. También comprueba que el subtítulo del Salmo 40 no se clasifica como oración conclusiva. Queda pendiente incorporar las alternativas que se presentan con otra estructura editorial y extender la revisión a todos los volúmenes y módulos fechados.

La 5.0.16 pasó 35 pruebas y siete validadores. Lint terminó sin errores y con advertencias. Se verificaron la firma de Ministerium Test, el código de versión 66 y el SHA-256 de la copia privada en Drive. Queda pendiente probar visualmente el diálogo en un dispositivo.

SHA-256 de la APK `d54b14c6542a159a2b97c738841599d9faacf162121b7c9f2c83883afba8504e`.

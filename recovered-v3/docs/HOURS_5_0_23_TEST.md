# Salmodia en Ministerium 5.0.23 Test

## Qué cambia

El lector agrupa un salmo o cántico cuando reconoce su encabezado y las antífonas inicial y final coinciden. Conserva los bloques originales y su orden dentro de la unidad, incluidas las sentencias, estrofas y doxología cuando la fuente las señala. Los encabezados ambiguos y las unidades sin cierre comprobable conservan su presentación anterior. La agrupación opera sobre el documento que entrega el compositor y preserva las anclas existentes.

MinisteriumTeX incorpora `unidadsalmodica` para declarar los límites, encabezado y doxología de una unidad. El compilador coteja esos límites y antífonas con la fuente. El piloto declara el Salmo 83, el cántico de Isaías y el Salmo 95 en las Laudes del 9 de marzo de 2026. El lector usa los intervalos para distinguir antífonas y encabezados dentro del texto original, conservando el identificador y los desplazamientos de la sección ya publicados.

En Laudes, cuando se reza como primera hora y el salmo invitatorio elegido es 99, 66 o 23, se sustituye por el 94 únicamente si la coincidencia corresponde a una unidad salmódica delimitada y única. Se conservan las antífonas de Laudes y las anclas de los bloques restantes. El Salmo 94 procede del Invitatorio local ya cotejado. Si la segmentación no permite sustituirlo con seguridad, la opción que coincide queda fuera del selector. Las tres modalidades de celebración se conservan.

## Cobertura offline

La auditoría incluye el formulario predeterminado de cada fecha empaquetada. Comprueba que cada archivo exista, que su fecha y hora coincidan y que contenga texto. Las variantes de una celebración no completan entre sí un formulario.

| Período | Ocho horas | Siete horas | Sin oficio fechado |
| --- | ---: | ---: | ---: |
| Año civil 2026 | 260 | 43 | 62 |
| Año litúrgico 2026–2027, del 29/11/2026 al 27/11/2027 | 0 | 0 | 364 |
| Año civil 2027 | 0 | 0 | 365 |

Las 43 fechas parciales de 2026 carecen del Invitatorio fechado. Se puede reproducir el recuento con `python tools/audit_hours_packaged.py` y listar las fechas con `--details`. El calendario de Ecuador incluido corresponde a 2026. Los módulos instalados por separado y las celebraciones de la biblioteca general quedan fuera de este recuento.

El repositorio comparativo de Liturgiadelashoras presenta ediciones fechadas hasta 2026 bajo `sync/` en la revisión examinada. En la muestra de Laudes del 9 de marzo de 2026, la secuencia de la referencia distingue las antífonas, el Salmo 83, el cántico y el Salmo 95. La muestra documenta el orden, no una equivalencia editorial para todo el año. No se incorporaron textos externos en este incremento. [Árbol comparativo auditado](https://github.com/liturgiadelashoras/liturgiadelashoras.github.io/tree/898e863473432b0a11d4041dc52b18ba522d1e23/sync)

## Validación automatizada

Pasaron 59 pruebas y siete validadores. Se reprodujo el JSON editorial y se verificaron la sustitución de una unidad, sus anclas y el rechazo de límites ambiguos. La regresión de formularios usa recursos de Navidad, Cuaresma, Pascua, memoria, fiesta y solemnidad. Las regresiones de Adviento del Invitatorio siguen en la suite. La agrupación de las Laudes de Adviento queda pendiente de cotejo físico.

La APK de 98.493.335 bytes conserva el paquete y el certificado de la 5.0.22 y lleva el código de versión 73. Su SHA-256 es `beaed1bd781233f6db873a9e08b95d30842d6f5014dbbdfaa5bd003712093ff5`.

## Prueba manual

1. Actualiza encima de 5.0.22 Test. Activa modo avión y abre Laudes y Vísperas. Busca la antífona antes y después de cada salmo y cántico y comprueba que los resaltados que ya tenías sigan en el mismo texto.
2. En Laudes del 9 de marzo de 2026 desde el repositorio diario, comprueba los límites y la presentación de las tres unidades editoriales.
3. En un formulario con Salmo 99, 66 o 23 delimitado, activa el Invitatorio como primera hora y elige ese salmo. Debe aparecer el 94 en su lugar dentro de Laudes, rodeado por las antífonas de Laudes. Comprueba que al elegir otro salmo se restaure la unidad original.
4. Repite las comprobaciones de la 5.0.22 para el 4, 16 y 17 de diciembre. Comprueba la selección de himnos, la navegación por secciones y el cierre en las tres modalidades. [Guía 5.0.22](HOURS_5_0_22_TEST.md)

Quedan pendientes el cotejo físico, el caso de sustitución cuando el Invitatorio se rezó en un lector separado, las salmodias sin límites verificables, la composición integral entre temporal, propio y común y la auditoría fecha por fecha del acceso mediante la biblioteca general en 2027.

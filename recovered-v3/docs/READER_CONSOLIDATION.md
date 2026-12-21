# Consolidación de lectores: primer incremento

Base: 5.0.28 Test, rama de trabajo `fix/lit-011`. No cambia la versión, el paquete, la firma ni los esquemas de almacenamiento. Este incremento no retira todavía todas las implementaciones antiguas ni corrige LIT-011.

## Hallazgos y correcciones

- El panel global abría `HoursTodayActivity`, mientras Inicio utiliza Horas V5. Ahora abre `HoursV5Activity`. Inicio vuelve a `MainActivityV5` conservando las banderas para reutilizar la pantalla.
- El calendario también abría el itinerario anterior. Ahora conserva año/mes/día mediante los extras del selector V5.
- Completas nativas tenía textos seleccionables sin conexión a `TextViewReaderChrome`. Ahora usa el mismo menú, almacén y restauración de resaltados que los otros lectores nativos.
- Copiar y compartir dependían del menú que proporcionase Android. El componente nativo común registra ambas acciones con los identificadores de plataforma, reutiliza las existentes y comparte exclusivamente el fragmento seleccionado.
- Las nuevas anotaciones de Completas se identifican por fecha, función y título de la unidad. No dependen de los desplazamientos de pantalla ni del texto completo. Las alternativas con distinto título conservan espacios de anotación independientes. Una futura modificación de títulos/estructura deberá proporcionar alias de migración; este incremento no modifica los títulos del corpus.

## Inventario de compatibilidad

| Ruta o componente | Situación y condición de retirada |
| --- | --- |
| Horas V5 / Completas V5 | Lectores nativos; menú común de estudio conectado. |
| Biblia, Misa y secciones del Misal | WebView con `UniversalSelectionMenu`; no equivalen a un corpus ya migrado íntegramente a MinisteriumTeX. |
| Documentos, oraciones, rituales, examen y texto por páginas | Componentes nativos con `TextViewReaderChrome`. Falta validación visual exhaustiva de cada recorrido. |
| Horas bilingües / latinas | La selección compartida se conecta directamente o por `ReaderChrome`. Pendientes cotejo del corpus y migración semántica latina. |
| `HoursTocActivity` → `HoursReaderActivity` | Aún sirve índices de tomos, comunes, devocionales, documentos y diccionarios. Necesita sustitución semántica por tipo de contenido. |
| Favoritos / última lectura | Conservan destinos antiguos y claves `hours:<volumen>:toc:<índice>` o `hours:<volumen>:<archivo>:<fragmento>`. Requieren adaptación de destinos y compatibilidad de anclas antes de retirar la Activity. |
| Recordatorios / `HoursTodayActivity` | Continúan aceptando la hora solicitada por la notificación. Falta migrar la apertura automática de esa hora y las funciones de consulta manual, intenciones y oficio combinado. |
| PDF | Anotaciones por página en su propio modelo; el menú de selección textual universal no está garantizado para páginas escaneadas. |

Los EPUB pueden seguir sirviendo como fuente de importación. El objetivo es retirar su presentación antigua cuando el adaptador semántico preserve texto, alternativas, remisiones y datos personales. Cambiar únicamente la Activity destino de todos los enlaces no garantiza esas condiciones.

## Liturgia y fuentes

Los cinco PDF enviados están inventariados en los informes `LIT-CORPUS-001-*`. Se mantienen como fuentes de cotejo, con edición y condiciones de uso separadas. No se han incorporado textos nuevos ni PDF al repositorio con este incremento.

LIT-011 sigue abierta: del 17 al 24 de diciembre, el índice de Adviento no expone las horas internas fechadas, y estas requieren composición mediante remisiones. Es necesario resolver los dos ciclos de lectura, los textos particulares, el salterio y las partes comunes. Habilitar horas con fragmentos incompletos o mostrar el capítulo entero no sería una corrección. Véase `LIT-011.md`.

## Pruebas y validación física

`ModernReaderRoutesTest` reproduce la navegación global antigua y la apertura desde calendario, verifica copiar/compartir sin duplicaciones y guarda un resaltado de Completas para restaurarlo en una nueva instancia. `ReaderSelectionRegressionTest` conserva los casos de selección repetida, rangos independientes, eliminación y restauración. `HoursConclusionTest` protege las conclusiones existentes.

Resultados automatizados en JDK 17 / Gradle 8.13 / Robolectric Android 28, con dependencias offline:

- Suite completa `testDebugUnitTest`: 88 casos, 86 superados, 2 omitidos por su condición de auditoría; sin fallos ni errores.
- Después de añadir la comprobación de la fecha del calendario: `ModernReaderRoutesTest`, 4 casos superados. Incluye las tres regresiones ya presentes en la ejecución completa.
- `validate_project.mjs`, `validate_v5.mjs` y `validate_content.mjs`: superados.
- No se ha ejecutado una instalación física, no se ha recompilado una APK y estos resultados no validan la fidelidad litúrgica integral.

En teléfono/tableta: comprobar ambos accesos a Horas, una fecha elegida en calendario, copiar/compartir un fragmento de Completas, subrayarlo, cerrar y reabrir la misma fecha, editar/eliminar el resaltado y verificar las alternativas de himnos. Repetir en modo avión y con los tres temas. Estas comprobaciones físicas no se han ejecutado con este incremento.

## Pendiente antes de la retirada completa

1. Migrar consulta libre de comunes, difuntos y tomos con límites semánticos verificables.
2. Adaptar favoritos y reanudación, manteniendo las claves históricas y los rangos existentes.
3. Conservar funciones del selector antiguo (intenciones, oficio combinado y hora de recordatorio).
4. Resolver LIT-011 y verificar LIT-001 con biblioteca local y el contenido finalmente renderizado.
5. Auditar acciones de selección y restauración en cada módulo, incluidos latín, PDF y recursos personales.
6. Incorporar futuras Biblias únicamente tras examinar los originales, la versificación y los derechos; mantener independiente el trabajo multibiblia.

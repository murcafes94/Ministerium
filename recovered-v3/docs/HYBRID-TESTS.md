# Informe de pruebas de Ministerium Hybrid

| Comprobación | Resultado |
| --- | --- |
| Referencia de `8b9bdc6` | `assembleDebug` correcto con Gradle 6.7.1, JDK 11 y SDK 30 en un worktree separado. |
| Compilación de Hybrid | `assembleDebug`, `testDebugUnitTest` y `lintDebug` correctos con Gradle 8.13, JDK 17 y SDK 35. |
| JUnit y Robolectric | 19 pruebas aprobadas, 0 fallos y 0 omitidas. |
| Lint | 0 errores, 775 advertencias. |
| Contratos estáticos | Pasaron los siete validadores de proyecto, contenido, oración, calendario, distribución, V5 y leccionario. |
| Oficios diarios | El importador y su validador procesaron 303 fechas exactas y 3.165 oficios del corpus fijado. |
| Calendario nacional de 2027 | Consulta del ICS publicado por GCatholic. Se comprobaron 365 fechas únicas, del 1 de enero al 31 de diciembre, en 495 eventos. |
| Activos del APK | Todos los activos declarados como empaquetados están presentes. Se verificó la ausencia del EPUB y del directorio de textos del Misal completo. |
| Emulador Android 9 (API 28) | Instalación de la APK final, pantalla de inicio y apertura del texto del Invitatorio con Wi-Fi y datos móviles desactivados. El arranque en frío superó la espera inicial de ADB y después mostró la pantalla. |
| Firma del APK | `apksigner` verificó un firmante y los esquemas v1 y v2. `aapt` confirmó paquete de prueba, etiqueta, versión y lanzador. |

## Cobertura automatizada

| Suite | Pruebas | Alcance |
| --- | ---: | --- |
| `StaticTopBarControllerTest` | 5 | Cabecera fija y márgenes de lectura en distintos tamaños. |
| `HybridHomeTest` | 2 | Arranque del inicio en perfiles de móvil y tablet, accesos conservados y etiqueta de prueba. |
| `LiturgicalPrecedenceTest` | 2 | Conmemoración facultativa y fiesta dominical asignada por el calendario. |
| `LectionaryAdventBoundaryTest` | 1 | Cambio de ciclo en el límite de Adviento. |
| `ReferenceIdTest` | 2 | Identificadores y límites básicos de referencias. |
| `ModuleCatalogMigrationTest` | 1 | Migración de una base SQLite v1 con metadatos existentes y comprobación de todos los campos. |
| `ModuleTransferTest` | 3 | Firma RSA, reanudación por rango tras cancelación y rechazo de SHA-256 incorrecto. |
| `OfflinePreparationTest` | 2 | Períodos admitidos, valor predeterminado y preparación en modo offline. |
| `PdfAnnotationTest` | 1 | Persistencia de coordenadas y lectura de anotaciones antiguas. |

La transferencia de módulos se verificó con una conexión HTTP simulada y una clave generada por el test. Queda por validar la publicación real con su servidor y clave pública. La suite no cubre gestos PDF ni flujos completos en hardware físico. El propio de Guayaquil y los textos litúrgicos para las fechas sin fuente verificada quedan fuera de la cobertura.

## Huella del artefacto

```text
1d3d9397bd8317a6615f3b74dd8dcd6e5e4d2395a4d8e8a2f2c302519d28af19  Ministerium-Hybrid-5.0.6-test.apk
```

## Verificación 5.0.7

Gradle ejecutó assembleDebug, testDebugUnitTest y lintDebug con éxito. Pasaron 20 pruebas y los siete validadores estáticos. La prueba nueva verifica que el lector abre un documento de texto, rechaza una ruta fuera del formato permitido y detecta un archivo modificado. Se verificaron la firma de la APK, la integridad de los activos declarados y la ausencia del Misal completo. La prueba en emulador descrita arriba corresponde a 5.0.6.

SHA-256 de Ministerium-Hybrid-5.0.7-test.apk: 20e9061320da31e76e99e14cdda5bc5beea0bf0bf930e1d516bc927b61bd9c01

## Verificación 5.0.8

Gradle completó assembleDebug, testDebugUnitTest y lintDebug. Pasaron 21 pruebas, los siete validadores estáticos y la comprobación de firma y activos. La prueba nueva cubre referencias bíblicas, del Catecismo y del Derecho Canónico seleccionadas con paréntesis o espacios tipográficos, además de rangos inválidos. La APK conserva la exclusión del Misal completo. Esta revisión no incluye una ejecución en dispositivo.

SHA-256 de Ministerium-Hybrid-5.0.8-test.apk: 5233677531e8623cbba5c22685ff1ffe3446b8102f458306e007d1a06d7e37a3

## Verificación 5.0.9

Pasaron 22 pruebas, los siete validadores estáticos y Lint. La prueba de integración registra un ZIP en Room, abre un oficio local y verifica que se descarten rutas de otras fechas o entradas ausentes y que un ZIP alterado no se abra. El empaquetador se probó con los 31 días de enero de 2026 del corpus existente y unzip validó el resultado. La firma de la APK y la exclusión del Misal completo se comprobaron sobre el archivo final. La descarga desde un catálogo real y la ejecución en dispositivo siguen pendientes para esta revisión.

SHA-256 de Ministerium-Hybrid-5.0.9-test.apk: 526f31bdf47f5278d74057d8ac53d96a259601dc10e19960186c95c837acdc12

## Verificación 5.0.10

Pasaron 26 pruebas, los siete validadores estáticos y Lint. Se verificaron la firma de la APK final, su SHA-256 y la exclusión del Misal completo. La prueba de preparación offline recorre 365 fechas sin red y comprueba los 365 días del calendario empaquetado de 2026.

En el emulador Android 9 se instaló la 5.0.10 sobre la 5.0.9. Los archivos de prueba de favoritos, plan, fecha, notas y subrayados conservaron su SHA-256. Con Wi-Fi y datos móviles apagados se abrió Laudes del 11 de octubre de 2026, se cambió a II Vísperas en la misma fecha y **Hoy** volvió a la fecha del dispositivo. Se comprobaron los controles de fecha con escala de texto 1,3 y con un ancho de tablet simulado. Un gesto en el PDF dejó un subrayado persistido.

Una traza de la búsqueda offline mostró trabajo repetido al localizar rangos en rituales. La búsqueda ahora lee e indexa cada ritual una vez. La APK final también empaqueta 5.818 fragmentos del índice del Magisterio. En el emulador, la búsqueda de «oración» pasó de seguir pendiente tras más de 90 segundos a mostrar 120 resultados dentro de los 50 segundos de observación. Estas cifras corresponden al emulador por software. Quedan por medir el rendimiento en dispositivos físicos y la preparación con descargas desde un catálogo real. La comprobación de paneles en esta revisión se limitó a la llegada de resultados de búsqueda.

SHA-256 de Ministerium-Hybrid-5.0.10-test.apk: 0bdada4d5591dc1c8193be57c285ce72688e770e62723dde7937e3ac2c962eb9

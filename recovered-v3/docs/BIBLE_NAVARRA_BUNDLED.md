# Navarra incluida en la APK privada — 5.0.30 Test, código 81

## Cambio solicitado

Sustituye la entrega anterior de dos archivos por una APK privada que contiene el módulo semántico Navarra. No requiere importar un EPUB ni un SQLite. Se mantiene el lector nativo MinisteriumTeX, sin WebView para Navarra, las notas editoriales, el menú de estudio y los identificadores de anotaciones definidos en el código 80.

Al abrir Biblia por primera vez, se prepara automáticamente la copia de lectura en almacenamiento interno mediante un trabajador; se descomprime el paquete XZ con límite de memoria, se comprueba su SHA-256, se reconstruye FTS4 y se valida la estructura SQLite antes de publicarla. No exige conexión. La interfaz muestra el progreso y permite reintentar si falla; la biblioteca anterior se conserva. Una edición Navarra ya instalada no se sustituye automáticamente, evitando reasignaciones de anotaciones. La preferencia existente de Biblia predeterminada se mantiene.

## Compilación reproducible sin publicar el corpus

El original y el módulo derivado permanecen fuera del repositorio. Solo la compilación privada solicitada incluye la fuente proporcionada por el responsable. No se publica esta APK en GitHub Releases ni se atribuye autorización editorial de redistribución. Los permisos editoriales generales siguen sin aportarse.

```sh
MINISTERIUM_BUNDLED_NAVARRA=/ruta/privada/navarra-2017.sqlite ./gradlew assembleDebug
```

La configuración de firma externa anterior sigue siendo necesaria para obtener una actualización compatible. `preparePrivateBibleAssets` incorpora el módulo al directorio generado de assets y calcula su huella. Sin la variable, el corpus no se incluye; la tarea elimina también cualquier salida privada residual de una compilación anterior. No hay un corpus protegido versionado en Git.

Maestro editorial privado conservado, sin modificar: 84.209.664 bytes; SHA-256 `406d57c154ed4ec13e8042bf0549aa90bb088f7dc88f2d51e91f6ac158cdffce`. El [informe de extracción](BIBLE_NAVARRA_IMPORT.md) conserva el inventario de 73 libros, notas y limitaciones editoriales de la entrega anterior.

## Proyección nativa optimizada

El paquete inicial de 120.959.730 bytes superaba el límite de 100 MiB del conector de Drive. La entrega optimizada conserva byte por byte todas las filas de libros, versículos, encabezados, notas, asociaciones, referencias y numeración secundaria; el preparador compara esas tablas con el maestro y falla si difieren. Conserva también los 455 documentos de introducción enlazados, con sus cuerpos íntegros.

El XML editorial duplicado y los cuerpos documentales que el lector nativo no consulta permanecen en el maestro y EPUB originales, fuera de la APK. No se elimina ningún versículo, nota, referencia ni introducción del lector. El índice FTS4 se reconstruye localmente a partir de los versículos, con la misma definición, antes de que Navarra aparezca como disponible. El APK contiene una proyección XZ y su huella; Android no analiza ni renderiza EPUB ni compila LaTeX.

Se utiliza XZ for Java 1.10 (`org.tukaani:xz`, licencia 0BSD) para la descompresión offline. El instalador trabaja en almacenamiento temporal y solo publica el módulo tras verificarlo; conserva copias personales existentes y sus anclas.

## Validación física requerida

1. Instalar esta APK sobre la anterior, sin desinstalar Ministerium Test.
2. Activar modo avión y abrir Biblia. Esperar a la preparación automática inicial.
3. Pulsar el selector de edición y elegir Navarra como predeterminada. No se necesita el botón «Instalar edición local».
4. Abrir Génesis, Salmos y Eclesiástico; comprobar introducciones, notas, selección, resaltados y Lectio.
5. Reiniciar y comprobar la edición predeterminada, posición y anotaciones.
6. Volver a Jerusalén y comprobar los datos anteriores; revisar también las Horas y los ajustes tipográficos incluidos en 5.0.30.

Se conserva el paquete `com.fabri.ministerium.test`, el certificado y la versión visible 5.0.30. El código interno aumenta de 80 a 81 para permitir la actualización. La validación física y la arquitectura multibiblia completa siguen pendientes. No se declaran cerradas incidencias litúrgicas por este cambio de empaquetado.


## Resultados automatizados

- 113 casos Android/Robolectric: 111 superados, 2 omitidos, sin fallos ni errores. Incluyen preparación automática desde la APK sin selector de archivos, reconstrucción FTS4 con 35.569 versículos, conservación de 4.761 notas y consulta local real. Se conservan las pruebas de actualización de preferencias y anotaciones históricas.
- 11 pruebas Python superadas con el EPUB original privado disponible. El preparador de la proyección verifica todas las filas de las siete tablas nativas y los cuerpos de las 455 piezas de introducción contra el maestro.
- 14 de 16 validadores Node superados. Persisten los fallos históricos de `validate_combined_mass.mjs` y `validate_stabilization_31.mjs`, descritos en el informe previo; no se han ocultado.
- La validación física sobre la tableta sigue pendiente. La reconstrucción de búsqueda y el tiempo de preparación no se han medido en el dispositivo del responsable.


## Artefacto final

`Ministerium-5.0.30-Test-81-Navarra-incluida.apk`: 102.936.930 bytes.

SHA-256: `f10f6f4f908d64d265c196d5073241f1fa39362ef43719810168a48b132ac457`.

La firma v1/v2 es válida; certificado SHA-256 `32d1f69cf4e0c77abf64bb6534c6d8e920cd38a65c60d07e253dbe5f0105e091`, igual al anterior. Paquete `com.fabri.ministerium.test`, versión visible `5.0.30-hybrid-preview-test`, código 81, Android mínimo 23, objetivo 34. ZIP y alineación verificados. Lint: cero errores y 826 advertencias.

La proyección incluida ocupa 23.539.712 bytes descomprimida y 4.237.196 bytes XZ; SHA-256 descomprimido `dd7c69fd0caa9cf14042dc7ddccd4f4ff36e860c41366ce8a08aa15a1b6dfbce`. No es el mismo fichero que el maestro editorial completo y conserva sus identificadores de fuente y versificación. La primera preparación crea el índice de búsqueda antes de publicar la base local.

El empaquetado final se regeneró sin el estado incremental del APK, para eliminar huecos de entradas sustituidas. No se ha recortado funcionalidad para alcanzar el límite de subida. La entrega sigue siendo privada y no se incorpora el corpus ni la APK protegida al repositorio público.

La copia de Drive figura como no compartida, con permiso exclusivo del propietario. Una descarga nueva de esa misma copia coincide en tamaño y SHA-256 con el archivo de compilación; su ZIP también es íntegro. Se comprobó además que preparar los assets sin `MINISTERIUM_BUNDLED_NAVARRA` elimina todos los recursos bíblicos privados generados. Los enlaces privados se entregan únicamente por conversación.

Los dos casos omitidos son `Lit001RegressionTest.auditPublicationAgainstTheOfflineOrdo` y `Lit001RegressionTest.importedFormRendersOfflineAfterReaderRecreation`; no se consideran comprobados en esta ejecución.

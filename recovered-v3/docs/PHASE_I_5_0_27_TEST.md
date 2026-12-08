# Fase I de Ministerium 5.0.27 Test

## Auditoría de la base

Base acumulativa `ca48ef8` en `main`, Android 6.0+, SDK de compilación 35 y objetivo 34. La validación física de 5.0.26 es parcial. Los lectores HTML/EPUB mantienen sus motores y anclas. Horas V5 utiliza controles y texto nativos. Biblia y varios lectores HTML comparten ReaderChrome, ReaderPreferences y UniversalSelectionMenu. Los ajustes ya usan SharedPreferences. El diario, las anotaciones y los módulos mantienen sus almacenes independientes.

El catálogo abría su TSV y recorría sus entradas en el hilo principal. La consulta flotante creaba hilos por petición, omitía la fuente teológica y volvía a preparar las mismas tarjetas. Se conserva el mapa exacto y se construye una lista ordenada una sola vez por fuente. Cada prefijo comienza en su límite inferior binario, con coincidencias internas como búsqueda secundaria. La interfaz cancela peticiones antiguas y descarta resultados obsoletos. La caché de tarjetas tiene 32 consultas. FTS5 queda para evaluar con Lexicon y paquetes externos. La carga fría y la extracción de artículos siguen dependiendo del tamaño de los TSV y de la edición.

## Matriz de lectores

| Ruta | Configuración en esta entrega | Validación pendiente |
| --- | --- | --- |
| Horas V5 y pantallas que usan NativeUi | Panel rápido y actualización in situ de elementos registrados | Paleta por elemento, anclas con cambios grandes y rotación |
| Biblia, Horas HTML, Liturgia Horarum, Derecho Canónico, Leccionario, Misal por secciones, rituales, oraciones y documentos con ReaderChrome | Panel rápido, preferencias comunes y paleta base del documento | Fondos y colores internos de cada EPUB, posiciones y fórmulas en todos los temas |
| Lectio, PDF, documentos personales y web externa | Preferencias de cada pantalla según su implementación existente | Integración universal y política de estilos para web |
| Diccionarios | Navegación local y lector de artículos existente | Latencia y memoria por fuente en teléfonos modestos |

El panel ofrece tamaño, interlineado, familia, margen y tema usando las claves existentes. Siguen pendientes la aplicación universal de espaciado, ancho, alineación y preferencias semánticas de rúbricas, referencias y versículos. Los márgenes y anchos del WebView se mantienen vinculados al perfil existente.

## Validación física

1. Instalar encima de 5.0.26 con notas, resaltados, citas, favoritos, oraciones y lectios de prueba. Verificar cada elemento y su posición. Probar también una instalación limpia sin datos para comprobar el recorrido, omitirlo y abrirlo desde Ajustes.
2. Abrir Biblia y Horas en modo avión. Consultar una palabra con tilde y un plural, cambiar de consulta rápidamente y cerrar el panel mientras busca. Verificar que el texto conserve su posición. Medir desde el toque hasta la primera tarjeta en frío y repitiendo la consulta, con el modelo del equipo, Android y memoria disponible.
3. En teléfono y tableta, vertical y horizontal, alternar temas, tamaño, interlineado y márgenes desde Aa. Comprobar contraste de enlaces, resaltados y rúbricas, estrofas, tablas, posición y navegación atrás. Reiniciar y verificar persistencia.
4. Desde Ajustes abrir cobertura, conectividad y biblioteca. Abrir cada borrador de GitHub y revisar sus campos sin publicarlo. Confirmar el funcionamiento habitual offline de Liturgia, Biblia, Derecho Canónico y Lectio.

## Plan maestro

Scriptorium como editor universal inspirado en NotCan y Communio como sistema de exportación y compartición. Rediseño de Lectio con invocación completa y oración personal opcional. Oraciones personales en Oraciones. Preparación de rituales desde DOCX y Liturgia Horarum mediante MinisteriumTeX. Multibiblia con evaluación de Jerusalén, Navarra, Straubinger y una edición juvenil. Lexicon especializado y biblioteca como gestor local. Patrística en Ministerium Web con consultas contextuales en Biblia, Lectio, homilías, reflexiones y Mi estudio, conservando el ciclo del Oficio de lectura. Preparación de homilías, modos pastoral y celebración, herramientas académicas, copias generales y cifrado de la base activa de Lectio quedan pendientes.

## Medición de búsqueda

Ensayo de laboratorio con JDK 17 en Linux, TSV RAE empaquetado de 85.811 entradas y lista ya cargada. Se comparó el recorrido lineal anterior con `BibleDictionaryRepository.searchSorted` de la candidata. Límite de 120 resultados, 90 repeticiones de calentamiento y mediana de 100 consultas por término.

| Consulta | Anterior | Actual |
| --- | ---: | ---: |
| Prefijo frecuente `pre` | 0,410 ms | 0,006 ms |
| Término `caridad` | 2,882 ms | 1,478 ms |
| Término ausente `zzzz` | 3,416 ms | 1,755 ms |

Construcción de entradas a partir del TSV en el ensayo: 1.489,7 ms. Ordenación adicional: 47,8 ms. El coste inicial ahora se asume fuera del hilo de interfaz. Las consultas escasas o sin resultado mantienen un recorrido para coincidencias internas. Estas cifras excluyen el tiempo de abrir la tarjeta, extraer artículos, renderizar y medir memoria en Android. Las metas de latencia contextual se mantienen pendientes de verificación en un dispositivo.

## Resultados y distribución

- Gradle `testDebugUnitTest assembleDebug lintDebug` completado. 77 pruebas Android/JVM, 0 fallos. Lint reportó 0 errores y 812 advertencias.
- Superados 12 validadores del proyecto y 6 pruebas Python. Verificadas las salidas editoriales de Gloria, conclusiones e Invitatorio. El validador diario comprobó 303 fechas exactas y 3.165 oficios.
- APK alineada, ZIP íntegro, firma v1/v2 verificada, paquete `com.fabri.ministerium.test`, código 77, Android mínimo 6.0. Certificado SHA-256 `32d1f69cf4e0c77abf64bb6534c6d8e920cd38a65c60d07e253dbe5f0105e091`, correspondiente a la 5.0.26 Test.
- Los archivos de recursos de la 5.0.26 conservan sus CRC, salvo el manifiesto de paquete actualizado. Se agregó el changelog. La candidata reutiliza los almacenes existentes y sus esquemas.
- APK de 98.569.007 bytes. SHA-256 `fb63884702bd1d386ad885a413088c0916b0767e97c061c01a792b7fcddbbef7`.
- Quedan pendientes capturas de la candidata, instalación real sobre 5.0.26 con datos de prueba y medición contextual en frío y caliente en Android. El entorno de prueba no dispone de un dispositivo conectado y falta la imagen del emulador configurado. La candidata se mantiene en `work/5.0.27` hasta verificar esas comprobaciones.

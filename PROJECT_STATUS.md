# Estado de Ministerium Hybrid

## Versión y rama

La versión candidata es **5.0.30-hybrid-preview**, código 81. La variante instalable se identifica como `5.0.30-hybrid-preview-test` y usa el paquete `com.fabri.ministerium.test`. Requiere Android 6.0 o posterior, usa SDK objetivo 34 y compila con SDK 35. La rama oficial de integración es `main`.

La 5.0.26 Test tiene validación física parcial favorable comunicada por el responsable. Su auditoría integral sigue pendiente.

## Principios del proyecto

Aplicación católica gratuita y sin fin comercial para oración, formación, estudio y servicio pastoral, con fidelidad bíblica, litúrgica y doctrinal, uso offline prioritario y privacidad de los escritos. Se priorizan la facilidad de uso, el rendimiento en equipos modestos y la conservación de datos y funciones. El proyecto se mantiene libre de publicidad y suscripciones comerciales.

La [auditoría, matriz de lectores y guía de prueba de Fase I](recovered-v3/docs/PHASE_I_5_0_27_TEST.md) detallan el alcance de esta candidata.

## Incidencia LIT-001

La candidata 5.0.28 Test incorpora la selección de formularios fechados según el Ordo y permite forzar la biblioteca local. Recupera las horas internas del propio y distingue la ausencia del Invitatorio propio del 8 de diciembre en el Santoral distribuido. La revisión del corpus de diciembre sigue reservada a la auditoría. La validación en la tableta y la cobertura de 2027 siguen pendientes. [Informe, inventario y protocolo](recovered-v3/docs/LIT-001.md).

## Consolidación de lectores en desarrollo

La rama `fix/lit-011` incorpora el primer incremento de navegación y selección compartida: calendario y panel global abren Horas V5, Completas nativas conecta el menú de estudio y el componente nativo común garantiza copiar/compartir. El incremento se incorpora a la candidata 5.0.29. La retirada completa de lectores antiguos y LIT-011 siguen pendientes. El [inventario de dependencias, alcance y protocolo](recovered-v3/docs/READER_CONSOLIDATION.md) distingue lo implementado de lo pendiente.

## LIT-011 — candidata 5.0.29

Se incorpora la composición local de las ferias del 17–24 de diciembre y sus remisiones dominicales, con fuentes explícitas en MinisteriumTeX y JSON. Se conservan las partes propias del domingo y se recupera la transición del 24 a Navidad. No equivale a cobertura integral ni a validación física. [Correcciones, fuentes, limitaciones y protocolo](recovered-v3/docs/HOURS_5_0_29_TEST.md).

## Ajustes tipográficos posteriores a la APK 5.0.29

El código de los lectores nativos distingue sentencias introductorias de salmos (derecha, tamaño relativo 85 %), antífonas proclamadas (color del texto con «Ant.» rojo) y rúbricas. Completas incorpora por separado la invitación al examen indicada por el responsable y preserva el texto y las claves de las unidades existentes. La APK 5.0.29 de Drive permanece intacta; estos ajustes se incorporan a 5.0.30 y requieren validación física.

La revisión código 81 incorpora además las observaciones de las capturas del 22 de diciembre sobre citas, rúbricas, versos y preces. [Causas, cambios y protocolo](recovered-v3/docs/HOURS_5_0_30_TYPOGRAPHY.md).

## Segunda edición bíblica — Navarra

La candidata 5.0.30 añade un módulo local de Navarra y lector nativo con edición predeterminada, notas, referencias, búsqueda por edición y menú compartido. La revisión privada código 81 incluye el corpus Navarra en la APK y lo prepara automáticamente al abrir Biblia, sin importación manual. El corpus continúa fuera del repositorio público. [Auditoría, alcance, pruebas y guía](recovered-v3/docs/BIBLE_NAVARRA_IMPORT.md). La arquitectura multibiblia completa y la validación física continúan pendientes. Entrega compilada y firmada: 111 pruebas Android superadas, 2 omitidas, 11 Python superadas, 14/16 validadores y Lint sin errores. Los dos fallos heredados de validadores se detallan en el informe. La entrega integrada y su verificación se detallan en el [informe de la revisión 81](recovered-v3/docs/BIBLE_NAVARRA_BUNDLED.md).

## Funciones implementadas

- Inicio nativo, biblioteca local y modos Automático, En línea y Sin conexión.
- Preferencia de preparación offline de 30 días con alternativas de 2, 7 y 365 días e inventario de cobertura.
- Catálogo de módulos en Room con migración v1 → v2, catálogo firmado RSA, verificación SHA-256 y recuperación de descargas parciales.
- Calendario de Ecuador de 2027 descargable y conservación de la fecha al navegar por las Horas y el Leccionario.
- Lectores de Horas con selección de himnos locales enlazados, navegación por fecha y lectura de módulos mensuales verificados.
- Biblia con índice local de 1.328 capítulos, lector por capítulo y apertura directa de citas reconocidas. Comentarios canónicos con pantalla y búsqueda independientes.
- Mesa de estudio con comparación de dos resultados, exportación de anotaciones e historial local borrable de veinte consultas.
- Anotaciones PDF por página, notas y subrayados persistentes. Protección contra sobrescritura cuando el almacén de Mi estudio es ilegible.

La 5.0.17 incorpora navegación por secciones y un inventario diario que distingue oficios fechados completos, parciales y ausentes. [Auditoría de la Liturgia de las Horas](recovered-v3/docs/HOURS_AUDIT.md).

La auditoría posterior de la fuente de referencia abarca las 365 fechas de 2026. Identificó 32 fechas adicionales con ocho horas y 73 casos todavía incompletos con el criterio de importación vigente. Queda pendiente verificar la edición y los permisos de reproducción antes de incorporar el contenido. [Informe y propuesta de migración](recovered-v3/docs/HOURS_REFERENCE_MIGRATION.md).

La segunda auditoría registra los avances observados en las grabaciones y documenta el paso a unidades litúrgicas continuas y acciones de lectura compartidas. [Diagnóstico y plan incremental](recovered-v3/docs/SECOND_FUNCTIONAL_AUDIT.md).

La 5.0.18 mejora el renderizador de Horas V5 y comparte sus herramientas de estudio con los lectores nativos. Mantiene el corpus y la composición litúrgica de la 5.0.17. [Cambios y guía de validación en dispositivos](recovered-v3/docs/HOURS_5_0_18_TEST.md).

La 5.0.19 incorpora tres modalidades y conclusiones diferenciadas en Horas V5. El cotejo físico y las bendiciones alternativas siguen pendientes. [Reglas, fuentes y alcance](recovered-v3/docs/HOURS_LH11.md).

La 5.0.20 incorpora gestión de resaltados en el lector nativo, vista previa y navegación de referencias relacionadas en la Biblia local y preferencias de maquetación en Horas. [Informe y guía de prueba](recovered-v3/docs/HYBRID_5_0_20_TEST.md).

La 5.0.21 corrige parejas de lectura y responsorio y la selección de antífona del Invitatorio. [Informe de la Liturgia de las Horas](recovered-v3/docs/HOURS_5_0_21_TEST.md).

La 5.0.22 delimita el Invitatorio por fecha y celebración, permite elegir su salmo y ofrece la integración explícita en la primera hora. [Informe y prueba manual](recovered-v3/docs/HOURS_5_0_22_TEST.md).

La 5.0.23 agrupa la salmodia delimitada, aplica la sustitución dentro de Laudes como primera hora y audita el corpus fechado de 2026 y 2027. [Informe de salmodia](recovered-v3/docs/HOURS_5_0_23_TEST.md).

La 5.0.24 incorpora ajustes de espaciado y representación tipográfica de respuestas y rúbricas. [Informe de validación](recovered-v3/docs/HOURS_5_0_24_TEST.md).

Lectio divina tiene un diario local y accesos desde Biblia, calendario y Leccionario. [Informe y guía 5.0.25](recovered-v3/docs/LECTIO_5_0_25_TEST.md).

La 5.0.26 unifica el desarrollo acumulado en `main`. Lexicon y Multibiblia aportan diseño y herramientas de revisión. [Informe de unificación](recovered-v3/docs/INTEGRATION_5_0_26_TEST.md).

## Estado de las propuestas aprobadas

| Área | Estado y alcance |
| --- | --- |
| MinisteriumTeX | Piloto operativo con el Gloria y seis formularios de Horas. Secciones con identificadores, control de cobertura y correspondencia con la fuente. Pendiente extenderlo a los corpus completos e integrar Room en la lectura editorial. |
| Liturgia de las Horas | Biblioteca local y corpus fechado con partes identificadas. Laudes de san Francisco Javier y alternativas del temporal de Adviento tienen regresiones. Pendiente revisar todos los formularios, los enlaces «A elección» y por semanas, el ensamblaje temporal–propio–común y las vísperas particulares. |
| Biblia y Leccionario | Búsqueda bíblica por capítulo, navegación por cita y ciclos del Leccionario. Quedan la indexación por versículo, las concordancias y una fuente ecuatoriana autorizada con cobertura suficiente. |
| Rituales y devocionales | Índices y lectura local de obras existentes. Pendientes la jerarquía completa por ministro, rito y variante, y el devocionario español–latín con descargas independientes. |
| Derecho | Texto legislativo y comentarios en accesos separados. Faltan metadatos estructurados de autoría y materias para comentarios. |
| Búsqueda y estudio | Índice bíblico, vocabulario temático piloto, referencias directas reconocidas, paneles e historial. Pendientes el tesauro completo, lematización, concordancias, biblioteca online y vinculación por proyectos. |
| Apuntes y editor | Conservación del almacén y exportación existente. Pendientes la unificación de almacenes, las copias e importaciones completas, y el editor visual/LaTeX con exportación. |
| Híbrido e interfaz | Arquitectura offline-first y lector adaptable. Pendientes catálogo de producción, cobertura completa de las seis categorías y revisión de accesibilidad en dispositivos. |
| Guayaquil | Pendiente un ordo aprobado que documente el propio y sus precedencias. |
| Misal | El Misal completo está excluido del APK de prueba. |

## Arquitectura y reproducción

El código Android en Kotlin y Java vive en `recovered-v3/`. Los lectores combinan interfaces nativas y lectores heredados. El catálogo utiliza Room y SQLite. Las preferencias y anotaciones mantienen compatibilidad con los formatos existentes. Los recursos generados de Horas, rituales y Magisterio se preparan con los scripts de `tools/`. El índice bíblico se genera en Gradle. El [procedimiento de compilación](recovered-v3/README.md) enumera dependencias, fuentes y variables de firma externas.

La clave de prueba previamente incluida se retiró del árbol actual. Permanece en el historial ya publicado. La compilación local utiliza la firma debug del equipo por defecto. Las actualizaciones sobre instalaciones de prueba existentes requieren la firma correspondiente al certificado de la instalación.

## Compilación, pruebas y errores conocidos

La 5.0.26 pasó 72 pruebas Android, seis Python y doce validadores. Conserva el paquete y el certificado de prueba. La actualización en dispositivo físico está pendiente. SHA-256 `43e330f7ded93acb77995105d600f64dd1a6c85d3af3b06049df2264376e7c73`.

La 5.0.25 pasó 67 pruebas y siete validadores. La APK conserva la firma de prueba. SHA-256 `067ebe22257d3368580dea5752b864cbeb8d14174e01c1426b96f0f12e7e09fc`.

La 5.0.24 pasó 62 pruebas y siete validadores. Se verificó el paquete y el certificado. Falta la prueba en tableta. SHA-256 `ac73dc6ec94acad50e2021e5a8162575b13f6c21ff34f9d45d65e3a8b90ef5a5`.

La 5.0.23 pasó 59 pruebas y siete validadores. Mantiene el paquete y la firma de 5.0.22. Falta el cotejo físico y la auditoría de la biblioteca general para 2027. SHA-256 `beaed1bd781233f6db873a9e08b95d30842d6f5014dbbdfaa5bd003712093ff5`.

La 5.0.22 pasó 57 pruebas y siete validadores. Mantiene el paquete y el certificado de la 5.0.21. Queda pendiente la prueba en un dispositivo físico. SHA-256 de la APK `07130ce1d5cdc2764c8c04752089f500e1a036de3a1102a3a388d6d78737bc99`.

La 5.0.21 pasó 51 pruebas y siete validadores. El paquete y el certificado coinciden con la 5.0.20. SHA-256 de la APK `371c8f8820aa2942f101f03e752488313acbce34df49dd1ae4cb50a910b9a5e0`.

La 5.0.20 pasó 47 pruebas y siete validadores. Lint registró 0 errores y 785 advertencias. El paquete y el certificado coinciden con la 5.0.19. Queda pendiente la prueba de actualización en teléfono y tableta y el cotejo de fórmulas litúrgicas con el breviario físico. El SHA-256 de la APK es `441f65e41d4db5e1921877ddcc580fb9b67277564d9d721f637d81b0b24fbbf7`.

La instalación, los datos, el acceso sin conexión y las modalidades de la 5.0.19 fueron validados por el usuario en un dispositivo Android. La 5.0.19 pasó 44 pruebas y siete validadores, incluida la prueba de 1.223 formularios fechados de Laudes, Vísperas y Completas. Lint registró 0 errores y 784 advertencias. La APK usa el certificado de la 5.0.18 y su SHA-256 es `ae378e97b408685c412745c5cee48fc6e2036cf5a149d13c4dc2389366e1729e`.

La 5.0.18 pasó 39 pruebas Android, siete validadores y las tres pruebas del auditor de la fuente. Lint registró 0 errores y 782 advertencias. Se verificaron las firmas v1 y v2 con el certificado anterior. Falta validar la instalación, la conservación de los datos y los menús en teléfono y tableta.

La 5.0.17 pasó `assembleDebug testDebugUnitTest lintDebug`, 35 pruebas y siete validadores. Se verificaron la firma de Ministerium Test, el código de versión 67 y el SHA-256 de la copia privada. Queda pendiente la prueba visual en un dispositivo. SHA-256 de la 5.0.17 `49b3a91a8d46e3969c5c87249b6480e0239620c1d9c6f2512b1982ad71cc8b2b`.

La APK de la revisión `3d9d17b` pasó `assembleDebug testDebugUnitTest lintDebug`, 35 pruebas y siete validadores. Lint informó 0 errores y 782 advertencias. Se verificaron el certificado de Ministerium Test, la versión del paquete y el SHA-256 de la copia en Drive. Falta la prueba visual del selector de himnos en un dispositivo. El catálogo remoto requiere URL y clave pública configuradas y la preparación offline depende de la cobertura de cada fuente.

La integración también compiló con la firma debug local tras retirar la clave incorporada. Pasaron los siete validadores de contenido. El informe de Lint de esta compilación registró 0 errores y 782 advertencias.

La APK contiene recursos de terceros sujetos a [revisión de derechos](recovered-v3/docs/CONTENT-RIGHTS.md). La distribución de la compilación de referencia se mantiene restringida. SHA-256 de la APK `d54b14c6542a159a2b97c738841599d9faacf162121b7c9f2c83883afba8504e`.

La rama Lectio incluye bloqueo del diario, copias cifradas y una auditoría previa a la integración. El cifrado de la base activa continúa en diseño. [Auditoría de privacidad e integración](recovered-v3/docs/LECTIO_PRIVACY_INTEGRATION.md).

## Entregas siguientes

Cada versión funcional actualiza el changelog y este informe, se verifica, se publica con commit y push en la rama de integración y se entrega junto con el SHA-256 mediante el canal autorizado para sus contenidos.

# Ministerium Lexicon

Propuesta de arquitectura para Android y PC. Auditoría de `5.0.21-hybrid-preview-test`, código 71, revisión `f023c128be1a4973c337292fe4674627815a265b`. Esta etapa se limita a documentación. El desarrollo de Horas sigue en su rama propia.

## 1. Auditoría de la 5.0.21

| Fuente local | Filas válidas del TSV | Claves normalizadas distintas | Índice en bytes | Acceso |
| --- | ---: | ---: | ---: | --- |
| Diccionario bíblico extraído de PDF | 2.843 | 2.837 | 144.854 | Catálogo y consulta flotante |
| Diccionario bíblico abreviado, San Pablo | 881 | 880 | 52.745 | Catálogo y consulta flotante |
| Diccionario de Teología, EUNSA 2006 | 94 | 94 | 5.053 | Catálogo |
| Diccionario de la lengua española, 15.ª edición según el recurso local | 85.811 | 84.885 | 3.504.969 | Catálogo y consulta flotante |
| Total | 89.629 | — | 3.707.621 | — |

- [BibleDictionaryRepository](../app/src/main/java/com/fabri/ministerium/BibleDictionaryRepository.java) mantiene cuatro fuentes declaradas en código. Carga una lista y un mapa por fuente en memoria. Conserva todas las filas en la lista, pero el mapa exacto toma la primera por clave. Hay 933 filas adicionales con claves ya presentes, entre colisiones de normalización y repeticiones. Una auditoría editorial debe separar los homógrafos, variantes y duplicados reales antes de decidir su tratamiento.
- La búsqueda rápida admite una palabra, prueba la forma normalizada y heurísticas para `-s`, `-es` y `-ces → -z`. Carece de análisis verbal, contexto, concordancias e índice de definiciones. Quitar todas las marcas de Unicode también hace que `ñ` y `n` coincidan. No se puede deducir de la clave si una coincidencia es exacta en la grafía original.
- [BibleDictionaryActivity](../app/src/main/java/com/fabri/ministerium/BibleDictionaryActivity.java) abre una fuente por vez. Carga su índice en el hilo de la actividad y ejecuta búsquedas lineales por prefijo y subcadena al escribir. Abre el resultado en el lector EPUB mediante ruta y fragmento. La consulta rápida lee solo el documento interno solicitado mediante `EpubEntryReader`, conserva una caché de artículos de 96 entradas y depende de marcas HTML específicas de cada recurso.
- [UniversalSelectionMenu](../app/src/main/java/com/fabri/ministerium/UniversalSelectionMenu.java) integra la acción en lectores WebView, incluidos Biblia, Derecho y el lector clásico de Horas. Una palabra abre el resultado local con acceso opcional a RAE en línea. Una frase abre el catálogo por fuente. [TextViewReaderChrome](../app/src/main/java/com/fabri/ministerium/TextViewReaderChrome.java) delega al [DictionarySelectionHelper](../app/src/main/java/com/fabri/ministerium/DictionarySelectionHelper.java) en Horas V5 y otros lectores nativos. Ahí el diccionario flotante solo consulta palabras de 2–60 letras y no ofrece el mismo recorrido para frases y resultados vacíos.
- [ReaderOverlayDialog](../app/src/main/java/com/fabri/ministerium/ReaderOverlayDialog.java) tiene acciones explícitas para RAE y traducción. Los artículos todavía carecen de un destino lexicográfico estable común entre lectores. Los enlaces EPUB y los destinos documentales tienen resoluciones propias, como [ContentReference](../app/src/main/java/com/fabri/ministerium/ContentReference.java) y las referencias bíblicas verificadas de la edición instalada.
- La auditoría es estática y de datos. No se midió la 5.0.21 en Android físico. Se comprobarán por separado PDF, lectores bilingües, documentos de módulos y cualquier lector sin acción de selección común. En PDF escaneado, la alternativa inicial es escribir o pegar una consulta.

## 2. Comparación y decisiones

| Tecnología | Uso propuesto | Decisión y límites |
| --- | --- | --- |
| SQLite + B-tree | Igualdad, variantes, prefijos, IDs y relaciones | Base del funcionamiento offline. Conservar colación ortográfica española en la clave primaria y una clave de tolerancia separada para tildes. Comparar igualdad y prefijo con planes de consulta. |
| SQLite FTS5 | Definiciones, ejemplos y frases, con ranking y fragmentos | Activar tras medir tamaño y soporte. En Android API 23+ probar disponibilidad real y comparar biblioteca SQLite incluida con el sistema frente a un motor empaquetado. El modo básico sigue operativo con B-tree si falta FTS5. PC debe abrir el mismo esquema o regenerarlo del paquete. [FTS5](https://sqlite.org/fts5.html) |
| TEI Lex-0 | Intercambio editorial de lemas, formas, sentidos, citas y relaciones | Formato de intercambio recomendado. Validar con una versión de esquema registrada. Documentar perfiles y pérdidas antes de prometer ida y vuelta. [TEI Lex-0](https://lex-0.org/) |
| JSON versionado | Importación/exportación operativa y paquetes reproducibles | Representación canónica para el compilador de paquetes. JSON UTF-8, IDs estables, manifiesto y esquema. JSON Lines para importación en flujo si el tamaño lo exige. |
| LexiconTeX | Autoría de glosarios propios | Piloto posterior de MinisteriumTeX con comandos declarativos para entrada, forma, sentido y remisión. Genera JSON y SQLite fuera del lector. Registrar errores de validación y cotejar transcripción. |
| StarDict / DSL | Importación de diccionarios del usuario en PC | Adaptadores posteriores. Conservar .ifo/.idx/.dict(.dz)/.syn como procedencia en StarDict y estructura, codificación y remisiones de DSL. Declarar variantes soportadas y reportar medios o marcas omitidos. El importador valida el contenido y no ejecuta código. |
| Morfología offline | Recuperación por flexiones con ambigüedad explícita | Empezar por tablas de formas y excepciones compiladas por idioma. Evaluar recursos licenciados y modelos más costosos frente a precisión, memoria y almacenamiento. No tratar un corrector ortográfico como lematizador por sí solo. |

Orden de resultados: grafía exacta, variante declarada, forma flexionada con lema, tolerancia de acentos, prefijo y texto completo. Preservar `ñ`, las marcas originales para presentar y la posibilidad de que una forma apunte a varios lemas. En español incluir verbos con clíticos, plurales, irregulares y locuciones. Separar español y latín. Para una forma ambigua como «vino» ofrecer los lemas candidato con su categoría y usar el contexto solo para ordenarlos.

## 3. Modelo de datos e interfaces

| Entidad | Campos principales |
| --- | --- |
| `dictionary` y `edition` | ID estable de obra y de edición, idioma, editor, versión, autoría, licencia, URL de evidencia, alcance territorial y permisos de distribución |
| `entry` | ID estable dentro de la edición, lema escrito, clave exacta y tolerante, homógrafo, idioma, categoría, localizador original y hash |
| `form` | Texto, lema destino, tipo de variante, rasgos gramaticales, origen y estado de revisión. Relación muchos a muchos para formas ambiguas |
| `sense` y `example` | IDs estables, ordinal editorial, definición con marcas tipadas, etiquetas disciplinares, cita autorizada y localizador |
| `reference` | Sentido de origen, relación editorial o inferida, texto de referencia preservado, destino tipado, edición, estado y evidencia |
| `legacy_alias` | Tupla anterior de fuente, ruta y fragmento o término; destino nuevo o caso ambiguo pendiente |
| `module_registry` | Edición, versión instalada, digest, firma y clave identificada, compatibilidad, ruta activa, estado y último paquete válido |

Repositorio compartido con tres operaciones iniciales: buscar por texto e idioma, cargar una entrada por ID y resolver referencia tipada. Las referencias internas usan IDs de entradas y sentidos. Las externas reutilizan un identificador de obra y unidad, edición y localizador: versificación bíblica, sección litúrgica con formulario, documento y numeral magisterial, o canon y edición jurídica. Una referencia de origen textual y una asociación inferida tienen etiquetas distintas. Un destino ausente conserva la cita legible. Las concordancias se indexan por corpus autorizado y versión, con posición y fragmento de contexto. Se extraen únicamente los resultados solicitados.

Cada paquete contiene manifiesto firmado, base inmutable, atribución, versión de esquema y SHA-256. El instalador valida tamaño, esquema, IDs, firma e integridad antes de activar; una versión previa queda disponible para recuperación. Reutilizar el contrato de módulos existente y separar los datos personales de las bases de contenido. Las consultas no guardan historial por defecto; la cita guardada lleva el ID y el localizador del lector, usando el almacén de estudio.

## 4. Interfaz propuesta

En teléfono, «Diccionario» abre un panel inferior sobre la lectura; en tableta y PC, un panel lateral adaptable. El panel muestra la selección original, el lema sugerido con el motivo, las tarjetas por fuente y su edición. Desde una definición se pueden abrir acepciones, remisiones y, cuando esté disponible, concordancias con contexto. Atrás vuelve primero a la entrada anterior y luego a la posición y selección del lector. Una referencia a otra obra ofrece vista previa local antes de navegar.

Android comparte un coordinador entre selección WebView y nativa. PC usa el mismo contrato de consulta y un adaptador para teclado, ratón y selección. El flujo admite cancelar consultas al cambiar de palabra, navegación por teclado, lector de pantalla y texto ampliado. Para lectores sin texto seleccionable se ofrece la búsqueda escrita. RAE y traducción siguen como acciones en línea identificadas que requieren una pulsación expresa. Se mantienen accesos al catálogo completo y a los artículos originales.

## 5. Fuentes y licencias

| Recurso | Evidencia en 5.0.21 | Condición para un módulo distribuible |
| --- | --- | --- |
| Diccionario bíblico de PDF | Script de extracción y EPUB derivado. Autor, edición exacta y autorización sin acreditar en la evidencia inspeccionada | Identificar portada, titular y autorización para texto, estructura e índice derivados. [Extractor](../tools/build_pdf_dictionary.py) |
| San Pablo | Equipo editorial San Pablo en el OPF generado. Material extraído del PDF | Obtener edición, páginas de créditos, titular y permiso de adaptación y redistribución. [Extractor](../tools/build_san_pablo_dictionary.py) |
| EUNSA | El catálogo identifica «Diccionario de Teología EUNSA», 2006 | Cotejar responsables, ISBN y licencia de la edición. Obtener permiso para definiciones y remisiones. |
| RAE local y actual en línea | El recurso local se identifica como 15.ª edición. La consulta web es un recorrido independiente | Acreditar edición, procedencia y derechos de la transcripción histórica. Los términos actuales de la consulta web y los derechos de su contenido se valoran aparte. [RAE](https://www.rae.es/) |
| Léxicos de morfología y corpus de concordancia | Sin proveedor elegido | Revisar licencia de cada versión y del recurso compilado, atribuciones, compatibilidad con distribución y derechos por edición de los textos citados. |

Registrar licencia del software, diccionario, base, imágenes y términos de servicio por separado. El módulo puede construirse desde un archivo autorizado por el usuario sin publicarlo. Para pilotos públicos usar datos propios o expresamente licenciados. Aplicar las condiciones del repositorio a los recursos existentes. [Política de derechos del proyecto](CONTENT-RIGHTS.md)

## 6. Migración y reversibilidad

1. Inventariar IDs, filas, fragmentos, homógrafos y referencias. Tomar huellas del corpus y congelar un conjunto de resultados offline para comparar.
2. Importar en paralelo una fuente propia o autorizada. Conservar el EPUB y el catálogo anterior. Crear alias solo si la correspondencia es única; casos ambiguos se revisan y mantienen su acceso antiguo.
3. Probar el flujo anterior y el nuevo con las mismas consultas, anotaciones y anclas. Habilitar el índice por fuente tras validar los recuentos, diferencias y almacenamiento. No volver a crear la base de usuario. Una reinstalación o actualización de contenido no migra ni sobrescribe notas.
4. Probar actualización interrumpida, firma inválida, pérdida de conexión, poco espacio y reversión. Al desinstalar un módulo, mostrar la atribución y el localizador guardado cuando falte el destino. Retirar copias redundantes solo después de validar permisos y compatibilidad.

## 7. Recursos y criterios de aceptación

- **Medido en la base publicada.** Los cuatro EPUB y los TSV ocupan 17.801.355 bytes tal como están almacenados en Git, de los cuales 3.707.621 son índices TSV. El JSON auxiliar de 1.164 bytes queda fuera del cálculo. No es una medida del tamaño incremental comprimido de la APK.
- **Prototipo de medición en PC.** SQLite 3.53.1, 89.629 filas de los TSV importadas con texto de lema, clave normalizada, fuente, ruta y fragmento. Base con B-tree de 8.065.024 bytes. FTS5 `unicode61` externo solo sobre el lema eleva el total a 10.571.776 bytes. En 1.000 búsquedas exactas con máximo 12 filas y caché caliente, dos pasadas dieron mediana de 6–7 µs y p95 de 8–11 µs. Excluye definiciones, interfaz, análisis morfológico, apertura en frío y dispositivos Android. Los números no se extrapolan a buscar texto completo.
- **Estimación inicial, pendiente de medir.** Reservar 5–15 MiB para un primer índice con sus tablas y 1–8 MiB por modelo compacto de formas. Para los cuatro recursos completos presupuestar provisionalmente 20–80 MiB instalados con definiciones e índices. Durante una actualización pueden coexistir la versión activa, la nueva base y la descarga. Verificar espacio con tamaños reales del manifiesto antes de iniciar.
- **Metas del piloto.** Android API 23 y un teléfono actual, más PC. Incremento PSS en consulta menor de 20 MiB; p95 de primera respuesta en caliente menor de 100 ms y en frío menor de 350 ms. Medir exacta, flexión, frase, apertura de remisión y navegación de vuelta; al menos 200 consultas representativas por tipo, con red desactivada, conjuntos de distinto tamaño y registro separado de arranque y caché caliente. Son objetivos, no resultados de dispositivo.
- Aceptación funcional: consultar cada fuente instalada, recuperar todos los homógrafos pertinentes, conservar notas y posición al regresar, resolver referencias conocidas sin red y revertir un paquete fallido. Para morfología usar un conjunto etiquetado con positivos y negativos, evaluar cobertura, exactitud top-1/top-3 y falsos positivos por idioma.

## 8. Implementación incremental

| Incremento | Entrega y condición de avance |
| --- | --- |
| A, 1–2 semanas | Inventario reproducible, corpus de prueba autorizado, contrato compartido y búsqueda SQLite exacta paralela. Comparar con TSV y revisar colisiones. |
| B, 1–2 semanas | Panel común y adaptadores WebView y nativo. Probar Biblia, Horas, Magisterio y Derecho en modo avión conservando navegación y anotaciones. |
| C, 2–3 semanas | Paquetes firmados, actualización y reversión, alias históricos y compilador TEI Lex-0/JSON. Validar una edición propia o autorizada en Android y PC. |
| D, 2–4 semanas | Flexiones de español y piloto latino, referencias internas y navegación documental tipada. Medir ambigüedad y resultados. |
| E, 2–4 semanas | FTS5 y concordancias por corpus autorizado, adaptadores StarDict/DSL y evaluación de LexiconTeX. Activar por fuente tras medir tamaño, licencias y rendimiento. |

Las duraciones son estimaciones de ingeniería para una persona. El acceso a obras y permisos tiene su propio plazo. Cada incremento conserva un recorrido de prueba y puede publicarse por separado en la rama Lexicon. La integración con la rama Hybrid se evaluará tras las pruebas y la revisión de derechos.

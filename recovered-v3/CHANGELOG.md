## 5.0.30-hybrid-preview Test

- Incorpora un lector bíblico nativo para módulos semánticos personales y un selector persistente de edición predeterminada.
- Añade el adaptador del EPUB de Navarra a SQLite y MinisteriumTeX, con notas, encabezados, referencias y numeración original. La revisión privada código 81 incluye el corpus en la APK y lo prepara automáticamente al abrir Biblia; no se publica en el repositorio.
- Integra lectura local, búsqueda, anotaciones y Lectio desde la selección. Conserva las claves históricas de Jerusalén.
- Incluye los ajustes tipográficos y de Completas descritos a continuación.
- La comparación de ediciones, equivalencias de versificación y migración completa de Jerusalén siguen pendientes; véase `docs/BIBLE_NAVARRA_IMPORT.md`.

- La revisión código 81 corrige además la clase `cita`, las indicaciones editoriales en rojo, la continuidad poética del Benedictus y la presentación de las parejas de preces. Véase `docs/HOURS_5_0_30_TYPOGRAPHY.md`.

## Ajustes de lectura incorporados en 5.0.30

- Sentencias introductorias bíblicas/patrísticas de los salmos alineadas a la derecha y al 85 % del tamaño del texto, según su función editorial.
- Antífonas en color normal de lectura; solo la marca «Ant.»/«Ant» permanece en rojo. Se mantienen los títulos centrados y las rúbricas reales diferenciadas.
- Completas separa la rúbrica «Es muy de alabar…» de la invitación pronunciada «Hermanos, habiendo llegado…», añadida según la solicitud del responsable.
- Se preservan caracteres, rangos y claves de anotaciones existentes. Estos cambios no modifican la APK 5.0.29 ya entregada.

## 5.0.29-hybrid-preview Test

- LIT-011: composición local de las ferias privilegiadas de Adviento con remisiones al salterio y separación de lecturas I/II.
- Resuelve remisiones dominicales, antífonas mayores del Magníficat y antífonas propias del 24; conserva los elementos dominicales correspondientes.
- Recupera metadatos omitidos del Oficio del 21 cotejados con el tomo I y la transición a I Vísperas y Completas de Navidad.
- Incluye la consolidación de rutas y menú compartido de selección descrita a continuación.
- El cotejo integral del breviario, LIT-001 y las pruebas físicas continúan pendientes. Véase `docs/HOURS_5_0_29_TEST.md`.

## Consolidación de lectores incorporada en 5.0.29

- La navegación global y el calendario abren Horas V5; el calendario conserva la fecha elegida.
- Completas nativas comparte el menú de estudio y restaura los resaltados de sus unidades.
- El menú nativo común garantiza copiar y compartir sin duplicar las acciones de Android.
- Se documentan las dependencias que impiden retirar todavía los lectores antiguos sin perder accesos o anotaciones. LIT-011 sigue abierta.

## 5.0.28-hybrid-preview Test

- LIT-001. La biblioteca local separa Laudes y II Vísperas del propio del santoral. Los formularios fechados elegibles se limitan según el Ordo de Ecuador.
- El importador conserva la procedencia, distingue variantes anidadas y permite auditar la cobertura por fecha y hora.
- La opción «Solo biblioteca local» excluye los oficios fechados incluso si están instalados. El lector conserva la indicación de antífona propia sin verificar cuando el Santoral carece de ella.
- Tercia, Sexta y Nona del propio toman su antífona, lectura y salmodia complementaria desde los enlaces locales. El Oficio recupera el Te Deum enlazado y Completas usa el formulario después de II Vísperas para la solemnidad.


## 5.0.27-hybrid-preview

- Consulta del catálogo de diccionarios fuera del hilo de interfaz, con prioridad exacta y por prefijo, cancelación y caché contextual.
- Panel de lectura sobre lectores compatibles y mayor separación entre las paletas clara, sepia y oscura.
- Recorrido de bienvenida omisible, accesos administrativos desde Ajustes y borradores de incidencias en GitHub.

## 5.0.26-hybrid-preview

- Integración acumulativa de Hybrid, Lectio estabilizado y mejoras previas de main.
- Incorpora la arquitectura de Multibiblia y Lexicon, incluido el importador OSIS de revisión.
- Conserva la firma de prueba, el diario local, el leccionario y los lectores offline.

## 5.0.25-hybrid-preview

- Añade Lectio divina personal y un diario local independiente con siete etapas opcionales.
- Integra la selección de pasajes, las lecturas locales y No molestar de sesión.

## 5.0.24-hybrid-preview

- Ajustes tipográficos independientes de párrafos, versos, estrofas y unidades de Horas.
- Distingue las rúbricas de intenciones libres y corrige el paréntesis de las Bodas del Cordero en el renderizador.

## 5.0.23-hybrid-preview

- Agrupa salmos y cánticos con un par de antífonas identificado.
- Sustituye el salmo de Laudes por el 94 en unidades delimitadas cuando coincide con el Invitatorio elegido.
- Audita la cobertura del corpus fechado de 2026 y 2027.

## 5.0.22-hybrid-preview

- Delimita el Invitatorio por fecha y celebración y muestra únicamente el salmo seleccionado.
- Incorpora el Invitatorio a Laudes y al Oficio de lectura cuando se eligen como primera hora.

## 5.0.21-hybrid-preview

- Horas conserva juntas las lecturas y sus responsorios al componer el propio y el común.
- El Invitatorio recupera la antífona del común elegido cuando el propio carece de ella.

## 5.0.20-hybrid-preview

- LH-12 permite gestionar un resaltado con un toque, también si se superpone a otro. Cambia su color, edita su nota, copia el texto y permite deshacer la eliminación.
- BIB-01 enlaza las referencias relacionadas con la Biblia instalada y abre una vista previa antes de navegar al punto citado. Atrás vuelve al capítulo de origen.
- LH-13 aplica al lector de Horas el ancho, los márgenes y el interlineado configurados. Distingue las respuestas y sus símbolos conservando el texto de la edición.

## 5.0.19-hybrid-preview

- LH-11 incorpora modalidades de celebración y fórmulas conclusivas en Horas V5.
- Se conservan íntegros los cierres editoriales que contienen una fórmula sin identificar.

## 5.0.18-hybrid-preview

- Horas V5 presenta el oficio con menos rótulos, rúbricas diferenciadas y un selector de himnos discreto.
- Horas V5 reutiliza las acciones de estudio nativas y los lectores WebView mantienen un solo menú de selección por documento.

## Auditoría posterior a 5.0.17

- Inventario reproducible de la fuente de referencia y propuesta de migración de la Liturgia de las Horas.
- Se verificó nuevamente el SHA-256 de la APK 5.0.17.

## 5.0.17-hybrid-preview

- La cobertura offline distingue oficios fechados completos, parciales y ausentes por fecha.
- El lector nativo incorpora navegación directa por secciones.

## 5.0.16-hybrid-preview

- Se documenta el estado de integración, la reproducción del paquete y la firma de prueba mediante un almacén externo.

- El lector nativo de la biblioteca de Horas resuelve los himnos enlazados y permite elegir entre las alternativas de la fuente.

## 5.0.15-hybrid-preview

- MinisteriumTeX organiza seis formularios fechados de la Liturgia de las Horas por secciones verificadas.

## 5.0.14-hybrid-preview

- Se corrige la composición de las Laudes y Vísperas de memorias en la biblioteca local.
- Los enlaces de un propio se buscan dentro de su celebración y se recupera el texto del cántico evangélico cuando la fuente lo enlaza.

## 5.0.13-hybrid-preview

- La búsqueda local y la Mesa de estudio incluyen resultados bíblicos y distinguen asociaciones temáticas sugeridas.
- La Mesa de estudio conserva un historial local de consultas que el usuario puede borrar.

## 5.0.12-hybrid-preview

- El lector nativo distingue los elementos de los oficios fechados y conserva sus párrafos en el orden original.

## 5.0.11-hybrid-preview

- Código y Comentarios tienen accesos separados. El lector de comentarios es nativo, busca por canon o texto y enlaza al texto legislativo vigente.
- MinisteriumTeX transforma la primera oración editorial a JSON y SQLite con búsqueda de texto completo. El lector de oraciones usa el JSON cuando coincide con el corpus existente.
- Mi estudio conserva los archivos ilegibles y los borradores si falla el guardado. La migración solo se marca completa tras escribir los datos.

## 5.0.10-hybrid-preview

- Liturgia de las Horas añade acceso directo a hoy desde cualquier fecha.
- El lector fechado permite cambiar de hora dentro de la misma celebración.
- Se limpian descargas parciales y versiones antiguas de módulos, conservando el archivo actual, el anterior y las descargas recientes.
- La APK de prueba empaqueta el índice de texto del Magisterio y la búsqueda procesa cada documento ritual una sola vez.

## 5.0.9-hybrid-preview

- Los módulos verificados de Liturgia de las Horas amplían las fechas disponibles en el lector y el inventario offline.
- La preparación offline consulta el catálogo firmado para los meses que tienen fechas sin oficio local, cuando la publicación está configurada.
- Los módulos mensuales se validan antes de registrarse y los oficios se vuelven a comprobar al abrirlos.

## 5.0.8-hybrid-preview

- Los lectores ofrecen buscar una referencia a partir del texto seleccionado y consultar el índice local del Magisterio.
- El buscador admite citas entre paréntesis, prefijos «cf.» y «cfr.» y espacios tipográficos. Rechaza rangos bíblicos invertidos y el versículo cero.

## 5.0.7-hybrid-preview

- Los módulos verificados pueden abrir documentos UTF-8 desde `documents/` sin extraer el ZIP.
- La consulta offline refleja las categorías seleccionadas e incluye favoritos guardados, plan activo y títulos de formación empaquetados.

## 5.0.6-hybrid-preview

- Actualización conjunta de Gradle, AGP, Kotlin, Java y Android SDK. El canal de prueba mantiene su identificador separado.
- Descarga y validación anual del calendario de Ecuador; preparación offline con progreso y verificación de cobertura.
- Distinción entre memorias libres y conmemoraciones facultativas, y respeto de las fiestas que el calendario ya asigna a un domingo.
- Política de red aplicada a las consultas de diccionario y propios de Misa. El leccionario aplica las preferencias de conectividad al abrir una fecha.
- Migración sin recreación destructiva del catálogo de módulos a Room. Catálogo remoto firmado, almacenamiento verificado y reanudación por rango.
- Lectura en paneles desde la Mesa de estudio y apertura de las referencias exactas en el lector correspondiente.
- Notas por página y subrayados gráficos en los dos lectores PDF.
- Exclusión del Misal completo en el empaquetado Android.

# Changelog

Este archivo resume las versiones de Ministerium. Los detalles históricos se conservan en `NOVEDADES-<versión>.md`.

## [4.1.0] - en desarrollo

### Estudio e interoperabilidad
- Mi estudio puede exportarse como Markdown normal, JSON portable o Markdown preparado para Obsidian.
- La exportación Obsidian conserva IDs de contenido de Ministerium, referencias, citas, etiquetas y anclas semánticas.

### Lectores y calendario
- Biblia, Magisterio y libros incorporan preferencia global `Desplazamiento` / `Página` desde el menú del lector.
- El modo Página usa columnas del ancho del dispositivo y gestos laterales; al terminar un documento conserva la navegación al capítulo o entrada siguiente.
- La Liturgia bilingüe permanece en desplazamiento sincronizado y no adopta la paginación de 4.1.
- El build realiza una comparación estructurada informativa contra LiturgicalCalendarAPI para Bautismo del Señor, Pascua, Pentecostés y San Bartolomé cuando la fuente externa está disponible.
- El calendario local de Ecuador continúa siendo la fuente runtime y ninguna comprobación externa bloquea el uso offline.

### Sistema visual
- Comienza la migración a tokens semánticos de superficie, texto, acento y divisores para reducir colores repetidos.
- Se añaden tokens comunes de espaciado, radios y geometría de tarjetas, con valores específicos para tablet mediante `sw600dp`.
- `HomeCard`, tarjetas de Horas y `bg_card` ya usan esta base compartida sin cambiar la identidad visual de Ministerium.

### Alcance
- La versión 4.1 no incorpora IA ni dictado/transcripción por voz.
- Se mantienen el funcionamiento local-first y las reglas de privacidad de 4.0.

## [4.0.0] - 2026-08-27

### Oración y privacidad
- Las oraciones personales se abren en un lector de oración; editar y eliminar son acciones separadas.
- Las intenciones pueden presentarse juntas y siguen integradas en Laudes y Vísperas.
- Los datos espirituales privados quedan fuera de las copias automáticas de Android.

### Magisterio
- Biblioteca jerárquica por materias y búsqueda local de texto completo con relevancia.
- Apertura directa del fragmento encontrado en Vaticano II, Catecismo, Compendio y Doctrina Social.
- Acceso visible a la OGLH y a la Ordenación de las Lecturas de la Misa.

### Liturgia y lectores
- Ciclos dominicales A/B/C y feriales I/II corregidos según OLM 65 y 69.
- Reglas de domingos, solemnidades, fiestas, memorias y ferias trazables a OLM 79 y 82–89.
- Acceso de la Liturgia de las Horas a las lecturas de la Misa conservando la fecha.
- Cabeceras autoocultables estables y ancho editorial adaptable a teléfono y tablet.

### Compilación
- Versión 4.0.0 (código 40).
- Se conservan Gradle 6.7.1, AGP 4.2.1, JDK 11 y SDK 30.
- El compilador local genera y valida los índices bíblico y magisterial antes de Gradle.

## [3.0.0] - 2026-08-23

### Añadido
- Lectores editoriales compactos con navegación por gestos y ajuste tipográfico por pellizco.
- Menú contextual de lectura, `Mi estudio`, Mesa de estudio y referencias estructuradas.
- Continuar leyendo con conservación de módulo, documento y posición.
- Planes bíblicos personalizados con progreso real.
- TTS español por bloques semánticos.
- Centro modular de actualizaciones y feedback sin credenciales de GitHub dentro de la APK.

### Liturgia
- Oficio de lecturas + Laudes conforme OGLH 99.
- Misa + Laudes/Vísperas conforme OGLH 93–97.
- Completas y Horas intermedias revisadas.
- Liturgia bilingüe simplificada a `Bilingüe | Latín`.

### Misa y Leccionario
- Misal y Lecturas del día como módulos independientes y enlazados.
- Selector de Misa / Misa + Laudes / Misa + Vísperas.
- Modos Español y Latín–Español.

### Compatibilidad
- Conserva datos personales procedentes de 2.3.2.
- Android 6.0 (API 23) o superior.
- Proyecto compatible con Android Studio 4.2.1 / AGP 4.2.1 / Gradle 6.7.1 / SDK 30.

Consulta `NOVEDADES-3.0.0.md` para el detalle funcional.

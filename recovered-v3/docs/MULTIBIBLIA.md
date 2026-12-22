# Actualización — Navarra 5.0.30 Test

El adaptador de Navarra y el lector nativo ya disponen de instalación personal, selector predeterminado, notas/referencias y búsqueda de la edición activa. [Auditoría original](BIBLE_NAVARRA_IMPORT.md) y [entrega privada con Navarra incluida en la APK](BIBLE_NAVARRA_BUNDLED.md). El documento siguiente se conserva como propuesta inicial; no implica que sus funciones futuras estén terminadas.

# Preparación multibiblia

Base 5.0.23. El lector `BibleReaderActivity` abre capítulos XHTML dirigidos por `bible-index.json`. La búsqueda de Biblia se apoya en índices preparados durante la compilación. `BibleRelatedReferences` resuelve referencias según los marcadores de la Biblia de Jerusalén incluida y puede mostrar una vista previa local. El esquema actual no distingue edición en todas las claves personales: `bible:<índice de libro>:<capítulo>` conserva su significado histórico. Las notas editoriales pertenecen al XHTML de esa edición. Corresponde mantener estos recorridos mientras se incorpora una segunda edición.

## Formatos

| Formato | Uso propuesto |
| --- | --- |
| OSIS XML | Importación con preservación de marcas, notas y referencias. El perfil inicial utiliza versículos contenedores. Los hitos requieren otro perfil. |
| USFM | Fuente editorial para un adaptador que preserve marcadores, notas, títulos y variantes del proyecto. |
| USX | Intercambio XML con la misma semántica de marcadores. Validar versión de esquema y versículos por hitos. |
| SWORD | Adaptador de módulos tras verificar licencia del motor, contenido, cifrado y versificación declarada. No usar un módulo como fuente si faltan permisos. |
| SQLite / FTS5 | SQLite para libros, versículos y notas. Índices B-tree para navegación offline y FTS5 por edición para texto completo, sujeto a disponibilidad en Android. |
| MinisteriumTeX | Edición de material propio y metadatos. Compilar fuera de Android a la representación común. |

## Modelo y recorridos

- **Edición** con ID estable, idioma, procedencia, derechos, esquema de versificación, digest, firma y versión. Claves por edición, libro, unidad textual y localizador original. Una edición predeterminada vive en preferencias; las existentes conservan su ruta de acceso.
- **Equivalencias** por esquema en una tabla versionada de enlaces uno a uno, uno a muchos y muchos a uno, con ausencias conocidas y procedencia. El cambio de edición traduce el ancla visible; si falta correspondencia exacta, muestra el indicador y abre un capítulo verificado. La comparación simultánea desplaza ambos paneles usando equivalencias; conserva la navegación independiente cuando sea necesario.
- **Versículos, notas editoriales y referencias** conservan IDs originales, orden y marcas. Las notas de una edición se diferencian de las anotaciones personales. La resolución de referencias indica ámbito y edición. Enlaces históricos se resuelven en Jerusalén hasta disponer de un alias comprobado. Anotaciones se migran de forma aditiva, con respaldo y pruebas de actualización.
- **Motor de búsqueda** con resultados identificados por edición y filtros de ámbito. El modo de todas las ediciones consulta solo módulos instalados. Lexicon recibe texto seleccionado, idioma y ancla editorial sin compartir notas personales. Funciona offline después de instalar el módulo.
- **Distribución** mediante manifiesto y SQLite inmutable, firma e integridad verificadas, límites de extracción, actualización atómica y reversión. Instalar o retirar módulos conserva las anotaciones y localizadores. Probar con versión mínima de Android y con fuentes de distintos esquemas. La interfaz y los paquetes instalables pertenecen a incrementos posteriores.

## Importador de revisión

`python tools/import_bible_osis.py original.xml metadata.json salida.json` prepara JSON de revisión con SHA-256 del original, versículos contenedores, marcado XML conservado y destinos OSIS. El JSON de metadatos debe incluir `editionId`, `title`, `language`, `versification`, `rightsEvidence` y `useScope` (revisión privada o bajo licencia). La evidencia declarada no acredita por sí sola permiso de redistribución. El importador rechaza hitos, IDs combinados, archivos incompatibles, entidades y sobrescrituras. Mantener el archivo original como autoridad de cotejo. No se incorporan Biblias nuevas a esta rama.

Prioridades: recibir originales y permisos; validar perfiles y equivalencias con dos ediciones autorizadas; construir módulo local y probar la actualización; integrar selector y panel comparativo; incorporar FTS5 y Lexicon.

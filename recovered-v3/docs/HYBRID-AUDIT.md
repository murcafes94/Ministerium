# Auditoría y alcance de Ministerium Hybrid

La revisión partió de `8b9bdc6` en `feature/ministerium-hybrid`. Los 31 commits adicionales ya eran ancestros del HEAD y se conservaron en la rama local `work/ministerium-hybrid-integral`. El rango exacto es `354ea4d..8b9bdc6`.

## Hallazgos corregidos

| Área | Hallazgo | Corrección |
| --- | --- | --- |
| Compilación | Gradle 6.7.1, AGP 4.2.1, Java 8 y Kotlin 1.5 limitaban la actualización. | Gradle 8.13 con checksum, AGP 8.10.1, Kotlin 2.1.21, JDK 17 y SDK 35. |
| Distribución | El proyecto fuente incluía un EPUB del Misal que el flujo de CI quitaba físicamente antes de empaquetar. | Se excluye también en los builds locales por configuración de assets. |
| Conectividad | Los propios de Misa y las consultas RAE podían hacer peticiones en modo offline. | Se aplica la política común con lectura de caché antes de la petición. |
| Lecturas | La acción de lectura solo abría días previamente sincronizados. | Ahora puede solicitar la fecha publicada y volver a la copia local anterior si falla. |
| Calendario | Un año sin archivo se mostraba como una lista de ferias y carecía de una acción de descarga en el calendario. | Se muestra su disponibilidad, se descarga a un archivo temporal acotado y se valida el año completo antes de reemplazarlo. |
| Precedencia | El rango `m*` se presentaba como memoria libre con oficio propio, y una fiesta marcada como principal en domingo se resolvía como domingo genérico. | Se distinguen las conmemoraciones facultativas y se conserva la fiesta asignada en el calendario. |
| Preparación | El flujo de selección solo guardaba preferencias. | Se ejecuta la preparación de fechas con progreso, cancelación y cobertura posterior. |
| Módulos | La descarga requería un catálogo obtenido fuera del flujo principal, y reiniciaba la transferencia después de un fallo. | Se conecta un catálogo configurable con firma fijada, se conserva la descarga parcial y se publica por digest verificado. |
| Persistencia | El catálogo usaba SQLiteOpenHelper con migraciones sin definir. | Room v2 añade migración explícita y una prueba basada en una base v1. |
| Estudio | Algunos resultados del Magisterio abrían el lector con un índice genérico en vez del archivo exacto. | La Mesa de estudio reutiliza el destino de búsqueda y permite comparar dos resultados locales. |
| PDF | Los dos lectores no podían crear notas ni marcas gráficas. | Se integra el almacén existente con notas de página y coordenadas persistentes. |
| Datos personales | La escritura de estudio borraba el archivo anterior antes de renombrar el temporal. | Se conserva el archivo previo hasta el reemplazo atómico. |

## Inventario de funcionalidades

| Estado | Funcionalidad |
| --- | --- |
| Implementada | Modernización, migración de catálogo, calendario nacional 2027 descargable, selección de modos, preparación de fechas con 30 días por defecto, consola de catálogo firmado, descargas comprobadas y reanudables, notas y subrayados PDF, paneles de comparación en Mesa de estudio. |
| Disponible en la base | Diccionario contextual flotante, paneles para lectura bilingüe, consulta de Biblia y referencias de estudio, favoritos, planes, formación y diseño adaptable del inicio. |
| Parcial | La cobertura de las Horas depende del corpus publicado. Los oficios fechados importados llegan hasta octubre de 2026. El leccionario tiene una fuente del mes en curso y todavía requiere una fuente ecuatoriana. El catálogo remoto requiere servidor y clave pública de la publicación real. El catálogo conserva archivos previos para recuperación; falta una política de espacio y caducidad de parciales. |
| Pendiente | Propio validado de Guayaquil, verificación litúrgica de todas las precedencias y traslados locales, preparación de nuevas fuentes para las seis categorías, activación de módulos en lectores, referencias cruzadas completas y bidireccionales, paneles paralelos para cualquier par de recursos, renovación integral de todas las pantallas, perfil de rendimiento y pruebas de distribución en dispositivos. |

## Rango de commits revisado

- 8b9bdc6 Expose registered module archives in the home interface
- 419005b Connect authenticated catalog to archive download and local registration
- cac486b Require catalog signature verification before parsing module descriptors
- e037307 Add detached RSA signature verification for trusted catalogs
- 858b328 Connect verified archive storage to HTTPS downloads
- 8c4689d Stage verified module archives without replacing existing versions
- 9b20cb6 Implement module catalog metadata queries and registration
- 942f631 Add regression test LectionaryAdventBoundaryTest.java
- 548de93 Add regression test ReferenceIdTest.java
- 7f36b0c Align calendar search results with primary celebration policy
- 5d5717d Expose local liturgical coverage in home settings
- 7125f0a Add ReferenceId foundation
- 2b853ff Add ModuleCatalogDb foundation
- 682a315 Add OfflineCoverage foundation
- a77672a Add ContentModuleDescriptor foundation
- 4faad7c Add ContentIntegrity foundation
- f3479a9 Add OfflinePreparation foundation
- 26f0400 Reuse cached readings and preserve existing files on failed replacement
- 4dc7cbe Enforce offline preference in LiturgicalCalendarRepository.java
- 5349ef0 Enforce offline preference in MassReadingsRepository.java
- a40c641 Enforce offline preference in LatinContentManager.java
- f39c36c Introduce shared offline network access policy
- c5e05f6 Validate complete annual calendar coverage before installing downloads
- 6227f6b Preserve installed calendar during replacement and unify primary celebration
- 40816a2 Resolve Advent cycle by civil date regardless of time of day
- ab1bbf4 Allow configurable offline preparation periods with 30-day default
- 05c1347 Separate today's hours shortcut from resumed hours navigation
- 74b79c7 Persist last selected hours date for ordinary navigation
- e21e7b2 Add persisted hybrid and 30-day offline preparation preferences
- 206fc2e Guard malformed daily office options and refine hours margins
- 15c075b Refine home layout and surface study access

## Seguimiento 5.0.7

La Biblioteca de módulos permite abrir documentos de texto desde ZIP registrados. Antes de listarlos o leerlos, comprueba el tamaño y SHA-256 guardados. Una prueba cubre la lectura, las rutas no admitidas y el rechazo de un ZIP modificado. El inventario offline incorpora los recursos personales y de formación ya presentes. Estos cambios amplían la cobertura local de la app. Sigue pendiente la integración de módulos litúrgicos especializados y la preparación de contenido que todavía carece de una fuente publicable.

## Seguimiento 5.0.8

El menú de selección de los lectores permite enviar una cita editable al buscador general o al índice del Magisterio. Biblia, Catecismo y Derecho Canónico usan sus destinos existentes. Se añadió cobertura de citas entre paréntesis, espacios tipográficos y rangos bíblicos inválidos. Sigue pendiente el enlace automático de referencias y sus relaciones recíprocas.

## Seguimiento 5.0.9

El lector y el inventario usan módulos mensuales de Liturgia de las Horas con catálogo firmado, integridad verificada y jurisdicción explícita. La preparación offline busca módulos para las fechas faltantes cuando hay un catálogo configurado. Quedan pendientes un corpus autorizado para las fechas faltantes, el propio de Guayaquil y la integración de paquetes especializados para el leccionario y otros recursos.

## Seguimiento 5.0.10

El dominio indicado por el usuario respondió HTTP 503 en el entorno de prueba. Para comparar el flujo se consultaron el calendario, un día fechado y una página de Laudes de la fuente web que usa el proyecto. Esa fuente presenta el calendario por fecha, una lista de horas y enlaces para pasar entre ellas. Ministerium añadió **Hoy** y **Cambiar hora** para los oficios fechados, con controles nativos y contenido local. Las pruebas de almacenamiento cubren parciales caducados y versiones antiguas, y conservan el vigente y el anterior. [Dominio consultado](https://liturgiadelashoras.org/) · [Calendario de la fuente del proyecto](https://liturgiadelashoras.github.io/) · [Laudes del día de muestra](https://liturgiadelashoras.github.io/sync/2026/oct/11/laudes.htm)

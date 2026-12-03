# Liturgia de las Horas · revisión 5.0.17

Base `feature/ministerium-hybrid` en `0f6b623`, versión 5.0.16. La revisión conserva los lectores y los recursos de ambas lenguas.

| Ruta revisada | Hallazgo y estado |
| --- | --- |
| `HoursV5Activity`, `HoursV5ReaderActivity`, `HoursV5Semantic` | La lista fechada usa la celebración seleccionada y permite cambiar de hora. La biblioteca usa rutas locales temporal y propia. El lector conserva el desplazamiento al recrearse, pero la restauración entre aperturas y la navegación hacia atrás entre horas siguen pendientes. Se añadió un índice de secciones detectadas. |
| `HoursV5Composition`, `HoursV5CommonPolicy`, `HoursV5OfficePolicy`, `SaintOfficeRepository` | Coexisten composición por tipo de bloque y composición previa por intervalos HTML. La agrupación por tipo puede agrupar encabezados sin sus párrafos contiguos. Las memorias de Laudes y Vísperas tienen una ruta específica. Queda pendiente consolidar la composición por unidades completas y validar las reglas con fuentes aprobadas. |
| `HoursDailyRepository`, `OfflineCoverage`, `OfflinePreparation` | Antes se contaba cualquier fecha del manifiesto como cubierta. Ahora se comprueba el JSON de cada hora principal y se distinguen días completos, parciales y ausentes. Los módulos se validan al abrir el ZIP y se excluyen los formularios vacíos, de otra fecha o con una hora incompatible. |
| `HoursEditorialSections`, `compile_hours_tex.py`, `build_daily_hours.py` | El piloto editorial cubre seis formularios y coteja el SHA-256 de la fuente. El importador genera párrafos desde la revisión fijada del repositorio diario. Queda pendiente la cobertura de las ocho horas, las rúbricas y alternativas explícitas y la migración del resto del corpus. |
| `HoursHymnLinks`, `HoursCanticleResolver` | Funcionan los enlaces directos comprobados del temporal de Adviento y los destinos locales compatibles del Benedictus y el Magníficat. «A elección» y los títulos por semanas remiten a secciones con rúbricas y variantes. Requieren identificar la hora, la semana y la condición de uso antes de seleccionar un verso. |
| `LiturgicalResolver`, `LiturgicalCalendarRepository`, `DailyHoursRepository` | Se separan el calendario de Ecuador y el corpus fechado. Las primeras Vísperas tienen una regla de sábado y domingo. Falta resolver las coincidencias, propias y traslados mediante tablas aprobadas y evitar tomar un enlace de vísperas genérico cuando falta uno específico. |
| `LatinHoursActivity`, paquete latino | El lector consulta su manifiesto local e importa paquetes por su propio flujo. El manifiesto de 2026 identifica el EPUB y su SHA-256. Queda pendiente comprobar la edición, su calendario y sus formularios contra una fuente autorizada. No se presupone equivalencia con el español. |

## Límites de cobertura

El inventario mide disponibilidad técnica del **oficio fechado principal**. La biblioteca general y las celebraciones alternativas se consultan en la pantalla de Horas. Un conjunto de horas de dos celebraciones distintas no se cuenta como un oficio completo. La comprobación no certifica fidelidad litúrgica ni aplica al propio de Guayaquil. Las descargas siguen dependiendo de un catálogo configurado, de la publicación de los módulos y de las licencias de cada fuente.

[Corpus diario y procedencia](HOURS_DAILY_V5.md) · [Derechos de contenido](CONTENT-RIGHTS.md) · [Etapas y regresiones](STAGE2.md)

## Verificación

En el corpus fechado de 2026, 260 fechas tienen ocho horas legibles en la celebración principal y 43 tienen siete. En 62 fechas no hay un oficio fechado empaquetado. Por ejemplo, el Domingo de Pascua del 5 de abril queda señalado como incompleto. Este recuento describe el corpus instalado y no presupone la ausencia de textos en la biblioteca general.

La APK de prueba conserva la firma de Ministerium Test y excluye el Misal completo. SHA-256 `49b3a91a8d46e3969c5c87249b6480e0239620c1d9c6f2512b1982ad71cc8b2b`.

Pasaron 35 pruebas y siete validadores. Android Lint terminó sin errores. Se verificó la firma y la coincidencia del SHA-256 de la copia privada. Queda pendiente comprobar visualmente el índice de secciones en Android.

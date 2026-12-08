# Ministerium Lectio 5.0.25 Test

El módulo usa texto de las Biblias y del leccionario local. Las orientaciones son preguntas breves. La oración, reflexión y compromiso los escribe la persona. Los seis EPUB e IA quedan fuera del flujo.

## Accesos y sesión

- Inicio → Lectio divina abre el diario, la lectio de hoy y el acceso a Biblia.
- Lecturas de la Misa → Lectio divina con estas lecturas y Calendario litúrgico → Lectio divina usan la fecha elegida y el motor del calendario e indicaciones del leccionario. Muestra primera y segunda lectura, salmo y Evangelio cuando están disponibles. La copia actual procede de Guadalajara. Se exige que su encabezado de celebración corresponda al local para marcar el registro como litúrgico. Si falta o no coincide, se puede usar el texto como lectio libre. Una fecha sin fuente local no se sustituye por otro día.
- En Biblia, selecciona el pasaje y usa Más → Lectio divina. En el menú del lector también puedes abrir una lectio del capítulo. Al volver se conserva el lector de origen. Desde un segundo pasaje se puede anexar a una lectio libre de la misma edición. La versión actual usa las ediciones que expone el lector instalado. Los módulos multibiblia siguen en su rama.
- En la sesión, «Consultar pasaje» queda accesible mientras avanzas. Cada etapa acepta texto opcional, guarda cambios al escribir y conserva una posición independiente en el itinerario. Actio es el campo de compromiso. Se puede pausar, concluir, reanudar, cambiar título y etiquetas, marcar favoritos, buscar y eliminar. El temporizador de silencio opcional se pausa al salir de la pantalla y no publica notificaciones.

## Datos y privacidad

`private-lectio.db` es una base SQLite de uso privado independiente de Mi estudio. Conserva ID, fechas, modalidad, celebración, cita, edición, ancla, texto, siete etapas, posición, estado, etiquetas y favorito. En dispositivos con SQLite FTS5 utiliza un índice local. Si el motor no incluye FTS5 usa búsqueda local con parámetros. Las escrituras son transaccionales. La base no se comparte ni envía texto a diagnósticos.

No molestar es optativo para la sesión. Solicita el permiso del sistema al activarlo, entra en modo de prioridad, guarda el filtro anterior y lo restaura al pausar, concluir o pasar a segundo plano. Tras un cierre abrupto, la app intenta restaurarlo al volver a abrirse si conserva el permiso. Android puede aplicar sus propias restricciones según la versión.

La exportación guarda un archivo con el selector de documentos de Android. MinisteriumTeX `lectiocampo` usa valores UTF-8 en Base64 como formato de intercambio, incluido el pasaje, y no ejecuta LaTeX. Base64 no cifra. El archivo va al destino elegido y contiene material personal. Es una copia voluntaria de un registro. Falta la restauración desde exportaciones o copias masivas. Copia automática de Android permanece deshabilitada. La base aprovecha el aislamiento de Android y la protección en reposo del dispositivo. El cifrado específico del diario y un bloqueo biométrico opcional requieren una fase propia con recuperación de claves y pruebas de migración.

## Resultados de verificación

Pasaron 67 pruebas Android y siete validadores. Las pruebas nuevas abren una sesión desde un pasaje, avanzan con campos vacíos, reabren el diario, verifican búsqueda y eliminación, comprueban el permiso y la devolución del filtro anterior y prueban la exportación de texto literal. Quedan pendientes actualización y pruebas visuales en dispositivo físico.

La APK de código 75 pesa 98.531.118 bytes, usa `com.fabri.ministerium.test` y conserva el certificado de 5.0.24 Test. SHA-256 `067ebe22257d3368580dea5752b864cbeb8d14174e01c1426b96f0f12e7e09fc`.

## Guía de validación en dispositivo

1. Actualiza desde Ministerium Test 5.0.24. Comprueba que se conservan favoritos, notas y ajustes anteriores.
2. En modo avión, elige una fecha con leccionario y otra sin copia local. Verifica que una celebración distinta no se etiquete como propia.
3. Selecciona varios versículos en Biblia, abre Lectio y avanza dejando etapas vacías. Escribe en dos etapas, pausa y cierra el proceso. Reabre el diario y recupera la sesión, su cita y ambas etapas.
4. Añade un segundo pasaje de la misma edición, marca favorito, busca por una frase y exporta a una ubicación que elijas. Abre el archivo antes de eliminar una entrada de prueba.
5. Activa No molestar con filtro inicial de alarmas. Prueba permiso denegado y concedido, pausa, conclusión, paso a segundo plano y reapertura tras un cierre abrupto. Comprueba el temporizador sin conexión.

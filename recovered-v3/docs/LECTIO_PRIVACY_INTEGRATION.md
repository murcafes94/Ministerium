# Ministerium Lectio: estabilización, privacidad e integración

Base verificada por referencia de código: 5.0.25 Test, commit `1f7fb152856e3e94d16471a3f765ecbbd8e012c9`. Esta auditoría no cambia la versión publicada ni autoriza una versión estable.

## Auditoría funcional

| Acceso | Ruta comprobada en el código | Qué hay que verificar en dispositivo |
| --- | --- | --- |
| Inicio | MainActivityV5 abre el diario con accesos a hoy y Biblia | Abrir en avión, entrar al diario y regresar |
| Lecturas del día | MassReadingsActivity envía la fecha seleccionada | Cambiar la fecha antes de abrir Lectio y comprobar el pasaje |
| Calendario | LiturgicalCalendarActivity ofrece «Lectio divina» y pasa la fecha de la celda | Seleccionar una solemnidad y una feria con lecturas disponibles |
| Selección bíblica | UniversalSelectionMenu abre Lectio con edición, ancla, selección y cita | Seleccionar varios versículos. Al volver, comprobar posición del lector y anotaciones |

La resolución reutiliza el calendario y el leccionario de la fecha. Solo se etiqueta como lectio litúrgica una celebración comprobada por coincidencia normalizada del encabezado. La copia de Guadalajara conserva su procedencia. Cuando faltan encabezado o coincidencia, el pasaje queda disponible como libre. Esta comprobación no equivale a un cotejo versículo por versículo de los propios del calendario particular. Las etapas permiten campos vacíos. Los cambios se guardan transaccionalmente al escribir; la posición y el estado de sesión quedan en el registro.

No molestar conserva el filtro anterior antes de activarse. Al restaurar respeta un filtro manual diferente del que activó la aplicación. Si se pierde el permiso antes de restaurar, conserva el registro para reintentar tras recuperar el acceso. Una interrupción abrupta puede dejar el filtro activo hasta la próxima recuperación posible. No molestar y credenciales siguen sujetos al comportamiento del dispositivo.

## Protección implementada

«Privacidad y copias» ofrece bloqueo opcional al volver al diario. Android 11 y posteriores usan biometría fuerte o credencial del dispositivo. Android anteriores compatibles usan la confirmación de credenciales. Activarlo requiere un bloqueo seguro configurado. La opción de impedir capturas y vistas previas es independiente. El bloqueo activa también la protección de pantalla y desmonta la vista privada en segundo plano.

La copia exportada mediante el selector de Android usa AES-256-GCM, sal aleatoria de 128 bits, nonce aleatorio de 96 bits, autenticación del encabezado y PBKDF2-HMAC-SHA256 de 600.000 iteraciones. Se exige una frase de al menos 12 caracteres. El formato `MLBX1` funciona desde Android 8. No crea archivos temporales en claro. La restauración verifica y valida la copia antes de escribir y agrega registros nuevos por ID en una transacción. Las entradas existentes conservan su versión local. Se valida también el límite de 16 MiB. El selector puede señalar un proveedor en nube que elegirá el usuario; el archivo recibido por ese proveedor está cifrado. La exportación MinisteriumTeX anterior continúa siendo legible y no es una copia cifrada.

«Lectios relacionadas», en el menú del lector bíblico, consulta la misma ancla de capítulo y edición. Devuelve fecha y cita; abrir un registro es una acción separada. No revela texto espiritual en la Biblia. Todavía no cruza versificaciones ni infiere equivalencias con anclas litúrgicas. El diario permanece en su base propia.

## Diseño para cifrado de la base activa

La base v1 y su FTS5, si está disponible, todavía están en claro bajo el almacenamiento privado de Android. El bloqueo de interfaz y FLAG_SECURE no proporcionan cifrado de la base. No se registran los escritos en telemetría o diagnósticos. La configuración de aplicación desactiva el respaldo automático. La copia cifrada ya instalada sigue siendo portable e independiente del Keystore.

Propuesta para v2:

1. Generar una clave de datos aleatoria por instalación. Protegerla con una clave AES-GCM gestionada por Android Keystore. Separar política de autenticación, invalidación y recuperación. Un cambio de ajustes de biometría o credenciales no debe disparar un borrado ni una regeneración silenciosa.
2. Evaluar SQLite cifrado con soporte FTS5 y cifrado comprobado de páginas, índices, WAL y temporales. Si el motor no cubre esas superficies, usar un índice volátil en memoria con búsqueda local y eliminar el índice en claro persistido. Revisar SQLite en Android 6+ y medir el acceso, memoria y búsqueda antes de elegir el proveedor.
3. Migrar con copia cifrada voluntaria disponible. Crear una base cifrada separada, abrirla con la clave envuelta y validar recuentos, IDs, etapas, búsqueda e integridad. Activar con cambio atómico solo después de verificar la copia. Contemplar disco lleno, cierre forzado y clave inaccesible; conservar un camino de recuperación explícito. Revisar WAL y temporales de v1. El borrado lógico no garantiza erradicación física en memoria flash.
4. La rama 5.0.25 solo entiende el esquema en claro. Bloquear una ruta de retorno que deje datos invisibles. La migración requiere ensayo sobre copias y una release de prueba con recuperación por exportación autenticada. Probar credenciales revocadas, pérdida de clave y restauración en otro equipo.

## Integración de ramas

| Rama | Punta auditada | Base con Lectio 5.0.25 | Exclusivos de la otra rama frente a Lectio |
| --- | --- | --- | --- |
| Hybrid remota | `e790f6b` | `e790f6b` | 0 |
| Biblia remota | `3aeb335` | `781ffce` | 1, propuesta e importador OSIS de revisión |
| Lexicon local | `b1e97ff` | `f023c12` | 1, informe de arquitectura; rama remota ausente |
| Lectio publicada | `1f7fb15` | `1f7fb15` | Contiene cuatro commits posteriores a Hybrid 5.0.24 |

Hybrid tiene código 74; Lectio publicado, 75. Sus APK de prueba usan `com.fabri.ministerium.test` y coincide el certificado verificado `32d1f69cf4e0c77abf64bb6534c6d8e920cd38a65c60d07e253dbe5f0105e091`. Biblia y Lexicon tienen código fuente con las versiones base 73 y 71. No se verificó una APK separada de esas ramas. Android impide normalmente instalar un código de versión menor sobre uno mayor. Una futura compilación de integración debe usar un código superior y el certificado correcto.

El catálogo común utiliza Room v2 con migración v1→v2. Lectio añade `private-lectio.db` SQLite v1, aislada de Mi estudio. El almacén personal de estudio mantiene sus archivos, claves y anclas anteriores. El importador de Biblia prepara JSON de revisión, sin migrar datos Android. Lexicon aporta diseño, sin alta de base. Los cambios exclusivos actuales de Biblia y Lexicon no modifican los lectores; al avanzar su implementación, los puntos de solapamiento previsibles son BibleReaderActivity, ReaderChrome, menú de selección, identidad de edición y resolución de referencias.

Integración propuesta: validar la 5.0.25 en dispositivo físico; seleccionar los commits de Lectio sobre una rama de integración, con revisión de los contratos de lector; hacer un candidato firmado con código superior; verificar actualización con datos reales de prueba; incorporar multibiblia y Lexicon después de validar sus formatos e IDs. No se fusionaron ramas. No hay dispositivo conectado a ADB para reproducir una actualización. Ni la coincidencia del certificado ni las pruebas unitarias sustituyen ese ensayo.

## Matriz manual pendiente

- Instalar 5.0.25 sobre 5.0.24 con favoritos, notas y resaltados previos. Comprobarlos y crear una lectio con escritura, pausa y reanudación.
- En el candidato de prueba posterior, conservar una copia privada y ensayar actualización desde ambas versiones. Comprobar las siete etapas, referencias y ajustes, incluso después de cerrar y reabrir. Repetir sin Internet.
- Probar PIN/biometría concedidos, cancelados y revocados, cambio de orientación, pantalla reciente y bloqueo de captura. Probar una copia válida, alterada, clave incorrecta y duplicado con edición local.
- Probar Android 8 y Android 11 o posterior, con y sin FTS5. Validar que No molestar conserva un cambio manual y que la restauración tras reiniciar ocurre solo con permiso.

## Pruebas automatizadas

Pasaron 70 pruebas Android y siete validadores. Las tres regresiones nuevas comprueban el bloqueo inicial y FLAG_SECURE, el rechazo de una copia alterada o con frase incorrecta, la restauración sin sobrescribir, la búsqueda de anclas de capítulo y la recuperación de No molestar sin revertir una elección manual. La prueba de bloqueo comprueba la pantalla y la ausencia de creación de registros antes de autenticar. La autenticación con sensor y credenciales reales queda pendiente del ensayo físico.

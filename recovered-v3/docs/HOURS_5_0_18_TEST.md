# Ministerium 5.0.18 Test

## Cambios e incidencias

- **LH-06, LH-09.** Se retiraron los rótulos automáticos del lector nativo de Horas, conservando el tipo y el orden de los bloques. Se diferencian los títulos, las antífonas, las rúbricas, las citas bíblicas identificables y los símbolos de versículo, respuesta y bendición. El formato usa estilos sobre el texto original. Las reglas de composición y el corpus permanecen intactos.
- **LH-07.** El selector de himnos se presenta como una acción breve «A elección». El título seleccionado, su texto y el índice de secciones permanecen disponibles. Las alternativas están limitadas a las que el lector ya podía resolver en la fuente.
- **LH-08, BIB-01.** Horas V5 reutiliza las acciones nativas de estudio y el almacén existente. Los lectores de Biblia, Derecho Canónico y Leccionario actualizan el menú en la apertura del documento actual, con un solo submenú «Más». Se deja al sistema distribuir las acciones disponibles y se acota la posición del menú WebView a la parte visible del lector.
- Los resaltados nativos usan contraste explícito. Las marcas anteriores que solo guardaban la cita siguen usando esa cita para localizarse. Las nuevas guardan la posición dentro del texto y comprueban que siga coincidiendo al restaurarla. Horas V5 conserva el identificador editorial cuando existe. Para bloques heredados, la clave de la nueva anotación combina el documento, el bloque y su ocurrencia. Una modificación futura de un bloque heredado requerirá una política de reanclaje.
- Quedan pendientes el cotejo integral de símbolos, Invitatorio y conclusiones, los grupos semánticos de salmodia y lecturas, las alternativas de otros tiempos y la cobertura offline completa. Las pruebas visuales en dispositivos deben confirmar el contraste, el tamaño y el posicionamiento de los menús.

## Prueba en teléfono y tableta

1. Conserva la instalación de Ministerium Test y usa su exportación de respaldo si está disponible. Instala la APK como actualización sobre 5.0.17. Comprueba que siguen las notas, los marcadores, los resaltados y las preferencias anteriores. En la prueba registra el modelo y la versión de Android.
2. En **Liturgia de las Horas → Biblioteca local**, abre el 4 de diciembre de 2026 y entra en **Laudes** y **Vísperas**. Abre **A elección** y alterna ambos himnos. Verifica que el texto conserva las estrofas, que las antífonas aparecen en los lugares prescritos por el formulario y que los títulos de salmos se distinguen. Usa **Ir a una sección**, gira el dispositivo y comprueba la posición y el himno seleccionado.
3. Repite en **Claro**, **Oscuro** y **Sepia**. Usa tamaño de letra normal y ampliado. Revisa títulos, rúbricas, sentencias, símbolos de respuesta, resaltados y el diálogo de himnos. En tableta, prueba horizontal y vertical.
4. Selecciona un fragmento al comienzo y al final de la ventana en Horas, Biblia, Derecho Canónico y Leccionario. Comprueba que el menú se mantiene visible, que «Más» aparece una sola vez y que Biblia y Derecho abren las acciones sobre el capítulo o canon actual después de navegar. En Horas, crea una nota y un resaltado y vuelve a abrir la sección para comprobar su restauración. Repite la navegación de Horas en modo avión con la biblioteca local.
5. Si hay una discrepancia, registra fecha, hora, fuente, tema, orientación y acción. Una captura o vídeo corto permite ubicar el punto de la lectura y el menú exacto.

## Resultado registrado

El incremento A pasó sus pruebas antes de comenzar B. La compilación final completó `testDebugUnitTest assembleDebug lintDebug`: 39 pruebas sin fallos y Lint con 0 errores y 782 advertencias. También pasaron siete validadores y las tres pruebas del auditor de la fuente. El dispositivo de ejecución carecía de un emulador con imagen Android disponible. Esta entrega no certifica instalación ni comportamiento visual en hardware.

La APK tiene 98.448.670 bytes, paquete `com.fabri.ministerium.test` y código de versión 68. Se verificaron las firmas v1 y v2, el certificado compartido con la 5.0.17, la alineación y el contenido del ZIP. SHA-256 `6fffa13cf998e62d9643d8d75220b327a444d10efca158955c51dff47af549da`.

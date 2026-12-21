# Ministerium 5.0.29 Test — LIT-011

Candidata: `5.0.29-hybrid-preview-test`, versionCode 79. Paquete de prueba conservado: `com.fabri.ministerium.test`. Rama de trabajo `fix/lit-011`; no modifica `main`.

## Causa raíz y solución

La disponibilidad consultaba `navigation.tsv` y los hijos del TOC. Las ferias privilegiadas de Adviento tienen encabezados internos distribuidos en varios archivos y no tienen esas entradas. Además, los formularios fechados contienen solo las partes propias: la lectura de un archivo aislado tampoco produce una hora completa.

`editorial/temporal-adviento.tex` registra 31 fuentes de hora para ocho fechas y 14 entradas del grupo del salterio/Temporal posterior al 17. El compilador limitado `compile_late_advent.py` contrasta cada referencia con los encabezados instalados y genera `semantic/hours-late-advent.json`. Android interpreta estos datos; no ejecuta LaTeX. Rechaza comandos, rutas y referencias duplicadas o ajenas al inventario.

`HoursLateAdvent` compone las ferias por remisiones explícitas: himno y salmodia del día/semana, más lectura, responsorio, cántico evangélico, preces y oración de la fecha. Tercia, Sexta y Nona se aíslan antes de añadir sus lecturas. Una fuente que no satisface los requisitos provoca un estado de contenido no disponible; no se repara con textos de otra fecha.

Se distingue el grupo de la semana III anterior y posterior al 17, también al resolver el domingo. Las remisiones dominicales recuperan las lecturas de la fecha y conservan la oración dominical. Cuando el propio dominical remite al cántico de la fecha, se resuelven antífona y cántico completos. Las primeras y segundas Vísperas reciben la antífona mayor de su fecha sin reemplazar su salmodia, preces u oración dominicales.

El 24 conserva sus tres antífonas propias de Laudes. Por la tarde abre I Vísperas de Navidad, que están impresas en la página inicial de la solemnidad sin una entrada de navegación propia. Completas usa el formulario después de I Vísperas y la identificación/tiempo de Navidad.

## Cotejo con los PDF

| Fuente | Verificación aplicada |
| --- | --- |
| Tomo I, pp. 164–167 | Organización de textos comunes desde el 17; Invitatorio antes del 24 y propio del 24; remisión al Ordinario. Se conserva el selector ya implementado. |
| Tomo I, pp. 168–211 | División de los propios fechados y relación con las partes de la feria del salterio. |
| Tomo I, pp. 159–163 | Remisiones dominicales y conservación de los elementos propios del domingo. |
| Tomo I, p. 189 | El archivo del Oficio del 21 había perdido versículo/respuesta, encabezado de primera lectura, año I y referencia Is 42,10–25. Se recuperan estos metadatos y el breve versículo/respuesta; se conserva la traducción bíblica que ya estaba instalada. |

Se han registrado diferencias de redacción entre PDF y biblioteca. No se sustituye la traducción bíblica ni se mezclan himnos de ediciones distintas. Los PDF completos y sus extracciones no se incorporan al repositorio ni a la APK. Los informes `LIT-CORPUS-001-*` conservan el inventario de los cinco PDF y sus restricciones editoriales.

## Alcance de las pruebas

`HoursLateAdventTest` utiliza exclusivamente assets locales: disponibilidad de las ocho entradas del 16 al 24 en 2026 y 2027; composición de las seis horas diurnas feriales; contenido de himnos; lecturas/ciclos I–II; las siete antífonas mayores; remisiones de domingos; antífonas del 24 y transición a Navidad. Una prueba abre la Activity moderna de Laudes del 17 y comprueba el texto finalmente mostrado: salmodia, lectura y oración. Se mantienen las regresiones anteriores de selección, conclusiones, Invitatorio, anotaciones y navegación.

La nueva composición no modifica esquemas SQLite ni borra anotaciones. Mantiene la identidad documental y las claves de los bloques cuyo texto no cambia. Los pasajes antes ausentes pasan a tener unidades nuevas. La actualización real con datos del usuario requiere validación física; no se declara realizada por las pruebas JVM.

## Pendientes y límites

- LIT-001 continúa abierta a la validación física del usuario.
- Esta corrección no convierte todo el corpus en formularios completos ni valida todas las celebraciones de 2026/2027. Las 105 fechas del inventario original requieren una auditoría operativa independiente.
- El inventario de archivos fechados sigue dando 260 fechas de ocho horas, 43 de siete y 62 ausentes en 2026, y ninguna fecha empaquetada para 2027. Ese inventario no mide esta composición desde la biblioteca general ni puede presentarse como cobertura efectiva.
- Falta el cotejo integral de otros tiempos litúrgicos, propios de Ecuador/diocesanos, calendarios particulares y conmemoraciones elegidas manualmente.
- Continúa la migración de rutas antiguas, comunes, difuntos e intenciones; no se eliminan recursos necesarios ni se publica de nuevo el Misal completo.
- No se ha ejecutado una validación en tableta o teléfono. El emulador disponible carece de imagen de sistema instalada; no se presenta una prueba de instalación como realizada.
- La conexión de Google Drive se reautenticó y la entrega privada quedó verificada. El intento alternativo de adjuntar archivos a un borrador de GitHub devolvió 401; el borrador vacío fue eliminado, sin publicar recursos.

## Protocolo de actualización y validación física

1. Instalar sobre 5.0.28 Test sin desinstalar; revisar una nota, favorito y resaltado anteriores.
2. Activar modo avión y elegir «Solo biblioteca local» en Horas V5.
3. Abrir el 17 de diciembre de 2026: las ocho entradas deben estar disponibles. Revisar cada hora, sus alternativas de himnos, salmodia, lectura y oración.
4. Repetir el 16 y los días 18–24; revisar los domingos 20/12/2026 y 19/12/2027 y sus primeras Vísperas el sábado anterior.
5. En Vísperas del 17–23 verificar una única antífona mayor por fecha. El 24 verificar I Vísperas de Navidad y Completas correspondientes.
6. Cerrar y reabrir; comprobar fecha, posición y anotaciones. Repetir en los tres temas y ambas orientaciones.
7. Registrar fecha, hora, fuente seleccionada y fragmento incorrecto. No adjuntar escritos espirituales ni notas privadas al diagnóstico.

## Resultados automatizados de la candidata

- `testDebugUnitTest`: **96 casos, 94 superados y 2 omitidos**, sin fallos. Siete pruebas nuevas cubren LIT-011; las dos omitidas son las pruebas condicionadas al corpus de auditoría anterior.
- Compilador editorial: dos pruebas Python superadas, incluida la correspondencia exacta con el JSON instalado y el rechazo de comandos/rutas/colisiones.
- Validadores Node: 14 de 16 superados. `validate_combined_mass.mjs` reproduce en el HEAD de respaldo el mismo fallo de tres contratos preexistentes. `validate_stabilization_31.mjs` exige la versión 3.1.1 y antiguos recursos generados ausentes; tampoco constituye un control superado de esta candidata. No se cambian ni se omiten estos validadores para aparentar éxito.
- `assembleDebug` y `lintDebug` finalizan correctamente: 0 errores y 810 advertencias de Lint. La suite Python completa añade 8 casos superados (incluye los dos del nuevo compilador). Las comprobaciones automatizadas no sustituyen la instalación y validación física del usuario.

## Identidad e integridad de la APK

- Archivo: `Ministerium-5.0.29-Test-79-LIT011.apk`.
- Tamaño: 99.334.227 bytes.
- SHA-256: `9270addc74c4d976c17f4d270b0ef8e6894a9695eb5f940209b008d761f17895`.
- Certificado SHA-256: `32d1f69cf4e0c77abf64bb6534c6d8e920cd38a65c60d07e253dbe5f0105e091`, coincidente con el publicado para las versiones anteriores.
- Firmas v1 y v2 verificadas; v3/v4 no presentes. ZIP íntegro y alineación verificada.
- API mínima 23, objetivo 34, compilación SDK 35. Se conserva el paquete de prueba y aumenta versionCode de 78 a 79.
- La copia local de 5.0.28 era un enlace simbólico cuyo destino ya no está disponible. No se afirma una comparación binaria ni una actualización instalada sobre ella. La continuidad de certificado se coteja con el registro anterior verificado, no con un APK ausente.

Para reproducir las referencias: `python3 tools/compile_late_advent.py`; verificar con `python3 -m unittest discover -s tools -p 'test_*.py'`. Se mantienen los pasos del README Android para generar los índices de contenido, configurar JDK/SDK y aportar externamente la firma de prueba.

## Entrega privada verificada

[APK 5.0.29 Test en Google Drive](https://drive.google.com/file/d/1t85KjXu35eE4QEWkp4NYmWDS7qeVL9c_/view).

Drive informa `shared=false` y exclusivamente permiso de propietario. El archivo de compilación, los metadatos SHA-256 de Drive y una nueva descarga de esa copia coinciden: 99.334.227 bytes y SHA-256 `9270addc74c4d976c17f4d270b0ef8e6894a9695eb5f940209b008d761f17895`. El código compilado corresponde al commit `88f8084370cc30715466bc4831efdecaccccb1df`. Esta comprobación no sustituye la validación física del usuario.

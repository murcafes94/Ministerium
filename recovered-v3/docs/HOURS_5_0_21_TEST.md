# Liturgia de las Horas en Ministerium 5.0.21 Test

## Correcciones

- El compositor nativo del Oficio de lectura valida cada lectura junto con su responsorio. En fiestas y solemnidades, una lectura propia que sustituye a una del común lleva su propio responsorio. Un responsorio que aparece después de otra lectura o de la oración no completa la pareja.
- En memorias, la primera lectura mantiene su composición ferial. Se busca una segunda lectura completa en el propio y después en el común elegido. Si ninguna pareja está completa, se conserva la ferial.
- El compositor EPUB del santoral aplica la misma comprobación a la segunda lectura. Delimita el formulario por los encabezados de la fuente y evita usar una posición de corte tomada de un archivo distinto. Cuando no hay una pareja válida para una fiesta o solemnidad, se indica que el oficio no está disponible.
- El Invitatorio nativo conserva el salmo del temporal y utiliza la antífona del propio o, si falta, la del común explícitamente seleccionado.

Los formularios fechados y los textos de la edición se mantienen intactos. Los cambios afectan a la selección de bloques ya existentes.

## Resultado de pruebas

Pasaron 51 pruebas Android y siete validadores. Las cuatro regresiones nuevas cubren la asociación de responsorios en fiestas y memorias, el corte en el santoral EPUB y la antífona del común. El paquete sigue siendo `com.fabri.ministerium.test` y la APK conserva el certificado de la 5.0.20. El código de versión es 71.

La APK pesa 98.468.718 bytes y su SHA-256 es `371c8f8820aa2942f101f03e752488313acbce34df49dd1ae4cb50a910b9a5e0`. Queda pendiente la comprobación visual y de actualización en un dispositivo físico.

## Validación manual

Actualiza sobre Ministerium Test 5.0.20. En modo avión, elige una memoria con propio y común, abre el Oficio de lectura y comprueba la correspondencia entre sus lecturas y responsorios. Repite la comprobación en una fiesta. Abre el Invitatorio de la misma celebración y verifica su antífona y su salmo. Repite el recorrido desde la biblioteca local y comprueba los marcadores y resaltados previos.

## Pendientes

El lote corrige la asociación de textos. Sigue pendiente cotejar los formularios uno por uno con el breviario, integrar el Invitatorio en Laudes y en el Oficio de lectura como primera hora, agrupar la salmodia, completar el inventario por jurisdicción y verificar el corpus latino. Se mantiene el requisito de verificar edición, procedencia y permisos antes de ampliar el corpus.

El inventario fechado de 2026 registra 105 fechas incompletas en la APK. En 43 falta únicamente el Invitatorio y en 62 faltan las ocho entradas fechadas. Con las reglas actuales de importación, la fuente de referencia dejaría 73 fechas incompletas, 72 por el Invitatorio y una por las ocho entradas. Estos recuentos corresponden al corpus fechado. La biblioteca local tiene su propia cobertura. [Inventario fecha por fecha](HOURS_REFERENCE_2026.csv).

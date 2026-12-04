# LH-11 · Conclusiones de las horas

## Alcance

El lector español de Horas V5 usa tres modalidades que se eligen en el propio lector o en Ajustes. La primera selección predeterminada es la recitación individual. Las preferencias y las anotaciones existentes mantienen su almacenamiento. El ajuste anterior del lector heredado se conserva como dato de compatibilidad.

- **Laudes y Vísperas separadas.** La recitación individual y la comunidad presidida por un laico usan la bendición en primera persona. En comunidad presidida por sacerdote o diácono se presentan saludo, bendición común y despedida. La oración propia de la hora conserva su posición y su texto.
- **Completas.** Las tres modalidades usan la bendición propia. En el lector del formulario semántico local se ofrece la antífona pascual en Pascua y, fuera de ese tiempo, las opciones del corpus existente. Los oficios fechados conservan su antífona editorial. Las conclusiones son unidades independientes con identificador persistente y entrada en el índice del lector común.
- El tratamiento de conclusiones se aplica después de resolver el formulario. Reconoce los finales completos que coinciden con las fórmulas conocidas. Si encuentra material conclusivo sin identificar, conserva el texto. Los módulos descargados sin metadatos de edición mantienen la presentación de su propio formulario. Las horas unidas a la Misa quedan fuera de este cambio.

## Procedencia y verificación

Las unidades están en `editorial/conclusiones.tex`. El compilador genera JSON y SQLite, coteja la transcripción con el archivo de referencia y CI comprueba el resultado JSON. Las fórmulas individuales y de Completas se cotejaron con el corpus local. Saludo y despedida corresponden a la OGLH 54. Se cotejó la bendición común con los formularios castellanos con «vosotros» publicados por la Conferencia del Episcopado Mexicano. La secuencia de Completas corresponde a OGLH 90–92. [OGLH 54](https://www.clerus.org/bibliaclerusonline/es/f5l.htm) · [OGLH 90–92](https://www.clerus.org/bibliaclerusonline/es/f5m.htm) · [Formularios castellanos](https://cem.org.mx/liturgia-de-las-horas-7-de-julio-jueves-xiv-del-tiempo-ordinario/)

Queda pendiente el cotejo con un ejemplar físico identificado y la incorporación de bendiciones alternativas autorizadas de la misma edición con sus condiciones de uso. Esta entrega conserva la bendición común. También queda pendiente revisar los cierres excepcionales del Triduo y todas las remisiones de las ediciones heredadas. El cambio se publica en la versión de prueba 5.0.19 sobre la base 5.0.18.

## Resultados

Pasaron 42 pruebas Android y siete validadores del proyecto. La regresión aplica las nueve combinaciones a tres formularios fechados, verifica la operación repetida sin duplicaciones y comprueba la conservación de la oración y de la antífona suministradas. También se probaron la preferencia predeterminada y la antífona pascual. Las siete bendiciones del paquete semántico local de Completas coinciden con la unidad compilada. Se comprobó el JSON con una regeneración independiente. Android Lint terminó sin errores. Queda pendiente la comprobación visual en Android.

## Prueba de la APK 5.0.19

Instala Ministerium Test 5.0.19 como actualización. En Laudes o Vísperas del 9 de marzo de 2026, abre el control de modalidad y alterna las tres opciones. La oración propia debe permanecer y el saludo y la despedida deben aparecer únicamente en la opción de sacerdote o diácono. En Completas, las tres opciones deben conservar la misma bendición. Para comprobar la antífona pascual, usa el formulario de la biblioteca local durante Pascua. Repite en modo avión y verifica las notas, los marcadores y las preferencias de la instalación anterior.

La versión 5.0.19 pasó 44 pruebas y siete validadores. La prueba ampliada procesó las 1.223 entradas fechadas de Laudes, Vísperas y Completas, incluidas sus variantes. Otra regresión comprueba que se conserva un cierre editorial con una fórmula sin identificar. Lint registró 0 errores y 784 advertencias. Se verificaron las firmas v1 y v2 con el mismo certificado que la 5.0.18. Queda pendiente la comprobación física del breviario y la instalación en un dispositivo.

SHA-256 de la APK `ae378e97b408685c412745c5cee48fc6e2036cf5a149d13c4dc2389366e1729e`.

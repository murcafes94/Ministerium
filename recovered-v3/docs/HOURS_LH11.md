# LH-11 · Conclusiones de las horas

## Alcance

El lector español de Horas V5 usa tres modalidades que se eligen en el propio lector o en Ajustes. La primera selección predeterminada es la recitación individual. Las preferencias y las anotaciones existentes mantienen su almacenamiento. El ajuste anterior del lector heredado se conserva como dato de compatibilidad.

- **Laudes y Vísperas separadas.** La recitación individual y la comunidad presidida por un laico usan la bendición en primera persona. En comunidad presidida por sacerdote o diácono se presentan saludo, bendición común y despedida. La oración propia de la hora conserva su posición y su texto.
- **Completas.** Las tres modalidades usan la bendición propia. En el lector del formulario semántico local se ofrece la antífona pascual en Pascua y, fuera de ese tiempo, las opciones del corpus existente. Los oficios fechados conservan su antífona editorial. Las conclusiones son unidades independientes con identificador persistente y entrada en el índice del lector común.
- El tratamiento de conclusiones se aplica después de resolver el formulario. Reconoce los finales completos que coinciden con las fórmulas conocidas. Si encuentra material conclusivo sin identificar, conserva el texto. Los módulos descargados sin metadatos de edición mantienen la presentación de su propio formulario. Las horas unidas a la Misa quedan fuera de este cambio.

## Procedencia y verificación

Las unidades están en `editorial/conclusiones.tex`. El compilador genera JSON y SQLite, coteja la transcripción con el archivo de referencia y CI comprueba el resultado JSON. Las fórmulas individuales y de Completas se cotejaron con el corpus local. Saludo y despedida corresponden a la OGLH 54. Se cotejó la bendición común con los formularios castellanos con «vosotros» publicados por la Conferencia del Episcopado Mexicano. La secuencia de Completas corresponde a OGLH 90–92. [OGLH 54](https://www.clerus.org/bibliaclerusonline/es/f5l.htm) · [OGLH 90–92](https://www.clerus.org/bibliaclerusonline/es/f5m.htm) · [Formularios castellanos](https://cem.org.mx/liturgia-de-las-horas-7-de-julio-jueves-xiv-del-tiempo-ordinario/)

Queda pendiente el cotejo con un ejemplar físico identificado y la incorporación de bendiciones alternativas autorizadas de la misma edición con sus condiciones de uso. Esta entrega conserva la bendición común. También queda pendiente revisar los cierres excepcionales del Triduo y todas las remisiones de las ediciones heredadas. El cambio se publica sobre la base 5.0.18.

## Resultados

Pasaron 42 pruebas Android y siete validadores del proyecto. La regresión aplica las nueve combinaciones a tres formularios fechados, verifica la operación repetida sin duplicaciones y comprueba la conservación de la oración y de la antífona suministradas. También se probaron la preferencia predeterminada y la antífona pascual. Las siete bendiciones del paquete semántico local de Completas coinciden con la unidad compilada. Se comprobó el JSON con una regeneración independiente. Android Lint terminó sin errores. Queda pendiente la comprobación visual en Android.

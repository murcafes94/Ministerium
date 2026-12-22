# Correcciones de las capturas de Laudes — revisión 5.0.30 código 81

## Causas y cambios

- **Salmo 100, cita introductoria:** el adaptador reconocía `peq` + `italic` pero omitía la clase editorial `cita`. Se incorpora al rol SENTENCE únicamente en el contexto de una cabecera salmódica. Se normalizan también los espacios inseparables en las claves editoriales para no perder la asociación de metadatos. La sentencia completa, incluida su referencia, se alinea a la derecha y al 85 % de tamaño.
- **Indicación sobre el 24 de diciembre:** se perdía la función de la indicación impresa en rojo al extraerla como texto. Se conserva su rol editorial RUBRIC a partir del prefijo rojo de la fuente, sin convertir en rúbrica el texto de una antífona ni sus respuestas. El texto no se elimina por estar consultando otro día.
- **Salmos y títulos:** se mantienen centrados el número del salmo y las cabeceras dentro de la unidad salmódica. Se conserva la separación entre título temático y sentencia.
- **Benedictus:** la continuidad poética no se propagaba a sus bloques TEXT cuando no pertenecían a un grupo salmódico. Recibían espaciado anterior/posterior de párrafo en cada verso. Se mantiene el flujo poético hasta la sección siguiente, aplicando el espaciado de estrofas y la sangría de continuación en lugar del espaciado de prosa. La cabecera añadida del lector se omite cuando el propio texto ya comienza por Benedictus; el nombre original se centra mediante spans.
- **Preces:** las marcas originales `bot` y `lef` se reutilizan como petición y continuación. Se reduce el espacio interior de cada pareja, se separan las peticiones y se añade una raya visual a las continuaciones. Esa raya no se inserta en el texto ni desplaza anotaciones. Se mantiene la rúbrica de intenciones libres y se diferencia la cabecera Preces.

Los cambios se aplican a metadatos y al renderizador nativo, sin modificar el corpus, los IDs de bloque, el texto seleccionado ni los rangos persistentes. Se conservan los temas y las preferencias Aa. El paquete y certificado de actualización se mantienen.

## Regresión y prueba física

`HoursDecemberScreenshotsTest` reproduce la cita del Salmo 100 y la indicación del 24 desde `index_split_120.html`; las cuatro parejas de preces del día 22 desde `index_split_159.html`; y las reglas de continuidad poética del Benedictus. Las pruebas comprueban la conservación de caracteres, alineación, tamaño relativo, rúbricas y márgenes sin inserciones en el texto.

En la tableta, consultar Laudes del 22 y 24 de diciembre de 2026 exclusivamente desde biblioteca local. Revisar citas, títulos, versos, estrofas, Benedictus y preces en claro, oscuro y sepia; girar el dispositivo, cambiar Aa, crear/reabrir resaltados y volver atrás. Comprobar también una hora con oficio fechado, porque sus metadatos de origen pueden diferir de la biblioteca general. La fidelidad completa del corpus y LIT-001/LIT-011 no se declaran cerradas sin validación física.

Las tres nuevas regresiones de estas capturas están superadas dentro de la batería de 113 casos (111 correctos, 2 omitidos). La prueba del Salmo 100 conserva sus cuatro versos originales; las reglas de presentación no alteran los caracteres seleccionados.

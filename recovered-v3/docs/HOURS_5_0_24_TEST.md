# Refinamiento de Horas 5.0.24 Test

## Fuente y presentación

El recurso local `hours-clean/advent/OEBPS/Text/index_split_033.html` contiene «(R Aleluya.» en las Bodas del Cordero y especifica que en canto se intercalan las respuestas y en recitación bastan al principio y final de cada estrofa. El lector representa la forma defectuosa como «(R. Aleluya.)» con un tramo de dibujo. Conserva el texto original y sus desplazamientos para que sigan funcionando selección y resaltados. La copia conserva la lectura literal de la fuente archivada. Se distinguen respuestas intercaladas y finales cuando se identifican los versos. La edición íntegra sigue disponible y no se introducen interruptores de recitación y canto hasta comprobar toda la segmentación y su correspondencia con la fuente.

El importador local utiliza las marcas de párrafo de las preces cuando están disponibles: `respuesta`, `bot` y `lef` distinguen respuesta común, primera parte y continuación. El renderizador reconoce las fórmulas verificadas de intenciones libres como rúbricas. El modelo asigna roles a intervalos sin cambiar los offsets de la selección. Los formularios que perdieron la estructura en el origen requieren revisión; la clasificación conservadora no divide peticiones por conjetura.

Los ajustes añaden espaciado anterior y posterior al párrafo, entre estrofas y entre unidades. Se mantienen los ajustes de tamaño e interlineado y se usa 1,4 en instalaciones sin preferencia explícita. Los versos mantienen su salto de línea. Los títulos de salmo identificados se centran; las sentencias identificadas se alinean a la izquierda. Los tramos reutilizan la paleta del lector, incluidas las variantes clara, oscura y sepia.

## Resultados

Pasaron 62 pruebas Android y siete validadores. La regresión comprueba la corrección visual del paréntesis en la fuente de Vísperas, la clasificación de las rúbricas, la persistencia y que el calendario local selecciona la Inmaculada Concepción el 8 de diciembre de 2026. La APK pesa 99.151.670 bytes y usa el paquete y certificado de 5.0.23 Test. SHA-256 `ac73dc6ec94acad50e2021e5a8162575b13f6c21ff34f9d45d65e3a8b90ef5a5`.

## Validación en tableta

1. Actualiza encima de 5.0.23 Test y gira la tableta entre vertical y horizontal. En «Aa», cambia por separado el tamaño, interlineado y cada espaciado. Cierra y abre el lector y comprueba los valores.
2. Abre Vísperas del 6 de diciembre desde la biblioteca en modo avión. Inspecciona las cuatro estrofas de las Bodas del Cordero. Comprueba que el paréntesis corregido no se repita ni altere las respuestas finales.
3. Abre Laudes del 8 de diciembre. Comprueba el nombre de la celebración en el calendario aplicable y la instrucción de intenciones libres. Repite en las tres paletas y verifica un resaltado y una nota preexistentes.
4. Compara el menú de selección de Horas con el de Biblia. En 5.0.24 se conservan los dos adaptadores existentes. Horas nativo delega en TextViewReaderChrome y la Biblia en UniversalSelectionMenu. El acceso a diccionario para frases y el recorrido de RAE en línea siguen siendo distintos; quedan registrados para Lexicon.

Falta el cotejo físico y editorial exhaustivo, la agrupación completa de peticiones en formatos sin marcas, y el selector de presentación íntegra, recitada o cantada. El proyecto multibiblia permanece separado.

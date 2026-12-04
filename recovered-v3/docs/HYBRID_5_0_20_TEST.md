# Ministerium Hybrid 5.0.20 Test

La compilación de prueba usa el paquete `com.fabri.ministerium.test`, código 70 y Android 6.0 o posterior.

## Causas y correcciones

| Incidencia | Causa en 5.0.19 | Corrección |
| --- | --- | --- |
| LH-12 | Los dos spans de color que pintaban cada resaltado carecían del identificador de la anotación. El menú se limitaba a la selección de texto nuevo. | Los spans identifican el registro por su ID persistente. El menú opera sobre ese ID y permite elegir cuando coinciden varios. La nota y el color se guardan en el mismo registro. Deshacer restaura ese registro con sus anclas y metadatos. |
| BIB-01 | Los enlaces de la ficha se convertían a HTML de Android sin activar la interacción ni resolver los destinos según el índice local. | Los enlaces activan una vista previa. Cada vínculo conserva su texto editorial y una dirección separada con libro, capítulo e intervalo. El lector confirma los versículos contra los marcadores del capítulo instalado. Al abrir, desplaza a la primera coincidencia y señaliza temporalmente los destinos. |
| LH-13 | Horas usaba un ancho máximo fijo. El punto de los signos litúrgicos podía quedar fuera del estilo y las respuestas compartían el estilo del cuerpo. | Horas calcula el ancho con las preferencias y el espacio disponible. Resalta los signos completos y diferencia el texto de respuesta. Las categorías semánticas previas de rúbrica, antífona, oración, bendición y despedida se conservan. |

El archivo personal sigue usando el formato de 5.0.19. Los identificadores de documento y sección, el texto ancla y los desplazamientos existentes siguen siendo válidos. Si un resaltado antiguo carece de rango válido, se conserva la recuperación anterior por coincidencia de texto.

La navegación bíblica usa la versificación de la Biblia de Jerusalén instalada. Comprende listas y rangos dentro del capítulo, herencia de libro o capítulo y las abreviaturas que reconoce el índice. Una cita que no se puede interpretar o verificar queda registrada en el diagnóstico `BibleReferences`. Los sufijos de subdivisión llevan al versículo contenedor cuando la edición digital sólo marca el versículo entero. Queda pendiente el cotejo exhaustivo de las referencias que cruzan capítulos o presentan notación editorial compuesta.

La revisión litúrgica de esta entrega es de presentación y de regresión de las conclusiones existentes. El cotejo físico integral de fórmulas y alternativas sigue pendiente. [Reglas y fuentes de LH-11](HOURS_LH11.md).

## Resultados de compilación y pruebas

- `testDebugUnitTest`, `assembleDebug` y `lintDebug` completados. Pasaron 47 pruebas incluidas la regresión de los ocho enlaces editoriales de Génesis 2,7, el menú al tocar un resaltado y la persistencia y restauración de anotaciones. También pasaron las regresiones de conclusiones de Horas en 1.223 formularios fechados.
- Pasaron los siete validadores. Lint registró 0 errores y 785 advertencias.
- Se verificaron el paquete, el código 70, la integridad del ZIP, la alineación y las firmas v1 y v2. El certificado coincide con la copia entregada de 5.0.19.
- La APK pesa 98.468.966 bytes. Su SHA-256 es `441f65e41d4db5e1921877ddcc580fb9b67277564d9d721f637d81b0b24fbbf7`.
- Falta ejecutar la validación visual y la instalación encima de la 5.0.19 en un teléfono y una tableta reales.

## Validación manual en teléfono y tableta

1. En 5.0.19 crea una nota, un favorito y un resaltado. Instala 5.0.20 Test encima desde el archivo de Drive. Conserva la instalación anterior si Android rechaza la actualización. Comprueba los registros que creaste.
2. Activa el modo avión. En Laudes, crea dos resaltados que se solapen. Toca la zona común, elige uno y cambia su color. Añade una nota y copia el fragmento. Elimina el resaltado y deshazlo. Cierra la app y ábrela. Comprueba el color, la nota y el otro resaltado. Elimina uno de nuevo y verifica que sólo quede el otro tras reiniciar.
3. En la Biblia, abre Génesis 2,7 y sus referencias relacionadas. Comprueba Gn 2,7, Qo 3,20–21 y 12,7, Sb 15,8 y 11, Sal 104,29–30, Jb 34,14–15 y 33,4, y 1 Co 15,45. La vista previa debe abrirse en modo avión. Abre el pasaje, comprueba la señal temporal y pulsa Atrás para recuperar el capítulo de origen.
4. En Laudes, Vísperas y Completas, cambia entre lectura individual, laical comunitaria y con ministro ordenado. Revisa las oraciones y despedidas, los símbolos ℣. y ℟. y sus respuestas. Comprueba los tres temas y ajusta márgenes e interlineado desde «Aa». Repite en vertical y horizontal.

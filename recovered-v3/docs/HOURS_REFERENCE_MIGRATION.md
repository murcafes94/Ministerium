# Auditoría y propuesta de migración de la Liturgia de las Horas

## Fuente examinada

Rama base de Ministerium `feature/ministerium-hybrid`, versión 5.0.17, revisión `f4ea114`. Referencia examinada `898e863473432b0a11d4041dc52b18ba522d1e23`, publicada el 1 de diciembre de 2026. Se examinó el árbol completo y el historial accesible de la rama principal, con 2.787 commits desde febrero de 2019. El análisis de contenido por hora se concentró en las 365 fechas de 2026. [Repositorio de referencia](https://github.com/liturgiadelashoras/liturgiadelashoras.github.io/tree/898e863473432b0a11d4041dc52b18ba522d1e23)

### Almacenamiento y ejecución

- El árbol tiene 30.283 archivos, de los cuales 30.248 son HTML. Los textos están en `sync/AAAA/mes/DD/`: cada oficio tiene su archivo HTML y el índice local enlaza a las horas disponibles. Hay subcarpetas numéricas para variantes y algunos días solo tienen formularios dentro de esas subcarpetas.
- La portada y el JavaScript calculan rutas a archivos estáticos. En el repositorio no hay motores de composición, bases de datos, submódulos ni solicitudes dinámicas identificadas que obtengan los textos. Los dominios HTTP detectados en HTML y JavaScript corresponden a declaraciones XHTML y a recursos gráficos del mismo sitio. No se encontró un corpus maestro separado por Ordinario, Salterio o Propios.
- El fragmento de un oficio puede remitir a otra parte u ofrecer variantes mediante enlaces o rúbricas. Por ejemplo, hay menciones al Salmo invitatorio y antífonas en el Oficio de lectura que no equivalen a un Invitatorio independiente. El importador actual elimina también el texto dentro de los enlaces. Esto es útil para retirar navegación, pero impide confiar en él para conservar enlaces editoriales de una unidad. El rendimiento y la composición de Ministerium se mantendrán independientes del sitio.

### Edición, código y textos

- Los formularios están en castellano y contienen atribuciones y referencias puntuales, pero no se encontró un colofón verificable con editorial, ISBN, edición y jurisdicción comunes a todo el corpus. La similitud con el breviario físico permite usarlo para localizar diferencias. La edición requiere cotejo por sección con un ejemplar identificado.
- GitHub devuelve `license: null`. No se localizó un archivo de licencia del código ni una declaración general de derechos de los textos en el árbol o en el historial por nombre. El aviso de privacidad trata el uso de datos. La licencia del código del sitio y los permisos de reproducción de cada edición litúrgica deben comprobarse por separado. Los textos, estilos, scripts y recursos del sitio permanecen fuera de esta entrega de auditoría. [Aviso de privacidad](https://github.com/liturgiadelashoras/liturgiadelashoras.github.io/blob/898e863473432b0a11d4041dc52b18ba522d1e23/privacy/index.htm)
- Se debe registrar titular, edición, idioma, jurisdicción y alcance del permiso antes de usar contenido como fuente de una distribución. La constitución apostólica ayuda a situar la edición litúrgica, y las reglas de composición se cotejarán cláusula por cláusula con la OGLH y las normas del calendario, en sus textos aprobados. [Laudis canticum, Santa Sede](https://www.vatican.va/content/paul-vi/la/apost_constitutions/documents/hf_p-vi_apc_19701101_laudis-canticum.html)

## Comparación de 2026

El corpus empaquetado se generó desde `45ea5e0c73c6df1b312f75c7f79cd5889e81d4cd`. Las 3.165 entradas de todas sus variantes apuntan a un HTML presente e idéntico por SHA-256 en la nueva revisión. El diff de 2026 agrega 671 archivos en noviembre y diciembre. Los recuentos que siguen usan la primera variante con archivos legibles en cada fecha y la regla **actual** que genera el Invitatorio. No combinan horas de variantes distintas ni certifican el orden litúrgico de la fuente.

| Situación en la APK | Situación con la referencia de diciembre | Fechas |
| --- | --- | ---: |
| Ocho horas | Ocho horas según la regla actual | 260 |
| Siete horas | Siguen faltando los Invitatorios separados | 43 |
| Sin oficio fechado | Ocho horas según la regla actual | 32 |
| Sin oficio fechado | Siete horas, falta Invitatorio separado | 29 |
| Sin oficio fechado | No hay formulario fechado, 3 de mayo | 1 |

De las 105 fechas inicialmente incompletas, 32 alcanzan la cobertura técnica de ocho horas en la referencia. Quedan 72 fechas sin Invitatorio independiente con la regla actual y una sin formulario fechado. En 71 de esos 72 Oficios de lectura hay una mención al Invitatorio sin un encabezado independiente anterior al himno. El 5 de abril no hay tal mención en el Oficio de lectura. Estos casos requieren cotejar la rúbrica y el Ordinario antes de resolverlos. De los textos normalizados del oficio principal, aparecen grupos repetidos en todas las horas, como 75 grupos en Completas y dos en el Oficio de lectura. La igualdad de texto sirve para identificar candidatos de revisión y puede corresponder a una repetición litúrgica legítima.

El CSV identifica cada hueco de la APK y de la referencia por fecha y hora, registra la ruta de la variante y distingue un problema de extracción de la falta de un formulario completo. [Inventario de 365 fechas](HOURS_REFERENCE_2026.csv)

## Propuesta de migración

1. **Identificar las fuentes aprobadas.** Registrar la edición del breviario físico, su jurisdicción, la referencia editorial y los permisos. Conservar la revisión, la ruta y SHA-256 de cada fuente y anotar los cotejos o desacuerdos. Mantener el calendario de Ecuador y los futuros propios diocesanos como datos independientes con sus fechas de vigencia.
2. **Preparar unidades semánticas en MinisteriumTeX.** Separar Ordinario, Propio del Tiempo, Salterio, Propio de los Santos, Comunes, salmodia complementaria, himnos y apéndices. El identificador de unidad será editorial e inmutable dentro de su edición. El texto, número, cita, idioma y función litúrgica se registrarán por unidad. Las rúbricas, alternativas, límites de las secciones y relaciones de una lectura con su responsorio se expresarán como datos.
3. **Publicar datos compilados para Android.** Transformar unidades, formularios e índices en JSON versionado o tablas SQLite según el tamaño de cada paquete. Resolver las referencias en compilación, conservar el origen de cada unidad y verificar el rango de fechas y la integridad antes de instalar. El lector nativo carga los datos compilados. Una actualización fallida conserva la última copia verificada.
4. **Separar calendario y selección de textos.** Resolver celebración, rango, memoria facultativa y concurrencia primero. Una receta aprobada elige luego las unidades de la hora. Cada reemplazo conserva su fuente. Modelar primeras y segundas Vísperas por separado. Aplicar salmodia complementaria solo cuando proceda. Ante un formulario sin referencia validada, mostrar la parte faltante y conservar el acceso manual. Evitar derivar transferencias o condiciones de variantes a partir del nombre de la carpeta.
5. **Integrar dos recorridos nativos.** «Rezar hoy» abre la hora resuelta para la fecha y el calendario seleccionado. «Breviario» navega por los cuatro tomos y por sus secciones. Los identificadores permiten búsqueda, marcadores, anotaciones, referencias y apertura en la Mesa de estudio. Las ediciones latinas se indexarán por separado. Los enlaces entre idiomas solo se incorporarán cuando exista correspondencia comprobada.
6. **Validar antes de ampliar.** Preparar pruebas por fecha, jurisdicción y variante, con orden esperado de secciones y fuente de la regla. Comparar contra el texto físico identificado y conservar la regresión del lector offline y de datos personales. Probar primero el conjunto representativo y ampliar el corpus por lotes únicamente con autorización documentada.

### Casos de cotejo inicial

| Caso 2026 | Fechas de control | A comprobar |
| --- | --- | --- |
| Adviento | 3, 4 y 8 de diciembre | San Francisco Javier, himnos alternativos, Inmaculada y jerarquía de variantes. |
| Navidad | 24, 25 y 27 de diciembre | Primeras y segundas Vísperas, noche de Navidad, Sagrada Familia e Invitatorio. |
| Cuaresma | 9 y 19 de marzo | Feria, solemnidad de san José, rúbricas y propias. |
| Triduo | 2–4 de abril | Correspondencia de cada hora con el rito y las rúbricas particulares. |
| Pascua | 5 de abril, 3 y 24 de mayo | Domingo de Pascua con Invitatorio pendiente, fecha ausente y Pentecostés. |
| Concurrencias | 7–8 y 26–27 de diciembre | Selección de vísperas y límites entre civil, litúrgico y celebración siguiente. |

Las fechas de control son casos para probar. Que el HTML exista no confirma la fidelidad de sus formularios ni el calendario que aplicó el sitio.

## Reproducir la auditoría sin generar recursos para la APK

Desde `recovered-v3/`, con el corpus original generado de 5.0.17 y un clon local de la referencia:

```sh
git -C RUTA_AL_CLON archive 898e863473432b0a11d4041dc52b18ba522d1e23 sync/2026 | tar -x -C RUTA_TEMPORAL
python3 tools/audit_hours_reference.py RUTA_TEMPORAL app/src/main/assets/hours-daily docs/HOURS_REFERENCE_2026.csv
python3 tools/test_audit_hours_reference.py
```

## Verificación de la APK 5.0.17

Se recalculó el SHA-256 del archivo firmado conservado en la compilación local y coincide con el SHA-256 registrado por Drive. El paquete es `com.fabri.ministerium.test`, código 67, con el certificado de Ministerium Test. El archivo de Drive mide 98.443.505 bytes.

`49b3a91a8d46e3969c5c87249b6480e0239620c1d9c6f2512b1982ad71cc8b2b`

La copia que llegó al dispositivo no está disponible para inspección. Su archivo o el SHA-256 calculado directamente sobre esa descarga permitiría determinar si los bytes coinciden. [APK privada verificada](https://drive.google.com/file/d/1FRlq5fjDUg_K66KB6EHqW2qbLToOotgi/view?usp=drivesdk)

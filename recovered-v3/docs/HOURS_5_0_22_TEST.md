# Invitatorio en Ministerium 5.0.22 Test

## Causa y corrección

El 4 de diciembre de 2026 carece de oficio fechado en los recursos de la APK. La biblioteca local apuntaba a `hours-clean/advent/OEBPS/Text/Section0003.html`. Esa página contiene dos formularios y un catálogo común de cuatro salmos. El lector general convertía la página en una secuencia continua, incluidas las opciones del menú y una segunda invocación.

El nuevo lector resuelve la antífona del formulario antes de pintar el oficio. La fecha distingue el 16 y el 17 de diciembre en el temporal de Adviento. Si hay una antífona verificable del propio o del común seleccionado, se utiliza esa fuente. Los oficios fechados usan la antífona de la variante elegida. Los textos sin antífona verificable indican que falta el contenido.

`editorial/invitatorio.tex` declara los formularios y anclas del salterio. El compilador produce unidades con identificadores, referencia a la fuente y SHA-256 de la edición local. El lector Android consume el JSON. El selector muestra el salmo elegido con título, sentencia, estrofas y doxología. En comunidad se alterna la antífona con las estrofas. En recitación individual se puede usar al comienzo y al final o intercalarla.

Laudes y Oficio de lectura ofrecen un control explícito para comenzar con el Invitatorio. La integración retira la apertura ordinaria cuando se reconoce antes del himno y conserva los identificadores del resto del oficio. De acuerdo con OGLH 34–36, se ofrece en las dos horas que pueden comenzar la jornada. En esta entrega, si el lector identifica que una alternativa ya forma parte de Laudes, la aparta del selector para evitar repetirla. La sustitución del salmo de Laudes por el 94 queda pendiente de la agrupación semántica de salmodia.

## Resultado de validación

Pasaron 57 pruebas Android, incluidas seis del Invitatorio, y los siete validadores del proyecto. Se comprobó también que MinisteriumTeX reproduce exactamente el JSON instalado. Las pruebas usan los recursos locales de Adviento, Navidad, Cuaresma, Pascua y Tiempo Ordinario y variantes fechadas de memoria, fiesta y solemnidad. La guía siguiente cubre la validación en dispositivo físico, que queda pendiente.

La APK firmada usa `com.fabri.ministerium.test`, código 72 y el certificado de la 5.0.21. Se verificaron firmas v1 y v2, alineación e integridad ZIP. Pesa 98.485.945 bytes. Su SHA-256 es `07130ce1d5cdc2764c8c04752089f500e1a036de3a1102a3a388d6d78737bc99`.

## Validación en teléfono y tableta

1. Actualiza encima de Ministerium Test 5.0.21. Activa modo avión y selecciona el 4 de diciembre de 2026 en la biblioteca local. Abre el Invitatorio y comprueba que hay una invocación y una antífona de Adviento. Cambia entre los salmos 94, 99, 66 y 23 y verifica que aparece el salmo elegido.
2. Repite para el 16 y el 17. Comprueba que la antífona cambia de «Al Rey que viene» a «El Señor está cerca». En la fuente fechada, abre varias celebraciones del mismo día para comprobar que su antífona corresponde a la opción seleccionada.
3. En Laudes y Oficio de lectura, activa «Rezar con el Invitatorio como primera hora». Comprueba que la invocación ordinaria no se repite antes del himno. Desactiva el control si ya rezaste la primera hora. Verifica el comportamiento en recitación individual y en las dos modalidades comunitarias.
4. Comprueba tus notas, marcadores y resaltados. Los nuevos salmos del Invitatorio tienen unidades propias. La correspondencia entre anotaciones creadas sobre el formulario concatenado anterior y las nuevas unidades aún requiere revisión.

El cotejo físico de fechas y rangos en todos los tiempos, la sustitución automática en Laudes y las 105 fechas incompletas del corpus fechado siguen pendientes. [Inventario fechado](HOURS_REFERENCE_2026.csv).

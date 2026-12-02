# Ministerium Hybrid 5.0.10 de prueba

## Compilación e instalación

El proyecto Android está en `recovered-v3/`. Requiere JDK 17, Android SDK Platform 35 y Build Tools 35.0.0. La aplicación admite Android 6.0 (API 23) en adelante y usa target SDK 34.

Para reproducir los recursos de Horas de la compilación de prueba, instala Beautiful Soup y pypdf en un entorno de Python y ejecuta estos comandos antes de Gradle.

```sh
python3 -m pip install 'beautifulsoup4>=4.12,<5' 'pypdf>=5,<6'
python3 tools/build_clean_hours_31.py --volume all
python3 tools/build_clean_latin_hours_31.py
python3 tools/build_daily_hours.py
python3 tools/test_daily_hours.py
python3 tools/build_liturgiapapal_rituals.py
python3 tools/build_magisterium_index_40.py
./gradlew clean assembleDebug testDebugUnitTest lintDebug
```

Puedes abrir el APK en Android o instalarlo con ADB desde el directorio del proyecto.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.fabri.ministerium.test/com.fabri.ministerium.MainActivityV5
```

La compilación de prueba usa `com.fabri.ministerium.test`. La aplicación estable usa `com.fabri.ministerium` y mantiene sus datos en su propio espacio. Para actualizar una instalación de prueba previa, usa una compilación firmada con el mismo certificado. Para mover datos entre canales, usa la copia de seguridad y la importación de la app.

## Contenidos locales e híbridos

En **Aplicación → Disponibilidad offline**, pulsa **Preparar ahora**. El horizonte predeterminado es de 30 días. Las opciones son 2, 7, 30 y 365 días. El proceso descarga los años de calendario necesarios y los días del leccionario que publica la fuente actual. La pantalla informa por fecha la cobertura de los oficios diarios, del leccionario y del calendario. Los recursos que ya están empaquetados o guardados se consultan sin cuenta. El inventario muestra la cantidad de favoritos guardados, el plan activo y los títulos de formación empaquetados si se seleccionan esas categorías. La preparación todavía no amplía sus bibliotecas ni importa nuevos corpus de Horas.

En **Automático**, el leccionario abre la copia local cuando existe y permite obtener el día si la fuente lo publica. En **En línea**, intenta actualizar primero los días publicados y usa la copia previa si falla. En **Sin conexión**, el leccionario, el calendario, los paquetes latinos, los propios de Misa, la consulta RAE y las descargas de módulos bloquean sus peticiones de contenido.

Para Ecuador 2027, navega hasta 2027 en el calendario y toca la fila de descarga, o prepara un período que incluya ese año. La importación verifica la cobertura de todos los días, limita el tamaño y sustituye la copia anterior de forma atómica. La lista conserva los rangos del proveedor y distingue memorias libres de conmemoraciones facultativas. Una conmemoración no se ofrece como oficio propio completo. El leccionario conserva las fiestas que el calendario ya asigna a un domingo. La fuente nacional se almacena después de la primera descarga. [GCatholic, Ecuador 2027](https://gcatholic.org/calendar/2027/EC-es)

El propio de Guayaquil requiere un ordo o calendario aprobado que documente fechas, rangos y traslados. Las páginas públicas consultadas identifican la jurisdicción, pero no proporcionan un calendario propio 2027 completo. [Arquidiócesis de Guayaquil](https://arquidiocesisdeguayaquil.org.ec/) · [Conferencia Episcopal Ecuatoriana](https://www.conferenciaepiscopal.ec/arquidiocesis-de-guayaquil.html) · [Normativa sobre propios diocesanos](https://press.vatican.va/content/salastampa/es/bollettino/pubblico/2021/10/22/decre.pdf#page=8)

El leccionario usa el proveedor existente de Guadalajara y obtiene únicamente lo que publica para el mes en curso. La cobertura local de 2027 del calendario es independiente de los textos del leccionario y de las Horas. El repositorio contiene condiciones de distribución privada para activos de terceros. [Revisión de derechos](CONTENT-RIGHTS.md) · [Origen de los oficios diarios](HOURS_DAILY_V5.md)

## Catálogo y firma de módulos

La compilación puede incorporar dos propiedades Gradle, `ministeriumCatalogUrl` y `ministeriumCatalogPublicKey`. La primera es una URL HTTPS sin consulta ni fragmento. La segunda es una clave **pública** RSA X.509 (SPKI), codificada en Base64. El servidor sirve el catálogo JSON de esquema 1, la firma binaria separada en la misma URL con sufijo `.sig`, y cada ZIP en `archives/<id>/<version>.zip` relativo al catálogo. Un descriptor declara `id`, `version`, `sha256`, `bytes`, `language`, `jurisdiction` y `license`. La publicación firma los bytes exactos del JSON con SHA256withRSA. La clave de firma se mantiene en el entorno de publicación.

La app verifica la firma antes de interpretar el JSON, rechaza redirecciones del catálogo y los ZIP y valida tamaño y SHA-256 antes de registrar el fichero. Una descarga incompleta queda privada con extensión `.part` y se reintenta por rango si el servidor admite HTTP 206. Un HTTP 200 inicia la transferencia de nuevo. Se registra el módulo en Room después de publicar el archivo verificado. Las versiones anteriores quedan en disco. La APK de esta entrega usa la biblioteca local; el botón para consultar el catálogo se habilita en compilaciones con el servidor y la clave pública configurados. Los paquetes registrados permiten leer documentos UTF-8 de hasta 512 KiB situados en `documents/` y con extensión `.txt`. El lector vuelve a verificar el archivo y abre el texto dentro del ZIP. Los módulos mensuales de Liturgia de las Horas se integran con el lector habitual.

Room migra el catálogo `module_catalog.db` de v1 a v2 dentro de una transacción y copia todos los campos. Las bases personales, las preferencias y los ficheros de anotaciones conservan sus rutas y formatos. El esquema exportado está en `app/schemas/`.

## Anotaciones PDF

Desde **Anotar**, se puede crear o editar una nota de página, dibujar un subrayado con el dedo y consultar o eliminar las anotaciones de esa página. Los subrayados guardan coordenadas relativas a la página y siguen su escala al hacer zoom. Las anotaciones se guardan en el almacén de estudio del dispositivo. El PDF conserva su archivo original.

## Lectura en paralelo

En la **Mesa de estudio**, busca un tema y mantén pulsado un resultado para fijar el primer texto. Mantén pulsado un segundo resultado para abrir la comparación. Cada panel se desplaza de forma independiente y su título abre el lector original. En tablet los paneles se muestran lado a lado y en pantallas estrechas se apilan. Puedes introducir una cita bíblica, un canon o un numeral del Catecismo para abrir su ubicación exacta mediante la búsqueda de referencias.

### Referencias desde el lector

Selecciona una cita o un título y abre **Más → Buscar referencia**. Puedes corregir o completar el texto. **Buscar** abre las citas bíblicas, los numerales del Catecismo y los cánones que reconoce el buscador. **Magisterio** consulta el índice de documentos locales. La función usa las ediciones incluidas en el dispositivo.

### Módulos mensuales de Liturgia de las Horas

Usa un corpus revisado y autorizado para Ecuador. El módulo de catálogo debe indicar el ID `hours-daily-AAAA-MM`, jurisdicción `EC`, idioma `es` o una variante `es-*`, licencia, tamaño y SHA-256. El ZIP contiene `hours-daily/manifest.json` con esquema 1 y un objeto `days`. Cada día declara su fecha, sus celebraciones en `options` y las rutas de sus horas en `hours`. Cada oficio incluye su fecha y los párrafos en `paragraphs`.

El empaquetador usa el corpus existente y devuelve el tamaño y SHA-256 para incorporarlos al catálogo firmado.

```sh
python3 tools/package_daily_hours_module.py directorio-del-corpus AAAA-MM modulo.zip
```

Los oficios incluidos en la APK conservan prioridad. Las fechas adicionales aparecen en el lector y en la cobertura offline tras registrar el módulo. El lector evita usar rutas de otras fechas y vuelve a comprobar el ZIP antes de abrir el oficio. Cuando la app se compila con un catálogo remoto configurado, **Preparar ahora** busca el paquete mensual de los días sin oficio local si se seleccionó Liturgia de las Horas.

### Navegación de Liturgia de las Horas

**Hoy** vuelve a la fecha del dispositivo. En un oficio fechado, **Cambiar hora** muestra las horas disponibles para la misma celebración. La navegación local conserva la fecha, la celebración y la fuente. La biblioteca general sigue disponible para las fechas sin un oficio publicado.

El almacenamiento elimina parciales de otros paquetes de más de 30 días cuando comienza una transferencia. Una actualización de un módulo puede eliminar versiones antiguas del mismo ID de más de 30 días después de verificar y registrar el nuevo paquete. Se conservan la versión instalada y su predecesora inmediata.

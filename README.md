# Ministerium Hybrid

Ministerium es una aplicación católica gratuita y sin fin comercial para seminaristas, estudiantes de teología, sacerdotes y agentes pastorales. Reúne oración, liturgia, formación, estudio y servicio pastoral con fidelidad bíblica, litúrgica y doctrinal. Prioriza la consulta offline, la privacidad de los escritos, la facilidad de uso y el rendimiento en dispositivos modestos. Conserva los datos y funciones de las versiones anteriores y se mantiene libre de publicidad y suscripciones comerciales.

`main` es la base acumulativa. Consulta el [estado del proyecto](PROJECT_STATUS.md) y los [principios de desarrollo](AGENTS.md).

Aplicación Android para la oración, la liturgia y el estudio personal. La candidata de prueba actual es **5.0.30**, código de versión 81, con Navarra incluida en la compilación privada y pendiente de validación física. [Instalación sin importación manual](recovered-v3/docs/BIBLE_NAVARRA_BUNDLED.md). El proyecto Android está en [recovered-v3](recovered-v3/) La corrección LIT-011 se prepara en `fix/lit-011` antes de integrar en `main`.

- [Estado actual y pendientes](PROJECT_STATUS.md)
- [Reproducir la compilación](recovered-v3/README.md)
- [Changelog](recovered-v3/CHANGELOG.md)

Ministerium permite consultar sin cuenta el contenido ya instalado. Los módulos descargables usan catálogo firmado y comprobación SHA-256. Las notas y otros datos personales se guardan en el dispositivo. La APK de prueba se instala como **Ministerium Test**, con un paquete Android separado de la versión estable.

La distribución de la APK y de determinados recursos requiere autorización. Consulta la [revisión de derechos](recovered-v3/docs/CONTENT-RIGHTS.md).

[Informe y validación de Lectio 5.0.25](recovered-v3/docs/LECTIO_5_0_25_TEST.md).

## Desarrollo integrado

Las ramas de trabajo parten de `main` actualizado. Los cambios vuelven a `main` después de revisar su compatibilidad y ejecutar la suite acumulada. La distribución de pruebas con recursos de terceros se mantiene privada.

[Corrección local del Temporal, fuentes PDF y guía de validación 5.0.29](recovered-v3/docs/HOURS_5_0_29_TEST.md).

[Navarra como edición personal y lector bíblico nativo](recovered-v3/docs/BIBLE_NAVARRA_IMPORT.md).

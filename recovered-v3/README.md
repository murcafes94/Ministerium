# Ministerium Hybrid 5.0.20 de prueba

Compilación Android desde `recovered-v3/`. Requiere JDK 17, Android SDK Platform 35, Build Tools 35.0.0, Python 3.10 o posterior y Node.js para los validadores. El wrapper usa Gradle 8.13, AGP 8.10.1 y Kotlin 2.1.21.

El [procedimiento de compilación](docs/HYBRID.md#compilación-e-instalación) detalla cómo generar los índices, los recursos de Horas y los rituales a partir de las fuentes autorizadas. El [flujo de CI](../.github/workflows/android-debug.yml) contiene los pasos de validación y el orden de preparación. Gradle genera el índice bíblico automáticamente. Para seleccionar otro ejecutable de Python usa `-PministeriumPython=/ruta/al/ejecutable`.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

La APK de prueba usa `com.fabri.ministerium.test` y requiere Android 6.0 o posterior. Gradle usa la firma de depuración local por defecto. Para actualizar una instalación de **Ministerium Test** conservando sus datos, compila con el mismo certificado que la APK instalada. Proporciona el almacén externo mediante `MINISTERIUM_TEST_KEYSTORE`, `MINISTERIUM_TEST_STORE_PASSWORD`, `MINISTERIUM_TEST_KEY_ALIAS` y `MINISTERIUM_TEST_KEY_PASSWORD`. Guarda los valores fuera del repositorio. Conserva la instalación anterior si Android rechaza una actualización por diferencia de firma.

- [Estado del proyecto](../PROJECT_STATUS.md)
- [Cambios por versión](CHANGELOG.md)
- [Arquitectura y distribución de módulos](docs/HYBRID.md)
- [Liturgia de las Horas y segunda etapa](docs/STAGE2.md)
- [Revisión de derechos de contenido](docs/CONTENT-RIGHTS.md)

[Informe técnico y validación manual de la 5.0.20](docs/HYBRID_5_0_20_TEST.md).

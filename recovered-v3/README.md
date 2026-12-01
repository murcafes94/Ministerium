# Ministerium Hybrid

Aplicación Android para oración, liturgia, Biblia, Magisterio y estudio. La rama Hybrid usa Gradle 8.13, AGP 8.10.1, Kotlin 2.1.21, JDK 17 y Android SDK 35. La APK de prueba se instala como **Ministerium Test**.

- [Compilación, instalación y arquitectura Hybrid](docs/HYBRID.md)
- [Auditoría, correcciones y alcance](docs/HYBRID-AUDIT.md)
- [Informe de pruebas](docs/HYBRID-TESTS.md)
- [Cambios por versión](CHANGELOG.md)

## Novedades 4.0

- Leccionario guiado por la Ordenación de las Lecturas de la Misa: ciclos A/B/C,
  ferial I/II por año civil y reglas diferenciadas para domingos, solemnidades,
  fiestas, memorias y ferias.
- Centro diario enlazado: Liturgia de las Horas y lecturas de la Misa conservan
  la misma fecha seleccionada.
- Magisterio jerárquico y búsqueda local dentro del texto completo, con apertura
  directa del fragmento encontrado.
- Oraciones personales con modo de oración independiente del editor.
- Intenciones privadas integradas en Laudes/Vísperas y en una sesión propia.
- Datos espirituales excluidos de las copias automáticas de Android; respaldo
  únicamente por acción expresa del usuario.
- Lectores con cabecera autoocultable estable, gestos, TTS español y columna
  editorial adaptable a teléfono y tablet.

## Contenido y fuentes

Ministerium no inventa perícopas ni rúbricas. La OLM orienta la selección y
validación, mientras las lecturas en español proceden del paquete sincronizado.
Los documentos del Magisterio incluidos se consultan sin conexión. Los PDF
normativos visibles en la biblioteca requieren Internet.

## Validación

La compilación local ejecuta:

```text
node tools/validate_stabilization_31.mjs
node tools/validate_calendar_31.mjs
node tools/validate_lectionary_40.mjs
node tools/validate_magisterium_40.mjs
node tools/validate_prayer_experience_40.mjs
node tools/validate_release_40.mjs
```

## Distribución responsable

No publiques material protegido sin comprobar permisos. El APK no debe contener
tokens, credenciales de escritura ni una clave privada de producción. La firma
de prueba incluida es pública y solo sirve para actualizar instalaciones de
Ministerium Test.

# Unificación de Ministerium 5.0.26 Test

## Orígenes y resolución

| Origen | Punta incorporada | Aporte |
| --- | --- | --- |
| main anterior | `d8508ee` | Búsqueda canónica, mejoras de caché y ciclo de vida de lectores |
| Hybrid | `e790f6b` | Horas V5, salmodia e Invitatorio, Biblia, tipografía y funcionamiento offline |
| Lectio | `518fee3` | Diario independiente, relectura, bloqueo, copias cifradas y No molestar |
| Biblia | `3aeb335` | Arquitectura e importador OSIS de revisión |
| Lexicon | `b1e97ff` | Auditoría y propuesta de arquitectura de la rama local |

La rama `backup/main-pre-unificacion-5.0.26` conserva el puntero anterior de main. Las puntas de trabajo originales se conservan y son antecesoras de la integración. El historial de main se integra mediante un merge y su publicación usa avance normal.

Completas conserva el lector nativo, con reenvío desde la entrada antigua. El acceso independiente al latín y los recursos de comparación bilingüe se conservan. El santoral usa el índice de contenido de la edición para cerrar el formulario en el siguiente encabezado de igual nivel o superior. Una referencia sin ancla válida no recupera el formulario de un santo distinto. La búsqueda unificada acepta resultados canónicos como tipo propio y conserva su salto al canon, junto con los resultados bíblicos y temáticos. Se mantiene una caché acotada para la búsqueda inmutable de Magisterio.

El lector histórico del Misal conserva sus reglas y la resolución de fuentes locales. La compilación mantiene la decisión vigente de excluir el Misal completo del paquete de prueba. El Leccionario y los lectores de la Palabra permanecen disponibles con la cobertura local existente. La preparación de lecturas respeta el modo sin conexión. No se incorporan nuevas ediciones bíblicas ni contenidos de Lexicon. La 5.0.26 no se publica como Release pública.

## Compatibilidad y privacidad

El paquete es `com.fabri.ministerium.test`, código 76, Android mínimo 6.0. La base Room de catálogo conserva v2 y su migración v1→v2. Lectio mantiene los IDs y el diario SQLite v1. No hay migración destructiva de anotaciones, favoritos, preferencias ni destacados. Las copias exportadas de Lectio están cifradas. La base activa sigue dentro del almacenamiento privado Android y el cifrado en reposo específico del diario está pendiente.

## Validación automatizada

Pasaron 72 pruebas Android, seis pruebas Python y doce validadores, incluidos los siete contratos habituales. Se reprodujeron los JSON de Invitatorio y Horas de MinisteriumTeX. Las regresiones nuevas cubren apertura de resultado canónico y delimitación de dos celebraciones en un mismo archivo del santoral. El chequeo de la APK verificó el paquete, el código 76, el certificado anterior, la alineación, la integridad ZIP y la presencia de los índices y fuentes de Horas y Biblia. El Misal completo está excluido del paquete.

La APK firmada mide 98.920.818 bytes. SHA-256 `43e330f7ded93acb77995105d600f64dd1a6c85d3af3b06049df2264376e7c73`. La actualización en un dispositivo físico permanece pendiente porque no había un dispositivo Android conectado.

## Guía de validación física

1. Sobre 5.0.24 o 5.0.25 Test, crea un favorito, una nota y un resaltado. Si ya tienes Lectio, crea una entrada y guarda una copia cifrada. Instala 5.0.26 encima y comprueba que el contenido reaparece. La firma y el código fueron comprobados, pero sigue pendiente ensayar esta actualización en un dispositivo físico.
2. En modo avión, verifica el Invitatorio del 4, 16 y 17 de diciembre, Laudes, Vísperas y Completas. Comprueba himnos, salmodia, conclusiones y conservación de la lectura. Revisa una conmemoración del santoral y la ausencia de textos del día vecino.
3. Abre Génesis 2,7, visita sus referencias y vuelve al pasaje. Busca también un canon y una cita del Magisterio. Comprueba los resultados por fuente y el menú de estudio.
4. Abre un registro de Lectio, verifica el bloqueo y restaura una copia cifrada de prueba. Comprueba que se conservan los registros anteriores. Pausa una sesión con No molestar y verifica que vuelve al filtro registrado.
5. Revisa Leccionario, calendario de Ecuador, rituales y accesos del Misal disponibles en la compilación. Las ausencias conocidas de cobertura de 2027 siguen pendientes.

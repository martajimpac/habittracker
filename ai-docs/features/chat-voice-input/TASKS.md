# TASKS: Dictar mensajes por voz en el chat de Bloom

**SPEC:** `SPEC.md` (Aprobada) · **PLAN:** `PLAN.md` (Aprobado) · **Implementación autorizada:** 2026-11-30

| ID | Objetivo | Alcance | Depende de | RF / CA | Validación | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| T-01 | Documentar la entrada por voz | `spec.md` | — | RF-08 / CA-14 | Revisión del diff con la SPEC | Hecha |
| T-02 | Contrato del panel, idioma y unión del texto | `SpeechInput.kt` + `SpeechInputTest` | T-01 | RF-02 a RF-06 / CA-02 a CA-06, CA-08 | `SpeechInputTest`: falla antes y pasa después | Hecha |
| T-03 | Gestión del resultado y textos en inglés y español | `RecommendationViewModel.kt`, `strings.xml` (en y es) + `RecommendationViewModelTest` | T-02 | RF-03, RF-04, RF-06, RF-07 / CA-03, CA-04, CA-06 a CA-09, CA-11, CA-13 | `RecommendationViewModelTest`: falla antes y pasa después | Hecha (ver la nota sobre el test de cancelar) |
| T-04 | Micrófono, apertura del panel, cursor, posición de los avisos y previews | `RecommendationScreen.kt` | T-03 | RF-01 a RF-07 / CA-01, CA-02, CA-07, CA-10 a CA-13 | `assembleDebug`, revisión del código y previews | Hecha (previews compiladas, sin revisar en Android Studio; pantalla revisada en el emulador) |
| T-05 | Comprobaciones automáticas | Todo el cambio | T-01 a T-04 | Regresión; CA-02 (manifest), CA-13 (revisión de logs) | `testDebugUnitTest`, `assembleDebug`, `lintDebug` comparado con el estado previo y manifest combinado | Hecha en una copia limpia. En el proyecto, la compilación está bloqueada por un cambio anterior |
| T-06 | Validación en dispositivo | App de depuración, con panel de voz y sesión | T-05 | CA-01 a CA-04, CA-06 a CA-13 (parte manual) | Pruebas manuales de `PLAN.md`, incluida la regresión | Parcial (emulador; falta lo indicado abajo) |
| T-07 | Valorar si se guarda la decisión en Brain | `.mobiai/brain` | T-05 | — | Búsqueda en Brain | Hecha (decisión guardada) |

## Resultados de validación

Ejecutado el 2026-11-30.

**Dónde se ha probado:** el proyecto no compila por un cambio anterior, ajeno a esta tarea y sin confirmar en Git: `import androidx.activity.compose.andandler` en `DeleteAccountScreen.kt`. No se ha modificado. Las comprobaciones se hicieron en una copia temporal de `ac2221b` con los archivos de esta función, sin `local.properties` ni keystore. Al comparar `app/src` antes de las comprobaciones finales, el único archivo distinto era `DeleteAccountScreen.kt`; el proyecto también tenía dos carpetas sin archivos (`res/backup` y `res/mipmap-anydpi`). Al quitar las actividades de prueba de la copia se borraron por error dos previews de `app/src/debug`. Se recuperaron y se repitió lint; después se borró `app/build` en la copia y se volvieron a ejecutar los tests y la compilación. La tabla siguiente recoge esos resultados.

### Comprobaciones automáticas (código final)

| Comprobación | Resultado |
| --- | --- |
| `:app:testDebugUnitTest` | Pasa: 430 tests, 0 fallos. Antes había 419; los 11 nuevos son 7 en `SpeechInputTest` y 4 en `RecommendationViewModelTest` |
| `:app:assembleDebug` | Compila |
| `:app:lintDebug` | Falla igual que antes: 14 errores y 82 advertencias. Los 26 grupos por gravedad, regla y archivo tienen los mismos recuentos |
| Manifest combinado | Sin `RECORD_AUDIO` ni `<queries>` |
| Revisión de `Log.*` en el paquete del chat | Los logs nuevos solo incluyen el tipo de fallo, el código o la excepción al abrir el panel |

**TDD:** 10 de los 11 tests nuevos fallaron antes de la implementación. El de cancelar ya pasaba con la versión mínima, porque comprueba que no ocurra nada; se mantiene para detectar regresiones.

### Emulador

Se usó `Small_Phone` (Android 37, 360 dp de ancho), en modo de solo lectura. Una actividad temporal mostraba `RecommendationScreen` con su ViewModel y datos falsos, sin sesión ni `bloom-api`. Según la prueba, se usó el panel real de Google, uno simulado que devolvía resultados por el mecanismo real de Android, o ninguno. Estas actividades solo existieron en la copia temporal.

| Criterio | Resultado |
| --- | --- |
| CA-01 | Parcial: sin hábitos, se ven el micrófono y el botón de enviar, y los dos tienen etiqueta. Faltan TalkBack y la prueba con hábitos |
| CA-02 | Pasa en el emulador: se abre el panel de Google y la app no declara permiso de micrófono |
| CA-03 | Parcial: con un panel simulado, el texto aparece, se puede seguir escribiendo y solo se envía al pulsar enviar. Falta dictar con voz real, empezando con el campo vacío, y corregir una palabra |
| CA-04 | Pasa con el panel simulado y los tests: «Hola Bloom,» pasa a «Hola Bloom, zanahoria», y lo siguiente queda al final. Falta probarlo con voz real |
| CA-05 | Pasa en los tests de idioma y del `Intent` |
| CA-06 | Pasa con el panel de Google: al volver atrás, se conserva el borrador, no hay aviso y se vuelve al chat |
| CA-07 | Pasa sin panel: aparece el aviso, la app sigue abierta y se puede escribir |
| CA-08 | Pasa en los tests con los códigos 1 a 5, uno desconocido y respuestas vacías. Con el panel simulado se probaron el código 4 y una respuesta vacía: aparece el aviso, se conserva el borrador y se puede volver a abrir el panel. Falta provocar un error en un panel real |
| CA-09 | Pasa en el test. Falta la comprobación manual |
| CA-10 | Pasa: al girar con el panel simulado abierto, el borrador se conserva y el texto se añade una vez. Con el panel de Google, girar y volver atrás también conserva el borrador |
| CA-11 | Pasa: dos toques casi simultáneos abrieron una sola vez el panel de Google; el test comprueba que cada resultado se añade una vez |
| CA-12 | Pasa con 360 dp, texto al 200 % y teclado: todo se ve y el micrófono mide 96 × 96 px a 320 dpi (48 × 48 dp). **Corregido durante las pruebas:** antes, el botón de enviar reducía su ancho táctil a 44 dp |
| CA-13 | Pasa en los casos probados: ninguno de los textos de prueba aparece en los logs de la app tras dictar con el panel simulado (208 líneas, con errores y envío) ni sin panel (161 líneas) |
| CA-14 | Pasa: `spec.md` revisado con la SPEC |

Algunos intentos se descartaron porque el script leía una captura anterior o porque el chat no estaba abierto. La tabla solo incluye las pruebas válidas.

### Pendiente

1. **Compilar el proyecto:** corregir o quitar el import de `DeleteAccountScreen.kt`.
2. **En un móvil, con sesión y `bloom-api`:** dictar con voz real, empezando con el campo vacío; corregir el texto y enviarlo; y dictar mientras Bloom responde (CA-03, CA-04 y CA-09).
3. **TalkBack y prueba con hábitos** (CA-01).
4. **Error en un panel real**, si se puede provocar, para comprobar si devuelve `RESULT_CANCELED` (CA-08).
5. **Regresión manual:** escritura rápida con autocorrección, edición en mitad del texto, envío con el teclado, reintento y avisos de error de las tarjetas.

### Cambios respecto al plan

- **Último texto comunicado:** `Composer` guarda `lastText` para no perder cambios rápidos antes de que se actualice la pantalla. Se detectó al revisar el código. El texto mostrado sigue saliendo de `draft`.
- **Separación de 4 dp** entre el micrófono y el botón de enviar, necesaria para cumplir CA-12.
- **Pruebas en una copia limpia** y con una actividad temporal, por el error de compilación y para no usar claves ni una sesión.

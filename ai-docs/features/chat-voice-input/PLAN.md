# PLAN: Dictar mensajes por voz en el chat de Bloom

**SPEC de referencia:** `ai-docs/features/chat-voice-input/SPEC.md`
**Versión de la spec revisada:** aprobada el 2026-11-30 (sobre el commit `ac2221b`)
**Estado:** Aprobado <!-- Borrador | En revisión | Aprobado -->

<!-- PARA LA PERSONA
Copia esta plantilla como PLAN.md junto a la SPEC.md aprobada.
Este documento define la solución técnica. Una vez revisado, el agente puede
derivar TASKS.md con tareas, dependencias y comprobaciones.
-->

<!-- PARA EL AGENTE
- Lee la SPEC.md aprobada, las instrucciones del proyecto y MOBILE_GUIDELINES.md.
  Si falta un documento necesario o la spec no está aprobada, indícalo antes de avanzar.
- Inspecciona el repositorio. Referencia rutas verificadas y distingue las nuevas propuestas.
- Propón una solución proporcional al alcance y coherente con el proyecto.
  Reutiliza lo existente y justifica nuevas dependencias o cambios de arquitectura.
- Distingue hechos, decisiones confirmadas y propuestas. Consulta las decisiones
  no resueltas; haz pocas preguntas por vez y actualiza el plan con las respuestas.
- Referencia los requisitos y criterios por su ID, sin copiar toda la spec.
- Si una decisión cambia el comportamiento o alcance, vuelve a la spec y solicita
  confirmación. No resuelvas una duda de producto mediante una suposición técnica.
- Conserva estos comentarios. No implementes durante la planificación.
- Solicita aprobación antes de marcar el plan como Aprobado. La autorización
  para implementar debe ser explícita; no se deduce del estado de los documentos.
-->

## Contexto técnico verificado

<!-- Qué existe hoy y cómo participa en la funcionalidad. -->

Las rutas de código parten de `app/src/main/java/com/marta/habittracker/`, salvo que se indique otra.

| Componente o archivo existente | Ruta verificada | Responsabilidad y uso previsto |
| --- | --- | --- |
| Pantalla del chat | `presentation/screens/recommendations/RecommendationScreen.kt` | `RecommendationScreen` conecta el ViewModel y `RecommendationContent` contiene la UI. `Composer` tiene un `TextField` con `String` y el botón de enviar. El `SnackbarHost` está en el `Scaffold`, que no usa `bottomBar`. |
| ViewModel del chat | `presentation/screens/recommendations/RecommendationViewModel.kt` | Guarda el borrador en `ChatUiState.draft`. `send()` solo envía en la fase `Ready`. Los errores one-shot salen por `ChatEvent.ShowError`. |
| Idioma del chat | `appChatLanguage()` en el mismo archivo | Devuelve `es` o `en`. Se reutiliza para RF-05. |
| Panel del sistema (precedente) | `presentation/screens/preferences/PreferencesScreen.kt` | Abre el selector de fotos desde `*Screen` con `rememberLauncherForActivityResult`. |
| Evento de UI aparte (precedente) | `presentation/screens/add_content/AddContentViewModel.kt` y `AddContentScreen.kt` | `focusField` tiene su propio `Channel` y llega a `*Content` como `Flow`. Se sigue el mismo patrón para el cursor. |
| Eventos one-shot | `presentation/utils/ObserveAsEvents.kt` | Se reutiliza sin cambios. |
| Tests del chat | `app/src/test/java/com/marta/habittracker/presentation/screens/recommendations/RecommendationViewModelTest.kt` | Se amplían. |
| Tests con Robolectric (precedente) | `app/src/test/java/com/marta/habittracker/presentation/widgets/WidgetLaunchExtrasTest.kt` | Usa SDK 26 y `Application`. Sirve de modelo para probar el `Intent`. |
| Manifest | `app/src/main/AndroidManifest.xml` | No declara `RECORD_AUDIO`. `MainActivity` usa `singleTop` y `adjustResize`. No cambia. |

**Convenciones y patrón de referencia:** Screen/Content separados, `StateFlow` para el estado, y `Channel(BUFFERED)` + `receiveAsFlow()` + `ObserveAsEvents` para los eventos. Los textos van en `values` y `values-es`. Brain no tiene decisiones sobre voz; se mantienen las del chat.

**API comprobada:**

- `javap` sobre el `android.jar` del SDK 37 confirma que existen las constantes de `RecognizerIntent` que se usan, incluidos `RESULT_NO_MATCH` (1), `RESULT_CLIENT_ERROR` (2), `RESULT_SERVER_ERROR` (3), `RESULT_NETWORK_ERROR` (4) y `RESULT_AUDIO_ERROR` (5).
- La referencia oficial dice que `EXTRA_LANGUAGE` es una etiqueta BCP 47 opcional y que `EXTRA_RESULTS` es una lista de textos. Solo se pudo consultar una parte literal; según el resumen del resto, `EXTRA_LANGUAGE_MODEL` es obligatorio y hay que capturar `ActivityNotFoundException`. No se confirmó en la referencia si la app que abre el panel necesita `RECORD_AUDIO`, así que se comprueba en un dispositivo (CA-02).
- El código de `androidx.activity` 1.13.0 vuelve a lanzar las excepciones de `launch()` y entrega el resultado pendiente cuando el launcher se registra de nuevo.

## Solución propuesta

<!-- Explica el enfoque y sus motivos. Describe las responsabilidades y el
recorrido de datos y eventos hasta la interfaz. Usa un diagrama si aporta claridad. -->

Un `ActivityResultContract` propio abre el panel y convierte su respuesta en un resultado sencillo. La pantalla lo abre y el ViewModel decide qué hacer con el resultado. El panel es una interacción de UI, igual que el selector de fotos, y no un origen de datos. Por eso no hacen falta cambios en `domain`, `data` ni `di`.

```
Micrófono ─▶ RecommendationScreen ─▶ SpeechInputContract ─▶ panel del sistema
                                                               │
RecommendationViewModel.onSpeechResult(resultado) ◀────────────┘
   ├─ Text        ─▶ draft actualizado + evento para llevar el cursor al final
   ├─ Cancelled   ─▶ nada
   └─ NoMatch / Failed / Unavailable ─▶ log sin contenido + ChatEvent.ShowError ─▶ snackbar
```

1. **Petición (RF-02, RF-05).** El contrato recibe la etiqueta de idioma y el texto de la indicación. Crea `ACTION_RECOGNIZE_SPEECH` con `LANGUAGE_MODEL_FREE_FORM`, `EXTRA_LANGUAGE` y `EXTRA_PROMPT`. `*Screen` obtiene la indicación con `stringResource`.
2. **Idioma (RF-05).** `speechLanguageTag(locale)` parte de `appChatLanguage()`. Conserva la región si el idioma del móvil es español o inglés (`es-MX`, `en-GB`). Si no hay región o el idioma es otro, usa `es-ES` o `en-US`, según corresponda. Solo usa idioma y región; no usa `toLanguageTag()` directamente porque podría incluir preferencias regionales (`-u-…`).
3. **Respuesta (RF-03, RF-06).** El contrato devuelve un `SpeechInputResult`:

   | Respuesta del panel | Resultado |
   | --- | --- |
   | `RESULT_OK` con texto | `Text`, con la primera opción no vacía y sin espacios al principio ni al final |
   | `RESULT_OK` sin texto o `RESULT_NO_MATCH` | `NoMatch` |
   | `RESULT_CANCELED` | `Cancelled` |
   | Otro código | `Failed(resultCode)` |

   Si al abrirlo se produce `ActivityNotFoundException` o `SecurityException` (por ejemplo, si un fabricante o una política lo bloquea), `*Screen` la registra con `Log.e(TAG, mensaje, excepción)` y envía `Unavailable`. No se consulta antes si hay panel, así que no hace falta `<queries>`.
4. **Borrador (RF-03, RF-04, RF-07).** `onSpeechResult` añade el texto con `_uiState.update`, en cualquier fase y sin llamar a `send()`. Una función pura añade un espacio solo si el borrador no está vacío y no termina ya en un espacio o un salto de línea. `send()` no cambia.
5. **Cursor (RF-03, RF-04).** Al cambiar el texto desde fuera, un `TextField` con `String` puede dejar el cursor donde estaba. Lo siguiente que se escriba podría quedar antes o en medio de lo dictado. Para evitarlo:
   - `Composer` pasa a usar `TextFieldValue`. Guarda localmente la selección y la composición, pero el texto siempre sale de `draft`, sin una segunda copia ni un efecto que pueda borrar letras al escribir rápido.
   - Tras dictar, el ViewModel emite el borrador resultante por un `Channel<String>` aparte. `Composer` lo recibe con `ObserveAsEvents`, lleva el cursor al final y borra la composición anterior del teclado. El evento incluye el texto porque puede llegar antes de que `draft` se actualice en pantalla.
   - Es un canal aparte porque dos lectores de un mismo `receiveAsFlow()` se repartirían los eventos.
6. **Doble toque (CA-11).** `*Screen` guarda con `remember` si ya está abriendo el panel y, mientras tanto, ignora otros toques. Lo reinicia con `LifecycleResumeEffect` al volver al chat y también si no se puede abrir el panel. No se guarda en el ViewModel ni con `rememberSaveable`, para que el micrófono no quede bloqueado si se pierde el resultado.
7. **Avisos (RF-06).** Como el `Scaffold` no tiene `bottomBar`, el snackbar puede tapar el campo y el micrófono. El `SnackbarHost` pasa a la parte inferior del área de mensajes, encima del campo y de la barra de reintento. **También cambia la posición de los demás errores del chat que usan snackbar**, pero no su texto ni cuándo aparecen.

**Alternativas descartadas:** `SpeechRecognizer` y la transcripción en el servidor, por D1; crear una interfaz y un módulo de Hilt, porque no hay ningún origen de datos que aislar; y desactivar el micrófono según `resolveActivity`, porque obligaría a declarar `<queries>` y aun así habría que capturar el error al abrir el panel.

## Módulos y componentes afectados

<!-- Si el proyecto está modularizado, identifica los módulos afectados, sus
responsabilidades y la dirección de sus dependencias. Respeta los límites
existentes y justifica cualquier módulo o dependencia nueva. Si no está
modularizado, describe las carpetas o componentes afectados sin introducir
modularización fuera del alcance; marca la tabla de módulos como No aplica. -->

Tabla de módulos: **No aplica**. Solo se modifica `:app`, sobre todo la capa `presentation`, y no cambian las dependencias entre capas.

<!-- Distingue lo que se reutiliza, modifica o crea. Las rutas nuevas son propuestas.
Señala impacto sobre modelos, contratos o componentes compartidos. -->

| Componente o ruta | Acción | Cambio y responsabilidad | Requisito relacionado |
| --- | --- | --- | --- |
| `spec.md` | Modificar (primero) | Añadir la entrada por voz a las secciones del chat. | RF-08 |
| `presentation/screens/recommendations/SpeechInput.kt` | Crear | `SpeechInputRequest`, `SpeechInputResult`, `SpeechInputContract`, `speechLanguageTag()` y `appendDictation()`. | RF-02 a RF-06 |
| `presentation/screens/recommendations/RecommendationViewModel.kt` | Modificar | `onSpeechResult()`, avisos y canal del cursor. No cambia el constructor. | RF-03, RF-04, RF-06, RF-07 |
| `presentation/screens/recommendations/RecommendationScreen.kt` | Modificar | Launcher, control del doble toque, micrófono, cursor, posición del snackbar y previews. | RF-01 a RF-07 |
| `app/src/main/res/values/strings.xml`, `values-es/strings.xml` | Modificar | Etiqueta, indicación y avisos en inglés y español. | RF-01, RF-02, RF-06 |
| `app/src/test/java/com/marta/habittracker/presentation/screens/recommendations/SpeechInputTest.kt` | Crear | Tests del contrato (Robolectric), el idioma y la unión del texto. | RF-02 a RF-06 |
| `app/src/test/java/com/marta/habittracker/presentation/screens/recommendations/RecommendationViewModelTest.kt` | Modificar | Tests del borrador, los eventos y el envío. | RF-03, RF-04, RF-06, RF-07 |

**Textos propuestos:**

| Clave | Español | Inglés |
| --- | --- | --- |
| `chat_voice_input` | Dictar mensaje | Dictate message |
| `chat_voice_prompt` | Di tu mensaje para Bloom | Say your message to Bloom |
| `chat_voice_error_unavailable` | No se puede abrir el dictado por voz en este dispositivo. Puedes seguir escribiendo. | Voice input can\'t be opened on this device. You can keep typing. |
| `chat_voice_error_no_match` | No se ha reconocido ningún texto. Inténtalo de nuevo o escribe tu mensaje. | No text was recognized. Try again or type your message. |
| `chat_voice_error_failed` | El dictado ha fallado. Inténtalo de nuevo o escribe tu mensaje. | Voice input failed. Try again or type your message. |

## Datos y contratos

<!-- Completa solo lo aplicable. Si un punto no aplica, indica el motivo. -->

- **Modelos y contratos de entrada y salida:** `SpeechInputRequest(languageTag, prompt)` y la interfaz sellada `SpeechInputResult`, con los casos `Text`, `NoMatch`, `Cancelled`, `Failed(resultCode)` y `Unavailable`. Solo se usan en el paquete del chat. No cambian los modelos de dominio ni el contrato con `bloom-api`.
- **Identificadores, relaciones y restricciones:** no aplica; no se crean entidades.
- **Origen de los datos mostrados y transformaciones:** `EXTRA_RESULTS` → primera opción no vacía, sin espacios en los extremos → se añade a `ChatUiState.draft`. La respuesta viene de otra app y se trata solo como texto: no se leen ni abren otros `Intent` incluidos en ella.
- **Persistencia, consultas y actualizaciones:** no aplica; el borrador sigue solo en el ViewModel.
- **Convivencia entre datos locales y remotos:** no aplica. La transcripción solo llega a la API si la persona envía el mensaje.
- **Compatibilidad y migraciones de datos existentes:** no aplica; no cambian los datos guardados.

## Estado, operaciones y errores

<!-- Cómo se implementan los comportamientos aprobados en la spec.
Referencia RF/CA y aplica las consideraciones relevantes de MOBILE_GUIDELINES.md. -->

- **Gestión del estado de interfaz y navegación:** el borrador sigue en `ChatUiState`. No cambia la navegación del chat. El sistema gestiona el panel y su botón de volver (CA-06).
- **Conservación y restauración del estado:** el borrador se mantiene en el ViewModel al girar el móvil. El launcher está en `*Screen`, fuera de las fases de carga, y se vuelve a registrar para recibir el resultado pendiente (CA-10). Al recrear la pantalla, el cursor empieza al final del borrador. Si termina el proceso, se pierden la conversación y el borrador; si el sistema entrega después un resultado pendiente, aparece en el nuevo borrador sin enviarse.
- **Ejecución, concurrencia y cancelación de operaciones:** no hay trabajo en segundo plano. `_uiState.update` evita perder cambios si la respuesta de Bloom llega a la vez que el dictado (CA-09).
- **Errores, reintentos y prevención de duplicados:** las reglas están en los puntos 3 y 6 de la solución. Cada resultado se procesa en una sola llamada y se puede tocar el micrófono otra vez para reintentar (CA-07, CA-08, CA-11).
- **Otras consideraciones mobile aplicables y su solución:**
  - **Accesibilidad y tamaño (CA-01, CA-12):** `IconButton` de 48 × 48 dp con `Icons.Rounded.Mic` y una etiqueta. El micrófono se alinea con el botón de enviar y el campo usa el ancho restante. Habrá previews normales y de 360 dp con texto al 200 %.
  - **Edge-to-edge y teclado (CA-12):** se mantienen `safeDrawing`, `consumeWindowInsets` y `adjustResize`, que ya incluyen el teclado. No se añade `imePadding()` para no duplicar el margen.
  - **Privacidad (CA-13):** los fallos de apertura se registran con su excepción, los códigos de error con `Log.e` y `NoMatch` con `Log.w`. Nunca se registran el resultado completo, el `Intent`, sus extras, el borrador ni el evento del cursor.

## Dependencias y configuración

<!-- Librerías, servicios, permisos o configuración afectados. Verifica compatibilidad
con el proyecto y justifica las incorporaciones. No agregues dependencias por defecto. -->

- **Dependencias nuevas:** ninguna. Ya están Activity Compose 1.13.0, Lifecycle Compose 2.11.0, Material Icons Extended y Robolectric 4.16.1.
- **Manifest:** sin cambios; no se añade `RECORD_AUDIO` ni `<queries>`. El servicio de voz usa sus propios permisos.
- **Otros:** no cambian Gradle, Hilt, Supabase ni `bloom-api`, y no hay que desplegar nada en el servidor.
- **Subagentes:** no se usarán para implementar, porque el cambio es pequeño. Para este plan solo se usó `web-fetch` para consultar la documentación oficial.

## Estrategia de validación

<!-- Una fila por criterio de la spec. Selecciona el método capaz de demostrarlo:
test unitario, integración, UI o prueba manual. No todos requieren todos los métodos.
Identifica tests existentes y separa los nuevos propuestos. Incluye regresiones relevantes.
Una captura aislada no demuestra persistencia ni ausencia de peticiones de red. -->

Todos los tests de la tabla son nuevos. «VM» significa `RecommendationViewModelTest` y «Voz», `SpeechInputTest`.

| Criterio | Método y test existente o propuesto | Entorno y datos necesarios | Evidencia prevista |
| --- | --- | --- | --- |
| CA-01 | Manual con TalkBack; previews | Dispositivo; cuentas con y sin hábitos | Capturas y notas de TalkBack |
| CA-02 | Voz: acción y extras del `Intent`. Manual: permisos. Revisión del manifest combinado | JVM; dispositivo con panel y la app recién instalada | Test, captura y manifest sin `RECORD_AUDIO` |
| CA-03 | Voz: primera opción no vacía. VM: cambia el borrador sin enviar. Manual: dictar, escribir al final, corregir y enviar | JVM con API simulada; dispositivo con sesión y API | Tests y grabación |
| CA-04 | Voz: borrador vacío, con texto, con espacio y con salto de línea. VM: borrador final y evento del cursor. Manual: cursor al final | JVM; dispositivo con panel | Tests y grabación |
| CA-05 | Voz: `es-ES`, `es-MX`, `en-GB`, idiomas sin región, francés y preferencias regionales; extra `EXTRA_LANGUAGE` | JVM con Robolectric | Tests |
| CA-06 | Voz: `RESULT_CANCELED`. VM: sin cambios ni eventos. Manual: volver atrás | JVM; dispositivo con panel | Tests y grabación |
| CA-07 | VM: `Unavailable` mantiene el borrador y emite el aviso. Manual: tocar el micrófono sin panel | JVM; emulador sin panel o con la app que lo ofrece desactivada | Test, grabación y log |
| CA-08 | Voz: sin datos, opciones vacías, códigos 1 a 5 y código desconocido. VM: avisos y borrador sin cambios. Manual: provocar un fallo y reintentar | JVM; dispositivo, si el panel permite provocar el fallo | Tests y grabación, o limitación anotada |
| CA-09 | VM: dictar durante `Sending`, comprobar que no se envía y enviar después | JVM con respuesta pausada; comprobación manual | Test y grabación |
| CA-10 | Manual: abrir el panel con un borrador, girar el móvil y terminar | Dispositivo con giro y panel | Grabación |
| CA-11 | VM: cada resultado se añade una vez. Manual: doble toque rápido | JVM; dispositivo con panel | Test y grabación |
| CA-12 | Previews. Manual: teclado, texto al 200 % y 360 dp; medir el área táctil | `Small_Phone` ajustado a 360 dp; Layout Inspector | Capturas y medida |
| CA-13 | Revisión de todos los `Log.*` afectados. Manual: buscar la frase dictada y el borrador en los logs del proceso | Dispositivo con Logcat; una frase de prueba y un fallo | Resultado de la búsqueda, sin datos personales |
| CA-14 | Revisión de `spec.md` | Repositorio | Diff |

**Comprobaciones de regresión:** pasar todos los tests unitarios; revisar a mano el envío con el botón y el teclado, la escritura rápida con autocorrección, la edición en mitad del texto, la limpieza del campo al enviar, el reintento y la posición de los avisos de las tarjetas.

**Comandos previstos para compilar y ejecutar tests:** no se han ejecutado durante la planificación. En `chat-challenges` consta que las tres tareas se ejecutaron el 2026-11-16; entonces lint dio 13 errores previos, así que se comparará el resultado para detectar errores nuevos.

- `./gradlew :app:testDebugUnitTest`
- `./gradlew :app:assembleDebug`
- `./gradlew :app:lintDebug`

**Pruebas en dispositivo, emulador o simulador:** están configurados los emuladores `Medium_Phone` y `Small_Phone`, pero `adb` no detecta ningún dispositivo conectado. Antes de las pruebas se comprobará si tienen panel de voz y entrada de micrófono. Dictar con voz real (CA-03 y CA-04) se comprobará preferiblemente en un móvil físico.

**Limitaciones del entorno:**

- El panel cambia según el móvil y quizá no permita provocar todos los errores. Los tests cubren todos los códigos, pero no demuestran cómo responde un panel real.
- Los criterios manuales necesitan un dispositivo con panel; el envío también necesita sesión y acceso a la API. Los que no se puedan comprobar quedarán pendientes en `TASKS.md`.
- No hay tests de UI del chat y no se añade una infraestructura nueva para este cambio. Por eso el doble toque, el giro y el cursor se comprueban a mano.

<!-- Esta sección planifica la validación. Durante la implementación, registra
en TASKS.md o en el informe de validación acordado los resultados y evidencias
reales. Distingue pruebas ejecutadas, fallidas, no ejecutadas y bloqueadas.
Compilar o tener tests en verde no sustituye revisar los criterios de la spec. -->

## Orden de implementación

<!-- Etapas y dependencias principales. El desglose ejecutable se escribe en TASKS.md.
Incluye puntos de comprobación para avanzar con cambios pequeños. -->

1. **`spec.md`:** documentar el comportamiento aprobado y comprobarlo con la SPEC (CA-14).
2. **Contrato y funciones:** crear los tests y `SpeechInput.kt`; pasar `SpeechInputTest`.
3. **ViewModel y textos** (depende de 2): añadir los textos, los tests y la gestión del resultado; pasar `RecommendationViewModelTest`.
4. **Pantalla** (depende de 3): conectar el panel, el micrófono, el cursor y los avisos; compilar y revisar las previews.
5. **Validación** (depende de 1 a 4): seguir `mobiai-mobile-verification`, ejecutar los tres comandos y las pruebas manuales disponibles, y anotar los resultados en `TASKS.md`. Valorar si conviene guardar la decisión en Brain.

## Riesgos y decisiones pendientes

<!-- Riesgos concretos de esta solución y cómo se resolverán, sin listas genéricas.
Escribe Ninguna en las decisiones pendientes cuando estén resueltas. -->

- **Riesgos y medidas acordadas** (las medidas se proponen para su aprobación con este plan):
  - **Algunos paneles pueden devolver `RESULT_CANCELED` tras un error.** Bloom no puede distinguirlo de una cancelación y no mostraría un aviso, aunque el panel puede mostrar el suyo. El borrador no cambia. Si ocurre en las pruebas, se anotará como limitación de CA-08 y se consultará antes de cambiar el comportamiento, porque avisar siempre incumpliría CA-06.
  - **El panel puede no admitir el idioma o la región, o ignorarlos.** Bloom solo puede pedir el idioma (CA-05), no garantizar que se use.
  - **Usar `TextFieldValue` puede afectar a la escritura o al autocorrector.** El texto sigue saliendo solo de `draft` y las pruebas de regresión incluyen ambos casos.
  - **Mover el snackbar afecta a los demás errores del chat que lo usan.** Se comprobará también con un error de una tarjeta.
- **Decisiones pendientes:** ninguna de producto. Al aprobar el plan se aprueban también los textos y la nueva posición de los avisos.

<!-- ANTES DE SOLICITAR APROBACIÓN
Comprueba que el plan cubre los requisitos, respeta las exclusiones, reutiliza
componentes verificados y permite demostrar todos los criterios de aceptación.
Resuelve dudas y marcadores pendientes. Si la spec cambió, revisa su impacto.
Tras aprobar el plan, deriva TASKS.md con IDs, dependencias, referencias a RF/CA
y comprobaciones. No marques una tarea terminada sin realizar su validación;
si está bloqueada, registra el motivo.
-->

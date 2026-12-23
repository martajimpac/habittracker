# SPEC: Dictar mensajes por voz en el chat de Bloom

**Estado:** Aprobada <!-- Borrador | En revisión | Aprobada -->

<!-- PARA LA PERSONA
Copia esta plantilla como SPEC.md en una carpeta de la funcionalidad.
Pide al agente que la complete contigo usando MOBILE_GUIDELINES.md.
SPEC.md define qué debe cumplirse; PLAN.md desarrolla cómo implementarlo;
TASKS.md organiza los pasos de ejecución.
-->

<!-- PARA EL AGENTE
- Lee las instrucciones del proyecto y MOBILE_GUIDELINES.md. Inspecciona el
  repositorio para comprobar el comportamiento actual. Si falta la guía, pide su ubicación.
- Completa esta spec con la persona: investiga lo comprobable y consulta las
  decisiones pendientes. Haz pocas preguntas por vez y actualiza las respuestas.
- No inventes requisitos ni exclusiones. Distingue propuestas de decisiones
  confirmadas y marca como PENDIENTE lo que aún no esté resuelto.
- Aplica las consideraciones mobile relevantes sin ampliar el alcance automáticamente.
- No incluyas diseño de clases, tablas, componentes, archivos o algoritmos:
  esos detalles pertenecen a PLAN.md. Sí registra restricciones explícitas del pedido.
- Mantén el documento breve y proporcional a la funcionalidad. Conserva los comentarios.
- Un documento completo no está aprobado automáticamente. Solicita aprobación
  antes de marcarlo como Aprobada. No implementes durante esta etapa.
-->

## Qué construimos y para quién

<!-- Qué necesidad resolvemos, quién tiene esa necesidad y qué podrá hacer.
Describe el objetivo en lenguaje de producto. -->

Quien usa el chat de Bloom quiere hablar en lugar de escribir. Podrá tocar un icono de micrófono, decir su mensaje y ver la transcripción en el campo de mensaje, donde podrá revisarla antes de enviarla.

## Situación actual

<!-- Comportamiento actual relevante, limitación que queremos resolver y
comportamientos existentes que deben conservarse. No describas la arquitectura. -->

- En el chat solo hay un campo de texto y un botón de enviar (que pasa a ser el de reintentar si hay un error y el campo está vacío). La app no ofrece entrada por voz propia ni pide permiso de micrófono.
- El borrador se puede editar mientras Bloom responde, pero no se puede enviar otro mensaje hasta que termine.
- **Se conserva:** el envío, el reintento, las tarjetas y su confirmación, los datos que se envían a Bloom y las reglas de privacidad del chat. Un mensaje dictado se trata igual que uno escrito.

## Dentro del alcance

<!-- Requisitos concretos, con identificadores estables para vincularlos a
criterios, decisiones del plan y tareas. -->

Confirmado con la persona (RF-05 a RF-08, al aprobar esta spec):

- **RF-01:** El campo de mensaje del chat muestra un icono de micrófono junto al botón de enviar, que sigue disponible como hasta ahora.
- **RF-02:** Al tocar el micrófono se abre el panel de voz del sistema. Bloom no graba audio ni pide permiso de micrófono.
- **RF-03:** Cuando el panel devuelve una transcripción, el texto aparece en el campo de mensaje y se puede editar. No se envía hasta que la persona pulsa enviar.
- **RF-04:** Si ya había texto en el campo, la transcripción se añade al final, separada por un espacio, sin borrar lo escrito.
- **RF-05:** Bloom pide al panel que reconozca el idioma del chat: español si la app está en español e inglés en los demás casos.
- **RF-06:** Si la persona cierra el panel sin dictar, el borrador no cambia y no se muestra ningún error. Si el panel no está disponible, o termina con un error o sin texto, el borrador no cambia y un aviso breve permite entender qué ha pasado y seguir escribiendo.
- **RF-07:** El micrófono se puede usar mientras Bloom responde, igual que se puede escribir. El envío sigue bloqueado hasta que llegue la respuesta.
- **RF-08:** `spec.md` se actualiza con este comportamiento antes de cambiar el código.

## Fuera de alcance

<!-- Exclusiones acordadas, no deducidas por el agente. Si no hay exclusiones
adicionales, indícalo tras revisarlo con la persona. -->

- Descartado con la persona al elegir otra opción:
  - Escuchar y transcribir en directo dentro del chat.
  - Transcribir en el servidor (no hay cambios en `bloom-api`).
  - Enviar automáticamente al terminar de hablar.
- Confirmado al aprobar esta spec:
  - Que Bloom lea sus respuestas en voz alta.
  - Dictar en otras pantallas.

## Flujo de usuario

<!-- Cómo se inicia, qué hace el usuario y qué resultado obtiene.
Incluye pantallas afectadas, navegación y alternativas relevantes. -->

1. La persona abre el chat de Bloom y toca el micrófono.
2. Se abre el panel de voz del sistema. La persona dice «crea un hábito de leer todos los días».
3. El panel se cierra y el texto aparece en el campo de mensaje.
4. La persona lo corrige si hace falta y pulsa enviar. Bloom responde como siempre.

**Alternativas**

- **Completar un mensaje:** con «Hola Bloom,» escrito, al dictar «cómo voy» queda «Hola Bloom, cómo voy».
- **Cancelar:** la persona cierra el panel y vuelve al chat con el borrador igual.
- **Panel no disponible, error o sin texto:** aparece un aviso y se puede seguir escribiendo.

## Datos y reglas de negocio

<!-- Información que necesita el usuario, campos obligatorios, validaciones,
límites y reglas como duplicados u orden de presentación. Describe significado
y comportamiento, sin diseñar tablas, DTO, DAO ni almacenamiento. -->

- Si el panel ofrece varias transcripciones, se usa la primera que no esté vacía, sin espacios al principio ni al final.
- Una transcripción vacía o formada solo por espacios cuenta como «sin texto».
- Si el borrador ya termina en un espacio o un salto de línea, no se añade otro espacio.
- Cada transcripción se añade una sola vez.
- **Privacidad:** Bloom no recibe ni guarda el audio. Lo procesa el servicio de voz del móvil, que puede enviarlo a los servidores de su proveedor según su configuración. Bloom solo recibe la transcripción y no la manda a su API hasta que la persona envía el mensaje.

## Comportamiento mobile y casos alternativos

<!-- Adapta la tabla usando MOBILE_GUIDELINES.md. Añade escenarios relevantes.
Marca No aplica con su motivo cuando corresponda. No presupongas soporte offline
ni conservación de todo el estado. Expresa resultados, no mecanismos técnicos. -->

| Situación | Comportamiento esperado |
| --- | --- |
| Carga o acción en curso | El panel del sistema indica que está escuchando. Tocar el micrófono varias veces seguidas no abre varios paneles ni duplica el texto. Mientras se cargan los hábitos no hay campo de mensaje ni micrófono, como ahora. |
| Sin datos | El micrófono también funciona sin hábitos. |
| Entrada inválida | Sin texto reconocido: aviso y borrador sin cambios. |
| Error o espera excesiva | El panel gestiona la escucha y sus tiempos de espera. Si devuelve un error, se muestra un aviso y se puede volver a intentar. |
| Sin conexión o conexión interrumpida | Dictar sin conexión depende del servicio de voz del móvil. Si falla, se aplica RF-06. Enviar el mensaje sigue necesitando conexión. |
| Cancelar o volver atrás | Volver atrás con el panel abierto lo cierra sin cambiar el borrador ni salir del chat. |
| Pasar a segundo plano y regresar | Bloom no escucha en segundo plano. El borrador se mantiene y el panel se comporta según el sistema. |
| Recrear la pantalla | Al girar el móvil, incluso con el panel abierto, el borrador se mantiene. Si el panel devuelve texto, se añade una sola vez. |
| Reabrir después de terminarse el proceso | La conversación y el borrador anteriores se pierden, como ahora. No se garantiza recuperar un dictado en curso. |
| Permisos y capacidades | Bloom no pide permisos. Los permisos del servicio de voz los gestiona el sistema. Si no hay panel disponible, se muestra un aviso y la app no se cierra. |
| Pantallas y teclado | El micrófono, el texto y el botón de enviar se ven y se pueden usar con el teclado abierto, con texto grande y en pantallas estrechas. |
| Accesibilidad | El micrófono tiene una etiqueta para el lector de pantalla y un área táctil de al menos 48 × 48 dp. Los avisos se muestran como texto. |
| Idiomas | La etiqueta, la indicación del panel y los avisos están en inglés y español. |
| Privacidad | Los logs pueden incluir el tipo de fallo, pero nunca el audio, la transcripción ni el borrador. |

**Puntos de la guía no aplicables y motivo:** persistencia y trabajo en segundo plano, porque no se guardan datos nuevos ni hay tareas fuera de la pantalla.

## Restricciones del pedido

<!-- Condiciones ya impuestas: compatibilidad, límites de alcance, requisitos
de accesibilidad o rendimiento medibles, o una tecnología expresamente exigida.
Ejemplo: Usar Room puede ser una restricción; el diseño de entidades va en PLAN.md.
No conviertas una preferencia del agente en una restricción. -->

- La entrada por voz se inicia con un icono de micrófono y muestra lo dicho como texto.
- Se usa el panel de voz del sistema (decisión D1).
- La persona revisa el texto y lo envía (decisión D2).

## Criterios de aceptación

<!-- Resultados observables que permitan decidir si se cumple cada requisito.
Incluye los casos alternativos acordados. No uses Funciona correctamente.
Repite el formato según sea necesario. -->

- **CA-01 · RF-01:** Dado el chat cargado, con o sin hábitos, cuando miro el campo de mensaje, entonces veo el micrófono y el botón de enviar; el lector de pantalla identifica los dos.
- **CA-02 · RF-02:** Dado un móvil con panel de voz, cuando toco el micrófono, entonces se abre el panel sin que Bloom pida permiso, y la app no declara permiso de micrófono.
- **CA-03 · RF-03:** Dado el campo vacío, cuando dicto «cómo voy esta semana», entonces la transcripción aparece en el campo, se puede editar y no se envía hasta que pulso enviar.
- **CA-04 · RF-04:** Dado el borrador «Hola Bloom,», cuando el panel devuelve «cómo voy», entonces el campo muestra «Hola Bloom, cómo voy». Si el borrador ya termina en espacio, no se duplica.
- **CA-05 · RF-05:** Dada la app en español, cuando abro el panel, entonces Bloom le pide que reconozca español; con la app en inglés o en otro idioma, le pide inglés.
- **CA-06 · RF-06:** Dado un borrador, cuando cierro el panel sin dictar, entonces el borrador no cambia, no hay aviso y sigo en el chat.
- **CA-07 · RF-06:** Dado un móvil sin panel de voz, cuando toco el micrófono, entonces aparece un aviso, la app no se cierra y puedo seguir escribiendo.
- **CA-08 · RF-06:** Dado un borrador, cuando el panel devuelve un error o no devuelve texto, entonces el borrador no cambia, aparece un aviso y puedo volver a intentarlo.
- **CA-09 · RF-07:** Dado que Bloom está respondiendo, cuando dicto un mensaje, entonces la transcripción aparece en el campo, pero no puedo enviarla hasta que llegue la respuesta.
- **CA-10 · RF-03, RF-04:** Dado el panel abierto y un borrador, cuando giro el móvil y el panel devuelve texto, entonces se conserva el borrador y el texto se añade una sola vez.
- **CA-11 · RF-02:** Cuando toco el micrófono dos veces seguidas, entonces se abre un solo panel y cada transcripción se añade una sola vez.
- **CA-12 · RF-01:** Con el teclado abierto, texto al 200 % y una pantalla de 360 dp de ancho, entonces el texto, el micrófono y el botón de enviar siguen visibles y se pueden usar, y el micrófono mantiene un área táctil de al menos 48 × 48 dp.
- **CA-13 · RF-03, RF-06:** Cuando dicto un texto reconocible y cuando falla el dictado, entonces los logs de Bloom no incluyen ni la transcripción ni el borrador.
- **CA-14 · RF-08:** Cuando reviso `spec.md`, entonces describe la entrada por voz, la revisión antes de enviar, los avisos y la privacidad.

## Cómo se comprueba el comportamiento

<!-- Una fila por criterio: escenario y resultado que debemos comprobar.
La selección de tests, herramientas, comandos y evidencias se desarrolla en PLAN.md.
No marques los criterios como superados durante la especificación. -->

| Criterio | Condiciones y pasos | Resultado esperado |
| --- | --- | --- |
| CA-01 | Abrir el chat con y sin hábitos; recorrer el campo con el lector de pantalla. | Se ven e identifican el micrófono y el botón de enviar. |
| CA-02 | Tocar el micrófono con la app recién instalada; revisar los permisos de la app. | Se abre el panel. Bloom no pide ni declara permiso de micrófono. |
| CA-03 | Dictar con el campo vacío, corregir una palabra y enviar. | No se envía nada antes de pulsar enviar. Se envía el texto corregido. |
| CA-04 | Dictar con «Hola Bloom,» escrito, con y sin espacio final. | Se conserva el texto y queda un solo espacio de separación. |
| CA-05 | Abrir el panel con la app en español, en inglés y en un tercer idioma. | Bloom pide español, inglés e inglés, respectivamente. |
| CA-06 | Con un borrador, abrir el panel y volver atrás. | Mismo borrador, sin aviso y en el chat. |
| CA-07 | Tocar el micrófono en un dispositivo sin panel de voz. | Aviso; la app sigue abierta y se puede escribir. |
| CA-08 | Con un borrador, hacer que el panel devuelva un error y, en otra prueba, un resultado vacío. | Mismo borrador y un aviso; se puede volver a intentar. |
| CA-09 | Enviar un mensaje y dictar otro antes de que llegue la respuesta. | El texto aparece y solo se puede enviar después de la respuesta. |
| CA-10 | Con un borrador, abrir el panel, girar el móvil y terminar de dictar. | Se conserva el borrador; si hay transcripción, aparece una sola vez. |
| CA-11 | Tocar rápidamente dos veces el micrófono y dictar. | Un solo panel y una sola transcripción. |
| CA-12 | Abrir el teclado con texto al 200 % y 360 dp de ancho; medir el área táctil del micrófono. | Todo se ve y se puede usar; el área mide al menos 48 × 48 dp. |
| CA-13 | Dictar una frase reconocible, provocar un fallo y revisar los logs de Bloom. | No aparecen ni la frase ni el borrador. |
| CA-14 | Leer la sección del chat en `spec.md`. | Coincide con esta spec. |

## Decisiones pendientes

<!-- Al resolverlas, actualiza las secciones afectadas. Escribe Ninguna cuando
no queden pendientes funcionales ni restricciones por decidir. -->

Ninguna. Resueltas con la persona:

1. **D1:** panel de voz del sistema.
2. **D2:** revisar y enviar; si ya hay texto, se añade al final.

3. Al aprobar esta spec el 2026-11-30: RF-05 a RF-08, sus reglas y casos alternativos, y las dos exclusiones propuestas.

<!-- ANTES DE SOLICITAR APROBACIÓN
Comprueba que el alcance está acordado, los flujos son coherentes, los puntos
mobile relevantes están cubiertos y cada requisito tiene criterios comprobables.
Resuelve las dudas y los marcadores pendientes. Mantén el diseño técnico en PLAN.md.
-->

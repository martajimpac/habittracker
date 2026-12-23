# HabitTracker Spec

## Objetivo

La app se llama Bloom. Sirve para crear, consultar y completar habitos personales. Debe proteger la privacidad del usuario, mantener la integridad de los datos locales y comunicarse con servicios remotos usando canales seguros.

### View

- Las pantallas Compose solo deben renderizar estado y enviar eventos al ViewModel.
- Los ViewModels exponen estado observable mediante `StateFlow`.
- Eventos one-shot (navegación, diálogos, snackbars, abrir pantallas): siempre `Channel(Channel.BUFFERED)` + `receiveAsFlow()` y `ObserveAsEvents` en Compose. Prohibido flags sticky en `UiState`, `SharedFlow`/`CollectAsEffect` para eventos nuevos, y `collectAsState*` sobre flujos de eventos. Ver `.cursor/rules/android-one-shot-events.mdc` y `.cursor/skills/android-one-shot-events/`.
- Separar siempre `*Screen` (solo ViewModel + eventos / navegacion) de `*Content` (UI pura con UiState + callbacks, sin ViewModel) para Preview, tests y reutilizacion.
- El estado de UI no debe contener secretos persistentes por defecto.
- Las credenciales introducidas por el usuario no deben aparecer en logs ni en representaciones persistentes del estado.
- El login debe empezar deshabilitado hasta que email y password sean válidos.
- Pantalla Login: fondo verde bosque (`colorScheme.primary`). El wordmark `logo` es transparente y va al inicio de la card. En modo claro las letras son verde oscuro, para que se lean sobre la card clara. En modo oscuro se usa `logo_dark`: el mismo wordmark en blanco, también transparente. El mismo wordmark, según el tema, va arriba del formulario de crear cuenta. Debajo sigue el formulario (email, password, acciones existentes).
- Fuera de alcance en Login: Remember me, Google/Facebook u otros social logins.
- Password reset (aprobado 2026-08-08): ver § Password reset (deep link).
- Bottom navigation: ver § Material 3 chrome (NavigationBar + theme). No hay FAB de alta.
- Tab Friends (Figma Make — social):
  - UI Android implementada y conectada al flujo real, alineada con Figma: header "Friends" + botón "Add", sección retos activos (ver «Tarjeta de reto» abajo), lista de amigos (el nombre y los datos abren sus hábitos; desafiar es un botón de solo icono), solicitudes pendientes (foto y nombre de quien la envía; aceptar y rechazar son dos botones de solo icono, uno encima del otro) y bottom sheets (añadir / ver hábitos / crear reto). La hoja de añadir amigo no lleva asa ni divisor bajo el título, y cierra con un botón de solo icono.
  - **Tarjeta de reto** (`ChallengeVersusCard`, componente reutilizable). Mismo fondo que un hábito de Inicio; el color del hábito queda en el icono, el «VS», la copa y las barras. De arriba abajo: icono y nombre del hábito; las dos personas cara a cara (foto de perfil y nombre de cada una, con un «VS» grande en medio; la persona que va ganando lleva el borde de su foto y una copa del color del hábito; si van iguales no hay copa); dos barras horizontales independientes, una por persona, cada una con su nombre, su barra y su progreso numérico («Marta 10/14»); y los días restantes («Quedan 4 días»; el último día dice «Último día»). Las dos barras usan la misma escala (`scoreTotal`), así se ve quién va por delante. Si solo hay un reto, la tarjeta ocupa todo el ancho; con varios, el carrusel deja asomar la siguiente.
  - Progreso numérico (`computeChallengeScore`): en «% completado» y «todos los días», días cumplidos hasta hoy (con el tope semanal del hábito) sobre los días que pide el reto entero; en «racha», la racha actual dentro del reto sobre la duración del reto. El orden de los números coincide con el del porcentaje que decide quién gana.
  - Textos en inglés (`strings.xml`).
  - Android usa el contrato de dominio `FriendsRepository` y `SocialRemoteDataSource` (Supabase); el `FriendsViewModel` expone el estado de la UI y recarga los datos al volver a primer plano.
  - El indicador de carga a pantalla completa solo aparece en la primera carga, cuando aún no hay datos. Las recargas posteriores (volver a primer plano, tras aceptar una solicitud o crear un reto) son silenciosas: el contenido ya cargado sigue visible y se sustituye al llegar los datos nuevos. Si una recarga falla, se mantienen los datos anteriores. Si ya hay una recarga en curso, no se lanza otra.
  - Todas las lecturas y mutaciones sociales requieren red (remote-only, online-first); no existe cache Room de friends/challenges en el MVP.
  - La privacidad se persiste extremo a extremo mediante `Habit.isPublic`, `HabitEntity.isPublic` y `HabitDto.is_public`; por defecto cada hábito es privado.
  - Plan de implementación: `ai-docs/plans/2026-07-31-friends-figma-android.md`.
  - Fuera de alcance inmediato: Realtime y cache offline de amigos. El push al crear un reto está en § Challenge push + detail. El push al enviar una solicitud de amistad está en § Friend request push.

### Material 3 chrome (NavigationBar + theme)

Aprobado 2026-10-09.

**Objetivo:** que el chrome (barras y fondos de pantalla) se lea como Material 3 actual, sin rediseñar cards de contenido ni añadir FAB. Los iconos de interfaz, hábitos, onboarding y calendario usan Material Icons Rounded. El logo no cambia.

**NavigationBar**
- `NavigationBar` con cinco huecos: Home, Stats, **Nuevo**, Friends, Profile (Nuevo en el centro). Solo iconos; el texto de cada tab queda como `contentDescription`. La barra mide 64 dp de alto.
- Nuevo es una card verde (`colorScheme.primary`) con el icono Add, más grande que el resto y con elevación. No es un destino seleccionado: navega a crear hábito (`TabAddContent`). Al volver, permanece seleccionada la tab anterior (Home/Stats/Friends/Profile), no Nuevo.
- Los otros cuatro usan `NavigationBarItem` sin label, con la píldora de selección. Su icono va en contorno y, al seleccionar la pestaña, cambia a la versión rellena.
- La barra se oculta en Crear, Editar hábito, Detalle de hábito, Detalle de reto, Preferencias y Borrar cuenta.
- Sin `FloatingActionButton` / `HabitFab` para el alta. `contentDescription` de Nuevo: `tab_new` (`strings.xml`).

**Botones**
- Los botones con texto usan `HabitButton`. Los grandes (56 dp, ancho completo salvo que compartan fila) comparten forma, tipografía y, si son de acción, el verde sólido `colorScheme.primary`. Sin degradado.
- Cancelar y rechazar usan la variante Secondary: fondo `HabitField` y borde de 1 dp.
- En Crear hábito, cerrar va a la derecha del título.
- Onboarding: fondo `colorScheme.surface` y botón `HabitButton` Primary. Tallo, hojas, títulos e indicadores usan el verde del tema. Los pétalos quedan en coral `#FF7775` y el centro en amarillo `#FFB938`. Tres pantallas; el último botón marca el onboarding como completado y navega a Login. En debug, `DebugFlags.ALWAYS_SHOW_ONBOARDING` en `true` lo vuelve a mostrar en cada arranque. En release esa variable se ignora.

**Theme**
- Completar `lightColorScheme` y `darkColorScheme` con roles M3: `primaryContainer` / `onPrimaryContainer`, `secondaryContainer` / `onSecondaryContainer`, `tertiary` / `onTertiary` / `tertiaryContainer`, `errorContainer` / `onErrorContainer`, y `surfaceContainerLowest` … `surfaceContainerHighest` (más `surfaceContainer` / `surfaceContainerHigh` / `Low` según el scheme). En modo oscuro los neutros son gris, sin tinte marrón. El fondo (`surface`) es el tono más oscuro; las cards (`surfaceContainerLowest` y el resto de containers) quedan siempre más claras.
- Marca: verde bosque (`HabitPrimary` `#294536`, `HabitPrimaryLight` `#3D6E50`). Los contenedores y el terciario son verdes del mismo tono. No volver al navy `#021C4B` ni al púrpura `#6750A4`. En claro, el blanco es crema `HabitCream` `#FDF9F1`: cards, `HabitField` y el texto sobre el primario. El fondo y el resto de containers son esa crema más oscura (`#EFEBE3`, `#EAE6DE`, `#E4E0D8`, `#DEDAD2`). El modo oscuro sigue en grises, con texto blanco. El verde de acento en oscuro es `#8FCBAA`, con texto `#143028` encima, para que se distinga del negro.
- Dynamic color **apagado** (`InstaDevTheme(dynamicColor = false)`). Nunito y `shapes` sin cambio.

**Chrome (sí) vs contenido (no)**
- Sí: `Scaffold.containerColor`, `TopAppBar` colors, fondos de pantalla (Home, Stats, Friends, Profile, Add, Auth, Preferences, Delete, Detalle) → `MaterialTheme.colorScheme.surface` / `surfaceContainer` (y `onSurface` en títulos de barra). `NavigationBar` usa tokens del scheme, no `Color.White` ni `HabitSurface` sueltos. La zona del notch usa el mismo color que la parte de arriba de la pantalla: el fondo llega hasta el borde superior.
- No: cards de hábitos, heatmap, `HabitField` / botones custom, widgets Glance, chips, SearchBar, motion scheme, progreso determinado de retos (`LinearProgressIndicator`).
- Cargando (indeterminado): `HabitLoadingIndicator` → `CircularWavyProgressIndicator` con `colorScheme.primary` (Material3 `1.5.0-beta01`; el BOM 2026.06.01 aún pincha 1.4). No sustituye el anillo de % de Detalle ni las barras de retos.

**Capas / tests**
- Solo `presentation/theme` y pantallas Compose (Screen/Content). Sin dominio, Room ni tests de ViewModel nuevos.
- Previews de la barra (ítem seleccionado + Nuevo) y theme light/dark.

**Fuera de alcance**
- FAB; quinto destino “siempre seleccionado” en Nuevo; dynamic color; Compose Styles alpha; `WideNavigationRail`; rediseño Figma de contenido.

### Domain

- La logica de negocio debe vivir en casos de uso o validadores testeables.
- La validacion de credenciales debe ocurrir antes de llamar a repositorios remotos.
- Las passwords debiles deben rechazarse localmente.
- Los casos de uso no deben depender de clases Android.

### Data

- Los repositorios implementan contratos del dominio.
- Room debe garantizar integridad referencial entre habitos y registros.
- No deben quedar registros huerfanos al eliminar un habito.
- No debe existir mas de un registro de cumplimiento para el mismo habito y fecha.
- Retrofit debe usar exclusivamente HTTPS para endpoints remotos.
- Los tokens de autenticacion deben enviarse en headers seguros, no en query params ni logs.
- Habitos y registros se sincronizan con Supabase (online-first): Supabase es la fuente de verdad en escrituras; Room es cache de lectura (tambien offline).

### Password reset (deep link)

Aprobado 2026-08-08.

**Flujo**
1. Login → "Forgot password?" → pantalla **Forgot password** (email; precargar el email ya escrito en Login si existe).
2. La app solicita el reset vía Supabase Auth (`resetPasswordForEmail`) con  
   `redirectTo = habittracker://auth/reset`.
3. Tras enviar, mostrar mensaje genérico de éxito (no revelar si el email está registrado) y volver a Login (evento one-shot `SharedFlow`, no flags sticky).
4. El usuario abre el enlace del correo → custom scheme abre la app → se importa la sesión de recovery desde la URI.
5. Pantalla **Reset password**: nueva password + confirmación; validación local con `PasswordValidator`.
6. Al guardar con éxito: actualizar password (`updateUser`) → **signOut** de la sesión recovery → navegar a **Login** con mensaje de éxito.

**Técnico**
- Custom scheme: `habittracker://auth/reset` (intent-filter en `MainActivity` / deep link de Navigation).
- Configuración manual en Supabase Dashboard → Auth → URL Configuration: Site URL y Redirect URLs deben incluir `habittracker://auth/reset` y `habittracker://auth/confirm`. Si Site URL se queda en `http://localhost:3000`, el enlace de confirmar el correo abre una página vacía.
- Capas: métodos en `AuthRepository` (+ use cases si aportan); Screens/ViewModels Screen/Content; strings EN en `strings.xml`.
- Logs: no registrar tokens del deep link ni passwords; email solo truncado si hace falta.

**Fuera de alcance**
- Página web intermedia / hosting propio de reset.
- Android App Links (`https://`).
- Cambio de password desde Profile estando ya logueado.
- iOS.

## Requisitos Funcionales Basicos

- El usuario puede iniciar sesion con email y password validos.
- El usuario puede solicitar un reset de password por email y definir una nueva password en la app tras abrir el deep link del correo.
- El usuario puede visualizar habitos por fecha.
- El usuario puede marcar y desmarcar un habito como completado desde Inicio, hoy y los días ya pasados de la semana actual. Los días futuros no se pueden marcar. El cambio es online-first (`toggleHabitCompletion` con la fecha del día elegido, tomada al tocar). Mientras se guarda un hábito en un día, esa fila no admite otro toque. Si falla (p. ej. sin red), un snackbar muestra el error y el hábito no cambia. En los días pasados las filas se ven igual que hoy; solo los hábitos sin hacer de días futuros se ven atenuados.
- El usuario puede consultar el detalle e historial de un habito.
- En Stats, pulsar un hábito abre su detalle (`TabDetail`).
- En el detalle no hay pestañas. La ficha del hábito (icono, nombre, descripción, días programados, recordatorio y racha viva) va en una tarjeta. Debajo, otra tarjeta agrupa los gráficos: el anillo de «Desempeño general», las barras de las últimas 4 semanas y las barras por día de la semana. En las últimas 4 semanas, cada barra es el porcentaje de días programados completados esa semana; no entran los días futuros ni los anteriores a la creación del hábito. Las barras por día de la semana cuentan cuántas veces se completó el hábito cada día, de lunes a domingo; no cuentan los días futuros. El calendario mensual sigue en su propia tarjeta, con el mismo borde. El calendario es solo de consulta: muestra los días hechos, pero tocar un día no lo cambia (los días se marcan desde Inicio). Cuando cambia un registro, la racha, el anillo, las barras y el progreso de protección se recalculan solos. Editar, eliminar y atrás son `HabitIconButton`: cuadrados de 40 dp. Por defecto usa el mismo color primario, el texto `onPrimary` y las esquinas de 16 dp que `HabitButton`. Eliminar usa la paleta `HabitDanger`: fondo del contenedor, icono y borde de 1 dp, los mismos que cerrar sesión y borrar cuenta. El nombre y el icono del hábito van dentro de la ficha. Editar abre el formulario de crear hábito ya relleno (`TabEditHabit`) y guarda con `updateHabit`. Eliminar pide confirmación, llama a `deleteHabit` y vuelve atrás.
- El usuario puede eliminar habitos y sus registros asociados.
- El usuario puede crear un habito con nombre, descripcion opcional, icono, color (12 opciones en 2 filas de 6), recordatorio local opcional (apagado por defecto) y dias de la semana. Ver § Habit reminders. El selector de icono incluye dos flores sólidas, de un solo color y tintables: bloom y loto (`flower_bloom`, `flower_lotus`). Tulipán y la flor de cinco pétalos siguen pintándose si un hábito ya las tenía. También hay pesa, no fumar, no móvil, teléfono, mensaje, portátil, estudio, pasos, dólar, árbol, maletín, sol, manzana, limpieza, carrito, cámara (`photo_camera`) y cara feliz (`sentiment_satisfied`). Se pintan con `HabitLineIcon` y la clave guardada, igual que el resto de iconos.
- Si faltan el nombre, los días o el formato del recordatorio, el botón de crear sigue pulsable con aspecto deshabilitado. Al pulsarlo, el foco va al primer campo incompleto y ese campo muestra el error.
- Home, Stats y Detail muestran el icono y color persistidos del habito.
- Lectura: los habitos se muestran desde Room (cache); sin red el usuario puede ver datos ya sincronizados.
- Escritura (crear, completar, editar, borrar): requiere conexion a internet. Sin red, la operacion no modifica Room ni Supabase y la UI muestra un error de "sin internet" (`strings.xml`).
- Con red: la escritura va primero a Supabase; solo si el remoto OK se actualiza Room. Si falla el remoto: log (`Log.e`), error en UI, Room no cambia.
- Los IDs generados en el cliente (hábitos, habit_records, friendships, challenges y cualquier otro PK/FK creado en app) son **UUIDv7** (`String`), compartidos entre Room y Supabase (sin `remoteId` separado).
- Generación centralizada vía helper (`newId()` / equivalente) usando `kotlin.uuid.Uuid.generateV7()` (opt-in `ExperimentalUuidApi`); no usar `UUID.randomUUID()` (v4) para IDs nuevos.
- IDs ya persistidos (p. ej. v4 históricos) **no se migran**; solo los IDs creados a partir de este cambio usan v7.
- Schema Postgres `uuid` sin cambios; v7 es un UUID de 128 bits válido.
- Detalle de diseno: `ai-docs/designs/2026-07-21-add-habit-figma-design.md`.

### Sync de habitos (Supabase)

- Schema remoto: tablas `habits` y `habit_records` en `public`, con RLS (dueño + excepciones sociales abajo).
- `habits`: `id` (uuid), `user_id`, `name`, `description`, `days_of_week` (smallint[] 1=Mon..7=Sun), `days_per_week` (smallint 1..7, not null default 7), `schedule_mode` (`daily`, `weekdays` o `weekly_count`; vacío en filas antiguas y se infiere), `icon`, `color_hex`, `reminder_time`, `reminder_enabled` (boolean not null default false), `is_public` (boolean not null default false), `created_at`, `updated_at`, `deleted_at` (soft delete).
- `streak_protection_events`: `id`, `user_id`, `habit_id`, `occasion_key`, `event_type` (`GRANT` o `CONSUME`). Único por usuario, hábito, ocasión y tipo. Solo el dueño lee e inserta. Un trigger rechaza un `GRANT` que dejaría el inventario por encima de 3 y un `CONSUME` que lo dejaría por debajo de 0.
- **Frecuencia:** cada hábito y cada reto elige una modalidad. Diaria: todos los días. Días concretos: solo esos días de la semana. Objetivo semanal: un número de veces entre 1 y 7, cualquier día. Ese número se elige con flechas arriba y abajo, y al lado dice «día por semana» o «días por semana». Si `schedule_mode` está vacío, un subconjunto de días se trata como días concretos y un `days_per_week` de 1 a 6 con la semana completa se trata como objetivo semanal. En Inicio y en el widget de hoy, un hábito diario aparece cada día, uno de días concretos solo en esos días, y uno semanal cualquier día hasta completar la cuota. La semana empieza el lunes. El recordatorio de un hábito diario o semanal puede sonar cualquier día (el semanal deja de sonar al llegar a la cuota); el de días concretos solo suena en los días elegidos.
- **Protecciones de racha:** el inventario es del usuario y lo comparten todos sus hábitos, con un máximo de 3. El avance hacia la siguiente protección se muestra solo en el detalle del hábito, con una interrogación que lo explica. No aparece en las filas de Inicio ni de Estadísticas. Cada hábito tiene su racha y su progreso. Un hábito diario o de días concretos consigue una protección cada 7 ocasiones seguidas; uno semanal, cada 4 semanas seguidas en las que cumple el objetivo. Los días no programados no suman ni rompen. Una ocasión de hoy, o una semana que aún no ha terminado, no se considera incumplida. Si una ocasión ya cerrada se incumple y hay protección, se consume una y la racha se mantiene, pero esa ocasión no cuenta para la siguiente protección. Sin protecciones, la racha y el progreso de ese hábito vuelven a cero. Una protección que no cabe en el inventario se pierde. Volver a procesar la misma ocasión no duplica concesiones ni consumos. El primer arranque toma la racha ya existente como base y solo evalúa ocasiones desde ese día, para no gastar protecciones con fallos antiguos. Cambiar la frecuencia guarda la racha actual como nueva base y no reinterpreta el historial. Eliminar un hábito deja de generar eventos; los ya guardados siguen contando en el inventario.
- `habit_records`: `id` (uuid), `habit_id`, `user_id`, `date`, `is_completed`, `updated_at`, `deleted_at`; UNIQUE(`habit_id`, `date`); FK a `habits` con CASCADE.
- Estrategia: **online-first**. Mutaciones requieren red. Orden: check connectivity → Supabase → Room cache.
- Pull al login / arranque autenticado: descarga filas del usuario y reemplaza/actualiza la cache Room (remoto gana; no hay cola de cambios offline pendientes). El reemplazo de hábitos y registros es atómico (una sola transacción), para que la UI no vea estados intermedios.
- Inicio: hasta recibir la primera lista de hábitos (del día y completa) se muestra `HabitLoadingIndicator` en lugar del progreso, la lista y el estado vacío. No se muestran contadores provisionales (p. ej. 0 completados).
- Room almacena los mismos campos de sync (`updatedAt` / `deletedAt`) para alinear con el remoto.
- Fuera de alcance: outbox, dual-write offline, WorkManager periodico, UI rica de sync, resolucion manual de conflictos.

### Habit reminders (local notifications)

Aprobado 2026-10-09.

**Producto**
- Recordatorio **local** (no FCM) a la `reminder_time` del hábito, solo si `reminder_enabled` es true. Un hábito diario suena cada día pendiente. Uno de días concretos suena solo en esos días. Uno semanal suena cualquier día mientras esa semana no haya llegado a `days_per_week`. Si el hábito ya está completado hoy, no se muestra.
- Fuente de verdad: `habits.reminder_time` (`HH:mm` o null) y `habits.reminder_enabled`. La hora se guarda aunque el interruptor esté apagado. La alarma solo existe si el interruptor está encendido y hay una hora válida. `reminder_time` null significa que el hábito no tiene hora.
- Los hábitos ya guardados con `reminder_time` no vacío quedan con `reminder_enabled = true`.
- **Crear hábito:** interruptor Recordatorio **apagado por defecto** y sin hora. La fila de hora se ve siempre. Elegir una hora la guarda aunque el recordatorio siga apagado. Al encender el recordatorio sin hora, la hora inicial es `08:00`.
- **Editar hábito:** el mismo interruptor + hora. Apagar el recordatorio no borra la hora. Al **borrar** el hábito se cancelan sus alarmas.
- Home y Estadísticas ordenan primero los hábitos con recordatorio, por hora. Los que no tienen recordatorio van al final; entre ellos también por hora, y sin hora los últimos. El widget de hoy usa ese mismo orden. Si un hábito es el del usuario en un reto pendiente o activo, Inicio, Estadísticas y el detalle lo marcan con una insignia de espadas blancas sobre el color del hábito, en la esquina superior izquierda del icono.
- Al pulsar la notificación se abre ese hábito. La notificación tiene la acción **Completar**: marca el hábito como hecho hoy, cierra la notificación y actualiza los widgets. Si ya estaba hecho, solo cierra la notificación. Si no hay red, el hábito no cambia y la notificación se queda para reintentar. El aviso general del perfil no tiene esa acción.
- Si ese día el hábito **ya está completado** (record en Room): no se muestra la notificación; sí se programa la siguiente ocurrencia.
- La fila Notifications del perfil está oculta de momento. En el perfil hay un aviso general, guardado solo en el dispositivo: interruptor y hora (`HH:mm`, por defecto 20:00). Si está encendido, suena cada día a esa hora para registrar los hábitos. No suena si no queda ningún hábito pendiente ese día. Al pulsarlo se abre Inicio. Al activarlo, un toast confirma que ya está hecho. Preferencias no gestiona recordatorios de hábitos.

**Técnico**
- Dominio libre de APIs Android. Puerto `HabitReminderScheduler`: `schedule(habit)`, `cancel(habitId)`, `rescheduleAll()`. Implementación con `AlarmManager.setExactAndAllowWhileIdle`.
- Una alarma por hábito, hacia la **próxima** fecha/hora válida. Tras disparar (haga o no notify) se programa la siguiente.
- Programar/cancelar solo **después** de un save/delete OK (online-first: si falla la red, no queda alarma de un hábito no persistido).
- `BOOT_COMPLETED` y cambio de zona horaria / hora del sistema → `rescheduleAll()` desde Room (hábitos no soft-deleted con recordatorio encendido y `reminder_time` no vacío).
- Permisos: `POST_NOTIFICATIONS` (API 33+) y `SCHEDULE_EXACT_ALARM` (API 31+). Si el usuario deniega, error en UI (`strings.xml`), interruptor off, no se persiste hora. Sin crash si más tarde quita el permiso en Ajustes.
- Canal de notificación **distinto** del de FCM. `notificationId` estable por `habitId` (varios hábitos a la misma hora no se pisan; no usar `notify(0)` compartido). La acción Completar usa otro `requestCode`, con el prefijo `complete:`, para no sustituir la alarma.
- Título = nombre del hábito; cuerpo desde `strings.xml` (EN + ES).
- Logs: `Log.d`/`Log.e` en scheduler/receiver; no PII innecesaria.

**Tests**
- Cálculo de próxima ocurrencia (hora ya pasada hoy → siguiente día de la frecuencia).
- Skip notify si ya completado hoy.
- La acción Completar del recordatorio solo marca el día si todavía no está hecho.
- ViewModel: recordatorio apagado conserva la hora; encendido persiste `HH:mm` y `reminder_enabled`; permiso denegado → error e interruptor off.
- Scheduler con fake del puerto: schedule / cancel / rescheduleAll.
- No se exigen tests instrumentados de que el OS dispare la alarma.

**Fuera de alcance**
- FCM / push de servidor para recordatorios de hábitos. `MyFirebaseMessagingService` queda para el push de retos (§ Challenge push + detail), no para estos recordatorios locales.
- WorkManager periódico como reloj de hábitos.
- Pantalla global de notificaciones en Profile.
- iOS.

### Social (Supabase) — Friends + challenges

Aprobado 2026-07-31. Schema en `public` con RLS; GRANT a `authenticated`; tablas nuevas expuestas al Data API.

**Amistad:** solicitud → aceptar/rechazar (no follow unidireccional ni add instantáneo). Si el envío sale bien, «Solicitud de amistad enviada» aparece en un diálogo. No queda como texto dentro de la hoja. Cerrar el diálogo no lo vuelve a mostrar.

**Hábitos visibles a amigos:** privacidad **por hábito** (`habits.is_public`). Amigos `accepted` pueden `SELECT` hábitos públicos (y no soft-deleted) del otro.

**Retos:** mismo hábito semántico (mismo nombre/tema); cada participante tiene su propia fila en `habits`. Progreso y `days_left` se **calculan** desde `habit_records` entre `starts_at` y `ends_at` (no columnas de progreso denormalizadas).

**Tablas:**

1. `profiles`
   - `id` uuid PK FK `auth.users` ON DELETE CASCADE
   - `username` text unique not null (búsqueda Add friend)
   - `display_name` text not null
   - `avatar_color` text not null default `#294536` (`HabitPrimary`)
   - `avatar_url` text nullable (path o URL pública del avatar en Storage; null = iniciales)
   - `created_at` / `updated_at` timestamptz
   - Trigger: al crear usuario en `auth.users`, insertar profile (username provisional derivado del email / id)

2. `friendships`
   - `id` uuid PK
   - `requester_id`, `addressee_id` uuid FK `profiles`
   - `status` text check: `pending` | `accepted` | `rejected`
   - `created_at` / `updated_at`
   - CHECK `requester_id <> addressee_id`
   - UNIQUE canónico del par (p.ej. `least(requester_id, addressee_id)`, `greatest(...)`)
   - RLS: requester/addressee ven sus filas; requester crea `pending`; addressee actualiza status; no deletes arbitrarios de terceros

3. `challenges`
   - `id` uuid PK
   - `challenger_id`, `challenged_id` uuid FK `profiles` (deben ser amigos `accepted`)
   - `challenger_habit_id` uuid FK `habits` not null; `challenged_habit_id` uuid FK `habits` nullable hasta que la persona retada acepta
   - `criteria` text check: `streak` | `all_days` | `completion_pct`
   - `starts_at`, `ends_at` timestamptz not null (`ends_at` > `starts_at`)
   - `status` text check: `pending` | `active` | `completed` | `declined` | `cancelled`
   - `created_at` / `updated_at`
   - RLS: solo participantes leen/actualizan su reto; challenger inserta

4. Lectura de `habit_records` de otro usuario: permitida a amigos solo para hábitos `is_public` del amigo, y/o para el hábito del otro en un challenge `active`/`pending` donde el lector es participante (ventana del reto). Escrituras de records siguen siendo solo del dueño.

**Fuera de alcance:** Realtime obligatorio, chat, Room cache de friends. El aviso push al crear un reto y la pantalla para aceptarlo o rechazarlo están en § Challenge push + detail. El aviso push al enviar una solicitud de amistad está en § Friend request push.

### Challenge push + detail

Aprobado 2026-10-10.

**Producto**
- Al crear un reto (`INSERT` en `challenges`, `status = pending`), la persona retada recibe una notificación del sistema aunque la app esté cerrada.
- El texto se resuelve en el dispositivo con `strings.xml` (EN + ES): título fijo y cuerpo con el `display_name` de quien reta.
- Pulsar la notificación abre el detalle de ese reto (`challengeId`).
- La tarjeta de retos en Amigos abre la misma pantalla.
- El detalle es online-first y usa las mismas tarjetas con borde que el detalle de un hábito. Arriba van el hábito y el criterio con la forma «Criterio: nombre», el estado y los días restantes. La única gráfica es una matriz de semanas, desde el lunes de la semana de inicio hasta el domingo de la semana de fin. Cada persona tiene una fila; un día cumplido va relleno. Los días fuera del reto quedan vacíos. El primer día lleva un borde y el último una marca abajo.
- Crear un reto no reutiliza hábitos ya existentes. Quien reta define uno nuevo (nombre, icono, color y días). Si pulsa enviar con el botón deshabilitado, el nombre vacío y los días sin elegir se marcan. Junto a Criterio hay un icono de interrogación que explica los tres criterios. Ese hábito, público y con el mismo horario, se crea en su cuenta al enviar. La otra persona recibe el suyo solo al aceptar; si rechaza, no se le crea y el de quien retó se queda. Un reto ya creado con dos hábitos sigue igual.
- Quien fue retado, con el reto en `pending`: **Aceptar** crea su copia del hábito, pasa a `active` y se queda en la pantalla, ya sin botones; **Rechazar** pasa a `declined` y vuelve a Amigos. La lista recarga en `ON_RESUME` y deja de mostrar `declined`.
- Cualquier participante, con el reto en `pending` o `active`, puede eliminarlo desde el detalle. Eliminar pide confirmación, pasa el estado a `cancelled` y vuelve a Amigos. Los hábitos de ambos se quedan. Un reto `completed`, `declined` o `cancelled` no se vuelve a eliminar.
- Quien tiene su propio hábito en el reto puede cambiar el nombre desde el detalle. Ese nombre es el de su hábito; el de la otra persona no cambia. Si quien fue retado aún no ha aceptado, no tiene hábito y no puede renombrar. Un nombre vacío no se guarda.
- Quien retó, si no está editando el nombre ni eliminando, ve el resto del detalle en solo lectura. Aceptar y rechazar siguen siendo solo de quien fue retado y solo en `pending`.
- Sin red, reto inexistente o si quien abre no es participante: error en UI y el estado no cambia. Un rechazo que falla no navega atrás.
- Sin sesión al abrir la notificación: se muestra Login y el `challengeId` no se reabre después de entrar.
- Quien retó no recibe un push cuando el otro acepta. Si rechaza, el reto pasa a `declined` y desaparece de la lista de quien retó (solo se listan `pending` y `active`). Esa persona recibe una notificación de que el reto ha sido rechazado, aunque la app esté cerrada. Pulsar la notificación abre Amigos. Si Amigos o el detalle de ese reto están abiertos, el reto se quita al llegar el aviso.
- La barra inferior se oculta en esta pantalla, igual que en el detalle de hábito.
- No hay un permiso de notificaciones nuevo. Si `POST_NOTIFICATIONS` está denegado, el reto se crea igual y no hay aviso en la bandeja.

**Técnico**
- Tabla `device_tokens`: `token` text PK, `user_id` uuid FK `profiles` ON DELETE CASCADE, `updated_at` timestamptz. RLS: `authenticated` solo puede `DELETE` de sus filas (`user_id = auth.uid()`). No hay `SELECT`/`INSERT`/`UPDATE` para el cliente.
- El guardado lo hace la Edge Function `register-device-token`, con el JWT del usuario y escritura con service role. Así un token que quedó de otra sesión en el mismo dispositivo se reasigna: un `UPDATE` con RLS no podría tocar la fila del usuario anterior.
- Al cerrar sesión se borra antes el token de esta instalación, con la sesión todavía válida. Si el borrado falla, se registra el error y el sign-out sigue; el próximo `register-device-token` reasigna el token.
- Se registra el token al haber sesión (arranque autenticado, login y registro) y cuando Firebase lo renueva. El token no se escribe en logs.
- Un webhook de `INSERT` en `public.challenges` llama a la Edge Function `notify-challenge`. El gateway no exige un JWT de usuario en esa función (`verify_jwt = false` en `supabase/config.toml`); `register-device-token` sí lo exige. La función exige el header `x-webhook-secret` igual al secreto `CHALLENGE_WEBHOOK_SECRET`. Con service role lee los tokens del `challenged_id` y el `display_name` del retador, y envía un data message FCM HTTP v1 de prioridad alta: `type=challenge_created`, `challengeId`, `challengerName`. Un `UPDATE` de `pending` a `declined` llama a la misma función y avisa a quien retó: `type=challenge_declined`, `challengeId`, `declinerName` (el `display_name` de quien rechaza). La cuenta de servicio de Firebase es el secreto `FIREBASE_SERVICE_ACCOUNT`. Si no hay tokens, el reto queda creado o rechazado y no hay push. Un fallo de Firebase no deshace el cambio.
- `MyFirebaseMessagingService` pinta la notificación en el canal existente `habit_tracker_notifications`. El `notificationId` es el hash de `"challenge:" + challengeId` y nunca es 0. El `PendingIntent` abre `MainActivity` con el extra de `challengeId`, en el mismo estilo que `WidgetLaunchExtras` para hábitos.
- Ruta `TabChallengeDetail(challengeId)`. `FriendsRepository.getChallenge(id)` y `respondToChallenge(id, accept)`.
- El dominio no depende de Android ni de textos de UI. Los errores visibles usan `@StringRes`.
- RLS de `challenges` sigue permitiendo que cualquier participante actualice la fila. Qué botones se muestran lo decide la app.

**Tests**
- ViewModel del detalle: retado + `pending` puede aceptar y rechazar; aceptar deja `active` y no navega; rechazar con éxito emite volver atrás; aceptar o rechazar con error (incluida la red) no navega y muestra el error; el retador no tiene acciones de aceptar o rechazar. Quien tiene hábito propio puede renombrar; el nombre vacío no llama al repositorio. Quien fue retado sin hábito no puede renombrar. `pending` y `active` se pueden eliminar y, si sale bien, se vuelve atrás; `completed` no se elimina; un fallo de red al eliminar no navega.
- Repositorio: sin red, `getChallenge` y `respondToChallenge` devuelven `AppError.Common.Network` y no escriben en remoto.
- El id de notificación de un reto no es 0 y se calcula con el prefijo `challenge:`, distinto del id de recordatorio de un hábito.
- No se exigen tests instrumentados del webhook ni de que FCM entregue el mensaje.

**Fuera de alcance**
- Push al retador cuando aceptan.
- Borrar los hábitos al cancelar el reto.
- Endurecer la RLS para impedir transiciones de estado que la app no ofrece.
- Realtime, chat, cache Room de amigos.
- Pantalla global de notificaciones en Profile.
- FCM para recordatorios de hábitos.
- iOS.

### Friend request push

Aprobado 2026-10-16.

**Producto**
- Al enviar una solicitud (`INSERT` en `friendships` con `status = pending`), quien la recibe ve una notificación del sistema aunque la app esté cerrada.
- El texto se resuelve en el dispositivo con `strings.xml` (EN + ES): título fijo y cuerpo con el `display_name` de quien invita. Si el nombre llega vacío, se usa el fallback localizado.
- Pulsar la notificación abre la pestaña Amigos, donde ya está la solicitud pendiente.
- Sin sesión al abrir la notificación: se muestra Login y Amigos no se abre después de entrar.
- Un hábito o un reto pendientes de abrir ganan a esta notificación.
- Aceptar o rechazar la solicitud no envía un push de vuelta.
- No hay un permiso de notificaciones nuevo. Si `POST_NOTIFICATIONS` está denegado, la solicitud se crea igual y no hay aviso en la bandeja.

**Técnico**
- Reutiliza `device_tokens` y el mismo secreto de webhook que los retos (`CHALLENGE_WEBHOOK_SECRET` y el secreto de Vault `challenge_webhook_secret`). No hay un secreto nuevo.
- Un trigger `AFTER INSERT` en `public.friendships` llama a la Edge Function `notify-friend-request` (`verify_jwt = false`). La función exige `x-webhook-secret`. Con service role lee los tokens del `addressee_id` y el `display_name` del `requester_id`, y envía un data message FCM HTTP v1 de prioridad alta: `type=friend_request`, `friendshipId`, `requesterName`. La cuenta de servicio sigue siendo `FIREBASE_SERVICE_ACCOUNT`. Si no hay tokens, la solicitud queda creada y no hay push. Un fallo de Firebase no deshace el insert.
- `MyFirebaseMessagingService` pinta la notificación en el canal existente `habit_tracker_notifications`. El `notificationId` es el hash de `"friend:" + friendshipId` y nunca es 0. El `PendingIntent` abre `MainActivity` en la pestaña Amigos.
- El dominio no depende de Android ni de textos de UI.

**Tests**
- El id de notificación de una solicitud no es 0 y es distinto del id de un reto con el mismo identificador.
- El intent de la notificación lleva la pestaña Amigos y el id de la solicitud.
- No se exigen tests instrumentados del webhook ni de que FCM entregue el mensaje.

**Fuera de alcance**
- Push a quien envió la solicitud cuando la aceptan o la rechazan.
- Pantalla de detalle de una solicitud.
- Realtime.

### Profile (tab)

- La tab Profile muestra UI alineada con el diseno Figma Make (header con gradiente, avatar, stats, menu rows, Sign Out).
- Hasta que el perfil y los hábitos han llegado, la tab no muestra nada: ni nombre de reserva, ni ceros, ni menú. El fondo es el de la superficie. El primer estado real marca `isReady`.
- Header usa datos reales: `display_name` y `avatar_url` desde `profiles` (no Auth `user_metadata`); email via `AuthRepository`. Si `avatar_url` es null, avatar = iniciales derivadas del display name. Ese círculo usa siempre `HabitPrimaryLight` (`#3D6E50`) en perfil, inicio, preferencias y amigos, e ignora el `avatar_color` guardado. El color guardado solo queda detrás de una foto. En inicio y en el perfil ese círculo lleva un reborde crema `#FDF9F1`. El fondo del header sigue siendo el verde primario, con el estampado `flowers.png` en un verde un poco más claro para que las flores se distingan. Bajo el nombre visible, el perfil muestra `profiles.username` (el texto con el que un amigo te busca) y una frase que lo explica.
- Stats del header (reales, desde `HabitRepository.getAllHabitsWithRecords()`):
  - **Day Streak:** máximo de `calculateScheduledStreak` entre hábitos, igual que Home: días programados cumplidos seguidos. Un día fuera del horario no suma ni rompe la racha.
  - **Completed:** total de records con `isCompleted`.
  - **Habits:** numero de habitos.
- Filas de menu: **Notifications** queda oculto de momento (no hay pantalla detrás). **Goals** queda oculto de momento (la pantalla sigue en el proyecto, pero no hay fila en el perfil). **Preferences** navega a la pantalla Preferencias. **Modo oscuro** es un interruptor en el perfil: apagado fuerza tema claro, encendido fuerza tema oscuro, y se guarda en DataStore. Si aún no hay elección, sigue el tema del sistema. El tema elegido aplica a toda la app, incluidos login y el selector de widgets. Los textos sobre fondos del tema usan `colorScheme.onSurface` y `onSurfaceVariant`, no el negro fijo de `HabitOnSurface`.
- **Goals:** meta fija de 5 días en la semana lunes–domingo que contiene hoy. Un día cuenta si hay al menos un hábito programado y todos los programados ese día tienen un record `isCompleted`. Un día sin hábitos no cuenta. Los datos salen de `HabitRepository.getAllHabitsWithRecords()` (Room). No hay tabla nueva ni meta editable. La barra inferior se oculta, igual que en Preferencias. La pantalla muestra el progreso y los días en tarjetas redondeadas, como las filas del perfil.
- Preferencias agrupa foto y nombre en tarjetas. Cerrar sesión y borrar cuenta usan la paleta `HabitDanger` (coral `#FF7775`, no el rol `error`). El botón es ese coral con texto `#5C2422`. En claro, el texto de esas filas usa `onSurface`, el mismo que el resto de textos. El icono y el borde usan el coral más oscuro `#D94E4C` sobre el fondo `#FFE8E6`. En modo oscuro el icono de esas acciones es blanco. El botón final de borrar usa ese coral, no el primario verde.
- Sign Out: pide confirmación. Si se confirma, llama a `AuthRepository.signOut()` (Supabase) y navega a Login limpiando el back stack.
- Todos los textos de Profile van en ingles (`strings.xml`).
- `ProfileViewModel` expone nombre, email, avatar, stats y el evento de sign-out; Preferences maneja sus propios clicks.

### Preferences (desde Profile)

Aprobado 2026-10-08.

- Pantalla `PreferencesScreen` / `PreferencesContent` (type-safe nav desde la fila Preferences).
- **Display name:** editar `profiles.display_name`. Trim, no vacio, max 40 caracteres. Guardar online-first; sin red: error UI, no se escribe. Al exito: volver o refrescar; Profile y Home leen el mismo `profiles.display_name`. Encima, Preferencias muestra `profiles.username` en solo lectura, dentro de un recuadro con un icono para copiarlo. Copiar pone ese nombre en el portapapeles y muestra un aviso. Es el mismo nombre con el que se busca un amigo.
- **Avatar:** Photo Picker de Android (solo galeria, sin camara). Cambiar foto es una insignia redonda con icono de editar, encima de la foto, en la esquina superior derecha. Subir a Supabase Storage bucket `avatars` path `{userId}/avatar`; persistir URL/path en `profiles.avatar_url`. Quitar foto sigue siendo un enlace de texto: pone `avatar_url` null y borra el objeto. Preview circular sin editor de recorte. Online-first.
- **Delete account:** boton separado. Navega a pantalla de confirmacion: el usuario debe escribir exactamente `DELETE` (token fijo, no se traduce); el boton de borrar se habilita solo entonces. Edge Function (service role) elimina `auth.users` (CASCADE a `profiles` y FKs) y el objeto de Storage. Exito: Login con back stack vacio. Online-first.
- Eventos one-shot: `Channel` + `ObserveAsEvents`.
- Fuera de alcance: editar username, camara, cambio de password, widgets. Recordatorios por hábito y el aviso general del perfil: § Habit reminders.

### Activity heatmap

- Componente reutilizable `ActivityHeatmap` (grid 4 semanas × 7 dias, lun–dom).
- Ventana: ultimas 4 semanas rolling alineadas a lunes (W4 = semana actual).
- Colores invertidos vs mock oscuro: fondo claro; celda blanca = Less / no completado; morado oscuro = More / completado (escala intermedia en Stats).
- **Detalle:** calendario mensual (lunes a domingo) en la misma pantalla que el anillo de porcentaje. Un día se marca si ese hábito tiene un record `isCompleted`. Flechas para el mes anterior y el siguiente. Los días de los meses vecinos se ven atenuados.
- **Stats (tab global):** un heatmap agregado; intensidad = % de habitos programados ese dia que estan completados. Encima, una sola tarjeta de racha. Si un hábito lleva una racha viva más larga que la de cumplir todos los hábitos programados, y llega a `StatsStreakMinimums.SINGLE_HABIT_DAYS`, la tarjeta nombra ese hábito (el nombre en negrita) con una frase rotativa. Si la racha de cumplir todos los programados llega a `StatsStreakMinimums.ALL_HABITS_DAYS` y ningún hábito va por delante, la tarjeta lo dice con un icono de fuego y una de varias frases; si además es la racha perfecta más larga del historial reciente, alguna frase lo señala. Un día sin hábitos programados no rompe esa racha. Por debajo de ambos mínimos no hay tarjeta. Los dos mínimos viven en `StatsStreakMinimums` y hoy valen 3. La racha de un hábito cuenta los días programados cumplidos seguidos. Un día que no está en el horario no suma ni la rompe. Un día programado sin completar la rompe, también si es hoy. En cada hábito de la lista, el icono, el nombre, la racha (desde 1 día) y el horario van agrupados a la izquierda, y a la derecha va una matriz de 4 semanas más pequeña, con celdas fijas, e intensidad binaria de ese hábito (color del hábito). Si no hay hábitos, el vacío sigue el de Amigos: icono, título y una frase.
- Home no muestra la tarjeta «Día perfecto» cuando el día está completado al 100 %. La tarjeta de hábitos completados muestra una flor con tallo que crece con el porcentaje del día: primero el tallo, luego las hojas y al final la flor (tallo verde, pétalos `#FF7775`, centro `#FFB938`). El porcentaje va al lado del conteo. La lista del día ordena primero los hábitos con recordatorio, por hora; los que no tienen recordatorio van al final. El día marcado es la fecha local: al pasar la medianoche, si seguías en hoy, pasa al día nuevo. En la fila de la semana, el número de hoy y la letra de ese día van en negrita, y la fecha de hoy del encabezado también. Tampoco muestra la tarjeta de resumen del día en hoy ni en los días próximos. En un día pasado incompleto sigue el registro con el conteo. El saludo es «buenos días» hasta las 14:00, «buenas tardes» desde las 14:00 hasta las 21:00 y «buenas noches» a partir de las 21:00. Si el día no tiene hábitos programados, encima del texto hay una flor marchita.
- Leyenda Less → More. El día de hoy lleva solo el contorno en negro; el relleno sigue la intensidad de ese día. Su fila de semana y su columna de día (por ejemplo S4 y L) también van en negro. En modo oscuro esas marcas son blancas.
- El detalle muestra la ficha del hábito en una tarjeta, los gráficos (anillo de %, barras de las últimas 4 semanas y barras por día de la semana) en otra, y el calendario mensual en una tercera, sin pestañas ni heatmap de 4 semanas. La racha viva del hábito, si es de al menos 1 día, va en la ficha y usa la misma cuenta de días programados cumplidos seguidos.

### Home screen widgets (Jetpack Glance)

Aprobado 2026-08-07. Actualizado 2026-11-13: quedan dos widgets independientes, **Hoy** y **Reto**. Los widgets de un hábito y de resumen semanal se retiraron.

**Común**
- Implementación con **Jetpack Glance** + App Widget.
- Textos en ingles (`strings.xml`).
- Colores alineados al theme Habit: `HabitPrimary`, `HabitSurface`, `HabitOnSurface`, `HabitField` y el color del hábito. Las previews del selector usan los mismos tokens en `colors.xml`.
- El aspecto sigue la app. El de hoy es un inicio reducido: cabecera verde, página crema y filas redondeadas con icono y tic (día en negrita, fecha y conteo). El de reto (actualizado 2026-11-14, ver `ai-docs/features/challenge-widget-card/`) copia la tarjeta de reto de la app:
  - Tarjeta crema redondeada, sin cabecera verde. Arriba, el icono del hábito sobre su color al 12 % y el nombre.
  - Los dos participantes cara a cara, con avatar de iniciales sobre su color (sin fotos) y nombre, y un «VS» grande en el color del hábito. Quien va ganando lleva el anillo del color del hábito y una insignia con copa; en empate, nadie.
  - Una barra por participante con «puntos/total» en la misma escala; la de quien va por detrás, atenuada. Abajo, reloj y días restantes (o «Último día») y «Pendiente» si aplica.
  - En tamaños pequeños (menos de 220×220 dp) se muestra una versión compacta sin avatares ni VS. Al colocarlo, ocupa 4×3 celdas por defecto (Android 12+).
  - Un snapshot de la versión anterior se pinta con valores por defecto (barras en %) hasta el siguiente refresco.
- Actualización: tras completar, crear, editar o borrar un hábito, al volver a primer plano la app y al salir de ella, al cerrar sesión, tras sincronizar los hábitos de la cuenta que entra, y refresh periódico razonable (30–60 min). El widget de hoy no lee Room: la app (repositorio, receiver del widget o ciclo de vida de la app) calcula la lista y la guarda en el estado Glance del widget (preferencias: JSON de hábitos + fecha), y luego lo repinta. El widget solo pinta ese estado. Si no hay lista o es de otro día, muestra el texto de carga hasta el siguiente envío. Al cerrar sesión se borra la caché local de hábitos. Sin sesión, o si el reto guardado no pertenece a la cuenta actual, el widget de reto no pinta el snapshot anterior.
- Al abrir o actualizar, el widget pinta enseguida el logo de Bloom y el texto de carga. Los datos se leen después. Así no aparece el error del sistema mientras Room o la red aún no han respondido.
- Configuración: el widget de reto usa una **activity de configuración** (picker clásico), no ajustes dentro de Profile. El de hoy no necesita configuración. Actualizado 2026-11-13: en Android 12+ la configuración es opcional al añadirlo (`configuration_optional`) y se puede volver a configurar (`reconfigurable`). Así el launcher coloca el widget aunque pierda su estado mientras se elige el reto (por ejemplo con «No mantener actividades»). En Android 8–11 el picker sigue abriéndose al añadirlo.
- Mutaciones desde widget siguen **online-first** (igual que la app): sin red no se escribe Room ni Supabase.
- **Previews (2026-10-08, actualizado 2026-11-13):** cada widget declara `android:previewLayout` (thumbnail del selector de pantalla de inicio) con datos de muestra; no cambia la lógica. No se exige un `@Preview` de Glance en Android Studio. La preview copia el layout real del widget. La de hoy: cabecera verde (título y subtítulo en crema), filas redondeadas con icono sobre el color del hábito al 16 %, tic redondo y botón «Abrir app». La de reto: la tarjeta completa con datos de ejemplo (Correr, Yo 4/7 contra Alex 3/7, quedan 5 días). Las esquinas siguen el radio del sistema en Android 12+ (`@android:id/background`). Si falta altura, se recorta la lista y el botón sigue abajo. Cada widget tiene además `android:description` para el selector. En Android 8–11 el selector muestra el icono de la app (no hay `previewImage`).

**1. Today widget (sin picker)**
- Lista los hábitos programados hoy, en el mismo orden que Home. Los hechos se marcan. La lista hace scroll y muestra todos, no solo los primeros.
- Si no hay hábitos hoy, el texto es el estado vacío.
- El círculo de cada fila completa o descompleta ese hábito de hoy vía `HabitRepository`, online-first. Sin red no cambia.
- Tap en la fila, fuera del círculo: abre el detalle del primer hábito de esa lista que aún no está completado hoy. Si todos están hechos, o no hay ninguno, abre Home.
- La lista se calcula desde Room con la misma consulta que Inicio (`getHabitsWithStatus(hoy)`): mismos hábitos, mismo filtro de programación y mismo orden. También se envía al añadir el widget y en su update periódico. Mientras haya al menos un widget de hoy, una alarma justo después de las 00:00 locales lo repinta con el día nuevo y se vuelve a programar; también se repinta si cambia la hora o la zona horaria. Con alarmas exactas desactivadas se usa una alarma inexacta (puede retrasarse unos minutos). Tras reiniciar, el update del sistema vuelve a programarla. Al quitar el último widget se cancela.

**2. Challenge widget (configurable, solo lectura)**
- Picker de un reto (`pending` / `active`) del usuario. En Android 12+ el widget se coloca sin elegir reto y muestra «Configurar desafío»; al pulsarlo se abre el picker para ese widget. Desde el menú del launcher también se puede reconfigurar. Al elegir un reto, el widget se repinta enseguida.
- Persistencia local del `challengeId` + **snapshot** (nombres, progresos, días restantes, colores) para pintar sin red (los retos no tienen cache Room en el MVP social).
- Refresh con red actualiza el snapshot; sin red muestra el último snapshot.
- Sin toggle de completar en el widget.
- Tap con reto configurado: abre la app (tab Friends). Tap sin reto (sin configurar, o el reto ya no es de la cuenta): abre el picker.

**Fuera de alcance (widgets)**
- Completar desde el widget de reto.
- Widget de un solo hábito y widget de resumen semanal (retirados 2026-11-13).
- Configurar widgets desde pantallas Profile/Detail.
- Offline mutations / outbox desde el widget.
- Un único widget multipágina.

## Requisitos de Seguridad

### Credenciales

- No se aceptan passwords vacias, triviales o demasiado debiles.
- Una password valida debe tener longitud suficiente y combinar al menos varios tipos de caracteres.
- En el registro, la contraseña es válida con al menos 8 caracteres, una letra y un número. El campo no se marca en rojo mientras está vacío. En cuanto se escribe y no cumple la regla, muestra el mensaje de contraseña débil. El botón de crear cuenta usa la misma regla. Si se pulsa mientras sigue deshabilitado, marca cada dato que falta (nombre, nombre de usuario, correo, contraseña y condiciones) y lleva el foco al primero. El nombre de usuario se comprueba al escribirlo: si ya existe, el campo lo dice y propone alternativas libres. El elegido se guarda en `profiles.username`. El nombre completo del registro se guarda en `profiles.display_name` y es el que usan el saludo de Inicio y el perfil. El recuadro de las condiciones es una flor: contorno si no está aceptada y rellena si sí. Si crear la cuenta exige confirmar el correo, la app vuelve al login y muestra un diálogo positivo: cuenta creada, revisa el correo. En ese login el correo y la contraseña con los que se acaba de crear la cuenta aparecen escritos. No se guardan: otra entrada al login, o cerrar sesión, los deja vacíos. El enlace del correo abre la app en `habittracker://auth/confirm`, no una web. Si la sesión queda importada, entra en inicio; si no, el login avisa de que el correo ya está confirmado. Si se inicia sesión sin haber confirmado, un diálogo negativo avisa de que la cuenta no está confirmada.
- Los diálogos de la app usan `HabitDialog`. Si el aviso es positivo, arriba hay una flor florecida; si es negativo, una flor caída. Cerrar sesión, eliminar un hábito y la cuenta sin confirmar son negativos. La cuenta creada es positivo. El selector de hora usa la misma tarjeta, sin flor.
- `LoginUiState` empieza vacío. La única excepción es justo después de crear la cuenta: el correo y la contraseña de ese registro se escriben en los campos y no se persisten.
- `LoginUiState.toString()` no debe exponer email ni password.
- La app no debe registrar passwords, tokens ni secretos mediante `Log`.
- Los cierres inesperados se informan con Firebase Crashlytics. El informe no debe incluir passwords, tokens ni credenciales.

### Datos Locales

- La base de datos local debe mantener consistencia entre `habits` y `habit_records`.
- La eliminacion de un habito debe eliminar sus registros asociados.
- La insercion repetida de un registro para el mismo habito y fecha debe actualizar el registro existente, no duplicarlo.
- Los datos sensibles no deben almacenarse en recursos, propiedades o constantes hardcodeadas.

### Red y API

- Toda comunicacion remota debe usar HTTPS.
- Los tokens deben viajar en el header `Authorization`.
- Los tokens no deben viajar en URL, query params o bodies innecesarios.
- Los interceptores no deben escribir tokens ni credenciales en logs.
- Las politicas RLS de Supabase deben impedir lecturas/escrituras indebidas: por defecto solo el dueño (`user_id = auth.uid()`). Excepciones documentadas en Social: amigos pueden leer hábitos `is_public` y records asociados; participantes de un challenge pueden leer el hábito/records del otro necesarios para el progreso.

### API del asistente Bloom (`bloom-api`)

Detalle en `ai-docs/features/bloom-api-auth/`.

- La API corre en AWS Lambda. `POST /api/chat` exige `Authorization: Bearer <access_token>` de la sesión de Supabase del usuario. La API valida el token con las claves públicas (JWKS) del proyecto: firma ES256, caducidad, emisor `<SUPABASE_URL>/auth/v1`, `aud`/`role` `authenticated` y que no sea anónimo. Si falla, responde 401 sin llamar a Groq. `GET /health` es público.
- La app envía el token de la sesión actual. Ante un 401 refresca la sesión y reintenta una sola vez. Si sigue en 401, el refresco es rechazado o no hay sesión, el chat muestra `recommendation_error_session` y no se hace la petición sin sesión. Un fallo de red al refrescar muestra el error de no disponible.
- Ni la app ni la API registran el token ni la clave de Groq.
- Límite de gasto en AWS: 5 ejecuciones simultáneas de la Lambda y alerta de presupuesto de 5 USD/mes por correo.

### Órdenes en el chat de Bloom

Detalle en `ai-docs/features/chat-actions/`.

- En el chat, la persona puede pedir a Bloom que cree un hábito o que marque o quite el hecho de un hábito en un día. Bloom no ejecuta nada: propone la acción en una tarjeta dentro de la conversación, y solo se guarda al pulsar el botón de confirmar (Crear, Marcar como hecho o Quitar hecho). Cancelar no guarda nada. Una propuesta por respuesta. Editar y eliminar hábitos desde el chat quedan fuera.
- Crear: nombre (obligatorio, máximo 100 caracteres), descripción opcional, icono y color del formulario (si Bloom propone otro, se usan los de por defecto) y frecuencia (diaria si no se indica). Siempre privado y con el recordatorio apagado; los recordatorios no se piden desde el chat.
- Si la persona pide crear un hábito sin decir cuál («crea un hábito que creas que me conviene», «créame un hábito»), Bloom no pregunta: elige uno adecuado según sus hábitos y su progreso, distinto de los que ya tiene, y lo propone directamente en la tarjeta explicando en una frase por qué. Si no le convence, puede cancelar.
- Marcar o quitar: las mismas reglas que Inicio, es decir, hoy o un día pasado de la semana actual y en un hábito que aparece ese día. Si la orden es ambigua, el día no se permite o ya está en ese estado, Bloom lo explica y no muestra tarjeta. Al confirmar, el día queda en el estado de la tarjeta aunque se haya cambiado desde Inicio.
- Si Bloom intenta proponer algo que no es válido (p. ej. sin nombre, días concretos sin días, objetivo semanal fuera de 1 a 7, un día que no se puede cambiar o datos que no se pueden leer), la API o la app lo descartan y no se guarda nada. En lugar del texto de Bloom, la app muestra su propio aviso (`chat_proposal_invalid`: no se ha podido preparar la propuesta y se puede pedir de nuevo) y lo registra en el log. La API marca estas respuestas con `action_rejected`. En la siguiente petición, ese turno se envía como `discarded` con motivo `invalid_proposal` y sin la acción, para que Bloom sepa que no se mostró ninguna tarjeta.
- La app comprueba cada propuesta antes de mostrarla y otra vez al confirmar. Si el hábito ya no existe o el día ya no se puede cambiar, se muestra un error y no cambia nada. Mientras se guarda, los botones no responden; si falla (p. ej. sin red), se muestra un snackbar y la tarjeta conserva sus botones. Guardar usa el mismo camino online-first que el formulario y que Inicio.
- El chat funciona sin hábitos: el saludo invita a crear el primero. La API acepta la lista vacía.
- A Bloom se le envían los nombres, los recuentos semanales, la programación y los días hechos de la semana de cada hábito, la fecha de hoy, los iconos y colores del formulario y el resultado de cada propuesta (pendiente, hecha o cancelada). La conversación sigue sin guardarse.

#### Retos desde el chat

Detalle en `ai-docs/features/chat-challenges/`.

- La persona puede pedir a Bloom que rete a un amigo aceptado («reta a Laura a meditar 14 días»). La tarjeta muestra el amigo (foto y nombre), el hábito (nombre, icono, color, frecuencia), el criterio y la duración, con Retar y Cancelar. Al confirmar, el reto se crea igual que desde la hoja de Amigos (pendiente, hábito público de quien reta, push al retado) y la tarjeta pasa a «Reto enviado» con un botón «Ver reto» que abre su detalle.
- Por defecto: icono y color del formulario, frecuencia diaria, criterio % completado y 7 días. La duración solo puede ser 3, 7, 14 o 30 días; otra se redondea a la más cercana (en empate, la mayor) y Bloom lo avisa. Si no queda claro de qué es el reto, Bloom pregunta.
- **Privacidad:** a Bloom no se le envía ningún dato de los amigos. Bloom solo copia el nombre que escribió la persona y la app lo busca entre sus amigos aceptados (nombre visible o usuario, sin distinguir mayúsculas ni acentos; una coincidencia exacta gana a las parciales; menos de 2 caracteres no encaja con nadie). Si no hay ninguno, hay varios o no tiene amigos, la app muestra su propio aviso en lugar del texto de Bloom (con varios, lista los nombres y pregunta a cuál) y Bloom recibe solo el motivo. Si no se pueden cargar los amigos, se ve el texto de Bloom sin tarjeta y un error.
- Al confirmar, la app comprueba de nuevo que sigue siendo amigo (si no, error y no se crea nada). Los ids del hábito y del reto se fijan al mostrar la tarjeta, así que reintentar tras un error no duplica el reto. `createChallenge` acepta esos ids y, si el `INSERT` falla, comprueba si el reto existe antes de borrar el hábito (también protege a la hoja de Amigos si se pierde la respuesta).
- Fuera de alcance: aceptar, rechazar, renombrar o cancelar retos desde el chat, reutilizar hábitos existentes, retar a varias personas y enviar solicitudes de amistad.

#### Dictar mensajes en el chat

Detalle en `ai-docs/features/chat-voice-input/`.

- Junto al botón de enviar hay un micrófono que abre el panel de voz del sistema. Bloom no graba audio ni pide permiso de micrófono. Pide al panel que reconozca el idioma del chat: español si la app está en español e inglés en los demás casos.
- La transcripción aparece en el campo de mensaje y se puede editar; nunca se envía automáticamente. Si ya había texto, se añade al final, separada por un espacio si hace falta, y el cursor queda al final. Se puede dictar mientras Bloom responde, pero el envío sigue bloqueado hasta que llegue la respuesta.
- Cerrar el panel sin dictar no cambia el borrador ni muestra un aviso. Si no se puede abrir el panel, o este devuelve un error o no devuelve texto, el borrador no cambia y se muestra un aviso encima del campo. Los demás avisos temporales del chat usan la misma posición. Si el panel indica que se ha cancelado el dictado aunque haya fallado, Bloom lo trata como una cancelación.
- **Privacidad:** el servicio de voz del móvil procesa el audio y, según su configuración, puede enviarlo a los servidores de su proveedor. Bloom no recibe ni guarda el audio, y no envía la transcripción a su API hasta que la persona envía el mensaje. Los logs pueden incluir el tipo de fallo, pero nunca la transcripción ni el borrador.
- Fuera de alcance: transcribir en directo dentro del chat o en el servidor, enviar automáticamente, leer las respuestas en voz alta y dictar en otras pantallas.

### Secretos

- El proyecto debe escanearse en tests para detectar posibles claves de Firebase, API keys, tokens, passwords o private keys hardcodeadas.
- Los secretos reales deben vivir fuera del repositorio, por ejemplo en variables de entorno, configuracion segura o secretos del CI.

## Testing Minimo

- Unit tests de dominio para validacion de credenciales.
- Unit tests de estado UI para evitar exposicion de credenciales.
- Unit tests de red para verificar HTTPS y manejo seguro de tokens.
- Unit tests o scripts de seguridad para deteccion de secretos hardcodeados.
- Instrumented tests de Room para validar integridad referencial y unicidad de registros.
- Unit tests del comportamiento online-first: sin red las mutaciones fallan sin tocar Room; con remoto OK se actualiza cache.
- Chrome M3 (2026-10-09): Previews de `NavigationBar` y schemes light/dark; no exige tests de ViewModel nuevos.

## CI/CD

- Todo cambio debe pasar tests unitarios.
- Los tests instrumentados deben ejecutarse antes de mergear cambios que afecten Room, DAO o UI critica.
- No se debe hacer push directo a `main`.
- Los commits deben seguir Conventional Commits.
- Los despliegues deben realizarse mediante el flujo automatizado definido por el proyecto.
- La configuración de la app (`BLOOM_API_BASE_URL_*`, `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`) se lee primero de variables de entorno y, si no existen, de `local.properties`. El workflow de release las recibe de GitHub Secrets (`BLOOM_API_BASE_URL_PRODUCTION`, `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`) y falla antes de compilar si falta alguna.

## Deuda Tecnica Conocida

- `LoginUiState` no debe tener email ni password por defecto.
- La politica de passwords debe moverse a un validador de dominio testeable.
- `LoginUseCase` debe rechazar credenciales debiles antes de llamar al repositorio.
- Hilt debe tener un binding explicito entre `domain.repository.HabitRepository` y `HabitRepositoryImpl`.
- Los ViewModels deben depender del contrato de dominio, no de una implementacion de data.
- La version de KSP debe alinearse con la version del plugin de Kotlin.

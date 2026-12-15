# Validación de la entrega

15 de diciembre de 2026. APK actual `dist/XperiaShade-1.0.28.apk`, versión 1.0.28, paquete `dev.retro.xperiashade`.

## Actualización 1.0.28

- Corrige los chats de estilo mensajería (WhatsApp y similares): cuando una sola notificación agrupaba varios mensajes de la misma conversación se mostraba únicamente el último. El nuevo `Conversations.kt` parsea `Notification.EXTRA_MESSAGES` y `EXTRA_HISTORIC_MESSAGES` (emisor, texto y hora de cada mensaje, hasta 50).
- `PanelView`: la fila de la notificación añade una línea atenuada con el recuento de mensajes ocultos (plural nuevo `more_messages`) y la vista de detalles que abre «⋯» muestra la conversación completa (cabecera `conversation_title` y una línea por mensaje con el formato «hora · emisor: texto»). La `contentDescription` incluye el resumen; los grupos heredan el comportamiento al delegar en la misma fábrica de filas.
- Cadenas nuevas en español e inglés: `conversation_title` y el plural `more_messages` (`res/values/` y `res/values-en/`).
- Suite de instrumentación en el dispositivo: **96 comprobaciones aprobadas** (92 anteriores + 4 nuevas de conversación: parseo de un `MessagingStyle` sintético con dos emisores, notificación ordinaria sin mensajes, resumen en la fila e historial completo en los detalles).
- Verificado en el Xiaomi Mi 9T con Android 16 (SDK 36): una notificación `MessagingStyle` real creada con `cmd notification post -S messaging` (conversación «Familia», 3 mensajes de 2 emisores) muestra «2 mensajes más» en la fila y los detalles despliegan la conversación completa con hora y emisor («23:16 · Mamá: ¿Cenas pronto?»…). Build debug/androidTest/release y Lint completados: 0 errores y 21 avisos (sin avisos nuevos). APK release empaquetado en `dist/`.

## Actualización 1.0.27

- Localización completa de la interfaz: las 213 cadenas de la UI en español se extraen a `res/values/strings.xml` (español, base) y se añade `res/values-en/strings.xml` (inglés, 212 entradas; `app_name` es la marca y queda `translatable="false"`). Las claves se verificaron con paridad de claves y de especificadores de formato entre ambos idiomas.
- Kotlin actualizado a `getString`/`getQuantityString`: `MainActivity`, `IconsActivity`, `ThemesActivity`, `ShizukuActivity`, `PanelView`, `StatusStrip`, `MediaCardView`, `MediaCardModel`, `NotificationGroupView`, `InlineReplyView`, `SwipeNotificationLayout`, `Core` (avisos de `Launch`) y `ShadeService` (canal, notificación en primer plano y avisos). `ShizukuAccess.status` pasa a `var` con `private set` y se resuelve tras `initialize()` con el contexto guardado, localizando sus 14 estados.
- Manifiesto: las etiquetas de `NotificationBridge` y `PanelAccessibilityService` pasan a `@string/bridge_label` y `@string/panel_accessibility_label`.
- Los recuentos de notificaciones y el porcentaje de batería usan `<plurals>` (cantidades `one`/`other` en ambos idiomas), resolviendo los avisos `PluralsCandidate`. El nuevo formato `icon_row_label` resuelve el `SetTextI18n` de las filas de `IconsActivity`; los siete avisos `SetTextI18n` de la release anterior quedan resueltos.
- Verificado en el Xiaomi Mi 9T con Android 16 (SDK 36): build debug/androidTest instaladas con `adb install -r`. Suite de instrumentación: **92 comprobaciones aprobadas** en español (idioma del sistema es-ES) y también en inglés aplicando el idioma por aplicación con `cmd locale set-app-locales dev.retro.xperiashade --locales en-US` (MIUI no admite `cmd locale set`). Comprobado visualmente en inglés `MainActivity` (cabecera, permisos, cortina, franja y pie «Version 1.0.27»), `IconsActivity` (formato de fila nuevo y tarjeta «Battery options»), `ThemesActivity` y `ShizukuActivity` (estado «Shizuku connected. Transparency available without Python.»). Al retirar el override la interfaz vuelve al español sin cambios. Build debug/androidTest/release y Lint completados: 0 errores y 21 avisos (los 7 `SetTextI18n` de 1.0.26 desaparecen; los 21 restantes son de tipos preexistentes).

## Actualización 1.0.26

- Nueva tarjeta «Opciones de la batería» en la pantalla «Iconos de la barra» (`IconsActivity.kt`): un selector «Ubicación del porcentaje» con las opciones «Fuera del icono» (clásico) y «Dentro del icono», y el interruptor «Colorear la carga según el nivel» (relleno rojo por debajo del 16 % y verde por encima). Ambos ajustes se guardan en `Prefs` (`Core.kt`) como `batteryPercentInside` (predeterminado `false`, conserva el aspecto clásico) y `batteryLevelColor` (predeterminado `true`).
- El bloque de batería de `StatusStrip.onDraw` honra las dos preferencias: con el porcentaje dentro, el número se dibuja en el centro del cuerpo de la batería con auto-ajuste de tamaño y el símbolo ϟ pasa a la izquierda mientras se carga; el color del relleno alterna entre blanco (clásico) y el color según nivel. `IconsActivity` reconstruye la franja en cada cambio (`rebuildStrip()`).
- La galería de temas se rediseña (`ThemesActivity.kt`): la selección pasa de filas con anillo a un `RadioGroup`/`RadioButton` por tema sobre un fondo degradado oscuro (`Style.gradient`), con una cabecera «Temas» que lleva su icono `ic_themes.xml`. Cada fila muestra a la izquierda una previsualización `.webp` del tema (`drawable-nodpi/theme_*.webp`, 288 × 256 px, dibujada a 72–88 dp de ancho según el ancho de pantalla) y a la derecha el indicador de selección `theme_radio.xml`. Las filas de color de fondo conservan su tarjeta y muestran «Color N · #hex» con una muestra del color. La elección se aplica al instante (`ShadeService.rebuild()` + `Events.changed()`).
- Nuevo tema **Silk** (`XperiaTheme.kt`, marfil `#F0EEE8`, entre Sapphire y Blue) y el tema `xperia` se renombra a **Blue** (mismo azul `#258EEA`); el enum pasa de 7 a 8 temas y cada uno incorpora su `preview` (drawable de previsualización).
- La suite de dispositivo añade cuatro comprobaciones de batería: valores predeterminados, relleno monocromo sin colores de nivel, color de nivel presente al activarlo y diferencia de píxeles entre «dentro» y «fuera» del icono, con guardado y restauración de las preferencias.
- Verificado en el Samsung SM-F971B con Android 17: build release 1.0.26 instalada con `adb install -r`. Batería: la tarjeta se dibuja con el selector en «Fuera del icono» y el interruptor activo; con carga al nivel normal el relleno es verde (385 píxeles), al desactivar «Colorear la carga según el nivel» pasa a blanco (0 píxeles verdes, 2717 blancos en la zona de la batería), simulando la batería al 8 % con `dumpsys battery set level` el relleno se vuelve rojo, y al cambiar el selector a «Dentro del icono» la franja se redibuja (917 píxeles modificados en la zona del icono). Temas: la galería muestra los 8 `RadioButton` (Quartz, Amber, Emerald, Sapphire seleccionada, Silk, Blue, Amethyst, Ruby) con sus previsualizaciones pintadas — los colores medios de cada zona coinciden con sus `.webp` (p. ej. Silk (215, 217, 231) frente al fondo degradado oscuro de la fila) —, la cabecera con degradado y las secciones «Fondo de la franja» y «Color de fondo de la franja» con sus cinco opciones. **92 comprobaciones aprobadas** en la suite de dispositivo (88 anteriores + 4 nuevas de batería); la galería de temas no está cubierta por la instrumentación y se verificó visualmente en el dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 28 avisos; los 3 nuevos son `SetTextI18n` de las cadenas en español de la tarjeta de batería y se resolverán con la localización de 1.0.27).

## Actualización 1.0.25

- La pantalla «Iconos de la barra» muestra ahora una previsualización viva junto a cada interruptor: la nueva vista `StripPreview` (`StripPreview.kt`) dibuja en una ventana 20 × 20 escalada igual que el `symbol()` de la franja el mismo glifo que la franja dibuja para cada ajuste, reutilizando `StatusGlyphs` para señal móvil, Wi-Fi, Bluetooth, modo avión, silencio, GPS y ahorro de batería, y con dibujos representativos propios para el reloj (esfera con manecillas), la batería (cuerpo, terminal y relleno verde) y los iconos de aplicaciones (dos fichas redondeadas). La previsualización se pinta en blanco mientras el icono está activado y en gris (`0xff888b8c`) mientras está desactivado.
- `IconsActivity.icon()` coloca la previsualización de 44 dp a la izquierda de cada interruptor (margen de 10 dp) y actualiza su color en cada cambio sin recrear la fila; el contador en vivo «X de 10 iconos visibles en la franja» y las descripciones de accesibilidad se conservan. El texto introductorio avisa de que cada fila muestra una vista previa.
- Verificado en el Samsung SM-F971B con Android 17: build release 1.0.25 instalada con `adb install -r`, las diez previsualizaciones se dibujan (píxeles brillantes en la zona de cada fila; la fila de batería añade el relleno verde, 1050 píxeles), al alternar «Reloj» la previsualización pasa de blanca a gris (1618 píxeles brillantes → 0) y vuelve, y el contador se actualiza a «9 de 10 iconos visibles en la franja» y de vuelta a «10 de 10». **88 comprobaciones aprobadas** en la suite de dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 25 avisos; el único cambio es el desplazamiento de línea del aviso `SetTextI18n` ya existente).

## Actualización 1.0.24

- Los botones de acción de las notificaciones se rediseñan como píldoras redondeadas: relleno suave (`0xff26282a`, más oscuro al pulsar), texto de 14 sp centrado, altura mínima de 40 dp, acolchado lateral de 18 dp y ripple del color del tema. Se eliminan los fondos planos anteriores y la animación `stateListAnimator` heredada.
- `Style.actionButton` (`Core.kt`) adopta el nuevo estilo con texto en el color del tema; el nuevo `Style.dismissButton` añade la variante destructiva de píldora rojiza (`0x33ef5350` sobre el fondo del panel, texto `0xffff8a80`) para «Descartar». Se aplican a las acciones de detalle del panel, al botón «Responder» de las respuestas en línea (y sus botones «Enviar»/«Cancelar»), y al aviso de «Permitir acceso a notificaciones»; se añade separación de 8 dp entre acciones para que las píldoras no se toquen.
- Verificado en el Samsung SM-F971B con Android 17: build release 1.0.24 instalada con `adb install -r`, panel abierto con notificaciones reales (incluido Telegram con acción «Responder»), detalles expandidos y botones renderizados con el nuevo estilo confirmado en el dispositivo por el usuario. **88 comprobaciones aprobadas** en la suite de dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 25 avisos, idéntico a 1.0.23 — el nuevo código no añade avisos).

## Actualización 1.0.23

- La franja de estado muestra **un icono por aplicación**: cuando hay varias notificaciones del mismo paquete, su icono aparece una sola vez — la más reciente ocupa la plaza — y las plazas restantes pasan a las siguientes apps. Antes, dos avisos de la misma app podían ocupar dos plazas con el mismo icono. El cambio es `Notifications.distinctApps()` en `Core.kt` (`visible().distinctBy { it.packageName }`, sobre la lista ya ordenada multimedia-primero y luego por `postTime`), usado por `StatusStrip.refresh()` con `take(5)`; el panel ya agrupaba por app y no cambia.
- La suite de dispositivo añade el caso: dos notificaciones del mismo paquete (`com.dup.a`, ids 6 y 7) más una de otro (`com.dup.b`, id 8), comprobando que `visible()` mantiene 4 entradas (los resúmenes de grupo y la notificación propia siguen excluidos) y que `distinctApps()` devuelve `[8, 7, 1]` — una plaza por app, la más reciente primero.
- Verificado en el Samsung SM-F971B con Android 17 (densidad forzada a 360): publicadas 8 notificaciones sintéticas del mismo paquete (`com.android.shell`, id 2020 con etiquetas distintas, todas las más recientes), la franja dibuja 5 iconos distintos — cuentas de píxeles blancos 189/701/1267/915/823 por plaza, IoU máximo entre plazas 0,539 y sin parejas idénticas; sin deduplicación las cinco plazas serían el mismo icono del shell. Franja dibujada (93 % de píxeles oscuros en la banda superior) tras reinstalar la build release con `adb install -r` y reactivar la barra. **88 comprobaciones aprobadas** en la suite de dispositivo (las 86 anteriores más 2 nuevas de deduplicación). Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 25 avisos; el único cambio es el desplazamiento de línea de un aviso `DrawAllocation` ya existente).

## Actualización 1.0.22

- La pantalla «Temas» se rediseña siguiendo el estilo de la galería de referencia, sobre un fondo negro puro: una lista plana donde cada entrada muestra a la izquierda una previsualización degradada de 72 × 64 dp con esquinas redondeadas (color del tema → 50 % más oscuro; para los colores de fondo, el color exacto con un contorno sutil), en el centro el nombre en negrita y una descripción atenuada, y a la derecha un anillo de 26 dp que marca la selección. La fila elegida se resalta con un panel (`0xff191b1c`) y el anillo en el color del tema (blanco para las filas de color de fondo); las filas no seleccionadas no muestran anillo, como en la referencia.
- La selección es manual (`pickRow`, `refreshThemeRows`, `refreshBgRows`) sin `RadioGroup`: tocar una fila guarda la preferencia, reconstruye el servicio y repinta ambos grupos; cada fila incluye «, seleccionado» en su `contentDescription` para accesibilidad. El tema se aplica al instante en la franja y en la vista previa del reloj de la pantalla de Inicio.
- La sección «Fondo de la franja» conserva su tarjeta con la casilla «Fondo completamente transparente», y cada fila de color de fondo muestra su valor hexadecimal (p. ej. `#1a1c1d`).
- Verificado en el Samsung SM-F971B con Android 17: el anillo se desplaza entre Sapphire y Amber (857 → 856 píxeles coloreados en la zona del anillo, color medio del anillo fiel al tema), el fondo de la fila seleccionada sube a ≈31 frente a ≈5 de las no seleccionadas, la previsualización degradada se pinta (media `[146, 82, 43]` en Quartz), las filas de color de fondo se seleccionan con anillo blanco (Color 3) y ambas selecciones persisten tras forzar el cierre de la app; el tema se propaga a la barra y al reloj de la vista previa (píxeles ámbar en la zona del reloj tras elegir Amber). **86 comprobaciones aprobadas** en la suite de dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 25 avisos; la reescritura eliminó tres avisos `SetTextI18n`).

## Actualización 1.0.21

- Reorganización visual de las pantallas sin cambiar ninguna función: la pantalla de Inicio se agrupa ahora en tarjetas por secciones con cabeceras en versalitas de color de acento —Hero, Activación, Permisos bajo tu control, Cortina, Franja y Ayuda—, separadores solo entre filas y filas de lista uniformes. El texto largo de límites de Android se traslada a un diálogo de ayuda bajo «Ayuda y límites de Android» para no alargar la pantalla. El pie de página lee la versión real del paquete en vez del texto fijado «1.0.18».
- La ventana «Iconos de la barra» se agrupa en una tarjeta con un contador en vivo («X de 10 iconos visibles en la franja») que se actualiza en cada interruptor; separadores únicamente entre filas.
- La ventana «Temas» se divide en tres tarjetas con cabeceras del mismo estilo: «Color de los botones activos», «Fondo de la franja» y «Color de fondo de la franja».
- Nuevo `Style.card`, `Style.gap` y `Style.rowBackground` en `Core.kt` para el estilo compartido de tarjetas.
- Verificado en el Samsung SM-F971B con Android 17: Inicio muestra las secciones y el contador de iconos funciona en vivo (apagar «Reloj» muestra «9 de 10 iconos visibles en la franja» y al reactivarlo «10 de 10»), la barra se activó tras la reinstalación y la franja quedó dibujada (94 % de píxeles oscuros en la banda superior). **86 comprobaciones aprobadas** en la suite de dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 28 avisos; los dos nuevos son `SetTextI18n` del mismo estilo ya aceptado en Temas e Iconos).

## Actualización 1.0.20

- Corrección: la franja Xperia no era visible en la pantalla de bloqueo. `updateStripState()` y `syncTransparency()` la ocultaban mientras el keyguard estaba activo; ahora la franja se mantiene visible como sustituto de la barra de estado, la ventana de superposición añade `FLAG_SHOW_WHEN_LOCKED` para que el gestor de ventanas la componga sobre el keyguard, y el listener táctil devuelve `false` cuando `locked()` para que los gestos caigan al bloqueo — el panel nunca se abre con el teléfono bloqueado. No hace falta receptor de KEYGUARD: `ACTION_SCREEN_ON` ya invoca `updateStripState()`.
- Nueva ventana «Iconos de la barra» (botón «Iconos visibles en la barra» en Inicio) con diez interruptores por icono: reloj, batería y porcentaje, señal móvil, Wi-Fi, Bluetooth, modo avión, silencio y vibración, GPS, ahorro de batería e iconos de aplicaciones. Cada interruptor escribe su preferencia (`iconTime`, `iconBattery`, etc., todas activas de fábrica para conservar el diseño clásico), lanza un `REBUILD` del servicio y notifica cambios; `StatusStrip` respeta los interruptores tanto en el dibujo como en la descripción accesible.
- Verificado en el Samsung SM-F971B con Android 17: la franja sobrevive a los ciclos de bloqueo/desbloqueo sin gestos; al desactivar «Reloj» la franja se redibuja al instante (la zona del reloj y los iconos desplazados cambia, resto idéntico) y al reactivarlo se restaura (diferencia de 148 px, solo antialiasing). **86 comprobaciones aprobadas** en la suite de dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 26 avisos; los dos nuevos son `SetTextI18n` del mismo estilo ya usado en Temas).

## Actualización 1.0.19

- Corrección: la franja Xperia no aparecía tras activarla. La sonda de 1 × 1 px recibía en su primer despacho —unos 11 ms después de añadir la ventana— `statusBars` invisible con insets a cero, aunque la barra del sistema estuviera claramente visible (`dumpsys` confirmaba `statusBars visible=true`). Eso fijaba el modo inmersivo (`alpha=0` de la franja) sin que llegara ningún despacho correctivo, porque el mecanismo de recuperación de 1.0.18 solo se ejecutaba en eventos de pantalla y nunca en la activación inicial.
- `systemBarsVisible()` cruza ahora la señal de la sonda con los insets globales autoritativos del gestor de ventanas (`currentWindowMetrics.windowInsets.isVisible(statusBars())`): el modo inmersivo solo se activa cuando ambas señales coinciden en que la barra del sistema está oculta. Un despacho inicial obsoleto ya no puede dejar la franja invisible, y una app realmente a pantalla completa sigue oculta la franja con normalidad.
- Deduplicación de ajustes entre Inicio y Temas: se elimina la opción duplicada «Ocultar barra de estado del sistema» de Temas (se conserva solo en Inicio, con su descripción); la sección de transparencia de Temas pasa a «Fondo de la franja» / «Fondo completamente transparente» con una nota que remite al interruptor de Shizuku de la pantalla de Inicio (son ajustes distintos: `transparentBg` frente a `transparentBar`); los cinco colores de fondo quedan bajo su propia etiqueta; la preselección del fondo se calcula con `transparentBg` en lugar de `transparent`.
- Verificado en el Samsung SM-F971B con Android 17: tras activar la barra, la franja se dibuja sin necesidad de deslizar (banda superior con un 91 % de píxeles oscuros, `alpha=1.0`, ventana adjunta y mostrada de 1248 × 110 px); la sonda sigue recibiendo el despacho obsoleto pero la verificación global lo neutraliza. **86 comprobaciones aprobadas** en la suite de dispositivo. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 24 avisos).

## Actualización 1.0.18

- Corrección: la franja Xperia desaparecía tras bloquear y desbloquear el teléfono y solo reaparecía deslizando hacia abajo. La causa era que, tras la transición del keyguard, la ventana sonda de 1 × 1 px no recibía un nuevo despacho de insets en algunas ROM, y el modo inmersivo quedaba atascado en «oculto» (la franja seguía tocable pero con `alpha=0`).
- `refreshSystemBars()` vuelve a adjuntar la sonda al recibir `ACTION_SCREEN_ON` y `ACTION_USER_PRESENT`, lo que fuerza un despacho inicial de insets. Además, tres comprobaciones diferidas (500/1500/3000 ms) consultan `WindowManager.currentWindowMetrics.windowInsets.isVisible(statusBars())` y restauran la visibilidad de la franja si la barra del sistema sigue visible. Cada comprobación solo actúa mientras el modo inmersivo esté atascado y la ventana manager informe que la barra es visible, de modo que una app realmente a pantalla completa no se ve afectada.
- `detachWindow()` centraliza la retirada defensiva de ventanas (try/catch alrededor de `removeViewImmediate`) y se usa en `rebuild()` y `onDestroy()`, evitando duplicados de la franja o la sonda tras reconexiones.
- Corrección de la pérdida de temas en Temas: el diseño tenía dos `ScrollView` ponderados que repartían la pantalla por mitades y dejaban secciones inaccesibles. Ahora un único `ScrollView` (peso 1) envuelve todas las secciones — los 7 temas, la barra transparente, los colores de fondo y ocultar la barra de estado — en un solo contenedor desplazable.
- Verificado en el Samsung SM-F971B con Android 17: tras un ciclo completo de bloqueo/desbloqueo (SLEEP → WAKEUP → MENU) la franja vuelve con la oscuridad de la zona superior al 100 % sin necesidad de deslizar; el hash de la ventana sonda cambia en cada `SCREEN_ON`, confirmando la reconexión. En Temas los 7 temas (Quartz, Amber, Emerald, Sapphire, Xperia, Amethyst, Ruby) y todas las secciones son accesibles con un único desplazamiento. **86 comprobaciones aprobadas** en la suite de dispositivo; la build release instalada confirmó 2 ventanas de superposición (franja + sonda, sin duplicados) y el estado «● Barra activa». Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 25 avisos).

## Actualización 1.0.17

- Corrección: la franja Xperia aparecía por debajo del recorte cuando «Ocultar barra de estado del sistema» estaba activo. El desplazamiento negativo de la ventana (`lp.y = -statusBarHeight`, de 1.0.15) quedaba recortado por el gestor de ventanas — la ventana se clavaba en `[0, 0]–[1248, 220]` — y el contenido se centraba en esos 220 px, en y≈110, bajo el notch de 104 px del dispositivo de pruebas.
- Con la superposición por accesibilidad la ventana ya cubre toda la altura nativa de la barra del sistema, así que se elimina el desplazamiento y el contenido queda en la parte superior de la pantalla, alrededor del recorte. Sin accesibilidad, la opción ajusta solo los insets de navegación, fija `layoutInDisplayCutoutMode=SHORT_EDGES` y extiende la altura hasta la altura nativa de la barra de estado para cubrirla desde el borde superior.
- «Ocultar barra de estado del sistema» conserva ahora el fondo opaco: tapar los iconos de SystemUI es justo lo que la oculta; antes se forzaba un fondo transparente.
- Verificado en el Samsung SM-F971B con Android 17: la ventana pasa a `(0,0)(1248×110)` con `ty=ACCESSIBILITY_OVERLAY` y recorte `always`, y el contenido blanco ocupa las filas y≈34–74 — centrado en la zona de 0–110 px de la barra de estado, alrededor del recorte — en vez de y≈110 bajo el notch. **86 comprobaciones aprobadas** en la suite de dispositivo; la build release instalada confirmó la misma colocación. Build debug/androidTest/release y Lint completados, sin errores de Lint (0 errores, 25 avisos).

## Actualización 1.0.16

- Cuatro indicadores nuevos en la franja de estado, solo mientras están activos y sin permisos adicionales: modo avión, silencio, vibración y GPS (proveedor habilitado), además del ahorro de batería. Se leen con `Settings.Global`, `AudioManager`, `LocationManager.isProviderEnabled` y `PowerManager.isPowerSaveMode`. El receptor se amplía con `MODE_CHANGED_ACTION` y `android.os.action.POWER_SAVE_MODE_CHANGED` (mejor esfuerzo: algunas ROM no lo publican; el estado se corrige en la siguiente actualización).
- Pantalla completa: la barra Xperia se oculta cuando una app inmersiva oculta la barra del sistema y un deslizamiento descendente la vuelve a mostrar sin abrir el panel. La detección usa una ventana sonda de 1 × 1 px intocable que solo ajusta los insets de la barra de estado y observa `WindowInsets.isVisible`; funciona igual sobre la barra nativa y en el modo de accesibilidad. Se restablece al apagar/bloquear la pantalla o al cambiar el estado de las barras.
- Glifos nuevos (`airplane`, `silent`, `vibrate`, `gps`, `batterySaver`) en `StatusGlyphs.kt`, contenidos en la vista de 20 × 20 sin tocar los bordes. La prueba de dispositivo amplía el bucle de iconos a ocho tipos y comprueba los bordes de cada uno.
- Build debug, androidTest, release y Lint completados. **Pendiente de verificación física**: la ejecución de la suite en dispositivo y la comprobación visual del modo inmersivo no se han realizado en esta entrega.

## Actualización 1.0.15

- Gesto de dos dedos sobre una notificación de la cortina muestra u oculta su vista de detalles (texto completo, acciones y descarte) sin descartarla; cancela cualquier descarte de un dedo en curso. Los eventos multitáctiles llevan el índice de puntero para que el framework no retire el segundo dedo.
- Barra Xperia configurable: fondo transparente con selector de color en Temas y opción de extender la máscara bajo la barra del sistema y ocultar sus iconos.
- Franja de estado: etiqueta 2G/3G/4G/5G junto al icono de cobertura cuando los datos móviles son el transporte activo. `CellularMonitor` registra `TelephonyCallback.DataConnectionStateListener` con registro por niveles (degrada con elegancia si el fabricante lo restringe) y `generationOf()` mapea el valor `NETWORK_TYPE_*` por nombre; solo se dibuja con transporte celular, y el orden Wi-Fi-primero la oculta en Wi-Fi. No se solicita `READ_PHONE_STATE`: el callback no necesita datos sensibles de telefonía y reproduce el estado actual al registrarse (verificado en el dispositivo).
- **81 comprobaciones aprobadas** en el Samsung SM-F971B con Android 17: las 80 del gesto de dos dedos más la comprobación del mapeo de generación (GPRS/EDGE→2G, UMTS/HSPAP→3G, LTE→4G, NR→5G, desconocido→null). Verificación visual en el dispositivo: con Wi-Fi desactivado se dibuja «4G» junto al icono de cobertura; al reactivar el Wi-Fi la etiqueta desaparece.
- Licencia GPL-3.0 añadida. Build debug/androidTest/release y Lint completados; el APK de entrega quedó firmado y verificado. Las pruebas se ejecutaron sobre la build debug instalada, que conserva los componentes de src/debug excluidos del release.

## Actualización 1.0.14

- Agrupación local por paquete y UserHandle, preservando el orden de llegada más reciente. Los resúmenes de grupo del sistema siguen excluidos para evitar duplicados. Las sesiones multimedia se muestran primero como bloque independiente.
- Cabecera negra clásica con icono, nombre, contador y título más reciente. Tocar o usar las acciones accesibles Expandir/Contraer muestra los avisos originales con sus acciones y RemoteInput. Las vistas de avisos se crean al primer despliegue y se reutilizan al contraer/desplegar.
- El estado de apertura se conserva durante las actualizaciones de una misma cortina. Deslizar la cabecera solicita descartar únicamente su instantánea de avisos y solo si todos son descartables; los avisos permanentes quedan protegidos.
- **77 comprobaciones aprobadas** en el Samsung SM-F971B con Android 17. Nuevas pruebas de aplicaciones intercaladas, perfiles separados, carga diferida, expansión por toque, contracción y expansión por accesibilidad y ejecución de acciones individuales.
- Build debug/androidTest/release y Lint completados; Lint sin errores. Firma del APK de entrega verificada e instalado en el dispositivo. Las pruebas usan notificaciones y acciones sintéticas; no responden a personas ni descartan avisos personales.
- Comprobación visual en el Samsung: Telegram aparece como una cabecera con 3 notificaciones; tocar su flecha despliega los avisos individuales y cambia la flecha para contraer. Se dejó el grupo contraído al terminar, sin abrir ni descartar mensajes. El bloque multimedia siguió el primero.

## Actualización 1.0.13

- Franja del notch/cámara del mismo gris #202020 que los botones mientras la cortina transparente está desplegada. Se dibujan indicadores Xperia sobre la franja; la transparencia original se conserva al retirarse la ventana.
- El usuario confirmó en el Samsung que recupera la transparencia al cerrar y que el ajuste quedó solucionado. Compilación release y Lint correctos.

## Actualización 1.0.12

- SDK oficial Shizuku 13.1.5 (API y provider), con licencia MIT incluida en assets/licenses. Se requiere servidor Shizuku 13 o posterior para crear el UserService con Context.
- Pantalla clásica Shizuku · conectar sin Python: instrucciones, estado de conexión, permiso solicitado solo al pulsar y activación de la transparencia tras conectar. Reconexión con callbacks cuando Shizuku sigue iniciado y la preferencia ya estaba activada. No hay sondeo periódico.
- UserService no daemon, compartiendo el control limitado de iconos del auxiliar ADB. Comprobación del UID de Xperia Shade, token independiente y transacción destroy de Shizuku para restaurar y terminar. La conexión ADB anterior se mantiene como alternativa.
- Pruebas nuevas: identidad/origen de conexión, reconexión al mismo Binder sin adjuntar dos veces, ocultación y restauración en una fixture local, desconexión de un origen distinto y apertura de la pantalla Shizuku. La fixture no obtiene privilegios ni modifica SystemUI.
- Las primeras ejecuciones de UI se interrumpieron porque el teléfono estaba bloqueado. La prueba ahora espera que las vistas estén colocadas antes de enviar el gesto.
- **70 comprobaciones aprobadas** en Mi 9T con Android 16 tras desbloquear el teléfono. Build debug/androidTest/release y Lint completados, sin errores de Lint. APK 1.0.12 firmado verificado e instalado.
- Shizuku oficial 13.6.0 instalado. El usuario inició y autorizó Shizuku desde el teléfono. Verificación real: proceso shell dev.retro.xperiashade:status_icons activo y token de iconos con flags 0x00920000 en StatusBarManagerService. La captura de comprobación muestra el fondo del lanzador a través de la barra y únicamente los indicadores Xperia. No se usó el script Python para esta conexión.
- Los permisos y la autorización fueron concedidos por el usuario; no se utilizó pm grant ni se modificaron ajustes seguros. El APK mantiene la alternativa ADB para instalaciones anteriores.

## Actualización 1.0.11

- Pantallas compactas (lado corto menor de 600 dp): cortina de ancho completo, sin el límite anterior de 540 dp ni un ancho compacto heredado. Pantallas grandes: conservan el ancho y la alineación configurados. La clasificación usa los límites de pantalla, no la altura reducida por el teclado.
- Vista previa y superposición usan el mismo cálculo. Un cambio de configuración conserva la apertura de la cortina y la vuelve a medir, sin repetir la animación de entrada.
- **64 comprobaciones aprobadas** en el Samsung SM-F971B conectado, Android 17 / API 37. Casos nuevos: pantalla exterior de 1248 px a densidad 2.25, preferencias de anchura heredadas, rotación y anchura configurable de pantalla grande.
- Release y Lint completados; APK firmado verificado e instalado. Puente ADB conectado correctamente en Android 17. Las pruebas de tamaños son cálculos/dibujo; no equivalen a certificar todos los estados físicos del plegable.

## Actualización 1.0.10

- Modo transparente real con un auxiliar ADB opcional, sin root ni instalación de terceros. El auxiliar mantiene un token Binder independiente para DISABLE_CLOCK, DISABLE_NOTIFICATION_ICONS y DISABLE_SYSTEM_INFO; no usa el token persistente del comando shell send-disable-flag.
- Comunicación AIDL con proveedor protegido por DUMP y comprobación de UID shell; llamadas del auxiliar restringidas al UID de Xperia Shade. El proceso normal de la app conserva sus permisos habituales. No hay métodos de ejecución arbitraria, lectura de pantalla o acceso a mensajes.
- Conexión probada en el Mi 9T / Android 16. El auxiliar shell se conecta al proveedor mediante getContentProviderExternal y atribución com.android.shell. El usuario confirmó expresamente «ya funciona» tras instalar y conectar este modo.
- En el modo básico anterior se verificó físicamente una máscara de 1080 × 96 píxeles completamente negros. Esa comprobación corresponde al fondo de respaldo, no a transparencia real. En esta versión el fondo solo se vuelve transparente después de que el auxiliar confirme la ocultación de los iconos.
- Se restaura el token al desactivar el modo o servicio y al ocultarse la superposición; hay gestión de muerte de ambos procesos. No se ha certificado aún el comportamiento en otras ROM, perfiles secundarios o versiones Android en hardware.
- Las 59 comprobaciones de regresión pasaron con la integración inicial. Después se corrigió exclusivamente la obtención del proveedor en el auxiliar shell y se verificó la conexión real; release y Lint recompilados correctamente. APK firmado verificado e instalado. No se repitieron pruebas de mensajería tras ese cambio limitado al arranque del auxiliar.

## Actualización 1.0.9

- Al desactivar Mostrar iconos de la barra Xperia, la ventana de accesibilidad conserva la altura nativa completa y una máscara negra opaca. Se elimina el antiguo alpha=0.25 y la reducción a 8 dp sobre SystemUI, que dejaban ver la barra original.
- StatusStrip omite por completo reloj, batería e indicadores en ese modo. Conserva el gesto y una descripción accesible. Sin accesibilidad se mantiene la franja de 8 dp debajo de la barra nativa; no se afirma que la oculte.
- La configuración explica que la solución usa fondo negro. La transparencia real no permite ocultar lo que hay detrás y no se cambia la política de otras apps ni se roba su foco.
- Se añadió una regresión que dibuja el modo sin indicadores y comprueba todos sus píxeles: deben ser negros y opacos, sin reloj ni iconos. Suite: 59 comprobaciones aprobadas; se ajustó la prueba de restauración para esperar el fin de la animación en lugar de exigir un plazo fijo de 350 ms.

## Actualización 1.0.8

- Descarte horizontal sobre toda la fila, con prioridad sobre el scroll al reconocer el gesto. Se cancela el toque de apertura; funcionan ambos sentidos. Los avisos permanentes vuelven a su sitio. Si Android rechaza el descarte o no lo confirma, se restaura la fila.
- Botón Responder directo para acciones de texto RemoteInput. Un editor por acción, claves independientes por campo, sugerencias sin envío automático y Enviar/Cancelar explícitos. El envío deja abierta la cortina y no persiste el contenido.
- Ventana reducida cuando aparece el teclado y desplazamiento del editor completo para mantener Enviar/Cancelar visibles. Verificado en Mi 9T: teclado táctil accesible, una letra enviada exclusivamente al receptor local de depuración, callback recibido, notificación sintética retirada y panel conservado abierto al ocultarse el teclado.
- Al abrir Xperia con accesibilidad, se solicita cerrar la cortina nativa mediante la acción pública GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE, con reintentos limitados. En la primera comprobación del gesto superior se verificó NotificationShade isVisible=false y la ventana Xperia visible. No se desactiva SystemUI.
- Suite final: **58 comprobaciones aprobadas** en Android 16. Añade toque frente a deslizamiento, izquierda/derecha, aviso permanente, cancelación del gesto, restauración si se rechaza el descarte, claves RemoteInput independientes y entrega a un BroadcastReceiver local mediante PendingIntent mutable. No se han enviado mensajes a contactos ni a aplicaciones de terceros.
- El receptor y la actividad de chat sintético están exclusivamente en src/debug y quedan fuera del APK release. El listener mantiene la prueba real de recepción/descarte de la notificación com.android.shell identificada como xperia-integration.
- Debug, androidTest, release y Lint completados; Lint: 0 errores y 9 avisos. APK release firmado, verificado e instalado. Tras la instalación final, el servicio de accesibilidad previamente autorizado volvió a estar conectado (sin servicios fallidos); las terminaciones del proceso durante instrumentación pueden desconectarlo temporalmente.

## Actualización 1.0.7

- Porcentaje real de batería visible a la izquierda del icono, con espacio reservado para que no se superponga a los demás indicadores.
- Selector clásico con siete temas persistentes: Quartz, Amber, Emerald, Sapphire, Xperia, Amethyst y Ruby. Cambian los iconos y etiquetas de ajustes activos, el reloj grande de la cortina y la vista previa del reloj. Los controles desactivados conservan su indicación neutral.
- Verificada en el teléfono la presencia de las siete opciones y el cambio de selección. El usuario también confirmó el funcionamiento de los temas antes de solicitar que el reloj compartiera su color.
- Compilaciones debug, pruebas de dispositivo y release generadas correctamente; Android Lint sin errores. Se verificó la firma del APK instalado. El ajuste final del reloj se recompiló en release. No se repitió la suite funcional de la base 1.0.6 por tratarse de cambios de presentación y selección de color.

## Actualización 1.0.6

- Bloque multimedia con carátula de 64 dp, artista sobre canción, distintivo del reproductor, estrella y controles circulares de anterior/reproducir-pausar/siguiente, inspirado en la referencia proporcionada. Fondo negro conservado.
- Se muestra siempre primero; se prioriza la sesión que reproduce y se evita duplicar su notificación original. Los cambios de metadatos/estado se reciben por callbacks del sistema, sin sondeo ni permisos nuevos.
- Suite completa en Android 16: **49 comprobaciones aprobadas**. Casos nuevos: prioridad sobre notificaciones más recientes, metadatos reales de una sesión privada, dibujo a dos anchuras, soporte de acciones y recepción de anterior, siguiente, reproducir, pausar y favorito mediante MediaController. La sesión de prueba no se activó globalmente y no reprodujo audio.
- Verificación visual con el Walkman del teléfono: su carátula y metadatos aparecieron en el primer bloque, seguidos de Music Center EQ y notificaciones USB. No se enviaron órdenes al reproductor real durante estas pruebas.
- En ese Walkman, la sesión informa rating type=0 y no publica acción personalizada de favorito; por ello la estrella queda desactivada. No se simula un cambio de favoritos en la biblioteca de otra app.
- Se permite resolver el icono y la actividad de apps con lanzador, consultando solo el paquete ya conocido por su sesión. Si no existe PendingIntent de apertura, se usa su actividad de lanzador. No se solicita QUERY_ALL_PACKAGES.
- Compilación release y Android Lint correctos; APK firmado verificado. La suite se ejecutó antes del último ajuste de icono/apertura por lanzador, que se recompiló y revisó por separado.

## Actualización 1.0.5

- La ventana de la cortina tiene límites explícitos calculados desde WindowMetrics, los insets estables de navegación y la zona obligatoria de gestos. Ya no ocupa el área inferior reservada al sistema. Se dejan 8 dp adicionales de separación; existe una reserva de seguridad si Android no informa de insets.
- Se evitan márgenes duplicados en la superposición; la vista previa también conserva la separación inferior cuando la navegación se oculta temporalmente.
- Suite completa en Android 16: **40 comprobaciones aprobadas**, con casos nuevos para navegación oculta, tres botones, navegación lateral y ausencia de insets.
- APK release instalado y comprobado físicamente: en la pantalla de 1080 × 2340 px, la navegación empieza en y=2274 y la zona obligatoria de gestos en y=2252. La cortina termina en y=2230, dejando 22 px de separación respecto a esa zona. El arrastre ascendente desde el tirador cerró la cortina y la barra de estado permaneció visible.
- Compilación release y Android Lint correctos; firma y checksum verificados. Los valores físicos anteriores son resultados del dispositivo probado, no constantes del código.

## Actualización 1.0.4

- Fondo negro opaco en las notificaciones reales y en la notificación de ejemplo de la vista previa, con texto blanco y separadores gris oscuro.
- Compilación release correcta, firma del APK verificada y actualización instalada. Cambio visual sin modificaciones de permisos, controles ni gestos; no se repitió la suite funcional de la base 1.0.3.

## Actualización 1.0.3

- Wi-Fi, Bluetooth y cobertura móvil tienen su propio espacio en la barra, con geometría contenida en el área visible y reserva de espacio alrededor de recortes de pantalla. Se incluye el punto inferior del icono Wi-Fi.
- Bluetooth se dibuja cuando está encendido y tiene permiso. La cobertura se obtiene por callbacks de la suscripción predeterminada, independientemente de que Wi-Fi sea la conexión activa. Cuando no hay servicio o dato disponible se muestran barras vacías y una cruz.
- Suite completa en Android 16: **36 comprobaciones aprobadas**. Las tres nuevas pruebas dibujan Wi-Fi, Bluetooth y cobertura, comprueban que no toquen los bordes de sus áreas y verifican la presencia del punto Wi-Fi.
- Verificación visual del APK release instalado: los tres indicadores aparecen completos. En este teléfono, el indicador móvil mostró ausencia de servicio/dato; no se ha certificado el cambio de intensidad con una SIM activa.
- Toque Wi-Fi → `SettingsPanelActivity`; pulsación larga → `WifiSettingsActivity`. Toque Bluetooth encendido → `bluetooth.RequestPermissionActivity`, con confirmación nativa de apagado; se canceló el diálogo sin cambiar el estado. Pulsación larga Bluetooth → pantalla del sistema `ConnectedDeviceDashboardActivity` que resuelve `ACTION_BLUETOOTH_SETTINGS` en esta ROM.
- Las pruebas de interacción no modificaron las conexiones. El apagado Bluetooth depende de que la ROM ofrezca el intent de confirmación AOSP; en otras ROM se usan Ajustes. Wi-Fi sigue usando el interruptor oficial debido a las restricciones de la API.
- Compilación release y Android Lint correctos; firma y checksum del APK verificados.

## Actualización 1.0.2

- Cierre ascendente desde el cuerpo de la cortina, cabecera o tirador. La cortina sigue el dedo; si el gesto es demasiado corto o se cancela, vuelve a su posición.
- Las listas largas conservan su desplazamiento: si todavía pueden avanzar, consumen ese gesto; al llegar al final, un nuevo gesto ascendente permite cerrar. Los deslizamientos horizontales, el brillo y la escritura no se interpretan como cierre.
- Tirador con zona táctil de 48 dp, situado por encima de la navegación nativa cuando se usa la superposición de accesibilidad.
- Suite completa en Android 16: **33 comprobaciones aprobadas**, incluyendo cinco regresiones de cierre: cuerpo, tirador, movimiento pequeño, movimiento horizontal y cancelación. Estas pruebas despachan eventos a través de la jerarquía real de vistas.
- Compilación release y Android Lint correctos; APK firmado verificado.
- Prueba física con el APK release instalado: cerrado deslizando desde el cuerpo (1600 → 900 px), abierto de nuevo desde la barra (45 → 850 px) y cerrado desde el tirador (2200 → 1600 px). WindowManager confirmó los tres estados esperados; el tirador quedó por encima de la navegación del sistema.

## Actualización 1.0.1

- Botones superiores con fondo uniforme `#202020`, sin degradado ni separadores que formen recuadros. Se conserva el separador inferior del área de ajustes.
- Eliminada la apertura por clic de la barra. Solo un desplazamiento descendente suficiente abre la cortina desde la barra; un gesto cancelado o predominantemente horizontal se ignora.
- `:app:assembleRelease` y `:app:lintRelease`: correctos. Firma del APK verificada y actualización instalada en el Mi 9T.
- Prueba física sobre la barra original: después de cerrar con Atrás, un toque en la barra mantuvo la cortina cerrada; un deslizamiento descendente abrió la ventana de cortina completa. Estados confirmados inmediatamente mediante WindowManager.

Las comprobaciones de instrumentación y de superposición descritas a continuación corresponden a la base 1.0.0; esta actualización se verificó con las pruebas de interacción indicadas arriba.

## Compilación y análisis

- JDK 17.0.13, Gradle 9.3.1, AGP 9.1.1 con Kotlin integrado y SDK Android 17 / API 37.0.
- `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:assembleRelease` y `:app:lintRelease`: completados correctamente.
- Lint release: **0 errores**. Los avisos restantes corresponden al Wrapper más reciente disponible, a la recomendación de anotaciones AndroidX frente a `@TargetApi` en la clase aislada de API 33, y al detector de `performClick` en las vistas anónimas. Esas vistas sí implementan `performClick` y los gestos invocan la acción accesible. Las llamadas a Atrás de API 33 están aisladas y protegidas por `SDK_INT`.
- Firma del APK verificada por `apksigner`, esquema v2. Clave de desarrollo local; no es una firma para publicar en tiendas.
- `aapt dump badging`: mínimo 31, target 37 y compile 37. No se declara permiso de Internet. No contiene bibliotecas nativas, por lo que no depende de una ABI concreta ni de páginas nativas de 4/16 KB.
- Hash de entrega en `dist/SHA256SUMS`. Copia del informe Lint en `dist/lint-release.txt`.
- Una medición puntual con `dumpsys meminfo` registró unos 31 MB de PSS para el proceso en Android 16. Es una instantánea, no una garantía de consumo máximo ni una medición de batería.

## Pruebas en dispositivo

Xiaomi Mi 9T con Android 16 / API 36 conectado por ADB. Instalación del APK de desarrollo y del APK final: correctas.

Instrumentación propia, sin dependencias de testing externas: **28 comprobaciones aprobadas**.

- Dos modos de panel × cuatro tamaños: 320 × 720, 360 × 640, 600 × 720 y 840 × 360 dp.
- Dibujo de los diez iconos y consulta de estados con permisos ausentes, sin excepciones.
- Orden cronológico de notificaciones, exclusión de resúmenes y aviso propio del servicio, y eliminación de entradas.
- Apertura de configuración y vista previa; se incluyó una regresión para el acceso al controlador de insets después de crear la ventana.
- Listener real conectado tras reinstalar, emisión de una notificación sintética del sistema `com.android.shell`, recepción de título y descarte confirmado por callback del sistema.
- Envío de `PendingIntent` de prueba y apertura confirmada de la actividad. El test no envía mensajes a otras aplicaciones ni responde a personas.

Las pruebas del listener usan exclusivamente la notificación sintética identificada como `xperia-integration`. No guardan ni imprimen el contenido de otras notificaciones. El acceso al listener se concede desde Ajustes del dispositivo, nunca mediante las pruebas.

## Superposición sobre la barra original

Después de que el usuario habilitó manualmente el servicio de accesibilidad, se verificó en el mismo Android 16:

- Servicio `PanelAccessibilityService` conectado y ventanas `TYPE_ACCESSIBILITY_OVERLAY` visibles.
- Barra situada en `[0,0][1080,96]`, cubriendo la región de la barra original en lugar de añadir una segunda fila debajo.
- En la base 1.0.0 se verificaron toque y deslizamiento. Desde 1.0.1 se abre desde la barra únicamente deslizando, según la prueba de regresión descrita arriba.
- Cortina en `[0,0][1080,2340]`, hasta el borde inferior, conservando el diseño azul de una fila.
- Cierre con Atrás y nueva apertura con gesto, comprobando la ventana inmediatamente después del evento.

Estos datos son los marcos físicos del Mi 9T probado, no tamaños fijos empleados por la aplicación. La barra calcula su altura a partir de los insets de Android. No se han certificado las políticas de superposición de otros fabricantes.

## Alcance pendiente de pruebas físicas

No se ha certificado Android 12–15 ni Android 17 en hardware, otros fabricantes, hardware plegable, cámaras perforadas ni cambios de densidad a nivel de dispositivo. Los tamaños/orientaciones se prueban mediante medición y dibujo de vistas, no equivalen a esos dispositivos físicos. No se han enviado respuestas a aplicaciones de mensajería de terceros ni se han alterado Wi-Fi, Bluetooth, sonido, brillo o rotación del teléfono como parte de las pruebas automáticas. La apertura de cada pantalla y las respuestas dependen también del fabricante y de la aplicación emisora.

El proyecto documenta esas restricciones y las alternativas implementadas en `LIMITACIONES.md`.

## Capturas y publicación 1.0.14

- Capturas obtenidas mediante adb exec-out screencap en Mi 9T. La actividad ScreenshotActivity pertenece únicamente a src/debug, usa PanelView, MediaCardView y NotificationGroupView de producción y genera mensajes sintéticos solo en memoria. No modifica la lista del listener ni publica notificaciones.
- Las preferencias de cuadrícula, tema y brillo se restituyen inmediatamente después de construir la vista de demostración. La sesión multimedia de ejemplo es privada e inactiva; no controla el reproductor del usuario.
- Capturas revisadas antes de adjuntarlas al README. Incluyen dos filas, expansión de grupos con respuesta y modo de una fila. No se incluyen capturas previas del teléfono con mensajes reales.

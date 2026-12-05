# Validación de la entrega

5 de diciembre de 2026. APK actual `dist/XperiaShade-1.0.7.apk`, versión 1.0.7, paquete `dev.retro.xperiashade`.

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

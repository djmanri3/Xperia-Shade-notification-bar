# Xperia Shade

Aplicación Android nativa en Kotlin que recrea la barra y el panel del Xperia Z de Jelly Bean. Android 12 o superior; `minSdk 31`, `compileSdk/targetSdk 37` (Android 17). Sin root, sin Internet y sin componentes Material. La interfaz está disponible en español (idioma predeterminado) e inglés; el sistema sigue el idioma del dispositivo.

## Capturas

Capturas reales de las vistas de la app en un dispositivo Android. Se usa una pantalla de documentación de la compilación debug con avisos y música de ejemplo en memoria; no son notificaciones ni conversaciones personales. Esta pantalla de demostración no se incluye en el APK de la release.

| Panel de dos filas y grupo colapsado | Grupo desplegado y acciones individuales | Modo clásico de una fila |
| --- | --- | --- |
| <img src="docs/screenshots/panel-agrupado.png" alt="Panel Xperia de dos filas con tres avisos agrupados" width="280"> | <img src="docs/screenshots/grupo-desplegado.png" alt="Grupo de notificaciones desplegado con botones Responder" width="280"> | <img src="docs/screenshots/panel-una-fila.png" alt="Panel Xperia de una fila con controles multimedia y avisos desplegados" width="280"> |

Para regenerarlas: instala la compilación debug, desbloquea el teléfono conectado por ADB y ejecuta `python3 tools/capture-screenshots.py`. El script de capturas es una utilidad de desarrollo; no se necesita para usar la aplicación ni Shizuku.

## Instalar

Descarga el APK de la [release v1.0.15](https://github.com/djmanri3/Xperia-Shade-notification-bar/releases/tag/v1.0.15). También se exporta en `dist/XperiaShade-1.0.15.apk`. Está firmado con la clave local de desarrollo para poder instalarlo directamente. No es una firma de producción ni una publicación en Google Play.

1. Instala el APK y abre **Xperia Shade**.
2. Prueba **Vista previa del diseño**. Esta pantalla está identificada como ejemplo y no muestra datos reales.
3. En **Permisos bajo tu control**, permite acceso a notificaciones para leer lo que Android entregue a la app. Si vas a usar la franja sin accesibilidad, permite también superposición normal. Cada acceso puede revocarse desde Ajustes.
4. Para cubrir la barra original, habilita **Accesibilidad · superponer barra original** en Ajustes de Android y conserva activada la opción **Superponer barra original**. Después pulsa **Activar barra Xperia**. La ventana usa `TYPE_ACCESSIBILITY_OVERLAY`; no lee la pantalla ni ejecuta gestos. Sin accesibilidad se usa una franja debajo de la barra nativa mediante el permiso de superposición normal.
5. Si quieres controles directos de brillo y rotación, permite **Modificar brillo y rotación**. El permiso de Bluetooth permite reflejar su estado y solicitar el cambio mediante los controles autorizados de Android.
6. El aviso de servicio permite saber que la barra está activa y detenerla. **Crear notificación de prueba** requiere permiso para publicar notificaciones.

Si Android bloquea el acceso a notificaciones o accesibilidad de una instalación externa, ve a Información de la aplicación → menú → **Permitir ajustes restringidos**, solo si confías en el APK. El nombre y la ubicación varían según el fabricante.

## Transparencia real con Shizuku, sin Python

1. Instala [Shizuku desde su web oficial](https://shizuku.rikka.app/download/).
2. En Shizuku, sigue **Iniciar mediante depuración inalámbrica**. Android 11+ permite hacerlo desde el propio teléfono, sin root ni ordenador.
3. En Xperia Shade, habilita accesibilidad y **Superponer barra original**.
4. Abre **Shizuku · conectar sin Python**, pulsa **Conectar y activar transparencia** y acepta la autorización de Xperia Shade que muestra Shizuku.
5. Mantén **Mostrar iconos de la barra Xperia** activado si quieres ver los indicadores Xperia sobre el fondo transparente.

Tras reiniciar, hay que volver a iniciar Shizuku. Si sigue iniciado y autorizado, Xperia Shade reconecta su servicio al abrir la app cuando la transparencia está activada. No se piden permisos automáticamente. Si no está iniciado o se deniega el acceso, la app informa del estado y conserva el fondo negro. La autorización se revoca desde Shizuku.

El SDK oficial 13.1.5 inicia un UserService no persistente. El auxiliar oculta únicamente el reloj y los grupos de iconos originales mediante un token Binder propio; no ejecuta comandos libres ni recibe mensajes. Conserva la restauración al desactivar la barra, bloquear el dispositivo o morir alguno de los procesos. No modifica la ROM ni los ajustes seguros. Las interfaces internas de SystemUI pueden variar por ROM.

### Conexión ADB alternativa

Sigue disponible `python3 tools/start-transparent-bar.py` desde un ordenador con ADB autorizado, sin necesitar Shizuku. La interfaz indica si la conexión activa procede de Shizuku o ADB. La conexión ADB debe reiniciarse tras reiniciar o terminar/reinstalar la app. Su proveedor exige el permiso de sistema DUMP y el UID shell. Ninguna de las dos vías concede permisos con `pm grant`.

## Dos diseños

- **Dos filas / 4.2**, predeterminado: diez accesos con etiquetas, turquesa, reloj grande, fecha, filas de notificación negras con texto blanco y fondo oscuro translúcido. Basado en `docs/referencia-usuario.png`, con el fondo negro solicitado posteriormente.
- **Una fila / 4.1**: sonido, Bluetooth, Wi-Fi, datos y ajustes; cinco iconos sin etiquetas, azul clásico y línea blanca. Los botones tienen un fondo plano uniforme, sin degradados, relieve ni bordes individuales. Incluye operador si Android informa de él y tirador compacto. Basado en `docs/referencia-una-fila.png`, con la adaptación solicitada de extender la cortina hasta el borde inferior, igual que en el modo de dos filas.

Desactiva **Cuadrícula 4.2 · dos filas de cinco** para usar el segundo diseño. Ambos usan las fuentes Roboto originales del árbol AOSP Android 4.2.2, con sus pesos Regular, Light y Bold. Los iconos son dibujos vectoriales propios inspirados en las referencias, no recursos extraídos de una ROM Sony.

La configuración permite ocultar los iconos de la barra. El botón «Iconos visibles en la barra» abre una ventana con diez interruptores —reloj, batería, señal móvil, Wi-Fi, Bluetooth, modo avión, silencio y vibración, GPS, ahorro de batería e iconos de aplicaciones— para elegir qué se muestra en la franja; todos vienen activados. La tarjeta «Opciones de la batería» añade dos ajustes: colocar el porcentaje dentro o fuera del icono y colorear la carga según el nivel (relleno rojo por debajo del 16 % y verde por encima). «Ocultar barra de estado del sistema» sitúa la franja en la parte superior de la pantalla, alrededor del recorte, con fondo opaco que cubre los iconos de SystemUI: con accesibilidad la ventana ya cubre toda la altura nativa de la barra del sistema; sin accesibilidad, la máscara se extiende hasta el borde superior ajustando solo los insets de navegación. Sin esa opción y sin accesibilidad, al ocultar los iconos queda un tirador de 8 dp debajo de la barra nativa. También permite ajustar opacidad, mostrar brillo, elegir ancho y alinear el panel a izquierda, centro o derecha. La alineación ayuda a colocar el panel en una mitad de un plegable. En pantallas compactas (lado corto menor de 600 dp), incluida la exterior de un plegable, la cortina usa todo el ancho disponible aunque se hubiera seleccionado un ancho compacto. Al desplegar una pantalla grande se conserva el ancho elegido. La vista previa usa el mismo cálculo. Si la cortina está abierta al cambiar orientación o plegar/desplegar, se vuelve a ajustar. Los márgenes respetan barras del sistema y recortes.

En **Aspecto clásico → Temas** se elige el color de los botones activos y del reloj grande en ambos diseños; la galería muestra cada tema con una previsualización de su color. La elección se guarda y se aplica al volver a abrir la cortina. La vista previa del reloj en la configuración utiliza el mismo color. Sapphire es el tema predeterminado.

| Tema | Color |
| --- | --- |
| Quartz | Naranja oscuro · `#D66A2C` |
| Amber | Naranja claro · `#FFB64A` |
| Emerald | Verde · `#63C54A` |
| Sapphire | Cian · `#28C6CD` |
| Silk | Marfil · `#F0EEE8` |
| Blue | Azul · `#258EEA` |
| Amethyst | Morado intenso · `#A646D1` |
| Ruby | Rojo · `#E94B4B` |

## Uso del panel

- Dos o más avisos de la misma aplicación se colapsan en una única cabecera con nombre, contador y título del aviso más reciente. Tócala para desplegar o contraer los avisos individuales. Los grupos conservan su apertura mientras llegan actualizaciones en esa cortina; al abrir una nueva cortina empiezan colapsados. Las aplicaciones de perfiles distintos se mantienen separadas. Un único aviso conserva su fila habitual.
- Cada aviso desplegado conserva apertura, acciones, respuesta y descarte individuales. Deslizar la cabecera descarta el grupo solo cuando todos sus avisos son descartables; si incluye uno permanente, hay que desplegarlo y descartar los permitidos individualmente. El reproductor multimedia se mantiene como primer bloque independiente.
- Con transparencia activada y recorte superior de cámara/notch, la franja de estado adopta el gris de los botones (`#202020`) solo mientras la cortina está desplegada. Conserva los indicadores Xperia y recupera la transparencia al cerrarla.
- La franja también se muestra sobre la pantalla de bloqueo como sustituto de la barra de estado, pero sin abrir el panel: los gestos sobre ella caen al keyguard para desbloquear con normalidad.

- El reproductor multimedia aparece siempre como primera notificación, incluso si llegan avisos más recientes. Su bloque reproduce la referencia `docs/referencia-media-xperia.jpg`: carátula cuadrada a la izquierda, artista y canción, icono de la aplicación y una fila con estrella, anterior, reproducir/pausar y siguiente en círculos blancos. Conserva el fondo negro solicitado.
- Las acciones se envían a la MediaSession real y la interfaz se actualiza mediante callbacks, sin sondeo. Se evita duplicar la notificación original del mismo reproductor. Con varias sesiones se prioriza la que está reproduciendo; una sesión pausada puede seguir visible mientras la aplicación la mantenga activa. Tocar la carátula o los datos abre el reproductor si publica una acción para ello.
- La estrella envía valoración de corazón/pulgar, una acción de favorito personalizada o una acción de la notificación cuando el reproductor la publica. Si no ofrece ninguna, queda desactivada; no se inventan favoritos locales. Los controles que el reproductor no admite también se desactivan. La carátula usa los bitmaps o el icono grande entregados por el reproductor; si no existen, aparece un marcador neutro.
- La barra muestra el porcentaje real de batería a la izquierda de su icono, Wi-Fi completo, Bluetooth cuando está encendido y tiene permiso, y cuatro barras de cobertura móvil independientes de la conexión Wi-Fi. La intensidad proviene de `TelephonyCallback` para la suscripción predeterminada. Se muestran barras vacías y una cruz si no hay servicio o Android no entrega el dato; no se inventa una intensidad. No se piden permisos de ubicación ni identificadores del teléfono. Además aparecen, solo mientras estén activos, cuatro indicadores nuevos sin permisos adicionales: modo avión, silencio, vibración y GPS, junto con el ahorro de batería.
- Si una aplicación se muestra a pantalla completa y Android oculta la barra del sistema, la barra Xperia se oculta con ella. Un deslizamiento hacia abajo en su zona la vuelve a mostrar sin abrir el panel; el gesto siguiente abre la cortina. Al bloquear, apagar la pantalla o salir del modo inmersivo el estado se restablece.
- Toca Wi-Fi para abrir su interruptor en el panel del sistema; mantén pulsado para abrir sus ajustes completos. Android 10+ impide cambiar silenciosamente Wi-Fi a apps modernas.
- Toca Bluetooth para alternarlo directamente en Android 12. En Android 13+ se solicita el cambio mediante la confirmación del sistema; si el fabricante no ofrece la confirmación de apagado, se abren los ajustes. Mantener pulsado abre siempre sus ajustes completos. La app no confirma los diálogos por el usuario.
- Desliza hacia abajo desde la barra Xperia para abrirlo. Un toque, una pulsación mantenida o un desplazamiento horizontal no abren la cortina. El atajo de accesibilidad y el botón de configuración siguen disponibles como accesos alternativos explícitos.
- Toca una notificación para enviar su `contentIntent` original.
- Desliza lateralmente una notificación descartable para borrarla. El gesto funciona sobre toda la fila y no abre la aplicación. Los avisos permanentes vuelven a su sitio; solo desaparecen definitivamente si el sistema confirma el descarte. **⋯** abre detalles, acciones y un botón de descarte accesible. Desliza con dos dedos sobre la fila para mostrar u ocultar esos detalles sin descartarla.
- Cuando una notificación reúne varios mensajes de la misma conversación (chats al estilo WhatsApp), la fila indica cuántos mensajes quedan ocultos y **⋯** despliega el historial completo con emisor y hora de cada mensaje.
- Si un aviso incluye una foto adjunta mediante `BigPictureStyle` —por ejemplo, una imagen enviada en un chat—, **⋯** la muestra al principio de los detalles con su proporción original y la descripción de accesibilidad que entregue la aplicación. Cuando la app de chat referencia la foto por una URI de contenido inaccesible (como hace WhatsApp), la cortina la busca en el almacenamiento compartido (MediaStore) por paquete de la aplicación y por la hora del propio mensaje de la foto, no la de repost de la notificación; solo acepta una imagen guardada en los diez minutos previos al mensaje.
- **Responder** aparece directamente bajo los avisos que ofrecen `RemoteInput`. Abre un único editor por acción, con texto libre o sugerencias según lo permitido por la app. Cada campo conserva su clave original. Solo **Enviar** transmite la respuesta; la cortina sigue abierta. **Cancelar** cierra el editor sin enviar.
- El botón **Borrar** junto al reloj descarta las entradas que Android permite borrar. Las permanentes permanecen.
- Desliza hacia arriba sobre la cortina o su tirador inferior para cerrarla. La ventana termina por encima de la barra de navegación y de la zona obligatoria de gestos, con 8 dp adicionales de separación; se conserva ese espacio aunque Android oculte la barra. Si la lista es larga, primero se desplazan las notificaciones; al llegar a su final, el siguiente gesto ascendente cierra la cortina. El brillo y los campos de respuesta conservan sus propios gestos. También puedes tocar el tirador o usar Atrás. Si el panel es más estrecho que la pantalla, puedes tocar fuera.
- **Settings** abre ajustes del teléfono; una pulsación larga abre Xperia Shade.
- **Backlight** abre el deslizador. **A** alterna brillo automático. El cambio manual de brillo desactiva el automático.
- La accesibilidad permite superponer la barra Xperia sobre la original y abrir su cortina desde ese borde. También admite el botón o gesto de accesibilidad que asigne el usuario. No lee ventanas ni inyecta gestos. Al abrir la cortina Xperia se solicita cerrar la original con `GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE`, con reintentos limitados durante el gesto. SystemUI sigue ejecutándose; esta app no lo modifica ni desactiva. En algunas ROM el gesto protegido puede mostrar brevemente la cortina nativa o ignorar la solicitud.

## Compilar

Necesitas JDK 17 completo, SDK Android 17 (`platforms;android-37.0`) y acceso a Google Maven/Maven Central durante la primera compilación. No hay bibliotecas de interfaz de terceros; las dependencias de ejecución se reducen a Kotlin y a las APIs de Android.

```bash
export JAVA_HOME=/ruta/al/jdk-17
export ANDROID_HOME=/ruta/al/Android/Sdk
# Alternativa: sdk.dir=/ruta/al/Android/Sdk en local.properties
./gradlew :app:assembleRelease :app:lintRelease
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk dist/XperiaShade-1.0.28.apk
```

Gradle Wrapper 9.3.1 y Android Gradle Plugin 9.1.1, con Kotlin integrado en AGP. Android Studio puede importar la carpeta raíz. Para distribuir actualizaciones a terceros, configura una clave privada de producción y conserva esa misma clave en versiones posteriores; la configuración actual usa `signingConfigs.debug` de forma explícita.

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
./tools/device-test.sh
```

Las pruebas de dispositivo verifican ambos diseños en cuatro tamaños/orientaciones, dibujo de los diez iconos y de los ocho indicadores de estado (los tres clásicos más modo avión, silencio, vibración, GPS y ahorro de batería), filtros y orden de notificaciones, apertura de las dos actividades y ejecución de `PendingIntent`. Si el usuario ya concedió acceso al listener, también verifican entrega y descarte por Android de una notificación sintética de `com.android.shell`. No conceden accesos sensibles ni modifican ajustes globales.

Consulta [las limitaciones](docs/LIMITACIONES.md), [las referencias](docs/REFERENCIAS.md) y [la validación realizada](docs/VALIDACION.md).

## Privacidad y consumo

No se declara permiso de Internet. No hay publicidad, analítica, registro del contenido ni base de datos. El listener mantiene las notificaciones activas en memoria y las elimina al desconectarse. Se excluyen preferencias y archivos de las copias de seguridad y transferencias.

El servicio de superposición es `foregroundServiceType=specialUse`, iniciado por una acción visible del usuario; no mantiene wakelocks, alarmas ni sondeos. Usa broadcasts, callbacks de conectividad y observadores de ajustes. Los cambios se agrupan antes de repintar; el reloj se actualiza al minuto; la lista solo se reconstruye cuando cambia su contenido. Al apagar o bloquear la pantalla se retira el panel y se oculta la barra. La detección de pantalla completa usa una sonda de 1 × 1 px que solo observa si los insets de la barra del sistema están visibles; no lee ventanas ajenas ni modifica ajustes del sistema.

Recreación independiente, sin afiliación con Sony. Las marcas pertenecen a sus titulares. La fidelidad es una recreación visual y funcional, no una copia binaria del SystemUI original.

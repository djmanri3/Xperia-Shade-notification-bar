# Referencias visuales y técnicas

Revisión: 5 de diciembre de 2026.

Las dos imágenes proporcionadas por el usuario son la referencia principal de proporciones y jerarquía, conservadas en esta carpeta. No se incorporan como fondos de la aplicación.

La referencia adicional `referencia-media-xperia.jpg` define el bloque multimedia: carátula alineada con la columna de favorito, artista sobre canción, distintivo de la aplicación y tres controles circulares. Por petición expresa, este bloque se sitúa antes de todas las demás notificaciones, aunque en la foto aparezca después de Throw.

- `referencia-usuario.png`: cuadrícula 2 × 5, acento turquesa, etiquetas pequeñas, separador blanco, reloj a la izquierda, fecha de dos líneas y notificación gris.
- `referencia-una-fila.png`: cinco iconos sin etiquetas (sonido, Bluetooth, Wi-Fi, datos, ajustes), acento azul, operador centrado y tirador horizontal. Por indicación posterior del usuario, la cortina implementada llega hasta abajo, aunque en la captura esté parcialmente desplegada.

Referencias públicas consultadas:

- [Comparación Xperia Z / Nexus 4, NextPit, 17 de abril de 2013](https://www.nextpit.com/comparisons/sony-xperia-ui-vs-stock-android-comparing-manufacturer-branded-roms): confirma los interruptores integrados directamente en el panel Sony.
- [Demo de la interfaz del Xperia Z, GSMArena, 13 de febrero de 2013](https://www.youtube.com/watch?v=OOisJXAIEJA): referencia audiovisual histórica localizada durante la investigación.
- [Prueba del Xperia Z, Frandroid](https://www.frandroid.com/test/128142_sony-xperia-z-test-smartphone-android): contexto de Jelly Bean y las notificaciones de aplicaciones Sony.

Tipografía:

- [Directorio de fuentes del árbol AOSP Android 4.2.2_r1](https://android.googlesource.com/platform/frameworks/base/+/android-4.2.2_r1/data/fonts/): Roboto-Regular.ttf, Roboto-Light.ttf y Roboto-Bold.ttf. Se conservan sin modificar en `app/src/main/assets/fonts`. Roboto es copyright de Google, 2011/2012. El aviso de AOSP y Apache 2.0 se incluye en `FONT-NOTICE.txt` y dentro del APK.

APIs y restricciones, documentación primaria:

- [WindowManager.LayoutParams](https://developer.android.com/reference/android/view/WindowManager.LayoutParams): jerarquía e insets de `TYPE_APPLICATION_OVERLAY`.
- [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService): entrega, acceso y cancelación de notificaciones.
- [ActivityOptions](https://developer.android.com/reference/android/app/ActivityOptions): autorización explícita de lanzamiento al enviar un PendingIntent tras una acción del usuario; se usa la alternativa de API 36 y el modo compatible de API 34–35.
- [BluetoothAdapter](https://developer.android.com/reference/android/bluetooth/BluetoothAdapter): limitaciones para activar y desactivar Bluetooth.
- [Cambios de foreground services](https://developer.android.com/develop/background-work/services/fgs/changes): restricciones de inicio en versiones modernas. La app inicia el servicio desde la pantalla de configuración visible.
- [Android 15 CDD](https://source.android.com/docs/compatibility/15/android-15-cdd): redacción de información sensible para listeners no privilegiados.
- [AGP 8.13](https://developer.android.com/build/releases/agp-8-13-0-release-notes): soporte de API 36 y requisitos de compilación.
- [Configuración de Android 17](https://developer.android.com/about/versions/17/setup-sdk) y [requisitos de AGP](https://developer.android.com/build/releases/about-agp): API 37, AGP 9.1.1 o superior y Gradle 9.3.1 para el proyecto final.
- [Cambios para target Android 17](https://developer.android.com/about/versions/17/behavior-changes-17): endurecimiento del audio en segundo plano; el botón de sonido de la superposición abre Ajustes en esa versión.
- [AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService): contexto de ventana del servicio y `TYPE_ACCESSIBILITY_OVERLAY` para el modo sobre la barra original.
- [SignalStrengthsListener](https://developer.android.com/reference/android/telephony/TelephonyCallback.SignalStrengthsListener) y [ServiceStateListener](https://developer.android.com/reference/android/telephony/TelephonyCallback.ServiceStateListener): intensidad y disponibilidad de la red móvil sin leer identificadores de celdas.
- [RequestPermissionActivity de AOSP Android 16](https://android.googlesource.com/platform/packages/apps/Settings/+/android16-release/src/com/android/settings/bluetooth/RequestPermissionActivity.java): confirmación del sistema para encender y apagar Bluetooth. El intent de apagado es específico de la implementación AOSP, con alternativa a Ajustes si no está disponible.
- [MediaSessionManager](https://developer.android.com/reference/android/media/session/MediaSessionManager) y [MediaController](https://developer.android.com/reference/android/media/session/MediaController): acceso con el listener autorizado, seguimiento de metadatos/estado y envío de controles reales sin permiso privilegiado de control multimedia.

## Transparencia mediante ADB

- [AOSP StatusBarManager](https://android.googlesource.com/platform/frameworks/base/+/master/core/java/android/app/StatusBarManager.java): indicadores de reloj, notificaciones e información del sistema.
- [AOSP StatusBarManagerService](https://android.googlesource.com/platform/frameworks/base/+/master/services/core/java/com/android/server/statusbar/StatusBarManagerService.java): permiso STATUS_BAR y registros asociados a la vida de un token Binder.
- [AOSP StatusBarShellCommand](https://android.googlesource.com/platform/frameworks/base/+/master/services/core/java/com/android/server/statusbar/StatusBarShellCommand.java): comandos disponibles con identidad shell. El auxiliar usa un token propio, no el token global de estos comandos.
- [AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService#GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE): acción pública para cerrar la cortina original al abrir Xperia.

## Shizuku

- [SDK y guía oficial](https://github.com/RikkaApps/Shizuku-API): autorización, UserService, modo no daemon y transacción destroy. Se utiliza la versión 13.1.5.
- [Inicio mediante depuración inalámbrica](https://shizuku.rikka.app/guide/setup/): configuración manual en el teléfono y reinicio del servicio tras cada arranque.
